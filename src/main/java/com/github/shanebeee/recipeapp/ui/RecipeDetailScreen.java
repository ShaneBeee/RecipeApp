package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.Recipe;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDateTime;

public class RecipeDetailScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private final Recipe recipe;
    private boolean showingAdjusted = false;

    public RecipeDetailScreen(ScreenNavigator navigator, Recipe recipe) {
        this.navigator = navigator;
        this.recipe = recipe;
        this.showingAdjusted = recipe.hasAdjustment();
    }

    @Override
    public Parent getRoot() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("screen-root");
        applyStyles(root);
        root.setTop(buildTopBar(root));

        if (recipe.getFullContent() != null && !recipe.getFullContent().isBlank()) {
            root.setCenter(buildRecipeContent());
        } else {
            root.setCenter(buildLoadingState());
            fetchFullRecipe(root);
        }
        return root;
    }

    // -------------------------------------------------------------------------
    // Top bar
    // -------------------------------------------------------------------------

    private HBox buildTopBar(BorderPane root) {
        Button backBtn = new Button("← Back");
        backBtn.getStyleClass().add("button");
        backBtn.setOnAction(e -> navigator.showMain());

        Label title = new Label(recipe.getTitle());
        title.getStyleClass().add("label-heading");
        title.setWrapText(true);

        Button pdfBtn = new Button("Export PDF");
        pdfBtn.setGraphic(emojiLabel("📄", 13));
        pdfBtn.getStyleClass().add("button");
        pdfBtn.setDisable(recipe.getFullContent() == null || recipe.getFullContent().isBlank());
        pdfBtn.setOnAction(e -> exportPdf());

        Button rateBtn = new Button("Rate This Recipe");
        rateBtn.setGraphic(emojiLabel("⭐", 13));
        rateBtn.getStyleClass().addAll("button", "button-success");
        rateBtn.setOnAction(e -> {
            recipe.setCookedAt(LocalDateTime.now());
            AppContext.get().saveRecipeCache();
            navigator.showRecipeRating(recipe);
        });

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar;
        if (recipe.hasAdjustment()) {
            Button toggleBtn = buildAdjustedToggle(root);
            bar = new HBox(12, backBtn, title, spacer, toggleBtn, pdfBtn, rateBtn);
        } else {
            bar = new HBox(12, backBtn, title, spacer, pdfBtn, rateBtn);
        }

        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(16, 32, 16, 32));
        bar.setStyle(TOP_BAR_STYLE);
        return bar;
    }

    private Button buildAdjustedToggle(BorderPane root) {
        Button btn = new Button(showingAdjusted ? "View Original" : "View Adjusted ✦");
        btn.setStyle(
                "-fx-background-color: " + C_SURFACE2 + ";" +
                "-fx-text-fill: " + C_ACCENT + ";" +
                "-fx-border-color: " + C_ACCENT + ";" +
                "-fx-border-radius: 6; -fx-background-radius: 6;" +
                "-fx-border-width: 1; -fx-padding: 7 14 7 14;" +
                "-fx-cursor: hand; -fx-font-size: 12px;"
        );
        btn.setOnAction(e -> {
            showingAdjusted = !showingAdjusted;
            root.setTop(buildTopBar(root));
            root.setCenter(buildRecipeContent());
        });
        return btn;
    }

    // -------------------------------------------------------------------------
    // Recipe content
    // -------------------------------------------------------------------------

    private ScrollPane buildRecipeContent() {
        Label titleLabel = new Label(recipe.getTitle());
        titleLabel.getStyleClass().add("label-title");
        titleLabel.setWrapText(true);

        Label descLabel = new Label(recipe.getDescription());
        descLabel.getStyleClass().add("label-subheading");
        descLabel.setWrapText(true);

        String contentToShow = (showingAdjusted && recipe.hasAdjustment())
                ? recipe.getAdjustedContent()
                : recipe.getFullContent();

        HBox badge = null;
        if (showingAdjusted && recipe.hasAdjustment()) {
            Label badgeLbl = new Label("✦  Adjusted: " + recipe.getAdjustmentSummary());
            badgeLbl.setStyle(
                    "-fx-background-color: derive(" + C_ACCENT + ", -55%);" +
                    "-fx-text-fill: " + C_ACCENT + ";" +
                    "-fx-border-color: derive(" + C_ACCENT + ", -30%);" +
                    "-fx-border-radius: 6; -fx-background-radius: 6;" +
                    "-fx-border-width: 1; -fx-padding: 5 14 5 14;" +
                    "-fx-font-size: 12px;"
            );
            badge = new HBox(badgeLbl);
            badge.setPadding(new Insets(0, 0, 4, 0));
        }

        VBox renderedContent = MarkdownRenderer.render(contentToShow);
        renderedContent.setMaxWidth(700);

        Separator sep = new Separator();
        VBox.setMargin(sep, new Insets(8, 0, 8, 0));

        Button rateBtn = new Button("I Made This — Rate It!");
        rateBtn.setGraphic(emojiLabel("✅", 14));
        rateBtn.getStyleClass().addAll("button", "button-success");
        rateBtn.setPrefWidth(280);
        rateBtn.setOnAction(e -> {
            recipe.setCookedAt(LocalDateTime.now());
            AppContext.get().saveRecipeCache();
            navigator.showRecipeRating(recipe);
        });

        VBox content = new VBox(16);
        content.getChildren().addAll(titleLabel, descLabel);
        if (badge != null) content.getChildren().add(badge);
        content.getChildren().addAll(sep, renderedContent, rateBtn);
        content.setPadding(new Insets(36, 64, 48, 64));
        content.setMaxWidth(800);

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("scroll-pane");
        return sp;
    }

    // -------------------------------------------------------------------------
    // PDF export
    // -------------------------------------------------------------------------

    private void exportPdf() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Recipe as PDF");
        chooser.setInitialFileName(sanitiseFilename(recipe.getTitle()) + ".pdf");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF files", "*.pdf"));

        File file = chooser.showSaveDialog(navigator.getStage());
        if (file == null) return;

        try {
            RecipePdfExporter.export(recipe, file.toPath());

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("PDF Exported");
            alert.setHeaderText(null);
            alert.setContentText("Recipe saved to:\n" + file.getAbsolutePath() +
                    "\n\nAirDrop or transfer it to your iPad for use in the kitchen!");
            alert.showAndWait();

        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Export Failed");
            alert.setHeaderText("Could not save the PDF");
            alert.setContentText(ex.getMessage());
            alert.showAndWait();
        }
    }

    private static String sanitiseFilename(String name) {
        return name.replaceAll("[^a-zA-Z0-9 _-]", "").strip().replaceAll("\\s+", "_");
    }

    // -------------------------------------------------------------------------
    // Loading / error states
    // -------------------------------------------------------------------------

    private VBox buildLoadingState() {
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(48, 48);
        Label msg = new Label("Fetching full recipe…");
        msg.getStyleClass().add("label-subheading");
        VBox box = new VBox(16, spinner, msg);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private void fetchFullRecipe(BorderPane root) {
        String systemCtx = AppContext.get().getProfile().toAiSystemContext();
        AppContext.get().getAi()
                .fetchFullRecipe(systemCtx, recipe.getTitle(), recipe.getDescription())
                .thenAcceptAsync(content -> Platform.runLater(() -> {
                    recipe.setFullContent(content);
                    AppContext.get().getRecipeCache().updateRecipe(recipe);
                    AppContext.get().saveRecipeCache();
                    root.setTop(buildTopBar(root));
                    root.setCenter(buildRecipeContent());
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> root.setCenter(buildErrorState(ex, root)));
                    return null;
                });
    }

    private VBox buildErrorState(Throwable ex, BorderPane root) {
        String raw = ex.getMessage() != null ? ex.getMessage() : "";
        String friendly;
        if (raw.contains("503") || raw.contains("UNAVAILABLE") || raw.contains("high demand")) {
            friendly = "The AI is experiencing high demand right now. Please wait a moment and try again.";
        } else if (raw.contains("401") || raw.contains("403") || raw.contains("API_KEY")) {
            friendly = "API key error — please check your key in Settings.";
        } else if (raw.contains("429") || raw.contains("RESOURCE_EXHAUSTED")) {
            friendly = "Rate limit reached. Please wait a minute before trying again.";
        } else if (raw.contains("timed out") || raw.contains("timeout")) {
            friendly = "The request timed out. Please check your internet connection and try again.";
        } else {
            friendly = "Something went wrong. Please try again.";
        }

        Label icon = emojiLabel("⚠️", 36);
        icon.setPadding(new Insets(0, 0, 8, 0));
        Label msg = new Label(friendly);
        msg.getStyleClass().add("label-subheading");
        msg.setWrapText(true);
        msg.setMaxWidth(480);

        Button retryBtn = new Button("Try Again");
        retryBtn.getStyleClass().addAll("button", "button-primary");
        retryBtn.setOnAction(e -> { root.setCenter(buildLoadingState()); fetchFullRecipe(root); });

        Button backBtn = new Button("← Back");
        backBtn.getStyleClass().add("button");
        backBtn.setOnAction(e -> navigator.showMain());

        HBox btnRow = new HBox(12, retryBtn, backBtn);
        btnRow.setAlignment(Pos.CENTER);

        VBox box = new VBox(12, icon, msg, btnRow);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(60));
        return box;
    }
}
