package com.github.shanebeee.recipeapp.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.shanebeee.recipeapp.model.Recipe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * OpenAI GPT-4o implementation of AIProvider.
 */
public class OpenAIProvider implements AIProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAIProvider.class);
    private static final String API_URL = "https://api.openai.com/v1/chat/completions";
    private static final String MODEL   = "gpt-4o";

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private String apiKey;

    public OpenAIProvider(String apiKey) {
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        this.mapper = new ObjectMapper();
    }

    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    // -------------------------------------------------------------------------
    // AIProvider implementation
    // -------------------------------------------------------------------------

    @Override
    public CompletableFuture<String> chat(String systemContext, String userMessage) {
        return sendRequest(buildRequestBody(systemContext, userMessage, 1000))
                .thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<List<Recipe>> suggestRecipes(String systemContext,
                                                           String userRequest,
                                                           int count,
                                                           boolean inspireMode) {
        String prompt = inspireMode
                ? """
                  The user wants inspiring dinner ideas — happy to shop for missing ingredients.
                  Suggest the BEST possible meals regardless of what they currently have.
                  Return EXACTLY %d meals as a JSON array with fields:
                    "title", "description" (under 60 words), "components" (comma-separated),
                    "shopping" (comma-separated ingredients to buy not already in their pantry/fridge/freezer/spices)
                  Each must be a COMPLETE dinner — main + at least one side. JSON array only, no extra text.
                  User request: %s
                  """.formatted(count, userRequest)
                : """
                  The user wants dinner suggestions using ONLY ingredients they already have.
                  Do NOT suggest recipes needing ingredients not in their pantry, fridge, freezer, or spices.
                  Return EXACTLY %d meals as a JSON array with fields:
                    "title", "description" (under 60 words), "components" (comma-separated)
                  Each must be a COMPLETE dinner — main + at least one side. JSON array only, no extra text.
                  User request: %s
                  """.formatted(count, userRequest);

        return sendRequest(buildRequestBody(systemContext, prompt, 1000))
                .thenApply(r -> parseRecipeSuggestions(extractText(r), inspireMode));
    }

    @Override
    public CompletableFuture<String> fetchFullRecipe(String systemContext, String title, String description) {
        String prompt = """
                Give me the full recipe for this complete meal: %s
                Description: %s
                
                This is a COMPLETE dinner — include recipes for both the main dish AND all side dishes.
                
                Format your response as:
                ## [Main Dish Name]
                ### Ingredients
                (bulleted list)
                ### Instructions
                (numbered steps)
                
                ## [Side Dish Name]
                ### Ingredients
                (bulleted list)
                ### Instructions
                (numbered steps)
                
                ## Tips
                (timing tips for getting everything on the table together, and any variations)
                """.formatted(title, description);

        return sendRequest(buildRequestBody(systemContext, prompt, 2000))
                .thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<String> adjustRecipe(String systemContext, Recipe originalRecipe,
                                                   String feedbackNotes, String adjustmentRequest) {
        String prompt = """
                A user cooked this recipe and has feedback. Rewrite it incorporating the requested changes.
                
                Original recipe title: %s
                Original recipe:
                %s
                
                User's post-cook feedback: %s
                Specific adjustment requested: %s
                
                Rewrite the full recipe with those changes applied. Keep the same format.
                At the top, add a ## What Changed section briefly explaining the key modifications.
                """.formatted(originalRecipe.getTitle(), originalRecipe.getFullContent(),
                              feedbackNotes, adjustmentRequest);

        return sendRequest(buildRequestBody(systemContext, prompt, 2000))
                .thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<String> detectAdjustments(String systemContext, String feedbackNotes) {
        String prompt = """
                Based on this post-cook feedback, identify if there's a clear, specific adjustment.
                Feedback: %s
                If there IS a clear adjustment, respond with ONLY a short phrase (under 10 words).
                If positive or too vague, respond with exactly: NONE
                """.formatted(feedbackNotes);

        return sendRequest(buildRequestBody(systemContext, prompt, 30))
                .thenApply(r -> {
                    String text = extractText(r).strip();
                    return text.equalsIgnoreCase("NONE") ? "" : text;
                });
    }

    @Override
    public CompletableFuture<String> generateShoppingList(String systemContext, List<String> mealTitles) {
        String meals = String.join("\n", mealTitles.stream().map(t -> "- " + t).toList());
        String prompt = """
                I'm planning to cook these meals:
                %s
                
                Based on my pantry, fridge, freezer, and spices, generate a shopping list
                of ONLY ingredients I need to buy. Format rules:
                - Group by category with ## headings (Meat & Fish, Produce, Dairy, Dry Goods, Other)
                - Each item on its own line starting with "- "
                - Include quantities where relevant (e.g. "- 2 chicken breasts")
                - Do NOT put multiple items on one line separated by commas
                - Summary line at top: "X items to buy"
                - If I have everything, say "You have everything you need!"
                """.formatted(meals);
        return sendRequest(buildRequestBody(systemContext, prompt, 1500))
                .thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<Boolean> validateApiKey(String key) {
        String tempKey = this.apiKey;
        this.apiKey = key;
        return sendRequest(buildRequestBody("You are a helpful assistant.", "Say OK", 5))
                .thenApply(r -> { this.apiKey = tempKey; return r != null && !extractText(r).isBlank(); })
                .exceptionally(e -> { this.apiKey = tempKey; return false; });
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private ObjectNode buildRequestBody(String systemContext, String userMessage, int maxTokens) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", MODEL);
        body.put("max_tokens", maxTokens);
        ArrayNode messages = mapper.createArrayNode();
        ObjectNode sys = mapper.createObjectNode();
        sys.put("role", "system"); sys.put("content", systemContext);
        messages.add(sys);
        ObjectNode usr = mapper.createObjectNode();
        usr.put("role", "user"); usr.put("content", userMessage);
        messages.add(usr);
        body.set("messages", messages);
        return body;
    }

    private CompletableFuture<JsonNode> sendRequest(ObjectNode body) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(API_URL))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + apiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                        .timeout(Duration.ofSeconds(60))
                        .build();
                HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200) {
                    log.error("OpenAI API error {}: {}", res.statusCode(), res.body());
                    throw new RuntimeException("OpenAI API error " + res.statusCode() + ": " + res.body());
                }
                return mapper.readTree(res.body());
            } catch (Exception e) {
                log.error("Failed to call OpenAI API", e);
                throw new RuntimeException(e);
            }
        });
    }

    private String extractText(JsonNode response) {
        try {
            return response.path("choices").get(0).path("message").path("content").asText();
        } catch (Exception e) {
            log.error("Failed to extract text from OpenAI response", e);
            return "";
        }
    }

    private List<Recipe> parseRecipeSuggestions(String jsonText, boolean inspireMode) {
        List<Recipe> recipes = new ArrayList<>();
        try {
            String clean = jsonText.strip();
            if (clean.startsWith("```")) clean = clean.replaceAll("(?s)```[a-zA-Z]*\\n?", "").strip();
            JsonNode array = mapper.readTree(clean);
            for (JsonNode node : array) {
                String title      = node.path("title").asText("Untitled");
                String desc       = node.path("description").asText("");
                String components = node.path("components").asText("").strip();
                String shopping   = node.path("shopping").asText("").strip();
                Recipe recipe = new Recipe(title, desc);
                if (!components.isBlank()) recipe.setMealComponents(components);
                if (inspireMode && !shopping.isBlank()) recipe.setShoppingList(shopping);
                recipes.add(recipe);
            }
        } catch (Exception e) {
            log.error("Failed to parse recipe suggestions from: {}", jsonText, e);
        }
        return recipes;
    }
}
