package com.knowsphere.document.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "document_chunks")
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @Column(nullable = false)
    private Integer chunkIndex;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(columnDefinition = "TEXT")
    private String embedding;

    // =========================================================
    // CONSTRUCTORS
    // =========================================================

    public DocumentChunk() {
    }

    public DocumentChunk(
            Document document,
            Integer chunkIndex,
            String content) {

        this.document = document;
        this.chunkIndex = chunkIndex;
        this.content = content;
    }

    // =========================================================
    // GETTERS
    // =========================================================

    public Long getId() {
        return id;
    }

    public Document getDocument() {
        return document;
    }

    public Integer getChunkIndex() {
        return chunkIndex;
    }

    public String getContent() {
        return content;
    }

    public String getEmbedding() {
        return embedding;
    }

    // =========================================================
    // SETTERS
    // =========================================================

    public void setDocument(Document document) {
        this.document = document;
    }

    public void setChunkIndex(Integer chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setEmbedding(String embedding) {
        this.embedding = embedding;
    }
}