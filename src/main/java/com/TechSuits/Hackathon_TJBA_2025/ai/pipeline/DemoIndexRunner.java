package com.TechSuits.Hackathon_TJBA_2025.ai.pipeline;

import com.TechSuits.Hackathon_TJBA_2025.ai.embeddings.EmbeddingGenerator;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.VectorSearchResult;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@Profile("dev")
public class DemoIndexRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoIndexRunner.class);

    private final DocumentIndexingService indexingService;
    private final EmbeddingGenerator embeddingGenerator;
    private final VectorStoreService vectorStoreService;

    public DemoIndexRunner(DocumentIndexingService indexingService,
                           EmbeddingGenerator embeddingGenerator,
                           VectorStoreService vectorStoreService) {
        this.indexingService = indexingService;
        this.embeddingGenerator = embeddingGenerator;
        this.vectorStoreService = vectorStoreService;
    }

    @Override
    public void run(String... args) {
        String text = "EMENTA: Habeas Corpus. Roubo majorado. Pedido de revogação da prisão preventiva. Jurisprudência consolidada. " +
                "Acórdão da Sexta Turma. Julgamento virtual. Relator Ministro. Palavras-chave: penal, roubo, habeas corpus.";
        UUID docId = UUID.randomUUID();
        String category = indexingService.indexDocument(docId, text, 600, 120);
        log.info("Documento {} indexado com categoria: {}", docId, category);

        float[] q = embeddingGenerator.embed("roubo habeas corpus concessão");
        List<VectorSearchResult> results = vectorStoreService.searchByVector(q, 3);
        for (VectorSearchResult r : results) {
            log.info("Resultado: id={} docId={} chunk#{} cat={} dist={}", r.id(), r.documentId(), r.chunkIndex(), r.category(), r.distance());
            log.info("Trecho: {}", r.text());
        }
    }
}

