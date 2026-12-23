# 06 – Hoja de ruta

Sesiones de 1–2 h. Se avanza **por módulo y de punta a punta**: primero `user` entero (dominio → aplicación → persistencia → REST), después `club` y por último `reservation`. Dentro de cada módulo, de dentro hacia fuera. No pases a la siguiente sesión sin cumplir los criterios de la actual.

**Estado (2026-12-23):** sesiones 0–14 hechas: módulos `user`, `club` y `reservation` cerrados, a falta de los tests de concurrencia y E2E. También están Docker, CI/CD, los manifiestos de Kubernetes y la protección de `main` (ver "Infraestructura"). Siguiente: sesión 15. La revisión del módulo `user` sigue pendiente.

**Definición de hecho (todas las sesiones):** `./mvnw verify` en verde, sin código comentado ni `TODO` sin explicar, uno o varios commits por sesión con mensaje claro (`feat(user): add Email value object`). Me pasas el diff o los commits y lo reviso.

---

## Sesión 0 – Entorno
Objetivo: el proyecto arranca y los tests de Testcontainers pasan.
- Instala JDK 25 y configúralo en IntelliJ.
- `compose.yaml`: renombra base, usuario y contraseña a algo propio (`courtbook`), quita los valores de plantilla.
- Pasa `application.properties` a `application.yaml`; `ddl-auto: validate`, `open-in-view: false`.
- Completa `name` y `description` del `pom.xml`.

Criterios:
- [x] `./mvnw spring-boot:run` arranca y levanta MySQL solo.
- [x] `./mvnw verify` pasa con el test de contexto usando Testcontainers.
- [x] README con la sección "Cómo arrancar" (hoy "Pruébalo en 2 minutos") verificada por ti.

## Sesión 1 – Dominio de `user`
Hecho: User, Email, UserId (UUID), PasswordHash, Role y sus tests. Pendientes que quedaron resueltos:
- `PlainPassword` (reglas de D14, `toString` enmascarado).
- Que `InvalidEmailException` herede de `UserDomainException`, o justifica por qué no.
- Validar el null de `UserId` en el constructor compacto, no en `of`. `UserId.of("x")` no puede lanzar `IllegalArgumentException`: tiene que ser una excepción de dominio.
- `User.createAdmin(...)` e `isAdmin()`.
- Arregla `passwordHashIsNotPrinted` (hoy `toStringNeverExposesTheHash`, en `PasswordHashTest`): compara con el valor real del hash.

Criterios:
- [x] Casos de R7 que son de dominio (contraseña, toString) en verde.
- [x] Ningún import de Spring/JPA en `user.domain`.

## Sesión 2 – Aplicación de `user`: registro
- Interfaces en `user/application/port/in`: `RegisterUserUseCase`, `GetUserQuery` y el record `RegisterUserCommand`.
- Interfaces en `user/application/port/out`: `UserRepository` y `PasswordHasher`.
- Clases en `user/application/usecase`: `RegisterUserService` y `GetUserService`.
- Fakes en `src/test`: repositorio en memoria y un `PasswordHasher` falso (por ejemplo `"hashed:" + plain`).

Criterios:
- [x] Casos de R7 de aplicación (duplicado, siempre PLAYER, se guarda el hash) en verde, sin Spring.
- [x] En `port/in` y `port/out` solo hay interfaces y records.

## Sesión 3 – Persistencia de `user` y BCrypt
- `V1__create_app_user.sql` con `BINARY(16)`.
- `UserEntity`, repositorio Spring Data, mapper y `UserPersistenceAdapter`.
- Añade `spring-security-crypto` (solo esa librería) y escribe `BCryptPasswordHasher`.

Criterios:
- [x] `@DataJpaTest` con Testcontainers: guardar, buscar por id, `existsByEmail` (sin distinguir mayúsculas) y `existsAdmin`.
- [x] El UUID sobrevive a la ida y vuelta: el que guardas es el que lees.
- [x] Test de `BCryptPasswordHasher`: `matches` da true con la buena y false con otra.

