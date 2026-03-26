package com.vita.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * ChatRequest — represents a message from the frontend to the AI
 *
 * Lombok annotations explained:
 *
 *   @Data           = generates: getters, setters, toString,
 *                     equals, hashCode for all fields
 *
 *   @Builder        = generates a builder pattern:
 *                     ChatRequest.builder()
 *                       .message("hello")
 *                       .build();
 *
 *   @NoArgsConstructor = generates: public ChatRequest() {}
 *                        Required by Jackson for JSON deserialization
 *
 *   @AllArgsConstructor = generates constructor with all fields
 *                         Required by @Builder
 *
 * Without Lombok this class would be ~80 lines.
 * With Lombok it's ~20 lines — same compiled output.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {

    /**
     * The user's text message.
     * e.g. "I just had grilled chicken and rice for lunch"
     */
    private String message;

    /**
     * Optional base64-encoded image (meal photo, etc.)
     * Frontend converts image to base64 string before sending.
     * null if no photo attached.
     */
    private String photoBase64;

    /**
     * Media type of the photo: "image/jpeg", "image/png", etc.
     * Only needed when photoBase64 is present.
     */
    private String photoMediaType;

    /**
     * Conversation history from the frontend.
     * We send the last N messages so Claude has context.
     * Each entry: { "role": "user"/"assistant", "content": "..." }
     */
    private List<ConversationMessage> conversationHistory;

    /**
     * User's health profile from localStorage.
     * Sent with every request so the backend can build a personalised system prompt.
     * Phase 2: will be fetched from the database instead.
     */
    private HealthProfile healthProfile;
}
