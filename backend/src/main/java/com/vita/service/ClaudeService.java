package com.vita.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vita.model.ChatRequest;
import com.vita.model.ChatResponse;
import com.vita.model.ConversationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * ClaudeService — all communication with the Anthropic Claude API
 *
 * This service is the ONLY place in the codebase that knows about Claude.
 * If we ever switch AI providers, we change only this file.
 * This is the Single Responsibility Principle in practice.
 *
 * @Service — marks this as a Spring-managed service bean.
 * Spring creates one instance and injects it wherever needed.
 *
 * @Value — injects values from application.properties:
 *   @Value("${anthropic.api.key}") reads the property "anthropic.api.key"
 *   which itself reads from the ANTHROPIC_API_KEY environment variable
 *   (set in your .env file, loaded by spring-dotenv)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClaudeService {

    @Value("${anthropic.api.key}")
    private String apiKey;

    @Value("${anthropic.model}")
    private String model;

    @Value("${anthropic.max.tokens}")
    private int maxTokens;

    private final ContextService contextService;
    private final ObjectMapper objectMapper;  // Spring Boot auto-configures Jackson's ObjectMapper

    private static final String CLAUDE_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    /**
     * Main chat method — builds context, calls Claude, returns response
     *
     * RestTemplate is Spring's HTTP client for making API calls.
     * We create it inline here for simplicity.
     * In production you'd configure it as a @Bean with timeouts etc.
     */
    public ChatResponse chat(ChatRequest request) {
        try {
            String systemPrompt = contextService.buildSystemPrompt();
            String requestBody  = buildRequestBody(systemPrompt, request);

            log.debug("Calling Claude API, model: {}", model);

            RestTemplate restTemplate = new RestTemplate();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-api-key", apiKey);
            headers.set("anthropic-version", ANTHROPIC_VERSION);

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    CLAUDE_API_URL,
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            return parseResponse(response.getBody());

        } catch (Exception e) {
            log.error("Claude API call failed: {}", e.getMessage());
            return ChatResponse.builder()
                    .reply("Sorry, I'm having trouble connecting right now. Please try again.")
                    .tokensUsed(0)
                    .build();
        }
    }

    /**
     * Builds the JSON request body for the Claude API.
     *
     * Claude API expects:
     * {
     *   "model": "claude-sonnet-...",
     *   "max_tokens": 1000,
     *   "system": "You are VITA...",
     *   "messages": [
     *     { "role": "user", "content": "..." },
     *     { "role": "assistant", "content": "..." },
     *     { "role": "user", "content": "current message" }
     *   ]
     * }
     *
     * For photo messages, content is an array instead of a string:
     * { "role": "user", "content": [
     *     { "type": "image", "source": { "type": "base64", ... } },
     *     { "type": "text", "text": "what did I eat?" }
     * ]}
     */
    private String buildRequestBody(String systemPrompt, ChatRequest request) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", model);
        body.put("max_tokens", maxTokens);
        body.put("system", systemPrompt);

        ArrayNode messages = objectMapper.createArrayNode();

        // Add conversation history (last N messages for context)
        List<ConversationMessage> history = request.getConversationHistory();
        if (history != null && !history.isEmpty()) {
            for (ConversationMessage msg : history) {
                ObjectNode msgNode = objectMapper.createObjectNode();
                msgNode.put("role", msg.getRole());
                msgNode.put("content", msg.getContent());
                messages.add(msgNode);
            }
        }

        // Add current message (with optional photo)
        ObjectNode currentMessage = objectMapper.createObjectNode();
        currentMessage.put("role", "user");

        if (request.getPhotoBase64() != null && !request.getPhotoBase64().isEmpty()) {
            // Vision message — content is an array of image + text
            ArrayNode contentArray = objectMapper.createArrayNode();

            ObjectNode imageBlock = objectMapper.createObjectNode();
            imageBlock.put("type", "image");
            ObjectNode source = objectMapper.createObjectNode();
            source.put("type", "base64");
            source.put("media_type", request.getPhotoMediaType() != null
                    ? request.getPhotoMediaType() : "image/jpeg");
            source.put("data", request.getPhotoBase64());
            imageBlock.set("source", source);
            contentArray.add(imageBlock);

            ObjectNode textBlock = objectMapper.createObjectNode();
            textBlock.put("type", "text");
            textBlock.put("text", request.getMessage() != null
                    ? request.getMessage() : "What is in this image? Please analyse it for nutritional content.");
            contentArray.add(textBlock);

            currentMessage.set("content", contentArray);
        } else {
            // Text-only message
            currentMessage.put("content", request.getMessage());
        }

        messages.add(currentMessage);
        body.set("messages", messages);

        return objectMapper.writeValueAsString(body);
    }

    /**
     * Parses Claude's API response into our ChatResponse model.
     *
     * Claude API returns:
     * {
     *   "content": [{ "type": "text", "text": "Claude's reply..." }],
     *   "usage": { "input_tokens": 450, "output_tokens": 120 }
     * }
     */
    private ChatResponse parseResponse(String responseBody) throws Exception {
        JsonNode root        = objectMapper.readTree(responseBody);
        JsonNode contentArr  = root.path("content");
        JsonNode usage       = root.path("usage");

        String replyText = "";
        if (contentArr.isArray() && contentArr.size() > 0) {
            replyText = contentArr.get(0).path("text").asText();
        }

        int inputTokens  = usage.path("input_tokens").asInt(0);
        int outputTokens = usage.path("output_tokens").asInt(0);

        log.debug("Claude response: {} input tokens, {} output tokens",
                inputTokens, outputTokens);

        return ChatResponse.builder()
                .reply(replyText)
                .tokensUsed(inputTokens + outputTokens)
                .build();
    }
}
