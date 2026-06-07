package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.Recipe;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

public class RecipeSuggestScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private final String userRequest;
    private final boolean inspireMode;
    private final List<String> sessionExtras;
    private final List<Recipe> suggestions = new ArrayList<>();

    public RecipeSuggestScreen(ScreenNavigator navigator, String userRequest,
                                boolean inspireMode, List<String> sessionExtras) {
        this.navigator     = navigator;
        this.userRequest   = userRequest;
        this.inspireMode   = inspireMode;
        this.sessionExtras = sessionExtras != null ? sessionExtras : List.of();
    }

    @Override
    public Parent getRoot() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("screen-root");
        applyStyles(root);
        root.setTop(buildTopBar());
        root.setCenter(buildLoadingState());
        fetchSuggestions(root);
        return root;
    }

    private HBox buildTopBar() {
        Button backBtn = new Button("← Back");
        backBtn.getStyleClass().add("button");
        backBtn.setOnAction(e -> navigator.showMain());

        Label title = new Label("Recipe Suggestions");
        title.getStyleClass().add("label-heading");

        // Mode badge
        Label modeBadge = new Label(inspireMode ? "✦ Inspire Me" : "✦ Use What I Have");
        modeBadge.setStyle(
                "-fx-background-color: derive(" + C_ACCENT + ", " + (inspireMode ? "-30%" : "-50%") + ");" +
                "-fx-text-fill: " + C_ACCENT + ";" +
                "-fx-border-color: " + C_ACCENT + ";" +
                "-fx-border-radius: 20; -fx-background-radius: 20;" +
                "-fx-border-width: 1; -fx-padding: 4 12 4 12; -fx-font-size: 11px;"
        );

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(16, backBtn, title, spacer, modeBadge);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(16, 32, 16, 32));
        bar.setStyle(TOP_BAR_STYLE);
        return bar;
    }

    private VBox buildLoadingState() {
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(48, 48);
        Label msg = new Label(inspireMode
                ? "Finding inspiring recipes for you…"
                : "Finding recipes from your pantry…");
        msg.getStyleClass().add("label-subheading");
        Label sub = new Label("\"" + truncate(userRequest, 80) + "\"");
        sub.getStyleClass().add("label-muted");
        sub.setWrapText(true);
        sub.setMaxWidth(400);
        VBox box = new VBox(16, spinner, msg, sub);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    /**
     * Builds the system context, appending any session-only extras to the pantry
     * without modifying the saved profile.
     */
    private String buildSystemContext() {
        String base = AppContext.get().getProfile().toAiSystemContext();
        if (sessionExtras.isEmpty()) return base;
        return base + "\n\nTONIGHT'S EXTRAS (available just for tonight, not in the regular pantry): "
                + String.join(", ", sessionExtras)
                + "\nPlease use these in your suggestions where appropriate.";
    }

    private void fetchSuggestions(BorderPane root) {
        String systemCtx = buildSystemContext();
        AppContext.get().getAi()
                .suggestRecipes(systemCtx, userRequest, 3, inspireMode)
                .thenAcceptAsync(recipes -> Platform.runLater(() -> {
                    suggestions.addAll(recipes);
                    root.setCenter(buildSuggestionsGrid());
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> root.setCenter(buildErrorState(ex.getMessage())));
                    return null;
                });
    }

    private ScrollPane buildSuggestionsGrid() {
        Label heading = new Label(inspireMode
                ? "Here are 3 ideas — check the shopping list for what you need:"
                : "Here are 3 dinners from your pantry:");
        heading.getStyleClass().add("label-heading");
        heading.setWrapText(true);

        Label requestLabel = new Label("Based on: \"" + truncate(userRequest, 100) + "\"");
        requestLabel.getStyleClass().add("label-muted");

        HBox cards = new HBox(24);
        cards.setAlignment(Pos.TOP_CENTER);
        cards.setPadding(new Insets(16, 0, 16, 0));
        for (Recipe recipe : suggestions) cards.getChildren().add(buildRecipeCard(recipe));

        Button suggestMoreBtn = new Button("Suggest 3 More");
        suggestMoreBtn.setGraphic(emojiLabel("🔄", 13));
        suggestMoreBtn.getStyleClass().add("button");
        suggestMoreBtn.setOnAction(e -> navigator.showRecipeSuggestions(userRequest, inspireMode, sessionExtras));

        VBox content = new VBox(16, heading, requestLabel, cards, suggestMoreBtn);
        content.setAlignment(Pos.TOP_CENTER);
        content.setPadding(new Insets(32, 48, 32, 48));

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("scroll-pane");
        return sp;
    }

    private VBox buildRecipeCard(Recipe recipe) {
        VBox card = new VBox(10);
        card.getStyleClass().add("recipe-card");

        Label title = new Label(recipe.getTitle());
        title.getStyleClass().add("recipe-title");
        title.setWrapText(true);

        Label desc = new Label(recipe.getDescription());
        desc.getStyleClass().add("recipe-desc");
        desc.setWrapText(true);

        // Meal components
        VBox componentsBox = new VBox(3);
        if (recipe.getMealComponents() != null && !recipe.getMealComponents().isBlank()) {
            for (String component : recipe.getMealComponents().split(",")) {
                String c = component.strip();
                if (!c.isBlank()) {
                    Label lbl = new Label("▸ " + c);
                    lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + C_ACCENT + ";");
                    componentsBox.getChildren().add(lbl);
                }
            }
        }

        // Shopping list (inspire mode only)
        VBox shoppingBox = new VBox(4);
        if (inspireMode && recipe.hasShoppingList()) {
            Label shopHeader = new Label("🛒  Shopping needed:");
            shopHeader.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

            VBox shopItems = new VBox(2);
            for (String item : recipe.getShoppingList().split(",")) {
                String s = item.strip();
                if (!s.isBlank()) {
                    Label lbl = new Label("• " + s);
                    lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + C_MUTED + ";");
                    shopItems.getChildren().add(lbl);
                }
            }

            shoppingBox.setStyle(
                    "-fx-background-color: derive(" + C_SURFACE2 + ", 5%);" +
                    "-fx-border-color: " + C_BORDER + ";" +
                    "-fx-border-radius: 6; -fx-background-radius: 6;" +
                    "-fx-border-width: 1; -fx-padding: 8 10 8 10;"
            );
            shoppingBox.getChildren().addAll(shopHeader, shopItems);
        } else if (inspireMode) {
            Label allGood = new Label("✓  You have everything!");
            allGood.setStyle("-fx-font-size: 11px; -fx-text-fill: " + C_GREEN + ";");
            shoppingBox.getChildren().add(allGood);
        }

        Button thumbUp = new Button();
        thumbUp.setGraphic(emojiLabel("👍", 20));
        thumbUp.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-cursor: hand; -fx-padding: 4;");
        Button thumbDown = new Button();
        thumbDown.setGraphic(emojiLabel("👎", 20));
        thumbDown.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-cursor: hand; -fx-padding: 4;");
        Label thumbLabel = new Label("");
        thumbLabel.getStyleClass().add("label-muted");

        thumbUp.setOnAction(e -> {
            recipe.setThumbsUp(true);
            AppContext.get().getRecipeCache().addRecipe(recipe);
            AppContext.get().saveRecipeCache();
            thumbLabel.setText("Saved!");
            thumbLabel.setStyle("-fx-text-fill: " + C_GREEN + ";");
            thumbUp.setDisable(true); thumbDown.setDisable(true);
        });
        thumbDown.setOnAction(e -> {
            recipe.setThumbsUp(false);
            thumbLabel.setText("Noted.");
            thumbLabel.setStyle("-fx-text-fill: " + C_MUTED + ";");
            thumbUp.setDisable(true); thumbDown.setDisable(true);
        });

        HBox thumbRow = new HBox(6, thumbUp, thumbDown, thumbLabel);
        thumbRow.setAlignment(Pos.CENTER_LEFT);

        Button viewBtn = new Button("View Full Recipe  →");
        viewBtn.getStyleClass().addAll("button", "button-primary");
        viewBtn.setMaxWidth(Double.MAX_VALUE);
        viewBtn.setOnAction(e -> {
            recipe.setThumbsUp(true);
            AppContext.get().getRecipeCache().addRecipe(recipe);
            AppContext.get().saveRecipeCache();
            navigator.showRecipeDetail(recipe);
        });

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        card.getChildren().addAll(title, desc, componentsBox);
        if (!shoppingBox.getChildren().isEmpty()) card.getChildren().add(shoppingBox);
        card.getChildren().addAll(spacer, thumbRow, viewBtn);
        return card;
    }

    private VBox buildErrorState(String message) {
        String friendly;
        if (message.contains("503") || message.contains("UNAVAILABLE") || message.contains("high demand"))
            friendly = "The AI is experiencing high demand right now. Please wait a moment and try again.";
        else if (message.contains("401") || message.contains("403") || message.contains("API_KEY"))
            friendly = "API key error — please check your key in Settings.";
        else if (message.contains("429") || message.contains("RESOURCE_EXHAUSTED"))
            friendly = "Rate limit reached. Please wait a minute before trying again.";
        else if (message.contains("timed out") || message.contains("timeout"))
            friendly = "The request timed out. Please check your internet connection and try again.";
        else
            friendly = "Something went wrong connecting to the AI. Please try again.";

        Label icon = emojiLabel("⚠️", 36);
        Label msg = new Label(friendly);
        msg.getStyleClass().add("label-subheading");
        msg.setWrapText(true);
        msg.setMaxWidth(480);
        msg.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        msg.setAlignment(Pos.CENTER);
        Button retryBtn = new Button("Try Again");
        retryBtn.getStyleClass().addAll("button", "button-primary");
        retryBtn.setOnAction(e -> navigator.showRecipeSuggestions(userRequest, inspireMode, sessionExtras));
        VBox box = new VBox(12, icon, msg, retryBtn);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
