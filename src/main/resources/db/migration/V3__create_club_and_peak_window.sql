CREATE TABLE club (
    id        BINARY(16)   NOT NULL,
    name      VARCHAR(100) NOT NULL,
    address   VARCHAR(255) NOT NULL,
    opens_at  TIME         NOT NULL,
    closes_at TIME         NOT NULL,
    CONSTRAINT pk_club PRIMARY KEY (id),
    CONSTRAINT uk_club_name UNIQUE (name),
    CONSTRAINT ck_club_hours CHECK (closes_at > opens_at)
);

-- One row per day: a Monday-to-Friday window takes five rows.
CREATE TABLE peak_window (
    id          BINARY(16)  NOT NULL,
    club_id     BINARY(16)  NOT NULL,
    day_of_week VARCHAR(10) NOT NULL,
    from_time   TIME        NOT NULL,
    to_time     TIME        NOT NULL,
    CONSTRAINT pk_peak_window PRIMARY KEY (id),
    INDEX idx_peak_window_club (club_id),
    CONSTRAINT fk_peak_window_club FOREIGN KEY (club_id) REFERENCES club (id) ON DELETE CASCADE,
    CONSTRAINT ck_peak_window_day CHECK (day_of_week IN
        ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_peak_window_hours CHECK (to_time > from_time)
);
