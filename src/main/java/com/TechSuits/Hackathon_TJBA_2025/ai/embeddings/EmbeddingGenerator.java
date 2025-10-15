package com.TechSuits.Hackathon_TJBA_2025.ai.embeddings;

/**
 * Interface para geradores de embeddings vetoriais de texto.
 * <p>
 * Embeddings são representações vetoriais de texto que capturam significado semântico.
 * Textos com significados similares terão vetores próximos no espaço de embeddings.
 * <p>
 * Esta interface permite trocar facilmente entre diferentes implementações:
 * - SimpleEmbeddingGenerator: implementação básica para testes (hash-based)
 * - Implementações futuras: modelos de linguagem (BERT, Sentence Transformers, etc.)
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
public interface EmbeddingGenerator {
    /**
     * Gera um vetor de embeddings para o texto fornecido.
     *
     * O vetor resultante deve ter dimensão fixa (tipicamente 768 para modelos BERT)
     * e ser normalizado (norma L2 = 1) para buscas por distância cosseno.
     *
     * Implementações reais devem usar modelos de linguagem treinados (BERT, RoBERTa,
     * Sentence-BERT) ou APIs de embedding (OpenAI, Cohere, etc.).
     *
     * @param text Texto a ser convertido em embedding
     * @return Array de floats representando o vetor de embedding (dimensão fixa)
     */
    float[] embed(String text);
}
