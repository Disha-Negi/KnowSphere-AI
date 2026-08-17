package com.knowsphere.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowsphere.document.entity.Document;
import com.knowsphere.document.entity.DocumentChunk;
import com.knowsphere.document.repository.DocumentChunkRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class RagService {

    // =========================================================
    // RAG CONFIGURATION
    // =========================================================

    private static final int TOP_K = 5;

    /*
     * Minimum similarity required for a chunk to be retrieved.
     */
    private static final double MIN_SIMILARITY = 0.30;

    private final DocumentChunkRepository chunkRepository;
    private final OllamaEmbeddingService embeddingService;
    private final ObjectMapper objectMapper;

    public RagService(
            DocumentChunkRepository chunkRepository,
            OllamaEmbeddingService embeddingService,
            ObjectMapper objectMapper) {

        this.chunkRepository = chunkRepository;
        this.embeddingService = embeddingService;
        this.objectMapper = objectMapper;
    }

    // =========================================================
    // INDEX DOCUMENT
    // =========================================================

    public void indexDocument(
            Document document,
            String text) {

        if (document == null) {
            throw new IllegalArgumentException(
                    "Document cannot be null"
            );
        }

        if (document.getId() == null) {
            throw new IllegalArgumentException(
                    "Document must be saved before indexing"
            );
        }

        if (text == null || text.isBlank()) {
            return;
        }

        /*
         * Remove existing chunks for this document.
         */
        chunkRepository.deleteByDocumentId(
                document.getId()
        );

        TextChunker chunker = new TextChunker();

        List<String> chunks =
                chunker.split(text);

        int index = 0;

        for (String content : chunks) {

            if (content == null ||
                    content.isBlank()) {
                continue;
            }

            List<Double> embedding =
                    embeddingService.generateEmbedding(
                            content
                    );

            if (embedding == null ||
                    embedding.isEmpty()) {
                continue;
            }

            DocumentChunk chunk =
                    new DocumentChunk();

            chunk.setDocument(document);
            chunk.setContent(content);
            chunk.setChunkIndex(index++);

            chunk.setEmbedding(
                    serializeEmbedding(embedding)
            );

            chunkRepository.save(chunk);
        }
    }

    // =========================================================
    // FIND RELEVANT CHUNKS
    // =========================================================

    public List<DocumentChunk> findRelevantChunks(
            Long userId,
            String question) {

        if (userId == null) {
            return List.of();
        }

        if (question == null ||
                question.isBlank()) {
            return List.of();
        }

        /*
         * -----------------------------------------------------
         * STEP 1: EMBED QUESTION
         * -----------------------------------------------------
         */

        List<Double> questionEmbedding =
                embeddingService.generateEmbedding(
                        question.trim()
                );

        if (questionEmbedding == null ||
                questionEmbedding.isEmpty()) {
            return List.of();
        }

        /*
         * -----------------------------------------------------
         * STEP 2: GET ONLY USER'S CHUNKS
         * -----------------------------------------------------
         *
         * This query uses:
         *
         * document_chunks
         *       ↓
         * document
         *       ↓
         * document.user.id = userId
         *
         * Therefore user 5 cannot retrieve user 4's chunks.
         */

        List<DocumentChunk> chunks =
                chunkRepository.findByDocumentUserId(userId);

        if (chunks == null ||
                chunks.isEmpty()) {

            System.out.println(
                    "RAG: No chunks found for user ID = "
                            + userId
            );

            return List.of();
        }

        System.out.println("======================================");
        System.out.println(
                "RAG USER ID = " + userId
        );

        System.out.println(
                "USER CHUNKS FOUND = " + chunks.size()
        );

        /*
         * -----------------------------------------------------
         * EXTRA OWNERSHIP SAFETY CHECK
         * -----------------------------------------------------
         *
         * Even though the repository already filters by user,
         * verify ownership again before using a chunk.
         */

        List<DocumentChunk> ownedChunks =
                chunks.stream()
                        .filter(chunk ->
                                isOwnedByUser(
                                        chunk,
                                        userId
                                )
                        )
                        .toList();

        System.out.println(
                "OWNED CHUNKS = "
                        + ownedChunks.size()
        );

        System.out.println("======================================");

        if (ownedChunks.isEmpty()) {
            return List.of();
        }

        /*
         * -----------------------------------------------------
         * STEP 3: CALCULATE SIMILARITY
         * -----------------------------------------------------
         */

        List<ScoredChunk> scoredChunks =
                new ArrayList<>();

        for (DocumentChunk chunk : ownedChunks) {

            if (chunk == null) {
                continue;
            }

            String storedEmbedding =
                    chunk.getEmbedding();

            if (storedEmbedding == null ||
                    storedEmbedding.isBlank()) {
                continue;
            }

            List<Double> embedding;

            try {

                embedding =
                        deserializeEmbedding(
                                storedEmbedding
                        );

            } catch (RuntimeException e) {

                System.out.println(
                        "Skipping malformed embedding. Chunk ID = "
                                + chunk.getId()
                );

                continue;
            }

            if (embedding == null ||
                    embedding.isEmpty()) {
                continue;
            }

            double similarity =
                    cosineSimilarity(
                            questionEmbedding,
                            embedding
                    );

            System.out.println(
                    "Chunk ID = "
                            + chunk.getId()
                            + " | Similarity = "
                            + similarity
            );

            /*
             * Only keep sufficiently relevant chunks.
             */

            if (similarity >= MIN_SIMILARITY) {

                scoredChunks.add(
                        new ScoredChunk(
                                chunk,
                                similarity
                        )
                );
            }
        }

        /*
         * -----------------------------------------------------
         * STEP 4: SORT BY SIMILARITY
         * -----------------------------------------------------
         */

        List<DocumentChunk> topChunks =
                scoredChunks.stream()
                        .sorted(
                                Comparator
                                        .comparingDouble(
                                                ScoredChunk::score
                                        )
                                        .reversed()
                                        .thenComparing(
                                                scored ->
                                                        scored.chunk()
                                                                .getChunkIndex()
                                        )
                        )
                        .limit(TOP_K)
                        .map(ScoredChunk::chunk)
                        .toList();

        /*
         * -----------------------------------------------------
         * STEP 5: DEBUG TOP RESULTS
         * -----------------------------------------------------
         */

        System.out.println("======================================");
        System.out.println("TOP RAG CHUNKS");

        for (DocumentChunk chunk : topChunks) {

            System.out.println(
                    "Chunk ID = "
                            + chunk.getId()
                            + " | Document ID = "
                            + chunk.getDocument().getId()
                            + " | File = "
                            + chunk.getDocument().getFileName()
                            + " | Owner ID = "
                            + chunk.getDocument()
                            .getUser()
                            .getId()
                            + " | Chunk Index = "
                            + chunk.getChunkIndex()
            );

            String content =
                    chunk.getContent();

            System.out.println(
                    "CONTENT PREVIEW = "
                            + content.substring(
                            0,
                            Math.min(
                                    200,
                                    content.length()
                            )
                    )
            );

            System.out.println("--------------------------------------");
        }

        System.out.println("======================================");

        return topChunks;
    }

    // =========================================================
    // OWNERSHIP CHECK
    // =========================================================

    private boolean isOwnedByUser(
            DocumentChunk chunk,
            Long userId) {

        if (chunk == null ||
                chunk.getDocument() == null ||
                chunk.getDocument().getUser() == null ||
                chunk.getDocument().getUser().getId() == null) {

            return false;
        }

        return chunk.getDocument()
                .getUser()
                .getId()
                .equals(userId);
    }

    // =========================================================
    // BUILD CONTEXT
    // =========================================================

    public String buildContext(
            List<DocumentChunk> chunks) {

        if (chunks == null ||
                chunks.isEmpty()) {
            return "";
        }

        StringBuilder context =
                new StringBuilder();

        for (DocumentChunk chunk : chunks) {

            if (chunk == null ||
                    chunk.getContent() == null ||
                    chunk.getContent().isBlank()) {
                continue;
            }

            /*
             * Include document identity in the context.
             * This helps prevent accidental source confusion.
             */

            context
                    .append("\n--- Document: ")
                    .append(
                            chunk.getDocument()
                                    .getFileName()
                    )
                    .append(" | Chunk: ")
                    .append(chunk.getChunkIndex())
                    .append(" ---\n")
                    .append(chunk.getContent().trim())
                    .append("\n");
        }

        return context
                .toString()
                .trim();
    }

    // =========================================================
    // SERIALIZE EMBEDDING
    // =========================================================

    private String serializeEmbedding(
            List<Double> embedding) {

        if (embedding == null ||
                embedding.isEmpty()) {

            throw new IllegalArgumentException(
                    "Embedding cannot be empty"
            );
        }

        try {

            return objectMapper.writeValueAsString(
                    embedding
            );

        } catch (JsonProcessingException e) {

            throw new RuntimeException(
                    "Failed to store document embedding",
                    e
            );
        }
    }

    // =========================================================
    // DESERIALIZE EMBEDDING
    // =========================================================

    private List<Double> deserializeEmbedding(
            String embedding) {

        if (embedding == null ||
                embedding.isBlank()) {
            return List.of();
        }

        try {

            return objectMapper.readValue(
                    embedding,
                    objectMapper
                            .getTypeFactory()
                            .constructCollectionType(
                                    List.class,
                                    Double.class
                            )
            );

        } catch (JsonProcessingException e) {

            throw new RuntimeException(
                    "Failed to read document embedding",
                    e
            );
        }
    }

    // =========================================================
    // COSINE SIMILARITY
    // =========================================================

    private double cosineSimilarity(
            List<Double> vectorA,
            List<Double> vectorB) {

        if (vectorA == null ||
                vectorB == null ||
                vectorA.isEmpty() ||
                vectorB.isEmpty()) {

            return 0.0;
        }

        if (vectorA.size() != vectorB.size()) {

            return 0.0;
        }

        double dotProduct = 0.0;
        double magnitudeA = 0.0;
        double magnitudeB = 0.0;

        for (int i = 0;
             i < vectorA.size();
             i++) {

            Double valueA = vectorA.get(i);
            Double valueB = vectorB.get(i);

            if (valueA == null ||
                    valueB == null) {

                return 0.0;
            }

            double a = valueA;
            double b = valueB;

            dotProduct += a * b;
            magnitudeA += a * a;
            magnitudeB += b * b;
        }

        if (magnitudeA == 0.0 ||
                magnitudeB == 0.0) {

            return 0.0;
        }

        return dotProduct /
                (
                        Math.sqrt(magnitudeA)
                                * Math.sqrt(magnitudeB)
                );
    }

    // =========================================================
    // TEXT CHUNKER
    // =========================================================

    private static class TextChunker {

        private static final int CHUNK_SIZE = 1200;
        private static final int OVERLAP = 200;

        public List<String> split(
                String text) {

            List<String> chunks =
                    new ArrayList<>();

            if (text == null ||
                    text.isBlank()) {

                return chunks;
            }

            String cleaned =
                    text.replaceAll(
                            "\\s+",
                            " "
                    ).trim();

            if (cleaned.isBlank()) {
                return chunks;
            }

            int start = 0;

            while (start < cleaned.length()) {

                int end =
                        Math.min(
                                start + CHUNK_SIZE,
                                cleaned.length()
                        );

                if (end < cleaned.length()) {

                    int boundary =
                            cleaned.lastIndexOf(
                                    ". ",
                                    end
                            );

                    if (boundary > start + 600) {

                        end =
                                boundary + 1;
                    }
                }

                String chunk =
                        cleaned
                                .substring(
                                        start,
                                        end
                                )
                                .trim();

                if (!chunk.isBlank()) {
                    chunks.add(chunk);
                }

                if (end >= cleaned.length()) {
                    break;
                }

                start =
                        Math.max(
                                end - OVERLAP,
                                start + 1
                        );
            }

            return chunks;
        }
    }

    // =========================================================
    // SCORE HOLDER
    // =========================================================

    private record ScoredChunk(
            DocumentChunk chunk,
            double score
    ) {
    }
}