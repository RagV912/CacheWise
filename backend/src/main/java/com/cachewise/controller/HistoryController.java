package com.cachewise.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cachewise.entity.QueryLog;
import com.cachewise.repository.QueryLogRepository;

@RestController
@RequestMapping("/api/v1/history")
@CrossOrigin(origins = "http://localhost:5173")
public class HistoryController {

    private final QueryLogRepository repository;

    public HistoryController(QueryLogRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<?> getHistory(
            @RequestParam(defaultValue = "default") String namespace) {

        if (namespace == null
                || namespace.isBlank()
                || namespace.length() > 128) {
            return ResponseEntity.badRequest()
                    .body("Invalid namespace");
        }

        List<QueryLog> history
                = repository.findTop50ByNamespaceOrderByCreatedAtDesc(
                        namespace
                );

        return ResponseEntity.ok(history);
    }
}
