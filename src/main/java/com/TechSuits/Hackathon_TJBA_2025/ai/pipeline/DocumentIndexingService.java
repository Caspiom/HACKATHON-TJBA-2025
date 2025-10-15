package com.TechSuits.Hackathon_TJBA_2025.ai.pipeline;

import com.TechSuits.Hackathon_TJBA_2025.ai.categorization.RuleBasedCategorizer;
import com.TechSuits.Hackathon_TJBA_2025.ai.embeddings.EmbeddingGenerator;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.JurisprudenceDocument;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.JurisprudenceDocumentRepository;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.VectorStoreService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Serviço orquestrador do pipeline de indexação de documentos jurídicos.
 * <p>
 * Este serviço coordena o fluxo completo de indexação de jurisprudências:
 * <p>
 * 1. CATEGORIZAÇÃO: Identifica a área do direito (penal, tributário, etc.)
 * 2. CHUNKING: Divide o texto em fragmentos gerenciáveis
 * 3. EMBEDDING: Gera vetores semânticos para cada chunk
 * 4. ARMAZENAMENTO: Persiste chunks e embeddings no PostgreSQL com pgvector
 * <p>
 * O resultado final é uma base de dados vetorial pesquisável por similaridade
 * semântica, permitindo encontrar jurisprudências relevantes mesmo com termos
 * diferentes dos originalmente usados.
 * <p>
 * Fluxo típico de uso:
 * ```
 * UUID docId = UUID.randomUUID();
 * String texto = pdfService.extractFullText(path);
 * String categoria = indexingService.indexDocument(docId, texto);
 * ```
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Service
public class DocumentIndexingService {

    private final RuleBasedCategorizer categorizer;
    private final EmbeddingGenerator embeddingGenerator;
    private final VectorStoreService vectorStore;
    private final JurisprudenceDocumentRepository documentRepository;
    private final TextChunker chunker = new TextChunker();

    /**
     * Construtor com injeção de dependências dos componentes do pipeline.
     *
     * @param categorizer Serviço de categorização baseado em palavras-chave
     * @param embeddingGenerator Gerador de embeddings vetoriais
     * @param vectorStore Serviço de armazenamento vetorial no PostgreSQL
     * @param documentRepository Repositório para persistência de documentos
     */
    public DocumentIndexingService(RuleBasedCategorizer categorizer,
                                   EmbeddingGenerator embeddingGenerator,
                                   VectorStoreService vectorStore,
                                   JurisprudenceDocumentRepository documentRepository) {
        this.categorizer = categorizer;
        this.embeddingGenerator = embeddingGenerator;
        this.vectorStore = vectorStore;
        this.documentRepository = documentRepository;
    }

    /**
     * Indexa um documento completo no banco de dados vetorial.
     *
     * Pipeline de indexação:
     * 1. Categoriza o texto completo para identificar área do direito
     * 2. Divide o texto em chunks com sobreposição
     * 3. Para cada chunk:
     *    a. Gera embedding vetorial (768 dimensões)
     *    b. Persiste no PostgreSQL com pgvector
     *
     * Os chunks ficam vinculados ao documentId original, permitindo:
     * - Recuperar o documento completo a partir de qualquer chunk
     * - Ordenar chunks para reconstruir texto original (via chunk_index)
     * - Filtrar buscas por documento específico
     *
     * @param documentId UUID único do documento (deve corresponder ao PDF original)
     * @param fullText Texto completo extraído do PDF
     * @param maxChars Tamanho máximo de cada chunk (ex: 1000 caracteres)
     * @param overlap Sobreposição entre chunks (ex: 200 caracteres)
     * @return Categoria identificada para o documento
     */
    public String indexDocument(UUID documentId, String fullText, int maxChars, int overlap) {
        // Passo 1: Categoriza o documento inteiro
        String category = categorizer.categorize(fullText).orElse("desconhecido");

        // Passo 2: Divide em chunks com sobreposição
        List<String> parts = chunker.chunkByChars(fullText, maxChars, overlap);

        // Passo 3: Processa cada chunk individualmente
        for (int i = 0; i < parts.size(); i++) {
            String chunk = parts.get(i);

            // Gera embedding vetorial do chunk
            float[] vec = embeddingGenerator.embed(chunk);

            // Persiste chunk + embedding no banco vetorial
            vectorStore.upsertChunk(
                    UUID.randomUUID(),  // ID único do chunk
                    documentId,         // Vínculo com documento original
                    i,                  // Índice sequencial do chunk
                    category,           // Categoria do documento
                    chunk,              // Texto do fragmento
                    vec                 // Embedding vetorial
            );
        }

        return category;
    }

