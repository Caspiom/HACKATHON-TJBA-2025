package com.TechSuits.Hackathon_TJBA_2025.ai.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Serviço para processamento em lote de múltiplos arquivos PDF de forma assíncrona.
 * <p>
 * Este serviço coordena o processamento paralelo de múltiplos PDFs utilizando
 * threads assíncronas, permitindo melhor performance ao processar grandes volumes
 * de documentos como jurisprudências do TJBA.
 * <p>
 * A execução assíncrona é configurada através do executor "pdfExecutor" definido
 * em AsyncConfig, que gerencia o pool de threads para processamento paralelo.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Service
public class PdfBatchService {

    private final PdfDocumentService pdfService;

    /**
     * Construtor com injeção de dependência do serviço de processamento individual.
     *
     * @param pdfService Serviço para processar cada PDF individualmente
     */
    public PdfBatchService(PdfDocumentService pdfService) {
        this.pdfService = pdfService;
    }

    /**
     * Processa um único arquivo PDF de forma assíncrona.
     *
     * Este método é executado em uma thread separada do pool "pdfExecutor",
     * permitindo processamento paralelo de múltiplos arquivos. Extrai:
     * - Hash SHA-256 do arquivo
     * - Verificação se tem texto extraível
     * - Texto completo (se disponível)
     * - Versão comprimida do texto (GZIP)
     * - Número de páginas
     *
     * Em caso de erro, retorna um resultado com a mensagem de erro e
     * campos vazios, permitindo que o processamento em lote continue.
     *
     * @param pdfPath Caminho do arquivo PDF a ser processado
     * @return CompletableFuture contendo o resultado do processamento
     */
    @Async("pdfExecutor")
    public CompletableFuture<PdfTextResult> process(Path pdfPath) {
        try {
            // Calcula hash do arquivo para identificação única
            String sha = pdfService.sha256(pdfPath);

            // Verifica se o PDF tem texto extraível (não é só imagem)
            boolean hasText = pdfService.hasExtractableText(pdfPath);

            // Extrai texto apenas se for possível
            String text = hasText ? pdfService.extractFullText(pdfPath) : "";

            // Comprime o texto para economizar espaço
            byte[] gz = pdfService.gzipText(text);

            // Obtém número de páginas do documento
            int pages;
            try (PDDocument doc = Loader.loadPDF(pdfPath.toFile())) {
                pages = doc.getNumberOfPages();
            }

            // Retorna resultado bem-sucedido
            return CompletableFuture.completedFuture(
                    new PdfTextResult(pdfPath, hasText, pages, sha, text, gz, null)
            );
        } catch (Exception ex) {
            // Em caso de erro, retorna resultado com mensagem de erro
            // Isso permite que o processamento em lote continue mesmo com falhas individuais
            return CompletableFuture.completedFuture(
                    new PdfTextResult(pdfPath, false, 0, null, null, null, ex.getMessage())
            );
        }
    }

    /**
     * Processa múltiplos arquivos PDF de forma assíncrona e paralela.
     *
     * Este método coordena o processamento de uma coleção de PDFs:
     * 1. Cria uma tarefa assíncrona para cada arquivo
     * 2. Executa todas as tarefas em paralelo
     * 3. Aguarda a conclusão de todas as tarefas
     * 4. Coleta e retorna todos os resultados
     *
     * O processamento continua mesmo se arquivos individuais falharem,
     * garantindo que todos os documentos sejam tentados.
     *
     * @param pdfPaths Coleção de caminhos dos arquivos PDF a serem processados
     * @return CompletableFuture contendo lista com todos os resultados do processamento
     */
    public CompletableFuture<List<PdfTextResult>> processAllAsync(Collection<Path> pdfPaths) {
        // Cria lista de tarefas assíncronas, uma para cada PDF
        List<CompletableFuture<PdfTextResult>> tasks = new ArrayList<>(pdfPaths.size());
        for (Path p : pdfPaths) {
            tasks.add(process(p));
        }

        // Aguarda todas as tarefas completarem
        return CompletableFuture.allOf(tasks.toArray(new CompletableFuture[0]))
                .thenApply(v -> {
                    // Coleta os resultados de todas as tarefas
                    List<PdfTextResult> results = new ArrayList<>(tasks.size());
                    for (CompletableFuture<PdfTextResult> f : tasks) {
                        results.add(f.join());
                    }

                    // Remove resultados nulos ou cancelados (caso ocorram)
                    results.removeIf(Objects::isNull);

                    return results;
                });
    }
}
