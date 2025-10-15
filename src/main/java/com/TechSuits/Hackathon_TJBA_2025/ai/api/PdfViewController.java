package com.TechSuits.Hackathon_TJBA_2025.ai.api;

import com.TechSuits.Hackathon_TJBA_2025.ai.pdf.PdfDocumentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Controller para interface web de visualização dos PDFs extraídos.
 * <p>
 * Fornece uma interface HTML simples para visualizar o texto extraído
 * dos PDFs de forma mais amigável que JSON.
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Controller
@RequestMapping("/view")
public class PdfViewController {

    private final PdfDocumentService pdfService;

    public PdfViewController(PdfDocumentService pdfService) {
        this.pdfService = pdfService;
    }

    /**
     * Página inicial com formulário para testar extração.
     */
    @GetMapping
    public String index() {
        return "pdf-viewer";
    }

    /**
     * Exibe o resultado da extração de um PDF.
     */
    @GetMapping("/result")
    public String viewPdf(@RequestParam String path, Model model) {
        try {
            Path pdfPath = Paths.get(path);

            if (!Files.exists(pdfPath)) {
                model.addAttribute("error", "Arquivo não encontrado: " + path);
                return "pdf-viewer";
            }

            String text = pdfService.extractFullText(pdfPath);
            String sha = pdfService.sha256(pdfPath);

            model.addAttribute("filename", pdfPath.getFileName().toString());
            model.addAttribute("text", text);
            model.addAttribute("textLength", text.length());
            model.addAttribute("sha256", sha);
            model.addAttribute("path", path);

        } catch (Exception e) {
            model.addAttribute("error", "Erro ao processar: " + e.getMessage());
        }

        return "pdf-viewer";
    }
}

