package com.knowsphere.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

@Service
public class OllamaEmbeddingService {

    private static final String OLLAMA_EMBED_URL =
            "http://localhost:11434/api/embed";

    private static final String MODEL =
            "nomic-embed-text";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OllamaEmbeddingService(
            ObjectMapper objectMapper) {

        this.httpClient =
                HttpClient.newHttpClient();

        this.objectMapper =
                objectMapper;
    }

    /**
     * Generates an embedding for a single piece of text.
     */
    public List<Double> generateEmbedding(
            String text) {

        if (text == null ||
                text.isBlank()) {

            throw new IllegalArgumentException(
                    "Text cannot be empty"
            );
        }

        try {

            String requestBody =
                    objectMapper.writeValueAsString(
                            new EmbeddingRequest(
                                    MODEL,
                                    text
                            )
                    );

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(
                                    URI.create(
                                            OLLAMA_EMBED_URL
                                    )
                            )
                            .header(
                                    "Content-Type",
                                    "application/json"
                            )
                            .POST(
                                    HttpRequest.BodyPublishers
                                            .ofString(
                                                    requestBody
                                            )
                            )
                            .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers
                                    .ofString()
                    );

            if (response.statusCode() != 200) {

                throw new RuntimeException(
                        "Ollama embedding service returned HTTP "
                                + response.statusCode()
                                + ": "
                                + response.body()
                );
            }

            JsonNode json =
                    objectMapper.readTree(
                            response.body()
                    );

            JsonNode embeddings =
                    json.get("embeddings");

            if (embeddings == null ||
                    !embeddings.isArray() ||
                    embeddings.isEmpty()) {

                throw new RuntimeException(
                        "Ollama returned an invalid embedding response"
                );
            }

            JsonNode vector =
                    embeddings.get(0);

            return objectMapper.convertValue(
                    vector,
                    objectMapper
                            .getTypeFactory()
                            .constructCollectionType(
                                    List.class,
                                    Double.class
                            )
            );

        } catch (IOException e) {

            throw new RuntimeException(
                    "Failed to communicate with Ollama embedding service",
                    e
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new RuntimeException(
                    "Ollama embedding request was interrupted",
                    e
            );
        }
    }

    private record EmbeddingRequest(
            String model,
            String input
    ) {
    }
}