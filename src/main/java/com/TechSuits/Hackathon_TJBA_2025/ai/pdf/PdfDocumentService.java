package com.TechSuits.Hackathon_TJBA_2025.ai.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Formatter;
import java.util.List;
import java.util.zip.GZIPOutputStream;

/**
 * Serviço responsável pela extração e processamento de texto de documentos PDF.
 * <p>
 * Esta classe fornece funcionalidades para:
 * - Extrair texto completo de PDFs
 * - Extrair texto página por página
 * - Verificar se um PDF possui texto extraível
 * - Comprimir texto usando GZIP
 * - Calcular hash SHA-256 para verificação de integridade
 * - Normalizar texto removendo acentos e caracteres especiais
 * <p>
 * Utiliza a biblioteca Apache PDFBox para manipulação de arquivos PDF.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Service
public class PdfDocumentService {

    /**
     * Extrai todo o texto de um documento PDF.
     *
     * O texto é extraído preservando a ordem de posição dos elementos na página
     * e é normalizado removendo acentos e caracteres especiais.
     *
     * @param pdfPath Caminho do arquivo PDF a ser processado
     * @return String contendo todo o texto extraído e normalizado do PDF
     * @throws IOException Se houver erro ao ler o arquivo ou se o PDF estiver criptografado
     */
    public String extractFullText(Path pdfPath) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdfPath.toFile())) {
            // Garante que o PDF não está criptografado
            ensureNotEncrypted(doc);

            // Configura o extrator de texto
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true); // Ordena o texto pela posição na página

            // Extrai e normaliza o texto
            String text = stripper.getText(doc);
            return normalizeText(text);
        }
    }

    /**
     * Extrai o texto do PDF separado por páginas.
     *
     * Cada elemento da lista retornada corresponde ao texto de uma página
     * do documento. Útil para processar documentos grandes de forma incremental.
     *
     * @param pdfPath Caminho do arquivo PDF a ser processado
     * @return Lista de strings, onde cada elemento é o texto de uma página
     * @throws IOException Se houver erro ao ler o arquivo ou se o PDF estiver criptografado
     */
    public List<String> extractTextByPage(Path pdfPath) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdfPath.toFile())) {
            ensureNotEncrypted(doc);

            int pages = doc.getNumberOfPages();
            List<String> out = new ArrayList<>(pages);

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);

            // Itera sobre cada página individualmente
            for (int i = 1; i <= pages; i++) {
                stripper.setStartPage(i);
                stripper.setEndPage(i);
                out.add(normalizeText(stripper.getText(doc)));
            }
            return out;
        }
    }

    /**
     * Verifica se o PDF possui texto extraível (não é apenas imagens escaneadas).
     *
     * Analisa as primeiras 3 páginas do documento para verificar se contém
     * pelo menos 30 caracteres de texto extraível. PDFs escaneados sem OCR
     * retornarão false.
     *
     * @param pdfPath Caminho do arquivo PDF a ser verificado
     * @return true se o PDF possui texto extraível, false caso contrário
     * @throws IOException Se houver erro ao ler o arquivo
     */
    public boolean hasExtractableText(Path pdfPath) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdfPath.toFile())) {
            ensureNotEncrypted(doc);

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);

            // Verifica apenas as primeiras 3 páginas como amostra
            stripper.setStartPage(1);
            stripper.setEndPage(Math.min(3, doc.getNumberOfPages()));

            String sample = stripper.getText(doc);

            // Considera que tem texto extraível se tiver mais de 30 caracteres (sem espaços)
            return sample != null && sample.replaceAll("\\s+", "").length() > 30;
        }
    }

    /**
     * Comprime o texto usando GZIP para economizar espaço de armazenamento.
     *
     * Útil para armazenar grandes volumes de texto extraído de jurisprudências
     * no banco de dados de forma mais eficiente.
     *
     * @param text Texto a ser comprimido
     * @return Array de bytes contendo o texto comprimido em formato GZIP
     * @throws IOException Se houver erro durante a compressão
     */
    public byte[] gzipText(String text) throws IOException {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);

        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             GZIPOutputStream gzip = new GZIPOutputStream(bos)) {
            gzip.write(data);
            gzip.finish();
            return bos.toByteArray();
        }
    }

    /**
     * Calcula o hash SHA-256 de um arquivo PDF.
     *
     * O hash é útil para:
     * - Identificar duplicatas
     * - Verificar integridade do arquivo
     * - Usar como identificador único do documento
     *
     * @param path Caminho do arquivo PDF
     * @return String hexadecimal contendo o hash SHA-256 do arquivo
     * @throws IOException Se houver erro ao ler o arquivo
     */
    public String sha256(Path path) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");

            // Lê o arquivo calculando o hash durante a leitura
            try (InputStream in = Files.newInputStream(path);
                 DigestInputStream din = new DigestInputStream(in, md)) {
                byte[] buf = new byte[8192];

                // Lê o stream para calcular o digest
                // O DigestInputStream atualiza o MessageDigest automaticamente
                //noinspection StatementWithEmptyBody
                while (din.read(buf) != -1) {
                    // Loop vazio - apenas consome o stream para calcular o hash
                }
            }

            // Converte o hash para string hexadecimal
            try (Formatter formatter = new Formatter()) {
                for (byte b : md.digest()) {
                    formatter.format("%02x", b);
                }
                return formatter.toString();
            }
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 não disponível", e);
        }
    }

    /**
     * Normaliza o texto removendo acentos e caracteres especiais.
     * <p>
     * Converte o texto para forma NFD (Normalization Form Canonical Decomposition)
     * e remove marcas diacríticas, mantendo apenas caracteres ASCII básicos.
     * Isso facilita buscas e comparações de texto.
     *
     * @param text Texto a ser normalizado
     * @return Texto normalizado sem acentos
     */
    private String normalizeText(String text) {
        if (text == null) return "";

        // Decompõe caracteres acentuados em caractere base + acento
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD);

        // Remove as marcas diacríticas (acentos)
        return normalized.replaceAll("\\p{M}", "");
    }

    /**
     * Verifica se o documento PDF está criptografado e lança exceção se estiver.
     *
     * PDFs criptografados requerem senha para acesso e não são suportados
     * no fluxo atual de processamento.
     *
     * @param doc Documento PDF a ser verificado
     * @throws IOException Se o documento estiver criptografado
     */
    private static void ensureNotEncrypted(PDDocument doc) throws IOException {
        if (doc.isEncrypted()) {
            throw new IOException("PDF criptografado não suportado neste fluxo.");
        }
    }
}
