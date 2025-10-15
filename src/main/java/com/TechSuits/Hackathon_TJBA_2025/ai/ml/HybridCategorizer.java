package com.TechSuits.Hackathon_TJBA_2025.ai.ml;

import com.TechSuits.Hackathon_TJBA_2025.ai.categorization.RuleBasedCategorizer;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Categorizador HÍBRIDO que combina regras + Machine Learning.
 * <p>
 * Estratégia de ensemble:
 * 1. Executa categorizador baseado em regras (keyword matching)
 * 2. Executa categorizador ML (TF-IDF + Naive Bayes)
 * 3. Combina resultados com pesos ajustáveis
 * 4. Retorna categorias com maior confiança combinada
 * <p>
 * Vantagens:
 * - Robusto: Se um método falha, o outro compensa
 * - Preciso: Artigos de lei têm peso alto
 * - Adaptável: Pesos podem ser ajustados
 * - Explicável: Mostra contribuição de cada método
 *
 * @author TechSuits - Hackathon TJBA 2025
 * @version 1.0
 */
@Service
public class HybridCategorizer {

    private final RuleBasedCategorizer ruleBasedCategorizer;
    private final MLCategorizer mlCategorizer;
    private final ModelTrainingService modelTrainingService;

    // Pesos do ensemble (ajustáveis)
    private static final double PESO_REGRAS = 0.4;  // 40% peso para regras
    private static final double PESO_ML_FEATURES = 0.3;  // 30% peso para features
    private static final double PESO_ML_TRAINED = 0.3;   // 30% peso para modelo treinado

    // Threshold de confiança mínima
    private static final double MIN_CONFIDENCE = 0.15;

    public HybridCategorizer(
            RuleBasedCategorizer ruleBasedCategorizer,
            MLCategorizer mlCategorizer,
            ModelTrainingService modelTrainingService) {
        this.ruleBasedCategorizer = ruleBasedCategorizer;
        this.mlCategorizer = mlCategorizer;
        this.modelTrainingService = modelTrainingService;
    }

    /**
     * Categoriza texto usando abordagem híbrida (regras + ML features + ML trained).
     *
     * @param text Texto a ser categorizado
     * @return Resultado híbrido com categorias e explicações
     */
    public HybridCategorizationResult categorize(String text) {
        if (text == null || text.isBlank()) {
            return new HybridCategorizationResult(List.of(), Map.of(), Map.of(), Map.of(), Map.of());
        }

        // 1. Categorização por regras
        RuleBasedCategorizer.CategorizationResult ruleResult =
                ruleBasedCategorizer.categorizeDetailed(text);
        Map<String, Integer> ruleScores = ruleResult.scores();

        // 2. Categorização por ML (features)
        List<MLCategorizer.CategoryPrediction> mlPredictions =
                mlCategorizer.predict(text, 0.0); // Sem filtro inicial
        Map<String, Double> mlFeatureScores = mlPredictions.stream()
                .collect(Collectors.toMap(
                        MLCategorizer.CategoryPrediction::category,
                        MLCategorizer.CategoryPrediction::confidence
                ));

        // 3. Categorização por modelo treinado (se disponível)
        final Map<String, Double> mlTrainedScores;
        if (modelTrainingService.isModelTrained()) {
            List<NaiveBayesClassifier.CategoryPrediction> trainedPredictions =
                    modelTrainingService.predictWithML(text);
            mlTrainedScores = trainedPredictions.stream()
                    .collect(Collectors.toMap(
                            NaiveBayesClassifier.CategoryPrediction::category,
                            NaiveBayesClassifier.CategoryPrediction::probability
                    ));
        } else {
            mlTrainedScores = new HashMap<>();
        }

        // 4. Combina scores com ensemble ponderado
        Map<String, Double> combinedScores = combineScores(ruleScores, mlFeatureScores, mlTrainedScores);

        // 5. Filtra por confiança mínima e ordena
        List<CategoryScore> finalCategories = combinedScores.entrySet().stream()
                .filter(e -> e.getValue() >= MIN_CONFIDENCE)
                .map(e -> new CategoryScore(
                        e.getKey(),
                        e.getValue(),
                        ruleScores.getOrDefault(e.getKey(), 0),
                        mlFeatureScores.getOrDefault(e.getKey(), 0.0),
                        mlTrainedScores.getOrDefault(e.getKey(), 0.0)
                ))
                .sorted(Comparator.comparingDouble(CategoryScore::combinedScore).reversed())
                .collect(Collectors.toList());

        // 6. Extrai informações estruturadas
        Map<String, Object> structuredInfo = new HashMap<>(mlCategorizer.extractStructuredInfo(text));

        // Adiciona keywords extraídas do modelo treinado
        if (modelTrainingService.isModelTrained()) {
            List<String> keywords = modelTrainingService.extractKeywords(text, 10);
            structuredInfo.put("keywords_ml", keywords);
        }

        // 7. Retorna resultado completo
        return new HybridCategorizationResult(
                finalCategories.stream().map(CategoryScore::category).collect(Collectors.toList()),
                combinedScores,
                normalizeScores(ruleScores),
                mlFeatureScores,
                mlTrainedScores,
                structuredInfo
        );
    }

