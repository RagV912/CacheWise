package com.cachewise.controller;

import java.security.Principal;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cachewise.service.AnalyticsService;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> getAnalytics(
            @RequestParam(defaultValue = "default") String namespace,
            Principal principal) {
        if (namespace == null || namespace.isBlank() || namespace.length() > 128) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid namespace"));
        }
        return ResponseEntity.ok(analyticsService.getAnalytics(principal.getName(), namespace.trim()));
    }
}
