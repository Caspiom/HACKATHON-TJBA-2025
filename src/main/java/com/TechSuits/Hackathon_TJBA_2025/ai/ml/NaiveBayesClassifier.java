package com.TechSuits.Hackathon_TJBA_2025.ai.ml;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Classificador Naive Bayes Multi-label para categorização de documentos jurídicos.
 * <p>
 * Características:
 * - Probabilístico: Retorna probabilidades para cada categoria
 * - Multi-label: Suporta múltiplas categorias por documento
 * - Incremental: Pode ser re-treinado com novos dados
 * - Rápido: Treino e predição em milissegundos
 * <p>
 * Funciona bem com:
 * - Textos jurídicos com vocabulário específico
 * - Categorias baseadas em palavras-chave
 * - Datasets pequenos a médios (100-100k documentos)
 *
 * @author TechSuits - Hackathon TJBA 2025
 * @version 1.0
 */
@Component
public class NaiveBayesClassifier {

    // Prior: P(categoria)
    private final Map<String, Double> classPriors;

    // Likelihood: P(termo|categoria)
    private final Map<String, Map<String, Double>> featureProbabilities;

    // Contagens para treino incremental
    private final Map<String, Integer> classCounts;
    private final Map<String, Map<String, Integer>> featureCounts;
    private int totalDocuments;

    // Suavização de Laplace
    private static final double ALPHA = 1.0;

    public NaiveBayesClassifier() {
        this.classPriors = new HashMap<>();
        this.featureProbabilities = new HashMap<>();
        this.classCounts = new HashMap<>();
        this.featureCounts = new HashMap<>();
        this.totalDocuments = 0;
    }

    /**
     * Treina o classificador com dados rotulados.
     *
     * @param documents Lista de vetores TF-IDF
     * @param labels    Lista de categorias (pode ser multi-label: ["penal", "roubo"])
     */
    public void fit(List<Map<String, Double>> documents, List<Set<String>> labels) {
        if (documents.size() != labels.size()) {
            throw new IllegalArgumentException("Documentos e labels devem ter o mesmo tamanho");
        }

        // Reset
        this.classCounts.clear();
        this.featureCounts.clear();
        this.totalDocuments = documents.size();

        // Fase 1: Conta ocorrências
        for (int i = 0; i < documents.size(); i++) {
            Map<String, Double> doc = documents.get(i);
            Set<String> docLabels = labels.get(i);

            for (String label : docLabels) {
                // Incrementa contagem da classe
                classCounts.merge(label, 1, Integer::sum);

                // Inicializa feature counts se necessário
                featureCounts.putIfAbsent(label, new HashMap<>());
                Map<String, Integer> labelFeatures = featureCounts.get(label);

                // Conta features para esta classe
                for (String feature : doc.keySet()) {
                    labelFeatures.merge(feature, 1, Integer::sum);
                }
            }
        }

        // Fase 2: Calcula probabilidades
        calculateProbabilities();
    }

    /**
     * Calcula priors e likelihoods.
     */
    private void calculateProbabilities() {
        // Prior: P(classe) = count(classe) / total_docs
        classPriors.clear();
        for (Map.Entry<String, Integer> entry : classCounts.entrySet()) {
            String label = entry.getKey();
            int count = entry.getValue();
            classPriors.put(label, (double) count / totalDocuments);
        }

        // Likelihood: P(feature|classe) com suavização de Laplace
        featureProbabilities.clear();
        for (String label : classCounts.keySet()) {
            Map<String, Integer> labelFeatures = featureCounts.get(label);
            Map<String, Double> probs = new HashMap<>();

            // Total de features nesta classe
            int totalFeatures = labelFeatures.values().stream().mapToInt(Integer::intValue).sum();
            int vocabularySize = getAllFeatures().size();

            // Calcula P(feature|classe) para cada feature
            for (String feature : getAllFeatures()) {
                int featureCount = labelFeatures.getOrDefault(feature, 0);
                double prob = (featureCount + ALPHA) / (totalFeatures + ALPHA * vocabularySize);
                probs.put(feature, prob);
            }

            featureProbabilities.put(label, probs);
        }
    }

