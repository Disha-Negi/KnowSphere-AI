package com.knowsphere.document.controller;

import com.knowsphere.common.dto.ApiResponse;
import com.knowsphere.document.dto.AskDocumentRequest;
import com.knowsphere.document.dto.AskDocumentResponse;
import com.knowsphere.document.dto.DocumentListResponse;
import com.knowsphere.document.dto.SearchDocumentResponse;
import com.knowsphere.document.dto.UploadDocumentResponse;
import com.knowsphere.document.service.DocumentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;


    // =========================================================
    // UPLOAD DOCUMENT
    // =========================================================

    @PostMapping(
            value = "/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<UploadDocumentResponse>> upload(
            @RequestParam("file") MultipartFile file) {

        UploadDocumentResponse response =
                documentService.upload(file);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Document uploaded successfully",
                        response
                )
        );
    }


    // =========================================================
    // GET MY DOCUMENTS
    // =========================================================

    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentListResponse>>>
    getMyDocuments() {

        List<DocumentListResponse> documents =
                documentService.getMyDocuments();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Documents retrieved successfully",
                        documents
                )
        );
    }


    // =========================================================
    // SEARCH DOCUMENTS
    // =========================================================

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<SearchDocumentResponse>>>
    search(
            @RequestParam("question") String question) {

        if (question == null || question.isBlank()) {

            return ResponseEntity.badRequest()
                    .body(
                            new ApiResponse<>(
                                    false,
                                    "Search question cannot be empty",
                                    null
                            )
                    );
        }

        List<SearchDocumentResponse> results =
                documentService.search(
                        question.trim()
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Document search completed successfully",
                        results
                )
        );
    }


    // =========================================================
    // ASK QUESTION - USER BASED RAG
    // =========================================================

    /*
     * POST /api/v1/documents/ask
     *
     * Searches the authenticated user's document chunks.
     */

    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<AskDocumentResponse>>
    ask(
            @Valid @RequestBody AskDocumentRequest request) {

        AskDocumentResponse response =
                documentService.ask(
                        request.getQuestion().trim()
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Question answered successfully",
                        response
                )
        );
    }


    // =========================================================
    // ASK QUESTION - SPECIFIC DOCUMENT
    // =========================================================

    /*
     * POST /api/v1/documents/{documentId}/ask
     *
     * Example:
     * POST /api/v1/documents/14/ask
     *
     * The service verifies that the document belongs
     * to the authenticated user.
     */

    @PostMapping("/{documentId}/ask")
    public ResponseEntity<ApiResponse<AskDocumentResponse>>
    askFromDocument(
            @PathVariable Long documentId,
            @Valid @RequestBody AskDocumentRequest request) {

        AskDocumentResponse response =
                documentService.ask(
                        documentId,
                        request.getQuestion().trim()
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Question answered successfully",
                        response
                )
        );
    }


    // =========================================================
    // GET DOCUMENT BY ID
    // =========================================================

    @GetMapping("/{documentId}")
    public ResponseEntity<ApiResponse<DocumentListResponse>>
    getDocumentById(
            @PathVariable Long documentId) {

        DocumentListResponse document =
                documentService.getDocumentById(
                        documentId
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Document retrieved successfully",
                        document
                )
        );
    }


    // =========================================================
    // VIEW / DOWNLOAD DOCUMENT FILE
    // =========================================================

    @GetMapping("/{documentId}/file")
    public ResponseEntity<byte[]> getDocumentFile(
            @PathVariable Long documentId) {

        byte[] file =
                documentService.getDocumentFile(
                        documentId
                );

        HttpHeaders headers =
                new HttpHeaders();

        headers.setContentType(
                MediaType.APPLICATION_PDF
        );

        headers.setContentDisposition(
                ContentDisposition.inline()
                        .filename("document.pdf")
                        .build()
        );

        headers.setCacheControl(
                "no-cache, no-store, must-revalidate"
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(file);
    }


    // =========================================================
    // DELETE DOCUMENT
    // =========================================================

    @DeleteMapping("/{documentId}")
    public ResponseEntity<ApiResponse<Void>>
    deleteDocument(
            @PathVariable Long documentId) {

        documentService.deleteDocument(
                documentId
        );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Document deleted successfully",
                        null
                )
        );
    }


    // =========================================================
    // SUMMARIZE DOCUMENT
    // =========================================================

    /*
     * POST /api/v1/documents/{documentId}/summary
     *
     * Example:
     * POST /api/v1/documents/14/summary
     */

    @PostMapping("/{documentId}/summary")
    public ResponseEntity<ApiResponse<String>>
    summarize(
            @PathVariable Long documentId) {

        String summary =
                documentService.summarizeDocument(
                        documentId
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Document summarized successfully",
                        summary
                )
        );
    }


    // =========================================================
    // EXPLAIN DOCUMENT
    // =========================================================

    /*
     * POST /api/v1/documents/{documentId}/explanation
     *
     * Example:
     * POST /api/v1/documents/14/explanation
     */

    @PostMapping("/{documentId}/explanation")
    public ResponseEntity<ApiResponse<String>>
    explain(
            @PathVariable Long documentId) {

        String explanation =
                documentService.explainDocument(
                        documentId
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Document explained successfully",
                        explanation
                )
        );
    }
}

