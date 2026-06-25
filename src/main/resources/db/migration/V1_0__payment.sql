CREATE TABLE payment_transaction (
    id UUID PRIMARY KEY,
    order_number VARCHAR(64) NOT NULL,
    amount DECIMAL(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    payment_status VARCHAR(32) NOT NULL,
    asset_id VARCHAR(255) NOT NULL,
    contract_negotiation_id VARCHAR(255),
    consumer_id VARCHAR(255),
    provider_id VARCHAR(255),
    description VARCHAR(1000),
    redsys_authorisation_code VARCHAR(64),
    redsys_response_code VARCHAR(16),
    merchant_parameters TEXT,
    redirect_url VARCHAR(1024),
    notification_url VARCHAR(1024),
    return_url_ok VARCHAR(1024),
    return_url_ko VARCHAR(1024),
    simulated BOOLEAN NOT NULL DEFAULT FALSE,
    connector_callback_url VARCHAR(1024),
    connector_notified BOOLEAN NOT NULL DEFAULT FALSE,
    connector_notified_at TIMESTAMPTZ,
    connector_notification_error VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_payment_order_number UNIQUE (order_number)
);

CREATE INDEX idx_payment_asset_id ON payment_transaction (asset_id);
CREATE INDEX idx_payment_negotiation_id ON payment_transaction (contract_negotiation_id);
CREATE INDEX idx_payment_status ON payment_transaction (payment_status);
