package com.vita.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ChatResponse — what the backend sends back to the frontend after a chat call
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    /** Claude's reply text */
    private String reply;

    /**
     * If Claude detected a loggable item in the message
     * (a meal, workout, etc.), the structured data is here.
     * Frontend can then call POST /api/v1/logs to save it.
     * null if nothing to log.
     */
    private ParsedLogData parsedLog;

    /** Approximate tokens used in this request — for monitoring cost */
    private int tokensUsed;
}
