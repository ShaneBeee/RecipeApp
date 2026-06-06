package com.github.shanebeee.recipeapp.ai;

import com.github.shanebeee.recipeapp.model.Recipe;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Contract for any AI provider.
 */
public interface AIProvider {

    CompletableFuture<String> chat(String systemContext, String userMessage);

    CompletableFuture<List<Recipe>> suggestRecipes(String systemContext, String userRequest, int count);

    CompletableFuture<String> fetchFullRecipe(String systemContext, String recipeTitle, String recipeDescription);

    /**
     * Rewrites a recipe based on the user's post-cook feedback.
     *
     * @param systemContext  full user profile system prompt
     * @param originalRecipe the recipe that was cooked
     * @param feedbackNotes  the post-cook chat conversation
     * @param adjustmentRequest  specific ask, e.g. "make it less spicy"
     * @return the full rewritten recipe text
     */
    CompletableFuture<String> adjustRecipe(String systemContext, Recipe originalRecipe,
                                           String feedbackNotes, String adjustmentRequest);

    /**
     * Analyses post-cook feedback and returns a short plain-English summary
     * of what could be adjusted, or null/empty if nothing obvious to suggest.
     * e.g. "Too spicy — reduce chilli" or "Wanted crispier coating"
     */
    CompletableFuture<String> detectAdjustments(String systemContext, String feedbackNotes);

    CompletableFuture<Boolean> validateApiKey(String apiKey);
}
