-- Tabela principal de documentos de jurisprudência
CREATE TABLE IF NOT EXISTS jurisprudence_documents
(
    id              UUID PRIMARY KEY,
    numero_processo VARCHAR(50) UNIQUE,
    data_publicacao DATE,
    orgao_julgador  VARCHAR(200),
    relator         VARCHAR(200),
    classe          VARCHAR(100),
    ementa          TEXT,
    texto_completo  TEXT,
    categoria       VARCHAR(50),
    tipos_caso      TEXT,
    nome_arquivo    VARCHAR(255),
    pdf_path        VARCHAR(500),
    txt_path        VARCHAR(500),
    status          VARCHAR(20),
    citacoes_count  INTEGER                  DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Índices para melhorar performance de consultas
CREATE INDEX IF NOT EXISTS idx_jurisprudence_categoria ON jurisprudence_documents (categoria);
CREATE INDEX IF NOT EXISTS idx_jurisprudence_data_publicacao ON jurisprudence_documents (data_publicacao);
CREATE INDEX IF NOT EXISTS idx_jurisprudence_relator ON jurisprudence_documents (relator);
CREATE INDEX IF NOT EXISTS idx_jurisprudence_orgao_julgador ON jurisprudence_documents (orgao_julgador);
CREATE INDEX IF NOT EXISTS idx_jurisprudence_classe ON jurisprudence_documents (classe);
CREATE INDEX IF NOT EXISTS idx_jurisprudence_status ON jurisprudence_documents (status);
CREATE INDEX IF NOT EXISTS idx_jurisprudence_citacoes ON jurisprudence_documents (citacoes_count DESC);

-- Adiciona relacionamento com chunks
ALTER TABLE jurisprudence_chunks
    ADD CONSTRAINT fk_jurisprudence_document
        FOREIGN KEY (document_id)
            REFERENCES jurisprudence_documents (id)
            ON DELETE CASCADE;

-- Comentários para documentação
COMMENT ON TABLE jurisprudence_documents IS 'Armazena documentos completos de jurisprudência do TJBA';
COMMENT ON COLUMN jurisprudence_documents.numero_processo IS 'Número único do processo no formato CNJ';
COMMENT ON COLUMN jurisprudence_documents.ementa IS 'Resumo oficial do julgado';
COMMENT ON COLUMN jurisprudence_documents.texto_completo IS 'Texto completo extraído do PDF';
COMMENT ON COLUMN jurisprudence_documents.categoria IS 'Categoria principal (penal, cível, trabalhista, etc)';
COMMENT ON COLUMN jurisprudence_documents.tipos_caso IS 'Array JSON com subcategorias/tipos específicos';
COMMENT ON COLUMN jurisprudence_documents.citacoes_count IS 'Quantidade de vezes citado por outras decisões';

