package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.Pantry;
import com.github.shanebeee.recipeapp.model.UserProfile;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Multi-step onboarding wizard.
 *
 * Step 1 — Name + Dietary restrictions + Allergies
 * Step 2 — Pantry (dry goods, spices, fridge, freezer) via AI chat
 * Step 3 — Food preferences (likes/dislikes) via AI chat
 * Step 4 — Done!
 *
 * Chat bubbles use BaseScreen.addChatBubble() which routes AI messages through
 * MarkdownRenderer so **bold**, ## headings, and bullet lists display correctly.
 */
public class OnboardingScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private int currentStep = 0;
    private static final int TOTAL_STEPS = 4;

    private final UserProfile profile;

    // Step 1 widgets
    private TextField nameField;
    private TextArea restrictionsArea;
    private TextArea allergiesArea;

    // Step 2 — Pantry chat
    private VBox pantryChat;
    private ScrollPane pantryChatScroll;
    private TextField pantryInput;
    private boolean pantryAiStarted = false;
    private final List<String> pantryConversation = new ArrayList<>();

    // Step 3 — Preference chat
    private VBox prefChat;
    private ScrollPane prefChatScroll;
    private TextField prefInput;
    private boolean prefAiStarted = false;
    private final List<String> prefConversation = new ArrayList<>();

    private BorderPane root;
    private VBox contentArea;
    private HBox stepIndicatorRow;
    private Button nextBtn;
    private Button backBtn;

    public OnboardingScreen(ScreenNavigator navigator) {
        this.navigator = navigator;
        this.profile = AppContext.get().getProfile();
    }

    @Override
    public Parent getRoot() {
        root = new BorderPane();
        root.getStyleClass().add("screen-root");
        applyStyles(root);
        root.setTop(buildHeader());

        stepIndicatorRow = buildStepIndicator();
        contentArea = new VBox(20);
        contentArea.setPadding(new Insets(24, 48, 24, 48));

        root.setBottom(buildNavRow());
        VBox mainContent = new VBox(16, stepIndicatorRow, contentArea);
        mainContent.setPadding(new Insets(24, 0, 0, 0));
        root.setCenter(mainContent);

        renderStep();
        return root;
    }

    // -------------------------------------------------------------------------
    // Step rendering
    // -------------------------------------------------------------------------

    private void renderStep() {
        contentArea.getChildren().clear();
        updateStepIndicator();
        switch (currentStep) {
            case 0 -> renderStep1();
            case 1 -> renderStep2();
            case 2 -> renderStep3();
            case 3 -> renderStep4();
        }
        backBtn.setDisable(currentStep == 0);
        nextBtn.setText(currentStep == TOTAL_STEPS - 1 ? "Finish  ✓" : "Next  →");
    }

    private void renderStep1() {
        Label heading = new Label("Let's get to know you");
        heading.getStyleClass().add("label-heading");
        Label sub = new Label("First, a few basics so the AI knows how to cook for you.");
        sub.getStyleClass().add("label-subheading");

        nameField = new TextField(profile.getUserName());
        nameField.setPromptText("What should we call you?");
        nameField.setMaxWidth(360);

        restrictionsArea = new TextArea(String.join(", ", profile.getDietaryRestrictions()));
        restrictionsArea.setPromptText("e.g. vegetarian, vegan, gluten-free... (or leave blank)");
        restrictionsArea.setPrefRowCount(2);
        restrictionsArea.setMaxWidth(480);
        restrictionsArea.setWrapText(true);

        allergiesArea = new TextArea(String.join(", ", profile.getAllergies()));
        allergiesArea.setPromptText("e.g. peanuts, shellfish, dairy... (or leave blank)");
        allergiesArea.setPrefRowCount(2);
        allergiesArea.setMaxWidth(480);
        allergiesArea.setWrapText(true);

        contentArea.getChildren().addAll(heading, sub,
                sectionLabel("Your name"), nameField,
                sectionLabel("Dietary restrictions"), restrictionsArea,
                sectionLabel("Allergies"), allergiesArea);
    }

    private void renderStep2() {
        Label heading = new Label("What's in your kitchen?");
        heading.getStyleClass().add("label-heading");
        Label sub = new Label("Chat with the AI to build your pantry inventory. It'll ask about each category.");
        sub.getStyleClass().add("label-subheading");

        pantryChat = new VBox(10);
        pantryChat.setPadding(new Insets(12));

        pantryChatScroll = new ScrollPane(pantryChat);
        pantryChatScroll.setFitToWidth(true);
        pantryChatScroll.setPrefHeight(320);
        pantryChatScroll.getStyleClass().add("scroll-pane");

        pantryInput = new TextField();
        pantryInput.setPromptText("Type your response here…");
        HBox.setHgrow(pantryInput, Priority.ALWAYS);

        Button sendBtn = new Button("Send");
        sendBtn.getStyleClass().addAll("button", "button-primary");

        HBox inputRow = new HBox(10, pantryInput, sendBtn);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        Runnable send = () -> {
            String msg = pantryInput.getText().strip();
            if (msg.isEmpty()) return;
            pantryInput.clear();
            addChatBubble(pantryChat, msg, true);
            pantryConversation.add("User: " + msg);
            scrollToBottom(pantryChatScroll);
            sendPantryMessage(msg);
        };
        sendBtn.setOnAction(e -> send.run());
        pantryInput.setOnAction(e -> send.run());

        contentArea.getChildren().addAll(heading, sub, pantryChatScroll, inputRow);
        VBox.setVgrow(pantryChatScroll, Priority.ALWAYS);

        if (!pantryAiStarted) { pantryAiStarted = true; startPantryChat(); }
    }

    private void renderStep3() {
        Label heading = new Label("Food preferences");
        heading.getStyleClass().add("label-heading");
        Label sub = new Label("Tell the AI what you love and what you'd rather skip.");
        sub.getStyleClass().add("label-subheading");

        prefChat = new VBox(10);
        prefChat.setPadding(new Insets(12));

        prefChatScroll = new ScrollPane(prefChat);
        prefChatScroll.setFitToWidth(true);
        prefChatScroll.setPrefHeight(320);
        prefChatScroll.getStyleClass().add("scroll-pane");

        prefInput = new TextField();
        prefInput.setPromptText("Type your response here…");
        HBox.setHgrow(prefInput, Priority.ALWAYS);

        Button sendBtn = new Button("Send");
        sendBtn.getStyleClass().addAll("button", "button-primary");

        HBox inputRow = new HBox(10, prefInput, sendBtn);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        Runnable send = () -> {
            String msg = prefInput.getText().strip();
            if (msg.isEmpty()) return;
            prefInput.clear();
            addChatBubble(prefChat, msg, true);
            prefConversation.add("User: " + msg);
            scrollToBottom(prefChatScroll);
            sendPrefMessage(msg);
        };
        sendBtn.setOnAction(e -> send.run());
        prefInput.setOnAction(e -> send.run());

        contentArea.getChildren().addAll(heading, sub, prefChatScroll, inputRow);
        VBox.setVgrow(prefChatScroll, Priority.ALWAYS);

        if (!prefAiStarted) { prefAiStarted = true; startPrefChat(); }
    }

    private void renderStep4() {
        Label emoji = emojiLabel("🎉", 64);
        Label heading = new Label("You're all set!");
        heading.getStyleClass().add("label-title");
        Label sub = new Label("Your profile is saved. The AI now knows your kitchen and your taste.");
        sub.getStyleClass().add("label-subheading");
        String name = profile.getUserName().isBlank() ? "Chef" : profile.getUserName();
        Label msg = new Label("Welcome, " + name + "! Head to the main screen to ask what's for dinner.");
        msg.getStyleClass().add("label");
        msg.setWrapText(true);
        msg.setMaxWidth(480);

        VBox box = new VBox(16, emoji, heading, sub, msg);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(40, 0, 40, 0));
        contentArea.setAlignment(Pos.CENTER);
        contentArea.getChildren().add(box);
    }

    // -------------------------------------------------------------------------
    // AI chat
    // -------------------------------------------------------------------------

    private void startPantryChat() {
        String firstMsg = "Let's stock your virtual pantry! I'll ask about each area of your kitchen one by one. " +
                "Starting with your **pantry** — what dry goods, canned items, pasta, sauces, or other shelf-stable " +
                "foods do you have on hand? Just list what comes to mind!";
        pantryConversation.add("AI: " + firstMsg);
        Platform.runLater(() -> { addChatBubble(pantryChat, firstMsg, false); scrollToBottom(pantryChatScroll); });
    }

    private void sendPantryMessage(String userMsg) {
        String system = "You are helping a user inventory their pantry for a recipe app. " +
                "Ask about these categories in order: Pantry (dry goods), Spices, Fridge, Freezer. " +
                "Once all four are covered, say: 'PANTRY_COMPLETE' on its own line, " +
                "then summarize all items in JSON like: " +
                "{\"pantry\":[...],\"spices\":[...],\"fridge\":[...],\"freezer\":[...]}. " +
                "Do NOT use markdown formatting in your responses — plain text only.";

        setInputDisabled(pantryInput, true);
        AppContext.get().getAi().chat(system, String.join("\n", pantryConversation) + "\nUser: " + userMsg)
                .thenAcceptAsync(reply -> Platform.runLater(() -> {
                    setInputDisabled(pantryInput, false);
                    pantryConversation.add("AI: " + reply);
                    if (reply.contains("PANTRY_COMPLETE")) {
                        parsePantryJson(reply);
                        String display = reply.substring(0, reply.indexOf("PANTRY_COMPLETE")).strip();
                        if (!display.isBlank()) addChatBubble(pantryChat, display, false);
                        addChatBubble(pantryChat, "✅ Pantry inventory saved! Click Next to continue.", false);
                    } else {
                        addChatBubble(pantryChat, reply, false);
                    }
                    scrollToBottom(pantryChatScroll);
                }));
    }

    private void startPrefChat() {
        String firstMsg = "Now let's talk about what you actually enjoy eating! " +
                "What are some of your favourite foods or dishes — things you'd be excited to cook or eat?";
        prefConversation.add("AI: " + firstMsg);
        Platform.runLater(() -> { addChatBubble(prefChat, firstMsg, false); scrollToBottom(prefChatScroll); });
    }

    private void sendPrefMessage(String userMsg) {
        String system = "You are learning a user's food preferences for a recipe app. " +
                "Ask about: favourite foods/dishes, then foods they dislike or avoid, " +
                "then favourite cuisines. " +
                "Once you have a good picture, say 'PREFS_COMPLETE' on its own line, " +
                "then output JSON: {\"liked\":[...],\"disliked\":[...],\"cuisines\":[...]}. " +
                "Do NOT use markdown formatting in your responses — plain text only.";

        setInputDisabled(prefInput, true);
        AppContext.get().getAi().chat(system, String.join("\n", prefConversation) + "\nUser: " + userMsg)
                .thenAcceptAsync(reply -> Platform.runLater(() -> {
                    setInputDisabled(prefInput, false);
                    prefConversation.add("AI: " + reply);
                    if (reply.contains("PREFS_COMPLETE")) {
                        parsePrefsJson(reply);
                        String display = reply.substring(0, reply.indexOf("PREFS_COMPLETE")).strip();
                        if (!display.isBlank()) addChatBubble(prefChat, display, false);
                        addChatBubble(prefChat, "✅ Preferences saved! Click Next to finish.", false);
                    } else {
                        addChatBubble(prefChat, reply, false);
                    }
                    scrollToBottom(prefChatScroll);
                }));
    }

    // -------------------------------------------------------------------------
    // JSON parsers
    // -------------------------------------------------------------------------

    private void parsePantryJson(String text) {
        try {
            int s = text.indexOf('{'), e = text.lastIndexOf('}');
            if (s < 0 || e < 0) return;
            com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode node = om.readTree(text.substring(s, e + 1));
            Pantry pantry = profile.getPantry();
            pantry.setPantryItems(jsonArrayToList(node.path("pantry")));
            pantry.setSpices(jsonArrayToList(node.path("spices")));
            pantry.setFridgeItems(jsonArrayToList(node.path("fridge")));
            pantry.setFreezerItems(jsonArrayToList(node.path("freezer")));
            AppContext.get().saveProfile();
        } catch (Exception ignored) {}
    }

    private void parsePrefsJson(String text) {
        try {
            int s = text.indexOf('{'), e = text.lastIndexOf('}');
            if (s < 0 || e < 0) return;
            com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode node = om.readTree(text.substring(s, e + 1));
            profile.setLikedFoods(jsonArrayToList(node.path("liked")));
            profile.setDislikedFoods(jsonArrayToList(node.path("disliked")));
            profile.setCuisinePreferences(jsonArrayToList(node.path("cuisines")));
            AppContext.get().saveProfile();
        } catch (Exception ignored) {}
    }

    private List<String> jsonArrayToList(com.fasterxml.jackson.databind.JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node.isArray()) node.forEach(n -> list.add(n.asText()));
        return list;
    }

    // -------------------------------------------------------------------------
    // Navigation
    // -------------------------------------------------------------------------

    private void onNext() {
        if (currentStep == 0) saveStep1();
        if (currentStep == TOTAL_STEPS - 1) {
            profile.setOnboardingComplete(true);
            AppContext.get().saveProfile();
            navigator.showMain();
            return;
        }
        currentStep++;
        renderStep();
    }

    private void saveStep1() {
        profile.setUserName(nameField.getText().strip());
        profile.setDietaryRestrictions(splitCommas(restrictionsArea.getText()));
        profile.setAllergies(splitCommas(allergiesArea.getText()));
        AppContext.get().saveProfile();
    }

    private List<String> splitCommas(String text) {
        return Arrays.stream(text.split(","))
                .map(String::strip).filter(s -> !s.isBlank()).collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // UI helpers
    // -------------------------------------------------------------------------

    private VBox buildHeader() {
        HBox titleRow = emojiText("🍳", "  RecipeApp  —  Setup", 20,
                "-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #e8dfc8;", 4);
        titleRow.setPadding(new Insets(16, 32, 16, 32));
        VBox header = new VBox(titleRow);
        header.setStyle("-fx-background-color: #131920; -fx-border-color: #2a3040; -fx-border-width: 0 0 1 0;");
        return header;
    }

    private HBox buildStepIndicator() {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(0, 0, 8, 0));
        String[] labels = {"About You", "Pantry", "Preferences", "Done"};
        for (int i = 0; i < TOTAL_STEPS; i++) {
            row.getChildren().add(buildStepCircle(i + 1, labels[i], i));
            if (i < TOTAL_STEPS - 1) {
                Region line = new Region();
                line.setPrefWidth(40);
                line.setPrefHeight(2);
                line.setStyle("-fx-background-color: #5a3e30;");
                row.getChildren().add(line);
            }
        }
        return row;
    }

    private VBox buildStepCircle(int num, String label, int stepIndex) {
        Label circle = new Label(String.valueOf(num));
        circle.setAlignment(Pos.CENTER);
        circle.setStyle("-fx-min-width: 32px; -fx-min-height: 32px; -fx-max-width: 32px; -fx-max-height: 32px;" +
                "-fx-background-radius: 50%; -fx-alignment: center; -fx-font-size: 13px; -fx-font-weight: bold;");
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #a08070;");
        VBox box = new VBox(4, circle, lbl);
        box.setAlignment(Pos.CENTER);
        box.setUserData(new Object[]{circle, stepIndex});
        return box;
    }

    private void updateStepIndicator() {
        if (stepIndicatorRow == null) return;
        stepIndicatorRow.getChildren().forEach(node -> {
            if (node instanceof VBox vbox && vbox.getUserData() instanceof Object[] data) {
                Label circle = (Label) data[0];
                int idx = (int) data[1];
                if (idx < currentStep)
                    circle.setStyle(circle.getStyle() + "-fx-background-color: #4a8a6a; -fx-text-fill: white;");
                else if (idx == currentStep)
                    circle.setStyle(circle.getStyle() + "-fx-background-color: #c9a84c; -fx-text-fill: #0d1117;");
                else
                    circle.setStyle(circle.getStyle() + "-fx-background-color: #1e2535; -fx-text-fill: #5a6878;" +
                            "-fx-border-color: #2a3040; -fx-border-width: 2;");
            }
        });
    }

    private HBox buildNavRow() {
        backBtn = new Button("← Back");
        backBtn.getStyleClass().add("button");
        backBtn.setDisable(true);
        backBtn.setOnAction(e -> { if (currentStep > 0) { currentStep--; renderStep(); } });

        nextBtn = new Button("Next  →");
        nextBtn.getStyleClass().addAll("button", "button-primary");
        nextBtn.setOnAction(e -> onNext());

        HBox row = new HBox(12, backBtn, nextBtn);
        row.setAlignment(Pos.CENTER_RIGHT);
        row.setPadding(new Insets(16, 48, 24, 48));
        row.setStyle("-fx-background-color: #0d1117; -fx-border-color: #2a3040; -fx-border-width: 1 0 0 0;");
        return row;
    }

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: #a08070; -fx-font-size: 12px; -fx-font-style: italic;");
        return l;
    }

    private void scrollToBottom(ScrollPane sp) { Platform.runLater(() -> sp.setVvalue(1.0)); }
    private void setInputDisabled(TextField f, boolean d) { if (f != null) f.setDisable(d); }
}
