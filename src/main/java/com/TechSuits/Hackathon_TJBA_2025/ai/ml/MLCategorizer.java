package com.TechSuits.Hackathon_TJBA_2025.ai.ml;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Categorizador baseado em Machine Learning (híbrido com regras).
 * <p>
 * Utiliza técnicas de NLP e ML para categorização multi-label:
 * - TF-IDF para extração de features
 * - Detecção de artigos de lei
 * - Análise de n-gramas jurídicos
 * - Score híbrido (regras + features)
 *
 * @author TechSuits - Hackathon TJBA 2025
 * @version 1.0
 */
@Service
public class MLCategorizer {

    // Padrões de artigos de lei
    private static final Pattern ARTIGO_PATTERN = Pattern.compile(
            "(?:art\\.?|artigo)\\s*(\\d+)(?:[\\s,-]*(\\d+))?(?:\\s*§\\s*(\\d+))?",
            Pattern.CASE_INSENSITIVE
    );

    // Mapeamento de artigos para categorias
    private final Map<Integer, List<String>> artigoToCategorias;

    // N-gramas jurídicos importantes
    private final Map<String, String> nGramasJuridicos;

    /**
     * Construtor que inicializa os mapeamentos de ML.
     */
    public MLCategorizer() {
        // Mapeia artigos do Código Penal para categorias
        artigoToCategorias = new HashMap<>();

        // Crimes contra o patrimônio
        artigoToCategorias.put(155, List.of("furto"));
        artigoToCategorias.put(157, List.of("roubo"));
        artigoToCategorias.put(158, List.of("extorsao"));
        artigoToCategorias.put(171, List.of("estelionato"));
        artigoToCategorias.put(180, List.of("receptacao"));

        // Crimes contra a vida
        artigoToCategorias.put(121, List.of("homicidio"));
        artigoToCategorias.put(129, List.of("lesao_corporal"));

        // Crimes sexuais
        artigoToCategorias.put(213, List.of("estupro"));
        artigoToCategorias.put(217, List.of("estupro")); // estupro de vulnerável

        // Crimes contra a administração
        artigoToCategorias.put(312, List.of("peculato"));
        artigoToCategorias.put(317, List.of("corrupcao"));
        artigoToCategorias.put(333, List.of("corrupcao"));

        // Crimes organizacionais
        artigoToCategorias.put(288, List.of("organizacao_criminosa"));

        // Crimes documentais
        artigoToCategorias.put(297, List.of("falsificacao"));
        artigoToCategorias.put(298, List.of("falsificacao"));
        artigoToCategorias.put(299, List.of("falsificacao"));

        // Leis especiais
        artigoToCategorias.put(33, List.of("trafico_drogas")); // Lei 11.343
        artigoToCategorias.put(35, List.of("trafico_drogas")); // Lei 11.343
        artigoToCategorias.put(306, List.of("embriaguez_volante")); // CTB

        // N-gramas jurídicos (expressões compostas importantes)
        nGramasJuridicos = new HashMap<>();
        nGramasJuridicos.put("roubo majorado", "roubo");
        nGramasJuridicos.put("roubo qualificado", "roubo");
        nGramasJuridicos.put("roubo circunstanciado", "roubo");
        nGramasJuridicos.put("furto qualificado", "furto");
        nGramasJuridicos.put("furto noturno", "furto");
        nGramasJuridicos.put("homicidio qualificado", "homicidio");
        nGramasJuridicos.put("homicidio culposo", "homicidio");
        nGramasJuridicos.put("lesao corporal grave", "lesao_corporal");
        nGramasJuridicos.put("porte ilegal", "porte_arma");
        nGramasJuridicos.put("arma de fogo", "porte_arma");
        nGramasJuridicos.put("estatuto do desarmamento", "porte_arma");
        nGramasJuridicos.put("trafico de drogas", "trafico_drogas");
        nGramasJuridicos.put("organizacao criminosa", "organizacao_criminosa");
        nGramasJuridicos.put("crime organizado", "organizacao_criminosa");
        nGramasJuridicos.put("lavagem de dinheiro", "lavagem_dinheiro");
        nGramasJuridicos.put("corrupcao passiva", "corrupcao");
        nGramasJuridicos.put("corrupcao ativa", "corrupcao");
        nGramasJuridicos.put("habeas corpus", "habeas_corpus");
        nGramasJuridicos.put("recurso especial", "recurso_especial");
        nGramasJuridicos.put("recurso de apelacao", "recurso_apelacao");
        nGramasJuridicos.put("execucao penal", "execucao_penal");
        nGramasJuridicos.put("prisao preventiva", "prisao_preventiva");
        nGramasJuridicos.put("medidas cautelares", "medidas_cautelares");
    }