## Sesión 4 – Configuración, REST de `user` y errores base
- `UserConfiguration` con los `@Bean` y el decorador transaccional (doc 01).
- `UserController`: `POST /users` y `GET /users/{id}`.
- `GlobalExceptionHandler` en `shared`, con `ProblemDetail` y `code` (por ahora con los errores que ya existen).
- Resolución de `X-User-Id` como UUID, reutilizable por todos los controladores.

Criterios:
- [x] `@WebMvcTest`: 201 con `Location`, 400 con `errors`, 409 `EMAIL_ALREADY_REGISTERED`, y ni rastro de la contraseña en el JSON.
- [x] Cero `@Service`/`@Component` en `user.application`.

## Sesión 5 – Bootstrap del primer ADMIN
- `BootstrapAdminUseCase` y su servicio.
- `AdminBootstrapRunner` (`ApplicationRunner`) en infraestructura, que lee `courtbook.bootstrap.admin.*` con `@ConfigurationProperties`.
- En local, las propiedades por variable de entorno. **No** las pongas con valores en `application.yaml` del repo.

Criterios:
- [x] Todos los casos de R10 en verde: los de lógica con fakes y uno de integración con `@SpringBootTest`.

Decisiones tomadas:
- `User` exige nombre y apellidos y D16 solo configura email y contraseña: el admin de bootstrap se llama `Admin CourtBook`.
- Primero se mira `existsAdmin()` y después se validan las propiedades: con un admin ya creado, unas propiedades viejas o inválidas no rompen el arranque.
- Propiedades a medias o en blanco cuentan como "sin propiedades" (`WARN`). Email o contraseña inválidos, o un email ya registrado como `PLAYER`, paran el arranque.

## Sesión 6 – Invitaciones: dominio y aplicación
- `AdminInvitation`, `InvitationStatus`, `InvitationId`, `InvitationTokenHash` y sus excepciones.
- Puertos `InviteAdminUseCase`, `AcceptAdminInvitationUseCase`, `AdminInvitationRepository`, `InvitationTokenGenerator` e `InvitationNotifier`.
- La caducidad, `invitation-ttl: 72h`, como parámetro de configuración que llega al servicio.

Criterios:
- [x] Todos los casos de R9 excepto el de concurrencia, en verde y sin Spring, con un `ClockPort` fijo.

Decisiones tomadas:
- Al invitar se mira el rol antes que el email: un `PLAYER` recibe `ADMIN_REQUIRED` aunque el email exista, y no averigua qué emails están registrados.
- Al aceptar, la contraseña se valida antes de buscar el token; después, el orden del doc 02 (no existe → caducada/no pendiente → email ya registrado).
- La caducidad llega a `InviteAdminService` como `Duration` en el constructor; la propiedad `invitation-ttl` se cablea en la sesión 7, con el resto de beans.

## Sesión 7 – Invitaciones: persistencia y REST
- `V2__create_admin_invitation.sql`, entidad con `@Version`, adaptador.
- `SecureRandomTokenGenerator` (32 bytes de `SecureRandom`, Base64URL sin padding, hash SHA-256 en hex).
- `LoggingInvitationNotifier`.
- `POST /admin/invitations` y `POST /admin/invitations/accept`.

Criterios:
- [x] Test de integración: el admin de bootstrap invita, se lee el token del notificador espía, se acepta y el nuevo usuario es `ADMIN`.
- [x] En la tabla nunca aparece el token en claro.
- [x] Un `PLAYER` recibe 403 `ADMIN_REQUIRED`.
- [x] Dos aceptaciones simultáneas: un 201 y un 409.

