# CourtBook

API REST para reservar pistas de pádel y tenis en clubes, con arquitectura hexagonal. La construyo en abierto en mi canal de YouTube, [DeepCodeIA](https://www.youtube.com/@deepcodeia).

▶️ Vídeo: [Docker desde cero: dockeriza tu API paso a paso](https://www.youtube.com/watch?v=aM80ovefAcw), donde dockerizamos este proyecto.

## Estado actual

El proyecto avanza por módulos: primero `user`, después `club` y por último `reservation`. Hoy existen los tres.

| Ya funciona | |
|---|---|
| Registro de usuarios | `POST /api/v1/users`. Contraseña con hash BCrypt; siempre se registra como `PLAYER` |
| Consulta de usuarios | `GET /api/v1/users/{id}` |
| Primer `ADMIN` | Se crea al arrancar a partir de variables de entorno |
| Invitaciones de `ADMIN` | `POST /api/v1/admin/invitations` y `.../accept`. Token de un solo uso que caduca a las 72 h; en la BD solo está su hash |
| Clubes y pistas | `GET` y `POST /api/v1/clubs`, `GET` y `POST /api/v1/clubs/{id}/courts` y `POST /api/v1/courts/{id}/deactivate`, con horario, horas punta y precios. Crear y desactivar, solo `ADMIN` |
| Reservas | `GET /api/v1/courts/{id}/availability?date=`, `GET` y `POST /api/v1/reservations`, `GET /api/v1/reservations/{id}` y `POST .../cancel`. Hasta 3 activas y 14 días de antelación; cancelar con menos de 24 h cuesta el 50 % |
| Errores | Formato `ProblemDetail` (RFC 9457) con un campo `code` |
| Docker | `Dockerfile` multi-stage; MySQL local con `compose.yaml` |
| CI | GitHub Actions ejecuta `./mvnw verify` en cada PR contra `develop` y `main` |

| Lo siguiente | |
|---|---|
| Tests de concurrencia | Comprobar con peticiones simultáneas que nunca hay dos reservas confirmadas en la misma pista y franja |
| Fase 2 | Login con email y contraseña (Spring Security + JWT) |
| Fase 3 | Login con Google |

El detalle, sesión a sesión, está en la [hoja de ruta](docs/06-hoja-de-ruta.md).

## Stack

| Pieza | Elección |
|---|---|
| Lenguaje | Java 25 |
| Framework | Spring Boot 4.1.2 (Web MVC, Data JPA, Validation) |
| Build | Maven (wrapper `./mvnw`) |
| Base de datos | MySQL 8.4 en `compose.yaml` |
| Migraciones | Flyway |
| Tests | JUnit 5, MockMvc, Testcontainers (MySQL) |
| Arranque local | Spring Boot Docker Compose Support |

Paquete base: `com.alexizquierdo.courtbook`.

## Requisitos

- JDK 25.
- Docker, con Docker Desktop abierto. Lo usan el arranque local y los tests.

No hace falta instalar Maven ni MySQL.

¿No tienes JDK 25? Solo con Docker también puedes: la imagen compila el proyecto dentro del contenedor. Ve a [Con Docker](#con-docker).

## Pruébalo en 2 minutos

```bash
git clone https://github.com/AlexIzquierdo21/courtbook.git
cd courtbook
./mvnw spring-boot:run
```

`spring-boot:run` levanta sola la MySQL de `compose.yaml`, publicada en el puerto **3307** para no chocar con una MySQL local, y aplica las migraciones de Flyway. La API queda en `http://localhost:8080`.

### Crear un usuario

```bash
curl -i -X POST http://localhost:8080/api/v1/users \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Marta","lastName":"Sanz","email":"marta@example.com","password":"Pista-2026"}'
```

```http
HTTP/1.1 201
Location: /api/v1/users/de8a6b39-66c9-4497-986e-a670e46455e3
Content-Type: application/json

{"id":"de8a6b39-66c9-4497-986e-a670e46455e3","firstName":"Marta","lastName":"Sanz","email":"marta@example.com","role":"PLAYER"}
```

- La contraseña necesita al menos 8 caracteres (máximo 72 bytes), sin espacios, con mayúscula, minúscula, dígito y un carácter especial.
- No hay campo `role`: si lo envías, se ignora y el usuario es siempre `PLAYER`.
- La respuesta nunca incluye la contraseña ni su hash.

### Consultarlo por id

Usa el `id` de la respuesta anterior:

```bash
curl -i http://localhost:8080/api/v1/users/de8a6b39-66c9-4497-986e-a670e46455e3
```

```http
HTTP/1.1 200
Content-Type: application/json

{"id":"de8a6b39-66c9-4497-986e-a670e46455e3","firstName":"Marta","lastName":"Sanz","email":"marta@example.com","role":"PLAYER"}
```

### Errores

Los errores siguen RFC 9457. Por ejemplo, si registras dos veces el mismo email:

```http
HTTP/1.1 409
Content-Type: application/problem+json

{"detail":"Email is already registered","instance":"/api/v1/users","status":409,"title":"Email already registered","type":"https://courtbook.dev/errors/email-already-registered","code":"EMAIL_ALREADY_REGISTERED"}
```

Otros casos: un email o una contraseña inválidos devuelven 400 (`INVALID_EMAIL`, `INVALID_PASSWORD`), y un id que no existe devuelve 404 (`USER_NOT_FOUND`).

### Primer ADMIN (opcional)

Al arrancar, si no existe ningún `ADMIN`, se crea uno con estas variables de entorno:

```bash
export COURTBOOK_BOOTSTRAP_ADMIN_EMAIL=admin@courtbook.local
export COURTBOOK_BOOTSTRAP_ADMIN_PASSWORD='Cambia-3sto'
./mvnw spring-boot:run
```

En el log verás `Bootstrap ADMIN created: admin@courtbook.local`. Sin las variables, la app arranca igual y lo avisa con un `WARN`. No pongas estos valores en `application.yaml`.

### Invitar a otro ADMIN

Un `ADMIN` invita con su id en `X-User-Id` (fase 1, sin login):

```bash
curl -i -X POST http://localhost:8080/api/v1/admin/invitations \
  -H 'Content-Type: application/json' -H 'X-User-Id: <id del admin>' \
  -d '{"email":"nuevo.admin@courtbook.local"}'
```

Todavía no se envían emails: el token sale en el log (`ADMIN invitation for ...`). Con él, la persona invitada crea su cuenta de `ADMIN`:

```bash
curl -i -X POST http://localhost:8080/api/v1/admin/invitations/accept \
  -H 'Content-Type: application/json' \
  -d '{"token":"<token del log>","firstName":"Ana","lastName":"García","password":"Otra-cl4ve"}'
```

La caducidad se cambia con `COURTBOOK_INVITATIONTTL` (por defecto `72h`).

## Ejecutar los tests

```bash
./mvnw verify
```

Los tests de persistencia y de integración usan Testcontainers, así que Docker tiene que estar abierto.

## Con Docker

```bash
docker build -t courtbook .
```

La imagen solo trae la aplicación: necesita una MySQL accesible, que se le indica con variables de entorno. Por ejemplo, contra la MySQL de `compose.yaml` (`docker compose up -d`) con Docker Desktop:

```bash
docker run --rm -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3307/courtbook \
  -e SPRING_DATASOURCE_USERNAME=courtbook \
  -e SPRING_DATASOURCE_PASSWORD=courtbook_dev \
  courtbook
```

Esas credenciales son los valores por defecto de desarrollo de `compose.yaml`.

En Linux, `host.docker.internal` no existe por defecto: añade `--add-host=host.docker.internal:host-gateway` al `docker run`.

## Principios de arquitectura

1. El dominio es Java puro: ni Spring, ni JPA, ni Lombok. Si quitas Spring del classpath, `domain` y `application` siguen compilando.
2. Los casos de uso son interfaces (puertos de entrada). Sus implementaciones se registran con `@Bean`, nunca con `@Service`.
3. El tiempo se obtiene de un puerto `ClockPort`. Nada de `LocalDateTime.now()` fuera del adaptador.
4. Las entidades JPA solo existen en el adaptador de persistencia.
5. `@Transactional` solo en infraestructura (adaptador o configuración).
6. Cada regla de [05 – Reglas de negocio](docs/05-reglas-negocio.md) tiene al menos un test.

## Documentación

La carpeta `docs/` describe el diseño completo de la fase 1, incluidas las partes que aún no están implementadas.

| Documento | Contenido |
|---|---|
| [00 – Decisiones de producto](docs/00-decisiones.md) | Valores elegidos y por qué |
| [01 – Estructura de carpetas](docs/01-estructura-carpetas.md) | Paquetes, capas y reglas de dependencia |
| [02 – Modelo de dominio](docs/02-modelo-dominio.md) | Agregados, value objects, políticas y puertos |
| [03 – Modelo de base de datos](docs/03-modelo-base-datos.md) | Tablas, relaciones, índices, antisolapes |
| [04 – Contrato de la API](docs/04-contrato-api.md) | Endpoints, payloads y errores |
| [05 – Reglas de negocio](docs/05-reglas-negocio.md) | Reglas y casos límite que deben tener test |
| [06 – Hoja de ruta](docs/06-hoja-de-ruta.md) | Sesiones de 1–2 h con criterios de aceptación |

## Cómo contribuir

1. Haz un fork y crea una rama desde `develop`.
2. Comprueba que `./mvnw verify` pasa.
3. Abre una PR contra `develop` (no contra `main`).

Todas las PR pasan por la CI y necesitan mi aprobación antes de fusionarse.
