package com.knowsphere.document.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AskDocumentRequest {

    @NotBlank(message = "Question cannot be empty")
    @Size(max = 5000, message = "Question must not exceed 5000 characters")
    private String question;

    public AskDocumentRequest() {
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }
}