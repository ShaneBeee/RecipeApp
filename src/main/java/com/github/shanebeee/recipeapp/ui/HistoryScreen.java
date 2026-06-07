package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.Recipe;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class HistoryScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("MMM d, yyyy");

    // Filter / sort state
    private String searchQuery = "";
    private int starFilter = 0;        // 0 = all, 1–5 = minimum stars
    private SortMode sortMode = SortMode.NEWEST;

    private VBox listContainer;
    private Label countLabel;

    private enum SortMode {
        NEWEST("Newest first"),
        OLDEST("Oldest first"),
        HIGHEST_RATED("Highest rated"),
        A_Z("A → Z");

        final String label;
        SortMode(String label) { this.label = label; }
    }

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

    // -------------------------------------------------------------------------
    // Top bar — search + controls
    // -------------------------------------------------------------------------

    private VBox buildTopBar() {
        // Title row
        Button backBtn = new Button("← Back");
        backBtn.getStyleClass().add("button");
        backBtn.setOnAction(e -> navigator.showMain());

        Label title = new Label("Recipe History");
        title.getStyleClass().add("label-heading");

        countLabel = new Label("");
        countLabel.getStyleClass().add("label-muted");

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox titleRow = new HBox(16, backBtn, title, spacer, countLabel);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        // Search bar
        TextField searchField = new TextField();
        searchField.setPromptText("Search recipes…");
        searchField.setMaxWidth(360);
        searchField.textProperty().addListener((obs, old, val) -> {
            searchQuery = val == null ? "" : val.strip();
            refreshList();
        });

        // Sort dropdown
        ComboBox<SortMode> sortBox = new ComboBox<>();
        sortBox.getItems().addAll(SortMode.values());
        sortBox.setValue(sortMode);
        sortBox.setStyle(
                "-fx-background-color: " + C_SURFACE2 + "; -fx-border-color: " + C_BORDER + ";" +
                "-fx-border-radius: 6; -fx-background-radius: 6; -fx-text-fill: " + C_TEXT + ";" +
                "-fx-border-width: 1; -fx-pref-width: 150px;"
        );
        sortBox.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(SortMode m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty || m == null ? "" : m.label);
                setStyle("-fx-text-fill: " + C_TEXT + "; -fx-background-color: transparent;");
            }
        });
        sortBox.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(SortMode m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty || m == null ? "" : m.label);
                setStyle("-fx-text-fill: " + C_TEXT + "; -fx-background-color: " + C_SURFACE2 + ";");
            }
        });
        sortBox.valueProperty().addListener((obs, old, val) -> { sortMode = val; refreshList(); });

        // Star filter chips
        HBox starChips = new HBox(6);
        starChips.setAlignment(Pos.CENTER_LEFT);
        Label starLabel = new Label("Min rating:");
        starLabel.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px;");
        starChips.getChildren().add(starLabel);

        // "All" chip
        Button allChip = buildFilterChip("All", starFilter == 0);
        allChip.setOnAction(e -> {
            starFilter = 0;
            refreshStarChips(starChips);
            refreshList();
        });
        starChips.getChildren().add(allChip);

        for (int i = 1; i <= 5; i++) {
            final int stars = i;
            Button chip = buildFilterChip("★".repeat(i), starFilter == i);
            chip.setOnAction(e -> {
                starFilter = stars;
                refreshStarChips(starChips);
                refreshList();
            });
            starChips.getChildren().add(chip);
        }

        HBox controlRow = new HBox(16, searchField, sortBox, starChips);
        controlRow.setAlignment(Pos.CENTER_LEFT);

        VBox topBar = new VBox(10, titleRow, controlRow);
        topBar.setPadding(new Insets(16, 32, 14, 32));
        topBar.setStyle(TOP_BAR_STYLE);
        return topBar;
    }

    private Button buildFilterChip(String text, boolean active) {
        Button chip = new Button(text);
        applyChipStyle(chip, active);
        return chip;
    }

    private void applyChipStyle(Button chip, boolean active) {
        chip.setStyle(
                "-fx-background-color: " + (active ? C_ACCENT : C_SURFACE2) + ";" +
                "-fx-text-fill: " + (active ? C_BG : C_MUTED) + ";" +
                "-fx-border-color: " + (active ? C_ACCENT : C_BORDER) + ";" +
                "-fx-border-radius: 20; -fx-background-radius: 20;" +
                "-fx-border-width: 1; -fx-padding: 4 12 4 12;" +
                "-fx-font-size: 12px; -fx-cursor: hand;"
        );
    }

    private void refreshStarChips(HBox starChips) {
        // starChips children: [label, allChip, ★, ★★, ★★★, ★★★★, ★★★★★]
        for (int i = 1; i < starChips.getChildren().size(); i++) {
            if (starChips.getChildren().get(i) instanceof Button chip) {
                boolean active = (i == 1 && starFilter == 0) || (i > 1 && starFilter == i - 1);
                applyChipStyle(chip, active);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Content
    // -------------------------------------------------------------------------

    private ScrollPane buildContent() {
        listContainer = new VBox(12);
        listContainer.setPadding(new Insets(24, 64, 32, 64));
        refreshList();
        ScrollPane sp = new ScrollPane(listContainer);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("scroll-pane");
        return sp;
    }

    private void refreshList() {
        listContainer.getChildren().clear();

        List<Recipe> all = AppContext.get().getRecipeCache().getAllRecipes();

        // Apply search filter
        List<Recipe> filtered = all.stream()
                .filter(r -> {
                    if (searchQuery.isBlank()) return true;
                    String q = searchQuery.toLowerCase(Locale.ROOT);
                    String t = r.getTitle() != null ? r.getTitle().toLowerCase(Locale.ROOT) : "";
                    String d = r.getDescription() != null ? r.getDescription().toLowerCase(Locale.ROOT) : "";
                    return t.contains(q) || d.contains(q);
                })
                .filter(r -> starFilter == 0 || r.getRating() >= starFilter)
                .collect(Collectors.toList());

        // Apply sort
        Comparator<Recipe> comparator = switch (sortMode) {
            case NEWEST        -> Comparator.comparing(Recipe::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
            case OLDEST        -> Comparator.comparing(Recipe::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            case HIGHEST_RATED -> Comparator.comparingInt(Recipe::getRating).reversed();
            case A_Z           -> Comparator.comparing(r -> r.getTitle() != null ? r.getTitle() : "");
        };
        filtered.sort(comparator);

        // Update count label
        String countText = filtered.size() + " of " + all.size()
                + " recipe" + (all.size() == 1 ? "" : "s");
        if (!searchQuery.isBlank() || starFilter > 0) countText += " (filtered)";
        if (countLabel != null) countLabel.setText(countText);

        if (all.isEmpty()) {
            Label empty = new Label("No saved recipes yet — view or like a suggestion to save it here.");
            empty.getStyleClass().add("label-subheading");
            empty.setWrapText(true);
            listContainer.getChildren().add(empty);
        } else if (filtered.isEmpty()) {
            Label noResults = new Label("No recipes match your search.");
            noResults.getStyleClass().add("label-subheading");
            noResults.setWrapText(true);

            Button clearBtn = new Button("Clear filters");
            clearBtn.getStyleClass().add("button");
            clearBtn.setOnAction(e -> {
                searchQuery = "";
                starFilter = 0;
                sortMode = SortMode.NEWEST;
                // Rebuild the whole screen to reset the UI controls
                navigator.showHistory();
            });

            listContainer.getChildren().addAll(noResults, clearBtn);
        } else {
            for (Recipe recipe : filtered) {
                listContainer.getChildren().add(buildHistoryRow(recipe));
            }
        }
    }

    // -------------------------------------------------------------------------
    // Recipe row
    // -------------------------------------------------------------------------

    private HBox buildHistoryRow(Recipe recipe) {
        Label title = new Label(recipe.getTitle());
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

        Label desc = new Label(recipe.getDescription() != null ? recipe.getDescription() : "");
        desc.setStyle("-fx-font-size: 12px; -fx-text-fill: " + C_MUTED + "; -fx-font-style: italic;");
        desc.setWrapText(true);
        desc.setMaxWidth(400);

        // Tags row — date + adjusted badge + shopping list badge
        HBox tags = new HBox(8);
        tags.setAlignment(Pos.CENTER_LEFT);

        if (recipe.getCreatedAt() != null) {
            Label dateLbl = new Label(recipe.getCreatedAt().format(DATE_FMT));
            dateLbl.getStyleClass().add("label-muted");
            tags.getChildren().add(dateLbl);
        }
        if (recipe.hasAdjustment()) {
            Label adjBadge = new Label("✦ Adjusted");
            adjBadge.setStyle(
                    "-fx-background-color: derive(" + C_ACCENT + ", -55%);" +
                    "-fx-text-fill: " + C_ACCENT + ";" +
                    "-fx-border-color: derive(" + C_ACCENT + ", -30%);" +
                    "-fx-border-radius: 20; -fx-background-radius: 20;" +
                    "-fx-border-width: 1; -fx-padding: 2 8 2 8; -fx-font-size: 10px;"
            );
            tags.getChildren().add(adjBadge);
        }
        if (recipe.hasShoppingList()) {
            Label shopBadge = new Label("🛒 List");
            shopBadge.setStyle(
                    "-fx-background-color: derive(" + C_GREEN + ", -50%);" +
                    "-fx-text-fill: " + C_GREEN + ";" +
                    "-fx-border-color: derive(" + C_GREEN + ", -30%);" +
                    "-fx-border-radius: 20; -fx-background-radius: 20;" +
                    "-fx-border-width: 1; -fx-padding: 2 8 2 8; -fx-font-size: 10px;"
            );
            tags.getChildren().add(shopBadge);
        }

        VBox info = new VBox(4, title, desc, tags);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label stars = new Label(starsDisplay(recipe.getRating()));
        stars.setStyle("-fx-font-size: 16px; -fx-text-fill: " + C_ACCENT + "; -fx-min-width: 80px;");

        Button rateBtn = new Button("Rate");
        rateBtn.getStyleClass().addAll("button", "button-success");
        rateBtn.setOnAction(e -> navigator.showRecipeRating(recipe));

        Button viewBtn = new Button("View →");
        viewBtn.getStyleClass().add("button");
        viewBtn.setOnAction(e -> navigator.showRecipeDetail(recipe));

        String delBase = "-fx-background-color: transparent; -fx-text-fill: #3a4050; " +
                "-fx-border-color: " + C_BORDER + "; -fx-border-radius: 6; -fx-background-radius: 6; " +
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
