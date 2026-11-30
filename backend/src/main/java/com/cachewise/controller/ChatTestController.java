package com.cachewise.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cachewise.provider.ProviderManager;

@RestController
public class ChatTestController {

    private final ProviderManager providerManager;

    public ChatTestController(ProviderManager providerManager) {
        this.providerManager = providerManager;
    }

    @GetMapping("/api/v1/chat-test")
    public Map<String, Object> testChat(
            @RequestParam String prompt) {

        String response
                = providerManager.generateResponse(prompt);

        return Map.of(
                "status", "SUCCESS",
                "prompt", prompt,
                "response", response
        );
    }
}
