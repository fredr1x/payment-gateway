--liquibase formatted sql

--changeset yerdaulet:add-to-account-id-column
ALTER TABLE holds
ADD COLUMN to_account_id UUID NOT NULL;

--changeset yerdaulet:rename-to-from-account-id
ALTER TABLE holds
RENAME COLUMN account_id TO from_account_id;
