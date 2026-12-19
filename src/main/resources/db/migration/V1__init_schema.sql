-- Lookup table mapping bank account IBANs to internal customer IDs.
-- Required because incoming Kafka transaction events carry the IBAN rather than the customer ID.
CREATE TABLE account_owners (
    iban VARCHAR(34) PRIMARY KEY,
    customer_id VARCHAR(50) NOT NULL
);

-- Core ledger table storing normalized money account transactions ingested from Kafka.
-- NUMERIC(19, 4) prevents binary floating-point rounding errors on monetary amounts.
CREATE TABLE transactions (
    id VARCHAR(64) PRIMARY KEY,
    customer_id VARCHAR(50) NOT NULL,
    iban VARCHAR(34) NOT NULL,
    amount NUMERIC(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    value_date DATE NOT NULL,
    description TEXT
);

-- Composite B-Tree index supporting fast paginated lookups per customer and calendar month.
CREATE INDEX idx_tx_customer_date ON transactions (customer_id, value_date DESC);

-- Seed reference accounts for local development and manual testing.
INSERT INTO account_owners (iban, customer_id) VALUES
    ('CH93-0000-0000-0000-0000-0', 'P-0123456789'),
    ('GB29-NWBK-6016-1331-9268-1', 'P-0123456789');
