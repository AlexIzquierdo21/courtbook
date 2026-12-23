CREATE TABLE court (
    id             BINARY(16)    NOT NULL,
    club_id        BINARY(16)    NOT NULL,
    name           VARCHAR(50)   NOT NULL,
    sport          VARCHAR(10)   NOT NULL,
    slot_minutes   INT           NOT NULL,
    off_peak_price DECIMAL(8, 2) NOT NULL,
    peak_price     DECIMAL(8, 2) NOT NULL,
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_court PRIMARY KEY (id),
    -- Also serves as the index of the foreign key: club_id is its first column.
    CONSTRAINT uk_court_club_name UNIQUE (club_id, name),
    CONSTRAINT fk_court_club FOREIGN KEY (club_id) REFERENCES club (id),
    CONSTRAINT ck_court_sport CHECK (sport IN ('PADEL', 'TENNIS')),
    CONSTRAINT ck_court_slot_minutes CHECK (slot_minutes > 0),
    CONSTRAINT ck_court_prices CHECK (off_peak_price >= 0 AND peak_price >= 0)
);
