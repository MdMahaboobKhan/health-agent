package com.vita.service;

import com.vita.model.LogEntry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * LogService — business logic for health log entries
 *
 * Phase 1: In-memory storage (data lost on restart — frontend localStorage is source of truth)
 * Phase 2: Wire to LogRepository → Supabase
 *
 * The controller never touches data directly — it always goes through this service.
 * This separation means we can:
 *   - Change storage without touching the controller
 *   - Add validation, business rules, events here
 *   - Test business logic independently of HTTP layer
 */
@Slf4j
@Service
public class LogService {

    // Phase 1: simple in-memory list
    // Phase 2: replace with @Autowired LogRepository logRepository
    private final List<LogEntry> inMemoryLogs = new ArrayList<>();

    /**
     * Get all log entries for today
     */
    public List<LogEntry> getTodaysLogs() {
        String today = LocalDate.now().toString();
        return inMemoryLogs.stream()
                .filter(log -> today.equals(log.getDate()))
                .toList();
    }

    /**
     * Get compact daily summaries for the past N days.
     * Returns a map of date → summary stats.
     * Used by ContextService to build Claude's memory layer.
     */
    public Map<String, Object> getSummary(int days) {
        // Phase 1: returns empty summary
        // Phase 2: aggregate from database — sum calories/protein per day
        return Map.of(
                "days", days,
                "summaries", List.of(),
                "note", "Phase 1 — logs stored on device"
        );
    }

    /**
     * Save a new log entry.
     * Generates an ID if not provided.
     */
    public LogEntry saveLog(LogEntry entry) {
        if (entry.getId() == null || entry.getId().isBlank()) {
            entry.setId(UUID.randomUUID().toString());
        }
        if (entry.getDate() == null) {
            entry.setDate(LocalDate.now().toString());
        }
        inMemoryLogs.add(entry);
        log.info("Saved log entry: {} ({})", entry.getId(), entry.getType());
        return entry;
    }

    /**
     * Delete a log entry by ID.
     */
    public void deleteLog(String id) {
        inMemoryLogs.removeIf(entry -> id.equals(entry.getId()));
        log.info("Deleted log entry: {}", id);
    }
}
