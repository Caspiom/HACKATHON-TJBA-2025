package com.TechSuits.Hackathon_TJBA_2025.ai.vector;

import java.util.UUID;

/**
 * Record que encapsula o resultado de uma busca vetorial por similaridade.
 * <p>
 * Este record contém todas as informações de um chunk de jurisprudência
 * encontrado através de busca semântica, incluindo a métrica de distância
 * que indica quão similar é o resultado à consulta original.
 * <p>
 * Quanto menor a distância, mais similar é o texto ao query de busca:
 * - Distância ~0.0: textos praticamente idênticos semanticamente
 * - Distância ~0.5: textos moderadamente similares
 * - Distância ~1.0 ou mais: textos com pouca similaridade
 *
 * @param id         Identificador único do chunk encontrado
 * @param documentId Identificador do documento original ao qual o chunk pertence
 * @param chunkIndex Índice do chunk dentro do documento (para ordenação)
 * @param category   Categoria jurídica inferida (ex: "ROUBO", "HOMICÍDIO")
 * @param text       Texto completo do fragmento de jurisprudência
 * @param distance   Distância vetorial (menor = mais similar) - calculada usando operador <=> (cosseno)
 * @author TechSuits - Hackathon TJBA 2025
 */
public record VectorSearchResult(
        UUID id,
        UUID documentId,
        int chunkIndex,
        String category,
        String text,
        double distance
) {
}
