package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.UserProfile;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

public class MainScreen extends BaseScreen {

    public enum Tab { DINNER, CHAT, PLANNER, HISTORY, SETTINGS }

    private final ScreenNavigator navigator;
    private final Tab activeTab;

    // Session-only extras — not saved to disk
    private final List<String> sessionExtras = new ArrayList<>();

    public MainScreen(ScreenNavigator navigator) { this(navigator, Tab.DINNER); }
    public MainScreen(ScreenNavigator navigator, Tab active) {
        this.navigator = navigator;
        this.activeTab = active;
    }

    @Override
    public Parent getRoot() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("screen-root");
        applyStyles(root);
        root.setLeft(buildSidebarPublic());
        root.setCenter(buildHomeContent());
        return root;
    }

    // -------------------------------------------------------------------------
    // Sidebar
    // -------------------------------------------------------------------------

    public VBox buildSidebarPublic() {
        VBox sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");

        Label logo = emojiLabel("🍳", 32);
        logo.setPadding(new Insets(0, 0, 8, 0));

        Label appName = new Label("RecipeApp");
        appName.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; " +
                "-fx-text-fill: #e8dfc8; -fx-padding: 0 0 24 0;");

        Button dinnerBtn = textNavButton("✦", "What's for Dinner?", activeTab == Tab.DINNER);
        dinnerBtn.setOnAction(e -> navigator.showMain());
        Button chatBtn = textNavButton("✧", "Ask My Chef", activeTab == Tab.CHAT);
        chatBtn.setOnAction(e -> navigator.showCookingChat());
        Button plannerBtn = textNavButton("◇", "Meal Planner", activeTab == Tab.PLANNER);
        plannerBtn.setOnAction(e -> navigator.showMealPlanner());
        Button historyBtn = textNavButton("◈", "Recipe History", activeTab == Tab.HISTORY);
        historyBtn.setOnAction(e -> navigator.showHistory());
        Button settingsBtn = textNavButton("◎", "Settings", activeTab == Tab.SETTINGS);
        settingsBtn.setOnAction(e -> navigator.showSettings());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        UserProfile profile = AppContext.get().getProfile();
        String name = profile.getUserName().isBlank() ? "Chef" : profile.getUserName();
        Label userLabel = new Label("◆  " + name);
        userLabel.setStyle("-fx-text-fill: #5a6878; -fx-font-size: 12px;");

        sidebar.getChildren().addAll(logo, appName, dinnerBtn, chatBtn, plannerBtn, historyBtn, settingsBtn, spacer, userLabel);
        return sidebar;
    }

    private Button textNavButton(String symbol, String text, boolean active) {
        Label symbolLbl = new Label(symbol);
        symbolLbl.setStyle("-fx-font-size: 15px; -fx-text-fill: " +
                (active ? "#c9a84c" : "#3a4858") + "; -fx-min-width: 22px;");
        Label textLbl = new Label(text);
        textLbl.setStyle("-fx-font-size: 13px; -fx-font-family: 'Georgia, serif'; " +
                "-fx-text-fill: " + (active ? "#c9a84c" : "#5a6878") + ";");
        textLbl.setWrapText(false);
        textLbl.setMaxWidth(Double.MAX_VALUE);
        HBox content = new HBox(10, symbolLbl, textLbl);
        content.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(textLbl, Priority.ALWAYS);
        Button btn = new Button();
        btn.setGraphic(content);
        btn.getStyleClass().add(active ? "nav-button-active" : "nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        return btn;
    }

    // -------------------------------------------------------------------------
    // Home content
    // -------------------------------------------------------------------------

    private VBox buildHomeContent() {
        VBox content = new VBox(20);
        content.getStyleClass().add("content-area");
        content.setAlignment(Pos.TOP_CENTER);

        String name = AppContext.get().getProfile().getUserName();
        String greeting = name.isBlank() ? "What's for dinner?" : "What's for dinner, " + name + "?";

        Label heading = new Label(greeting);
        heading.getStyleClass().add("label-title");
        heading.setTextAlignment(TextAlignment.CENTER);
        heading.setAlignment(Pos.CENTER);
        heading.setMaxWidth(Double.MAX_VALUE);

        Label sub = new Label("Tell me what you're in the mood for, what you need to use up,\n" +
                "or just ask and I'll suggest something based on your pantry.");
        sub.getStyleClass().add("label-subheading");
        sub.setTextAlignment(TextAlignment.CENTER);
        sub.setAlignment(Pos.CENTER);
        sub.setWrapText(true);
        sub.setMaxWidth(600);

        // ── Mode toggle ──────────────────────────────────────────────────────
        final boolean[] inspireMode = {false};

        Button pantryBtn  = new Button("🥦  Use What I Have");
        Button inspireBtn = new Button("✨  Inspire Me");
        styleToggleBtn(pantryBtn, true);
        styleToggleBtn(inspireBtn, false);

        Label modeHint = new Label("Suggestions will only use ingredients already in your pantry.");
        modeHint.setStyle("-fx-text-fill: #5a6878; -fx-font-size: 11px; -fx-font-style: italic;");
        modeHint.setTextAlignment(TextAlignment.CENTER);

        pantryBtn.setOnAction(e -> {
            if (inspireMode[0]) {
                inspireMode[0] = false;
                styleToggleBtn(pantryBtn, true);
                styleToggleBtn(inspireBtn, false);
                modeHint.setText("Suggestions will only use ingredients already in your pantry.");
            }
        });
        inspireBtn.setOnAction(e -> {
            if (!inspireMode[0]) {
                inspireMode[0] = true;
                styleToggleBtn(inspireBtn, true);
                styleToggleBtn(pantryBtn, false);
                modeHint.setText("Suggestions can include any ingredients — a shopping list will be included.");
            }
        });

        HBox modeToggle = new HBox(0, pantryBtn, inspireBtn);
        modeToggle.setAlignment(Pos.CENTER);
        modeToggle.setMaxWidth(Region.USE_PREF_SIZE);
        modeToggle.setStyle(
                "-fx-background-color: " + C_SURFACE + ";" +
                "-fx-border-color: " + C_BORDER + ";" +
                "-fx-border-radius: 8; -fx-background-radius: 8;" +
                "-fx-border-width: 1;"
        );

        VBox modeBox = new VBox(6, modeToggle, modeHint);
        modeBox.setAlignment(Pos.CENTER);

        // ── Tonight's Extras ─────────────────────────────────────────────────
        VBox extrasBox = buildExtrasSection();

        // ── Quick prompt chips ────────────────────────────────────────────────
        Label chipsLabel = new Label("Quick prompts:");
        chipsLabel.getStyleClass().add("label-muted");

        FlowPane chips = new FlowPane(8, 8);
        chips.setAlignment(Pos.CENTER);
        chips.setMaxWidth(640);

        String[] quickPrompts = {
                "Something quick (under 30 min)",
                "Use up my chicken breasts",
                "Comfort food tonight",
                "Impress a guest — something fancy",
                "Vegetarian tonight",
                "Pasta dish"
        };

        TextArea requestArea = new TextArea();
        requestArea.setPromptText("e.g. \"I have some asparagus I need to use up tonight, and I'm thinking chicken or pork…\"");
        requestArea.setPrefRowCount(3);
        requestArea.setMaxWidth(640);
        requestArea.setWrapText(true);

        for (String prompt : quickPrompts) {
            Button chip = new Button(prompt);
            chip.getStyleClass().add("chip");
            chip.setStyle(chip.getStyle() + "-fx-cursor: hand;");
            chip.setOnAction(e -> {
                requestArea.setText(prompt);
                launchSuggestions(prompt, inspireMode[0]);
            });
            chips.getChildren().add(chip);
        }

        Button askBtn = new Button("Suggest Recipes");
        askBtn.setGraphic(emojiLabel("✨", 14));
        askBtn.getStyleClass().addAll("button", "button-primary");
        askBtn.setPrefWidth(220);
        askBtn.setDisable(true);

        requestArea.textProperty().addListener((obs, old, val) ->
                askBtn.setDisable(val == null || val.isBlank()));
        askBtn.setOnAction(e -> launchSuggestions(requestArea.getText().strip(), inspireMode[0]));

        content.getChildren().addAll(
                heading, sub, new Separator(),
                modeBox, extrasBox, new Separator(),
                chipsLabel, chips, requestArea, askBtn);
        return content;
    }

    // -------------------------------------------------------------------------
    // Tonight's Extras
    // -------------------------------------------------------------------------

    private VBox buildExtrasSection() {
        // Collapsed toggle button
        Button toggleBtn = new Button("＋  Tonight's Extras");
        toggleBtn.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: " + C_MUTED + ";" +
                "-fx-border-color: " + C_BORDER + ";" +
                "-fx-border-radius: 20; -fx-background-radius: 20;" +
                "-fx-border-width: 1; -fx-padding: 5 16 5 16;" +
                "-fx-font-size: 12px; -fx-cursor: hand;"
        );

        // Expanded panel — hidden by default
        VBox expandedPanel = new VBox(10);
        expandedPanel.setVisible(false);
        expandedPanel.setManaged(false);
        expandedPanel.setMaxWidth(620);
        expandedPanel.setStyle(
                "-fx-background-color: " + C_SURFACE + ";" +
                "-fx-border-color: " + C_ACCENT + ";" +
                "-fx-border-radius: 10; -fx-background-radius: 10;" +
                "-fx-border-width: 1; -fx-padding: 16;"
        );

        Label panelTitle = new Label("Tonight's Extras");
        panelTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        Label panelHint = new Label(
                "Add ingredients you have today but don't normally stock — " +
                "they'll be included in tonight's suggestions but won't be saved to your pantry.");
        panelHint.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px;");
        panelHint.setWrapText(true);

        ChipInputField extrasInput = new ChipInputField(
                "e.g. bag of peppers, leftover rotisserie chicken, fresh basil…",
                new ArrayList<>());

        // Sync chip changes back to sessionExtras list
        extrasInput.setOnChanged(items -> {
            sessionExtras.clear();
            sessionExtras.addAll(items);
        });

        Label sessionNote = new Label("⏱  These will be cleared when you close the app.");
        sessionNote.setStyle("-fx-text-fill: #3a4858; -fx-font-size: 11px; -fx-font-style: italic;");

        expandedPanel.getChildren().addAll(panelTitle, panelHint, extrasInput, sessionNote);

        // Toggle expand/collapse
        final boolean[] expanded = {false};
        toggleBtn.setOnAction(e -> {
            expanded[0] = !expanded[0];
            if (expanded[0]) {
                expandedPanel.setVisible(true);
                expandedPanel.setManaged(true);
                toggleBtn.setText("✕  Tonight's Extras");
                toggleBtn.setStyle(
                        "-fx-background-color: derive(" + C_ACCENT + ", -50%);" +
                        "-fx-text-fill: " + C_ACCENT + ";" +
                        "-fx-border-color: " + C_ACCENT + ";" +
                        "-fx-border-radius: 20; -fx-background-radius: 20;" +
                        "-fx-border-width: 1; -fx-padding: 5 16 5 16;" +
                        "-fx-font-size: 12px; -fx-cursor: hand;"
                );
                // Fade in
                FadeTransition ft = new FadeTransition(Duration.millis(180), expandedPanel);
                ft.setFromValue(0); ft.setToValue(1); ft.play();
            } else {
                expandedPanel.setVisible(false);
                expandedPanel.setManaged(false);
                toggleBtn.setText("＋  Tonight's Extras");
                toggleBtn.setStyle(
                        "-fx-background-color: transparent;" +
                        "-fx-text-fill: " + C_MUTED + ";" +
                        "-fx-border-color: " + C_BORDER + ";" +
                        "-fx-border-radius: 20; -fx-background-radius: 20;" +
                        "-fx-border-width: 1; -fx-padding: 5 16 5 16;" +
                        "-fx-font-size: 12px; -fx-cursor: hand;"
                );
            }
        });

        VBox section = new VBox(8, toggleBtn, expandedPanel);
        section.setAlignment(Pos.CENTER);
        return section;
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void styleToggleBtn(Button btn, boolean active) {
        btn.setStyle(
                "-fx-background-color: " + (active ? C_ACCENT : "transparent") + ";" +
                "-fx-text-fill: " + (active ? C_BG : C_MUTED) + ";" +
                "-fx-border-color: transparent;" +
                "-fx-background-radius: 7;" +
                "-fx-padding: 8 20 8 20;" +
                "-fx-font-size: 12px; -fx-cursor: hand;" +
                "-fx-font-weight: " + (active ? "bold" : "normal") + ";"
        );
    }

    private void launchSuggestions(String request, boolean inspireMode) {
        navigator.showRecipeSuggestions(request, inspireMode, sessionExtras);
    }
}
