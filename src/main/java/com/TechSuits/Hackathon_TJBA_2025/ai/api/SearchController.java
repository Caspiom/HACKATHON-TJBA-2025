package com.TechSuits.Hackathon_TJBA_2025.ai.api;

import com.TechSuits.Hackathon_TJBA_2025.ai.embeddings.EmbeddingGenerator;
import com.TechSuits.Hackathon_TJBA_2025.ai.pipeline.DocumentIndexingService;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.VectorSearchResult;
import com.TechSuits.Hackathon_TJBA_2025.ai.vector.VectorStoreService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class SearchController {

    private final DocumentIndexingService indexingService;
    private final EmbeddingGenerator embeddingGenerator;
    private final VectorStoreService vectorStoreService;

    public SearchController(DocumentIndexingService indexingService,
                            EmbeddingGenerator embeddingGenerator,
                            VectorStoreService vectorStoreService) {
        this.indexingService = indexingService;
        this.embeddingGenerator = embeddingGenerator;
        this.vectorStoreService = vectorStoreService;
    }

    @PostMapping("/index")
    public ResponseEntity<IndexResponse> index(@RequestBody IndexRequest req) {
        UUID docId = (req.documentId != null) ? req.documentId : UUID.randomUUID();
        String category = indexingService.indexDocument(docId, req.text, req.maxChars, req.overlap);
        return ResponseEntity.ok(new IndexResponse(docId, category));
    }

    @GetMapping("/search")
    public List<VectorSearchResult> search(@RequestParam("q") String query,
                                           @RequestParam(value = "limit", defaultValue = "5") int limit) {
        float[] q = embeddingGenerator.embed(query);
        return vectorStoreService.searchByVector(q, Math.max(1, Math.min(50, limit)));
    }

    public static class IndexRequest {
        public UUID documentId;
        public String text;
        public final int maxChars = 1000;
        public final int overlap = 200;
    }

    public record IndexResponse(UUID documentId, String category) {
    }
}