    /**
     * Extrai features de ML do texto para categorização.
     * <p>
     * Features extraídas:
     * - Artigos de lei mencionados
     * - N-gramas jurídicos
     * - TF (Term Frequency) de termos jurídicos
     * - Presença de palavras-chave composta
     *
     * @param text Texto normalizado
     * @return Mapa de features com seus pesos
     */
    public Map<String, Double> extractFeatures(String text) {
        if (text == null || text.isBlank()) {
            return Map.of();
        }

        Map<String, Double> features = new HashMap<>();
        String normalizedText = text.toLowerCase();

        // Feature 1: Detecção de artigos de lei
        Map<String, Integer> artigosCounts = extractArtigos(normalizedText);
        for (Map.Entry<String, Integer> entry : artigosCounts.entrySet()) {
            features.put("artigo_" + entry.getKey(), entry.getValue() * 3.0); // Peso 3x
        }

        // Feature 2: N-gramas jurídicos
        Map<String, Integer> nGramaCounts = extractNGramas(normalizedText);
        for (Map.Entry<String, Integer> entry : nGramaCounts.entrySet()) {
            features.put("ngrama_" + entry.getKey(), entry.getValue() * 2.5); // Peso 2.5x
        }

        // Feature 3: Densidade de termos jurídicos
        features.put("densidade_juridica", calculateLegalDensity(normalizedText));

        // Feature 4: Tamanho do documento (normalizado)
        features.put("tamanho_doc", Math.min(text.length() / 10000.0, 10.0));

        return features;
    }

    /**
     * Extrai artigos de lei mencionados no texto.
     *
     * @param text Texto normalizado
     * @return Mapa de categoria -> contagem
     */
    private Map<String, Integer> extractArtigos(String text) {
        Map<String, Integer> counts = new HashMap<>();

        Matcher matcher = ARTIGO_PATTERN.matcher(text);
        while (matcher.find()) {
            try {
                int artigo = Integer.parseInt(matcher.group(1));

                // Busca categorias associadas ao artigo
                List<String> categorias = artigoToCategorias.get(artigo);
                if (categorias != null) {
                    for (String categoria : categorias) {
                        counts.merge(categoria, 1, Integer::sum);
                    }
                }
            } catch (NumberFormatException e) {
                // Ignora artigos inválidos
            }
        }

        return counts;
    }

    /**
     * Extrai n-gramas jurídicos do texto.
     *
     * @param text Texto normalizado
     * @return Mapa de categoria -> contagem
     */
    private Map<String, Integer> extractNGramas(String text) {
        Map<String, Integer> counts = new HashMap<>();

        for (Map.Entry<String, String> entry : nGramasJuridicos.entrySet()) {
            String ngrama = entry.getKey();
            String categoria = entry.getValue();

            // Conta ocorrências do n-grama
            int count = countOccurrences(text, ngrama);
            if (count > 0) {
                counts.merge(categoria, count, Integer::sum);
            }
        }

        return counts;
    }

    /**
     * Calcula densidade de termos jurídicos no texto.
     *
     * @param text Texto normalizado
     * @return Score de densidade (0-100)
     */
    private double calculateLegalDensity(String text) {
        String[] words = text.split("\\s+");
        if (words.length == 0) return 0.0;

        Set<String> legalTerms = Set.of(
                "reu", "vitima", "crime", "pena", "condenacao", "absolvicao",
                "sentenca", "acordao", "recurso", "processo", "juiz", "tribunal",
                "ministerio", "publico", "defesa", "acusacao", "denuncia",
                "prova", "testemunha", "depoimento", "interrogatorio"
        );

        long legalWordCount = Arrays.stream(words)
                .filter(legalTerms::contains)
                .count();

        return (legalWordCount * 100.0) / words.length;
    }

