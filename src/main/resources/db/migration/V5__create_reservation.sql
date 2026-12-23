CREATE TABLE reservation (
    id            BINARY(16)    NOT NULL,
    court_id      BINARY(16)    NOT NULL,
    user_id       BINARY(16)    NOT NULL,
    start_at      DATETIME      NOT NULL,
    end_at        DATETIME      NOT NULL,
    price         DECIMAL(8, 2) NOT NULL,
    penalty       DECIMAL(8, 2) NOT NULL DEFAULT 0,
    status        VARCHAR(20)   NOT NULL,
    created_at    DATETIME(6)   NOT NULL,
    cancelled_at  DATETIME(6)   NULL,
    version       BIGINT        NOT NULL DEFAULT 0,
    -- Only CONFIRMED rows get a value, and NULLs never collide in a UNIQUE index: a cancelled slot can be booked again.
    active_marker TINYINT GENERATED ALWAYS AS (CASE WHEN status = 'CONFIRMED' THEN 1 END) STORED,
    CONSTRAINT pk_reservation PRIMARY KEY (id),
    -- R2. The slots of a court are aligned, so two of its reservations overlap only if they start at the same time.
    -- Also serves the availability of a day and the foreign key: its first columns are court_id and start_at.
    CONSTRAINT uk_reservation_court_slot UNIQUE (court_id, start_at, active_marker),
    -- The reservations of a user and how many are active (R4). Also serves the foreign key.
    INDEX idx_reservation_user_status (user_id, status, start_at),
    CONSTRAINT fk_reservation_court FOREIGN KEY (court_id) REFERENCES court (id),
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT ck_reservation_slot CHECK (end_at > start_at),
    CONSTRAINT ck_reservation_status CHECK (status IN ('CONFIRMED', 'CANCELLED'))
);

-- One row per user who has ever booked. BookingQuotaLock raises its version, so that two bookings of one user at the
-- same time cannot both pass the limit of active reservations (R4, doc 03).
CREATE TABLE booking_quota (
    user_id BINARY(16) NOT NULL,
    version BIGINT     NOT NULL DEFAULT 0,
    CONSTRAINT pk_booking_quota PRIMARY KEY (user_id),
    CONSTRAINT fk_booking_quota_user FOREIGN KEY (user_id) REFERENCES app_user (id)
);
