package com.TechSuits.Hackathon_TJBA_2025.ai.api.dto;

/**
 * DTO para representar o resultado de processamento de um único arquivo PDF
 * dentro de um processamento em lote.
 * <p>
 * Este record encapsula informações sobre o sucesso ou falha do processamento
 * de um arquivo individual, incluindo metadados e mensagens de erro quando aplicável.
 *
 * @param filename    Nome do arquivo PDF processado
 * @param extractable Indica se foi possível extrair texto do PDF (true) ou não (false)
 * @param pageCount   Número de páginas do documento PDF
 * @param textLength  Tamanho do texto extraído em caracteres (0 se houve falha)
 * @param sha256      Hash SHA-256 do arquivo para verificação de integridade
 * @param error       Mensagem de erro caso o processamento tenha falhadou (null se sucesso)
 * @author TechSuits - Hackathon TJBA 2025
 */
public record BatchResultItem(
        String filename,
        boolean extractable,
        int pageCount,
        int textLength,
        String sha256,
        String error
) {
}