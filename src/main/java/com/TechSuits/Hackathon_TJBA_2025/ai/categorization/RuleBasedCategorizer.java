package com.TechSuits.Hackathon_TJBA_2025.ai.categorization;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Serviço de categorização automática MULTI-LABEL de jurisprudências.
 * <p>
 * Sistema hierárquico de categorização com suporte a múltiplas categorias
 * por documento (ex: um processo pode ser PENAL + ROUBO_MAJORADO + ARMA_DE_FOGO).
 * <p>
 * Hierarquia de Categorias:
 *
 * ÁREA PRINCIPAL:
 * - PENAL: Direito penal e processual penal
 * - TRIBUTÁRIO: Direito tributário e fiscal
 * - TRABALHISTA: Direito do trabalho
 * - CIVIL: Direito civil geral
 * - FAMÍLIA: Direito de família
 * - CONSUMIDOR: Direito do consumidor
 * - CONSTITUCIONAL: Direito constitucional
 *
 * SUBCATEGORIAS PENAIS (Crimes específicos):
 * - HOMICIDIO: Homicídio simples, qualificado, culposo
 * - ROUBO: Roubo simples, majorado, qualificado
 * - FURTO: Furto simples, qualificado
 * - TRAFICO_DROGAS: Tráfico de drogas, associação para o tráfico
 * - PORTE_ARMA: Porte ilegal de arma de fogo
 * - CORRUPCAO: Corrupção ativa, passiva
 * - PECULATO: Peculato, desvio de recursos públicos
 * - ESTELIONATO: Estelionato e fraudes
 * - ESTUPRO: Crimes sexuais
 * - LATROCINIO: Latrocínio
 * - EXTORSAO: Extorsão, extorsão mediante sequestro
 * - LAVAGEM_DINHEIRO: Lavagem de dinheiro
 * - ORGANIZACAO_CRIMINOSA: Crime organizado, quadrilha
 * - FALSIFICACAO: Falsidade documental, ideológica
 * - LESAO_CORPORAL: Lesões corporais
 * - RECEPTACAO: Receptação
 * - EMBRIAGUEZ_VOLANTE: Embriaguez ao volante
 *
 * SUBCATEGORIAS PROCESSUAIS:
 * - HABEAS_CORPUS: Habeas corpus
 * - RECURSO_ESPECIAL: Recurso especial
 * - RECURSO_APELACAO: Apelação
 * - EXECUCAO_PENAL: Execução penal
 * - PRISAO_PREVENTIVA: Prisão preventiva
 * - MEDIDAS_CAUTELARES: Medidas cautelares diversas
 *
 * @author TechSuits - Hackathon TJBA 2025
 * @version 2.0 - Multi-label com subcategorias
 */
@Service
public class RuleBasedCategorizer {

    private final Map<String, List<String>> keywordsByCategory;
    private final int minScore;
    private final Map<String, String> categoryHierarchy; // filho -> pai

