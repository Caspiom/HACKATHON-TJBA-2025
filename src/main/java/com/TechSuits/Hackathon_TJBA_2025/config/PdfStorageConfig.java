package com.TechSuits.Hackathon_TJBA_2025.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Configuração de caminhos para armazenamento de PDFs.
 * <p>
 * Define os diretórios onde os PDFs serão armazenados em diferentes
 * estágios do processamento (bruto, processado, falha).
 * <p>
 * Os valores podem ser sobrescritos via application.yml ou variáveis de ambiente.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Configuration
@ConfigurationProperties(prefix = "app.pdfs")
public class PdfStorageConfig {

    private String rawPath = "./data/pdfs/raw";
    private String processedPath = "./data/pdfs/processed";
    private String failedPath = "./data/pdfs/failed";
    private String txtPath = "./data/pdfs/txt";

    /**
     * Retorna o caminho onde PDFs brutos são depositados pelo scraper.
     *
     * @return Path para a pasta de PDFs não processados
     */
    public Path getRawPath() {
        return Paths.get(rawPath);
    }

    public void setRawPath(String rawPath) {
        this.rawPath = rawPath;
    }

    /**
     * Retorna o caminho onde PDFs processados com sucesso são movidos.
     *
     * @return Path para a pasta de PDFs processados
     */
    public Path getProcessedPath() {
        return Paths.get(processedPath);
    }

    public void setProcessedPath(String processedPath) {
        this.processedPath = processedPath;
    }

    /**
     * Retorna o caminho onde PDFs com falha no processamento são movidos.
     *
     * @return Path para a pasta de PDFs com erro
     */
    public Path getFailedPath() {
        return Paths.get(failedPath);
    }

    public void setFailedPath(String failedPath) {
        this.failedPath = failedPath;
    }

    /**
     * Retorna o caminho onde arquivos TXT extraídos dos PDFs são salvos.
     *
     * @return Path para a pasta de arquivos TXT
     */
    public Path getTxtPath() {
        return Paths.get(txtPath);
    }

    public void setTxtPath(String txtPath) {
        this.txtPath = txtPath;
    }
}
