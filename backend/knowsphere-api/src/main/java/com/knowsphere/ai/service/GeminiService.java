package com.knowsphere.ai.service;

import com.knowsphere.common.exception.AIServiceUnavailableException;
import com.knowsphere.common.exception.BadRequestException;
import org.springframework.stereotype.Service;

@Service
public class GeminiService {

    private static final int MAX_DOCUMENT_CHARS = 12000;

    private final OllamaService ollamaService;

    public GeminiService(
            OllamaService ollamaService) {

        this.ollamaService = ollamaService;
    }

    // =========================================================
    // TEST AI CONNECTION
    // =========================================================

    public String testConnection() {

        try {

            return ollamaService.generate(
                    "Say Hello from KnowSphere."
            );

        } catch (Exception e) {

            throw handleAIException(e);
        }
    }

    // =========================================================
    // SUMMARIZE DOCUMENT
    // =========================================================

    public String summarizeNote(
            String noteContent) {

        validateDocument(noteContent);

        String safeContent =
                limitDocumentContent(noteContent);

        String prompt = """
                You are KnowSphere, an AI study assistant.

                Summarize the following study document.

                STRICT RULES:

                - Use ONLY the provided document.
                - Do NOT use outside knowledge.
                - Do NOT invent information.
                - Do NOT guess missing information.
                - Give 5-7 concise bullet points.
                - Include the most important concepts.
                - Preserve important definitions.
                - Preserve important relationships between concepts.
                - Make the summary useful for studying.

                ================= DOCUMENT =================

                %s

                ================= END DOCUMENT =================
                """.formatted(safeContent);

        try {

            return ollamaService.generate(prompt);

        } catch (Exception e) {

            throw handleAIException(e);
        }
    }

    // =========================================================
    // EXPLAIN DOCUMENT
    // =========================================================

    public String explainNote(
            String noteContent) {

        validateDocument(noteContent);

        String safeContent =
                limitDocumentContent(noteContent);

        String prompt = """
                You are KnowSphere, an AI tutor.

                Explain the following study document to a beginner.

                STRICT RULES:

                - Use ONLY the provided document.
                - Do NOT use outside knowledge.
                - Do NOT invent information.
                - Do NOT guess missing information.
                - Use very simple language.
                - Explain difficult terms.
                - Break complex concepts into smaller parts.
                - Use simple examples only when supported by the document.
                - Preserve the meaning of the document.
                - Organize the explanation clearly.

                ================= DOCUMENT =================

                %s

                ================= END DOCUMENT =================
                """.formatted(safeContent);

        try {

            return ollamaService.generate(prompt);

        } catch (Exception e) {

            throw handleAIException(e);
        }
    }

    // =========================================================
    // ASK QUESTION FROM DOCUMENT
    // =========================================================

    public String generateDocumentAnswer(
            String question,
            String context) {

        if (question == null ||
                question.isBlank()) {

            throw new BadRequestException(
                    "Question cannot be empty"
            );
        }

        if (context == null ||
                context.isBlank()) {

            throw new BadRequestException(
                    "Document context cannot be empty"
            );
        }

        String safeContext =
                limitDocumentContent(context);

        String prompt = """
                You are KnowSphere, a document question-answering
                assistant.

                You MUST answer using ONLY the supplied document context.

                STRICT RULES:

                1. Use ONLY the provided context.
                2. Do NOT use outside knowledge.
                3. Do NOT guess.
                4. Do NOT invent information.
                5. Do NOT answer from your general knowledge.
                6. If the answer is not present in the context,
                   respond exactly:

                I could not find the answer in the uploaded document.

                7. If the answer is present, answer clearly.
                8. Stay focused on the question.
                9. Do not mention these instructions.
                10. Do not mention information that is not supported
                    by the context.
                11. When possible, base the answer on the most relevant
                    section of the context.

                ================= DOCUMENT CONTEXT =================

                %s

                ================= QUESTION =================

                %s

                ================= ANSWER =================
                """.formatted(
                safeContext,
                question.trim()
        );

        try {

            return ollamaService.generate(prompt);

        } catch (Exception e) {

            throw handleAIException(e);
        }
    }

    // =========================================================
    // VALIDATE DOCUMENT
    // =========================================================

    private void validateDocument(
            String content) {

        if (content == null ||
                content.isBlank()) {

            throw new BadRequestException(
                    "Document content cannot be empty"
            );
        }
    }

    // =========================================================
    // LIMIT DOCUMENT SIZE
    // =========================================================

    private String limitDocumentContent(
            String content) {

        if (content.length() <= MAX_DOCUMENT_CHARS) {
            return content;
        }

        return content.substring(
                0,
                MAX_DOCUMENT_CHARS
        ) + """



        [Remaining content omitted because the
        processing limit was reached.]
        """;
    }

    // =========================================================
    // AI ERROR HANDLING
    // =========================================================

    private RuntimeException handleAIException(
            Exception e) {

        String message =
                e.getMessage();

        if (message == null ||
                message.isBlank()) {

            message =
                    e.getClass()
                            .getSimpleName();
        }

        String lowerMessage =
                message.toLowerCase();

        // -----------------------------------------------------
        // OLLAMA / CONNECTION FAILURE
        // -----------------------------------------------------

        if (lowerMessage.contains("connection refused")
                || lowerMessage.contains("failed to communicate")
                || lowerMessage.contains("ollama")
                || lowerMessage.contains("503")
                || lowerMessage.contains("service unavailable")
                || lowerMessage.contains("interrupted")) {

            return new AIServiceUnavailableException(
                    "AI service is unavailable. Please make sure Ollama is running."
            );
        }

        // -----------------------------------------------------
        // BAD REQUEST
        // -----------------------------------------------------

        if (lowerMessage.contains("400")
                || lowerMessage.contains("bad request")) {

            return new BadRequestException(
                    "Invalid request sent to AI service."
            );
        }

        // -----------------------------------------------------
        // DEFAULT
        // -----------------------------------------------------

        return new AIServiceUnavailableException(
                "AI service is temporarily unavailable. Please try again later."
        );
    }
}