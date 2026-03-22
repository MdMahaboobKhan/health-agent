package com.vita.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * LogEntry — a single health log (meal, workout, health metric, supplement)
 *
 * Phase 1: Stored in localStorage on the frontend
 * Phase 2: This becomes a JPA @Entity stored in Supabase/PostgreSQL
 *
 * When we move to Phase 2, we'll add:
 *   @Entity
 *   @Table(name = "logs")
 *   @Id @GeneratedValue
 * to this class — minimal changes to the model itself.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogEntry {

    /** Unique ID — UUID generated on frontend or backend */
    private String id;

    /**
     * Log type — one of: "meal", "workout", "health", "supplement"
     * Drives how we display and summarise the entry
     */
    private String type;

    /** Date string: "2026-03-10" */
    private String date;

    /** Time string: "12:30" */
    private String time;

    /** Raw input from the user — what they typed or described */
    private String input;

    /**
     * Structured data extracted by Claude.
     * For a meal: calories, protein, carbs, fat, cholesterol
     * For a workout: duration, exercises, sets
     * For health: metric name, value, unit
     */
    private ParsedLogData parsed;
}
