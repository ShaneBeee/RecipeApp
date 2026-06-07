package com.github.shanebeee.recipeapp.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.github.shanebeee.recipeapp.ai.AIProviderType;
import com.github.shanebeee.recipeapp.model.MealPlan;
import com.github.shanebeee.recipeapp.model.RecipeCache;
import com.github.shanebeee.recipeapp.model.UserProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Handles all persistence to local JSON files.
 * <p>
 * Data location: ~/RecipeApp/
 * profile.json   — UserProfile
 * recipes.json   — RecipeCache
 * <p>
 * API key and provider choice are stored via Java Preferences (OS-managed).
 * On macOS the backing plist is logged at startup so you always know where it lives.
 */
public class JsonStorage {

    private static final Logger log = LoggerFactory.getLogger(JsonStorage.class);

    private static final String PREF_API_KEY = "api_key";
    private static final String PREF_PROVIDER = "ai_provider";
    private static final String APP_DIR_NAME = "RecipeApp";

    private final Path appDir;
    private final Path profilePath;
    private final Path recipesPath;
    private final Path mealPlanPath;
    private final ObjectMapper mapper;
    private final Preferences prefs;

    public JsonStorage() {
        appDir = Path.of(System.getProperty("user.home"), APP_DIR_NAME);
        profilePath  = appDir.resolve("profile.json");
        recipesPath  = appDir.resolve("recipes.json");
        mealPlanPath = appDir.resolve("mealplan.json");
        prefs = Preferences.userNodeForPackage(JsonStorage.class);

        mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(SerializationFeature.INDENT_OUTPUT)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        ensureAppDir();

        // Log data locations on startup — useful for knowing where to clear during testing
        log.info("App data dir : {}", appDir.toAbsolutePath());
        log.info("Prefs node   : {}", prefs.absolutePath());
    }

    // -------------------------------------------------------------------------
    // UserProfile
    // -------------------------------------------------------------------------

    public UserProfile loadProfile() {
        if (!Files.exists(profilePath)) return new UserProfile();
        try {
            return mapper.readValue(profilePath.toFile(), UserProfile.class);
        } catch (IOException e) {
            log.error("Failed to load profile, returning fresh one", e);
            return new UserProfile();
        }
    }

    public void saveProfile(UserProfile profile) {
        try {
            mapper.writeValue(profilePath.toFile(), profile);
        } catch (IOException e) {
            log.error("Failed to save profile", e);
        }
    }

    // -------------------------------------------------------------------------
    // RecipeCache
    // -------------------------------------------------------------------------

    public RecipeCache loadRecipeCache() {
        if (!Files.exists(recipesPath)) return new RecipeCache();
        try {
            return mapper.readValue(recipesPath.toFile(), RecipeCache.class);
        } catch (IOException e) {
            log.error("Failed to load recipe cache, returning empty cache", e);
            return new RecipeCache();
        }
    }

    public void saveRecipeCache(RecipeCache cache) {
        try {
            mapper.writeValue(recipesPath.toFile(), cache);
        } catch (IOException e) {
            log.error("Failed to save recipe cache", e);
        }
    }

    // -------------------------------------------------------------------------
    // MealPlan
    // -------------------------------------------------------------------------

    public MealPlan loadMealPlan() {
        if (!Files.exists(mealPlanPath)) return new MealPlan();
        try {
            return mapper.readValue(mealPlanPath.toFile(), MealPlan.class);
        } catch (IOException e) {
            log.error("Failed to load meal plan, returning empty plan", e);
            return new MealPlan();
        }
    }

    public void saveMealPlan(MealPlan plan) {
        try {
            mapper.writeValue(mealPlanPath.toFile(), plan);
        } catch (IOException e) {
            log.error("Failed to save meal plan", e);
        }
    }

    // -------------------------------------------------------------------------
    // API Key + Provider (Java Preferences)
    // -------------------------------------------------------------------------

    public String loadApiKey() {
        return prefs.get(PREF_API_KEY, "");
    }

    public void saveApiKey(String apiKey) {
        prefs.put(PREF_API_KEY, apiKey);
    }

    public AIProviderType loadProviderType() {
        String stored = prefs.get(PREF_PROVIDER, null);
        if (stored == null) return null;
        try {
            return AIProviderType.valueOf(stored);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void saveProviderType(AIProviderType type) {
        prefs.put(PREF_PROVIDER, type.name());
    }

    public boolean hasApiKey() {
        String key = loadApiKey();
        return key != null && !key.isBlank();
    }

    public boolean isProviderConfigured() {
        return hasApiKey() && loadProviderType() != null;
    }

    // -------------------------------------------------------------------------
    // Full reset — wipes everything (JSON files + Preferences)
    // -------------------------------------------------------------------------

    /**
     * Deletes profile.json, recipes.json, and clears the Preferences node.
     * The app data directory itself is left in place.
     * After calling this, restart the app to go back to the setup screen.
     */
    public void resetAll() {
        // Delete JSON files
        tryDelete(profilePath);
        tryDelete(recipesPath);
        tryDelete(mealPlanPath);

        // Clear Preferences node
        try {
            prefs.clear();
            prefs.flush();
            log.info("Preferences cleared at node: {}", prefs.absolutePath());
        } catch (BackingStoreException e) {
            log.error("Failed to clear preferences", e);
        }

        log.info("App data reset complete.");
    }

    private void tryDelete(Path path) {
        try {
            if (Files.deleteIfExists(path)) {
                log.info("Deleted: {}", path);
            }
        } catch (IOException e) {
            log.error("Failed to delete {}", path, e);
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void ensureAppDir() {
        try {
            Files.createDirectories(appDir);
        } catch (IOException e) {
            log.error("Failed to create app data directory at {}", appDir, e);
        }
    }

    public Path getAppDir() {
        return appDir;
    }

}
