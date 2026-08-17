CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id),
    provider VARCHAR(30) NOT NULL,
    provider_transaction_id UUID UNIQUE,
    status VARCHAR(30) NOT NULL,
    amount_gnf BIGINT NOT NULL,
    redirect_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT payments_status_check CHECK (status IN ('CREATED','PENDING','REDIRECTED','SUCCESS','FAILED','CANCELLED','TIMEOUT','REFUNDED')),
    CONSTRAINT payments_amount_check CHECK (amount_gnf > 0)
);

CREATE INDEX payments_order_idx ON payments(order_id, created_at DESC);

CREATE TABLE payment_webhook_events (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(60) NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
