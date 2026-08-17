package com.knowsphere.document.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowsphere.ai.service.OllamaEmbeddingService;
import com.knowsphere.document.entity.DocumentChunk;
import com.knowsphere.document.repository.DocumentChunkRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class DocumentSimilarityService {

    private final DocumentChunkRepository documentChunkRepository;
    private final OllamaEmbeddingService embeddingService;
    private final ObjectMapper objectMapper;

    public DocumentSimilarityService(
            DocumentChunkRepository documentChunkRepository,
            OllamaEmbeddingService embeddingService) {

        this.documentChunkRepository =
                documentChunkRepository;

        this.embeddingService =
                embeddingService;

        this.objectMapper =
                new ObjectMapper();
    }

    /**
     * Finds the most relevant chunks for a question.
     */
    public List<DocumentChunk> findRelevantChunks(
            String question,
            Long userId,
            int topK) {

        if (question == null ||
                question.isBlank()) {

            throw new IllegalArgumentException(
                    "Question cannot be empty"
            );
        }

        /*
         * Create embedding for the user's question.
         */
        List<Double> questionEmbedding =
                embeddingService.generateEmbedding(
                        question
                );

        /*
         * Get all chunks belonging to the user's
         * documents.
         *
         * We intentionally retrieve only the user's
         * chunks so one user can never search another
         * user's documents.
         */
        List<DocumentChunk> chunks =
                documentChunkRepository
                        .findByDocumentUserId(userId);

        if (chunks.isEmpty()) {
            return List.of();
        }

        /*
         * Calculate similarity for every chunk.
         */
        List<ScoredChunk> scoredChunks =
                new ArrayList<>();

        for (DocumentChunk chunk : chunks) {

            if (chunk.getEmbedding() == null ||
                    chunk.getEmbedding().isBlank()) {

                continue;
            }

            try {

                List<Double> chunkEmbedding =
                        objectMapper.readValue(
                                chunk.getEmbedding(),
                                objectMapper
                                        .getTypeFactory()
                                        .constructCollectionType(
                                                List.class,
                                                Double.class
                                        )
                        );

                double similarity =
                        cosineSimilarity(
                                questionEmbedding,
                                chunkEmbedding
                        );

                scoredChunks.add(
                        new ScoredChunk(
                                chunk,
                                similarity
                        )
                );

            } catch (JsonProcessingException e) {

                throw new RuntimeException(
                        "Failed to read document embedding",
                        e
                );
            }
        }

        /*
         * Highest similarity first.
         */
        scoredChunks.sort(
                Comparator.comparingDouble(
                        ScoredChunk::score
                ).reversed()
        );

        /*
         * Return only the most relevant chunks.
         */
        return scoredChunks.stream()
                .limit(topK)
                .map(ScoredChunk::chunk)
                .toList();
    }

    /**
     * Cosine similarity:
     *
     *       A · B
     * ----------------
     *     |A| |B|
     *
     * Result:
     *
     * 1   = very similar
     * 0   = unrelated
     * -1  = opposite direction
     */
    private double cosineSimilarity(
            List<Double> a,
            List<Double> b) {

        if (a == null ||
                b == null ||
                a.isEmpty() ||
                b.isEmpty() ||
                a.size() != b.size()) {

            return 0.0;
        }

        double dotProduct = 0.0;
        double magnitudeA = 0.0;
        double magnitudeB = 0.0;

        for (int i = 0; i < a.size(); i++) {

            double valueA = a.get(i);
            double valueB = b.get(i);

            dotProduct +=
                    valueA * valueB;

            magnitudeA +=
                    valueA * valueA;

            magnitudeB +=
                    valueB * valueB;
        }

        if (magnitudeA == 0 ||
                magnitudeB == 0) {

            return 0.0;
        }

        return dotProduct /
                (Math.sqrt(magnitudeA) *
                        Math.sqrt(magnitudeB));
    }

    private record ScoredChunk(
            DocumentChunk chunk,
            double score
    ) {
    }
}