Decisiones tomadas:
- Al aceptar se guarda primero la invitación, con `saveAndFlush`: el `UPDATE ... WHERE version = ?` bloquea la fila y la segunda aceptación espera a la primera y falla con `CONCURRENT_MODIFICATION` (409), como dice el doc 03. Si se guardara antes el usuario, la perdedora chocaría con `uk_app_user_email` y daría `EMAIL_ALREADY_REGISTERED`.
- El test de concurrencia es determinista: un `CyclicBarrier` en `findByTokenHash` (espía) obliga a que las dos peticiones lean la invitación `PENDING` antes de que ninguna escriba. Sin él, la segunda suele llegar tarde y recibe 422 `INVITATION_NOT_PENDING`.
- Dos primeras invitaciones simultáneas al mismo email no tienen fila que revocar, así que `@Version` no las separa. Lo resuelve la columna generada `pending_email` con índice único (doc 03): la segunda recibe `CONCURRENT_MODIFICATION`. Sin ella quedaban dos `PENDING` y las siguientes invitaciones a ese email daban 500.
- `POST /admin/invitations/accept` devuelve `Location: /api/v1/users/{id}`, igual que `POST /users`.

**Aquí el módulo `user` está cerrado.** Pásamelo entero para revisión antes de seguir.

## Sesión 8 – Dominio de `club`
- `Money` en `shared`, `OpeningHours`, `PeakWindow`, `CourtPricing`, `TimeSlot`, `Club`, `Court` y `SlotCalendar`.

Criterios:
- [x] Casos de R1 y `Club.isPeak` con los casos de R5 en verde.

Decisiones tomadas:
- `TimeSlot` vive en `club`, no en `reservation`: lo genera `SlotCalendar`, y `club` no puede depender de `reservation` (doc 01). `reservation` sí puede usarlo desde `club`.
- `SlotCalendar.isValidSlot` devuelve un `boolean`, como dice el doc 02. El error `INVALID_SLOT` de R1 lo lanzará el caso de uso de la sesión 12.
- `Money` rechaza más de 2 decimales en vez de redondear: solo `percentage` redondea (`HALF_UP`).

## Sesión 9 – `club`: aplicación y persistencia
- Casos de uso de club y pista (los de admin reciben `requesterId` y usan `GetUserQuery`).
- `V3__create_club_and_peak_window.sql` y `V4__create_court.sql`, entidades y adaptadores.

Criterios:
- [x] Tests de aplicación con fakes, incluido `ADMIN_REQUIRED`.
- [x] `@DataJpaTest` de club con sus ventanas punta y de pista.

Decisiones tomadas:
- El nombre repetido de un club o de una pista lo detecta solo el índice único, y el adaptador lo traduce a `CLUB_NAME_ALREADY_EXISTS` o `COURT_NAME_ALREADY_EXISTS`. Así cubre también dos altas simultáneas. MySQL no distingue mayúsculas ni tildes: "Pádel" y "padel" son el mismo nombre.
- Al leer un club, las filas de `peak_window` con el mismo horario vuelven a juntarse en una sola `PeakWindow`, de lunes a domingo.
- Los clubes y las pistas se listan por nombre: con UUID aleatorios, el orden de la tabla es arbitrario.
- Listar las pistas de un club que no existe devuelve una lista vacía: el doc 04 solo prevé un 200.

## Sesión 10 – REST de `club`
- `ClubConfiguration` con los `@Bean` y los decoradores transaccionales, como en la sesión 4.
- Endpoints de clubes y pistas.

Criterios:
- [x] `@WebMvcTest` por endpoint: 201, 400, 403 y 404.

Decisiones tomadas:
- `peakWindows` es obligatorio al crear un club, aunque puede ir vacío. D7 da unas ventanas por defecto, pero aplicarlas sin que nadie las pida subiría precios por sorpresa.
- Las horas van como `HH:mm` en la petición y en la respuesta. Con segundos, 400.
- Los días y el deporte van por su nombre. Un número da 400: Jackson lo aceptaba contando desde 0, así que `1` era martes. Un entero con decimales (`90.5`) también da 400, en lugar de recortarse.
- `POST /clubs/{clubId}/courts` no devuelve `Location`: el contrato no tiene un `GET` de una sola pista.

