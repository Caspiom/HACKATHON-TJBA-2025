package com.TechSuits.Hackathon_TJBA_2025.ai.vector;

import com.pgvector.PGvector;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.postgresql.util.PGobject;

/**
 * Conversor JPA para traduzir entre arrays de float (Java) e tipo vector do PostgreSQL.
 * <p>
 * Este conversor é necessário porque o JPA não sabe nativamente como lidar com
 * o tipo vector do pgvector. Ele realiza a conversão bidirecional:
 * <p>
 * Java → PostgreSQL:
 * - float[] → PGvector → tipo 'vector' no banco
 * <p>
 * PostgreSQL → Java:
 * - tipo 'vector' → PGvector ou PGobject → float[]
 * <p>
 * É utilizado pela anotação @Convert na entidade JurisprudenceChunk para
 * automatizar a persistência de embeddings vetoriais.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Converter()
public class PGVectorAttributeConverter implements AttributeConverter<float[], Object> {

    /**
     * Converte array de float (Java) para objeto PGvector (PostgreSQL).
     *
     * Chamado automaticamente pelo JPA ao persistir uma entidade que contém
     * um campo de embedding vetorial.
     *
     * @param attribute Array de float contendo o embedding (null é permitido)
     * @return PGvector pronto para ser armazenado no banco, ou null
     */
    @Override
    public Object convertToDatabaseColumn(float[] attribute) {
        if (attribute == null) return null;
        return new PGvector(attribute);
    }

    /**
     * Converte dados do PostgreSQL de volta para array de float (Java).
     *
     * Suporta múltiplos formatos de entrada porque o PostgreSQL e o driver JDBC
     * podem retornar o vetor em diferentes representações:
     * - PGvector: formato nativo da biblioteca pgvector-java
     * - PGobject: formato genérico do driver PostgreSQL
     * - String: representação textual do vetor (ex: "[0.1, 0.2, 0.3]")
     *
     * @param dbData Dados retornados do banco de dados
     * @return Array de float contendo o embedding, ou null se conversão falhar
     */
    @Override
    public float[] convertToEntityAttribute(Object dbData) {
        // Trata null
        switch (dbData) {
            case null -> {
                return null;
            }
            // Conversão direta de PGvector
            case PGvector v -> {
                return v.toArray();
            }
            // Conversão de PGobject (formato genérico do PostgreSQL)
            case PGobject pgo when pgo.getValue() != null -> {
                try {
                    return new PGvector(pgo.getValue()).toArray();
                } catch (Exception ignored) {
                    /* Se falhar, tenta outros formatos */
                }
            }
            default -> {
                // Continua para tentar converter como String
            }
        }

        // Tentativa de conversão a partir de String
        if (dbData instanceof String s) {
            try {
                return new PGvector(s).toArray();
            } catch (Exception ignored) {
                return null;
            }
        }

        // Se nenhum formato foi reconhecido, retorna null
        return null;
    }
}
