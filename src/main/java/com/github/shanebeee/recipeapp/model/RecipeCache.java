package com.github.shanebeee.recipeapp.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Local cache of saved recipes.
 * Only recipes the user explicitly interacted with are stored here
 * (thumbs up or clicked "View Full Recipe" on the suggestion screen).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RecipeCache {

    private List<Recipe> recipes = new ArrayList<>();

    public RecipeCache() {
    }

    public void addRecipe(Recipe recipe) {
        // Avoid duplicates
        if (recipes.stream().noneMatch(r -> r.getId().equals(recipe.getId()))) {
            recipes.add(recipe);
        }
    }

    public Optional<Recipe> findById(String id) {
        return recipes.stream().filter(r -> r.getId().equals(id)).findFirst();
    }

    public void updateRecipe(Recipe updated) {
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).getId().equals(updated.getId())) {
                recipes.set(i, updated);
                return;
            }
        }
        recipes.add(updated);
    }

    public void removeRecipe(String id) {
        recipes.removeIf(r -> r.getId().equals(id));
    }

    @JsonIgnore
    public List<Recipe> getRatedRecipes() {
        return recipes.stream()
            .filter(r -> r.getRating() > 0)
            .sorted(Comparator.comparing(Recipe::getCookedAt,
                Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
    }

    @JsonIgnore
    public List<Recipe> getAllRecipes() {
        return recipes.stream()
            .sorted(Comparator.comparing(Recipe::getCreatedAt, Comparator.reverseOrder()))
            .toList();
    }

    public List<Recipe> getRecipes() {
        return recipes;
    }

    public void setRecipes(List<Recipe> recipes) {
        this.recipes = recipes;
    }

}