    /**
     * Construtor que inicializa o sistema de categorização multi-label.
     */
    public RuleBasedCategorizer() {
        Map<String, List<String>> map = new LinkedHashMap<>();

        // ========== CATEGORIAS PRINCIPAIS ==========

        // PENAL - Palavras gerais de direito penal
        map.put("penal", List.of(
                "crime", "réu", "pena", "tipicidade", "criminal", "condenação",
                "absolvição", "denúncia", "sentença penal", "processo penal",
                "código penal", "cp", "cpp", "ministério público", "promotor",
                "acusação", "defesa", "júri"
        ));

        // TRIBUTÁRIO
        map.put("tributário", List.of(
                "imposto", "icms", "ipi", "irpf", "irpj", "tributo", "fisco",
                "lançamento", "receita federal", "fazenda", "multa fiscal",
                "sonegação", "evasão fiscal", "crédito tributário"
        ));

        // TRABALHISTA
        map.put("trabalhista", List.of(
                "empregado", "empregador", "salário", "vínculo empregatício",
                "justa causa", "rescisão", "fgts", "inss", "clt", "reclamação trabalhista",
                "tst", "justiça do trabalho", "horas extras", "férias"
        ));

        // CIVIL
        map.put("civil", List.of(
                "contrato", "obrigação", "responsabilidade civil", "dano moral",
                "indenização", "código civil", "ação de cobrança", "despejo"
        ));

        // FAMÍLIA
        map.put("família", List.of(
                "guarda", "divórcio", "pensão alimentícia", "alimentos", "união estável",
                "partilha", "casamento", "filhos", "curatela", "tutela"
        ));

        // CONSUMIDOR
        map.put("consumidor", List.of(
                "cdc", "código de defesa do consumidor", "relação de consumo",
                "fornecedor", "produto", "serviço defeituoso", "vício", "procon"
        ));

        // ========== SUBCATEGORIAS PENAIS - CRIMES CONTRA O PATRIMÔNIO ==========

        map.put("roubo", List.of(
                "roubo", "art 157", "art. 157", "artigo 157", "subtrair",
                "grave ameaça", "violência", "res furtiva", "majorado",
                "roubo majorado", "concurso de agentes", "arma de fogo no roubo"
        ));

        map.put("furto", List.of(
                "furto", "art 155", "art. 155", "artigo 155", "subtração",
                "coisa alheia móvel", "furto qualificado", "rompimento de obstáculo",
                "escalada", "furto noturno"
        ));

        map.put("latrocinio", List.of(
                "latrocínio", "roubo seguido de morte", "art 157 § 3",
                "morte no roubo", "homicídio no roubo"
        ));

        map.put("extorsao", List.of(
                "extorsão", "art 158", "art. 158", "constrangimento ilegal",
                "vantagem indevida", "extorsão mediante sequestro", "resgate"
        ));

        map.put("receptacao", List.of(
                "receptação", "art 180", "art. 180", "produto de crime",
                "coisa produto de crime", "receptador"
        ));

        map.put("estelionato", List.of(
                "estelionato", "art 171", "art. 171", "fraude", "artifício",
                "meio fraudulento", "induzir em erro", "obter vantagem ilícita",
                "golpe", "falsidade", "engodo"
        ));

        // ========== CRIMES CONTRA A VIDA ==========

        map.put("homicidio", List.of(
                "homicídio", "art 121", "art. 121", "artigo 121", "matar alguém",
                "homicídio qualificado", "homicídio culposo", "motivo fútil",
                "motivo torpe", "feminicídio", "infanticídio"
        ));

        map.put("lesao_corporal", List.of(
                "lesão corporal", "art 129", "art. 129", "ofender integridade corporal",
                "lesão grave", "lesão gravíssima", "lesão leve", "violência doméstica"
        ));

        // ========== CRIMES CONTRA A DIGNIDADE SEXUAL ==========

        map.put("estupro", List.of(
                "estupro", "art 213", "art. 213", "violência sexual",
                "conjunção carnal", "ato libidinoso", "estupro de vulnerável",
                "art 217", "crime sexual"
        ));

        // ========== CRIMES DE TRÂNSITO ==========

        map.put("embriaguez_volante", List.of(
                "embriaguez ao volante", "art 306", "ctb", "código de trânsito",
                "dirigir embriagado", "alcoolemia", "bafômetro", "etilômetro"
        ));

        // ========== CRIMES RELACIONADOS A DROGAS ==========

        map.put("trafico_drogas", List.of(
                "tráfico", "tráfico de drogas", "art 33", "lei 11.343", "lei de drogas",
                "entorpecente", "substância entorpecente", "droga", "traficante",
                "mercancia", "associação para o tráfico", "art 35"
        ));

        // ========== CRIMES COM ARMAS ==========

        map.put("porte_arma", List.of(
                "porte ilegal", "porte de arma", "posse de arma", "estatuto do desarmamento",
                "lei 10.826", "arma de fogo", "munição", "arma branca",
                "arma de uso restrito", "arma irregular"
        ));

        // ========== CRIMES CONTRA A ADMINISTRAÇÃO PÚBLICA ==========

        map.put("corrupcao", List.of(
                "corrupção", "corrupção ativa", "corrupção passiva", "art 317",
                "art 333", "solicitar vantagem indevida", "oferecer vantagem",
                "propina", "suborno", "funcionário público"
        ));

        map.put("peculato", List.of(
                "peculato", "art 312", "desvio", "apropriação", "recursos públicos",
                "verba pública", "servidor público", "funcionário público"
        ));

        // ========== CRIMES ORGANIZACIONAIS ==========

        map.put("organizacao_criminosa", List.of(
                "organização criminosa", "crime organizado", "quadrilha", "bando",
                "associação criminosa", "art 288", "facção", "milícia"
        ));

        map.put("lavagem_dinheiro", List.of(
                "lavagem de dinheiro", "lei 9.613", "ocultação de bens",
                "dissimulação", "recursos de origem ilícita", "lavagem de capitais"
        ));

        // ========== CRIMES DOCUMENTAIS ==========

        map.put("falsificacao", List.of(
                "falsificação", "falsidade ideológica", "falsidade documental",
                "art 297", "art 298", "art 299", "documento falso",
                "documento público", "uso de documento falso"
        ));

        // ========== SUBCATEGORIAS PROCESSUAIS ==========

        map.put("habeas_corpus", List.of(
                "habeas corpus", "hc", "coação ilegal", "constrangimento ilegal",
                "liberdade de locomoção", "writ", "impetrante", "paciente"
        ));

        map.put("recurso_especial", List.of(
                "recurso especial", "resp", "stj", "superior tribunal de justiça",
                "violação de lei federal", "divergência jurisprudencial"
        ));

        map.put("recurso_apelacao", List.of(
                "apelação", "recurso de apelação", "apelante", "apelado",
                "tribunal de justiça", "segunda instância"
        ));

        map.put("execucao_penal", List.of(
                "execução penal", "lep", "lei de execução penal", "regime",
                "progressão", "livramento condicional", "remição", "detração",
                "pena privativa", "regime fechado", "regime semiaberto", "regime aberto"
        ));

        map.put("prisao_preventiva", List.of(
                "prisão preventiva", "custódia preventiva", "prisão cautelar",
                "garantia da ordem pública", "conveniência da instrução",
                "aplicação da lei penal", "segregação cautelar"
        ));

        map.put("medidas_cautelares", List.of(
                "medidas cautelares", "art 319", "monitoração eletrônica",
                "tornozeleira", "cautelar diversa", "comparecimento periódico",
                "proibição de ausentar-se", "suspensão de função"
        ));

        this.keywordsByCategory = Collections.unmodifiableMap(map);
        this.minScore = 2; // Requer pelo menos 2 ocorrências

        // Define hierarquia (subcategoria -> categoria pai)
        Map<String, String> hierarchy = new HashMap<>();

        // Subcategorias penais
        hierarchy.put("roubo", "penal");
        hierarchy.put("furto", "penal");
        hierarchy.put("latrocinio", "penal");
        hierarchy.put("extorsao", "penal");
        hierarchy.put("receptacao", "penal");
        hierarchy.put("estelionato", "penal");
        hierarchy.put("homicidio", "penal");
        hierarchy.put("lesao_corporal", "penal");
        hierarchy.put("estupro", "penal");
        hierarchy.put("embriaguez_volante", "penal");
        hierarchy.put("trafico_drogas", "penal");
        hierarchy.put("porte_arma", "penal");
        hierarchy.put("corrupcao", "penal");
        hierarchy.put("peculato", "penal");
        hierarchy.put("organizacao_criminosa", "penal");
        hierarchy.put("lavagem_dinheiro", "penal");
        hierarchy.put("falsificacao", "penal");

        // Subcategorias processuais
        hierarchy.put("habeas_corpus", "penal");
        hierarchy.put("recurso_especial", "processual");
        hierarchy.put("recurso_apelacao", "processual");
        hierarchy.put("execucao_penal", "penal");
        hierarchy.put("prisao_preventiva", "penal");
        hierarchy.put("medidas_cautelares", "penal");

        this.categoryHierarchy = Collections.unmodifiableMap(hierarchy);
    }

