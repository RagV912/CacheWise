package com.cachewise.service;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

@Service
public class GeminiChatService {

    private final ChatModel chatModel;

    public GeminiChatService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    public String generateResponse(String prompt) {

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                    "Prompt cannot be empty"
            );
        }

        if (prompt.length() > 10000) {
            throw new IllegalArgumentException(
                    "Prompt cannot exceed 10000 characters"
            );
        }

        return chatModel.call(prompt);
    }
}
