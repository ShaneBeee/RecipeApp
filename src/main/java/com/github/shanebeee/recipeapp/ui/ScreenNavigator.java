package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.model.Recipe;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

import java.util.Objects;

public class ScreenNavigator {

    private final Stage stage;
    private final Scene scene;

    private static final String CSS = Objects.requireNonNull(
            ScreenNavigator.class.getResource(
                    "/com/github/shanebeee/recipeapp/styles.css")
    ).toExternalForm();

    public ScreenNavigator(Stage stage) {
        this.stage = stage;
        stage.setTitle("RecipeApp");
        stage.setMinWidth(900);
        stage.setMinHeight(650);
        stage.setWidth(1100);
        stage.setHeight(750);

        scene = new Scene(new Region(), 1100, 750);
        scene.getStylesheets().add(CSS);
        scene.setFill(javafx.scene.paint.Color.web("#1c1410"));
        stage.setScene(scene);
    }

    public void showApiKeySetup()                  { scene.setRoot(new ApiKeyScreen(this).getRoot()); }
    public void showOnboarding()                   { scene.setRoot(new OnboardingScreen(this).getRoot()); }
    public void showMain()                         { scene.setRoot(new MainScreen(this).getRoot()); }
    public void showRecipeSuggestions(String req, boolean inspireMode, java.util.List<String> sessionExtras) {
        scene.setRoot(new RecipeSuggestScreen(this, req, inspireMode, sessionExtras).getRoot());
    }
    public void showRecipeDetail(Recipe r)         { scene.setRoot(new RecipeDetailScreen(this, r).getRoot()); }
    public void showRecipeRating(Recipe r)         { scene.setRoot(new RecipeRatingScreen(this, r).getRoot()); }
    public void showSettings()                     { scene.setRoot(new SettingsScreen(this).getRoot()); }
    public void showHistory()                      { scene.setRoot(new HistoryScreen(this).getRoot()); }
    public void showCookingChat()                  { scene.setRoot(new CookingChatScreen(this).getRoot()); }
    public void showMealPlanner()                  { scene.setRoot(new MealPlannerScreen(this).getRoot()); }

    public Stage getStage() { return stage; }
    public Scene getScene() { return scene; }
}
