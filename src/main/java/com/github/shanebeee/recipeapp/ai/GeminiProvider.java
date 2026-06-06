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
 * Google Gemini implementation of AIProvider.
 * Uses Gemini 2.5 Flash via the REST API — free tier available via Google AI Studio.
 * Get a free key at: https://aistudio.google.com/app/apikey
 */
public class GeminiProvider implements AIProvider {

    private static final Logger log = LoggerFactory.getLogger(GeminiProvider.class);
    private static final String MODEL    = "gemini-2.5-flash-lite";
    private static final String BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";

    // Token budgets — generous to avoid truncation
    private static final int TOKENS_CHAT        = 4096;
    private static final int TOKENS_SUGGESTIONS = 2048;  // 3 recipes × ~200 tokens each + breathing room
    private static final int TOKENS_RECIPE      = 8192;  // full recipe with instructions
    private static final int TOKENS_VALIDATE    = 32;

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private String apiKey;

    public GeminiProvider(String apiKey) {
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
        this.mapper = new ObjectMapper();
    }

    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    // -------------------------------------------------------------------------
    // AIProvider implementation
    // -------------------------------------------------------------------------

    @Override
    public CompletableFuture<String> chat(String systemContext, String userMessage) {
        return sendRequest(buildRequestBody(systemContext, userMessage, TOKENS_CHAT))
                .thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<List<Recipe>> suggestRecipes(String systemContext,
                                                           String userRequest,
                                                           int count,
                                                           boolean inspireMode) {
        String prompt = inspireMode ? buildInspirePrompt(count, userRequest)
                                    : buildPantryPrompt(count, userRequest);
        return sendRequest(buildRequestBody(systemContext, prompt, TOKENS_SUGGESTIONS))
                .thenApply(response -> parseRecipeSuggestions(extractText(response), inspireMode));
    }

    private String buildPantryPrompt(int count, String userRequest) {
        return """
                The user wants dinner suggestions using ONLY ingredients they already have.
                IMPORTANT: Do NOT suggest any recipe that requires ingredients not in their pantry,
                fridge, freezer, or spices. You may assume they have basic staples like water, oil,
                salt, pepper, and butter unless stated otherwise.
                Return EXACTLY %d meals as a JSON array. Each element must have exactly three fields:
                  "title": the name of the COMPLETE meal including sides
                  "description": 1-2 sentences describing the full meal (under 60 words)
                  "components": comma-separated meal components, e.g. "Main: X, Side: Y"
                Each suggestion must be a COMPLETE dinner — a main dish PLUS at least one side.
                Return ONLY the raw JSON array — no markdown, no explanation, no extra text.
                
                User request: %s
                """.formatted(count, userRequest);
    }

    private String buildInspirePrompt(int count, String userRequest) {
        return """
                The user wants inspiring dinner ideas — they're happy to shop for missing ingredients.
                Suggest the BEST possible meals for their request, regardless of what they currently have.
                Return EXACTLY %d meals as a JSON array. Each element must have exactly four fields:
                  "title": the name of the COMPLETE meal including sides
                  "description": 1-2 sentences describing the full meal (under 60 words)
                  "components": comma-separated meal components, e.g. "Main: X, Side: Y"
                  "shopping": a comma-separated list of ONLY the ingredients the user needs to buy
                              that aren't already in their pantry, fridge, freezer, or spices.
                              If they have everything, use an empty string.
                Each suggestion must be a COMPLETE dinner — a main dish PLUS at least one side.
                Return ONLY the raw JSON array — no markdown, no explanation, no extra text.
                
                User request: %s
                """.formatted(count, userRequest);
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

        return sendRequest(buildRequestBody(systemContext, prompt, TOKENS_RECIPE))
                .thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<String> adjustRecipe(String systemContext, Recipe originalRecipe,
                                                   String feedbackNotes, String adjustmentRequest) {
        String prompt = """
                A user cooked this recipe and has feedback. Please rewrite the recipe incorporating their requested changes.
                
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

        return sendRequest(buildRequestBody(systemContext, prompt, TOKENS_RECIPE))
                .thenApply(this::extractText);
    }

    @Override
    public CompletableFuture<String> detectAdjustments(String systemContext, String feedbackNotes) {
        String prompt = """
                Based on this post-cook feedback, identify if there's a clear, specific adjustment that could improve the recipe.
                Examples: "too spicy", "too salty", "chicken was dry", "wanted crispier coating", "too rich/heavy", "took too long".
                
                Feedback: %s
                
                If there IS a clear adjustment, respond with ONLY a short phrase describing it (under 10 words), like:
                "Reduce chilli heat" or "Fix dry chicken" or "Lighter sauce"
                
                If the feedback is generally positive or too vague to act on, respond with exactly: NONE
                
                Respond with nothing else.
                """.formatted(feedbackNotes);

        return sendRequest(buildRequestBody(systemContext, prompt, 64))
                .thenApply(response -> {
                    String text = extractText(response).strip();
                    return text.equalsIgnoreCase("NONE") ? "" : text;
                });
    }

    @Override
    public CompletableFuture<Boolean> validateApiKey(String key) {
        String tempKey = this.apiKey;
        this.apiKey = key;
        return sendRequest(buildRequestBody("You are a helpful assistant.", "Say OK", TOKENS_VALIDATE))
                .thenApply(response -> {
                    this.apiKey = tempKey;
                    return response != null && !extractText(response).isBlank();
                })
                .exceptionally(e -> { this.apiKey = tempKey; return false; });
    }

    // -------------------------------------------------------------------------
    // Request builder
    // -------------------------------------------------------------------------

    private ObjectNode buildRequestBody(String systemContext, String userMessage, int maxTokens) {
        ObjectNode body = mapper.createObjectNode();

        // System instruction
        ObjectNode systemInstruction = mapper.createObjectNode();
        ArrayNode sparts = mapper.createArrayNode();
        ObjectNode spart = mapper.createObjectNode();
        spart.put("text", systemContext);
        sparts.add(spart);
        systemInstruction.set("parts", sparts);
        body.set("system_instruction", systemInstruction);

        // User content
        ArrayNode contents = mapper.createArrayNode();
        ObjectNode userContent = mapper.createObjectNode();
        userContent.put("role", "user");
        ArrayNode parts = mapper.createArrayNode();
        ObjectNode part = mapper.createObjectNode();
        part.put("text", userMessage);
        parts.add(part);
        userContent.set("parts", parts);
        contents.add(userContent);
        body.set("contents", contents);

        // Generation config
        ObjectNode genConfig = mapper.createObjectNode();
        genConfig.put("maxOutputTokens", maxTokens);
        genConfig.put("temperature", 0.8);
        body.set("generationConfig", genConfig);

        return body;
    }

    // -------------------------------------------------------------------------
    // HTTP
    // -------------------------------------------------------------------------

    private CompletableFuture<JsonNode> sendRequest(ObjectNode body) {
        return sendWithRetry(body, 3);
    }

    /**
     * Retries on 503 (overloaded) with exponential backoff: 2s, 4s, 8s.
     * Other errors (404, 401, 429, etc.) fail immediately — no point retrying.
     */
    private CompletableFuture<JsonNode> sendWithRetry(ObjectNode body, int attemptsLeft) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String requestBody = mapper.writeValueAsString(body);
                String url = BASE_URL + "?key=" + apiKey;

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                        .timeout(Duration.ofSeconds(90))
                        .build();

                HttpResponse<String> response = httpClient.send(
                        request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 503 && attemptsLeft > 1) {
                    // Overloaded — throw a specific exception so the retry handler catches it
                    throw new RetryableException("503");
                }

                if (response.statusCode() != 200) {
                    log.error("Gemini API error {}: {}", response.statusCode(), response.body());
                    throw new RuntimeException(
                            "Gemini API error " + response.statusCode() + ": " + response.body());
                }

                return mapper.readTree(response.body());
            } catch (RetryableException e) {
                throw e;
            } catch (Exception e) {
                log.error("Failed to call Gemini API", e);
                throw new RuntimeException(e);
            }
        }).exceptionally(ex -> {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            if (cause instanceof RetryableException && attemptsLeft > 1) {
                int delay = (int) Math.pow(2, 4 - attemptsLeft); // 2s, 4s, 8s
                log.warn("Gemini 503 — retrying in {}s ({} attempts left)", delay, attemptsLeft - 1);
                try { Thread.sleep(delay * 1000L); } catch (InterruptedException ignored) {}
                // Block until the retry completes then return its result
                return sendWithRetry(body, attemptsLeft - 1).join();
            }
            // Non-retryable or out of attempts
            if (cause instanceof RuntimeException re) throw re;
            throw new RuntimeException(cause);
        });
    }

    /** Marker exception for retryable HTTP errors (503). */
    private static class RetryableException extends RuntimeException {
        RetryableException(String code) { super(code); }
    }

    // -------------------------------------------------------------------------
    // Response parsing
    // -------------------------------------------------------------------------

    private String extractText(JsonNode response) {
        try {
            return response
                    .path("candidates").get(0)
                    .path("content")
                    .path("parts").get(0)
                    .path("text").asText();
        } catch (Exception e) {
            log.error("Failed to extract text from Gemini response: {}", response);
            return "";
        }
    }

    private List<Recipe> parseRecipeSuggestions(String jsonText, boolean inspireMode) {
        List<Recipe> recipes = new ArrayList<>();
        try {
            String clean = jsonText.strip();
            if (clean.startsWith("```")) {
                clean = clean.replaceAll("(?s)```[a-zA-Z]*\\n?", "").strip();
            }
            clean = repairTruncatedArray(clean);
            JsonNode array = mapper.readTree(clean);
            for (JsonNode node : array) {
                String title      = node.path("title").asText("").strip();
                String desc       = node.path("description").asText("").strip();
                String components = node.path("components").asText("").strip();
                String shopping   = node.path("shopping").asText("").strip();
                if (!title.isBlank()) {
                    Recipe r = new Recipe(title, desc);
                    if (!components.isBlank()) r.setMealComponents(components);
                    if (inspireMode && !shopping.isBlank()) r.setShoppingList(shopping);
                    recipes.add(r);
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse Gemini recipe suggestions from: {}", jsonText, e);
        }
        return recipes;
    }

    /**
     * If the model truncated mid-array, extract only the complete JSON objects
     * and close the array so Jackson can parse what we have.
     *
     * Strategy: find all complete {...} objects in the string by tracking
     * brace depth, then wrap them in a new array.
     */
    private String repairTruncatedArray(String text) {
        List<String> objects = new ArrayList<>();
        int depth = 0;
        int start = -1;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                if (depth == 0) start = i;
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && start >= 0) {
                    objects.add(text.substring(start, i + 1));
                    start = -1;
                }
            }
        }

        if (objects.isEmpty()) return text; // return as-is and let the caller handle the error
        return "[" + String.join(",", objects) + "]";
    }
}
