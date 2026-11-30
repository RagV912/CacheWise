package com.cachewise.provider;

public interface ChatProvider {

    String getProviderName();

    String generateResponse(String prompt);

    // Providers can optionally return token usage information.
    default ProviderResult generateResponseWithUsage(String prompt) {

        String response = generateResponse(prompt);

        return new ProviderResult(
                response,
                null,
                null,
                null
        );
    }

    record ProviderResult(
            String response,
            Long inputTokens,
            Long outputTokens,
            Long totalTokens
            ) {}
}
