package com.github.shanebeee.recipeapp;

import com.github.shanebeee.recipeapp.ai.AIProvider;
import com.github.shanebeee.recipeapp.ai.AIProviderType;
import com.github.shanebeee.recipeapp.ai.GeminiProvider;
import com.github.shanebeee.recipeapp.ai.OpenAIProvider;
import com.github.shanebeee.recipeapp.model.MealPlan;
import com.github.shanebeee.recipeapp.model.Pantry;
import com.github.shanebeee.recipeapp.model.RecipeCache;
import com.github.shanebeee.recipeapp.model.UserProfile;
import com.github.shanebeee.recipeapp.storage.JsonStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Application-wide state and services. Singleton accessed via AppContext.get().
 */
public class AppContext {

    private static final Logger log = LoggerFactory.getLogger(AppContext.class);
    private static AppContext instance;

    private final JsonStorage storage;
    private AIProvider aiProvider;
    private UserProfile userProfile;
    private RecipeCache recipeCache;
    private MealPlan mealPlan;

    private AppContext() {
        storage = new JsonStorage();
        userProfile = storage.loadProfile();
        recipeCache = storage.loadRecipeCache();
        mealPlan    = storage.loadMealPlan();
        aiProvider  = buildProvider(storage.loadProviderType(), storage.loadApiKey());

        // Migrate any comma-separated strings saved by old text-area fields
        migrateCommaSeparatedLists();
    }

    public static AppContext get() {
        if (instance == null) instance = new AppContext();
        return instance;
    }

    public static void reset() {
        instance = null;
    }

    // -------------------------------------------------------------------------
    // Data migration
    // -------------------------------------------------------------------------

    /**
     * One-time migration: splits any list entries that contain commas into
     * separate items. This fixes data saved by the old TextArea-based settings
     * where the whole comma-separated string was stored as a single entry.
     * Saves the profile if any changes were made.
     */
    private void migrateCommaSeparatedLists() {
        boolean changed = false;
        Pantry pantry = userProfile.getPantry();

        changed |= migrateList(userProfile.getDietaryRestrictions(), userProfile::setDietaryRestrictions);
        changed |= migrateList(userProfile.getAllergies(),            userProfile::setAllergies);
        changed |= migrateList(userProfile.getLikedFoods(),          userProfile::setLikedFoods);
        changed |= migrateList(userProfile.getDislikedFoods(),       userProfile::setDislikedFoods);
        changed |= migrateList(userProfile.getCuisinePreferences(),  userProfile::setCuisinePreferences);
        changed |= migrateList(userProfile.getAppliances(),          userProfile::setAppliances);
        changed |= migrateList(pantry.getPantryItems(),              pantry::setPantryItems);
        changed |= migrateList(pantry.getSpices(),                   pantry::setSpices);
        changed |= migrateList(pantry.getFridgeItems(),              pantry::setFridgeItems);
        changed |= migrateList(pantry.getFreezerItems(),             pantry::setFreezerItems);

        if (changed) {
            log.info("Migrated comma-separated list entries in profile — saving cleaned data");
            storage.saveProfile(userProfile);
        }
    }

    /**
     * Checks a list for any entries that contain commas and splits them.
     * Returns true if the list was modified.
     */
    private boolean migrateList(List<String> list, java.util.function.Consumer<List<String>> setter) {
        if (list == null || list.isEmpty()) return false;

        boolean needsMigration = list.stream().anyMatch(s -> s != null && s.contains(","));
        if (!needsMigration) return false;

        List<String> cleaned = list.stream()
                .filter(s -> s != null && !s.isBlank())
                .flatMap(s -> Arrays.stream(s.split(",")))
                .map(String::strip)
                .filter(s -> !s.isBlank())
                .distinct()
                .collect(Collectors.toList());

        setter.accept(cleaned);
        return true;
    }

    // -------------------------------------------------------------------------
    // Provider management
    // -------------------------------------------------------------------------

    public void configureProvider(AIProviderType type, String key) {
        storage.saveProviderType(type);
        storage.saveApiKey(key);
        aiProvider = buildProvider(type, key);
    }

    private static AIProvider buildProvider(AIProviderType type, String key) {
        String safeKey = key == null ? "" : key;
        if (type == AIProviderType.GEMINI) return new GeminiProvider(safeKey);
        return new OpenAIProvider(safeKey);
    }

    public AIProviderType getProviderType() {
        AIProviderType t = storage.loadProviderType();
        return t != null ? t : AIProviderType.OPENAI;
    }

    // -------------------------------------------------------------------------
    // Save helpers
    // -------------------------------------------------------------------------

    public void saveMealPlan() { storage.saveMealPlan(mealPlan); }

    public void saveProfile() {
        storage.saveProfile(userProfile);
    }

    public void saveRecipeCache() {
        storage.saveRecipeCache(recipeCache);
    }

    // -------------------------------------------------------------------------
    // Accessors
    // -------------------------------------------------------------------------

    public JsonStorage getStorage()      { return storage; }
    public AIProvider  getAi()           { return aiProvider; }
    public UserProfile getProfile()      { return userProfile; }
    public RecipeCache getRecipeCache()  { return recipeCache; }
    public MealPlan    getMealPlan()     { return mealPlan; }

    public boolean isSetupComplete() {
        return storage.isProviderConfigured() && userProfile.isOnboardingComplete();
    }
}
