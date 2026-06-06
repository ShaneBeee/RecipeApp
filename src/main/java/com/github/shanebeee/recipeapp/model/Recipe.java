package com.github.shanebeee.recipeapp.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A full cached recipe, including the AI-generated content, user rating, post-cook notes,
 * and optionally an adjusted variant generated from feedback.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Recipe {

    private String id;
    private String title;
    private String description;
    private String fullContent;
    private LocalDateTime createdAt;
    private LocalDateTime cookedAt;

    // User feedback
    private int rating;
    private String userNotes;
    private Boolean thumbsUp;

    // Adjusted variant
    private String adjustedContent;
    private String adjustmentSummary;
    private String parentId;

    // Meal components — e.g. "Main: Chicken, Side: Roasted potatoes, Side: Green salad"
    private String mealComponents;

    // Shopping list — populated when recipe was suggested in "Inspire Me" mode
    // Contains only ingredients the user doesn't already have
    private String shoppingList;

    public Recipe() {
        this.id = UUID.randomUUID().toString();
        this.createdAt = LocalDateTime.now();
    }

    public Recipe(String title, String description) {
        this();
        this.title = title;
        this.description = description;
    }

    public boolean hasAdjustment() {
        return adjustedContent != null && !adjustedContent.isBlank();
    }

    public String toHistorySummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(title);
        if (rating > 0) sb.append(" — rated ").append(rating).append("/5");
        if (thumbsUp != null) sb.append(thumbsUp ? " (initially liked)" : " (initially skipped)");
        if (adjustmentSummary != null && !adjustmentSummary.isBlank())
            sb.append(". Adjusted: ").append(adjustmentSummary);
        if (userNotes != null && !userNotes.isBlank())
            sb.append(". Notes: ").append(userNotes);
        return sb.toString();
    }

    // ── Getters / Setters ──

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getFullContent() { return fullContent; }
    public void setFullContent(String fullContent) { this.fullContent = fullContent; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getCookedAt() { return cookedAt; }
    public void setCookedAt(LocalDateTime cookedAt) { this.cookedAt = cookedAt; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getUserNotes() { return userNotes; }
    public void setUserNotes(String userNotes) { this.userNotes = userNotes; }

    public Boolean getThumbsUp() { return thumbsUp; }
    public void setThumbsUp(Boolean thumbsUp) { this.thumbsUp = thumbsUp; }

    public String getAdjustedContent() { return adjustedContent; }
    public void setAdjustedContent(String adjustedContent) { this.adjustedContent = adjustedContent; }

    public String getAdjustmentSummary() { return adjustmentSummary; }
    public void setAdjustmentSummary(String adjustmentSummary) { this.adjustmentSummary = adjustmentSummary; }

    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }

    public String getMealComponents() { return mealComponents; }
    public void setMealComponents(String mealComponents) { this.mealComponents = mealComponents; }

    public String getShoppingList() { return shoppingList; }
    public void setShoppingList(String shoppingList) { this.shoppingList = shoppingList; }

    public boolean hasShoppingList() { return shoppingList != null && !shoppingList.isBlank(); }
}
