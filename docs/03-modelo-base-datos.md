# 03 – Modelo de base de datos

MySQL 8.4, InnoDB, `utf8mb4`. Esquema gestionado **solo** por Flyway (`spring.jpa.hibernate.ddl-auto=validate`). Nombres en `snake_case`, tablas en singular.

## Diagrama

```
app_user 1 ──── * reservation * ──── 1 court * ──── 1 club 1 ──── * peak_window
app_user 1 ──── * admin_invitation   (invited_by)
```

## Tablas

### `app_user`
(`user` es palabra reservada; no la uses.)

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BINARY(16) | PK |
| first_name | VARCHAR(100) | NOT NULL |
| last_name | VARCHAR(100) | NOT NULL |
| email | VARCHAR(255) | NOT NULL, UNIQUE (`uk_app_user_email`) |
| password_hash | VARCHAR(100) | NOT NULL (BCrypt son 60 caracteres; deja margen por si cambias de algoritmo) |
| role | VARCHAR(20) | NOT NULL, CHECK in ('PLAYER','ADMIN') |
| version | BIGINT | NOT NULL DEFAULT 0 |
| created_at | DATETIME(6) | NOT NULL |

**`UUID` no es un tipo de MySQL.** Has escrito `UUID` en esta tabla y la migración fallaría. Usa `BINARY(16)`: ocupa 16 bytes, frente a los 36 de `CHAR(36)`. En la entidad, mapea `java.util.UUID` y comprueba con `ddl-auto: validate` que Hibernate lo espera como `binary(16)`. Si no es así, fuérzalo con `@JdbcTypeCode(SqlTypes.BINARY)`. Para consultar a mano en MySQL: `BIN_TO_UUID(id)`. Vale para todas las tablas: todos los ID son `BINARY(16)` (D13).

### `admin_invitation`

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BINARY(16) | PK |
| email | VARCHAR(255) | NOT NULL |
| token_hash | CHAR(64) | NOT NULL, UNIQUE (`uk_admin_invitation_token`) |
| invited_by | BINARY(16) | NOT NULL, FK → app_user(id) |
| status | VARCHAR(20) | NOT NULL, CHECK in ('PENDING','ACCEPTED','REVOKED') |
| pending_email | VARCHAR(255) | **columna generada**: `email` si `status = 'PENDING'`, si no `NULL`. UNIQUE (`uk_admin_invitation_pending_email`) |
| created_at | DATETIME(6) | NOT NULL |
| expires_at | DATETIME(6) | NOT NULL |
| accepted_at | DATETIME(6) | NULL |
| version | BIGINT | NOT NULL DEFAULT 0 |

Índices: `idx_admin_invitation_email_status (email, status)`.

Una sola invitación `PENDING` por email, también con dos invitaciones a la vez: ninguna de las dos encuentra una pendiente que revocar, así que `@Version` no las separa. Lo decide `uk_admin_invitation_pending_email`, con el mismo truco que `active_marker` en `reservation`; la segunda recibe `CONCURRENT_MODIFICATION`. La entidad no mapea la columna.

Por qué el hash y no el token: si alguien lee la BD (un backup, un log de queries), con el hash no puede aceptar la invitación. SHA-256 basta aquí (no BCrypt) porque el token es aleatorio y largo; no hay diccionario contra el que atacar.

Un solo uso con dos usuarios aceptando el mismo token a la vez: lo cubre `@Version`. El segundo commit falla y devuelve `CONCURRENT_MODIFICATION`, y si reintenta recibe `INVITATION_NOT_PENDING`.

### `club`

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BINARY(16) | PK |
| name | VARCHAR(100) | NOT NULL, UNIQUE |
| address | VARCHAR(255) | NOT NULL |
| opens_at | TIME | NOT NULL |
| closes_at | TIME | NOT NULL, CHECK `closes_at > opens_at` |

### `peak_window`

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BINARY(16) | PK |
| club_id | BINARY(16) | NOT NULL, FK → club(id) ON DELETE CASCADE |
| day_of_week | VARCHAR(10) | NOT NULL (`MONDAY`…`SUNDAY`) |
| from_time | TIME | NOT NULL |
| to_time | TIME | NOT NULL, CHECK `to_time > from_time` |

Una fila por día. El `Set<DayOfWeek>` del dominio se aplana en el mapper. Índice: `idx_peak_window_club (club_id)`.

### `court`

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BINARY(16) | PK |
| club_id | BINARY(16) | NOT NULL, FK → club(id) |
| name | VARCHAR(50) | NOT NULL |
| sport | VARCHAR(10) | NOT NULL, CHECK in ('PADEL','TENNIS') |
| slot_minutes | INT | NOT NULL, CHECK > 0 |
| off_peak_price | DECIMAL(8,2) | NOT NULL, CHECK ≥ 0 |
| peak_price | DECIMAL(8,2) | NOT NULL, CHECK ≥ 0 |
| active | BOOLEAN | NOT NULL DEFAULT TRUE |

Restricciones: `uk_court_club_name (club_id, name)`.