    /**
     * Prediz categorias para um documento.
     *
     * @param document  Vetor TF-IDF do documento
     * @param threshold Threshold de probabilidade (0-1)
     * @return Lista de categorias preditas com suas probabilidades
     */
    public List<CategoryPrediction> predict(Map<String, Double> document, double threshold) {
        Map<String, Double> logProbs = new HashMap<>();

        // Para cada categoria
        for (String label : classPriors.keySet()) {
            // Log prior
            double logProb = Math.log(classPriors.get(label));

            // Log likelihood
            Map<String, Double> featureProbs = featureProbabilities.get(label);
            for (Map.Entry<String, Double> feature : document.entrySet()) {
                String term = feature.getKey();
                double termWeight = feature.getValue();

                if (featureProbs.containsKey(term)) {
                    // Multiplica pelo peso TF-IDF
                    logProb += Math.log(featureProbs.get(term)) * termWeight;
                }
            }

            logProbs.put(label, logProb);
        }

        // Normaliza para probabilidades
        Map<String, Double> probs = normalizeProbabilities(logProbs);

        // Filtra por threshold e ordena
        return probs.entrySet().stream()
                .filter(e -> e.getValue() >= threshold)
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(e -> new CategoryPrediction(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    /**
     * Prediz categorias para múltiplos documentos.
     *
     * @param documents Lista de vetores TF-IDF
     * @param threshold Threshold de probabilidade
     * @return Lista de predições
     */
    public List<List<CategoryPrediction>> predictBatch(List<Map<String, Double>> documents, double threshold) {
        return documents.stream()
                .map(doc -> predict(doc, threshold))
                .collect(Collectors.toList());
    }

    /**
     * Normaliza log-probabilities para probabilidades reais usando softmax.
     *
     * @param logProbs Log-probabilities
     * @return Probabilidades normalizadas (somam 1)
     */
    private Map<String, Double> normalizeProbabilities(Map<String, Double> logProbs) {
        // Evita overflow/underflow com log-sum-exp trick
        double maxLogProb = logProbs.values().stream()
                .max(Double::compare)
                .orElse(0.0);

        Map<String, Double> expProbs = new HashMap<>();
        double sumExp = 0.0;

        for (Map.Entry<String, Double> entry : logProbs.entrySet()) {
            double expProb = Math.exp(entry.getValue() - maxLogProb);
            expProbs.put(entry.getKey(), expProb);
            sumExp += expProb;
        }

        // Normaliza
        Map<String, Double> normalizedProbs = new HashMap<>();
        for (Map.Entry<String, Double> entry : expProbs.entrySet()) {
            normalizedProbs.put(entry.getKey(), entry.getValue() / sumExp);
        }

        return normalizedProbs;
    }

    /**
     * Retorna todas as features únicas no vocabulário.
     */
    private Set<String> getAllFeatures() {
        Set<String> allFeatures = new HashSet<>();
        for (Map<String, Integer> features : featureCounts.values()) {
            allFeatures.addAll(features.keySet());
        }
        return allFeatures;
    }

    /**
     * Avalia o modelo em um conjunto de teste.
     *
     * @param testDocs   Documentos de teste
     * @param testLabels Labels verdadeiros
     * @param threshold  Threshold de predição
     * @return Métricas de avaliação
     */
    public EvaluationMetrics evaluate(List<Map<String, Double>> testDocs,
                                      List<Set<String>> testLabels,
                                      double threshold) {
        int totalPredictions = 0;
        int correctPredictions = 0;
        int totalTrue = 0;
        int totalPredicted = 0;

        for (int i = 0; i < testDocs.size(); i++) {
            Set<String> trueLabels = testLabels.get(i);
            List<CategoryPrediction> predictions = predict(testDocs.get(i), threshold);
            Set<String> predictedLabels = predictions.stream()
                    .map(CategoryPrediction::category)
                    .collect(Collectors.toSet());

            // Calcula intersecção
            Set<String> correct = new HashSet<>(trueLabels);
            correct.retainAll(predictedLabels);

            correctPredictions += correct.size();
            totalTrue += trueLabels.size();
            totalPredicted += predictedLabels.size();
            totalPredictions += testDocs.size();
        }

        // Calcula métricas
        double precision = totalPredicted > 0 ? (double) correctPredictions / totalPredicted : 0.0;
        double recall = totalTrue > 0 ? (double) correctPredictions / totalTrue : 0.0;
        double f1 = (precision + recall) > 0 ? 2 * precision * recall / (precision + recall) : 0.0;
        double accuracy = (double) correctPredictions / totalPredictions;

        return new EvaluationMetrics(precision, recall, f1, accuracy);
    }

    /**
         * Resultado de predição de categoria.
         */
        public record CategoryPrediction(String category, double probability) {

        @Override
            public String toString() {
                return String.format("%s (%.2f%%)", category, probability * 100);
            }
        }

    /**
         * Métricas de avaliação do modelo.
         */
        public record EvaluationMetrics(double precision, double recall, double f1Score, double accuracy) {

        @Override
            public String toString() {
                return String.format(
                        "Precision: %.2f%%, Recall: %.2f%%, F1: %.2f%%, Accuracy: %.2f%%",
                        precision * 100, recall * 100, f1Score * 100, accuracy * 100
                );
            }
        }

    // Getters
    public Map<String, Double> getClassPriors() {
        return classPriors;
    }

    public Set<String> getKnownCategories() {
        return classPriors.keySet();
    }

    public int getTotalDocuments() {
        return totalDocuments;
    }
}

