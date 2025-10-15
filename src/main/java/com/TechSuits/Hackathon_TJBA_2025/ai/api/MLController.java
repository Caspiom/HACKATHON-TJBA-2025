package com.TechSuits.Hackathon_TJBA_2025.ai.api;

import com.TechSuits.Hackathon_TJBA_2025.ai.ml.HybridCategorizer;
import com.TechSuits.Hackathon_TJBA_2025.ai.ml.MLCategorizer;
import com.TechSuits.Hackathon_TJBA_2025.ai.pdf.PdfDocumentService;
import com.TechSuits.Hackathon_TJBA_2025.config.PdfStorageConfig;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller para testar o sistema de Machine Learning.
 * <p>
 * Endpoints:
 * - Teste de ML puro (features + predições)
 * - Teste híbrido (regras + ML combinados)
 * - Comparação de métodos
 * - Extração de informações estruturadas
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@RestController
@RequestMapping("/api/ml")
public class MLController {

    private final PdfDocumentService pdfService;
    private final MLCategorizer mlCategorizer;
    private final HybridCategorizer hybridCategorizer;
    private final PdfStorageConfig storageConfig;

    public MLController(
            PdfDocumentService pdfService,
            MLCategorizer mlCategorizer,
            HybridCategorizer hybridCategorizer,
            PdfStorageConfig storageConfig) {
        this.pdfService = pdfService;
        this.mlCategorizer = mlCategorizer;
        this.hybridCategorizer = hybridCategorizer;
        this.storageConfig = storageConfig;
    }

