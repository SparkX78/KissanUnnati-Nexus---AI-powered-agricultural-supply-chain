-- Switch the semantic vector space to the local nomic-embed-text model (768 dims).
-- Existing embeddings are derived data and must be regenerated for the new model.
DROP INDEX IF EXISTS idx_listing_embeddings_cosine;
DELETE FROM listing_embeddings;
ALTER TABLE listing_embeddings ALTER COLUMN embedding TYPE vector(768) USING embedding::vector(768);
CREATE INDEX idx_listing_embeddings_cosine ON listing_embeddings USING hnsw (embedding vector_cosine_ops);
