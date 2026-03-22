package com.vita.controller;

import com.vita.model.LogEntry;
import com.vita.service.LogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * LogController — Handles meal, workout, health metric, supplement logging
 *
 * Notice the URL pattern: /api/v1/logs
 * RESTful convention: use nouns (logs), not verbs (getLogs, saveLogs)
 * The HTTP method (GET/POST/DELETE) expresses the action.
 *
 *   GET    /api/v1/logs         → list logs
 *   POST   /api/v1/logs         → create a log
 *   DELETE /api/v1/logs/{id}    → delete a log
 *
 * This is called REST (Representational State Transfer) — the standard
 * design pattern for HTTP APIs.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/logs")
@RequiredArgsConstructor
public class LogController {

    private final LogService logService;

    /**
     * GET /api/v1/logs/today
     *
     * Returns all log entries for today.
     * Frontend calls this on load to populate the context.
     */
    @GetMapping("/today")
    public ResponseEntity<List<LogEntry>> getTodaysLogs() {
        log.debug("Fetching today's logs");
        return ResponseEntity.ok(logService.getTodaysLogs());
    }

    /**
     * GET /api/v1/logs/summary
     *
     * Returns compact daily summaries for the past N days.
     * Used to build the memory context for Claude.
     *
     * @RequestParam — reads query parameter from URL
     *   e.g. GET /api/v1/logs/summary?days=7
     *   defaultValue means if ?days= is not provided, use 7
     */
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary(
            @RequestParam(defaultValue = "7") int days) {
        log.debug("Fetching {}-day summary", days);
        return ResponseEntity.ok(logService.getSummary(days));
    }

    /**
     * POST /api/v1/logs
     *
     * Save a new log entry (meal, workout, health metric, supplement).
     * The type field in LogEntry determines which kind it is.
     */
    @PostMapping
    public ResponseEntity<LogEntry> saveLog(@RequestBody LogEntry entry) {
        log.debug("Saving log entry of type: {}", entry.getType());
        LogEntry saved = logService.saveLog(entry);
        return ResponseEntity.ok(saved);
    }

    /**
     * DELETE /api/v1/logs/{id}
     *
     * @PathVariable — reads value from the URL path
     *   e.g. DELETE /api/v1/logs/abc-123
     *        → id = "abc-123"
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLog(@PathVariable String id) {
        log.debug("Deleting log entry: {}", id);
        logService.deleteLog(id);
        return ResponseEntity.noContent().build(); // 204 No Content
    }
}
