package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.MealPlan;
import com.github.shanebeee.recipeapp.model.Recipe;
import com.github.shanebeee.recipeapp.model.RecipeCache;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Weekly meal planner screen.
 *
 * - 7 day slots (Mon–Sun), each can hold a planned recipe
 * - Pick from recipe history or get an AI suggestion for any day
 * - Generate a combined shopping list for the whole week
 * - Plan persists to mealplan.json between sessions
 */
public class MealPlannerScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private final MealPlan mealPlan;
    private final RecipeCache cache;

    // Shopping list panel (shown/hidden)
    private VBox shoppingPanel;
    private boolean shoppingVisible = false;

    public MealPlannerScreen(ScreenNavigator navigator) {
        this.navigator = navigator;
        this.mealPlan  = AppContext.get().getMealPlan();
        this.cache     = AppContext.get().getRecipeCache();
    }

    @Override
    public Parent getRoot() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("screen-root");
        applyStyles(root);
        root.setLeft(new MainScreen(navigator, MainScreen.Tab.PLANNER).buildSidebarPublic());
        root.setCenter(buildContent());
        return root;
    }

    // -------------------------------------------------------------------------
    // Main content
    // -------------------------------------------------------------------------

    private BorderPane buildContent() {
        BorderPane panel = new BorderPane();

        // Header
        Label title = new Label("Meal Planner");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

        Label sub = new Label("Plan your week's dinners and generate a shopping list for what you need.");
        sub.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");
        sub.setWrapText(true);

        // Planned count badge
        Label countBadge = buildCountBadge();

        Button clearBtn = new Button("Clear Week");
        clearBtn.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: " + C_MUTED + ";" +
                "-fx-border-color: " + C_BORDER + "; -fx-border-radius: 6; -fx-background-radius: 6;" +
                "-fx-border-width: 1; -fx-padding: 6 14 6 14; -fx-font-size: 12px; -fx-cursor: hand;"
        );
        clearBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Clear Week");
            confirm.setHeaderText("Clear all planned meals?");
            confirm.setContentText("This will remove all meals from your current week plan.");
            confirm.showAndWait().ifPresent(r -> {
                if (r == ButtonType.OK) {
                    mealPlan.clearAll();
                    AppContext.get().saveMealPlan();
                    // Rebuild the whole screen to refresh all day cards
                    navigator.showMealPlanner();
                }
            });
        });

        Button shoppingBtn = new Button("Generate Shopping List");
        shoppingBtn.setGraphic(emojiLabel("🛒", 14));
        shoppingBtn.getStyleClass().addAll("button", "button-primary");
        shoppingBtn.setDisable(mealPlan.isEmpty());
        shoppingBtn.setOnAction(e -> generateShoppingList(panel));

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox headerRight = new HBox(10, countBadge, clearBtn, shoppingBtn);
        headerRight.setAlignment(Pos.CENTER_RIGHT);

        VBox titleGroup = new VBox(2, title, sub);
        HBox headerBar = new HBox(16, titleGroup, spacer, headerRight);
        headerBar.setAlignment(Pos.CENTER_LEFT);
        headerBar.setPadding(new Insets(16, 32, 16, 32));
        headerBar.setStyle(TOP_BAR_STYLE);
        panel.setTop(headerBar);

        // Day grid
        VBox dayGrid = buildDayGrid();
        ScrollPane scroll = new ScrollPane(dayGrid);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        panel.setCenter(scroll);

        // Shopping list panel (initially hidden)
        shoppingPanel = new VBox(0);
        shoppingPanel.setVisible(false);
        shoppingPanel.setManaged(false);
        shoppingPanel.setMaxWidth(320);
        shoppingPanel.setStyle(
                "-fx-background-color: " + C_SURFACE + ";" +
                "-fx-border-color: " + C_BORDER + ";" +
                "-fx-border-width: 0 0 0 1;"
        );
        panel.setRight(shoppingPanel);

        return panel;
    }

    private Label buildCountBadge() {
        int count = mealPlan.plannedCount();
        String text = count == 0 ? "No meals planned"
                : count + " of 7 meal" + (count == 1 ? "" : "s") + " planned";
        Label badge = new Label(text);
        badge.setStyle(
                "-fx-background-color: derive(" + C_ACCENT + ", -55%);" +
                "-fx-text-fill: " + C_ACCENT + ";" +
                "-fx-border-color: derive(" + C_ACCENT + ", -30%);" +
                "-fx-border-radius: 20; -fx-background-radius: 20;" +
                "-fx-border-width: 1; -fx-padding: 4 12 4 12; -fx-font-size: 11px;"
        );
        return badge;
    }

    // -------------------------------------------------------------------------
    // Day grid
    // -------------------------------------------------------------------------

    private VBox buildDayGrid() {
        VBox grid = new VBox(12);
        grid.setPadding(new Insets(24, 32, 32, 32));

        for (String day : MealPlan.getDays()) {
            grid.getChildren().add(buildDayCard(day));
        }
        return grid;
    }

    private HBox buildDayCard(String day) {
        // Day label
        Label dayLbl = new Label(day);
        dayLbl.setStyle(
                "-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";" +
                "-fx-min-width: 90px;"
        );

        String recipeId = mealPlan.getRecipeId(day);
        Optional<Recipe> planned = recipeId != null
                ? cache.findById(recipeId)
                : Optional.empty();

        HBox card = new HBox(16);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(14, 20, 14, 20));

        if (planned.isPresent()) {
            Recipe r = planned.get();

            Label mealTitle = new Label(r.getTitle());
            mealTitle.setStyle("-fx-font-size: 14px; -fx-text-fill: " + C_TEXT + "; -fx-font-weight: bold;");
            mealTitle.setWrapText(true);
            mealTitle.setMaxWidth(400);

            Label mealDesc = new Label(r.getDescription() != null ? r.getDescription() : "");
            mealDesc.setStyle("-fx-font-size: 12px; -fx-text-fill: " + C_MUTED + "; -fx-font-style: italic;");
            mealDesc.setWrapText(true);
            mealDesc.setMaxWidth(400);

            VBox mealInfo = new VBox(3, mealTitle, mealDesc);
            HBox.setHgrow(mealInfo, Priority.ALWAYS);

            Button viewBtn = new Button("View");
            viewBtn.getStyleClass().add("button");
            viewBtn.setOnAction(e -> navigator.showRecipeDetail(r));

            Button changeBtn = new Button("Change");
            changeBtn.getStyleClass().add("button");
            changeBtn.setOnAction(e -> showPickerFor(day, card));

            Button removeBtn = new Button("✕");
            removeBtn.setStyle(
                    "-fx-background-color: transparent; -fx-border-color: transparent;" +
                    "-fx-text-fill: " + C_MUTED + "; -fx-cursor: hand; -fx-font-size: 13px; -fx-padding: 4 8 4 8;"
            );
            removeBtn.setOnMouseEntered(e -> removeBtn.setStyle(
                    "-fx-background-color: transparent; -fx-border-color: transparent;" +
                    "-fx-text-fill: " + C_DANGER + "; -fx-cursor: hand; -fx-font-size: 13px; -fx-padding: 4 8 4 8;"
            ));
            removeBtn.setOnMouseExited(e -> removeBtn.setStyle(
                    "-fx-background-color: transparent; -fx-border-color: transparent;" +
                    "-fx-text-fill: " + C_MUTED + "; -fx-cursor: hand; -fx-font-size: 13px; -fx-padding: 4 8 4 8;"
            ));
            removeBtn.setOnAction(e -> {
                mealPlan.clearDay(day);
                AppContext.get().saveMealPlan();
                navigator.showMealPlanner();
            });

            card.getChildren().addAll(dayLbl, mealInfo, viewBtn, changeBtn, removeBtn);

        } else {
            // Empty slot
            Label emptyLbl = new Label("No meal planned");
            emptyLbl.setStyle("-fx-text-fill: #3a4858; -fx-font-size: 13px; -fx-font-style: italic;");
            HBox.setHgrow(emptyLbl, Priority.ALWAYS);

            Button pickBtn = new Button("Pick a Recipe");
            pickBtn.setGraphic(emojiLabel("📖", 13));
            pickBtn.getStyleClass().add("button");
            pickBtn.setOnAction(e -> showPickerFor(day, card));

            card.getChildren().addAll(dayLbl, emptyLbl, pickBtn);
        }

        return card;
    }

    // -------------------------------------------------------------------------
    // Recipe picker
    // -------------------------------------------------------------------------

    private void showPickerFor(String day, HBox card) {
        // Build a dialog with two options: pick from history, or type a meal name
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Plan " + day);
        dialog.setHeaderText("Choose a meal for " + day);

        ButtonType selectType = new ButtonType("Select", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(selectType, cancelType);

        VBox content = new VBox(16);
        content.setPadding(new Insets(16));
        content.setPrefWidth(500);

        // Tab-like toggle: History vs Custom
        final boolean[] fromHistory = {true};

        Button historyTabBtn = new Button("From Recipe History");
        Button customTabBtn  = new Button("Type a Meal Name");
        styleTabBtn(historyTabBtn, true);
        styleTabBtn(customTabBtn, false);

        // History list
        ListView<Recipe> historyList = new ListView<>();
        List<Recipe> allRecipes = cache.getAllRecipes();
        historyList.getItems().addAll(allRecipes);
        historyList.setPrefHeight(220);
        historyList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Recipe r, boolean empty) {
                super.updateItem(r, empty);
                if (empty || r == null) { setText(null); return; }
                setText(r.getTitle() + (r.getRating() > 0 ? "  ★".repeat(r.getRating()) : ""));
                setStyle("-fx-text-fill: " + C_TEXT + "; -fx-background-color: transparent;");
            }
        });
        if (!allRecipes.isEmpty()) historyList.getSelectionModel().selectFirst();

        // Custom name input
        TextField customField = new TextField();
        customField.setPromptText("e.g. Spaghetti Bolognese");
        customField.setVisible(false);
        customField.setManaged(false);

        Label emptyHistoryNote = new Label("No saved recipes yet — type a meal name instead.");
        emptyHistoryNote.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");
        emptyHistoryNote.setVisible(allRecipes.isEmpty());
        emptyHistoryNote.setManaged(allRecipes.isEmpty());
        historyList.setVisible(!allRecipes.isEmpty());
        historyList.setManaged(!allRecipes.isEmpty());

        historyTabBtn.setOnAction(e -> {
            fromHistory[0] = true;
            styleTabBtn(historyTabBtn, true);
            styleTabBtn(customTabBtn, false);
            historyList.setVisible(!allRecipes.isEmpty());
            historyList.setManaged(!allRecipes.isEmpty());
            emptyHistoryNote.setVisible(allRecipes.isEmpty());
            emptyHistoryNote.setManaged(allRecipes.isEmpty());
            customField.setVisible(false);
            customField.setManaged(false);
        });

        customTabBtn.setOnAction(e -> {
            fromHistory[0] = false;
            styleTabBtn(customTabBtn, true);
            styleTabBtn(historyTabBtn, false);
            historyList.setVisible(false);
            historyList.setManaged(false);
            emptyHistoryNote.setVisible(false);
            emptyHistoryNote.setManaged(false);
            customField.setVisible(true);
            customField.setManaged(true);
        });

        HBox tabRow = new HBox(8, historyTabBtn, customTabBtn);
        content.getChildren().addAll(tabRow, emptyHistoryNote, historyList, customField);
        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(btn -> {
            if (btn != selectType) return null;
            if (fromHistory[0]) {
                Recipe sel = historyList.getSelectionModel().getSelectedItem();
                return sel != null ? "history:" + sel.getId() : null;
            } else {
                String text = customField.getText().strip();
                return text.isBlank() ? null : "custom:" + text;
            }
        });

        dialog.showAndWait().ifPresent(result -> {
            if (result == null) return;

            if (result.startsWith("history:")) {
                String id = result.substring(8);
                mealPlan.setRecipeId(day, id);
                AppContext.get().saveMealPlan();
                navigator.showMealPlanner();

            } else if (result.startsWith("custom:")) {
                // Create a lightweight Recipe with just a title and add to cache
                String mealName = result.substring(7);
                Recipe r = new Recipe(mealName, "");
                cache.addRecipe(r);
                AppContext.get().saveRecipeCache();
                mealPlan.setRecipeId(day, r.getId());
                AppContext.get().saveMealPlan();
                navigator.showMealPlanner();
            }
        });
    }

    private void styleTabBtn(Button btn, boolean active) {
        btn.setStyle(
                "-fx-background-color: " + (active ? C_ACCENT : C_SURFACE2) + ";" +
                "-fx-text-fill: " + (active ? C_BG : C_MUTED) + ";" +
                "-fx-border-color: " + (active ? C_ACCENT : C_BORDER) + ";" +
                "-fx-border-radius: 6; -fx-background-radius: 6;" +
                "-fx-border-width: 1; -fx-padding: 7 16 7 16;" +
                "-fx-font-size: 12px; -fx-cursor: hand;" +
                "-fx-font-weight: " + (active ? "bold" : "normal") + ";"
        );
    }

    // -------------------------------------------------------------------------
    // Shopping list generation
    // -------------------------------------------------------------------------

    private void generateShoppingList(BorderPane panel) {
        // Collect all planned meal titles
        List<String> mealTitles = new ArrayList<>();
        for (String day : MealPlan.getDays()) {
            String id = mealPlan.getRecipeId(day);
            if (id != null) {
                cache.findById(id).ifPresent(r -> mealTitles.add(day + ": " + r.getTitle()));
            }
        }

        if (mealTitles.isEmpty()) return;

        // Show loading state in panel
        shoppingPanel.setVisible(true);
        shoppingPanel.setManaged(true);
        shoppingPanel.getChildren().clear();

        VBox loadingBox = new VBox(12);
        loadingBox.setAlignment(Pos.CENTER);
        loadingBox.setPadding(new Insets(32));
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(32, 32);
        Label loadingLbl = new Label("Building your\nshopping list…");
        loadingLbl.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-text-alignment: center;");
        loadingLbl.setAlignment(Pos.CENTER);
        loadingBox.getChildren().addAll(spinner, loadingLbl);
        shoppingPanel.getChildren().add(loadingBox);

        String systemCtx = AppContext.get().getProfile().toAiSystemContext();
        AppContext.get().getAi()
                .generateShoppingList(systemCtx, mealTitles)
                .thenAcceptAsync(result -> Platform.runLater(() ->
                        showShoppingResult(result, mealTitles.size())))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        shoppingPanel.getChildren().clear();
                        Label err = new Label("Couldn't generate list.\nPlease try again.");
                        err.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px;");
                        err.setAlignment(Pos.CENTER);
                        shoppingPanel.getChildren().add(err);
                    });
                    return null;
                });
    }

    private void showShoppingResult(String result, int mealCount) {
        shoppingPanel.getChildren().clear();
        shoppingPanel.setPadding(new Insets(0));

        // Header
        Label header = new Label("🛒  Shopping List");
        header.setStyle(
                "-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";" +
                "-fx-padding: 16 16 8 16;"
        );

        Label subLbl = new Label(mealCount + " meal" + (mealCount == 1 ? "" : "s") + " this week");
        subLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + C_MUTED + "; -fx-padding: 0 16 12 16;");

        Button closeBtn = new Button("✕");
        closeBtn.setStyle(
                "-fx-background-color: transparent; -fx-border-color: transparent;" +
                "-fx-text-fill: " + C_MUTED + "; -fx-cursor: hand; -fx-font-size: 14px;"
        );
        closeBtn.setOnAction(e -> {
            shoppingPanel.setVisible(false);
            shoppingPanel.setManaged(false);
        });

        HBox topRow = new HBox();
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        topRow.getChildren().addAll(new VBox(header, subLbl), spacer, closeBtn);
        topRow.setAlignment(Pos.TOP_RIGHT);
        topRow.setPadding(new Insets(8, 8, 0, 0));

        Separator sep = new Separator();

        // Rendered markdown shopping list
        VBox rendered = MarkdownRenderer.render(result);
        rendered.setPadding(new Insets(12, 16, 16, 16));

        ScrollPane listScroll = new ScrollPane(rendered);
        listScroll.setFitToWidth(true);
        listScroll.getStyleClass().add("scroll-pane");
        VBox.setVgrow(listScroll, Priority.ALWAYS);

        shoppingPanel.getChildren().addAll(topRow, sep, listScroll);
        shoppingPanel.setVisible(true);
        shoppingPanel.setManaged(true);
    }
}
