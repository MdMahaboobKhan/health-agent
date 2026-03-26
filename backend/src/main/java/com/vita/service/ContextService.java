package com.vita.service;

import com.vita.model.HealthProfile;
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
 *   Layer 2: Health Profile (~150 tokens) — user goals and constraints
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
    public String buildSystemPrompt(HealthProfile profile) {

        String profileSection = buildProfileSection(profile);
        String pastDays       = buildPastDaysSummary();
        String todayLogs      = buildTodaySection();

        String prompt = String.join("\n\n",
                buildIdentitySection(),
                profileSection,
                pastDays,
                todayLogs,
                buildBehaviorRules(profile)
        );

        // Rough token estimate: 1 token ≈ 4 characters
        int estimatedTokens = prompt.length() / 4;
        log.debug("System prompt estimated tokens: {}", estimatedTokens);

        if (estimatedTokens > maxTokens) {
            log.warn("System prompt exceeds token cap ({} > {}), truncating past days",
                    estimatedTokens, maxTokens);
            prompt = String.join("\n\n",
                    buildIdentitySection(),
                    profileSection,
                    buildTodaySection(),
                    buildBehaviorRules(profile)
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

    private String buildProfileSection(HealthProfile p) {
        if (p == null) {
            return """
                    # HEALTH PROFILE
                    [No profile set — user can configure their health goals in settings]
                    """;
        }

        StringBuilder sb = new StringBuilder("# HEALTH PROFILE\n");
        if (p.getName()       != null && !p.getName().isBlank())       sb.append("Name: ").append(p.getName()).append("\n");
        if (p.getAge()        != null)                                  sb.append("Age: ").append(p.getAge()).append("\n");
        if (p.getSex()        != null && !p.getSex().isBlank())        sb.append("Sex: ").append(p.getSex()).append("\n");
        if (p.getHeight()     != null && !p.getHeight().isBlank())     sb.append("Height: ").append(p.getHeight()).append("\n");
        if (p.getWeightLbs()  != null)                                  sb.append("Weight: ").append(p.getWeightLbs()).append(" lbs\n");
        if (p.getGoalWeightLbs() != null)                               sb.append("Goal weight: ").append(p.getGoalWeightLbs()).append(" lbs\n");
        if (p.getHealthGoals()   != null && !p.getHealthGoals().isBlank()) sb.append("Goals: ").append(p.getHealthGoals()).append("\n");
        if (p.getConditions()    != null && !p.getConditions().isBlank())  sb.append("Conditions/allergies: ").append(p.getConditions()).append("\n");
        if (p.getCalorieTarget() != null)                               sb.append("Daily calorie target: ").append(p.getCalorieTarget()).append(" kcal\n");
        if (p.getProteinTargetMin() != null && p.getProteinTargetMax() != null)
            sb.append("Daily protein target: ").append(p.getProteinTargetMin()).append("–").append(p.getProteinTargetMax()).append("g\n");
        else if (p.getProteinTargetMin() != null)
            sb.append("Daily protein target: ").append(p.getProteinTargetMin()).append("g+\n");

        return sb.toString();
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

    private String buildBehaviorRules(HealthProfile p) {
        StringBuilder sb = new StringBuilder("""
                # BEHAVIOR RULES
                - When the user logs a meal, always estimate: calories, protein, carbs, fat
                - When asked "summarize my day", compile all today's logs into a clean summary
                - Keep responses concise — this is a mobile app
                - If you detect a loggable item (meal/workout/supplement/metric), acknowledge it clearly
                - Always be encouraging but honest about nutrition relative to their goals
                """);

        if (p != null) {
            if (p.getCalorieTarget() != null)
                sb.append("- Daily calorie target is ").append(p.getCalorieTarget()).append(" kcal — flag if the user is significantly over or under\n");
            if (p.getProteinTargetMin() != null)
                sb.append("- Protein target is ").append(p.getProteinTargetMin())
                  .append(p.getProteinTargetMax() != null ? "–" + p.getProteinTargetMax() : "+")
                  .append("g/day — always mention protein in meal logs\n");
            if (p.getConditions() != null && !p.getConditions().isBlank())
                sb.append("- User has the following conditions/allergies — always respect them: ").append(p.getConditions()).append("\n");
        }

        return sb.toString();
    }
}
