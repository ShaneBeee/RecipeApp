package com.github.shanebeee.recipeapp.ai;

import com.github.shanebeee.recipeapp.model.Recipe;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface AIProvider {

    CompletableFuture<String> chat(String systemContext, String userMessage);

    /**
     * @param inspireMode  false = only use ingredients the user already has;
     *                     true  = suggest anything, include a shopping list
     */
    CompletableFuture<List<Recipe>> suggestRecipes(String systemContext,
                                                    String userRequest,
                                                    int count,
                                                    boolean inspireMode);

    CompletableFuture<String> fetchFullRecipe(String systemContext,
                                               String recipeTitle,
                                               String recipeDescription);

    CompletableFuture<String> adjustRecipe(String systemContext,
                                            Recipe originalRecipe,
                                            String feedbackNotes,
                                            String adjustmentRequest);

    CompletableFuture<String> detectAdjustments(String systemContext,
                                                 String feedbackNotes);

    CompletableFuture<Boolean> validateApiKey(String apiKey);
}
