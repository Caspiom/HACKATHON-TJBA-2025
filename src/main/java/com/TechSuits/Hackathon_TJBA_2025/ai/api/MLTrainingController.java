package com.TechSuits.Hackathon_TJBA_2025.ai.api;

import com.TechSuits.Hackathon_TJBA_2025.ai.ml.ModelTrainingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller REST para gerenciar treinamento e predição de modelos de Machine Learning.
 * <p>
 * Este controller fornece endpoints para:
 * - Treinar o modelo ML com os arquivos TXT processados
 * - Verificar status do modelo e métricas de treinamento
 * - Fazer predições individuais com o modelo treinado
 * <p>
 * O modelo usa TF-IDF + Naive Bayes para categorização multilabel de documentos jurídicos.
 * <p>
 * Endpoints disponíveis:
 * - POST /api/ml/train - Treina o modelo com todos os TXTs disponíveis
 * - GET /api/ml/status - Retorna status e métricas do modelo
 * - POST /api/ml/predict - Prediz categorias para um texto
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@RestController
@RequestMapping("/api/ml")
public class MLTrainingController {

    private static final Logger log = LoggerFactory.getLogger(MLTrainingController.class);

    private final ModelTrainingService trainingService;

    /**
     * Construtor com injeção de dependência do serviço de treinamento.
     *
     * @param trainingService Serviço que gerencia treinamento e predição do modelo
     */
    public MLTrainingController(ModelTrainingService trainingService) {
        this.trainingService = trainingService;
    }

    /**
     * Treina o modelo de Machine Learning usando os arquivos TXT processados.
     * <p>
     * Este endpoint:
     * 1. Lê todos os arquivos .txt da pasta configurada (app.pdfs.txt-path)
     * 2. Usa o categorizador baseado em regras para gerar labels de treino
     * 3. Extrai features TF-IDF dos textos
     * 4. Treina um classificador Naive Bayes multilabel
     * 5. Avalia métricas (precision, recall, F1, accuracy) em conjunto de teste
     * <p>
     * O treinamento é feito de forma síncrona e pode levar alguns segundos
     * dependendo da quantidade de documentos.
     * <p>
     * Exemplo de uso:
     * POST /api/ml/train
     * <p>
     * Resposta de sucesso (200):
     * {
     * "success": true,
     * "message": "Modelo treinado com sucesso a partir de 10 arquivos TXT",
     * "metrics": {
     * "totalDocuments": 10,
     * "vocabularySize": 5432,
     * "categoriesCount": 4,
     * "precision": 0.95,
     * "recall": 0.89,
     * "f1Score": 0.92,
     * "accuracy": 0.91
     * }
     * }
     *
     * @return ResponseEntity contendo resultado do treinamento com métricas de performance
     */
    @PostMapping("/train")
    public ResponseEntity<ModelTrainingService.TrainingResult> trainModel() {
        log.info("Recebida requisição para treinar modelo ML");

        try {
            // Executa treinamento completo
            ModelTrainingService.TrainingResult result = trainingService.trainFromProcessedDocuments();

            if (result.success()) {
                log.info("Modelo treinado com sucesso: {}", result.message());
                return ResponseEntity.ok(result);
            } else {
                log.warn("Falha no treinamento: {}", result.message());
                return ResponseEntity.badRequest().body(result);
            }

        } catch (Exception e) {
            log.error("Erro ao treinar modelo", e);
            return ResponseEntity.internalServerError()
                    .body(new ModelTrainingService.TrainingResult(false, "Erro inesperado: " + e.getMessage(), null));
        }
    }

    /**
     * Retorna o status atual do modelo de Machine Learning.
     * <p>
     * Este endpoint fornece informações sobre:
     * - Se o modelo foi treinado
     * - Métricas da última sessão de treinamento
     * - Quantidade de documentos usados no treino
     * - Tamanho do vocabulário
     * - Categorias conhecidas
     * <p>
     * Exemplo de uso:
     * GET /api/ml/status
     * <p>
     * Resposta quando modelo treinado (200):
     * {
     * "trained": true,
     * "ready": true,
     * "metrics": {
     * "totalDocuments": 10,
     * "vocabularySize": 5432,
     * "categoriesCount": 4,
     * "precision": 0.95,
     * "recall": 0.89,
     * "f1Score": 0.92,
     * "accuracy": 0.91
     * },
     * "message": "Modelo treinado e pronto para predições"
     * }
     * <p>
     * Resposta quando modelo não treinado (200):
     * {
     * "trained": false,
     * "ready": false,
     * "metrics": null,
     * "message": "Modelo não foi treinado. Use POST /api/ml/train"
     * }
     *
     * @return ResponseEntity contendo status e métricas do modelo
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getModelStatus() {
        Map<String, Object> status = new HashMap<>();

        boolean trained = trainingService.isModelTrained();
        status.put("trained", trained);
        status.put("ready", trained);

        if (trained) {
            status.put("metrics", trainingService.getLastTrainingMetrics());
            status.put("message", "Modelo treinado e pronto para predições");
        } else {
            status.put("metrics", null);
            status.put("message", "Modelo não foi treinado. Use POST /api/ml/train");
        }

        return ResponseEntity.ok(status);
    }

    /**
     * Prediz categorias para um texto usando o modelo treinado.
     * <p>
     * Este endpoint recebe um texto livre e retorna as categorias preditas
     * pelo modelo de Machine Learning, junto com as probabilidades.
     * <p>
     * ATENÇÃO: O modelo precisa estar treinado. Use POST /api/ml/train primeiro.
     * <p>
     * Exemplo de uso:
     * POST /api/ml/predict
     * Body: { "text": "O réu foi condenado por roubo majorado pelo uso de arma..." }
     * <p>
     * Resposta de sucesso (200):
     * {
     * "success": true,
     * "predictions": [
     * { "category": "penal", "probability": 0.95 },
     * { "category": "roubo_majorado", "probability": 0.87 }
     * ],
     * "message": "Predição realizada com sucesso"
     * }
     * <p>
     * Resposta quando modelo não treinado (400):
     * {
     * "success": false,
     * "predictions": [],
     * "message": "Modelo não foi treinado. Use POST /api/ml/train primeiro"
     * }
     *
     * @param request Objeto contendo o texto a ser categorizado
     * @return ResponseEntity com categorias preditas e probabilidades
     */
    @PostMapping("/predict")
    public ResponseEntity<Map<String, Object>> predict(@RequestBody Map<String, String> request) {
        String text = request.get("text");

        if (text == null || text.trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", "Texto não pode estar vazio"));
        }

        if (!trainingService.isModelTrained()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "success", false,
                            "predictions", java.util.List.of(),
                            "message", "Modelo não foi treinado. Use POST /api/ml/train primeiro"
                    ));
        }

        try {
            var predictions = trainingService.predictWithML(text);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("predictions", predictions);
            response.put("message", "Predição realizada com sucesso");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Erro ao fazer predição", e);
            return ResponseEntity.internalServerError()
                    .body(Map.of("success", false, "message", "Erro: " + e.getMessage()));
        }
    }
}
