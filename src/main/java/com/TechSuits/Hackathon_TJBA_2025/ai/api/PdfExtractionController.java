package com.TechSuits.Hackathon_TJBA_2025.ai.api;

import com.TechSuits.Hackathon_TJBA_2025.ai.api.dto.BatchResponse;
import com.TechSuits.Hackathon_TJBA_2025.ai.api.dto.BatchResultItem;
import com.TechSuits.Hackathon_TJBA_2025.ai.api.dto.ExtractionResponse;
import com.TechSuits.Hackathon_TJBA_2025.ai.api.dto.FolderRequest;
import com.TechSuits.Hackathon_TJBA_2025.ai.pdf.PdfBatchService;
import com.TechSuits.Hackathon_TJBA_2025.ai.pdf.PdfDocumentService;
import com.TechSuits.Hackathon_TJBA_2025.ai.pdf.PdfTextResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Controller REST para gerenciar a extração de texto de documentos PDF.
 *
 * Este controller fornece endpoints para processar arquivos PDF individualmente
 * ou em lote, extraindo texto e metadados. É utilizado principalmente para
 * testar e validar a extração de jurisprudências do TJBA.
 *
 * Endpoints disponíveis:
 * - GET /api/pdf/extract?path={path} - Processa um único arquivo PDF
 * - POST /api/pdf/extract-folder - Processa todos os PDFs de uma pasta e salva TXT
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@RestController
@RequestMapping("/api/pdf")
public class PdfExtractionController {

    private static final Logger log = LoggerFactory.getLogger(PdfExtractionController.class);

    private final PdfDocumentService pdfService;
    private final PdfBatchService batchService;

    @Value("${app.pdfs.txt-path:data/pdfs/txt}")
    private String txtStoragePath;

    @Value("${app.pdfs.raw-path:data/pdfs/raw}")
    private String rawStoragePath;

    /**
     * Construtor com injeção de dependências dos serviços de processamento de PDF.
     *
     * @param pdfService   Serviço para processar PDFs individuais
     * @param batchService Serviço para processar PDFs em lote de forma assíncrona
     */
    public PdfExtractionController(PdfDocumentService pdfService, PdfBatchService batchService) {
        this.pdfService = pdfService;
        this.batchService = batchService;
    }

    /**
     * Extrai texto de um único arquivo PDF.
     *
     * Este endpoint recebe o caminho de um arquivo PDF como parâmetro de query
     * e retorna o texto extraído junto com metadados do documento.
     *
     * Exemplo de uso:
     * GET /api/pdf/extract?path=/home/usuario/documentos/processo123.pdf
     *
     * @param path Caminho absoluto do arquivo PDF a ser processado
     * @return ResponseEntity contendo ExtractionResponse com o texto extraído e metadados,
     *         ou mensagem de erro caso o arquivo não exista ou ocorra falha no processamento
     */
    @GetMapping("/extract")
    public ResponseEntity<?> extractSingle(@RequestParam String path) {
        try {
            // Converte o caminho string em objeto Path
            Path pdfPath = Paths.get(path);

            // Valida se o arquivo existe
            if (!Files.exists(pdfPath)) {
                return ResponseEntity.badRequest().body("Arquivo não encontrado: " + path);
            }

            // Extrai o texto completo do PDF
            String text = pdfService.extractFullText(pdfPath);

            // Calcula o hash SHA-256 para verificação de integridade
            String sha = pdfService.sha256(pdfPath);

            // Retorna resposta com sucesso contendo os dados extraídos
            return ResponseEntity.ok(new ExtractionResponse(
                    pdfPath.getFileName().toString(),
                    text,
                    text.length(),
                    sha
            ));
        } catch (IOException e) {
            // Retorna erro 500 em caso de falha no processamento
            return ResponseEntity.internalServerError().body("Erro ao processar PDF: " + e.getMessage());
        }
    }

