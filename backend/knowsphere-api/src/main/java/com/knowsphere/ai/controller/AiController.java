package com.knowsphere.ai.controller;

import com.knowsphere.ai.service.GeminiService;
import com.knowsphere.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final GeminiService geminiService;

    // =========================================================
    // TEST GEMINI CONNECTION
    // =========================================================

    @GetMapping("/test")
    public ResponseEntity<ApiResponse<String>> testConnection() {

        String response = geminiService.testConnection();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "AI service is working",
                        response
                )
        );
    }
}