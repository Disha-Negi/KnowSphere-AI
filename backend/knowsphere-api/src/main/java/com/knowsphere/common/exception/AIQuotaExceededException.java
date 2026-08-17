package com.knowsphere.common.exception;

public class AIQuotaExceededException extends RuntimeException {

    public AIQuotaExceededException(String message) {
        super(message);
    }
}