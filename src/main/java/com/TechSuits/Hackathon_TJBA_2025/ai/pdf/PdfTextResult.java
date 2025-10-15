package com.TechSuits.Hackathon_TJBA_2025.ai.pdf;

import java.nio.file.Path;

/**
 * Record que encapsula o resultado do processamento de um arquivo PDF.
 *
 * Este record contém todas as informações extraídas de um PDF durante o processamento,
 * incluindo texto, metadados e informações sobre sucesso ou falha da operação.
 *
 * O texto pode ser armazenado em duas formas:
 * - Texto plano (útil para processamento imediato e testes)
 * - Texto comprimido com GZIP (recomendado para armazenamento em banco de dados)
 *
 * @param path Caminho do arquivo PDF processado
 * @param extractable Indica se o PDF possui texto extraível (true) ou é apenas imagem (false)
 * @param pageCount Número de páginas do documento PDF
 * @param sha256 Hash SHA-256 do arquivo para verificação de integridade e identificação única
 * @param text Texto completo extraído do PDF (opcional, pode ser null para economizar memória em pipelines)
 * @param gzipText Texto comprimido em formato GZIP (preferível para armazenamento e transmissão)
 * @param error Mensagem de erro caso o processamento tenha falhado (null indica sucesso)
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
public record PdfTextResult(
        Path path,
        boolean extractable,
        int pageCount,
        String sha256,
        String text,
        byte[] gzipText,
        String error
) {
}
