package com.vita.model;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * HealthProfile — the user's health context, sent from the frontend with every request.
 *
 * Phase 1: Lives in localStorage on the frontend, sent as part of ChatRequest.
 * Phase 2: Will be persisted in the database and fetched server-side.
 */
@Data
@NoArgsConstructor
public class HealthProfile {
    private String name;
    private Integer age;
    private String sex;
    private String height;
    private Double weightLbs;
    private Double goalWeightLbs;
    private String healthGoals;
    private String conditions;
    private Integer calorieTarget;
    private Integer proteinTargetMin;
    private Integer proteinTargetMax;
}
