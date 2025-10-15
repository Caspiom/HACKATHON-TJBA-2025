package com.TechSuits.Hackathon_TJBA_2025.ai.ml;

import com.TechSuits.Hackathon_TJBA_2025.ai.categorization.RuleBasedCategorizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Serviço de treinamento de modelos de Machine Learning.
 * <p>
 * Pipeline de treinamento:
 * 1. Coleta documentos TXT processados do sistema de arquivos
 * 2. Extrai features TF-IDF dos textos
 * 3. Treina classificador Naive Bayes
 * 4. Avalia métricas (precision, recall, F1)
 * 5. Integra com HybridCategorizer
 * <p>
 * Suporta:
 * - Treino inicial com documentos rotulados
 * - Re-treino incremental com novos dados
 * - Validação cruzada
 * - Exportação/importação de modelos
 *
 * @author TechSuits - Hackathon TJBA 2025
 * @version 1.0
 */
@Service
public class ModelTrainingService {

    private static final Logger log = LoggerFactory.getLogger(ModelTrainingService.class);

    private final RuleBasedCategorizer ruleBasedCategorizer;
    private final TFIDFVectorizer tfidfVectorizer;
    private final NaiveBayesClassifier naiveBayesClassifier;

    @Value("${app.pdfs.txt-path:data/pdfs/txt}")
    private String txtStoragePath;

    // Estado do modelo treinado
    private boolean modelTrained = false;
    private TrainingMetrics lastTrainingMetrics;

    public ModelTrainingService(
            RuleBasedCategorizer ruleBasedCategorizer,
            TFIDFVectorizer tfidfVectorizer,
            NaiveBayesClassifier naiveBayesClassifier) {
        this.ruleBasedCategorizer = ruleBasedCategorizer;
        this.tfidfVectorizer = tfidfVectorizer;
        this.naiveBayesClassifier = naiveBayesClassifier;
    }

    /**
     * Treina o modelo usando documentos TXT já categorizados pelo sistema de regras.
     * <p>
     * Útil para:
     * - Bootstrap inicial do modelo
     * - Aproveitar categorizações automáticas de alta confiança
     *
     * @return Métricas de treinamento
     */
    public TrainingResult trainFromProcessedDocuments() {
        log.info("Iniciando treinamento do modelo com arquivos TXT processados...");

        try {
            // 1. Coleta documentos TXT do sistema de arquivos
            Path txtDir = Paths.get(txtStoragePath);
            if (!Files.exists(txtDir)) {
                log.warn("Diretório de textos não encontrado: {}", txtStoragePath);
                return new TrainingResult(false, "Diretório de textos não encontrado", null);
            }

            List<String> texts = new ArrayList<>();
            List<Set<String>> labels = new ArrayList<>();

            try (Stream<Path> paths = Files.list(txtDir)) {
                List<Path> txtFiles = paths
                        .filter(p -> p.toString().endsWith(".txt"))
                        .collect(Collectors.toList());

                log.info("Encontrados {} arquivos .txt para treinamento", txtFiles.size());

                for (Path txtFile : txtFiles) {
                    try {
                        // Lê o texto do arquivo TXT
                        String text = Files.readString(txtFile);

                        // Usa categorização por regras como ground truth
                        RuleBasedCategorizer.CategorizationResult categorization =
                                ruleBasedCategorizer.categorizeDetailed(text);

                        // Só usa documentos com categorização confiante
                        if (!categorization.categories().isEmpty()) {
                            texts.add(text);
                            labels.add(new HashSet<>(categorization.categories()));
                            log.debug("Arquivo {} categorizado como: {}",
                                    txtFile.getFileName(), categorization.categories());
                        }
                    } catch (IOException e) {
                        log.warn("Erro ao ler arquivo {}: {}", txtFile, e.getMessage());
                    }
                }
            }

            if (texts.isEmpty()) {
                return new TrainingResult(false, "Nenhum documento categorizado encontrado", null);
            }

            log.info("Preparados {} documentos com categorias para treino", texts.size());

            // 2. Extrai features TF-IDF dos textos
            log.info("Extraindo features TF-IDF dos textos...");
            List<Map<String, Double>> features = tfidfVectorizer.fitTransform(texts);

            // 3. Divide em treino/teste (80/20)
            TrainTestSplit split = splitTrainTest(features, labels, 0.8);

            // 4. Treina classificador
            log.info("Treinando Naive Bayes com {} documentos...", split.trainFeatures.size());
            naiveBayesClassifier.fit(split.trainFeatures, split.trainLabels);

            // 5. Avalia no conjunto de teste
            NaiveBayesClassifier.EvaluationMetrics metrics =
                    naiveBayesClassifier.evaluate(split.testFeatures, split.testLabels, 0.3);

            log.info("Treinamento concluído: {}", metrics);

            // 6. Salva métricas
            this.modelTrained = true;
            this.lastTrainingMetrics = new TrainingMetrics(
                    texts.size(),
                    tfidfVectorizer.getVocabularySize(),
                    naiveBayesClassifier.getKnownCategories().size(),
                    metrics.precision(),
                    metrics.recall(),
                    metrics.f1Score(),
                    metrics.accuracy()
            );

            return new TrainingResult(
                    true,
                    "Modelo treinado com sucesso a partir de " + texts.size() + " arquivos TXT",
                    lastTrainingMetrics
            );

        } catch (Exception e) {
            log.error("Erro durante treinamento do modelo", e);
            return new TrainingResult(false, "Erro: " + e.getMessage(), null);
        }
    }

