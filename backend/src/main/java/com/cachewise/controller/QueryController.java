package com.cachewise.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cachewise.service.CacheEngineService;

@RestController
@RequestMapping("/api/v1")
public class QueryController {

    private final CacheEngineService cacheEngineService;

    public QueryController(CacheEngineService cacheEngineService) {
        this.cacheEngineService = cacheEngineService;
    }

    @PostMapping("/query")
    public ResponseEntity<Map<String, Object>> processQuery(
            @RequestBody Map<String, String> request) {

        String query = request.get("query");
        String namespace = request.getOrDefault(
                "namespace",
                "default"
        );

        if (query == null || query.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "status", "ERROR",
                            "message", "Query cannot be empty"
                    )
            );
        }

        if (namespace == null
                || namespace.isBlank()
                || namespace.length() > 128) {

            return ResponseEntity.badRequest().body(
                    Map.of(
                            "status", "ERROR",
                            "message", "Invalid namespace"
                    )
            );
        }

        Map<String, Object> result
                = cacheEngineService.processQuery(namespace, query);

        return ResponseEntity.ok(result);
    }
}
