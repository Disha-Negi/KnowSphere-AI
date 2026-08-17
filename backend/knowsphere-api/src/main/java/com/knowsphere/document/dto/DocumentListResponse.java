package com.knowsphere.document.dto;

public class DocumentListResponse {

    private Long id;
    private String fileName;
    private String fileType;
    private String uploadedAt;

    public DocumentListResponse() {
    }

    public DocumentListResponse(
            Long id,
            String fileName,
            String fileType,
            String uploadedAt) {

        this.id = id;
        this.fileName = fileName;
        this.fileType = fileType;
        this.uploadedAt = uploadedAt;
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

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public String getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(String uploadedAt) {
        this.uploadedAt = uploadedAt;
    }
}