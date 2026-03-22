package com.vita.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * HealthController — System Health Check Endpoint
 *
 * This is your first Spring Boot controller. A controller is the
 * entry point for HTTP requests. It:
 *   1. Listens for requests at a specific URL path
 *   2. Reads input from the request (body, params, headers)
 *   3. Delegates work to a Service
 *   4. Returns a response
 *
 * IMPORTANT RULE: Controllers should contain NO business logic.
 * They only handle HTTP in/out. All real work happens in Services.
 *
 * @RestController = @Controller + @ResponseBody
 *   Means: this class handles HTTP requests AND
 *          return values are automatically serialized to JSON
 *
 * @RequestMapping("/api/v1") = all endpoints in this class
 *   are prefixed with /api/v1
 *   So @GetMapping("/health") becomes GET /api/v1/health
 *
 * We version our API (/v1/) so that in future we can release
 * /v2/ without breaking existing clients.
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    /**
     * GET /api/v1/health
     *
     * Simple liveness check. Used by:
     *   - You, to confirm the server is running
     *   - Railway, to check the deployment is healthy
     *   - Frontend, to test connectivity
     *
     * ResponseEntity<T> gives you full control over the HTTP response:
     *   status code, headers, and body.
     *   ResponseEntity.ok(...) = 200 OK with a body.
     *
     * Map.of() creates an immutable map — Jackson serializes it to JSON:
     *   { "status": "ok", "service": "VITA Health Agent", ... }
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "service", "VITA Health Agent",
                "version", "0.0.1",
                "timestamp", LocalDateTime.now().toString()
        ));
    }
}