    /**
     * Combina scores de regras, ML features e ML trained usando ensemble ponderado.
     *
     * @param ruleScores      Scores das regras (inteiros)
     * @param mlFeatureScores Scores do ML features (0-1)
     * @param mlTrainedScores Scores do modelo treinado (0-1)
     * @return Scores combinados normalizados
     */
    private Map<String, Double> combineScores(
            Map<String, Integer> ruleScores,
            Map<String, Double> mlFeatureScores,
            Map<String, Double> mlTrainedScores) {

        Map<String, Double> combined = new HashMap<>();

        // Normaliza scores de regras (0-1)
        Map<String, Double> normalizedRuleScores = normalizeScores(ruleScores);

        // Combina todas as categorias (união)
        Set<String> allCategories = new HashSet<>();
        allCategories.addAll(normalizedRuleScores.keySet());
        allCategories.addAll(mlFeatureScores.keySet());
        allCategories.addAll(mlTrainedScores.keySet());

        for (String category : allCategories) {
            double ruleScore = normalizedRuleScores.getOrDefault(category, 0.0);
            double mlFeatureScore = mlFeatureScores.getOrDefault(category, 0.0);
            double mlTrainedScore = mlTrainedScores.getOrDefault(category, 0.0);

            // Ensemble ponderado
            double combinedScore =
                    (ruleScore * PESO_REGRAS) +
                            (mlFeatureScore * PESO_ML_FEATURES) +
                            (mlTrainedScore * PESO_ML_TRAINED);

            combined.put(category, combinedScore);
        }

        return combined;
    }

    /**
     * Normaliza scores inteiros para o intervalo [0, 1].
     *
     * @param scores Scores brutos
     * @return Scores normalizados
     */
    private Map<String, Double> normalizeScores(Map<String, Integer> scores) {
        if (scores.isEmpty()) return Map.of();

        int maxScore = scores.values().stream()
                .max(Integer::compare)
                .orElse(1);

        return scores.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> Math.min(e.getValue() / (double) maxScore, 1.0)
                ));
    }

    /**
         * Classe para representar score de categoria no ensemble.
         */
        public record CategoryScore(String category, double combinedScore, int ruleScore, double mlFeatureScore,
                                    double mlTrainedScore) {
    }

    /**
         * Resultado da categorização híbrida.
         */
        public record HybridCategorizationResult(List<String> categories, Map<String, Double> combinedScores,
                                                 Map<String, Double> ruleScores, Map<String, Double> mlFeatureScores,
                                                 Map<String, Double> mlTrainedScores, Map<String, Object> structuredInfo) {

        public HybridCategorizationResult(List<String> categories, Map<String, Double> combinedScores,
                                              Map<String, Double> ruleScores, Map<String, Double> mlScores) {
                this(categories, combinedScores, ruleScores, mlScores, Map.of(), Map.of());
            }

            public HybridCategorizationResult(List<String> categories, Map<String, Double> combinedScores,
                                              Map<String, Double> ruleScores, Map<String, Double> mlFeatureScores,
                                              Map<String, Object> structuredInfo) {
                this(categories, combinedScores, ruleScores, mlFeatureScores, Map.of(), structuredInfo);
            }

            public Map<String, Double> getMlScores() {
                return mlFeatureScores;
            } // Backward compatibility
        }
}
