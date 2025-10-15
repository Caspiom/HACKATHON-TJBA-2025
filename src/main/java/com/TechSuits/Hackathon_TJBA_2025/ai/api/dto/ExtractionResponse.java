package com.TechSuits.Hackathon_TJBA_2025.ai.api.dto;

/**
 * DTO para resposta de extração de texto de um único arquivo PDF.
 * <p>
 * Este record encapsula todas as informações resultantes da extração de texto
 * de um documento PDF individual, incluindo metadados e hash para verificação.
 *
 * @param filename   Nome do arquivo PDF processado
 * @param text       Texto completo extraído do PDF
 * @param textLength Tamanho do texto extraído em caracteres
 * @param sha256     Hash SHA-256 do arquivo PDF para verificação de integridade
 * @author TechSuits - Hackathon TJBA 2025
 */
public record ExtractionResponse(
        String filename,
        String text,
        int textLength,
        String sha256
) {
}
