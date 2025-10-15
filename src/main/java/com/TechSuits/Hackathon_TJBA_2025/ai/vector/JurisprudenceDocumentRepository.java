package com.TechSuits.Hackathon_TJBA_2025.ai.vector;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository para acesso aos documentos de jurisprudência.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Repository
public interface JurisprudenceDocumentRepository extends JpaRepository<JurisprudenceDocument, UUID> {

    /**
     * Busca documento pelo número do processo.
     */
    Optional<JurisprudenceDocument> findByNumeroProcesso(String numeroProcesso);

    /**
     * Busca documentos por categoria.
     */
    Page<JurisprudenceDocument> findByCategoria(String categoria, Pageable pageable);

    /**
     * Busca documentos por relator.
     */
    Page<JurisprudenceDocument> findByRelatorContainingIgnoreCase(String relator, Pageable pageable);

    /**
     * Busca documentos por órgão julgador.
     */
    Page<JurisprudenceDocument> findByOrgaoJulgadorContainingIgnoreCase(String orgaoJulgador, Pageable pageable);

    /**
     * Busca documentos por classe processual.
     */
    Page<JurisprudenceDocument> findByClasseContainingIgnoreCase(String classe, Pageable pageable);

    /**
     * Busca documentos por intervalo de datas.
     */
    Page<JurisprudenceDocument> findByDataPublicacaoBetween(LocalDate inicio, LocalDate fim, Pageable pageable);

    /**
     * Busca documentos com filtros combinados.
     */
    @Query("SELECT d FROM JurisprudenceDocument d WHERE " +
            "(:categoria IS NULL OR d.categoria = :categoria) AND " +
            "(CAST(:dataInicio AS date) IS NULL OR d.dataPublicacao >= :dataInicio) AND " +
            "(CAST(:dataFim AS date) IS NULL OR d.dataPublicacao <= :dataFim) AND " +
            "(:relator IS NULL OR LOWER(d.relator) LIKE LOWER(CONCAT('%', :relator, '%'))) AND " +
            "(:orgaoJulgador IS NULL OR LOWER(d.orgaoJulgador) LIKE LOWER(CONCAT('%', :orgaoJulgador, '%'))) AND " +
            "(:classe IS NULL OR LOWER(d.classe) LIKE LOWER(CONCAT('%', :classe, '%')))")
    Page<JurisprudenceDocument> findWithFilters(
            @Param("categoria") String categoria,
            @Param("dataInicio") LocalDate dataInicio,
            @Param("dataFim") LocalDate dataFim,
            @Param("relator") String relator,
            @Param("orgaoJulgador") String orgaoJulgador,
            @Param("classe") String classe,
            Pageable pageable
    );

    /**
     * Busca os documentos mais citados.
     */
    List<JurisprudenceDocument> findTop10ByOrderByCitacoesCountDesc();

    /**
     * Conta documentos por categoria.
     */
    @Query("SELECT d.categoria, COUNT(d) FROM JurisprudenceDocument d GROUP BY d.categoria")
    List<Object[]> countByCategoria();
}

