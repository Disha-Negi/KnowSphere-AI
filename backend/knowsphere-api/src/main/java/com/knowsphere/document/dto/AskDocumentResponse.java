package com.knowsphere.document.dto;

public class AskDocumentResponse {

    private String question;
    private String answer;
    private String sourceDocument;
    private String context;

    public AskDocumentResponse() {
    }

    public AskDocumentResponse(
            String question,
            String answer,
            String sourceDocument,
            String context) {

        this.question = question;
        this.answer = answer;
        this.sourceDocument = sourceDocument;
        this.context = context;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public String getSourceDocument() {
        return sourceDocument;
    }

    public void setSourceDocument(String sourceDocument) {
        this.sourceDocument = sourceDocument;
    }

    public String getContext() {
        return context;
    }

    public void setContext(String context) {
        this.context = context;
    }
}