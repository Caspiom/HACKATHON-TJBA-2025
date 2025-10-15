package com.TechSuits.Hackathon_TJBA_2025.ai.ml;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Vetorizador TF-IDF (Term Frequency - Inverse Document Frequency).
 * <p>
 * Converte texto em vetores numéricos baseados na importância de cada termo:
 * - TF: Frequência do termo no documento
 * - IDF: Raridade do termo no corpus (penaliza palavras comuns)
 * <p>
 * Usado para:
 * - Feature extraction para ML
 * - Similaridade entre documentos
 * - Identificação de termos discriminativos
 *
 * @author TechSuits - Hackathon TJBA 2025
 * @version 1.0
 */
@Component
public class TFIDFVectorizer {

    // Vocabulário: termo -> índice
    private final Map<String, Integer> vocabulary;

    // IDF de cada termo
    private final Map<String, Double> idfScores;

    // Total de documentos no corpus
    private int totalDocuments;

    // Documento frequência: termo -> quantos documentos contêm o termo
    private final Map<String, Integer> documentFrequency;

    // Configurações
    private static final int MIN_TERM_FREQ = 2; // Mínimo de ocorrências no corpus
    private static final int MAX_FEATURES = 5000; // Top N features mais importantes
    private static final Set<String> STOPWORDS = createStopwords();

    public TFIDFVectorizer() {
        this.vocabulary = new HashMap<>();
        this.idfScores = new HashMap<>();
        this.documentFrequency = new HashMap<>();
        this.totalDocuments = 0;
    }

    /**
     * Treina o vetorizador com um corpus de documentos.
     *
     * @param documents Lista de textos para treinar
     */
    public void fit(List<String> documents) {
        this.totalDocuments = documents.size();
        this.documentFrequency.clear();

        // Fase 1: Conta frequência de documentos
        for (String doc : documents) {
            Set<String> uniqueTerms = new HashSet<>(tokenize(doc));
            for (String term : uniqueTerms) {
                documentFrequency.merge(term, 1, Integer::sum);
            }
        }

        // Fase 2: Filtra termos e constrói vocabulário
        List<Map.Entry<String, Integer>> sortedTerms = documentFrequency.entrySet().stream()
                .filter(e -> e.getValue() >= MIN_TERM_FREQ) // Remove termos raros
                .filter(e -> !STOPWORDS.contains(e.getKey())) // Remove stopwords
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(MAX_FEATURES)
                .collect(Collectors.toList());

        this.vocabulary.clear();
        int index = 0;
        for (Map.Entry<String, Integer> entry : sortedTerms) {
            vocabulary.put(entry.getKey(), index++);
        }

        // Fase 3: Calcula IDF para cada termo
        this.idfScores.clear();
        for (String term : vocabulary.keySet()) {
            int df = documentFrequency.getOrDefault(term, 1);
            double idf = Math.log((double) totalDocuments / df) + 1.0;
            idfScores.put(term, idf);
        }
    }

    /**
     * Transforma um documento em vetor TF-IDF.
     *
     * @param document Texto do documento
     * @return Vetor TF-IDF esparso (termo -> score)
     */
    public Map<String, Double> transform(String document) {
        Map<String, Double> tfidf = new HashMap<>();

        // Conta frequência de termos no documento
        List<String> terms = tokenize(document);
        Map<String, Integer> termFreq = new HashMap<>();
        for (String term : terms) {
            if (vocabulary.containsKey(term)) {
                termFreq.merge(term, 1, Integer::sum);
            }
        }

        // Calcula TF-IDF
        int docLength = terms.size();
        for (Map.Entry<String, Integer> entry : termFreq.entrySet()) {
            String term = entry.getKey();
            int freq = entry.getValue();

            // TF normalizado por comprimento do documento
            double tf = (double) freq / docLength;

            // IDF
            double idf = idfScores.getOrDefault(term, 1.0);

            // TF-IDF
            double tfidfScore = tf * idf;
            tfidf.put(term, tfidfScore);
        }

        return tfidf;
    }

    /**
     * Transforma vários documentos de uma vez.
     *
     * @param documents Lista de documentos
     * @return Lista de vetores TF-IDF
     */
    public List<Map<String, Double>> transformBatch(List<String> documents) {
        return documents.stream()
                .map(this::transform)
                .collect(Collectors.toList());
    }

    /**
     * Treina e transforma em um único passo.
     *
     * @param documents Lista de documentos
     * @return Lista de vetores TF-IDF
     */
    public List<Map<String, Double>> fitTransform(List<String> documents) {
        fit(documents);
        return transformBatch(documents);
    }

    /**
     * Extrai os termos mais importantes de um documento.
     *
     * @param document Texto do documento
     * @param topN     Número de termos a retornar
     * @return Lista de termos ordenados por TF-IDF
     */
    public List<String> getTopTerms(String document, int topN) {
        Map<String, Double> tfidf = transform(document);

        return tfidf.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(topN)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /**
     * Calcula similaridade cosseno entre dois vetores TF-IDF.
     *
     * @param vec1 Vetor 1
     * @param vec2 Vetor 2
     * @return Similaridade (0-1)
     */
    public double cosineSimilarity(Map<String, Double> vec1, Map<String, Double> vec2) {
        // Produto escalar
        double dotProduct = 0.0;
        for (String term : vec1.keySet()) {
            if (vec2.containsKey(term)) {
                dotProduct += vec1.get(term) * vec2.get(term);
            }
        }

        // Normas
        double norm1 = Math.sqrt(vec1.values().stream().mapToDouble(v -> v * v).sum());
        double norm2 = Math.sqrt(vec2.values().stream().mapToDouble(v -> v * v).sum());

        if (norm1 == 0.0 || norm2 == 0.0) return 0.0;

        return dotProduct / (norm1 * norm2);
    }

    /**
     * Tokeniza texto em termos.
     *
     * @param text Texto a tokenizar
     * @return Lista de termos normalizados
     */
    private List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        // Normaliza e tokeniza
        String normalized = text.toLowerCase()
                .replaceAll("[^a-záàâãéèêíïóôõöúçñ\\s]", " ") // Remove pontuação
                .replaceAll("\\s+", " ")
                .trim();

        return Arrays.stream(normalized.split("\\s+"))
                .filter(t -> t.length() >= 3) // Mínimo 3 caracteres
                .filter(t -> !STOPWORDS.contains(t))
                .collect(Collectors.toList());
    }

    /**
     * Cria conjunto de stopwords em português.
     */
    private static Set<String> createStopwords() {
        return Set.of(
                // Artigos
                "a", "o", "as", "os", "um", "uma", "uns", "umas",
                // Preposições
                "de", "da", "do", "das", "dos", "em", "no", "na", "nos", "nas",
                "por", "para", "com", "sem", "sob", "sobre",
                // Conjunções
                "e", "ou", "mas", "que", "se", "como", "quando", "onde",
                // Pronomes
                "ele", "ela", "eles", "elas", "este", "esta", "estes", "estas",
                "esse", "essa", "esses", "essas", "aquele", "aquela", "aqueles", "aquelas",
                // Verbos auxiliares comuns
                "ser", "estar", "ter", "haver", "foi", "era", "são", "está",
                // Outros
                "não", "mais", "muito", "bem", "já", "ainda", "também", "só"
        );
    }

    // Getters
    public Map<String, Integer> getVocabulary() {
        return vocabulary;
    }

    public int getVocabularySize() {
        return vocabulary.size();
    }

    public int getTotalDocuments() {
        return totalDocuments;
    }

    public Map<String, Double> getIdfScores() {
        return idfScores;
    }
}

