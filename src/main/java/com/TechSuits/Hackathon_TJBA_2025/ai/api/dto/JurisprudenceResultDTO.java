package com.TechSuits.Hackathon_TJBA_2025.ai.api.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * DTO para resposta de resultados de busca de jurisprudência.
 * Estrutura compatível com o frontend React.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JurisprudenceResultDTO {

    /**
     * Identificador único do documento.
     */
    private UUID id;

    /**
     * Número do processo (ex: "0016479-71.2004.8.05.0080").
     */
    private String numeroProcesso;

    /**
     * Data de publicação formatada (ex: "10/10/2025").
     */
    @JsonFormat(pattern = "dd/MM/yyyy")
    private LocalDate dataPublicacao;

    /**
     * Órgão julgador.
     */
    private String orgaoJulgador;

    /**
     * Nome do relator.
     */
    private String relator;

    /**
     * Classe processual.
     */
    private String classe;

    /**
     * Ementa completa ou resumida.
     */
    private String ementa;

    /**
     * URL para download do PDF.
     */
    private String pdfUrl;

    /**
     * Categoria do documento.
     */
    private String categoria;

    /**
     * Quantidade de citações.
     */
    private Integer citacoesCount;

    /**
     * Score de relevância da busca (quando aplicável).
     */
    private Double score;
}

