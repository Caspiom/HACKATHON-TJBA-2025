package com.TechSuits.Hackathon_TJBA_2025.ai.api;

import com.TechSuits.Hackathon_TJBA_2025.ai.categorization.RuleBasedCategorizer;
import com.TechSuits.Hackathon_TJBA_2025.ai.pdf.PdfDocumentService;
import com.TechSuits.Hackathon_TJBA_2025.ai.pipeline.DocumentIndexingService;
import com.TechSuits.Hackathon_TJBA_2025.ai.pipeline.TextChunker;
import com.TechSuits.Hackathon_TJBA_2025.config.PdfStorageConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller para validar categorização e preparar TXTs para indexação.
 * <p>
 * FLUXO:
 * 1. PDFs em raw/ → Extração → TXTs em txt/
 * 2. TXTs são categorizados (este controller)
 * 3. TXTs são indexados no banco com vetores
 * 4. PDFs ficam no banco como BLOB para download
 * <p>
 * Fornece endpoints para:
 * - Verificar categorização de TXTs processados
 * - Testar categorização de um TXT específico
 * - Validar se os TXTs estão prontos para indexação
 * - Iniciar indexação em lote dos TXTs
 *
 * @author TechSuits - Hackathon TJBA 2025
 * @version 2.0 - Corrigido para trabalhar com TXTs ao invés de PDFs
 */
@RestController
@RequestMapping("/api/validation")
public class ValidationController {

    private static final Logger log = LoggerFactory.getLogger(ValidationController.class);

    private final PdfDocumentService pdfService;
    private final RuleBasedCategorizer categorizer;
    private final PdfStorageConfig storageConfig;
    private final DocumentIndexingService indexingService;
    private final TextChunker textChunker;

    public ValidationController(
            PdfDocumentService pdfService,
            RuleBasedCategorizer categorizer,
            PdfStorageConfig storageConfig,
            DocumentIndexingService indexingService) {
        this.pdfService = pdfService;
        this.categorizer = categorizer;
        this.storageConfig = storageConfig;
        this.indexingService = indexingService;
        this.textChunker = new TextChunker();
    }

    /**
     * Valida a categorização de um TXT específico.
     * <p>
     * GET /api/validation/test-category?filename=arquivo.txt
     *
     * @param filename Nome do arquivo TXT na pasta txt/
     * @return JSON com o texto, categoria detectada e pontuações
     */
    @GetMapping("/test-category")
    public ResponseEntity<?> testCategory(@RequestParam String filename) {
        try {
            // Lê da pasta txt/ (não mais de processed/)
            Path txtPath = storageConfig.getTxtPath();
            Path filePath = txtPath.resolve(filename);

            if (!Files.exists(filePath)) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Arquivo não encontrado: " + filename));
            }

            // Lê o texto do arquivo TXT
            String text = Files.readString(filePath, StandardCharsets.UTF_8);

            // Categoriza
            RuleBasedCategorizer.CategorizationResult result = categorizer.categorizeDetailed(text);

            // Preview do texto
            String preview = text.length() > 1000 ? text.substring(0, 1000) + "..." : text;

            Map<String, Object> response = new HashMap<>();
            response.put("filename", filename);
            response.put("text_length", text.length());
            response.put("text_preview", preview);
            response.put("categories", result.categories());
            response.put("all_scores", result.scores());
            response.put("is_categorized", !result.categories().isEmpty());

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            log.error("Erro ao processar {}: {}", filename, e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao processar: " + e.getMessage()));
        }
    }

