package com.TechSuits.Hackathon_TJBA_2025.ai.vector;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Entidade JPA que representa um chunk (fragmento) de texto de jurisprudência
 * armazenado com seu embedding vetorial para busca semântica.
 * <p>
 * Esta entidade é o coração do sistema de busca vetorial, permitindo:
 * - Armazenar textos de jurisprudências divididos em chunks gerenciáveis
 * - Associar cada chunk a um embedding vetorial de 768 dimensões
 * - Realizar buscas por similaridade semântica usando pgvector
 * - Categorizar automaticamente o conteúdo jurídico
 * <p>
 * A divisão em chunks permite:
 * - Processar documentos grandes de forma eficiente
 * - Melhorar a precisão das buscas (chunks menores = contexto mais focado)
 * - Reduzir uso de memória durante processamento
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Entity
@Table(name = "jurisprudence_chunks")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JurisprudenceChunk {

    /**
     * Identificador único do chunk.
     * Gerado como UUID para garantir unicidade global.
     */
    @Id
    private UUID id;

    /**
     * Identificador do documento jurídico original.
     * Múltiplos chunks podem pertencer ao mesmo documento.
     */
    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    /**
     * Índice sequencial do chunk dentro do documento.
     * Permite reconstruir a ordem original dos fragmentos.
     */
    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    /**
     * Categoria jurídica do chunk (ex: "ROUBO", "HOMICÍDIO", "TRÁFICO").
     * Inferida automaticamente pelo categorizador baseado em regras.
     * Máximo 80 caracteres.
     */
    @Column(length = 80)
    private String category;

    /**
     * Texto do fragmento da jurisprudência.
     * Contém o conteúdo textual extraído do PDF e processado.
     */
    @Column(columnDefinition = "text", nullable = false)
    private String text;

    /**
     * Embedding vetorial de 768 dimensões do texto.
     *
     * Este vetor representa o significado semântico do texto em um espaço
     * vetorial de alta dimensão, permitindo calcular similaridade entre textos
     * através de operações matemáticas (distância cosseno, euclidiana, etc).
     *
     * O PostgreSQL armazena este campo usando a extensão pgvector.
     * O converter PGVectorAttributeConverter traduz entre float[] (Java) e vector (PostgreSQL).
     */
    @Convert(converter = PGVectorAttributeConverter.class)
    @JdbcTypeCode(SqlTypes.OTHER)
    @Column(name = "embedding", columnDefinition = "vector(768)", nullable = false)
    private float[] embedding;

    /**
     * Data e hora de criação do registro.
     * Preenchido automaticamente pelo banco de dados (DEFAULT NOW()).
     */
    @Column(name = "created_at", updatable = false, insertable = false)
    private OffsetDateTime createdAt;
}
