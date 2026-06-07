package com.github.shanebeee.recipeapp.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.DayOfWeek;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A weekly meal plan — one optional recipe ID per day of the week.
 * Persisted to mealplan.json.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class MealPlan {

    // Day name → Recipe ID (null = no meal planned)
    private Map<String, String> plan = new LinkedHashMap<>();

    private static final String[] DAYS = {
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    };

    public MealPlan() {
        // Initialise all days as empty
        for (String day : DAYS) plan.put(day, null);
    }

    public static String[] getDays() { return DAYS; }

    public String getRecipeId(String day) { return plan.get(day); }

    public void setRecipeId(String day, String recipeId) { plan.put(day, recipeId); }

    public void clearDay(String day) { plan.put(day, null); }

    public void clearAll() { for (String day : DAYS) plan.put(day, null); }

    public boolean isEmpty() { return plan.values().stream().allMatch(v -> v == null); }

    public int plannedCount() {
        return (int) plan.values().stream().filter(v -> v != null).count();
    }

    public Map<String, String> getPlan() { return plan; }
    public void setPlan(Map<String, String> plan) { this.plan = plan; }
}
