-- Preloaded accounts and the stores each user manages
CREATE TABLE app_user (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    job_title     VARCHAR(80)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE UNIQUE INDEX app_user_email_idx ON app_user (lower(email));

CREATE TABLE store (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name    VARCHAR(120) NOT NULL UNIQUE,
    city    VARCHAR(80)  NOT NULL,
    site_id BIGINT       NOT NULL,                 -- site in b2b-pim
    active  BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE user_store (
    user_id  BIGINT NOT NULL REFERENCES app_user (id),
    store_id BIGINT NOT NULL REFERENCES store (id),
    PRIMARY KEY (user_id, store_id)
);
