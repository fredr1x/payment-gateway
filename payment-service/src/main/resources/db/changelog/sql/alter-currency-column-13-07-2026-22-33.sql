--changeset yerdaulet:alter-currency-column-type
ALTER TABLE transfers
ALTER COLUMN currency TYPE VARCHAR(3);
