package com.TechSuits.Hackathon_TJBA_2025.ai.pipeline;

import java.util.ArrayList;
import java.util.List;

/**
 * Utilitário para dividir textos longos em chunks (fragmentos) gerenciáveis.
 * <p>
 * A divisão em chunks é necessária porque:
 * - Modelos de embedding têm limite de tokens (ex: BERT aceita max 512 tokens)
 * - Chunks menores geram embeddings mais focados e precisos
 * - Facilita recuperação de trechos específicos nas buscas
 * - Reduz uso de memória durante processamento
 * <p>
 * A sobreposição (overlap) entre chunks garante que:
 * - Informações próximas ao fim de um chunk não sejam perdidas
 * - Contexto seja mantido entre fragmentos adjacentes
 * - Sentenças cortadas tenham chance de aparecer completas em algum chunk
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
public class TextChunker {

    /**
     * Divide texto em chunks de tamanho máximo com sobreposição opcional.
     *
     * Exemplo:
     * Texto: "ABCDEFGHIJKLMNOP"
     * maxChars: 8, overlap: 3
     * Resultado: ["ABCDEFGH", "FGHIJKLM", "KLMNOP"]
     *
     * A sobreposição garante continuidade entre chunks, útil para:
     * - Capturar contexto que cruza fronteiras de chunks
     * - Evitar perda de informação em pontos de corte
     *
     * @param text Texto completo a ser dividido
     * @param maxChars Tamanho máximo de cada chunk em caracteres
     * @param overlap Número de caracteres sobrepostos entre chunks consecutivos
     * @return Lista de strings, cada uma representando um chunk
     * @throws IllegalArgumentException se maxChars <= 0
     */
    public List<String> chunkByChars(String text, int maxChars, int overlap) {
        List<String> chunks = new ArrayList<>();

        // Retorna lista vazia para texto nulo ou vazio
        if (text == null || text.isBlank()) return chunks;

        // Valida parâmetros
        if (maxChars <= 0) throw new IllegalArgumentException("maxChars must be > 0");
        if (overlap < 0) overlap = 0;

        int start = 0;
        int len = text.length();

        // Itera sobre o texto criando chunks
        while (start < len) {
            // Calcula fim do chunk (não ultrapassa o texto)
            int end = Math.min(len, start + maxChars);

            // Extrai substring para este chunk
            String part = text.substring(start, end);
            chunks.add(part);

            // Se chegou ao fim do texto, para
            if (end >= len) break;

            // Próximo chunk começa com sobreposição
            // Garante que o avanço seja pelo menos 1 para evitar loop infinito
            start = end - Math.min(overlap, end - start);
        }

        return chunks;
    }
}