    /**
     * Categoriza um texto retornando TODAS as categorias que atingem o score mínimo.
     * Suporta múltiplas categorias por documento (multi-label).
     *
     * @param rawText Texto bruto da jurisprudência
     * @return Lista de categorias identificadas (ordenadas por score decrescente)
     */
    public List<String> categorizeMulti(String rawText) {
        if (rawText == null || rawText.isBlank()) return List.of();

        String text = normalize(rawText);

        return keywordsByCategory.entrySet().stream()
                .map(e -> Map.entry(e.getKey(), score(text, e.getValue())))
                .filter(en -> en.getValue() >= minScore)
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /**
     * Categoriza retornando apenas a categoria principal (backward compatibility).
     *
     * @param rawText Texto bruto da jurisprudência
     * @return Optional contendo a categoria com maior pontuação
     */
    public Optional<String> categorize(String rawText) {
        List<String> categories = categorizeMulti(rawText);
        return categories.isEmpty() ? Optional.empty() : Optional.of(categories.get(0));
    }

    /**
     * Retorna resultado detalhado com todas as categorias e seus scores.
     *
     * @param rawText Texto a ser analisado
     * @return Objeto com categorias, scores e hierarquia
     */
    public CategorizationResult categorizeDetailed(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return new CategorizationResult(List.of(), Map.of(), List.of());
        }

        String text = normalize(rawText);
        Map<String, Integer> allScores = new LinkedHashMap<>();

        for (var e : keywordsByCategory.entrySet()) {
            allScores.put(e.getKey(), score(text, e.getValue()));
        }

        List<String> categories = allScores.entrySet().stream()
                .filter(e -> e.getValue() >= minScore)
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        // Identifica categorias principais (pais)
        Set<String> mainCategories = categories.stream()
                .map(cat -> categoryHierarchy.getOrDefault(cat, cat))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return new CategorizationResult(categories, allScores, new ArrayList<>(mainCategories));
    }

