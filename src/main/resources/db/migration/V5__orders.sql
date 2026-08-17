CREATE TABLE orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    reference VARCHAR(32) NOT NULL UNIQUE,
    idempotency_key UUID NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_PAYMENT',
    delivery_mode VARCHAR(30) NOT NULL,
    recipient_name VARCHAR(200) NOT NULL,
    recipient_phone VARCHAR(32) NOT NULL,
    city VARCHAR(120),
    district VARCHAR(160),
    address_line TEXT,
    delivery_notes TEXT,
    subtotal_gnf BIGINT NOT NULL,
    delivery_fee_gnf BIGINT NOT NULL,
    total_gnf BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT orders_status_check CHECK (status IN ('PENDING_PAYMENT','CONFIRMED','PREPARING','SHIPPED','DELIVERED','CANCELLED')),
    CONSTRAINT orders_delivery_check CHECK (delivery_mode IN ('HOME_DELIVERY','PICKUP'))
);

CREATE TABLE order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id),
    product_name VARCHAR(200) NOT NULL,
    unit_price_gnf BIGINT NOT NULL,
    quantity INTEGER NOT NULL,
    line_total_gnf BIGINT NOT NULL,
    CONSTRAINT order_items_quantity_check CHECK (quantity > 0)
);

CREATE INDEX orders_user_idx ON orders(user_id, created_at DESC);
CREATE INDEX order_items_order_idx ON order_items(order_id);