## Sesión 11 – Dominio de `reservation`
- `Reservation`, `BookingRules`, `PricingPolicy` y `CancellationPolicy`. Añade a `TimeSlot` (en `club` desde la sesión 8) los métodos del doc 02 que necesites.

Criterios:
- [x] Casos de R5 y R6 en verde con la hora fija, menos los tres que necesitan más capas (ver abajo).
- [x] `Reservation` sin setters públicos.

Decisiones tomadas:
- `TimeSlot` se queda como estaba: nada usa los métodos que preveía el doc 02. La antelación la calcula `CancellationPolicy`, en horas reales: sin convertir a `Europe/Madrid`, fallaba por una hora cuando cambia la hora.
- Solo se puede cancelar una reserva activa: R4 y R6 piden lo mismo, `CONFIRMED` y sin empezar, así que `cancel` usa `isActive`.
- `BookingRules` rechaza valores imposibles, como una penalización del 150 %. Así una mala configuración fallará al arrancar y no al cancelar.
- Pasan a la sesión 12 dos casos de R6 (reserva ajena y franja libre tras cancelar) y a la 13 uno de R5 (precio congelado).

## Sesión 12 – `reservation`: casos de uso
- `CreateReservation`, `CancelReservation`, `GetAvailability`, `ListUserReservations` y `GetReservation`, con fakes. Sigue el flujo del doc 02.
- Añade antes `GetCourtQuery` en `club`: ese flujo lo usa y todavía no existe.

Criterios:
- [x] R2, R3 y R4 (sin los de concurrencia) y R8 en verde, sin Spring.
- [x] De R6: cancelar una reserva ajena da `RESERVATION_NOT_FOUND`, y tras cancelar la franja vuelve a salir libre.

Decisiones tomadas:
- Disponibilidad: una fecha pasada devuelve sus franjas con `available: false`, y solo una demasiado lejana da 422. Una pista desactivada sale sin franjas libres.
- La antelación máxima se cuenta en días, no en horas: el día 14 se puede reservar entero.
- Que una reserva ajena responda como inexistente está solo en `GetReservationService`; cancelar pasa por ahí.
- Una notificación fallida se registra con `System.Logger`, que es Java puro y llega al log de Spring Boot.
- `GetCourtQuery` ya tiene su `@Bean` en `ClubConfiguration`.

## Sesión 13 – `reservation`: persistencia y antisolapes
- `V5__create_reservation.sql` con la columna generada y los índices, el adaptador, la traducción de la violación del índice, `@Version` y `BookingQuotaLock` con su tabla `booking_quota`.

Criterios:
- [x] Dos `CONFIRMED` iguales dan la excepción de dominio. Cancelar y volver a reservar la misma franja funciona.
- [x] De R5: cambiar en la BD el precio de la pista no altera las reservas que ya existen.
- [x] `EXPLAIN` de la disponibilidad y de `countActiveByUser` usando índice (pega la salida en el commit).

Decisiones tomadas:
- `BookingQuotaLock` sube la versión en el momento, no al hacer commit como preveía el doc 03: quien pierde la carrera falla antes de notificar.
- Un interbloqueo de MySQL es una carrera perdida: también da 409 `CONCURRENT_MODIFICATION`.
- Sobra `idx_reservation_court_start`: la disponibilidad usa el índice único (doc 03).
- `start_at` y `end_at` no pasan por `java.sql.Timestamp`: con la JVM en hora de Madrid, la franja de las 02:00 del cambio de hora de marzo se guardaba como la de las 03:00.

## Sesión 14 – REST de `reservation` y errores completos
- Añade antes lo que el doc 01 prevé y ninguna sesión nombraba: `ReservationConfiguration` con sus decoradores, `BookingRulesProperties` y `LoggingNotificationAdapter`.
- Endpoints de disponibilidad y reservas. Completa `GlobalExceptionHandler` con todos los códigos.

