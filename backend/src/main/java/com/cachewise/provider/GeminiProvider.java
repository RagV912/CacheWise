package com.cachewise.provider;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.cachewise.service.GeminiChatService;

@Order(1)
@Component
public class GeminiProvider implements ChatProvider {

    private final GeminiChatService geminiChatService;

    public GeminiProvider(GeminiChatService geminiChatService) {
        this.geminiChatService = geminiChatService;
    }

    @Override
    public String getProviderName() {
        return "Gemini";
    }

    @Override
    public String generateResponse(String prompt) {
        return geminiChatService.generateResponse(prompt);
    }
}
