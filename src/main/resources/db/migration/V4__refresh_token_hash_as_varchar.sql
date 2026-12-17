-- V3 declaró token_hash como CHAR(64). Se cambia a VARCHAR(64) para coincidir
-- con el tipo que espera Hibernate (ddl-auto: validate). Un SHA-256 en
-- hexadecimal mide siempre 64 caracteres, así que en la práctica no cambia nada.

ALTER TABLE refresh_token ALTER COLUMN token_hash TYPE VARCHAR(64);