package com.github.shanebeee.recipeapp.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents the complete user profile: dietary info, preferences, food inventory,
 * and kitchen appliances.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserProfile {

    private boolean onboardingComplete = false;
    private String userName = "";

    // Dietary
    private List<String> dietaryRestrictions = new ArrayList<>();
    private List<String> allergies = new ArrayList<>();

    // Preferences
    private List<String> likedFoods = new ArrayList<>();
    private List<String> dislikedFoods = new ArrayList<>();
    private List<String> cuisinePreferences = new ArrayList<>();

    // Kitchen appliances
    private List<String> appliances = new ArrayList<>();

    // Pantry inventory
    private Pantry pantry = new Pantry();

    // Recipe history — short summaries for AI context
    private List<String> recipeHistorySummaries = new ArrayList<>();

    public UserProfile() {
    }

    // -------------------------------------------------------------------------
    // AI context builder
    // -------------------------------------------------------------------------

    /**
     * Lightweight context for conversational requests (Ask My Chef).
     * Includes dietary needs, allergies, appliances and cuisine preferences
     * but skips the full pantry inventory — those details aren't needed
     * for general cooking questions and saves ~200-300 tokens per message.
     */
    public String toAiChatContext() {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a personal chef assistant. Here is what you know about this user:\n\n");

        if (!userName.isBlank()) sb.append("Name: ").append(userName).append("\n");

        if (!dietaryRestrictions.isEmpty())
            sb.append("Dietary restrictions: ").append(String.join(", ", dietaryRestrictions)).append("\n");

        if (!allergies.isEmpty())
            sb.append("Allergies (strict — never suggest these): ").append(String.join(", ", allergies)).append("\n");

        if (!cuisinePreferences.isEmpty())
            sb.append("Preferred cuisines: ").append(String.join(", ", cuisinePreferences)).append("\n");

        if (!likedFoods.isEmpty())
            sb.append("Foods they enjoy: ").append(String.join(", ", likedFoods)).append("\n");

        if (!dislikedFoods.isEmpty())
            sb.append("Foods they dislike: ").append(String.join(", ", dislikedFoods)).append("\n");

        if (!appliances.isEmpty())
            sb.append("Kitchen appliances: ").append(String.join(", ", appliances)).append("\n");

        sb.append("\nAlways respect dietary restrictions and allergies strictly.");
        return sb.toString();
    }

    /**
     * Full context including pantry — used for recipe suggestions and fetching.
     */
    public String toAiSystemContext() {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a personal recipe assistant. Here is everything you know about this user:\n\n");

        if (!userName.isBlank()) sb.append("Name: ").append(userName).append("\n");

        if (!dietaryRestrictions.isEmpty())
            sb.append("Dietary restrictions: ").append(String.join(", ", dietaryRestrictions)).append("\n");

        if (!allergies.isEmpty())
            sb.append("Allergies: ").append(String.join(", ", allergies)).append("\n");

        if (!likedFoods.isEmpty())
            sb.append("Foods they enjoy (preference only — NOT necessarily in stock): ").append(String.join(", ", likedFoods)).append("\n");

        if (!dislikedFoods.isEmpty())
            sb.append("Foods they dislike or avoid (never suggest these): ").append(String.join(", ", dislikedFoods)).append("\n");

        if (!cuisinePreferences.isEmpty())
            sb.append("Preferred cuisines (use to guide style, not ingredient availability): ").append(String.join(", ", cuisinePreferences)).append("\n");

        if (!appliances.isEmpty()) {
            sb.append("Kitchen appliances available: ").append(String.join(", ", appliances)).append("\n");
            sb.append("Where possible, tailor recipes and cooking methods to these appliances. ");
            sb.append("For example, if they have an air fryer, suggest air fryer alternatives to oven/deep fry steps. ");
            sb.append("If they have an Instant Pot, suggest pressure cooker methods where it speeds things up.\n");
        }

        sb.append("\n--- CURRENT PANTRY ---\n");
        sb.append("IMPORTANT: For pantry mode suggestions, ONLY use ingredients listed below. ");
        sb.append("Liked foods above are preferences, NOT available stock. Do NOT assume any liked food is in the pantry unless it also appears below.\n");
        sb.append(pantry.toAiContext());

        if (!recipeHistorySummaries.isEmpty()) {
            sb.append("\n--- PAST RECIPE FEEDBACK ---\n");
            recipeHistorySummaries.forEach(s -> sb.append("• ").append(s).append("\n"));
        }

        sb.append("\nAlways respect dietary restrictions and allergies strictly. ");
        sb.append("In pantry mode: suggest recipes using ONLY ingredients in the pantry list above — ");
        sb.append("liked foods are taste preferences and must NOT be assumed to be available unless also listed in the pantry. ");
        sb.append("Learn from their feedback over time.");

        return sb.toString();
    }

    public void addRecipeHistorySummary(String summary) {
        recipeHistorySummaries.add(summary);
        if (recipeHistorySummaries.size() > 50) recipeHistorySummaries.removeFirst();
    }

    // -------------------------------------------------------------------------
    // Getters / Setters
    // -------------------------------------------------------------------------

    public boolean isOnboardingComplete() {
        return onboardingComplete;
    }

    public void setOnboardingComplete(boolean v) {
        this.onboardingComplete = v;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public List<String> getDietaryRestrictions() {
        return dietaryRestrictions;
    }

    public void setDietaryRestrictions(List<String> v) {
        this.dietaryRestrictions = v;
    }

    public List<String> getAllergies() {
        return allergies;
    }

    public void setAllergies(List<String> v) {
        this.allergies = v;
    }

    public List<String> getLikedFoods() {
        return likedFoods;
    }

    public void setLikedFoods(List<String> v) {
        this.likedFoods = v;
    }

    public List<String> getDislikedFoods() {
        return dislikedFoods;
    }

    public void setDislikedFoods(List<String> v) {
        this.dislikedFoods = v;
    }

    public List<String> getCuisinePreferences() {
        return cuisinePreferences;
    }

    public void setCuisinePreferences(List<String> v) {
        this.cuisinePreferences = v;
    }

    public List<String> getAppliances() {
        return appliances;
    }

    public void setAppliances(List<String> v) {
        this.appliances = v;
    }

    public Pantry getPantry() {
        return pantry;
    }

    public void setPantry(Pantry pantry) {
        this.pantry = pantry;
    }

    public List<String> getRecipeHistorySummaries() {
        return recipeHistorySummaries;
    }

    public void setRecipeHistorySummaries(List<String> v) {
        this.recipeHistorySummaries = v;
    }

}
