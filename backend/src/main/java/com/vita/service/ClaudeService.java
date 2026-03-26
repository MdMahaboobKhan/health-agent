package com.vita.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vita.model.ChatRequest;
import com.vita.model.ChatResponse;
import com.vita.model.ConversationMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * ClaudeService — Anthropic Claude implementation of LlmService.
 *
 * Only responsible for:
 *   - Building the Claude-specific JSON request body
 *   - Calling the Anthropic API
 *   - Parsing the Claude-specific response format
 *
 * System prompt building and error handling live in LlmService (the base class).
 */
@Slf4j
@Service
public class ClaudeService extends LlmService {

    @Value("${anthropic.api.key}")
    private String apiKey;

    @Value("${anthropic.model}")
    private String model;

    @Value("${anthropic.max.tokens}")
    private int maxTokens;

    private final ObjectMapper objectMapper;

    private static final String CLAUDE_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    public ClaudeService(ContextService contextService, ObjectMapper objectMapper) {
        super(contextService);
        this.objectMapper = objectMapper;
    }

    /**
     * Calls the Anthropic Claude API and returns a ChatResponse.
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
    @Override
    protected ChatResponse callApi(String systemPrompt, ChatRequest request) throws Exception {
        String requestBody = buildRequestBody(systemPrompt, request);

        log.debug("Calling Claude API, model: {}", model);

        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", apiKey);
        headers.set("anthropic-version", ANTHROPIC_VERSION);

        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
        ResponseEntity<String> response = restTemplate.exchange(
                CLAUDE_API_URL, HttpMethod.POST, entity, String.class);

        return parseResponse(response.getBody());
    }

    private String buildRequestBody(String systemPrompt, ChatRequest request) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", model);
        body.put("max_tokens", maxTokens);
        body.put("system", systemPrompt);

        ArrayNode messages = objectMapper.createArrayNode();

        List<ConversationMessage> history = request.getConversationHistory();
        if (history != null && !history.isEmpty()) {
            for (ConversationMessage msg : history) {
                ObjectNode msgNode = objectMapper.createObjectNode();
                msgNode.put("role", msg.getRole());
                msgNode.put("content", msg.getContent());
                messages.add(msgNode);
            }
        }

        ObjectNode currentMessage = objectMapper.createObjectNode();
        currentMessage.put("role", "user");

        if (request.getPhotoBase64() != null && !request.getPhotoBase64().isEmpty()) {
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
            currentMessage.put("content", request.getMessage());
        }

        messages.add(currentMessage);
        body.set("messages", messages);

        return objectMapper.writeValueAsString(body);
    }

    /**
     * Parses Claude's API response format:
     * {
     *   "content": [{ "type": "text", "text": "Claude's reply..." }],
     *   "usage": { "input_tokens": 450, "output_tokens": 120 }
     * }
     */
    private ChatResponse parseResponse(String responseBody) throws Exception {
        JsonNode root       = objectMapper.readTree(responseBody);
        JsonNode contentArr = root.path("content");
        JsonNode usage      = root.path("usage");

        String replyText = "";
        if (contentArr.isArray() && contentArr.size() > 0) {
            replyText = contentArr.get(0).path("text").asText();
        }

        int inputTokens  = usage.path("input_tokens").asInt(0);
        int outputTokens = usage.path("output_tokens").asInt(0);

        log.debug("Claude response: {} input tokens, {} output tokens", inputTokens, outputTokens);

        return ChatResponse.builder()
                .reply(replyText)
                .tokensUsed(inputTokens + outputTokens)
                .build();
    }
}
