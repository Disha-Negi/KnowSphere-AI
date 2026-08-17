package com.knowsphere.common.controller;

import com.knowsphere.common.dto.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/api/v1/health")
    public ApiResponse<Map<String, Object>> health() {

        Map<String, Object> data = Map.of(
                "status", "UP",
                "application", "KnowSphere AI",
                "version", "1.0.0"
        );

        return new ApiResponse<>(
                true,
                "Health check successful",
                data
        );
    }
}