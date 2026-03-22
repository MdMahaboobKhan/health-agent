package com.vita.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ConversationMessage — a single message in the chat history
 *
 * Mirrors Claude API's message format:
 *   { "role": "user", "content": "I had eggs for breakfast" }
 *   { "role": "assistant", "content": "Logged! That's ~14g protein..." }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationMessage {

    /**
     * Either "user" or "assistant"
     * Matches Claude API's expected role values exactly
     */
    private String role;

    /** The message text */
    private String content;
}
