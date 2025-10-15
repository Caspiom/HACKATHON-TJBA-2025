package com.TechSuits.Hackathon_TJBA_2025.ai.vector;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Entidade que representa um documento completo de jurisprudência do TJBA.
 * Contém todos os metadados extraídos do PDF original.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Entity
@Table(name = "jurisprudence_documents")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JurisprudenceDocument {

    /**
     * Identificador único do documento.
     */
    @Id
    private UUID id;

    /**
     * Número do processo (ex: "0016479-71.2004.8.05.0080").
     */
    @Column(name = "numero_processo", length = 50, unique = true)
    private String numeroProcesso;

    /**
     * Data de publicação do acórdão.
     */
    @Column(name = "data_publicacao")
    private LocalDate dataPublicacao;

    /**
     * Órgão julgador (ex: "Segunda Câmara Criminal - Primeira Turma").
     */
    @Column(name = "orgao_julgador", length = 200)
    private String orgaoJulgador;

    /**
     * Nome do relator do processo.
     */
    @Column(name = "relator", length = 200)
    private String relator;

    /**
     * Classe processual (ex: "Recurso em Sentido Estrito", "Habeas Corpus").
     */
    @Column(name = "classe", length = 100)
    private String classe;

    /**
     * Ementa completa do julgado.
     */
    @Column(name = "ementa", columnDefinition = "text")
    private String ementa;

    /**
     * Texto completo extraído do PDF.
     */
    @Column(name = "texto_completo", columnDefinition = "text")
    private String textoCompleto;

    /**
     * Categoria principal do documento (ex: "penal", "cível").
     */
    @Column(name = "categoria", length = 50)
    private String categoria;

    /**
     * Subcategorias/tipos de caso (ex: "porte_ilegal_arma", "roubo_majorado").
     * Armazenado como JSON array.
     */
    @Column(name = "tipos_caso", columnDefinition = "text")
    private String tiposCaso;

    /**
     * Nome do arquivo PDF original.
     */
    @Column(name = "nome_arquivo", length = 255)
    private String nomeArquivo;

    /**
     * Caminho relativo para o PDF na pasta processed.
     */
    @Column(name = "pdf_path", length = 500)
    private String pdfPath;

    /**
     * Caminho relativo para o TXT extraído.
     */
    @Column(name = "txt_path", length = 500)
    private String txtPath;

    /**
     * Status do processamento (PENDING, PROCESSED, INDEXED, FAILED).
     */
    @Column(name = "status", length = 20)
    private String status;

    /**
     * Quantidade de vezes que este documento foi citado por outros.
     */
    @Column(name = "citacoes_count")
    private Integer citacoesCount;

    /**
     * Data e hora de criação do registro.
     */
    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    /**
     * Data e hora da última atualização.
     */
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = OffsetDateTime.now();
        updatedAt = OffsetDateTime.now();
        if (citacoesCount == null) {
            citacoesCount = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}

