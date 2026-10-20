CREATE TABLE IF NOT EXISTS token_denylist (
    id bigint NOT NULL PRIMARY KEY,
    jti varchar(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT ux_token_denylist__jti UNIQUE (jti)
);
CREATE INDEX IF NOT EXISTS idx_token_denylist__jti ON token_denylist (jti);
