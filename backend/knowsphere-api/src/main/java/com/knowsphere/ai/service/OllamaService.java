package com.knowsphere.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Service
public class OllamaService {

    private static final String GENERATE_URL =
            "http://localhost:11434/api/generate";

    private static final String CHAT_MODEL =
            "qwen2.5:7b";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public OllamaService(
            ObjectMapper objectMapper) {

        this.httpClient =
                HttpClient.newHttpClient();

        this.objectMapper =
                objectMapper;
    }

    // =========================================================
    // GENERATE AI RESPONSE
    // =========================================================

    public String generate(
            String prompt) {

        if (prompt == null ||
                prompt.isBlank()) {

            throw new IllegalArgumentException(
                    "Prompt cannot be empty"
            );
        }

        try {

            String requestBody =
                    objectMapper.writeValueAsString(
                            new GenerateRequest(
                                    CHAT_MODEL,
                                    prompt,
                                    false
                            )
                    );

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(
                                    URI.create(
                                            GENERATE_URL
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
                        "Ollama generate returned HTTP "
                                + response.statusCode()
                                + ": "
                                + response.body()
                );
            }

            JsonNode json =
                    objectMapper.readTree(
                            response.body()
                    );

            JsonNode responseNode =
                    json.get("response");

            if (responseNode == null) {

                throw new RuntimeException(
                        "Ollama response does not contain 'response'"
                );
            }

            return responseNode.asText();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new RuntimeException(
                    "Ollama request was interrupted",
                    e
            );

        } catch (IOException e) {

            throw new RuntimeException(
                    "Failed to communicate with Ollama",
                    e
            );
        }
    }

    // =========================================================
    // REQUEST DTO
    // =========================================================

    private record GenerateRequest(
            String model,
            String prompt,
            boolean stream
    ) {
    }
}