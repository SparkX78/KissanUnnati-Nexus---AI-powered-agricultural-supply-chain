-- Switch to the compact all-minilm local embedding model (384 dims).
-- Embeddings are derived data; discard old vectors so listings are regenerated consistently.
DROP INDEX IF EXISTS idx_listing_embeddings_cosine;
DELETE FROM listing_embeddings;
ALTER TABLE listing_embeddings ALTER COLUMN embedding TYPE vector(384) USING embedding::vector(384);
CREATE INDEX idx_listing_embeddings_cosine ON listing_embeddings USING hnsw (embedding vector_cosine_ops);