    /**
     * Processa todos os arquivos PDF encontrados em uma pasta (incluindo subpastas).
     *
     * Este endpoint é utilizado para processamento em lote de múltiplos documentos,
     * ideal para importar grandes volumes de jurisprudências do TJBA. O processamento
     * é feito de forma assíncrona para melhor performance.
     *
     * IMPORTANTE: Este endpoint SALVA os textos extraídos como arquivos .txt
     *
     * Exemplo de uso:
     * POST /api/pdf/extract-folder
     * Body: { "folderPath": "/home/usuario/jurisprudencias" }
     *
     * @param request Objeto FolderRequest contendo o caminho da pasta a ser processada
     * @return ResponseEntity contendo BatchResponse com estatísticas e resultados individuais,
     *         ou mensagem de erro caso a pasta não exista ou ocorra falha no processamento
     */
    @PostMapping("/extract-folder")
    public ResponseEntity<?> extractFolder(@RequestBody FolderRequest request) {
        try {
            // Converte o caminho string em objeto Path
            Path folder = Paths.get(request.folderPath());

            // Valida se a pasta existe e é realmente um diretório
            if (!Files.exists(folder) || !Files.isDirectory(folder)) {
                return ResponseEntity.badRequest().body("Pasta não encontrada: " + request.folderPath());
            }

            // Busca recursivamente todos os arquivos PDF na pasta e subpastas
            List<Path> pdfFiles;
            try (var stream = Files.walk(folder)) {
                pdfFiles = stream
                        .filter(Files::isRegularFile) // Apenas arquivos regulares
                        .filter(p -> p.toString().toLowerCase().endsWith(".pdf")) // Apenas PDFs
                        .collect(Collectors.toList());
            }

            // Verifica se encontrou algum PDF
            if (pdfFiles.isEmpty()) {
                return ResponseEntity.ok(new BatchResponse(0, List.of(), "Nenhum PDF encontrado"));
            }

            log.info("Processando {} PDFs da pasta: {}", pdfFiles.size(), request.folderPath());

            // Processa todos os PDFs de forma assíncrona e aguarda conclusão
            List<PdfTextResult> results = batchService.processAllAsync(pdfFiles).join();

            // Garante que o diretório de destino existe
            Path txtDir = Paths.get(txtStoragePath);
            Files.createDirectories(txtDir);
            log.info("Salvando textos extraídos em: {}", txtDir.toAbsolutePath());

            // Salva os textos extraídos como arquivos .txt
            int savedCount = 0;
            for (PdfTextResult result : results) {
                if (result.text() != null && !result.text().isEmpty() && result.error() == null) {
                    try {
                        // Gera nome do arquivo TXT baseado no nome do PDF
                        String pdfFileName = result.path().getFileName().toString();
                        String txtFileName = pdfFileName.replaceAll("\\.pdf$", ".txt");
                        Path txtPath = txtDir.resolve(txtFileName);

                        // Salva o texto no arquivo
                        Files.writeString(
                                txtPath,
                                result.text(),
                                StandardCharsets.UTF_8,
                                StandardOpenOption.CREATE,
                                StandardOpenOption.TRUNCATE_EXISTING
                        );

                        log.info("Texto salvo: {} ({} caracteres)", txtFileName, result.text().length());
                        savedCount++;
                    } catch (IOException e) {
                        log.error("Erro ao salvar TXT para {}: {}", result.path().getFileName(), e.getMessage());
                    }
                }
            }

            log.info("Salvos {} arquivos TXT de {} PDFs processados", savedCount, results.size());

            // Converte os resultados internos para DTOs de resposta
            List<BatchResultItem> items = results.stream()
                    .map(r -> new BatchResultItem(
                            r.path().getFileName().toString(),
                            r.extractable(),
                            r.pageCount(),
                            r.text() != null ? r.text().length() : 0,
                            r.sha256(),
                            r.error()
                    ))
                    .collect(Collectors.toList());

            // Calcula estatísticas de sucesso
            long successCount = items.stream().filter(i -> i.error() == null).count();

            // Retorna resposta consolidada com todos os resultados
            return ResponseEntity.ok(new BatchResponse(
                    pdfFiles.size(),
                    items,
                    "Processados " + successCount + " de " + pdfFiles.size() + " PDFs com sucesso. " +
                            savedCount + " arquivos TXT salvos em " + txtStoragePath
            ));

        } catch (IOException e) {
            // Retorna erro 500 em caso de falha no processamento
            log.error("Erro ao processar pasta: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body("Erro ao processar pasta: " + e.getMessage());
        }
    }

    /**
     * Processa todos os PDFs da pasta raw configurada automaticamente.
     * <p>
     * Este endpoint não requer parâmetros - processa automaticamente todos os PDFs
     * encontrados na pasta raw configurada (data/pdfs/raw por padrão).
     * <p>
     * Exemplo de uso:
     * POST /api/pdf/extract-all
     *
     * @return ResponseEntity contendo estatísticas do processamento
     */
    @PostMapping("/extract-all")
    public ResponseEntity<?> extractAllFromRaw() {
        try {
            Path folder = Paths.get(rawStoragePath);

            if (!Files.exists(folder) || !Files.isDirectory(folder)) {
                return ResponseEntity.badRequest().body("Pasta raw não encontrada: " + rawStoragePath);
            }

            List<Path> pdfFiles;
            try (var stream = Files.walk(folder)) {
                pdfFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".pdf"))
                        .collect(Collectors.toList());
            }

            if (pdfFiles.isEmpty()) {
                return ResponseEntity.ok(new BatchResponse(0, List.of(), "Nenhum PDF encontrado na pasta raw"));
            }

            log.info("Processando {} PDFs da pasta raw: {}", pdfFiles.size(), rawStoragePath);

            List<PdfTextResult> results = batchService.processAllAsync(pdfFiles).join();

            Path txtDir = Paths.get(txtStoragePath);
            Files.createDirectories(txtDir);

            int savedCount = 0;
            for (PdfTextResult result : results) {
                if (result.text() != null && !result.text().isEmpty() && result.error() == null) {
                    try {
                        String pdfFileName = result.path().getFileName().toString();
                        String txtFileName = pdfFileName.replaceAll("\\.pdf$", ".txt");
                        Path txtPath = txtDir.resolve(txtFileName);

                        Files.writeString(
                                txtPath,
                                result.text(),
                                StandardCharsets.UTF_8,
                                StandardOpenOption.CREATE,
                                StandardOpenOption.TRUNCATE_EXISTING
                        );

                        log.info("Texto salvo: {} ({} caracteres)", txtFileName, result.text().length());
                        savedCount++;
                    } catch (IOException e) {
                        log.error("Erro ao salvar TXT para {}: {}", result.path().getFileName(), e.getMessage());
                    }
                }
            }

            log.info("Salvos {} arquivos TXT de {} PDFs processados", savedCount, results.size());

            List<BatchResultItem> items = results.stream()
                    .map(r -> new BatchResultItem(
                            r.path().getFileName().toString(),
                            r.extractable(),
                            r.pageCount(),
                            r.text() != null ? r.text().length() : 0,
                            r.sha256(),
                            r.error()
                    ))
                    .collect(Collectors.toList());

            long successCount = items.stream().filter(i -> i.error() == null).count();

            return ResponseEntity.ok(new BatchResponse(
                    pdfFiles.size(),
                    items,
                    String.format("%d PDFs processados com sucesso de %d total", successCount, pdfFiles.size())
            ));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("Erro ao processar PDFs: " + e.getMessage());
        }
    }
}
