package com.TechSuits.Hackathon_TJBA_2025.ai.api;

import com.TechSuits.Hackathon_TJBA_2025.ai.pdf.PdfDocumentService;
import com.TechSuits.Hackathon_TJBA_2025.config.PdfStorageConfig;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Controller de teste para validar funcionalidades básicas de extração de PDFs.
 * <p>
 * Este controller fornece endpoints simplificados para testar rapidamente
 * a extração de texto sem precisar configurar caminhos complexos.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@RestController
@RequestMapping("/api/test")
public class TestController {

    private final PdfDocumentService pdfService;
    private final PdfStorageConfig storageConfig;

    public TestController(PdfDocumentService pdfService, PdfStorageConfig storageConfig) {
        this.pdfService = pdfService;
        this.storageConfig = storageConfig;
    }

    /**
     * Endpoint de health check para verificar se o serviço está rodando.
     * <p>
     * GET /api/test/health
     *
     * @return Status da aplicação
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "PDF Extraction Service");
        response.put("version", "1.0.0-MVP");
        return ResponseEntity.ok(response);
    }

    /**
     * Endpoint para fazer upload de um PDF e extrair seu texto.
     * <p>
     * POST /api/test/upload
     * Content-Type: multipart/form-data
     * Body: file = [arquivo PDF]
     *
     * @param file Arquivo PDF enviado via multipart
     * @return JSON com o texto extraído e metadados
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadAndExtract(@RequestParam("file") MultipartFile file) {
        try {
            // Valida se é um arquivo PDF
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Arquivo vazio"));
            }

            String filename = file.getOriginalFilename();
            if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Arquivo deve ser um PDF"));
            }

            // Salva temporariamente o arquivo
            Path tempDir = Paths.get(System.getProperty("java.io.tmpdir"));
            Path tempFile = Files.createTempFile(tempDir, "upload_", ".pdf");
            file.transferTo(tempFile);

            try {
                // Extrai o texto
                String text = pdfService.extractFullText(tempFile);
                String sha = pdfService.sha256(tempFile);
                boolean hasText = pdfService.hasExtractableText(tempFile);

                // Monta resposta
                Map<String, Object> response = new HashMap<>();
                response.put("filename", filename);
                response.put("size_bytes", file.getSize());
                response.put("extractable", hasText);
                response.put("text_preview", text.length() > 500 ? text.substring(0, 500) + "..." : text);
                response.put("text_full_length", text.length());
                response.put("sha256", sha);
                response.put("text_full", text); // Texto completo

                return ResponseEntity.ok(response);

            } finally {
                // Remove arquivo temporário
                Files.deleteIfExists(tempFile);
            }

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao processar PDF: " + e.getMessage()));
        }
    }

    /**
     * Endpoint simplificado para extrair texto de um arquivo do sistema.
     * <p>
     * GET /api/test/extract?path=/caminho/completo/arquivo.pdf
     *
     * @param path Caminho absoluto do arquivo PDF
     * @return JSON com preview e estatísticas do texto extraído
     */
    @GetMapping("/extract-simple")
    public ResponseEntity<?> extractSimple(@RequestParam String path) {
        try {
            Path pdfPath = Paths.get(path);

            if (!Files.exists(pdfPath)) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Arquivo não encontrado: " + path));
            }

            // Extrai informações
            String text = pdfService.extractFullText(pdfPath);
            String sha = pdfService.sha256(pdfPath);
            boolean hasText = pdfService.hasExtractableText(pdfPath);

            // Estatísticas simples
            String[] lines = text.split("\n");
            String[] words = text.split("\\s+");

            Map<String, Object> response = new HashMap<>();
            response.put("filename", pdfPath.getFileName().toString());
            response.put("path", path);
            response.put("extractable", hasText);
            response.put("sha256", sha);

            // Estatísticas
            Map<String, Integer> stats = new HashMap<>();
            stats.put("characters", text.length());
            stats.put("lines", lines.length);
            stats.put("words", words.length);
            response.put("statistics", stats);

            // Preview (primeiras 10 linhas)
            StringBuilder preview = new StringBuilder();
            for (int i = 0; i < Math.min(10, lines.length); i++) {
                preview.append(lines[i]).append("\n");
            }
            response.put("preview", preview.toString());

            // Adiciona campo para texto completo (pode ser grande)
            response.put("full_text_available", true);
            response.put("note", "Use /api/pdf/extract para obter o texto completo");

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao processar PDF: " + e.getMessage()));
        }
    }

    /**
     * Lista exemplos de uso dos endpoints.
     * <p>
     * GET /api/test/examples
     *
     * @return Exemplos de comandos curl para testar
     */
    @GetMapping("/examples")
    public ResponseEntity<Map<String, Object>> examples() {
        Map<String, Object> response = new HashMap<>();

        response.put("description", "Exemplos de uso da API de extração de PDFs");

        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("health", "curl http://localhost:8080/api/test/health");
        endpoints.put("upload", "curl -X POST -F 'file=@/caminho/arquivo.pdf' http://localhost:8080/api/test/upload");
        endpoints.put("extract_simple", "curl 'http://localhost:8080/api/test/extract-simple?path=/caminho/completo/arquivo.pdf'");
        endpoints.put("extract_full", "curl 'http://localhost:8080/api/pdf/extract?path=/caminho/completo/arquivo.pdf'");
        endpoints.put("extract_folder", "curl -X POST -H 'Content-Type: application/json' -d '{\"folderPath\":\"/caminho/pasta\"}' http://localhost:8080/api/pdf/extract-folder");

        response.put("examples", endpoints);

        Map<String, String> notes = new HashMap<>();
        notes.put("paths", "Use caminhos absolutos, não relativos");
        notes.put("upload", "Máximo 10MB por arquivo (configurável)");
        notes.put("formats", "Apenas PDFs com texto extraível (não escaneados sem OCR)");

        response.put("notes", notes);

        return ResponseEntity.ok(response);
    }

    /**
     * Lista todos os PDFs pendentes na pasta raw.
     * <p>
     * GET /api/test/queue-status
     *
     * @return JSON com lista de PDFs aguardando processamento
     */
    @GetMapping("/queue-status")
    public ResponseEntity<?> queueStatus() {
        try {
            Path rawPath = storageConfig.getRawPath();

            if (!Files.exists(rawPath)) {
                Files.createDirectories(rawPath);
            }

            List<Map<String, Object>> pendingFiles;
            try (var stream = Files.list(rawPath)) {
                pendingFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".pdf"))
                        .map(p -> {
                            try {
                                Map<String, Object> fileInfo = new HashMap<>();
                                fileInfo.put("filename", p.getFileName().toString());
                                fileInfo.put("size_bytes", Files.size(p));
                                fileInfo.put("modified", Files.getLastModifiedTime(p).toString());
                                return fileInfo;
                            } catch (IOException e) {
                                Map<String, Object> fileInfo = new HashMap<>();
                                fileInfo.put("filename", p.getFileName().toString());
                                fileInfo.put("error", e.getMessage());
                                return fileInfo;
                            }
                        })
                        .collect(Collectors.toList());
            }

            Map<String, Object> response = new HashMap<>();
            response.put("raw_path", rawPath.toAbsolutePath().toString());
            response.put("pending_count", pendingFiles.size());
            response.put("pending_files", pendingFiles);

            return ResponseEntity.ok(response);
        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao listar fila: " + e.getMessage()));
        }
    }

    /**
     * Processa todos os PDFs da pasta raw.
     * <p>
     * POST /api/test/process-queue
     *
     * @return JSON com resultados do processamento
     */
    @PostMapping("/process-queue")
    public ResponseEntity<?> processQueue() {
        try {
            Path rawPath = storageConfig.getRawPath();
            Path processedPath = storageConfig.getProcessedPath();
            Path failedPath = storageConfig.getFailedPath();

            // Cria diretórios se não existirem
            Files.createDirectories(rawPath);
            Files.createDirectories(processedPath);
            Files.createDirectories(failedPath);

            // Lista todos os PDFs
            List<Path> pdfFiles;
            try (var stream = Files.list(rawPath)) {
                pdfFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".pdf"))
                        .collect(Collectors.toList());
            }

            if (pdfFiles.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "message", "Nenhum PDF na fila",
                        "processed", 0,
                        "failed", 0
                ));
            }

            // Processa cada PDF
            List<Map<String, Object>> results = pdfFiles.stream()
                    .map(pdfPath -> {
                        Map<String, Object> result = new HashMap<>();
                        result.put("filename", pdfPath.getFileName().toString());

                        try {
                            // Extrai texto
                            String text = pdfService.extractFullText(pdfPath);
                            String sha = pdfService.sha256(pdfPath);

                            result.put("success", true);
                            result.put("text_length", text.length());
                            result.put("sha256", sha);
                            result.put("text_preview", text.length() > 200 ?
                                    text.substring(0, 200) + "..." : text);

                            // Move para processed
                            String timestamp = LocalDateTime.now().format(
                                    DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                            String newName = timestamp + "_" + pdfPath.getFileName().toString();
                            Path targetPath = processedPath.resolve(newName);
                            Files.move(pdfPath, targetPath, StandardCopyOption.REPLACE_EXISTING);

                            result.put("moved_to", "processed/" + newName);

                        } catch (Exception e) {
                            result.put("success", false);
                            result.put("error", e.getMessage());

                            // Move para failed
                            try {
                                String timestamp = LocalDateTime.now().format(
                                        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
                                String newName = timestamp + "_" + pdfPath.getFileName().toString();
                                Path targetPath = failedPath.resolve(newName);
                                Files.move(pdfPath, targetPath, StandardCopyOption.REPLACE_EXISTING);
                                result.put("moved_to", "failed/" + newName);
                            } catch (IOException moveError) {
                                result.put("move_error", moveError.getMessage());
                            }
                        }

                        return result;
                    })
                    .collect(Collectors.toList());

            long successCount = results.stream().filter(r -> (Boolean) r.get("success")).count();
            long failCount = results.size() - successCount;

            Map<String, Object> response = new HashMap<>();
            response.put("total_processed", results.size());
            response.put("success_count", successCount);
            response.put("failed_count", failCount);
            response.put("results", results);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao processar fila: " + e.getMessage()));
        }
    }

    /**
     * Adiciona um PDF à fila via upload.
     * <p>
     * POST /api/test/add-to-queue
     * Content-Type: multipart/form-data
     *
     * @param file Arquivo PDF a ser adicionado à fila
     * @return Confirmação de adição à fila
     */
    @PostMapping("/add-to-queue")
    public ResponseEntity<?> addToQueue(@RequestParam("file") MultipartFile file) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Arquivo vazio"));
            }

            String filename = file.getOriginalFilename();
            if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
                return ResponseEntity.badRequest().body(Map.of("error", "Arquivo deve ser um PDF"));
            }

            Path rawPath = storageConfig.getRawPath();
            Files.createDirectories(rawPath);

            // Adiciona timestamp para evitar conflitos
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String newFilename = timestamp + "_" + filename;
            Path targetPath = rawPath.resolve(newFilename);

            // Salva o arquivo
            file.transferTo(targetPath);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "PDF adicionado à fila com sucesso");
            response.put("filename", newFilename);
            response.put("size_bytes", file.getSize());
            response.put("queue_path", rawPath.toAbsolutePath().toString());

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao adicionar à fila: " + e.getMessage()));
        }
    }

    /**
     * Retorna informações sobre as pastas de armazenamento.
     * <p>
     * GET /api/test/storage-info
     *
     * @return JSON com informações das pastas
     */
    @GetMapping("/storage-info")
    public ResponseEntity<Map<String, Object>> storageInfo() {
        Map<String, Object> response = new HashMap<>();

        try {
            Path rawPath = storageConfig.getRawPath();
            Path processedPath = storageConfig.getProcessedPath();
            Path failedPath = storageConfig.getFailedPath();

            // Cria diretórios se não existirem
            Files.createDirectories(rawPath);
            Files.createDirectories(processedPath);
            Files.createDirectories(failedPath);

            // Conta arquivos em cada pasta
            long rawCount = countPdfs(rawPath);
            long processedCount = countPdfs(processedPath);
            long failedCount = countPdfs(failedPath);

            Map<String, Object> paths = new HashMap<>();
            paths.put("raw", Map.of(
                    "path", rawPath.toAbsolutePath().toString(),
                    "count", rawCount,
                    "description", "PDFs aguardando processamento"
            ));
            paths.put("processed", Map.of(
                    "path", processedPath.toAbsolutePath().toString(),
                    "count", processedCount,
                    "description", "PDFs processados com sucesso"
            ));
            paths.put("failed", Map.of(
                    "path", failedPath.toAbsolutePath().toString(),
                    "count", failedCount,
                    "description", "PDFs com falha no processamento"
            ));

            response.put("storage_paths", paths);
            response.put("total_pdfs", rawCount + processedCount + failedCount);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            response.put("error", "Erro ao obter informações: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Conta quantos PDFs existem em uma pasta.
     */
    private long countPdfs(Path path) throws IOException {
        if (!Files.exists(path)) {
            return 0;
        }
        try (var stream = Files.list(path)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().toLowerCase().endsWith(".pdf"))
                    .count();
        }
    }
}
