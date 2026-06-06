package com.github.shanebeee.recipeapp.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * The user's food inventory across four categories.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Pantry {

    /**
     * Dry goods, canned items, pasta, sauces, etc.
     */
    private List<String> pantryItems = new ArrayList<>();

    /**
     * Spices and seasonings
     */
    private List<String> spices = new ArrayList<>();

    /**
     * Fridge: dairy, fresh veg, fruits, condiments, etc.
     */
    private List<String> fridgeItems = new ArrayList<>();

    /**
     * Freezer: meats, frozen veg, etc.
     */
    private List<String> freezerItems = new ArrayList<>();

    public Pantry() {
    }

    /**
     * Returns a human-readable summary for the AI system context.
     */
    public String toAiContext() {
        StringBuilder sb = new StringBuilder();
        if (!pantryItems.isEmpty())
            sb.append("Pantry: ").append(String.join(", ", pantryItems)).append("\n");
        if (!spices.isEmpty())
            sb.append("Spices: ").append(String.join(", ", spices)).append("\n");
        if (!fridgeItems.isEmpty())
            sb.append("Fridge: ").append(String.join(", ", fridgeItems)).append("\n");
        if (!freezerItems.isEmpty())
            sb.append("Freezer: ").append(String.join(", ", freezerItems)).append("\n");
        if (pantryItems.isEmpty() && spices.isEmpty() && fridgeItems.isEmpty() && freezerItems.isEmpty())
            sb.append("(No pantry inventory on file yet)\n");
        return sb.toString();
    }

    // -------------------------------------------------------------------------
    // Getters / Setters
    // -------------------------------------------------------------------------

    public List<String> getPantryItems() {
        return pantryItems;
    }

    public void setPantryItems(List<String> pantryItems) {
        this.pantryItems = pantryItems;
    }

    public List<String> getSpices() {
        return spices;
    }

    public void setSpices(List<String> spices) {
        this.spices = spices;
    }

    public List<String> getFridgeItems() {
        return fridgeItems;
    }

    public void setFridgeItems(List<String> fridgeItems) {
        this.fridgeItems = fridgeItems;
    }

    public List<String> getFreezerItems() {
        return freezerItems;
    }

    public void setFreezerItems(List<String> freezerItems) {
        this.freezerItems = freezerItems;
    }

}
