package com.vita.controller;

import com.vita.model.ChatRequest;
import com.vita.model.ChatResponse;
import com.vita.service.ClaudeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * ChatController — Handles all AI conversation endpoints
 *
 * @Slf4j (Lombok)
 *   Automatically adds a logger field:
 *     private static final Logger log = LoggerFactory.getLogger(ChatController.class);
 *   You can then call log.info(), log.debug(), log.error() anywhere.
 *
 * @RequiredArgsConstructor (Lombok)
 *   Generates a constructor for all `final` fields.
 *   Spring sees this constructor and uses it for dependency injection.
 *   This is the modern preferred way to inject dependencies
 *   (vs @Autowired on the field directly).
 *
 *   Without Lombok it would look like:
 *     public ChatController(ClaudeService claudeService) {
 *         this.claudeService = claudeService;
 *     }
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ChatController {

    // final + @RequiredArgsConstructor = Spring injects this automatically
    private final ClaudeService claudeService;

    /**
     * POST /api/v1/chat
     *
     * Main chat endpoint. Frontend sends a message (and optional photo),
     * we build context, call Claude, return the response.
     *
     * @RequestBody — Spring reads the JSON request body and
     *   deserializes it into a ChatRequest object automatically.
     *   e.g. { "message": "log my lunch", "photoBase64": null }
     *        → ChatRequest{ message="log my lunch", photoBase64=null }
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        log.debug("Chat request received, message length: {}", request.getMessage().length());

        // TODO (Phase 2): validate request, check rate limits

        ChatResponse response = claudeService.chat(request);
        return ResponseEntity.ok(response);
    }
}
