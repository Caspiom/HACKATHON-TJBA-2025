package com.TechSuits.Hackathon_TJBA_2025.ai.api.dto;

import java.util.List;

/**
 * DTO para resposta de processamento em lote de múltiplos arquivos PDF.
 * <p>
 * Este record contém o resultado consolidado do processamento de uma pasta
 * inteira de documentos PDF, incluindo estatísticas e resultados individuais.
 *
 * @param totalFiles Número total de arquivos PDF encontrados e processados
 * @param results    Lista de resultados individuais para cada arquivo processado
 * @param message    Mensagem descritiva sobre o resultado do processamento (ex: "Processados 5 de 10 PDFs com sucesso")
 * @author TechSuits - Hackathon TJBA 2025
 */
public record BatchResponse(
        int totalFiles,
        List<BatchResultItem> results,
        String message
) {
}
