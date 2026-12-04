package com.cachewise.controller;

import java.util.List;
import java.security.Principal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cachewise.entity.QueryLog;
import com.cachewise.repository.QueryLogRepository;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/history")
public class HistoryController {

    private final QueryLogRepository repository;

    public HistoryController(QueryLogRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<?> getHistory(
            @RequestParam(defaultValue = "default") String namespace,
            Principal principal) {

        if (namespace == null || namespace.isBlank() || namespace.length() > 128) {
            return ResponseEntity.badRequest().body("Invalid namespace");
        }

        List<QueryLog> history = repository
                .findTop50ByOwnerUsernameAndNamespaceOrderByCreatedAtDesc(principal.getName(), namespace.trim());

        return ResponseEntity.ok(history);
    }
}
