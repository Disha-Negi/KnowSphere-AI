package com.knowsphere.document.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowsphere.ai.service.OllamaEmbeddingService;
import com.knowsphere.document.entity.DocumentChunk;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentEmbeddingService {

    private final OllamaEmbeddingService embeddingService;
    private final ObjectMapper objectMapper;

    public DocumentEmbeddingService(
            OllamaEmbeddingService embeddingService,
            ObjectMapper objectMapper) {

        this.embeddingService = embeddingService;
        this.objectMapper = objectMapper;
    }

    /**
     * Generates and stores an embedding for a chunk.
     */
    public void generateEmbedding(
            DocumentChunk chunk) {

        if (chunk == null ||
                chunk.getContent() == null ||
                chunk.getContent().isBlank()) {

            throw new IllegalArgumentException(
                    "Document chunk cannot be empty"
            );
        }

        List<Double> embedding =
                embeddingService.generateEmbedding(
                        chunk.getContent()
                );

        try {

            String embeddingJson =
                    objectMapper.writeValueAsString(
                            embedding
                    );

            chunk.setEmbedding(
                    embeddingJson
            );

        } catch (JsonProcessingException e) {

            throw new RuntimeException(
                    "Failed to serialize document embedding",
                    e
            );
        }
    }
}
