package com.vita.service;

import com.vita.model.ChatRequest;
import com.vita.model.ChatResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * LlmService — abstract base class for all LLM providers.
 *
 * Owns the shared logic every provider needs:
 *   - Building the system prompt via ContextService
 *   - The top-level chat() flow (template method pattern)
 *   - Fallback error response
 *
 * Subclasses (ClaudeService, OpenAiService, etc.) only implement
 * callApi() — the provider-specific HTTP call and response parsing.
 *
 * ChatController depends only on this class, never on a concrete provider.
 */
@Slf4j
@RequiredArgsConstructor
public abstract class LlmService {

    protected final ContextService contextService;

    /**
     * Template method — same flow for every provider:
     *   1. Build system prompt
     *   2. Delegate to provider-specific callApi()
     *   3. Return fallback on any error
     */
    public ChatResponse chat(ChatRequest request) {
        try {
            String systemPrompt = contextService.buildSystemPrompt(request.getHealthProfile());
            return callApi(systemPrompt, request);
        } catch (Exception e) {
            log.error("LLM API call failed: {}", e.getMessage());
            return ChatResponse.builder()
                    .reply("Sorry, I'm having trouble connecting right now. Please try again.")
                    .tokensUsed(0)
                    .build();
        }
    }

    /**
     * Provider-specific implementation.
     * Receives the built system prompt and the user request.
     * Returns a populated ChatResponse.
     *
     * @param systemPrompt the full context-aware system prompt from ContextService
     * @param request      the user's message, optional photo, and conversation history
     */
    protected abstract ChatResponse callApi(String systemPrompt, ChatRequest request) throws Exception;
}
