-- -------------------------------------------------
--  Table: film
-- -------------------------------------------------
CREATE TABLE film (
    id                UUID PRIMARY KEY,
    title             VARCHAR(300) NOT NULL,
    director          VARCHAR(200),
    production_year   INTEGER,
    size_bytes        BIGINT NOT NULL CHECK (size_bytes <= 1073741824), -- NFR1 ≤ 1 GB
    is_small          BOOLEAN NOT NULL,      -- derived: size < 200 MB
    production_type   INTEGER NOT NULL,      -- 0,1,2 (see DigiKat spec)
    availability      TEXT[] NOT NULL,       -- e.g. {'netflix','youtube'}
    user_rating       VARCHAR(20),           -- mierny, dobry, wybitny
    last_user_rating  TIMESTAMP,
    ranking           INTEGER NOT NULL DEFAULT 0,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);