    /**
     * Valida categorização de todos os TXTs processados.
     * <p>
     * IMPORTANTE: Lê TXTs da pasta txt/, NÃO PDFs de processed/
     * <p>
     * GET /api/validation/check-all-categories
     *
     * @return JSON com resumo de categorização de todos os TXTs
     */
    @GetMapping("/check-all-categories")
    public ResponseEntity<?> checkAllCategories() {
        try {
            // Lê da pasta txt/ (corrigido!)
            Path txtPath = storageConfig.getTxtPath();

            if (!Files.exists(txtPath)) {
                log.warn("Pasta txt/ não existe: {}", txtPath);
                return ResponseEntity.ok(Map.of(
                        "message", "Nenhum TXT processado ainda. Execute /api/pdf/process-folder primeiro.",
                        "total_pdfs", 0,
                        "categorized", 0,
                        "not_categorized", 0
                ));
            }

            // Lista todos os TXTs processados
            List<Path> txtFiles;
            try (var stream = Files.list(txtPath)) {
                txtFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".txt"))
                        .collect(Collectors.toList());
            }

            if (txtFiles.isEmpty()) {
                log.warn("Nenhum TXT encontrado em: {}", txtPath);
                return ResponseEntity.ok(Map.of(
                        "message", "Nenhum TXT encontrado. Execute /api/pdf/process-folder primeiro.",
                        "total_pdfs", 0,
                        "categorized", 0,
                        "not_categorized", 0
                ));
            }

            log.info("Categorizando {} arquivos TXT de: {}", txtFiles.size(), txtPath);

            // Categoriza cada TXT
            List<Map<String, Object>> results = txtFiles.stream()
                    .map(filePath -> {
                        Map<String, Object> result = new HashMap<>();
                        String filename = filePath.getFileName().toString();
                        result.put("filename", filename);

                        try {
                            // Lê o texto do TXT
                            String text = Files.readString(filePath, StandardCharsets.UTF_8);

                            // Categoriza com multi-label
                            RuleBasedCategorizer.CategorizationResult catResult =
                                    categorizer.categorizeDetailed(text);

                            result.put("category", catResult.categories().isEmpty() ?
                                    "NENHUMA" : catResult.categories().get(0));
                            result.put("all_categories", catResult.categories());
                            result.put("is_categorized", !catResult.categories().isEmpty());
                            result.put("text_length", text.length());
                            result.put("scores", catResult.scores());
                            result.put("top_3_words", extractTopWords(text, 3));

                            log.debug("TXT {} categorizado como: {}", filename, catResult.categories());

                        } catch (Exception e) {
                            log.error("Erro ao categorizar {}: {}", filename, e.getMessage());
                            result.put("error", e.getMessage());
                            result.put("category", "ERROR");
                            result.put("is_categorized", false);
                        }

                        return result;
                    })
                    .collect(Collectors.toList());

            // Estatísticas de categorização
            Map<String, Long> categoryCount = results.stream()
                    .filter(r -> !r.containsKey("error"))
                    .filter(r -> (Boolean) r.get("is_categorized"))
                    .flatMap(r -> ((List<String>) r.get("all_categories")).stream())
                    .collect(Collectors.groupingBy(
                            cat -> cat,
                            Collectors.counting()
                    ));

            long categorizedCount = results.stream()
                    .filter(r -> !r.containsKey("error"))
                    .filter(r -> (Boolean) r.get("is_categorized"))
                    .count();

            Map<String, Object> response = new HashMap<>();
            response.put("total_pdfs", results.size()); // Mantém nome por compatibilidade
            response.put("categorized", categorizedCount);
            response.put("not_categorized", results.size() - categorizedCount);
            response.put("category_distribution", categoryCount);
            response.put("details", results);

