-- V1__Initial_Schema.sql
-- Initial database schema creation for Kisan Unnati API

-- Users table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(100) UNIQUE NOT NULL,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    company_name VARCHAR(200),
    location VARCHAR(200),
    state VARCHAR(20),
    role VARCHAR(20) NOT NULL,
    is_active BOOLEAN DEFAULT true NOT NULL,
    is_verified BOOLEAN DEFAULT false NOT NULL,
    verification_otp VARCHAR(6),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP,
    CONSTRAINT chk_role CHECK (role IN ('FARMER', 'OWNER', 'PARTNER'))
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_phone ON users(phone);
CREATE INDEX idx_users_role ON users(role);

-- Produce Listings table
CREATE TABLE produce_listings (
    id BIGSERIAL PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    crop VARCHAR(100) NOT NULL,
    variety VARCHAR(100),
    category VARCHAR(20) NOT NULL,
    quantity_available NUMERIC(10,2) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    asking_price NUMERIC(10,2) NOT NULL,
    description VARCHAR(500),
    quality VARCHAR(20) NOT NULL,
    harvest_date DATE NOT NULL,
    available_from DATE NOT NULL,
    location VARCHAR(200),
    status VARCHAR(30) DEFAULT 'AVAILABLE' NOT NULL,
    offers_count INTEGER DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    CONSTRAINT fk_produce_listings_farmer FOREIGN KEY (farmer_id) REFERENCES users(id),
    CONSTRAINT chk_quantity CHECK (quantity_available > 0),
    CONSTRAINT chk_price CHECK (asking_price > 0)
);

CREATE INDEX idx_produce_listings_farmer_id ON produce_listings(farmer_id);
CREATE INDEX idx_produce_listings_status ON produce_listings(status);
CREATE INDEX idx_produce_listings_category ON produce_listings(category);
CREATE INDEX idx_produce_listings_created_at ON produce_listings(created_at);

-- Seller Offers table
CREATE TABLE seller_offers (
    id BIGSERIAL PRIMARY KEY,
    listing_id BIGINT NOT NULL,
    seller_id BIGINT NOT NULL,
    quantity NUMERIC(10,2) NOT NULL,
    offered_price NUMERIC(10,2) NOT NULL,
    total_amount NUMERIC(12,2) NOT NULL,
    message VARCHAR(500),
    delivery_location VARCHAR(200),
    status VARCHAR(20) DEFAULT 'PENDING' NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at TIMESTAMP,
    rejected_at TIMESTAMP,
    CONSTRAINT fk_seller_offers_listing FOREIGN KEY (listing_id) REFERENCES produce_listings(id),
    CONSTRAINT fk_seller_offers_seller FOREIGN KEY (seller_id) REFERENCES users(id)
);

CREATE INDEX idx_seller_offers_listing_id ON seller_offers(listing_id);
CREATE INDEX idx_seller_offers_seller_id ON seller_offers(seller_id);
CREATE INDEX idx_seller_offers_status ON seller_offers(status);
CREATE INDEX idx_seller_offers_created_at ON seller_offers(created_at);

-- Transport Jobs table
CREATE TABLE transport_jobs (
    id BIGSERIAL PRIMARY KEY,
    listing_id BIGINT NOT NULL,
    assigned_to BIGINT,
    quantity NUMERIC(10,2) NOT NULL,
    pickup_location VARCHAR(200),
    drop_location VARCHAR(200),
    scheduled_date DATE NOT NULL,
    payment_amount NUMERIC(12,2) NOT NULL,
    status VARCHAR(20) DEFAULT 'OPEN' NOT NULL,
    vehicle_type VARCHAR(50),
    vehicle_number VARCHAR(50),
    distance VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    picked_up_at TIMESTAMP,
    delivered_at TIMESTAMP,
    CONSTRAINT fk_transport_jobs_listing FOREIGN KEY (listing_id) REFERENCES produce_listings(id),
    CONSTRAINT fk_transport_jobs_partner FOREIGN KEY (assigned_to) REFERENCES users(id)
);

CREATE INDEX idx_transport_jobs_listing_id ON transport_jobs(listing_id);
CREATE INDEX idx_transport_jobs_assigned_to ON transport_jobs(assigned_to);
CREATE INDEX idx_transport_jobs_status ON transport_jobs(status);
CREATE INDEX idx_transport_jobs_created_at ON transport_jobs(created_at);

-- Shipments table
CREATE TABLE shipments (
    id BIGSERIAL PRIMARY KEY,
    transport_job_id BIGINT UNIQUE NOT NULL,
    reference_number VARCHAR(100),
    quantity NUMERIC(10,2) NOT NULL,
    origin VARCHAR(200),
    destination VARCHAR(200),
    status VARCHAR(20) DEFAULT 'PENDING' NOT NULL,
    logistics_partner VARCHAR(100),
    vehicle_number VARCHAR(50),
    dispatch_date DATE NOT NULL,
    expected_delivery DATE NOT NULL,
    actual_delivery DATE,
    buyer_name VARCHAR(200),
    amount NUMERIC(12,2),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_shipments_transport_job FOREIGN KEY (transport_job_id) REFERENCES transport_jobs(id)
);

CREATE INDEX idx_shipments_reference_number ON shipments(reference_number);
CREATE INDEX idx_shipments_status ON shipments(status);
CREATE INDEX idx_shipments_created_at ON shipments(created_at);

-- Market Prices table
CREATE TABLE market_prices (
    id BIGSERIAL PRIMARY KEY,
    crop VARCHAR(100) NOT NULL,
    variety VARCHAR(100),
    price NUMERIC(10,2) NOT NULL,
    unit VARCHAR(20),
    price_change NUMERIC(10,2),
    mandi VARCHAR(100),
    state VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_updated TIMESTAMP
);

CREATE INDEX idx_market_prices_crop ON market_prices(crop);
CREATE INDEX idx_market_prices_mandi ON market_prices(mandi);
CREATE INDEX idx_market_prices_state ON market_prices(state);
