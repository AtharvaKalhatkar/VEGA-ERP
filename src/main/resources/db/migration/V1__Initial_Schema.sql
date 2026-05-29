-- V1__Initial_Schema.sql
-- Basic schema for MVP

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE parties (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    gstin VARCHAR(15),
    party_type VARCHAR(20) NOT NULL, -- CUSTOMER, SUPPLIER
    credit_days INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE items (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    hsn_code VARCHAR(20),
    gst_rate DECIMAL(5,2) DEFAULT 0.0,
    base_price DECIMAL(15,2) DEFAULT 0.0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert default admin user (password 'admin' hashed with BCrypt)
INSERT INTO users (username, password_hash, role) VALUES ('admin', '$2a$10$wj6pNosOUQI9CahoCY9t..QjgyPYlEYYCdcGat74K3d/m9xFxN1dO', 'ADMIN');