            log.info("Categorização completa: {} de {} TXTs categorizados",
                    categorizedCount, results.size());

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            log.error("Erro ao verificar categorias: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao verificar categorias: " + e.getMessage()));
        }
    }

    /**
     * Verifica se os TXTs estão prontos para indexação.
     * <p>
     * IMPORTANTE: Lê TXTs da pasta txt/, NÃO PDFs!
     * <p>
     * GET /api/validation/ready-for-indexing
     *
     * @return JSON com status de prontidão para indexação
     */
    @GetMapping("/ready-for-indexing")
    public ResponseEntity<?> readyForIndexing() {
        try {
            // Lê da pasta txt/ (corrigido!)
            Path txtPath = storageConfig.getTxtPath();

            if (!Files.exists(txtPath)) {
                return ResponseEntity.ok(Map.of(
                        "ready_for_indexing", false,
                        "reason", "Pasta txt/ não existe. Execute /api/pdf/process-folder primeiro.",
                        "total_pdfs", 0
                ));
            }

            List<Path> txtFiles;
            try (var stream = Files.list(txtPath)) {
                txtFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".txt"))
                        .collect(Collectors.toList());
            }

            if (txtFiles.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "ready_for_indexing", false,
                        "reason", "Nenhum TXT processado. Execute /api/pdf/process-folder primeiro.",
                        "total_pdfs", 0
                ));
            }

            log.info("Verificando prontidão de {} TXTs para indexação", txtFiles.size());

            // Verifica cada TXT
            List<Map<String, Object>> readyList = new ArrayList<>();
            List<Map<String, Object>> notReadyList = new ArrayList<>();

            for (Path filePath : txtFiles) {
                Map<String, Object> fileInfo = new HashMap<>();
                String filename = filePath.getFileName().toString();
                fileInfo.put("filename", filename);

                try {
                    // Lê o texto do TXT
                    String text = Files.readString(filePath, StandardCharsets.UTF_8);

                    // Categoriza
                    RuleBasedCategorizer.CategorizationResult catResult =
                            categorizer.categorizeDetailed(text);

                    // Verifica critérios de prontidão
                    boolean hasText = text.length() > 100;
                    boolean hasCategory = !catResult.categories().isEmpty();
                    boolean isReady = hasText && (hasCategory || text.length() > 500);

                    fileInfo.put("text_length", text.length());
                    fileInfo.put("category", hasCategory ? catResult.categories().get(0) : "NENHUMA");
                    fileInfo.put("all_categories", catResult.categories());
                    fileInfo.put("has_text", hasText);
                    fileInfo.put("has_category", hasCategory);
                    fileInfo.put("ready", isReady);

                    if (isReady) {
                        // Estima chunks
                        List<String> chunks = textChunker.chunkByChars(text, 800, 200);
                        fileInfo.put("estimated_chunks", chunks.size());
                        readyList.add(fileInfo);

                        log.debug("TXT {} pronto: {} chunks estimados", filename, chunks.size());
                    } else {
                        fileInfo.put("reason", hasText ?
                                "Texto muito curto ou sem categoria" : "Sem texto extraível");
                        notReadyList.add(fileInfo);

                        log.warn("TXT {} não está pronto: {}", filename, fileInfo.get("reason"));
                    }

                } catch (Exception e) {
                    log.error("Erro ao verificar {}: {}", filename, e.getMessage());
                    fileInfo.put("error", e.getMessage());
                    fileInfo.put("ready", false);
                    notReadyList.add(fileInfo);
                }
            }

            int estimatedChunks = readyList.stream()
                    .mapToInt(f -> (Integer) f.getOrDefault("estimated_chunks", 0))
                    .sum();

            Map<String, Object> response = new HashMap<>();
            response.put("total_pdfs", txtFiles.size()); // Mantém nome por compatibilidade
            response.put("ready_count", readyList.size());
            response.put("not_ready_count", notReadyList.size());
            response.put("ready_for_indexing", !readyList.isEmpty());
            response.put("ready_files", readyList);
            response.put("not_ready_files", notReadyList);
            response.put("estimated_total_chunks", estimatedChunks);

            log.info("Prontidão: {} de {} TXTs prontos para indexação ({} chunks estimados)",
                    readyList.size(), txtFiles.size(), estimatedChunks);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            log.error("Erro ao verificar prontidão: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao verificar prontidão: " + e.getMessage()));
        }
    }

    /**
     * Inicia a indexação de todos os TXTs prontos.
     * <p>
     * IMPORTANTE: Indexa TXTs da pasta txt/, busca PDFs correspondentes em raw/
     * <p>
     * POST /api/validation/start-indexing
     *
     * @return JSON com resultado da indexação
     */
    @PostMapping("/start-indexing")
    public ResponseEntity<?> startIndexing() {
        try {
            // Lê da pasta txt/ (corrigido!)
            Path txtPath = storageConfig.getTxtPath();
            Path rawPath = storageConfig.getRawPath();

            if (!Files.exists(txtPath)) {
                return ResponseEntity.badRequest().body(Map.of(
                        "error", "Pasta txt/ não existe. Execute /api/pdf/process-folder primeiro."
                ));
            }

            List<Path> txtFiles;
            try (var stream = Files.list(txtPath)) {
                txtFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".txt"))
                        .collect(Collectors.toList());
            }

            if (txtFiles.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "message", "Nenhum TXT para indexar",
                        "total_processed", 0,
                        "success_count", 0
                ));
            }

            log.info("Iniciando indexação de {} TXTs", txtFiles.size());

            // Indexa cada TXT
            List<Map<String, Object>> results = new ArrayList<>();
            int successCount = 0;

            for (Path txtFilePath : txtFiles) {
                Map<String, Object> result = new HashMap<>();
                String txtFilename = txtFilePath.getFileName().toString();
                result.put("filename", txtFilename);

                try {
                    // Lê o texto do TXT
                    String text = Files.readString(txtFilePath, StandardCharsets.UTF_8);

                    // Tenta ler o PDF correspondente (para salvar como BLOB no banco)
                    String pdfFilename = txtFilename.replace(".txt", ".pdf");
                    Path pdfPath = rawPath.resolve(pdfFilename);

                    byte[] pdfData = null;
                    if (Files.exists(pdfPath)) {
                        pdfData = Files.readAllBytes(pdfPath);
                        log.debug("PDF correspondente encontrado: {} ({} bytes)",
                                pdfFilename, pdfData.length);
                    } else {
                        log.warn("PDF correspondente não encontrado: {}. Indexando apenas TXT.",
                                pdfFilename);
                    }

                    // Gera UUID único para o documento
                    UUID docId = UUID.randomUUID();

                    // Indexa o documento (chunk + categorização + embedding + armazenamento)
                    String category = indexingService.indexDocument(
                            docId,
                            text,
                            pdfData,
                            txtFilename.replace(".txt", ".pdf"),
                            800,
                            200
                    );

                    result.put("success", true);
                    result.put("document_id", docId.toString());
                    result.put("category", category);
                    result.put("text_length", text.length());
                    result.put("pdf_included", pdfData != null);

                    successCount++;
                    log.info("TXT {} indexado com sucesso (ID: {})", txtFilename, docId);

                } catch (Exception e) {
                    log.error("Erro ao indexar {}: {}", txtFilename, e.getMessage(), e);
                    result.put("success", false);
                    result.put("error", e.getMessage());
                }

                results.add(result);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("total_processed", results.size());
            response.put("success_count", successCount);
            response.put("failed_count", results.size() - successCount);
            response.put("results", results);
            response.put("message", successCount + " documentos indexados com sucesso");

            log.info("Indexação concluída: {} de {} TXTs indexados com sucesso",
                    successCount, results.size());

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            log.error("Erro ao indexar: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao indexar: " + e.getMessage()));
        }
    }

    /**
     * Extrai as palavras mais frequentes do texto (ignorando stopwords).
     */
    private List<String> extractTopWords(String text, int topN) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }

        // Stopwords comuns do português
        Set<String> stopwords = Set.of(
                "a", "o", "e", "de", "da", "do", "em", "para", "por", "com", "que", "se",
                "os", "as", "dos", "das", "ao", "aos", "à", "às", "um", "uma", "no", "na"
        );

        return Arrays.stream(text.toLowerCase().split("\\W+"))
                .filter(w -> w.length() > 3)
                .filter(w -> !stopwords.contains(w))
                .collect(Collectors.groupingBy(w -> w, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(topN)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }
}
