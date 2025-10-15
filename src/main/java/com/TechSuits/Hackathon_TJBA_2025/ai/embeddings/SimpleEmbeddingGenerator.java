package com.TechSuits.Hackathon_TJBA_2025.ai.embeddings;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Implementação simples de gerador de embeddings baseada em hashing.
 * <p>
 * IMPORTANTE: Esta é uma implementação simplificada para testes e desenvolvimento.
 * NÃO deve ser usada em produção, pois não captura significado semântico real.
 * <p>
 * Como funciona:
 * 1. Tokeniza o texto em palavras
 * 2. Para cada palavra, calcula um hash e mapeia para uma posição no vetor
 * 3. Incrementa/decrementa essa posição baseado em outro hash
 * 4. Normaliza o vetor resultante (norma L2 = 1)
 * <p>
 * Limitações:
 * - Não captura sinônimos (ex: "carro" e "automóvel" terão vetores diferentes)
 * - Não captura ordem das palavras (bag-of-words)
 * - Não entende contexto ou nuances semânticas
 * <p>
 * Para produção, substitua por:
 * - Sentence Transformers (paraphrase-multilingual-MiniLM-L12-v2)
 * - APIs de embedding (OpenAI, Cohere)
 * - Modelos BERT fine-tuned para português jurídico
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Service
public class SimpleEmbeddingGenerator implements EmbeddingGenerator {

    private final int dimension;

    /**
     * Construtor que recebe a dimensão do vetor de embedding.
     *
     * @param dimension Dimensão do vetor (padrão: 768, compatível com BERT)
     */
    public SimpleEmbeddingGenerator(@Value("${app.vectors.dimension:768}") int dimension) {
        this.dimension = dimension;
    }

    /**
     * Gera embedding simples baseado em hash de palavras.
     *
     * Processo:
     * 1. Normaliza o texto (lowercase, remove caracteres especiais)
     * 2. Divide em tokens (palavras)
     * 3. Para cada token, calcula hash e distribui no vetor
     * 4. Normaliza o vetor final (norma L2)
     *
     * @param text Texto a ser convertido em embedding
     * @return Vetor de floats normalizado com a dimensão configurada
     */
    @Override
    public float[] embed(String text) {
        // Retorna vetor zero para texto vazio
        if (text == null || text.isBlank()) {
            return new float[dimension];
        }

        float[] vec = new float[dimension];

        // Tokeniza o texto normalizado
        String[] tokens = normalize(text).split("\\s+");

        // Para cada palavra, incrementa uma posição do vetor
        for (String tok : tokens) {
            // Calcula posição no vetor usando hash da palavra
            int idx = positiveHash(tok) % dimension;

            // Calcula sinal (+1 ou -1) usando outro hash
            int sign = ((positiveHash("sig:" + tok) & 1) == 0) ? 1 : -1;

            // Acumula no vetor
            vec[idx] += sign * 1.0f;
        }

        // Normaliza o vetor para ter norma L2 = 1
        l2normalize(vec);

        return vec;
    }

    /**
     * Normaliza texto para processamento uniforme.
     *
     * Remove caracteres não-ASCII, converte para minúsculas e normaliza espaços.
     *
     * @param s Texto bruto
     * @return Texto normalizado
     */
    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\x00-\\x7F]", " ") // Remove caracteres não-ASCII
                .replaceAll("\\n+", " ") // Normaliza quebras de linha
                .trim();
    }

    /**
     * Calcula hash positivo de uma string usando algoritmo FNV-1a.
     *
     * FNV-1a é um algoritmo de hash rápido e com boa distribuição,
     * ideal para distribuir palavras uniformemente no vetor de embedding.
     *
     * @param s String a ser hasheada
     * @return Hash inteiro positivo (0 a Integer.MAX_VALUE)
     */
    private static int positiveHash(String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        int h = 0x811c9dc5; // Valor inicial FNV-1a 32-bit

        for (byte b : bytes) {
            h ^= (b & 0xff);
            h *= 0x01000193; // Primo FNV
        }

        // Garante valor positivo removendo bit de sinal
        return h & 0x7fffffff;
    }

    /**
     * Normaliza vetor para ter norma L2 = 1.
     *
     * A normalização L2 é essencial para buscas por distância cosseno,
     * pois transforma a distância cosseno em produto escalar.
     *
     * @param v Vetor a ser normalizado (modificado in-place)
     */
    private static void l2normalize(float[] v) {
        // Calcula a norma L2 (raiz quadrada da soma dos quadrados)
        double sum = 0.0;
        for (float x : v) sum += x * x;
        double norm = Math.sqrt(sum);

        // Evita divisão por zero para vetores nulos
        if (norm < 1e-6) return;

        // Divide cada componente pela norma
        float inv = (float) (1.0 / norm);
        for (int i = 0; i < v.length; i++) v[i] *= inv;
    }
}