### `reservation`

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BINARY(16) | PK |
| court_id | BINARY(16) | NOT NULL, FK → court(id) |
| user_id | BINARY(16) | NOT NULL, FK → app_user(id) |
| start_at | DATETIME | NOT NULL |
| end_at | DATETIME | NOT NULL, CHECK `end_at > start_at` |
| price | DECIMAL(8,2) | NOT NULL |
| penalty | DECIMAL(8,2) | NOT NULL DEFAULT 0 |
| status | VARCHAR(20) | NOT NULL, CHECK in ('CONFIRMED','CANCELLED') |
| created_at | DATETIME(6) | NOT NULL |
| cancelled_at | DATETIME(6) | NULL |
| version | BIGINT | NOT NULL DEFAULT 0 |
| active_marker | TINYINT | **columna generada** (ver abajo) |

Índices:
- `uk_reservation_court_slot (court_id, start_at, active_marker)` — UNIQUE, el antisolapes. También sirve la disponibilidad del día.
- `idx_reservation_user_status (user_id, status, start_at)` — mis reservas y conteo de activas, que no llega a leer la tabla.

No hay un índice `(court_id, start_at)`: con 200.000 reservas, `EXPLAIN` elige el UNIQUE aunque ese otro exista.

## Cómo garantizar que no hay solapes en MySQL

MySQL no tiene restricciones de exclusión (`EXCLUDE USING gist` de PostgreSQL), así que un rango no puede declararse "no solapable". Lo resolvemos con diseño:

1. **Franjas alineadas (D1/D2).** Si todas las reservas de una pista empiezan en la rejilla y duran exactamente `slot_minutes`, dos reservas se solapan **si y solo si** tienen el mismo `start_at`. El problema de rangos se convierte en un problema de igualdad.
2. **Unicidad solo para reservas confirmadas.** Un UNIQUE sobre `(court_id, start_at)` impediría volver a reservar una franja cancelada. Solución: columna generada `active_marker` que vale `1` si `status = 'CONFIRMED'` y `NULL` si no. MySQL permite varios `NULL` en un índice único, así que las canceladas no colisionan y las confirmadas sí.
   Pista: `GENERATED ALWAYS AS (...) STORED`. Busca la sintaxis tú.
3. **Doble validación.** El caso de uso comprueba antes si la franja está libre (error claro y barato). Pero entre la comprobación y el `INSERT` otra transacción puede colarse: el índice es el árbitro final. El adaptador traduce `DataIntegrityViolationException` con ese índice a `SlotAlreadyBookedException` → 409.
4. **Invariante dependiente.** Esto se rompe si un día cambias `slot_minutes` de una pista con reservas futuras. Regla: no se puede cambiar la duración de una pista (no hay endpoint para ello en fase 1). Déjalo documentado.

En Hibernate, `active_marker` se mapea como de solo lectura (`insertable = false, updatable = false`) o directamente no se mapea.

## Bloqueo optimista: dónde y para qué

| Riesgo | Mecanismo |
|---|---|
| Dos usuarios reservan la misma franja a la vez | Índice único (arriba). No es bloqueo optimista; es una restricción. |
| Dos cancelaciones / cancelación y modificación simultáneas de la misma reserva | `@Version` en `reservation`. El segundo `UPDATE` falla → `ConcurrentModificationException` → 409. |
| El mismo usuario lanza 2 reservas en paralelo teniendo 2 activas con máximo 3 | Ambas cuentan 2 y crean la 3.ª y la 4.ª. Solución: `BookingQuotaLock.acquire(userId)` lee (o crea) la fila de `booking_quota` del usuario y le sube la `version` antes de contar, con `UPDATE ... WHERE version = <la leída>`. La segunda transacción espera a la primera, no actualiza ninguna fila y falla → 409; el cliente reintenta y ya recibe `MAX_ACTIVE_RESERVATIONS`. Si las dos crean la fila a la vez, choca la PK y también es un 409. |

Entiende bien el tercer caso: es el que más se pregunta en entrevistas. Hay dos variantes parecidas que no sirven (probadas con hilos en la sesión 13):
- `OPTIMISTIC_FORCE_INCREMENT` sube la versión al hacer commit. Respeta el límite, pero quien pierde ya ha notificado una reserva que se va a deshacer (R8).
- Leer la fila con `SELECT ... FOR UPDATE` no protege: trae la última versión, pero el conteo sigue viendo los datos de la primera lectura de la transacción (`REPEATABLE READ`), y pasan todas.

MySQL también puede cortar una carrera con un interbloqueo, por ejemplo cuando varios reservan a la vez una franja recién cancelada. Es otra forma de perderla: 409 `CONCURRENT_MODIFICATION`.

Por qué una tabla propia y no la `version` de `app_user`: `app_user` es del módulo `user`, y `reservation` no puede tocar el repositorio ni la tabla de otro módulo (doc 01). Además, mezclarías dos motivos de cambio en una misma versión: editar el perfil haría fallar una reserva.

### `booking_quota` (módulo `reservation`)

| Columna | Tipo | Restricciones |
|---|---|---|
| user_id | BINARY(16) | PK, FK → app_user(id) |
| version | BIGINT | NOT NULL DEFAULT 0 |

## Migraciones previstas

| Fichero | Contenido |
|---|---|
| `V1__create_app_user.sql` | `app_user` |
| `V2__create_admin_invitation.sql` | `admin_invitation` |
| `V3__create_club_and_peak_window.sql` | `club`, `peak_window` |
| `V4__create_court.sql` | `court` |
| `V5__create_reservation.sql` | `reservation` + columna generada + índices, y `booking_quota` |

El primer ADMIN **no** va en una migración (D16).

Nunca edites una migración ya aplicada: crea una nueva. Datos de prueba solo en tests, no en migraciones de producción.
