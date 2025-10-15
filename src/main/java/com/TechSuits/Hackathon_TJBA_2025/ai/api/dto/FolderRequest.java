package com.TechSuits.Hackathon_TJBA_2025.ai.api.dto;

/**
 * DTO (Data Transfer Object) para requisição de processamento de pasta contendo PDFs.
 * <p>
 * Este record é utilizado para receber requisições HTTP POST que solicitam
 * o processamento em lote de múltiplos arquivos PDF contidos em uma pasta.
 *
 * @param folderPath Caminho absoluto da pasta contendo os arquivos PDF a serem processados
 * @author TechSuits - Hackathon TJBA 2025
 */
public record FolderRequest(String folderPath) {
}
