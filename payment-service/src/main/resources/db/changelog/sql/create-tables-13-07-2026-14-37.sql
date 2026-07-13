--liquibase formatted sql

--changeset yerdaulet:create-transfers-table
CREATE TABLE transfers
(
    id              UUID PRIMARY KEY,
    from_account_id UUID           NOT NULL,
    to_account_id   UUID           NOT NULL,
    amount          NUMERIC(19, 4) NOT NULL,
    status          VARCHAR(32)    NOT NULL DEFAULT 'INITIATED',
    currency        CHAR(3)        NOT NULL DEFAULT 'KZT',
    failure_reason  TEXT,
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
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
CREATE INDEX transfers_status_idx ON transfers (status);
CREATE INDEX processed_events_processed_at_idx ON processed_events (processed_at);