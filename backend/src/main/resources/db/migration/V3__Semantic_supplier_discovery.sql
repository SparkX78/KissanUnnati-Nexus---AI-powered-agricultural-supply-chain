-- PostgreSQL 16+ with pgvector available. Embedding model/dimension are recorded per row.
CREATE EXTENSION IF NOT EXISTS vector;
ALTER TABLE produce_listings ADD COLUMN IF NOT EXISTS certified_organic BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE listing_embeddings (
    listing_id BIGINT PRIMARY KEY REFERENCES produce_listings(id) ON DELETE CASCADE,
    model_id VARCHAR(120) NOT NULL,
    dimensions INTEGER NOT NULL,
    content_hash VARCHAR(64) NOT NULL,
    embedding vector(1536) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_listing_embeddings_model ON listing_embeddings(model_id, dimensions);
CREATE INDEX idx_listing_embeddings_cosine ON listing_embeddings USING hnsw (embedding vector_cosine_ops);
