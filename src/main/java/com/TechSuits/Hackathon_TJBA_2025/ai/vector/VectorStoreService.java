package com.TechSuits.Hackathon_TJBA_2025.ai.vector;

import com.pgvector.PGvector;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.util.List;
import java.util.UUID;

/**
 * Serviço para gerenciar operações de armazenamento e busca vetorial no PostgreSQL com pgvector.
 * <p>
 * Este serviço fornece a camada de acesso ao banco de dados para:
 * - Inserir/atualizar chunks de jurisprudência com seus embeddings vetoriais
 * - Realizar buscas por similaridade semântica usando distância cosseno
 * - Mapear resultados do banco de dados para objetos Java
 * <p>
 * Utiliza JdbcTemplate para executar SQL nativo, necessário para trabalhar
 * com os operadores especiais do pgvector (<=>, <->, <#>) que não são
 * suportados nativamente pelo JPA.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Service
public class VectorStoreService {

    private final JdbcTemplate jdbc;

    /**
     * Construtor com injeção de dependência do JdbcTemplate.
     *
     * @param jdbc Template JDBC configurado para o banco de dados PostgreSQL
     */
    public VectorStoreService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Insere ou atualiza os metadados de um documento jurídico no banco.
     * <p>
     * Este método salva informações do documento original (PDF) na tabela legal_documents,
     * incluindo o arquivo PDF completo como BLOB para permitir download posterior.
     * <p>
     * Utiliza ON CONFLICT (upsert) para:
     * - Inserir novo documento se não existir
     * - Atualizar metadados se já existir
     *
     * @param documentId UUID único do documento
     * @param filename   Nome do arquivo PDF original
     * @param category   Categoria jurídica detectada
     * @param fullText   Texto completo extraído do PDF
     * @param pdfData    Dados binários do PDF original (pode ser null)
     */
    public void upsertDocument(@NonNull UUID documentId, @NonNull String filename,
                               @NonNull String category, @NonNull String fullText,
                               byte[] pdfData) {
        String sql = "INSERT INTO legal_documents (id, filename, category, full_text, pdf_data, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, NOW(), NOW()) " +
                "ON CONFLICT (id) DO UPDATE SET " +
                "filename = EXCLUDED.filename, " +
                "category = EXCLUDED.category, " +
                "full_text = EXCLUDED.full_text, " +
                "pdf_data = EXCLUDED.pdf_data, " +
                "updated_at = NOW()";

        jdbc.update(con -> {
            var ps = con.prepareStatement(sql);
            ps.setObject(1, documentId);
            ps.setString(2, filename);
            ps.setString(3, category);
            ps.setString(4, fullText);
            ps.setBytes(5, pdfData); // Salva PDF como BLOB
            return ps;
        });
    }

    /**
     * Insere ou atualiza um chunk de jurisprudência no banco de dados.
     *
     * Utiliza a cláusula ON CONFLICT (upsert) para:
     * - Inserir novo registro se o ID não existir
     * - Atualizar categoria, texto e embedding se o ID já existir
     *
     * Isso permite reprocessar documentos sem criar duplicatas.
     *
     * @param id Identificador único do chunk (UUID)
     * @param documentId Identificador do documento original
     * @param chunkIndex Índice sequencial do chunk dentro do documento
     * @param category Categoria jurídica inferida
     * @param text Texto do fragmento
     * @param embedding Vetor de 768 dimensões representando o significado semântico
     */
    public void upsertChunk(@NonNull UUID id, @NonNull UUID documentId, int chunkIndex,
                            @NonNull String category, @NonNull String text, @NonNull float[] embedding) {
        String sql = "INSERT INTO jurisprudence_chunks (id, document_id, chunk_index, category, text, embedding) " +
                "VALUES (?,?,?,?,?,?) " +
                "ON CONFLICT (id) DO UPDATE SET category = EXCLUDED.category, text = EXCLUDED.text, embedding = EXCLUDED.embedding";

        jdbc.update(con -> {
            var ps = con.prepareStatement(sql);
            ps.setObject(1, id);
            ps.setObject(2, documentId);
            ps.setInt(3, chunkIndex);
            ps.setString(4, category);
            ps.setString(5, text);
            // Converte float[] para PGvector antes de enviar ao banco
            ps.setObject(6, new PGvector(embedding));
            return ps;
        });
    }

    /**
     * Realiza busca por similaridade semântica usando embeddings vetoriais.
     *
     * Utiliza o operador de distância cosseno (<=>) do pgvector, que:
     * - Calcula a similaridade entre vetores no espaço de embeddings
     * - É otimizado pelo índice HNSW criado no banco de dados
     * - Retorna resultados ordenados do mais similar ao menos similar
     *
     * A distância cosseno varia de 0 (idêntico) a 2 (completamente diferente).
     * Valores próximos a 0 indicam alta similaridade semântica.
     *
     * @param query Vetor de consulta (embedding da pergunta/termo buscado)
     * @param limit Número máximo de resultados a retornar
     * @return Lista de resultados ordenados por similaridade (mais similar primeiro)
     */
    public List<VectorSearchResult> searchByVector(@NonNull float[] query, int limit) {
        // Usar operador de distância cosseno (<=>) para coincidir com o índice vector_cosine_ops
        String sql = "SELECT id, document_id, chunk_index, category, text, (embedding <=> ?) AS distance " +
                "FROM jurisprudence_chunks ORDER BY embedding <=> ? ASC LIMIT ?";

        return jdbc.query(con -> {
            var ps = con.prepareStatement(sql);
            var qv = new PGvector(query);
            // O operador <=> precisa do vetor duas vezes: uma para SELECT e outra para ORDER BY
            ps.setObject(1, qv);
            ps.setObject(2, qv);
            ps.setInt(3, limit);
            return ps;
        }, mapper());
    }

    /**
     * Cria um RowMapper para converter ResultSet em objetos VectorSearchResult.
     *
     * Extrai cada coluna do resultado SQL e constrói o record correspondente.
     *
     * @return RowMapper configurado para VectorSearchResult
     */
    private RowMapper<VectorSearchResult> mapper() {
        return (@NonNull ResultSet rs, int rowNum) -> new VectorSearchResult(
                (UUID) rs.getObject("id"),
                (UUID) rs.getObject("document_id"),
                rs.getInt("chunk_index"),
                rs.getString("category"),
                rs.getString("text"),
                rs.getDouble("distance")
        );
    }
}
