ALTER TABLE users ALTER COLUMN verification_otp TYPE VARCHAR(100);
ALTER TABLE users ADD COLUMN verification_otp_expires_at TIMESTAMP;