    /**
     * Retorna as pontuações de todas as categorias para um texto.
     *
     * Útil para análise e debug, permitindo ver quão próximo o texto
     * está de cada categoria jurídica.
     *
     * @param rawText Texto a ser analisado
     * @return Mapa com pontuação de cada categoria (0 se nenhuma palavra-chave encontrada)
     */
    public Map<String, Integer> scoreAll(String rawText) {
        if (rawText == null) return Map.of();

        String text = normalize(rawText);
        Map<String, Integer> scores = new LinkedHashMap<>();

        for (var e : keywordsByCategory.entrySet()) {
            scores.put(e.getKey(), score(text, e.getValue()));
        }

        return scores;
    }

    /**
     * Alias para scoreAll() - mantido para compatibilidade com ValidationController.
     *
     * @param rawText Texto a ser analisado
     * @return Mapa com pontuação de cada categoria
     */
    public Map<String, Integer> getAllScores(String rawText) {
        return scoreAll(rawText);
    }

    /**
     * Calcula a pontuação de um texto para uma lista de palavras-chave.
     *
     * Conta o número total de ocorrências de todas as palavras-chave no texto.
     * Usa boundary matching (\b) para evitar falsos positivos em palavras parciais.
     *
     * @param text Texto normalizado
     * @param kws Lista de palavras-chave a buscar
     * @return Número total de ocorrências encontradas
     */
    private static int score(String text, List<String> kws) {
        int score = 0;

        for (String kw : kws) {
            String k = normalize(kw);

            // Cria padrão regex com word boundaries para match exato
            Pattern p = Pattern.compile("\\b" + Pattern.quote(k) + "\\b");
            var m = p.matcher(text);

            // Conta todas as ocorrências da palavra-chave
            while (m.find()) score++;
        }

        return score;
    }

    /**
     * Normaliza texto para comparação uniforme.
     *
     * Operações realizadas:
     * 1. Remove acentos (NFD decomposition + remoção de marcas diacríticas)
     * 2. Converte para minúsculas
     * 3. Remove caracteres especiais e pontuação
     * 4. Normaliza espaços em branco
     *
     * Exemplo: "Réu condenado à pena" → "reu condenado a pena"
     *
     * @param s String a ser normalizada
     * @return String normalizada pronta para comparação
     */
    private static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD) // Decompõe caracteres acentuados
                .replaceAll("\\p{M}+", "") // Remove marcas diacríticas (acentos)
                .toLowerCase(Locale.ROOT) // Converte para minúsculas
                .replace('\u00A0', ' ') // Substitui non-breaking space por espaço normal
                .replaceAll("[\\r\\t]+", " ") // Normaliza quebras de linha e tabs
                .replaceAll("[^\\p{L}\\p{N} ]+", " ") // Remove pontuação, mantém letras/números
                .replaceAll(" +", " ") // Normaliza múltiplos espaços em um único
                .trim(); // Remove espaços das extremidades
    }

    /**
         * Classe de resultado detalhado da categorização.
         */
        public record CategorizationResult(List<String> categories, Map<String, Integer> scores,
                                           List<String> mainCategories) {

        public boolean hasCategory(String category) {
                return categories.contains(category);
            }

            public int getScore(String category) {
                return scores.getOrDefault(category, 0);
            }
        }
}
