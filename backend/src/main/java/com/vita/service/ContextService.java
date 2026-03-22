package com.vita.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * ContextService — builds the system prompt that gives Claude its "memory"
 *
 * This is one of the most important services in the app.
 * Every message to Claude includes a system prompt built here.
 *
 * The system prompt is structured in layers — each with a token budget:
 *
 *   Layer 1: Identity      (~100 tokens) — who Claude is, how to behave
 *   Layer 2: Health Profile (~150 tokens) — LDL, goals, constraints
 *   Layer 3: Past 7 days   (~200 tokens) — compact daily summaries
 *   Layer 4: Today's logs  (~300 tokens) — full detail of today
 *   ─────────────────────────────────────
 *   HARD CAP:              ~750 tokens for system prompt
 *   + conversation history: ~600 tokens (10 messages)
 *   ─────────────────────────────────────
 *   Total per request:     ~1,400 tokens ≈ $0.002
 *
 * Phase 1: Profile and logs are hardcoded/from localStorage (frontend manages)
 * Phase 2: This service will fetch from Supabase via LogService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContextService {

    @Value("${vita.context.max.tokens}")
    private int maxTokens;

    @Value("${vita.context.summary.days}")
    private int summaryDays;

    /**
     * Builds the complete system prompt.
     *
     * Phase 1: Returns a static prompt with hardcoded profile.
     * Phase 2: Will inject real data from LogService + ProfileService.
     *
     * The frontend is responsible for sending conversation history
     * as part of ChatRequest — we don't store it server-side in Phase 1.
     */
    public String buildSystemPrompt() {

        // TODO Phase 2: fetch real profile and logs from database
        String profile   = buildProfileSection();
        String pastDays  = buildPastDaysSummary();
        String todayLogs = buildTodaySection();

        String prompt = String.join("\n\n",
                buildIdentitySection(),
                profile,
                pastDays,
                todayLogs,
                buildBehaviorRules()
        );

        // Rough token estimate: 1 token ≈ 4 characters
        int estimatedTokens = prompt.length() / 4;
        log.debug("System prompt estimated tokens: {}", estimatedTokens);

        if (estimatedTokens > maxTokens) {
            log.warn("System prompt exceeds token cap ({} > {}), truncating past days",
                    estimatedTokens, maxTokens);
            // If over budget, drop the past days summary (least critical layer)
            prompt = String.join("\n\n",
                    buildIdentitySection(),
                    profile,
                    buildTodaySection(),
                    buildBehaviorRules()
            );
        }

        return prompt;
    }

    private String buildIdentitySection() {
        return """
                # IDENTITY
                You are VITA, a personal health and fitness assistant.
                You are knowledgeable, concise, and supportive.
                You help the user track meals, workouts, supplements, and health metrics.
                You are aware of their specific health goals and always factor them in.
                """;
    }

    private String buildProfileSection() {
        // Phase 1: Hardcoded. Phase 2: fetched from database.
        return """
                # HEALTH PROFILE
                - LDL Cholesterol: 173 mg/dL (target: <100 mg/dL) — HIGH PRIORITY
                - HDL Cholesterol: 45 mg/dL
                - Triglycerides: 148 mg/dL (borderline)
                - Total Cholesterol: 245 mg/dL
                - Daily protein goal: 130–150g
                - Max egg yolks: 1 per 2–3 days
                - Dietary focus: reduce saturated fat, fried foods, moderate red meat
                - Preferred proteins: chicken, fish, whey isolate, Greek yogurt
                """;
    }

    private String buildPastDaysSummary() {
        // Phase 1: Placeholder. Phase 2: real data from LogService.
        return """
                # PAST 7 DAYS (compact summary)
                [No history yet — logs will appear here as you use the app]
                """;
    }

    private String buildTodaySection() {
        // Phase 1: Placeholder. Phase 2: real data injected here.
        return """
                # TODAY'S LOGS
                [No logs yet today — use the quick-log buttons or chat to add entries]
                """;
    }

    private String buildBehaviorRules() {
        return """
                # BEHAVIOR RULES
                - When the user logs a meal, always estimate: calories, protein, carbs, fat, cholesterol
                - Flag any meal high in saturated fat or dietary cholesterol given LDL goals
                - When asked "summarize my day", compile all today's logs into a clean summary
                - Keep responses concise — this is a mobile app
                - If you detect a loggable item (meal/workout/supplement/metric), acknowledge it clearly
                - Always be encouraging but honest about nutrition relative to their goals
                """;
    }
}
