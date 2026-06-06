package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.Recipe;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class HistoryScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private VBox listContainer;

    public HistoryScreen(ScreenNavigator navigator) { this.navigator = navigator; }

    @Override
    public Parent getRoot() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("screen-root");
        applyStyles(root);
        root.setTop(buildTopBar());
        root.setCenter(buildContent());
        return root;
    }

    private HBox buildTopBar() {
        Button backBtn = new Button("← Back");
        backBtn.getStyleClass().add("button");
        backBtn.setOnAction(e -> navigator.showMain());

        Label title = new Label("Recipe History");
        title.getStyleClass().add("label-heading");

        HBox bar = new HBox(16, backBtn, title);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(16, 32, 16, 32));
        bar.setStyle(TOP_BAR_STYLE);
        return bar;
    }

    private ScrollPane buildContent() {
        listContainer = new VBox(12);
        listContainer.setPadding(new Insets(32, 64, 32, 64));
        refreshList();
        ScrollPane sp = new ScrollPane(listContainer);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("scroll-pane");
        return sp;
    }

    private void refreshList() {
        listContainer.getChildren().clear();
        List<Recipe> recipes = AppContext.get().getRecipeCache().getAllRecipes();

        if (recipes.isEmpty()) {
            Label empty = new Label("No saved recipes yet — view or like a suggestion to save it here.");
            empty.getStyleClass().add("label-subheading");
            empty.setWrapText(true);
            listContainer.getChildren().add(empty);
        } else {
            Label countLabel = new Label(recipes.size() + " saved recipe" + (recipes.size() == 1 ? "" : "s"));
            countLabel.getStyleClass().add("label-muted");
            listContainer.getChildren().add(countLabel);
            for (Recipe recipe : recipes) listContainer.getChildren().add(buildHistoryRow(recipe));
        }
    }

    private HBox buildHistoryRow(Recipe recipe) {
        Label title = new Label(recipe.getTitle());
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

        Label desc = new Label(recipe.getDescription() != null ? recipe.getDescription() : "");
        desc.setStyle("-fx-font-size: 12px; -fx-text-fill: " + C_MUTED + "; -fx-font-style: italic;");
        desc.setWrapText(true);
        desc.setMaxWidth(400);

        Label dateLbl = new Label(recipe.getCreatedAt() != null ? recipe.getCreatedAt().format(DATE_FMT) : "");
        dateLbl.getStyleClass().add("label-muted");

        VBox info = new VBox(4, title, desc, dateLbl);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label stars = new Label(starsDisplay(recipe.getRating()));
        stars.setStyle("-fx-font-size: 16px; -fx-text-fill: " + C_ACCENT + "; -fx-min-width: 80px;");

        Button rateBtn = new Button("Rate");
        rateBtn.getStyleClass().addAll("button", "button-success");
        rateBtn.setOnAction(e -> navigator.showRecipeRating(recipe));

        Button viewBtn = new Button("View →");
        viewBtn.getStyleClass().add("button");
        viewBtn.setOnAction(e -> navigator.showRecipeDetail(recipe));

        String delBase = "-fx-background-color: transparent; -fx-text-fill: #4a3040; " +
                "-fx-border-color: #3a2535; -fx-border-radius: 6; -fx-background-radius: 6; " +
                "-fx-border-width: 1; -fx-padding: 6 12 6 10; -fx-cursor: hand; -fx-font-size: 12px;";
        String delHover = "-fx-background-color: #2a1020; -fx-text-fill: " + C_DANGER + "; " +
                "-fx-border-color: " + C_DANGER + "; -fx-border-radius: 6; -fx-background-radius: 6; " +
                "-fx-border-width: 1; -fx-padding: 6 12 6 10; -fx-cursor: hand; -fx-font-size: 12px;";

        Button deleteBtn = new Button("Delete");
        deleteBtn.setGraphic(emojiLabel("🗑", 12));
        deleteBtn.setStyle(delBase);
        deleteBtn.setOnMouseEntered(e -> deleteBtn.setStyle(delHover));
        deleteBtn.setOnMouseExited(e  -> deleteBtn.setStyle(delBase));
        deleteBtn.setOnAction(e -> confirmDelete(recipe));

        HBox row = new HBox(12, info, stars, rateBtn, viewBtn, deleteBtn);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("card");
        row.setMaxWidth(Double.MAX_VALUE);
        return row;
    }

    private void confirmDelete(Recipe recipe) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Recipe");
        confirm.setHeaderText("Remove \"" + recipe.getTitle() + "\"?");
        confirm.setContentText("This will remove it from your history. This cannot be undone.");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                AppContext.get().getRecipeCache().removeRecipe(recipe.getId());
                AppContext.get().saveRecipeCache();
                refreshList();
            }
        });
    }

    private String starsDisplay(int rating) {
        if (rating <= 0) return "☆☆☆☆☆";
        return "★".repeat(rating) + "☆".repeat(5 - rating);
    }
}
