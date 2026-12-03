CREATE TABLE admin_invitation (
    id          BINARY(16)   NOT NULL,
    email       VARCHAR(255) NOT NULL,
    token_hash  CHAR(64)     NOT NULL,
    invited_by  BINARY(16)   NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    -- At most one PENDING per email, even with two invitations at once: only PENDING rows get a value,
    -- and NULLs never collide in a UNIQUE index (same trick as reservation.active_marker, doc 03).
    pending_email VARCHAR(255) GENERATED ALWAYS AS (CASE WHEN status = 'PENDING' THEN email END) STORED,
    created_at  DATETIME(6)  NOT NULL,
    expires_at  DATETIME(6)  NOT NULL,
    accepted_at DATETIME(6)  NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_admin_invitation PRIMARY KEY (id),
    CONSTRAINT uk_admin_invitation_token UNIQUE (token_hash),
    CONSTRAINT uk_admin_invitation_pending_email UNIQUE (pending_email),
    CONSTRAINT fk_admin_invitation_invited_by FOREIGN KEY (invited_by) REFERENCES app_user (id),
    CONSTRAINT ck_admin_invitation_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED'))
);

CREATE INDEX idx_admin_invitation_email_status ON admin_invitation (email, status);
