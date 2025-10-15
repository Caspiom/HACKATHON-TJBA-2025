package com.TechSuits.Hackathon_TJBA_2025.ai.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

class PdfDocumentServiceTest {

    @Test
    void deveExtrairTextoDePdfECompactar() throws Exception {
        PdfDocumentService pdfService = new PdfDocumentService();
        Path tmp = Files.createTempDirectory("pdf-test");
        Path pdf = tmp.resolve("amostra.pdf");
        criarPdfSimples(pdf, "Olá TJBA – Página 1", "Segunda página de teste com conteúdo suficiente para validação");

        assertTrue(pdfService.hasExtractableText(pdf));

        String texto = pdfService.extractFullText(pdf);
        assertNotNull(texto);
        assertTrue(texto.contains("Olá TJBA"));
        assertTrue(texto.contains("Segunda página"));

        byte[] gz = pdfService.gzipText(texto);
        assertNotNull(gz);
        assertTrue(gz.length > 0);

        String descompactado = gunzip(gz);
        assertEquals(texto, descompactado);

        String sha = pdfService.sha256(pdf);
        assertNotNull(sha);
        assertEquals(64, sha.length());
    }

    @Test
    void deveProcessarEmLoteComPdfBatchService() throws Exception {
        PdfDocumentService pdfService = new PdfDocumentService();
        PdfBatchService batch = new PdfBatchService(pdfService);

        Path tmp = Files.createTempDirectory("pdf-batch");
        Path pdf1 = tmp.resolve("doc1.pdf");
        Path pdf2 = tmp.resolve("doc2.pdf");
        criarPdfSimples(pdf1, "Documento 1 página 1 com texto suficiente para reconhecer extração.",
                "Documento 1 página 2 com mais conteúdo de teste para o lote.");
        criarPdfSimples(pdf2, "Documento 2 página 1 com conteúdo de amostra maior que trinta caracteres.",
                "Documento 2 página 2 também com conteúdo adequado para validação.");

        var resultados = batch.processAllAsync(List.of(pdf1, pdf2)).join();
        assertEquals(2, resultados.size());

        resultados.forEach(r -> {
            assertNull(r.error());
            assertTrue(r.extractable());
            assertEquals(2, r.pageCount());
            assertNotNull(r.sha256());
            assertNotNull(r.gzipText());
            assertTrue(r.gzipText().length > 0);
        });
    }

    private static void criarPdfSimples(Path path, String pagina1, String pagina2) throws Exception {
        try (PDDocument doc = new PDDocument()) {
            PDPage p1 = new PDPage();
            doc.addPage(p1);
            try (PDPageContentStream cs = new PDPageContentStream(doc, p1)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(pagina1);
                cs.endText();
            }

            PDPage p2 = new PDPage();
            doc.addPage(p2);
            try (PDPageContentStream cs = new PDPageContentStream(doc, p2)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(pagina2);
                cs.endText();
            }

            doc.save(path.toFile());
        }
    }

    private static String gunzip(byte[] gz) throws Exception {
        try (GZIPInputStream gis = new GZIPInputStream(new ByteArrayInputStream(gz));
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int r;
            while ((r = gis.read(buf)) != -1) bos.write(buf, 0, r);
            return bos.toString(StandardCharsets.UTF_8);
        }
    }
}
