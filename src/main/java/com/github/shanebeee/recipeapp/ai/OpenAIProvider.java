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
 * Uses Java's built-in HttpClient — no extra SDK needed.
 */
public class OpenAIProvider implements AIProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAIProvider.class);
    private static final String API_URL = "https://api.openai.com/v1/chat/completions";
    private static final String MODEL = "gpt-4o";

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private String apiKey;

    public OpenAIProvider(String apiKey) {
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();
        this.mapper = new ObjectMapper();
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    // -------------------------------------------------------------------------
    // AIProvider implementation
    // -------------------------------------------------------------------------

    @Override
    public CompletableFuture<String> chat(String systemContext, String userMessage) {
        ObjectNode body = buildRequestBody(systemContext, userMessage, 1000);
        return sendRequest(body).thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<List<Recipe>> suggestRecipes(String systemContext, String userRequest, int count) {
        String prompt = """
            The user wants complete dinner suggestions. Return EXACTLY %d meals as a JSON array.
            Each element must have exactly three fields:
              "title": the name of the COMPLETE meal (e.g. "Lemon Herb Chicken with Roasted Potatoes & Salad")
              "description": 1-2 sentences describing the full meal including main AND sides (string, under 60 words)
              "components": comma-separated meal components, e.g. "Main: Chicken breast, Side: Roasted potatoes, Side: Green salad"
            Each suggestion must be a COMPLETE dinner — a main dish PLUS at least one side dish.
            Return ONLY the JSON array, no markdown, no extra text.
            
            User request: %s
            """.formatted(count, userRequest);

        ObjectNode body = buildRequestBody(systemContext, prompt, 1000);

        return sendRequest(body).thenApply(response -> {
            String text = extractText(response);
            return parseRecipeSuggestions(text);
        });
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

        ObjectNode body = buildRequestBody(systemContext, prompt, 2000);
        return sendRequest(body).thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<String> adjustRecipe(String systemContext, Recipe originalRecipe,
                                                   String feedbackNotes, String adjustmentRequest) {
        String prompt = """
                A user cooked this recipe and has feedback. Rewrite it incorporating the requested changes.
                
                Original recipe title: %s
                
                Original recipe:
                %s
                
                User's post-cook feedback:
                %s
                
                Specific adjustment requested: %s
                
                Rewrite the full recipe with those changes applied. Keep the same ## Ingredients / ## Instructions / ## Tips format.
                At the top, add a ## What Changed section briefly explaining the key modifications made.
                """.formatted(
                        originalRecipe.getTitle(),
                        originalRecipe.getFullContent(),
                        feedbackNotes,
                        adjustmentRequest);

        return sendRequest(buildRequestBody(systemContext, prompt, 2000)).thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<String> detectAdjustments(String systemContext, String feedbackNotes) {
        String prompt = """
                Based on this post-cook feedback, identify if there's a clear, specific adjustment that could improve the recipe.
                
                Feedback: %s
                
                If there IS a clear adjustment, respond with ONLY a short phrase (under 10 words), like:
                "Reduce chilli heat" or "Fix dry chicken" or "Lighter sauce"
                
                If the feedback is positive or too vague to act on, respond with exactly: NONE
                
                Respond with nothing else.
                """.formatted(feedbackNotes);

        return sendRequest(buildRequestBody(systemContext, prompt, 30))
                .thenApply(response -> {
                    String text = extractText(response).strip();
                    return text.equalsIgnoreCase("NONE") ? "" : text;
                });
    }

    @Override
    public CompletableFuture<Boolean> validateApiKey(String key) {
        // Send a minimal request to verify the key
        String tempKey = this.apiKey;
        this.apiKey = key;
        ObjectNode body = buildRequestBody("You are a helpful assistant.", "Say OK", 5);
        return sendRequest(body)
            .thenApply(response -> {
                this.apiKey = tempKey;
                return response != null && !extractText(response).isBlank();
            })
            .exceptionally(e -> {
                this.apiKey = tempKey;
                return false;
            });
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private ObjectNode buildRequestBody(String systemContext, String userMessage, int maxTokens) {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", MODEL);
        body.put("max_tokens", maxTokens);

        ArrayNode messages = mapper.createArrayNode();

        ObjectNode systemMsg = mapper.createObjectNode();
        systemMsg.put("role", "system");
        systemMsg.put("content", systemContext);
        messages.add(systemMsg);

        ObjectNode userMsg = mapper.createObjectNode();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);
        messages.add(userMsg);

        body.set("messages", messages);
        return body;
    }

    private CompletableFuture<JsonNode> sendRequest(ObjectNode body) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String requestBody = mapper.writeValueAsString(body);

                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .timeout(Duration.ofSeconds(60))
                    .build();

                HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    log.error("OpenAI API error {}: {}", response.statusCode(), response.body());
                    throw new RuntimeException("OpenAI API error " + response.statusCode() + ": " + response.body());
                }

                return mapper.readTree(response.body());
            } catch (Exception e) {
                log.error("Failed to call OpenAI API", e);
                throw new RuntimeException(e);
            }
        });
    }

    private String extractText(JsonNode response) {
        try {
            return response
                .path("choices")
                .get(0)
                .path("message")
                .path("content")
                .asText();
        } catch (Exception e) {
            log.error("Failed to extract text from response", e);
            return "";
        }
    }

    private List<Recipe> parseRecipeSuggestions(String jsonText) {
        List<Recipe> recipes = new ArrayList<>();
        try {
            // Strip any markdown code fences if present
            String clean = jsonText.strip();
            if (clean.startsWith("```")) {
                clean = clean.replaceAll("```json|```", "").strip();
            }

            JsonNode array = mapper.readTree(clean);
            for (JsonNode node : array) {
                String title      = node.path("title").asText("Untitled");
                String desc       = node.path("description").asText("");
                String components = node.path("components").asText("").strip();
                Recipe recipe = new Recipe(title, desc);
                if (!components.isBlank()) recipe.setMealComponents(components);
                recipes.add(recipe);
            }
        } catch (Exception e) {
            log.error("Failed to parse recipe suggestions from: {}", jsonText, e);
        }
        return recipes;
    }

}
