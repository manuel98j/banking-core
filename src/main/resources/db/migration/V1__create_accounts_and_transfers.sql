-- Accounts and credit transfers of the case study.

CREATE TABLE account (
    iban     VARCHAR(34)    PRIMARY KEY,
    holder   VARCHAR(140)   NOT NULL,
    balance  NUMERIC(19, 2) NOT NULL CHECK (balance >= 0),
    currency VARCHAR(3)     NOT NULL,
    active   BOOLEAN        NOT NULL,
    version  BIGINT         NOT NULL
);

-- The creditor may hold an account at another bank, so creditor_iban has no foreign key.
CREATE TABLE transfer (
    id               UUID           PRIMARY KEY,
    debtor_iban      VARCHAR(34)    NOT NULL REFERENCES account (iban),
    creditor_iban    VARCHAR(34)    NOT NULL,
    amount           NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    fee              NUMERIC(19, 2) NOT NULL CHECK (fee >= 0),
    currency         VARCHAR(3)     NOT NULL,
    remittance_info  VARCHAR(140)   NOT NULL,
    created_at       TIMESTAMP      NOT NULL,
    execution_date   DATE           NOT NULL,
    status           VARCHAR(16)    NOT NULL
        CHECK (status IN ('CREATED', 'AUTHORIZED', 'EXECUTED', 'REJECTED', 'CANCELLED')),
    rejection_reason VARCHAR(255),
    version          BIGINT         NOT NULL
);

-- Supports the daily limit check: the transfers of a debtor within one day.
CREATE INDEX transfer_debtor_created_at_idx ON transfer (debtor_iban, created_at);
