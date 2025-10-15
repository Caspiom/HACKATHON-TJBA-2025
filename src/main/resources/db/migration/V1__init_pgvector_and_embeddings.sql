-- Enable pgvector extension (requires superuser rights or pre-enabled by DBA)
CREATE EXTENSION IF NOT EXISTS vector;

-- Core table to store embeddings of jurisprudence chunks
-- Adjust dimension as needed (default 768). If you change it, update application.yml property app.vectors.dimension.
CREATE TABLE IF NOT EXISTS jurisprudence_chunks
(
    id          UUID PRIMARY KEY,
    document_id UUID        NOT NULL,
    chunk_index INTEGER     NOT NULL,
    category    VARCHAR(80),
    text        TEXT        NOT NULL,
    embedding   vector(768) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Useful indexes
CREATE INDEX IF NOT EXISTS jurisprudence_chunks_doc_idx ON jurisprudence_chunks (document_id);
CREATE INDEX IF NOT EXISTS jurisprudence_chunks_cat_idx ON jurisprudence_chunks (category);

-- Vector index for ANN search (cosine distance)
-- Ensure statistics are up-to-date and tune lists according to dataset size
CREATE INDEX IF NOT EXISTS jurisprudence_chunks_vec_idx
    ON jurisprudence_chunks USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);

