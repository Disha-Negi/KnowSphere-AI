package com.knowsphere.document.dto;

public class SearchDocumentResponse {

    private Long id;
    private String fileName;
    private String snippet;
    private int score;
    public SearchDocumentResponse() {
    }

    public SearchDocumentResponse(Long id,
                                  String fileName,
                                  String snippet,
                                  int score) {
        this.id = id;
        this.fileName = fileName;
        this.snippet = snippet;
        this.score = score;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }
    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }
}