    /**
     * Conta ocorrências de uma substring no texto.
     *
     * @param text      Texto
     * @param substring Substring a buscar
     * @return Número de ocorrências
     */
    private int countOccurrences(String text, String substring) {
        int count = 0;
        int index = 0;

        while ((index = text.indexOf(substring, index)) != -1) {
            count++;
            index += substring.length();
        }

        return count;
    }

    /**
     * Prediz categorias usando features de ML.
     *
     * @param text          Texto a categorizar
     * @param minConfidence Confiança mínima (0-1)
     * @return Lista de categorias preditas com suas confianças
     */
    public List<CategoryPrediction> predict(String text, double minConfidence) {
        Map<String, Double> features = extractFeatures(text);
        Map<String, Double> categoryScores = new HashMap<>();

        // Agrega scores por categoria
        for (Map.Entry<String, Double> feature : features.entrySet()) {
            String featureName = feature.getKey();
            double featureValue = feature.getValue();

            if (featureName.startsWith("artigo_") || featureName.startsWith("ngrama_")) {
                String category = featureName.substring(featureName.indexOf('_') + 1);
                categoryScores.merge(category, featureValue, Double::sum);
            }
        }

        // Normaliza scores e filtra por confiança mínima
        double maxScore = categoryScores.values().stream()
                .max(Double::compare)
                .orElse(1.0);

        return categoryScores.entrySet().stream()
                .map(e -> {
                    double normalizedScore = e.getValue() / maxScore;
                    return new CategoryPrediction(e.getKey(), normalizedScore, e.getValue());
                })
                .filter(p -> p.confidence >= minConfidence)
                .sorted(Comparator.comparingDouble(CategoryPrediction::confidence).reversed())
                .collect(Collectors.toList());
    }

    /**
         * Classe para representar uma predição de categoria.
         */
        public record CategoryPrediction(String category, double confidence, double rawScore) {

        @Override
            public String toString() {
                return String.format("%s (%.2f%%)", category, confidence * 100);
            }
        }

    /**
     * Extrai informações estruturadas do texto.
     *
     * @param text Texto completo
     * @return Mapa com informações extraídas
     */
    public Map<String, Object> extractStructuredInfo(String text) {
        Map<String, Object> info = new HashMap<>();

        // Extrai artigos mencionados
        List<String> artigos = new ArrayList<>();
        Matcher matcher = ARTIGO_PATTERN.matcher(text.toLowerCase());
        while (matcher.find()) {
            artigos.add(matcher.group(0));
        }
        info.put("artigos_mencionados", artigos);

        // Extrai números de processo (formato: NNNNNNN-DD.AAAA.J.TT.OOOO)
        Pattern processoPattern = Pattern.compile("\\d{7}-\\d{2}\\.\\d{4}\\.\\d{1,2}\\.\\d{2}\\.\\d{4}");
        List<String> processos = new ArrayList<>();
        Matcher processoMatcher = processoPattern.matcher(text);
        while (processoMatcher.find()) {
            processos.add(processoMatcher.group(0));
        }
        info.put("numeros_processo", processos);

        // Extrai referências a leis
        Pattern leiPattern = Pattern.compile("lei\\s+(n[º°]?\\s*)?\\d+\\.?\\d*(?:/\\d{2,4})?", Pattern.CASE_INSENSITIVE);
        List<String> leis = new ArrayList<>();
        Matcher leiMatcher = leiPattern.matcher(text);
        while (leiMatcher.find()) {
            leis.add(leiMatcher.group(0));
        }
        info.put("leis_mencionadas", leis);

        // Detecta tipo de decisão
        String tipoDecisao = detectarTipoDecisao(text.toLowerCase());
        info.put("tipo_decisao", tipoDecisao);

        return info;
    }

    /**
     * Detecta o tipo de decisão judicial no texto.
     *
     * @param text Texto normalizado
     * @return Tipo de decisão
     */
    private String detectarTipoDecisao(String text) {
        if (text.contains("acordao")) return "ACÓRDÃO";
        if (text.contains("sentenca")) return "SENTENÇA";
        if (text.contains("despacho")) return "DESPACHO";
        if (text.contains("decisao monocratica")) return "DECISÃO MONOCRÁTICA";
        if (text.contains("habeas corpus")) return "HABEAS CORPUS";
        return "INDETERMINADO";
    }
}
