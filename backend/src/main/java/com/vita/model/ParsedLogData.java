package com.vita.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ParsedLogData — structured nutrition/fitness data extracted by Claude
 *
 * All fields are Optional (can be null) because:
 *   - A workout log won't have calories
 *   - A supplement log won't have exercises
 *   - We use the same model for all log types for simplicity
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParsedLogData {

    // ── NUTRITION (meals) ─────────────────────────────────
    private Integer calories;
    private Integer proteinG;       // grams
    private Integer carbsG;
    private Integer fatG;
    private Integer cholesterolMg;  // milligrams — key for your LDL goals
    private String  ldlNote;        // Claude's note on LDL impact

    // ── WORKOUT ───────────────────────────────────────────
    private Integer durationMinutes;
    private String  exercises;      // free text: "3x10 bench, 5km run"
    private String  intensity;      // "low", "moderate", "high"

    // ── HEALTH METRIC ─────────────────────────────────────
    private String  metricName;     // "blood pressure", "weight", "LDL"
    private String  metricValue;    // "120/80", "82kg", "173"
    private String  metricUnit;

    // ── SUPPLEMENT ────────────────────────────────────────
    private String  supplementName;
    private String  dosage;

    // ── SHARED ────────────────────────────────────────────
    /** Claude's contextual note — e.g. "Good protein source, low saturated fat" */
    private String notes;
}
