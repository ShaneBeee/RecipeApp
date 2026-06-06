package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.UserProfile;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

public class MainScreen extends BaseScreen {

    public enum Tab {DINNER, CHAT, HISTORY, SETTINGS}

    private final ScreenNavigator navigator;
    private final Tab activeTab;

    public MainScreen(ScreenNavigator navigator) {
        this(navigator, Tab.DINNER);
    }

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

        sidebar.getChildren().addAll(logo, appName, dinnerBtn, chatBtn, historyBtn, settingsBtn, spacer, userLabel);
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

    private VBox buildHomeContent() {
        VBox content = new VBox(32);
        content.getStyleClass().add("content-area");
        content.setAlignment(Pos.TOP_CENTER);

        String name = AppContext.get().getProfile().getUserName();
        String greeting = name.isBlank() ? "What's for dinner?" : "What's for dinner, " + name + "?";

        Label heading = new Label(greeting);
        heading.getStyleClass().add("label-title");
        heading.setTextAlignment(TextAlignment.CENTER);
        heading.setAlignment(Pos.CENTER);
        heading.setMaxWidth(Double.MAX_VALUE);

        Label sub = new Label("Tell me what you're in the mood for, what you need to use up,\nor just ask and I'll suggest something based on your pantry.");
        sub.getStyleClass().add("label-subheading");
        sub.setTextAlignment(TextAlignment.CENTER);
        sub.setAlignment(Pos.CENTER);
        sub.setWrapText(true);
        sub.setMaxWidth(600);

        Label chipsLabel = new Label("Quick prompts:");
        chipsLabel.getStyleClass().add("label-muted");

        FlowPane chips = new FlowPane(8, 8);
        chips.setAlignment(Pos.CENTER);
        chips.setMaxWidth(640);

        String[] quickPrompts = {
            "Something quick (under 30 min)", "Use up my chicken breasts",
            "Comfort food tonight", "Impress a guest — something fancy",
            "Vegetarian tonight", "Pasta dish"
        };

        TextArea requestArea = new TextArea();
        requestArea.setPromptText("e.g. \"I have some asparagus I need to use up tonight, and I'm thinking chicken or pork…\"");
        requestArea.setPrefRowCount(4);
        requestArea.setMaxWidth(640);
        requestArea.setWrapText(true);

        for (String prompt : quickPrompts) {
            Button chip = new Button(prompt);
            chip.getStyleClass().add("chip");
            chip.setStyle(chip.getStyle() + "-fx-cursor: hand;");
            chip.setOnAction(e -> {
                requestArea.setText(prompt);
                launchSuggestions(prompt);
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
        askBtn.setOnAction(e -> launchSuggestions(requestArea.getText().strip()));

        content.getChildren().addAll(heading, sub, new Separator(), chipsLabel, chips, requestArea, askBtn);
        return content;
    }

    private void launchSuggestions(String request) {
        navigator.showRecipeSuggestions(request);
    }
}
