package com.cachewise.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.Principal;
import java.util.HexFormat;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cachewise.service.CacheEngineService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1")
public class QueryController {

    private final CacheEngineService cacheEngineService;
    private final String demoUsername;

    public QueryController(
            CacheEngineService cacheEngineService,
            @Value("${cachewise.auth.username}") String demoUsername) {
        this.cacheEngineService = cacheEngineService;
        this.demoUsername = demoUsername;
    }

    @PostMapping("/query")
    public ResponseEntity<Map<String, Object>> processQuery(
            @Valid @RequestBody QueryRequest request,
            Principal principal) {

        String username = principal.getName();
        String namespace = request.namespace() == null || request.namespace().isBlank()
                ? "default" : request.namespace().trim();

        // Keep the original demo account's existing Redis namespace intact.
        // Every public account receives a deterministic, private Redis namespace.
        String cacheNamespace = username.equalsIgnoreCase(demoUsername)
                ? namespace
                : privateNamespace(username, namespace);

        return ResponseEntity.ok(
                cacheEngineService.processQuery(username, namespace, request.query().trim(), cacheNamespace));
    }

    private String privateNamespace(String username, String namespace) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(username.toLowerCase().getBytes(StandardCharsets.UTF_8));
            return "u" + HexFormat.of().formatHex(digest, 0, 12) + ":" + namespace;
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    public record QueryRequest(
            @NotBlank @Size(max = 2000) String query,
            @Size(max = 128) String namespace) { }
}