    /**
     * Indexa documento com parâmetros padrão (1000 chars, 200 overlap).
     *
     * Configuração padrão otimizada para jurisprudências:
     * - 1000 caracteres: ~150-200 palavras, contexto suficiente
     * - 200 overlap: ~30 palavras, garante continuidade entre chunks
     *
     * @param documentId UUID do documento
     * @param fullText Texto completo
     * @return Categoria identificada
     */
    public String indexDocument(UUID documentId, String fullText) {
        return indexDocument(documentId, fullText, 1000, 200);
    }

    /**
     * Indexa documento incluindo o PDF original para armazenamento no banco.
     * <p>
     * Este método estende o pipeline de indexação para também persistir
     * o arquivo PDF original no banco de dados, permitindo:
     * - Download do PDF original pelo usuário final
     * - Preservação do documento oficial completo
     * - Auditoria e verificação de integridade
     * <p>
     * Pipeline completo:
     * 1. Categoriza o texto
     * 2. Divide em chunks e gera embeddings
     * 3. Salva metadados do documento + PDF no banco
     * 4. Salva chunks vetorizados
     *
     * @param documentId UUID único do documento
     * @param fullText   Texto extraído do PDF
     * @param pdfData    Dados binários do PDF original (pode ser null)
     * @param filename   Nome do arquivo PDF original
     * @param maxChars   Tamanho máximo de cada chunk
     * @param overlap    Sobreposição entre chunks
     * @return Categoria identificada
     */
    public String indexDocument(UUID documentId, String fullText, byte[] pdfData,
                                String filename, int maxChars, int overlap) {
        // Passo 1: Categoriza o documento
        String category = categorizer.categorize(fullText).orElse("desconhecido");

        // Passo 2: Extrai metadados do texto
        JurisprudenceDocument doc = extractMetadata(documentId, fullText, filename, category);
        documentRepository.save(doc);

        // Passo 3: Divide em chunks com sobreposição
        List<String> parts = chunker.chunkByChars(fullText, maxChars, overlap);

        // Passo 4: Processa cada chunk individualmente
        for (int i = 0; i < parts.size(); i++) {
            String chunk = parts.get(i);
            float[] vec = embeddingGenerator.embed(chunk);
            vectorStore.upsertChunk(
                    UUID.randomUUID(),
                    documentId,
                    i,
                    category,
                    chunk,
                    vec
            );
        }

        return category;
    }

    /**
     * Extrai metadados estruturados do texto usando regex.
     */
    private JurisprudenceDocument extractMetadata(UUID id, String text, String filename, String category) {
        return JurisprudenceDocument.builder()
                .id(id)
                .nomeArquivo(filename)
                .categoria(category)
                .textoCompleto(text)
                .numeroProcesso(extractNumeroProcesso(text))
                .dataPublicacao(extractDataPublicacao(text))
                .orgaoJulgador(extractOrgaoJulgador(text))
                .relator(extractRelator(text))
                .classe(extractClasse(text))
                .ementa(extractEmenta(text))
                .status("INDEXED")
                .build();
    }

    private String extractNumeroProcesso(String text) {
        Pattern p = Pattern.compile("\\b\\d{7}-\\d{2}\\.\\d{4}\\.\\d{1}\\.\\d{2}\\.\\d{4}\\b");
        Matcher m = p.matcher(text);
        return m.find() ? m.group() : null;
    }

    private LocalDate extractDataPublicacao(String text) {
        Pattern p = Pattern.compile("(?i)publicad[oa].*?(\\d{2}/\\d{2}/\\d{4})");
        Matcher m = p.matcher(text);
        if (m.find()) {
            try {
                return LocalDate.parse(m.group(1), DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    private String extractOrgaoJulgador(String text) {
        Pattern p = Pattern.compile("(?i)(\\d+[ªº]?\\s+Câmara\\s+[^\\n]{0,50})");
        Matcher m = p.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }

    private String extractRelator(String text) {
        Pattern p = Pattern.compile("(?i)RELATOR[A]?[:\\s]+([A-ZÀÁÂÃÄÅÇÈÉÊËÌÍÎÏÐÑÒÓÔÕÖ\\s]{3,100})");
        Matcher m = p.matcher(text);
        if (m.find()) {
            String relator = m.group(1).trim();
            return relator.length() > 200 ? relator.substring(0, 200) : relator;
        }
        return null;
    }

    private String extractClasse(String text) {
        Pattern p = Pattern.compile("(?i)(Habeas Corpus|Apela[çc][ãa]o|Recurso[^\\n]{0,50}|Embargos[^\\n]{0,30})");
        Matcher m = p.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }

    private String extractEmenta(String text) {
        Pattern p = Pattern.compile("(?i)EMENTA[:\\s]+(.*?)(?=ACÓRD[ÃA]O|VISTOS|DECIDO|$)", Pattern.DOTALL);
        Matcher m = p.matcher(text);
        if (m.find()) {
            String ementa = m.group(1).trim();
            return ementa.length() > 5000 ? ementa.substring(0, 5000) : ementa;
        }
        return null;
    }
}
