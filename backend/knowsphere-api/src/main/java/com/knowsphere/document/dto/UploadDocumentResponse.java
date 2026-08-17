package com.knowsphere.document.dto;

public class UploadDocumentResponse {

    private Long id;
    private String fileName;
    private String message;

    public UploadDocumentResponse() {
    }

    public UploadDocumentResponse(
            Long id,
            String fileName,
            String message) {

        this.id = id;
        this.fileName = fileName;
        this.message = message;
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

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}