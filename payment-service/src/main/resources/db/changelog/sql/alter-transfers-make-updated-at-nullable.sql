--liquibase formatted sql

--changeset yerdaulet:make-updated-at-nullable
ALTER TABLE transfers
ALTER COLUMN updated_at DROP NOT NULL;
