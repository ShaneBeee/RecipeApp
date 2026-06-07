package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.Recipe;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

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
            root.setCenter(buildRecipeContent(root));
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
            root.setCenter(buildRecipeContent(root));
        });
        return btn;
    }

    // -------------------------------------------------------------------------
    // Recipe content
    // -------------------------------------------------------------------------

    private ScrollPane buildRecipeContent(BorderPane root) {
        Label titleLabel = new Label(recipe.getTitle());
        titleLabel.getStyleClass().add("label-title");
        titleLabel.setWrapText(true);

        Label descLabel = new Label(recipe.getDescription() != null ? recipe.getDescription() : "");
        descLabel.getStyleClass().add("label-subheading");
        descLabel.setWrapText(true);

        String contentToShow = (showingAdjusted && recipe.hasAdjustment())
                ? recipe.getAdjustedContent()
                : recipe.getFullContent();

        // Adjusted badge
        HBox badge = null;
        if (showingAdjusted && recipe.hasAdjustment()) {
            Label badgeLbl = new Label("✦  Adjusted: " + recipe.getAdjustmentSummary());
            badgeLbl.setStyle(
                    "-fx-background-color: derive(" + C_ACCENT + ", -55%);" +
                    "-fx-text-fill: " + C_ACCENT + ";" +
                    "-fx-border-color: derive(" + C_ACCENT + ", -30%);" +
                    "-fx-border-radius: 6; -fx-background-radius: 6;" +
                    "-fx-border-width: 1; -fx-padding: 5 14 5 14; -fx-font-size: 12px;"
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

        // Shopping list section — always shown (either existing or generate button)
        content.getChildren().add(buildShoppingSection(root));

        content.setPadding(new Insets(36, 64, 48, 64));
        content.setMaxWidth(800);

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("scroll-pane");
        return sp;
    }

    // -------------------------------------------------------------------------
    // Shopping list section
    // -------------------------------------------------------------------------

    private VBox buildShoppingSection(BorderPane root) {
        VBox section = new VBox(12);
        section.setPadding(new Insets(8, 0, 0, 0));
        section.setMaxWidth(700);

        Separator sep = new Separator();
        section.getChildren().add(sep);

        // Detect stale comma-separated shopping lists (old format before the prompt fix)
        // and treat them as if no list exists so we regenerate cleanly
        boolean hasValidList = recipe.hasShoppingList()
                && recipe.getShoppingList().contains("\n");

        if (hasValidList) {
            // Already have a shopping list — show it
            section.getChildren().add(buildShoppingCard(recipe.getShoppingList(), section, false));
        } else {
            // No shopping list yet — offer to generate one
            Label hint = new Label("Need to shop for this recipe?");
            hint.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

            Label sub = new Label("Generate a shopping list of only the ingredients you don't already have.");
            sub.setStyle("-fx-font-size: 12px; -fx-text-fill: " + C_MUTED + "; -fx-font-style: italic;");
            sub.setWrapText(true);

            Button generateBtn = new Button("Generate Shopping List");
            generateBtn.setGraphic(emojiLabel("🛒", 13));
            generateBtn.getStyleClass().addAll("button", "button-primary");
            generateBtn.setOnAction(e -> {
                generateBtn.setDisable(true);
                generateBtn.setText("Generating…");
                generateShoppingList(section);
            });

            VBox genBox = new VBox(8, hint, sub, generateBtn);
            genBox.setStyle(
                    "-fx-background-color: " + C_SURFACE + ";" +
                    "-fx-border-color: " + C_BORDER + ";" +
                    "-fx-border-radius: 10; -fx-background-radius: 10;" +
                    "-fx-border-width: 1; -fx-padding: 16;"
            );
            section.getChildren().add(genBox);
        }

        return section;
    }

    private VBox buildShoppingCard(String shoppingList, VBox section, boolean justGenerated) {
        // Header row
        Label header = new Label("🛒  Shopping List");
        header.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

        if (justGenerated) {
            Label newBadge = new Label("Just generated");
            newBadge.setStyle(
                    "-fx-background-color: derive(" + C_GREEN + ", -40%);" +
                    "-fx-text-fill: " + C_GREEN + ";" +
                    "-fx-border-color: " + C_GREEN + ";" +
                    "-fx-border-radius: 20; -fx-background-radius: 20;" +
                    "-fx-border-width: 1; -fx-padding: 2 10 2 10; -fx-font-size: 10px;"
            );
            HBox headerRow = new HBox(10, header, newBadge);
            headerRow.setAlignment(Pos.CENTER_LEFT);
        }

        // Items rendered
        VBox itemsBox = buildShoppingItems(shoppingList);

        // Action buttons
        Button copyBtn = new Button("Copy to Clipboard");
        copyBtn.setGraphic(emojiLabel("📋", 13));
        copyBtn.getStyleClass().add("button");
        copyBtn.setOnAction(e -> {
            ClipboardContent cc = new ClipboardContent();
            cc.putString(formatShoppingListForClipboard(shoppingList));
            Clipboard.getSystemClipboard().setContent(cc);

            // Brief feedback
            copyBtn.setText("Copied!");
            copyBtn.setDisable(true);
            new Thread(() -> {
                try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
                Platform.runLater(() -> {
                    copyBtn.setText("Copy to Clipboard");
                    copyBtn.setDisable(false);
                });
            }).start();
        });

        Button pdfBtn = new Button("Save as PDF");
        pdfBtn.setGraphic(emojiLabel("📄", 13));
        pdfBtn.getStyleClass().add("button");
        pdfBtn.setOnAction(e -> exportShoppingListPdf(shoppingList));

        Button regenBtn = new Button("Regenerate");
        regenBtn.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: " + C_MUTED + ";" +
                "-fx-border-color: transparent; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 8 0 8 0;"
        );
        regenBtn.setOnAction(e -> {
            regenBtn.setDisable(true);
            regenBtn.setText("Regenerating…");
            generateShoppingList(section);
        });

        HBox btnRow = new HBox(10, copyBtn, pdfBtn, regenBtn);
        btnRow.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(12, header, itemsBox, btnRow);
        card.setStyle(
                "-fx-background-color: " + C_SURFACE + ";" +
                "-fx-border-color: " + C_ACCENT + ";" +
                "-fx-border-radius: 10; -fx-background-radius: 10;" +
                "-fx-border-width: 1; -fx-padding: 16;" +
                "-fx-effect: dropshadow(gaussian, rgba(201,168,76,0.15), 8, 0, 0, 2);"
        );
        return card;
    }

    /** Renders the shopping list as bullet items grouped under headings. */
    private VBox buildShoppingItems(String shoppingList) {
        VBox box = new VBox(4);
        for (String line : shoppingList.split("\n")) {
            String l = line.stripTrailing();
            if (l.isBlank()) continue;

            if (l.startsWith("## ") || l.startsWith("# ")) {
                Label heading = new Label(l.replaceFirst("#+\\s*", ""));
                heading.setStyle(
                        "-fx-font-size: 13px; -fx-font-weight: bold; " +
                        "-fx-text-fill: " + C_ACCENT + "; -fx-padding: 6 0 2 0;"
                );
                box.getChildren().add(heading);
            } else if (l.startsWith("- ") || l.startsWith("• ")) {
                Label item = new Label("• " + l.replaceFirst("^[-•]\\s*", ""));
                item.setStyle("-fx-font-size: 13px; -fx-text-fill: " + C_TEXT + "; -fx-padding: 0 0 0 8;");
                item.setWrapText(true);
                box.getChildren().add(item);
            } else if (!l.startsWith("*") && !l.isBlank()) {
                // Summary line at the top
                Label summary = new Label(l);
                summary.setStyle("-fx-font-size: 12px; -fx-text-fill: " + C_MUTED + "; -fx-font-style: italic;");
                summary.setWrapText(true);
                box.getChildren().add(summary);
            }
        }
        return box;
    }

    private String formatShoppingListForClipboard(String shoppingList) {
        StringBuilder sb = new StringBuilder();
        sb.append("Shopping List — ").append(recipe.getTitle()).append("\n");
        sb.append("─".repeat(40)).append("\n\n");

        for (String line : shoppingList.split("\n")) {
            String l = line.stripTrailing();
            if (l.isBlank()) {
                sb.append("\n");
            } else if (l.startsWith("## ") || l.startsWith("# ")) {
                // Category heading — uppercase, no symbol
                String heading = l.replaceFirst("#+\\s*", "").toUpperCase();
                sb.append(heading).append("\n");
            } else if (l.startsWith("- ")) {
                // Each item gets a unicode checkbox — works in Notes, Reminders, Messages
                sb.append("☐ ").append(l.substring(2)).append("\n");
            } else {
                // Summary line or other text
                sb.append(l).append("\n");
            }
        }
        return sb.toString().strip();
    }

    // -------------------------------------------------------------------------
    // Generate shopping list on demand
    // -------------------------------------------------------------------------

    private void generateShoppingList(VBox section) {
        // Show spinner inside the section
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(28, 28);
        Label loadingLbl = new Label("Checking your pantry…");
        loadingLbl.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px;");
        HBox loadingRow = new HBox(12, spinner, loadingLbl);
        loadingRow.setAlignment(Pos.CENTER_LEFT);
        loadingRow.setStyle(
                "-fx-background-color: " + C_SURFACE + ";" +
                "-fx-border-color: " + C_BORDER + ";" +
                "-fx-border-radius: 10; -fx-background-radius: 10;" +
                "-fx-border-width: 1; -fx-padding: 16;"
        );

        // Replace everything after the separator with loading indicator
        if (section.getChildren().size() > 1) {
            section.getChildren().subList(1, section.getChildren().size()).clear();
        }
        section.getChildren().add(loadingRow);

        String systemCtx = AppContext.get().getProfile().toAiSystemContext();
        AppContext.get().getAi()
                .generateShoppingList(systemCtx, List.of(recipe.getTitle()))
                .thenAcceptAsync(result -> Platform.runLater(() -> {
                    // Save to recipe so it persists
                    recipe.setShoppingList(result);
                    AppContext.get().getRecipeCache().updateRecipe(recipe);
                    AppContext.get().saveRecipeCache();

                    // Swap loading for the card
                    if (section.getChildren().size() > 1) {
                        section.getChildren().subList(1, section.getChildren().size()).clear();
                    }
                    section.getChildren().add(buildShoppingCard(result, section, true));
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        if (section.getChildren().size() > 1) {
                            section.getChildren().subList(1, section.getChildren().size()).clear();
                        }
                        Label err = new Label("Couldn't generate shopping list. Please try again.");
                        err.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px;");
                        Button retry = new Button("Try Again");
                        retry.getStyleClass().addAll("button", "button-primary");
                        retry.setOnAction(e -> generateShoppingList(section));
                        VBox errBox = new VBox(8, err, retry);
                        errBox.setStyle(
                                "-fx-background-color: " + C_SURFACE + "; -fx-border-color: " + C_BORDER + ";" +
                                "-fx-border-radius: 10; -fx-background-radius: 10; -fx-border-width: 1; -fx-padding: 16;"
                        );
                        section.getChildren().add(errBox);
                    });
                    return null;
                });
    }

    // -------------------------------------------------------------------------
    // PDF exports
    // -------------------------------------------------------------------------

    private void exportPdf() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Recipe as PDF");
        chooser.setInitialFileName(sanitiseFilename(recipe.getTitle()) + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
        File file = chooser.showSaveDialog(navigator.getStage());
        if (file == null) return;
        try {
            RecipePdfExporter.export(recipe, file.toPath());
            showInfo("PDF Exported",
                    "Recipe saved to:\n" + file.getAbsolutePath() +
                    "\n\nAirDrop or transfer it to your iPad for use in the kitchen!");
        } catch (Exception ex) {
            showError("Export Failed", ex.getMessage());
        }
    }

    private void exportShoppingListPdf(String shoppingList) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Shopping List as PDF");
        chooser.setInitialFileName("Shopping_List_" + sanitiseFilename(recipe.getTitle()) + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
        File file = chooser.showSaveDialog(navigator.getStage());
        if (file == null) return;
        try {
            exportShoppingListToPdf(shoppingList, recipe.getTitle(), file.toPath());
            showInfo("Shopping List Saved",
                    "Shopping list saved to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            showError("Export Failed", ex.getMessage());
        }
    }

    /**
     * Writes a clean shopping list PDF using the same AWT renderer as RecipePdfExporter.
     * Creates a temporary Recipe-like structure to reuse the exporter.
     */
    private void exportShoppingListToPdf(String shoppingList, String recipeTitle, Path outputPath)
            throws IOException {
        // Convert the shopping list to properly formatted markdown for the PDF exporter
        // Replace "- item" with "- ☐ item" so checkboxes appear in the PDF
        StringBuilder content = new StringBuilder();
        content.append("## Shopping List\n\n");
        for (String line : shoppingList.split("\n")) {
            String l = line.stripTrailing();
            if (l.startsWith("- ")) {
                content.append("- \u2610 ").append(l.substring(2)).append("\n");
            } else {
                content.append(l).append("\n");
            }
        }

        Recipe shoppingRecipe = new Recipe("Shopping List \u2014 " + recipeTitle, "");
        shoppingRecipe.setFullContent(content.toString());
        RecipePdfExporter.export(shoppingRecipe, outputPath);
    }

    private static String sanitiseFilename(String name) {
        return name.replaceAll("[^a-zA-Z0-9 _-]", "").strip().replaceAll("\\s+", "_");
    }

    private void showInfo(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(msg); a.showAndWait();
    }

    private void showError(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR);
        a.setTitle(title); a.setHeaderText("Something went wrong"); a.setContentText(msg); a.showAndWait();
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
                    root.setCenter(buildRecipeContent(root));
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> root.setCenter(buildErrorState(ex, root)));
                    return null;
                });
    }

    private VBox buildErrorState(Throwable ex, BorderPane root) {
        String raw = ex.getMessage() != null ? ex.getMessage() : "";
        String friendly;
        if (raw.contains("503") || raw.contains("UNAVAILABLE") || raw.contains("high demand"))
            friendly = "The AI is experiencing high demand right now. Please wait a moment and try again.";
        else if (raw.contains("401") || raw.contains("403") || raw.contains("API_KEY"))
            friendly = "API key error — please check your key in Settings.";
        else if (raw.contains("429") || raw.contains("RESOURCE_EXHAUSTED"))
            friendly = "Rate limit reached. Please wait a minute before trying again.";
        else if (raw.contains("timed out") || raw.contains("timeout"))
            friendly = "The request timed out. Please check your internet connection and try again.";
        else
            friendly = "Something went wrong. Please try again.";

        Label icon = emojiLabel("⚠️", 36);
        icon.setPadding(new Insets(0, 0, 8, 0));
        Label msg = new Label(friendly);
        msg.getStyleClass().add("label-subheading");
        msg.setWrapText(true);
        msg.setMaxWidth(480);
        msg.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        msg.setAlignment(Pos.CENTER);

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
