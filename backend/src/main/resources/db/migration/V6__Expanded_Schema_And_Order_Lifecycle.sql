-- V6__Expanded_Schema_And_Order_Lifecycle.sql
-- Expand user roles, shipment statuses, timeline audit events, and genuine market data attributes

-- 1. Expand User Role constraint
ALTER TABLE users DROP CONSTRAINT IF EXISTS chk_role;
ALTER TABLE users ADD CONSTRAINT chk_role CHECK (role IN ('FARMER', 'OWNER', 'BUYER', 'PARTNER', 'LOGISTICS_PARTNER', 'TRANSPORTER', 'ADMIN'));

-- 2. Expand Shipment status and telemetry fields
ALTER TABLE shipments ALTER COLUMN status TYPE VARCHAR(40);
ALTER TABLE shipments ADD COLUMN IF NOT EXISTS current_lat NUMERIC(10,6);
ALTER TABLE shipments ADD COLUMN IF NOT EXISTS current_lng NUMERIC(10,6);
ALTER TABLE shipments ADD COLUMN IF NOT EXISTS estimated_hours_remaining NUMERIC(5,2);
ALTER TABLE shipments ADD COLUMN IF NOT EXISTS route_summary VARCHAR(500);

-- 3. Create Shipment Events audit history table
CREATE TABLE IF NOT EXISTS shipment_events (
    id BIGSERIAL PRIMARY KEY,
    shipment_id BIGINT NOT NULL,
    status VARCHAR(40) NOT NULL,
    location VARCHAR(200),
    latitude NUMERIC(10,6),
    longitude NUMERIC(10,6),
    description VARCHAR(500),
    event_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_shipment_events_shipment FOREIGN KEY (shipment_id) REFERENCES shipments(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_shipment_events_shipment_id ON shipment_events(shipment_id);
CREATE INDEX IF NOT EXISTS idx_shipment_events_event_time ON shipment_events(event_time);

-- 4. Expand Market Prices with AGMARKNET attributes
ALTER TABLE market_prices ADD COLUMN IF NOT EXISTS district VARCHAR(100);
ALTER TABLE market_prices ADD COLUMN IF NOT EXISTS min_price NUMERIC(10,2);
ALTER TABLE market_prices ADD COLUMN IF NOT EXISTS max_price NUMERIC(10,2);
ALTER TABLE market_prices ADD COLUMN IF NOT EXISTS modal_price NUMERIC(10,2);
ALTER TABLE market_prices ADD COLUMN IF NOT EXISTS source VARCHAR(100) DEFAULT 'AGMARKNET';
ALTER TABLE market_prices ADD COLUMN IF NOT EXISTS arrival_date DATE;

CREATE INDEX IF NOT EXISTS idx_market_prices_district ON market_prices(district);
CREATE INDEX IF NOT EXISTS idx_market_prices_arrival_date ON market_prices(arrival_date);
