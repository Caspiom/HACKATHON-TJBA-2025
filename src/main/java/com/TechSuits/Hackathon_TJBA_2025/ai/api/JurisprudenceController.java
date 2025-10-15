package com.TechSuits.Hackathon_TJBA_2025.ai.api;

import com.TechSuits.Hackathon_TJBA_2025.ai.api.dto.JurisprudenceResultDTO;
import com.TechSuits.Hackathon_TJBA_2025.ai.embeddings.EmbeddingGenerator;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.JurisprudenceDocument;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.JurisprudenceDocumentRepository;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.VectorStoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller REST para busca e consulta de jurisprudências.
 * Endpoints projetados para integração com frontend React.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@RestController
@RequestMapping("/api/jurisprudence")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class JurisprudenceController {

    private final JurisprudenceDocumentRepository documentRepository;
    private final EmbeddingGenerator embeddingGenerator;
    private final VectorStoreService vectorStoreService;

    /**
     * GET /api/jurisprudence/search
     * <p>
     * Busca jurisprudências com filtros combinados.
     * Suporta busca textual (lexical) e filtros por metadados.
     * <p>
     * Parâmetros:
     * - q: termo de busca textual (opcional)
     * - categoria: filtro por categoria (ex: "penal")
     * - dataInicio: data inicial (formato: yyyy-MM-dd)
     * - dataFim: data final (formato: yyyy-MM-dd)
     * - relator: filtro por nome do relator
     * - orgaoJulgador: filtro por órgão julgador
     * - classe: filtro por classe processual
     * - page: número da página (default: 0)
     * - size: tamanho da página (default: 9)
     * - sort: campo de ordenação (default: dataPublicacao,desc)
     * <p>
     * Exemplo:
     * GET /api/jurisprudence/search?q=roubo&categoria=penal&page=0&size=9
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(required = false) String relator,
            @RequestParam(required = false) String orgaoJulgador,
            @RequestParam(required = false) String classe,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "9") int size,
            @RequestParam(defaultValue = "dataPublicacao,desc") String sort) {

        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("asc")
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));

        Page<JurisprudenceDocument> documentPage;

        if (q != null && !q.isBlank()) {
            // Busca vetorial semântica
            documentPage = searchWithSemanticQuery(q, categoria, dataInicio, dataFim,
                    relator, orgaoJulgador, classe, pageable);
        } else {
            // Busca com filtros apenas
            documentPage = documentRepository.findWithFilters(
                    categoria, dataInicio, dataFim, relator, orgaoJulgador, classe, pageable);
        }

        List<JurisprudenceResultDTO> results = documentPage.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("results", results);
        response.put("currentPage", documentPage.getNumber());
        response.put("totalPages", documentPage.getTotalPages());
        response.put("totalElements", documentPage.getTotalElements());
        response.put("hasNext", documentPage.hasNext());
        response.put("hasPrevious", documentPage.hasPrevious());

        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/jurisprudence/{id}
     * <p>
     * Obtém detalhes completos de uma jurisprudência pelo ID.
     * <p>
     * Exemplo:
     * GET /api/jurisprudence/550e8400-e29b-41d4-a716-446655440000
     */
    @GetMapping("/{id}")
    public ResponseEntity<JurisprudenceResultDTO> getById(@PathVariable UUID id) {
        return documentRepository.findById(id)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/jurisprudence/processo/{numeroProcesso}
     * <p>
     * Busca jurisprudência pelo número do processo.
     * <p>
     * Exemplo:
     * GET /api/jurisprudence/processo/0016479-71.2004.8.05.0080
     */
    @GetMapping("/processo/{numeroProcesso}")
    public ResponseEntity<JurisprudenceResultDTO> getByNumeroProcesso(@PathVariable String numeroProcesso) {
        return documentRepository.findByNumeroProcesso(numeroProcesso)
                .map(this::convertToDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/jurisprudence/recent
     * <p>
     * Retorna as jurisprudências mais recentes.
     * <p>
     * Parâmetros:
     * - limit: quantidade de resultados (default: 10, max: 50)
     * <p>
     * Exemplo:
     * GET /api/jurisprudence/recent?limit=9
     */
    @GetMapping("/recent")
    public ResponseEntity<List<JurisprudenceResultDTO>> getRecent(
            @RequestParam(defaultValue = "10") int limit) {

        int safeLiit = Math.min(Math.max(1, limit), 50);
        Pageable pageable = PageRequest.of(0, safeLiit, Sort.by(Sort.Direction.DESC, "dataPublicacao"));

        Page<JurisprudenceDocument> page = documentRepository.findAll(pageable);
        List<JurisprudenceResultDTO> results = page.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(results);
    }

    /**
     * GET /api/jurisprudence/most-cited
     * <p>
     * Retorna as jurisprudências mais citadas.
     * <p>
     * Exemplo:
     * GET /api/jurisprudence/most-cited
     */
    @GetMapping("/most-cited")
    public ResponseEntity<List<JurisprudenceResultDTO>> getMostCited() {
        List<JurisprudenceDocument> documents = documentRepository.findTop10ByOrderByCitacoesCountDesc();
        List<JurisprudenceResultDTO> results = documents.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(results);
    }

    /**
     * GET /api/jurisprudence/stats
     * <p>
     * Retorna estatísticas gerais sobre a base de jurisprudências.
     * <p>
     * Exemplo:
     * GET /api/jurisprudence/stats
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        Map<String, Object> stats = new HashMap<>();

        long totalDocs = documentRepository.count();
        stats.put("totalDocuments", totalDocs);

        List<Object[]> categoryCounts = documentRepository.countByCategoria();
        Map<String, Long> categoryMap = new HashMap<>();
        for (Object[] row : categoryCounts) {
            categoryMap.put((String) row[0], ((Number) row[1]).longValue());
        }
        stats.put("documentsByCategory", categoryMap);

        return ResponseEntity.ok(stats);
    }

    /**
     * Busca semântica combinada com filtros.
     * Usa embeddings para buscar documentos semanticamente similares.
     */
    private Page<JurisprudenceDocument> searchWithSemanticQuery(
            String query, String categoria, LocalDate dataInicio, LocalDate dataFim,
            String relator, String orgaoJulgador, String classe, Pageable pageable) {

        // Gera embedding da query
        float[] queryEmbedding = embeddingGenerator.embed(query);

        // Busca por similaridade vetorial
        var vectorResults = vectorStoreService.searchByVector(queryEmbedding, 100);

        // Extrai IDs dos documentos encontrados
        Set<UUID> documentIds = vectorResults.stream()
                .map(r -> r.documentId())
                .collect(Collectors.toSet());

        if (documentIds.isEmpty()) {
            return Page.empty(pageable);
        }

        // Busca os documentos completos aplicando filtros
        List<JurisprudenceDocument> allDocs = documentRepository.findAllById(documentIds);

        // Aplica filtros manualmente
        List<JurisprudenceDocument> filtered = allDocs.stream()
                .filter(doc -> categoria == null || categoria.equals(doc.getCategoria()))
                .filter(doc -> dataInicio == null || doc.getDataPublicacao() == null ||
                        !doc.getDataPublicacao().isBefore(dataInicio))
                .filter(doc -> dataFim == null || doc.getDataPublicacao() == null ||
                        !doc.getDataPublicacao().isAfter(dataFim))
                .filter(doc -> relator == null || (doc.getRelator() != null &&
                        doc.getRelator().toLowerCase().contains(relator.toLowerCase())))
                .filter(doc -> orgaoJulgador == null || (doc.getOrgaoJulgador() != null &&
                        doc.getOrgaoJulgador().toLowerCase().contains(orgaoJulgador.toLowerCase())))
                .filter(doc -> classe == null || (doc.getClasse() != null &&
                        doc.getClasse().toLowerCase().contains(classe.toLowerCase())))
                .toList();

        // Implementa paginação manual
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), filtered.size());
        List<JurisprudenceDocument> pageContent = start < filtered.size()
                ? filtered.subList(start, end)
                : Collections.emptyList();

        return new org.springframework.data.domain.PageImpl<>(
                pageContent, pageable, filtered.size());
    }

    /**
     * Converte entidade para DTO de resposta.
     */
    private JurisprudenceResultDTO convertToDTO(JurisprudenceDocument doc) {
        return JurisprudenceResultDTO.builder()
                .id(doc.getId())
                .numeroProcesso(doc.getNumeroProcesso())
                .dataPublicacao(doc.getDataPublicacao())
                .orgaoJulgador(doc.getOrgaoJulgador())
                .relator(doc.getRelator())
                .classe(doc.getClasse())
                .ementa(truncateEmenta(doc.getEmenta()))
                .pdfUrl("/api/jurisprudence/" + doc.getId() + "/pdf")
                .categoria(doc.getCategoria())
                .citacoesCount(doc.getCitacoesCount())
                .build();
    }

    /**
     * Trunca a ementa para exibição resumida.
     */
    private String truncateEmenta(String ementa) {
        if (ementa == null) return "";
        if (ementa.length() <= 300) return ementa;
        return ementa.substring(0, 297) + "...";
    }

    /**
     * GET /api/jurisprudence/{id}/pdf
     * <p>
     * Download do PDF original do documento.
     */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<String> downloadPdf(@PathVariable UUID id) {
        Optional<JurisprudenceDocument> docOpt = documentRepository.findById(id);

        if (docOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        JurisprudenceDocument doc = docOpt.get();
        if (doc.getPdfPath() == null) {
            return ResponseEntity.notFound().build();
        }

        // TODO: Implementar download real do arquivo
        // Por enquanto retorna o caminho
        return ResponseEntity.ok(doc.getPdfPath());
    }
}

