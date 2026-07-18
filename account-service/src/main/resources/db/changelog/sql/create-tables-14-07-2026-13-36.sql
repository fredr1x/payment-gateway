--liquibase formatted sql

--changeset yerdaulet:create-users-table
CREATE TABLE users
(
    id         UUID PRIMARY KEY,
    email      VARCHAR(256) NOT NULL UNIQUE,
    first_name VARCHAR(128) NOT NULL,
    last_name  VARCHAR(128) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

--changeset yerdaulet:create-accounts-table
CREATE TABLE accounts
(
    id         UUID PRIMARY KEY,
    user_id    UUID REFERENCES users (id) NOT NULL,
    balance    NUMERIC(19, 4)             NOT NULL CHECK (balance >= 0),
    currency   VARCHAR(3)                 NOT NULL DEFAULT 'KZT',
    created_at TIMESTAMP                  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id, currency)
);

--changeset yerdaulet:create-holds-table
CREATE TABLE holds
(
    id          UUID PRIMARY KEY,
    account_id  UUID REFERENCES accounts (id) NOT NULL,
    transfer_id UUID                          NOT NULL,
    amount      NUMERIC(19, 4)                NOT NULL CHECK (amount > 0),
    status      VARCHAR(32)                   NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMP                     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

--changeset yerdaulet:create-outbox-events-table
CREATE TABLE outbox_events
(
    id           UUID PRIMARY KEY,
    event_id     UUID      NOT NULL,
    event_type   TEXT      NOT NULL,
    payload      JSONB     NOT NULL,
    published    BOOLEAN   NOT NULL DEFAULT false,
    retry_count  INT       NOT NULL DEFAULT 0,
    published_at TIMESTAMP,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

--changeset yerdaulet:create-processed-events-table
CREATE TABLE processed_events
(
    event_id      UUID,
    consumer_name TEXT,
    processed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (event_id, consumer_name)
);

--changeset yerdaulet:create-indexes
CREATE INDEX outbox_events_published_idx ON outbox_events (published);
CREATE INDEX processed_events_processed_at_idx ON processed_events (processed_at);
CREATE INDEX holds_status_idx ON holds (status);
CREATE UNIQUE INDEX holds_transfer_id_uidx ON holds (transfer_id);
