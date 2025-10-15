package com.TechSuits.Hackathon_TJBA_2025.ai.vector;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JurisprudenceChunkRepository extends JpaRepository<JurisprudenceChunk, UUID> {
    List<JurisprudenceChunk> findByDocumentId(UUID documentId);

    Page<JurisprudenceChunk> findByCategory(String category, Pageable pageable);
}

