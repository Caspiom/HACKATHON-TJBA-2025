package com.TechSuits.Hackathon_TJBA_2025;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Classe principal da aplicação Spring Boot - Sistema de Pesquisa de Jurisprudência do TJBA.
 * <p>
 * Esta aplicação foi desenvolvida para o Hackathon TJBA 2025 pela equipe TechSuits
 * e tem como objetivo facilitar a pesquisa de jurisprudências através de:
 * <p>
 * - Extração automatizada de texto de documentos PDF
 * - Processamento em lote de múltiplos documentos
 * - Categorização inteligente de jurisprudências
 * - Armazenamento vetorial para busca semântica
 * - API REST para integração com sistemas externos
 * <p>
 * A aplicação utiliza:
 * - Spring Boot 3.x para infraestrutura
 * - Apache PDFBox para extração de texto de PDFs
 * - PostgreSQL com extensão pgvector para armazenamento vetorial
 * - Processamento assíncrono para melhor performance
 *
 * @author TechSuits - Marcelo Vinicius (MaViniciusDev) e Lucas Gaspari (caspiom)
 * @version 1.0.0
 * @since 2025
 */
@SpringBootApplication
public class HackathonTjba2025Application {

    /**
     * Método principal que inicializa a aplicação Spring Boot.
     *
     * @param args Argumentos de linha de comando (não utilizados)
	 */
	public static void main(String[] args) {
		SpringApplication.run(HackathonTjba2025Application.class, args);
	}

}
