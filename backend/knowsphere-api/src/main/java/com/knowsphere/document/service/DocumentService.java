package com.knowsphere.document.service;

import com.knowsphere.ai.service.GeminiService;
import com.knowsphere.ai.service.RagService;
import com.knowsphere.common.exception.AuthenticationRequiredException;
import com.knowsphere.common.exception.BadRequestException;
import com.knowsphere.common.exception.DocumentProcessingException;
import com.knowsphere.common.exception.ResourceNotFoundException;
import com.knowsphere.common.exception.UnauthorizedException;
import com.knowsphere.document.dto.AskDocumentResponse;
import com.knowsphere.document.dto.DocumentListResponse;
import com.knowsphere.document.dto.SearchDocumentResponse;
import com.knowsphere.document.dto.UploadDocumentResponse;
import com.knowsphere.document.entity.Document;
import com.knowsphere.document.entity.DocumentChunk;
import com.knowsphere.document.repository.DocumentChunkRepository;
import com.knowsphere.document.repository.DocumentRepository;
import com.knowsphere.user.entity.User;
import com.knowsphere.user.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final UserRepository userRepository;

    private final FileStorageService fileStorageService;
    private final TextExtractionService textExtractionService;
    private final DocumentChunkingService documentChunkingService;
    private final DocumentEmbeddingService documentEmbeddingService;

    private final GeminiService geminiService;
    private final RagService ragService;

    // =========================================================
    // CONSTRUCTOR
    // =========================================================

    public DocumentService(
            DocumentRepository documentRepository,
            DocumentChunkRepository documentChunkRepository,
            UserRepository userRepository,
            FileStorageService fileStorageService,
            TextExtractionService textExtractionService,
            GeminiService geminiService,
            DocumentChunkingService documentChunkingService,
            DocumentEmbeddingService documentEmbeddingService,
            RagService ragService) {

        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.userRepository = userRepository;

        this.fileStorageService = fileStorageService;
        this.textExtractionService = textExtractionService;
        this.documentChunkingService = documentChunkingService;
        this.documentEmbeddingService = documentEmbeddingService;

        this.geminiService = geminiService;
        this.ragService = ragService;
    }

    // =========================================================
    // UPLOAD DOCUMENT
    // =========================================================

    public UploadDocumentResponse upload(MultipartFile file) {

        String filePath = null;
        Document savedDocument = null;

        try {

            // 1. Get authenticated user
            User user = getCurrentUser();

            // 2. Validate file
            if (file == null || file.isEmpty()) {

                throw new BadRequestException(
                        "Document file cannot be empty"
                );
            }

            // 3. Store physical PDF
            filePath =
                    fileStorageService.store(file);

            // 4. Extract text
            String extractedText =
                    textExtractionService.extractText(
                            filePath
                    );

            if (extractedText == null ||
                    extractedText.isBlank()) {

                throw new DocumentProcessingException(
                        "Could not extract text from document"
                );
            }

            // 5. Create document entity
            Document document = new Document();

            document.setFileName(
                    file.getOriginalFilename()
            );

            document.setFileType(
                    file.getContentType()
            );

            document.setFilePath(filePath);

            document.setExtractedText(
                    extractedText
            );

            document.setUploadedAt(
                    LocalDateTime.now()
            );

            document.setUser(user);

            // 6. Save document
            savedDocument =
                    documentRepository.save(document);

            // 7. Create chunks
            List<DocumentChunk> chunks =
                    documentChunkingService.createChunks(
                            savedDocument,
                            extractedText
                    );

            // 8. Generate embedding for every chunk
            for (DocumentChunk chunk : chunks) {

                documentEmbeddingService.generateEmbedding(
                        chunk
                );
            }

            // 9. Save chunks + embeddings
            documentChunkRepository.saveAll(chunks);

            // 10. Return response
            return new UploadDocumentResponse(
                    savedDocument.getId(),
                    savedDocument.getFileName(),
                    "Document uploaded successfully"
            );

        } catch (
                BadRequestException |
                AuthenticationRequiredException |
                DocumentProcessingException e) {

            cleanupFailedUpload(
                    filePath,
                    savedDocument
            );

            throw e;

        } catch (IOException e) {

            cleanupFailedUpload(
                    filePath,
                    savedDocument
            );

            throw new DocumentProcessingException(
                    "Failed to store document",
                    e
            );

        } catch (RuntimeException e) {

            cleanupFailedUpload(
                    filePath,
                    savedDocument
            );

            throw e;
        }
    }

    // =========================================================
    // GET MY DOCUMENTS
    // =========================================================

    public List<DocumentListResponse> getMyDocuments() {

        User user = getCurrentUser();

        List<Document> documents =
                documentRepository.findByUserId(
                        user.getId()
                );

        return documents.stream()
                .map(this::toDocumentListResponse)
                .toList();
    }

    // =========================================================
    // GET DOCUMENT BY ID
    // =========================================================

    public DocumentListResponse getDocumentById(
            Long documentId) {

        User user = getCurrentUser();

        Document document =
                getUserDocument(
                        documentId,
                        user
                );

        return toDocumentListResponse(
                document
        );
    }

    // =========================================================
    // DOWNLOAD / VIEW DOCUMENT
    // =========================================================

    public byte[] getDocumentFile(
            Long documentId) {

        User user = getCurrentUser();

        Document document =
                getUserDocument(
                        documentId,
                        user
                );

        try {

            return fileStorageService.load(
                    document.getFilePath()
            );

        } catch (IOException e) {

            throw new DocumentProcessingException(
                    "Failed to load document",
                    e
            );
        }
    }

    // =========================================================
    // DELETE DOCUMENT
    // =========================================================

    @Transactional
    public void deleteDocument(
            Long documentId) {

        User user = getCurrentUser();

        Document document =
                getUserDocument(
                        documentId,
                        user
                );

        // Delete chunks first
        documentChunkRepository.deleteByDocumentId(
                documentId
        );

        // Delete physical file
        try {

            fileStorageService.delete(
                    document.getFilePath()
            );

        } catch (IOException e) {

            throw new DocumentProcessingException(
                    "Failed to delete document file",
                    e
            );
        }

        // Delete document
        documentRepository.delete(document);
    }

    // =========================================================
    // SEARCH DOCUMENTS
    // =========================================================

    public List<SearchDocumentResponse> search(
            String question) {

        if (question == null ||
                question.isBlank()) {

            throw new BadRequestException(
                    "Search question cannot be empty"
            );
        }

        User user = getCurrentUser();

        List<Document> documents =
                documentRepository.findByUserId(
                        user.getId()
                );

        String searchText =
                question
                        .trim()
                        .toLowerCase();

        List<SearchDocumentResponse> results =
                new ArrayList<>();

        for (Document document : documents) {

            String content =
                    document.getExtractedText();

            if (content == null ||
                    content.isBlank()) {

                continue;
            }

            int score =
                    calculateScore(
                            searchText,
                            content.toLowerCase()
                    );

            if (score > 0) {

                String snippet =
                        createSnippet(
                                content,
                                searchText
                        );

                results.add(
                        new SearchDocumentResponse(
                                document.getId(),
                                document.getFileName(),
                                snippet,
                                score
                        )
                );
            }
        }

        results.sort(
                Comparator.comparingInt(
                        SearchDocumentResponse::getScore
                ).reversed()
        );

        return results;
    }

    // =========================================================
    // ASK QUESTION - USER BASED RAG
    // =========================================================

    public AskDocumentResponse ask(
            String question) {

        // -----------------------------------------------------
        // 1. Validate question
        // -----------------------------------------------------

        if (question == null ||
                question.isBlank()) {

            throw new BadRequestException(
                    "Question cannot be empty"
            );
        }

        // -----------------------------------------------------
        // 2. Get authenticated user
        // -----------------------------------------------------

        User user = getCurrentUser();

        String cleanQuestion =
                question.trim();

        // -----------------------------------------------------
        // 3. Retrieve relevant chunks
        //
        // IMPORTANT:
        //
        // RagService receives the CURRENT USER ID.
        //
        // Therefore RAG can ONLY search:
        //
        // user_id = current authenticated user
        //
        // It cannot retrieve another user's chunks.
        // -----------------------------------------------------

        List<DocumentChunk> relevantChunks =
                ragService.findRelevantChunks(
                        user.getId(),
                        cleanQuestion
                );

        // -----------------------------------------------------
        // 4. No relevant chunks
        // -----------------------------------------------------

        if (relevantChunks == null ||
                relevantChunks.isEmpty()) {

            throw new ResourceNotFoundException(
                    "No relevant document content found"
            );
        }

        // -----------------------------------------------------
        // 5. Build RAG context
        // -----------------------------------------------------

        String context =
                ragService.buildContext(
                        relevantChunks
                );

        if (context == null ||
                context.isBlank()) {

            throw new ResourceNotFoundException(
                    "Could not build document context"
            );
        }

        // -----------------------------------------------------
        // 6. Send ONLY retrieved context to AI
        // -----------------------------------------------------

        String answer =
                geminiService.generateDocumentAnswer(
                        cleanQuestion,
                        context
                );

        // -----------------------------------------------------
        // 7. Identify source document
        // -----------------------------------------------------

        String documentName =
                relevantChunks
                        .get(0)
                        .getDocument()
                        .getFileName();

        // -----------------------------------------------------
        // 8. Return response
        // -----------------------------------------------------

        return new AskDocumentResponse(
                cleanQuestion,
                answer,
                documentName,
                context
        );
    }

    // =========================================================
    // COMPATIBILITY METHOD
    // =========================================================
    //
    // This method exists because some existing controller/code
    // may still call:
    //
    // documentService.ask(documentId, question)
    //
    // The current RAG architecture is USER-BASED, not
    // document-ID-based.
    //
    // We still verify that the document belongs to the
    // authenticated user before performing RAG.
    //
    // =========================================================

    public AskDocumentResponse ask(
            Long documentId,
            String question) {

        if (documentId == null) {

            throw new BadRequestException(
                    "Document ID cannot be null"
            );
        }

        User user = getCurrentUser();

        // Verify ownership
        getUserDocument(
                documentId,
                user
        );

        // Perform normal user-based RAG
        return ask(question);
    }

    // =========================================================
    // SUMMARIZE DOCUMENT
    // =========================================================

    public String summarizeDocument(
            Long documentId) {

        User user = getCurrentUser();

        Document document =
                getUserDocument(
                        documentId,
                        user
                );

        return geminiService.summarizeNote(
                document.getExtractedText()
        );
    }

    // =========================================================
    // EXPLAIN DOCUMENT
    // =========================================================

    public String explainDocument(
            Long documentId) {

        User user = getCurrentUser();

        Document document =
                getUserDocument(
                        documentId,
                        user
                );

        return geminiService.explainNote(
                document.getExtractedText()
        );
    }

    // =========================================================
    // CURRENT USER
    // =========================================================

    private User getCurrentUser() {

        var authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AuthenticationRequiredException(
                    "User is not authenticated"
            );
        }

        String email =
                authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"
                        )
                );
    }

    // =========================================================
    // GET USER DOCUMENT
    // =========================================================

    private Document getUserDocument(
            Long documentId,
            User user) {

        Document document =
                documentRepository
                        .findById(documentId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Document not found"
                                )
                        );

        if (document.getUser() == null ||
                document.getUser().getId() == null ||
                !document.getUser()
                        .getId()
                        .equals(user.getId())) {

            throw new UnauthorizedException(
                    "You are not allowed to access this document"
            );
        }

        return document;
    }

    // =========================================================
    // DTO MAPPING
    // =========================================================

    private DocumentListResponse
    toDocumentListResponse(
            Document document) {

        return new DocumentListResponse(
                document.getId(),
                document.getFileName(),
                document.getFileType(),
                document.getUploadedAt() != null
                        ? document.getUploadedAt().toString()
                        : null
        );
    }

    // =========================================================
    // SEARCH SCORE
    // =========================================================

    private int calculateScore(
            String question,
            String content) {

        if (question == null ||
                content == null) {

            return 0;
        }

        String[] words =
                question
                        .toLowerCase()
                        .split("\\s+");

        int score = 0;

        for (String word : words) {

            word =
                    word.replaceAll(
                            "[^a-zA-Z0-9]",
                            ""
                    );

            if (word.length() < 3) {
                continue;
            }

            if (content.contains(word)) {
                score++;
            }
        }

        return score;
    }

    // =========================================================
    // CREATE SEARCH SNIPPET
    // =========================================================

    private String createSnippet(
            String content,
            String searchText) {

        String lowerContent =
                content.toLowerCase();

        int index =
                lowerContent.indexOf(
                        searchText.toLowerCase()
                );

        if (index == -1) {

            String[] words =
                    searchText.split("\\s+");

            for (String word : words) {

                word =
                        word.replaceAll(
                                "[^a-zA-Z0-9]",
                                ""
                        );

                if (word.length() < 3) {
                    continue;
                }

                index =
                        lowerContent.indexOf(word);

                if (index != -1) {
                    break;
                }
            }
        }

        if (index == -1) {

            return content.length() > 200
                    ? content.substring(0, 200) + "..."
                    : content;
        }

        int start =
                Math.max(
                        0,
                        index - 100
                );

        int end =
                Math.min(
                        content.length(),
                        index + 300
                );

        String snippet =
                content.substring(
                        start,
                        end
                );

        if (start > 0) {
            snippet = "..." + snippet;
        }

        if (end < content.length()) {
            snippet = snippet + "...";
        }

        return snippet;
    }

    // =========================================================
    // CLEANUP FAILED UPLOAD
    // =========================================================

    private void cleanupFailedUpload(
            String filePath,
            Document savedDocument) {

        /*
         * Delete database chunks/document
         * if they were already created.
         */
        if (savedDocument != null &&
                savedDocument.getId() != null) {

            try {

                documentChunkRepository
                        .deleteByDocumentId(
                                savedDocument.getId()
                        );

            } catch (RuntimeException ignored) {
                // Preserve original exception
            }

            try {

                documentRepository.delete(
                        savedDocument
                );

            } catch (RuntimeException ignored) {
                // Preserve original exception
            }
        }

        /*
         * Delete physical file.
         */
        if (filePath != null) {

            try {

                fileStorageService.delete(
                        filePath
                );

            } catch (IOException ignored) {
                // Preserve original exception
            }
        }
    }
}