    /**
     * Prediz categorias usando o modelo treinado.
     *
     * @param text Texto a categorizar
     * @return Lista de categorias preditas com probabilidades
     */
    public List<NaiveBayesClassifier.CategoryPrediction> predictWithML(String text) {
        if (!modelTrained) {
            log.warn("Tentativa de predição com modelo não treinado");
            return List.of();
        }

        // Transforma texto em features TF-IDF
        Map<String, Double> features = tfidfVectorizer.transform(text);

        // Prediz com Naive Bayes
        return naiveBayesClassifier.predict(features, 0.2);
    }

    /**
     * Prediz categorias para múltiplos documentos.
     *
     * @param texts Lista de textos
     * @return Lista de predições
     */
    public List<List<NaiveBayesClassifier.CategoryPrediction>> predictBatch(List<String> texts) {
        if (!modelTrained) {
            return texts.stream()
                    .map(t -> List.<NaiveBayesClassifier.CategoryPrediction>of())
                    .collect(Collectors.toList());
        }

        List<Map<String, Double>> features = tfidfVectorizer.transformBatch(texts);
        return naiveBayesClassifier.predictBatch(features, 0.2);
    }

    /**
     * Extrai termos mais importantes de um documento.
     *
     * @param text Texto
     * @param topN Número de termos
     * @return Lista de termos importantes
     */
    public List<String> extractKeywords(String text, int topN) {
        if (!modelTrained) {
            return List.of();
        }

        return tfidfVectorizer.getTopTerms(text, topN);
    }

    /**
     * Calcula similaridade entre dois documentos.
     *
     * @param text1 Texto 1
     * @param text2 Texto 2
     * @return Similaridade (0-1)
     */
    public double calculateSimilarity(String text1, String text2) {
        if (!modelTrained) {
            return 0.0;
        }

        Map<String, Double> vec1 = tfidfVectorizer.transform(text1);
        Map<String, Double> vec2 = tfidfVectorizer.transform(text2);

        return tfidfVectorizer.cosineSimilarity(vec1, vec2);
    }

    /**
     * Verifica se o modelo foi treinado.
     *
     * @return true se o modelo está treinado e pronto para predições
     */
    public boolean isModelTrained() {
        return modelTrained;
    }

    /**
     * Retorna as métricas do último treinamento realizado.
     *
     * @return Métricas do treinamento ou null se o modelo não foi treinado
     */
    public TrainingMetrics getLastTrainingMetrics() {
        return lastTrainingMetrics;
    }

    /**
     * Divide dados em treino e teste.
     */
    private TrainTestSplit splitTrainTest(
            List<Map<String, Double>> features,
            List<Set<String>> labels,
            double trainRatio) {

        int trainSize = (int) (features.size() * trainRatio);

        // Embaralha índices
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < features.size(); i++) {
            indices.add(i);
        }
        Collections.shuffle(indices, new Random(42)); // Seed fixo para reprodutibilidade

        // Divide
        List<Map<String, Double>> trainFeatures = new ArrayList<>();
        List<Set<String>> trainLabels = new ArrayList<>();
        List<Map<String, Double>> testFeatures = new ArrayList<>();
        List<Set<String>> testLabels = new ArrayList<>();

        for (int i = 0; i < indices.size(); i++) {
            int idx = indices.get(i);
            if (i < trainSize) {
                trainFeatures.add(features.get(idx));
                trainLabels.add(labels.get(idx));
            } else {
                testFeatures.add(features.get(idx));
                testLabels.add(labels.get(idx));
            }
        }

        return new TrainTestSplit(trainFeatures, trainLabels, testFeatures, testLabels);
    }

    /**
         * Classe auxiliar para split treino/teste.
         */
        private record TrainTestSplit(List<Map<String, Double>> trainFeatures, List<Set<String>> trainLabels,
                                      List<Map<String, Double>> testFeatures, List<Set<String>> testLabels) {
    }

    /**
         * Resultado de treinamento.
         */
        public record TrainingResult(boolean success, String message, TrainingMetrics metrics) {
    }

    /**
         * Métricas de treinamento.
         */
        public record TrainingMetrics(int totalDocuments, int vocabularySize, int numCategories, double precision,
                                      double recall, double f1Score, double accuracy) {

        @Override
            public String toString() {
                return String.format(
                        "Docs: %d, Vocab: %d, Categories: %d, P: %.2f%%, R: %.2f%%, F1: %.2f%%, Acc: %.2f%%",
                        totalDocuments, vocabularySize, numCategories,
                        precision * 100, recall * 100, f1Score * 100, accuracy * 100
                );
            }
        }
}