Criterios:
- [x] El contrato del doc 04 se cumple campo a campo.
- [x] Cada código de error tiene un test que comprueba el status y el `code`.

Decisiones tomadas:
- La disponibilidad la sirve `reservation`, aunque la ruta empiece por `/courts`: es el único módulo que sabe qué está reservado.
- Una fecha con zona da 400. JavaScript manda la hora en UTC (`toISOString()`) y Jackson le quitaba la `Z`: se reservaba esa misma hora, pero de Madrid.
- Al reservar, primero se mira si la fecha está demasiado lejos y después si la franja existe. Al revés, calcular el final de una franja del año 999999999 daba un 500.
- La API no mira `Accept`: siempre responde JSON. Spring lo comprobaba después del commit, así que un `Accept: application/xml` recibía un 406 con la reserva ya guardada. Vale para todos los módulos.
- Si falta una clave de `courtbook.booking-rules`, la aplicación no arranca. Un `int` se leía como 0: cancelar tarde salía gratis sin que nadie lo notara.
- La hora actual se recorta a microsegundos, como las columnas. En Linux trae nanosegundos: el `POST` respondía un `createdAt` y el `GET`, otro.

## Sesión 15 – Concurrencia
- `@SpringBootTest` con Testcontainers, `ExecutorService` y `CountDownLatch`.

Criterios:
- [ ] 10 hilos sobre la misma franja: un 201, nueve 409 y una sola fila `CONFIRMED`.
- [ ] Usuario con 2 reservas activas que lanza 2 peticiones a la vez: como mucho 3 activas al final.
- [ ] Explica en 3 líneas por qué queda cubierto cada caso.

## Sesión 16 – E2E y pulido
- Un flujo completo: bootstrap del admin, invitación, el admin crea club y pista, un jugador se registra, consulta la disponibilidad, reserva y cancela con y sin penalización.
- Completa los ejemplos de `curl` del README: ya están los de usuarios e invitaciones; faltan los de clubes, pistas, disponibilidad y reservas.

## Sesión 17 (opcional) – Test de arquitectura
- ArchUnit: sin Spring ni JPA en `domain`/`application`, sin ciclos entre módulos, y nadie toca la `infrastructure` de otro módulo.

## Infraestructura (fuera de las sesiones)
- [x] Imagen Docker (2026-11-30): `Dockerfile` multi-stage.
- [x] CI/CD (2026-11-30): los PR y los push a `develop` y `main` pasan `./mvnw verify`. Cada push a `main` publica además la imagen en GHCR; no se despliega en ningún servidor.
- [x] Manifiestos de Kubernetes para kind (2026-12-18), en `k8s/`. El Secret `mysql-secret` no está en el repo: hay que crearlo aparte. MySQL no tiene volumen: si se recrea el pod, se pierden los datos.
- [x] `main` protegida (2026-12-23): solo acepta PR desde `develop` con `build` en verde.

---

## Fase 2 – Login con email y contraseña
- Spring Security + JWT. `POST /auth/login` usa `PasswordHasher.matches`.
- `X-User-Id` desaparece y el usuario sale del token. `ADMIN_REQUIRED` pasa a resolverse con la autorización de Security.

## Fase 3 – Login con Google
- Puerto `ExternalIdentityVerifier` en `user.application.port.out`: `verify(String idToken) → ExternalIdentity(provider, subject, email, emailVerified)`. Su adaptador, `GoogleIdentityVerifier`, valida el ID token de Google.
- Nueva tabla `user_external_identity (user_id, provider, subject)` con UNIQUE `(provider, subject)`. Identifica al usuario por `subject`, nunca solo por el email.
- `password_hash` pasa a ser nullable (un usuario solo de Google no tiene contraseña), y esa invariante se mueve al dominio: el usuario debe tener contraseña o al menos una identidad externa.
- Decide entonces si un admin puede entrar con Google.

## Más adelante
- Notificaciones tras el commit (eventos o outbox) y email real.
- OpenAPI/Swagger.