    /**
     * Testa categorização ML pura em um PDF.
     * <p>
     * GET /api/ml/test?filename=arquivo.pdf
     */
    @GetMapping("/test")
    public ResponseEntity<?> testML(@RequestParam String filename) {
        try {
            Path pdfPath = storageConfig.getProcessedPath().resolve(filename);

            if (!Files.exists(pdfPath)) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Arquivo não encontrado: " + filename));
            }

            String text = pdfService.extractFullText(pdfPath);

            // Extrai features
            Map<String, Double> features = mlCategorizer.extractFeatures(text);

            // Prediz categorias
            List<MLCategorizer.CategoryPrediction> predictions =
                    mlCategorizer.predict(text, 0.15);

            // Extrai informações estruturadas
            Map<String, Object> structuredInfo = mlCategorizer.extractStructuredInfo(text);

            Map<String, Object> response = new HashMap<>();
            response.put("filename", filename);
            response.put("text_length", text.length());
            response.put("features_extracted", features.size());
            response.put("features", features);
            response.put("predictions", predictions.stream()
                    .map(p -> Map.of(
                            "category", p.category(),
                            "confidence", String.format("%.2f%%", p.confidence() * 100),
                            "raw_score", p.rawScore()
                    ))
                    .collect(Collectors.toList()));
            response.put("structured_info", structuredInfo);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao processar: " + e.getMessage()));
        }
    }

    /**
     * Testa categorização HÍBRIDA (regras + ML) em um PDF.
     * <p>
     * GET /api/ml/hybrid?filename=arquivo.pdf
     */
    @GetMapping("/hybrid")
    public ResponseEntity<?> testHybrid(@RequestParam String filename) {
        try {
            Path pdfPath = storageConfig.getProcessedPath().resolve(filename);

            if (!Files.exists(pdfPath)) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Arquivo não encontrado: " + filename));
            }

            String text = pdfService.extractFullText(pdfPath);

            // Categorização híbrida
            HybridCategorizer.HybridCategorizationResult result =
                    hybridCategorizer.categorize(text);

            Map<String, Object> response = new HashMap<>();
            response.put("filename", filename);
            response.put("text_length", text.length());
            response.put("categories", result.categories());
            response.put("total_categories", result.categories().size());

            // Scores detalhados por método
            response.put("combined_scores", formatScores(result.combinedScores()));
            response.put("rule_based_scores", formatScores(result.ruleScores()));
            response.put("ml_scores", formatScores(result.getMlScores()));

            // Informações estruturadas
            response.put("structured_info", result.structuredInfo());

            // Top 5 categorias
            List<Map<String, Object>> topCategories = result.categories().stream()
                    .limit(5)
                    .map(cat -> {
                        Map<String, Object> catInfo = new HashMap<>();
                        catInfo.put("category", cat);
                        catInfo.put("combined", String.format("%.2f%%",
                                result.combinedScores().get(cat) * 100));
                        catInfo.put("rule_contribution", String.format("%.2f%%",
                                result.ruleScores().getOrDefault(cat, 0.0) * 100));
                        catInfo.put("ml_contribution", String.format("%.2f%%",
                                result.getMlScores().getOrDefault(cat, 0.0) * 100));
                        return catInfo;
                    })
                    .collect(Collectors.toList());
            response.put("top_5_categories", topCategories);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao processar: " + e.getMessage()));
        }
    }

    /**
     * Compara os 3 métodos de categorização no mesmo PDF.
     * <p>
     * GET /api/ml/compare?filename=arquivo.pdf
     */
    @GetMapping("/compare")
    public ResponseEntity<?> compareMethodse(@RequestParam String filename) {
        try {
            Path pdfPath = storageConfig.getProcessedPath().resolve(filename);

            if (!Files.exists(pdfPath)) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Arquivo não encontrado: " + filename));
            }

            String text = pdfService.extractFullText(pdfPath);

            // 1. ML puro
            List<MLCategorizer.CategoryPrediction> mlPredictions =
                    mlCategorizer.predict(text, 0.15);

            // 2. Híbrido
            HybridCategorizer.HybridCategorizationResult hybridResult =
                    hybridCategorizer.categorize(text);

            Map<String, Object> response = new HashMap<>();
            response.put("filename", filename);
            response.put("text_length", text.length());

            // Resultados ML puro
            response.put("ml_pure", Map.of(
                    "categories", mlPredictions.stream()
                            .map(MLCategorizer.CategoryPrediction::category)
                            .collect(Collectors.toList()),
                    "total", mlPredictions.size(),
                    "top_3", mlPredictions.stream()
                            .limit(3)
                            .map(p -> p.category() + " (" +
                                    String.format("%.1f%%", p.confidence() * 100) + ")")
                            .collect(Collectors.toList())
            ));

            // Resultados híbridos
            response.put("hybrid", Map.of(
                    "categories", hybridResult.categories(),
                    "total", hybridResult.categories().size(),
                    "top_3", hybridResult.categories().stream()
                            .limit(3)
                            .map(cat -> cat + " (" +
                                    String.format("%.1f%%",
                                            hybridResult.combinedScores().get(cat) * 100) + ")")
                            .collect(Collectors.toList())
            ));

            // Análise comparativa
            Set<String> onlyML = new HashSet<>(mlPredictions.stream()
                    .map(MLCategorizer.CategoryPrediction::category)
                    .collect(Collectors.toList()));
            Set<String> onlyHybrid = new HashSet<>(hybridResult.categories());
            Set<String> intersection = new HashSet<>(onlyML);
            intersection.retainAll(onlyHybrid);

            onlyML.removeAll(intersection);
            onlyHybrid.removeAll(intersection);

            response.put("comparison", Map.of(
                    "common_categories", intersection,
                    "only_in_ml", onlyML,
                    "only_in_hybrid", onlyHybrid,
                    "agreement_rate", String.format("%.1f%%",
                            (intersection.size() * 100.0) /
                                    Math.max(mlPredictions.size(), hybridResult.categories().size()))
            ));

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao processar: " + e.getMessage()));
        }
    }

    /**
     * Testa categorização híbrida em todos os PDFs.
     * <p>
     * GET /api/ml/test-all-hybrid
     */
    @GetMapping("/test-all-hybrid")
    public ResponseEntity<?> testAllHybrid() {
        try {
            Path processedPath = storageConfig.getProcessedPath();

            List<Path> pdfFiles;
            try (var stream = Files.list(processedPath)) {
                pdfFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().toLowerCase().endsWith(".pdf"))
                        .collect(Collectors.toList());
            }

            if (pdfFiles.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                        "message", "Nenhum PDF encontrado",
                        "total", 0
                ));
            }

            // Categoriza cada PDF
            List<Map<String, Object>> results = pdfFiles.stream()
                    .map(pdfPath -> {
                        Map<String, Object> result = new HashMap<>();
                        result.put("filename", pdfPath.getFileName().toString());

                        try {
                            String text = pdfService.extractFullText(pdfPath);
                            HybridCategorizer.HybridCategorizationResult hybridResult =
                                    hybridCategorizer.categorize(text);

                            result.put("categories", hybridResult.categories());
                            result.put("category_count", hybridResult.categories().size());
                            result.put("text_length", text.length());

                            // Top 5 scores
                            Map<String, String> topScores = hybridResult.categories().stream()
                                    .limit(5)
                                    .collect(Collectors.toMap(
                                            cat -> cat,
                                            cat -> String.format("%.1f%%",
                                                    hybridResult.combinedScores().get(cat) * 100),
                                            (e1, e2) -> e1,
                                            LinkedHashMap::new
                                    ));
                            result.put("top_5_scores", topScores);

                            // Informações estruturadas
                            result.put("artigos", hybridResult.structuredInfo()
                                    .get("artigos_mencionados"));
                            result.put("tipo_decisao", hybridResult.structuredInfo()
                                    .get("tipo_decisao"));

                        } catch (Exception e) {
                            result.put("error", e.getMessage());
                            result.put("categories", List.of());
                        }

                        return result;
                    })
                    .collect(Collectors.toList());

            // Estatísticas gerais
            Map<String, Long> categoryDistribution = new HashMap<>();
            for (Map<String, Object> res : results) {
                if (!res.containsKey("error")) {
                    List<String> cats = (List<String>) res.get("categories");
                    for (String cat : cats) {
                        categoryDistribution.merge(cat, 1L, Long::sum);
                    }
                }
            }

            Map<String, Long> sortedDistribution = categoryDistribution.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            Map.Entry::getValue,
                            (e1, e2) -> e1,
                            LinkedHashMap::new
                    ));

            Map<String, Object> response = new HashMap<>();
            response.put("total_pdfs", results.size());
            response.put("category_distribution", sortedDistribution);
            response.put("details", results);

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Erro ao processar: " + e.getMessage()));
        }
    }

    /**
     * Retorna exemplos de uso dos endpoints de ML.
     * <p>
     * GET /api/ml/examples
     */
    @GetMapping("/examples")
    public ResponseEntity<Map<String, Object>> examples() {
        Map<String, Object> response = new HashMap<>();

        response.put("description", "Endpoints para testar Machine Learning e categorização híbrida");

        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("test_ml", "curl 'http://localhost:8080/api/ml/test?filename=arquivo.pdf'");
        endpoints.put("test_hybrid", "curl 'http://localhost:8080/api/ml/hybrid?filename=arquivo.pdf'");
        endpoints.put("compare", "curl 'http://localhost:8080/api/ml/compare?filename=arquivo.pdf'");
        endpoints.put("test_all", "curl http://localhost:8080/api/ml/test-all-hybrid");

        response.put("examples", endpoints);

        response.put("features", List.of(
                "Detecção automática de artigos de lei",
                "Extração de n-gramas jurídicos",
                "Análise de densidade de termos legais",
                "Extração de números de processo",
                "Detecção de tipo de decisão",
                "Ensemble ponderado (60% regras + 40% ML)"
        ));

        return ResponseEntity.ok(response);
    }

    /**
     * Formata scores para exibição percentual.
     */
    private Map<String, String> formatScores(Map<String, Double> scores) {
        return scores.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(10)
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> String.format("%.1f%%", e.getValue() * 100),
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }
}

