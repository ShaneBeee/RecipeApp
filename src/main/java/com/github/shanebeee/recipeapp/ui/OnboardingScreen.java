package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.ai.RetryStatusListener;
import com.github.shanebeee.recipeapp.model.Pantry;
import com.github.shanebeee.recipeapp.model.UserProfile;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Multi-step onboarding wizard — Midnight & Gold theme.
 *
 * Step 1 — Name + Dietary restrictions + Allergies (chip inputs)
 * Step 2 — Kitchen appliances (toggle buttons)
 * Step 3 — Pantry inventory (AI chat)
 * Step 4 — Food preferences (AI chat)
 * Step 5 — Done! (explains the two suggestion modes)
 */
public class OnboardingScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private int currentStep = 0;
    private static final int TOTAL_STEPS = 5;

    private final UserProfile profile;

    // Step 1
    private TextField nameField;
    private ChipInputField restrictionsChips;
    private ChipInputField allergiesChips;

    // Step 2 — Appliances
    private final Map<String, ToggleButton> applianceToggles = new LinkedHashMap<>();

    // Step 3 — Pantry chat
    private VBox pantryChat;
    private ScrollPane pantryChatScroll;
    private boolean pantryChatLocked = true; // auto-scroll unless user scrolls up
    private TextField pantryInput;
    private boolean pantryAiStarted = false;
    private final List<String> pantryConversation = new ArrayList<>();
    private int pantryStep = 0; // Tracks which category we're on: 0=pantry, 1=spices, 2=fridge, 3=freezer

    // Step 4 — Preferences chat
    private VBox prefChat;
    private ScrollPane prefChatScroll;
    private boolean prefChatLocked = true;
    private TextField prefInput;
    private boolean prefAiStarted = false;
    private int prefStep = 0; // 0=likes, 1=dislikes, 2=cuisines
    private final List<String> prefConversation = new ArrayList<>();

    private BorderPane root;
    private VBox contentArea;
    private ScrollPane contentScroll; // outer scroll — needed to scroll to chat bottom
    private HBox stepIndicatorRow;
    private Button nextBtn;
    private Button backBtn;

    private static final String[][] PRESET_APPLIANCES = {
            {"🌬️", "Air Fryer"},      {"⚡",  "Instant Pot"},
            {"🍳",  "Cast Iron Pan"},  {"🥘",  "Slow Cooker"},
            {"🔥",  "BBQ / Grill"},    {"🍞",  "Bread Maker"},
            {"🧇",  "Waffle Iron"},    {"🥞",  "Griddle"},
            {"🫙",  "Blender"},        {"⚙️", "Food Processor"},
            {"🍵",  "Rice Cooker"},    {"☕",  "Coffee Maker"},
            {"📡",  "Microwave"},      {"🥪",  "Toaster / Toaster Oven"},
            {"🌡️", "Sous Vide"},      {"🍕",  "Pizza Stone"},
    };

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
        root.setBottom(buildNavRow());

        stepIndicatorRow = buildStepIndicator();
        contentArea = new VBox(20);
        contentArea.setPadding(new Insets(24, 64, 24, 64));

        contentScroll = new ScrollPane(contentArea);
        contentScroll.setFitToWidth(true);
        contentScroll.getStyleClass().add("scroll-pane");

        VBox mainContent = new VBox(0, stepIndicatorRow, contentScroll);
        VBox.setVgrow(contentScroll, Priority.ALWAYS);
        root.setCenter(mainContent);

        renderStep();
        return root;
    }

    // -------------------------------------------------------------------------
    // Step rendering
    // -------------------------------------------------------------------------

    private void renderStep() {
        contentArea.getChildren().clear();
        contentArea.setAlignment(Pos.TOP_LEFT);
        updateStepIndicator();

        switch (currentStep) {
            case 0 -> renderStep1();
            case 1 -> renderStep2();
            case 2 -> renderStep3();
            case 3 -> renderStep4();
            case 4 -> renderStep5();
        }

        backBtn.setDisable(currentStep == 0);
        nextBtn.setText(currentStep == TOTAL_STEPS - 1 ? "Let's Cook!  🍳" : "Next  →");
    }

    // Step 1 — About You
    private void renderStep1() {
        Label heading = new Label("Welcome to RecipeApp!");
        heading.getStyleClass().add("label-title");

        Label sub = new Label("Let's set up your profile so the AI can cook for you specifically.");
        sub.getStyleClass().add("label-subheading");
        sub.setWrapText(true);

        nameField = new TextField(profile.getUserName());
        nameField.setPromptText("What should we call you?");
        nameField.setMaxWidth(360);

        restrictionsChips = new ChipInputField(
                "Type and press Enter  (e.g. vegetarian, gluten-free…)",
                profile.getDietaryRestrictions());
        allergiesChips = new ChipInputField(
                "Type and press Enter  (e.g. peanuts, shellfish…)",
                profile.getAllergies());

        Label allergyNote = new Label("⚠  Allergies are treated as hard restrictions — the AI will never suggest these.");
        allergyNote.setStyle("-fx-text-fill: " + C_DANGER + "; -fx-font-size: 11px;");

        contentArea.getChildren().addAll(
                heading, sub, new Separator(),
                sectionLabel("Your name"), nameField,
                sectionLabel("Dietary restrictions  (optional)"), restrictionsChips,
                sectionLabel("Allergies  (optional)"), allergiesChips, allergyNote
        );
    }

    // Step 2 — Appliances
    private void renderStep2() {
        Label heading = new Label("Your Kitchen");
        heading.getStyleClass().add("label-heading");

        Label sub = new Label(
                "Tell us what appliances you have — the AI will tailor recipes to use them. " +
                "For example: air fryer alternatives, Instant Pot shortcuts, and more.");
        sub.getStyleClass().add("label-subheading");
        sub.setWrapText(true);

        Label hint = new Label("Click to toggle — highlighted means you have it. You can change this later in Settings.");
        hint.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");

        List<String> owned = profile.getAppliances();

        FlowPane grid = new FlowPane(10, 10);
        grid.setMaxWidth(Double.MAX_VALUE);
        grid.setPadding(new Insets(8, 0, 8, 0));

        applianceToggles.clear();
        for (String[] ap : PRESET_APPLIANCES) {
            String icon = ap[0];
            String name = ap[1];
            boolean have = owned.contains(name);

            Label iconLbl = emojiLabel(icon, 14);
            Label textLbl = new Label(name);
            textLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (have ? C_TEXT : C_MUTED) + ";");

            HBox content = new HBox(6, iconLbl, textLbl);
            content.setAlignment(Pos.CENTER_LEFT);

            ToggleButton btn = new ToggleButton();
            btn.setGraphic(content);
            btn.setSelected(have);
            applyApplianceStyle(btn, have);
            btn.selectedProperty().addListener((obs, wasOn, isOn) -> {
                applyApplianceStyle(btn, isOn);
                textLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (isOn ? C_TEXT : C_MUTED) + ";");
            });

            applianceToggles.put(name, btn);
            grid.getChildren().add(btn);
        }

        Label skipNote = new Label("Don't worry if you're not sure — you can update this any time in Settings.");
        skipNote.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 11px; -fx-font-style: italic;");

        contentArea.getChildren().addAll(heading, sub, hint, grid, skipNote);
    }

    private void applyApplianceStyle(ToggleButton btn, boolean selected) {
        if (selected) {
            btn.setStyle("-fx-background-color: derive(" + C_ACCENT + ", -45%); " +
                    "-fx-border-color: " + C_ACCENT + ";" +
                    "-fx-border-radius: 8; -fx-background-radius: 8; -fx-border-width: 1.5;" +
                    "-fx-padding: 7 14 7 10; -fx-cursor: hand;" +
                    "-fx-effect: dropshadow(gaussian, rgba(201,168,76,0.35), 6, 0, 0, 1);");
        } else {
            btn.setStyle("-fx-background-color: " + C_SURFACE + "; -fx-border-color: " + C_BORDER + ";" +
                    "-fx-border-radius: 8; -fx-background-radius: 8; -fx-border-width: 1;" +
                    "-fx-padding: 7 14 7 10; -fx-cursor: hand;");
        }
    }

    // Step 3 — Pantry chat
    private void renderStep3() {
        // Always reset so stale conversation history never carries into a fresh session
        pantryConversation.clear();
        pantryStep = 0;
        pantryAiStarted = false;
        Label heading = new Label("What's in your kitchen?");
        heading.getStyleClass().add("label-heading");

        Label sub = new Label(
                "Chat with the AI to set up your pantry. It'll ask about each area — " +
                "dry goods, spices, fridge, and freezer. Just answer naturally!");
        sub.getStyleClass().add("label-subheading");
        sub.setWrapText(true);

        Label skipHint = new Label("💡 No pantry yet? That's fine — just say \"nothing\" and use Inspire Me mode to get started.");
        skipHint.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");
        skipHint.setWrapText(true);

        pantryChat = new VBox(10);
        pantryChat.setPadding(new Insets(12));

        pantryChatScroll = new ScrollPane(pantryChat);
        pantryChatScroll.setFitToWidth(true);
        pantryChatScroll.setPrefHeight(300);
        pantryChatScroll.getStyleClass().add("scroll-pane");
        // Lock to bottom unless user scrolls up
        pantryChatScroll.vvalueProperty().addListener((obs, oldVal, newVal) -> {
            double max = pantryChatScroll.getVmax();
            pantryChatLocked = (newVal.doubleValue() >= max - 0.01);
        });
        // Auto-scroll on content height change — use pulse listener for post-layout timing
        pantryChat.heightProperty().addListener((obs, oldH, newH) -> {
            if (pantryChatLocked) {
                Platform.runLater(() -> pantryChatScroll.setVvalue(pantryChatScroll.getVmax()));
            }
        });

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
            sendPantryMessage();
        };
        sendBtn.setOnAction(e -> send.run());
        pantryInput.setOnAction(e -> send.run());

        contentArea.getChildren().addAll(heading, sub, skipHint, pantryChatScroll, inputRow);

        if (!pantryAiStarted) { pantryAiStarted = true; startPantryChat(); }
    }

    // Step 4 — Preferences chat
    private void renderStep4() {
        // Always reset so stale conversation history never carries into a fresh session
        prefConversation.clear();
        prefAiStarted = false;
        prefStep = 0;
        Label heading = new Label("Your Food Preferences");
        heading.getStyleClass().add("label-heading");

        Label sub = new Label("Tell the AI what you love and what you'd rather skip.");
        sub.getStyleClass().add("label-subheading");
        sub.setWrapText(true);

        prefChat = new VBox(10);
        prefChat.setPadding(new Insets(12));

        prefChatScroll = new ScrollPane(prefChat);
        prefChatScroll.setFitToWidth(true);
        prefChatScroll.setPrefHeight(300);
        prefChatScroll.getStyleClass().add("scroll-pane");
        // Lock to bottom unless user scrolls up
        prefChatScroll.vvalueProperty().addListener((obs, oldVal, newVal) -> {
            double max = prefChatScroll.getVmax();
            prefChatLocked = (newVal.doubleValue() >= max - 0.01);
        });
        prefChat.heightProperty().addListener((obs, oldH, newH) -> {
            if (prefChatLocked) {
                Platform.runLater(() -> prefChatScroll.setVvalue(prefChatScroll.getVmax()));
            }
        });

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
            sendPrefMessage();
        };
        sendBtn.setOnAction(e -> send.run());
        prefInput.setOnAction(e -> send.run());

        contentArea.getChildren().addAll(heading, sub, prefChatScroll, inputRow);

        if (!prefAiStarted) { prefAiStarted = true; startPrefChat(); }
    }

    // Step 5 — Done
    private void renderStep5() {
        contentArea.setAlignment(Pos.CENTER);

        String name = profile.getUserName().isBlank() ? "Chef" : profile.getUserName();
        boolean hasPantry = !profile.getPantry().getPantryItems().isEmpty()
                || !profile.getPantry().getFridgeItems().isEmpty()
                || !profile.getPantry().getFreezerItems().isEmpty();

        Label emoji = emojiLabel("🎉", 56);

        Label heading = new Label("You're all set, " + name + "!");
        heading.getStyleClass().add("label-title");
        heading.setAlignment(Pos.CENTER);

        Label sub = new Label("Your profile is saved. Here's how to get the most out of RecipeApp:");
        sub.getStyleClass().add("label-subheading");
        sub.setAlignment(Pos.CENTER);
        sub.setWrapText(true);
        sub.setMaxWidth(560);

        VBox pantryCard = buildModeCard(
                "🥦  Use What I Have",
                hasPantry
                        ? "Suggests dinners using only what's already in your pantry. Great for everyday cooking."
                        : "Once you've added pantry items in Settings, this mode will suggest meals from what you have.",
                hasPantry ? C_ACCENT : C_MUTED,
                hasPantry
        );

        VBox inspireCard = buildModeCard(
                "✨  Inspire Me",
                "Suggests anything — includes a shopping list of what you need to buy. " +
                (hasPantry ? "Perfect when you want something special." : "Start here while you're getting set up!"),
                C_GREEN,
                !hasPantry
        );

        Label tip = new Label(hasPantry
                ? "Tip: You can add 'Tonight's Extras' on the main screen for ingredients you have today but don't normally stock."
                : "Tip: Head to Settings any time to add your pantry items — the more you add, the better the suggestions!");
        tip.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");
        tip.setWrapText(true);
        tip.setMaxWidth(560);
        tip.setAlignment(Pos.CENTER);

        HBox modeCards = new HBox(20, pantryCard, inspireCard);
        modeCards.setAlignment(Pos.CENTER);

        VBox box = new VBox(16, emoji, heading, sub, modeCards, tip);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(20, 0, 20, 0));
        contentArea.getChildren().add(box);
    }

    private VBox buildModeCard(String title, String desc, String accentColor, boolean highlighted) {
        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + accentColor + ";");

        Label descLbl = new Label(desc);
        descLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + C_MUTED + ";");
        descLbl.setWrapText(true);
        descLbl.setMaxWidth(220);

        VBox card = new VBox(8, titleLbl, descLbl);
        card.setPrefWidth(240);
        card.setStyle(
                "-fx-background-color: " + C_SURFACE + ";" +
                "-fx-border-color: " + (highlighted ? accentColor : C_BORDER) + ";" +
                "-fx-border-radius: 10; -fx-background-radius: 10;" +
                "-fx-border-width: " + (highlighted ? "2" : "1") + ";" +
                "-fx-padding: 16;" +
                (highlighted ? "-fx-effect: dropshadow(gaussian, rgba(201,168,76,0.2), 8, 0, 0, 2);" : "")
        );
        return card;
    }

    // -------------------------------------------------------------------------
    // AI chat — Pantry
    // -------------------------------------------------------------------------

    /**
     * Shows a simple static question for the next category without making an AI call.
     * This ensures the user gets to answer before sendPantryMessage() is triggered.
     */
    private void askNextCategory() {
        String[] questions = {
            "What pasta, rice, canned goods, or other dry goods do you have?",
            "What spices and seasonings do you have on hand?",
            "What's currently in your fridge?",
            "And finally — what do you have in your freezer?"
        };
        if (pantryStep < questions.length) {
            addChatBubble(pantryChat, questions[pantryStep], false);
        }
    }

    private void startPantryChat() {
        String msg = "Let's stock your virtual pantry! I'll ask about each area one by one.\n\n" +
                "Starting with your dry goods — what pasta, rice, canned goods, sauces, " +
                "or other shelf-stable items do you have? Just list what comes to mind, " +
                "or say \"nothing\" to skip.";
        pantryConversation.add("AI: " + msg);
        Platform.runLater(() -> { addChatBubble(pantryChat, msg, false); scrollToBottom(pantryChatScroll); });
    }

    private void sendPantryMessage() {
        String[] categories = {"Pantry/dry goods", "Spices & seasonings", "Fridge", "Freezer"};
        String currentCategory = categories[pantryStep];
        boolean isLast = pantryStep == 3;

        // The question was already asked by startPantryChat() or askNextCategory().
        // The AI's only job here is to acknowledge the user's answer and output the signal.
        String system = "You are collecting pantry inventory. " +
                "The user has just told you what is in their " + currentCategory + ".\n" +
                "\n" +
                "Your job:\n" +
                "1. Write ONE brief friendly sentence acknowledging what they shared\n" +
                "2. Do NOT ask any questions\n" +
                "3. Do NOT mention other pantry categories\n" +
                (isLast
                    ? "4. Then output 'PANTRY_COMPLETE' on its own line, followed by the JSON\n\n" +
                      "JSON format:\n" +
                      "{\"pantry\":[\"item1\",\"item2\"],\"spices\":[\"item1\"],\"fridge\":[\"item1\"],\"freezer\":[\"item1\"]}\n" +
                      "Each array element is a SINGLE item string — NOT comma-separated.\n"
                    : "4. Then output 'NEXT_CATEGORY' on its own line and stop\n") +
                "Plain text only — no markdown, no ** symbols.";

        setInputDisabled(pantryInput, true);
        HBox thinkingBubble = addThinkingBubble(pantryChat);
        scrollToBottom(pantryChatScroll);
        RetryStatusListener.set(delaySecs -> startCountdownInBubble(thinkingBubble, delaySecs));
        AppContext.get().getAi()
                .chat(system, String.join("\n", pantryConversation))
                .thenAcceptAsync(reply -> Platform.runLater(() -> {
                    RetryStatusListener.set(null);
                    removeThinkingBubble(pantryChat, thinkingBubble);
                    setInputDisabled(pantryInput, false);
                    pantryConversation.add("AI: " + reply);

                    if (reply.contains("PANTRY_COMPLETE")) {
                        parsePantryJson(reply);
                        String display = reply.substring(0, reply.indexOf("PANTRY_COMPLETE")).strip();
                        display = stripConversationPrefixes(display);
                        if (!display.isBlank()) addChatBubble(pantryChat, display, false);
                        addChatBubble(pantryChat, "✅  Pantry saved! Hit Next when you're ready.", false);
                        scrollToBottom(pantryChatScroll);
                    } else if (reply.contains("NEXT_CATEGORY")) {
                        // Advance to next category — do NOT auto-call sendPantryMessage().
                        // The next sendPantryMessage() call will be triggered by the user's
                        // next message, at which point pantryStep already points to the new category.
                        pantryStep++;
                        String display = reply.substring(0, reply.indexOf("NEXT_CATEGORY")).strip();
                        display = stripConversationPrefixes(display);
                        if (!display.isBlank()) addChatBubble(pantryChat, display, false);
                        // Ask about the next category so the user knows what to answer
                        askNextCategory();
                        scrollToBottom(pantryChatScroll);
                    } else {
                        addChatBubble(pantryChat, reply, false);
                        scrollToBottom(pantryChatScroll);
                    }
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        RetryStatusListener.set(null);
                        removeThinkingBubble(pantryChat, thinkingBubble);
                        setInputDisabled(pantryInput, false);
                        String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                        addChatBubble(pantryChat, "⚠️ " + (msg != null ? msg : "Something went wrong. Please try again."), false);
                    });
                    return null;
                });
    }

    // -------------------------------------------------------------------------
    // AI chat — Preferences
    // -------------------------------------------------------------------------

    private void startPrefChat() {
        String msg = "Let's talk about what you enjoy eating! " +
                "What are some of your favourite foods or dishes — things you'd be excited to cook?";
        prefConversation.add("AI: " + msg);
        Platform.runLater(() -> { addChatBubble(prefChat, msg, false); scrollToBottom(prefChatScroll); });
    }

    private void askNextPrefTopic() {
        String[] questions = {
            "What are your favourite foods or dishes — things you'd be excited to cook?",
            "Are there any foods you really don't like or try to avoid?",
            "What cuisines do you enjoy the most — Italian, Indian, Mexican, etc.?"
        };
        if (prefStep < questions.length) {
            addChatBubble(prefChat, questions[prefStep], false);
            scrollToBottom(prefChatScroll);
        }
    }

    private void sendPrefMessage() {
        String[] topics = {"favourite foods and dishes", "foods they dislike or avoid", "favourite cuisines"};
        String currentTopic = topics[prefStep];
        boolean isLast = prefStep == 2;

        // The question was already asked by startPrefChat() or askNextPrefTopic().
        // The AI only acknowledges the answer and outputs a signal — never invents data.
        String system = "You are collecting food preferences. " +
                "The user has just told you about their " + currentTopic + ".\n" +
                "\n" +
                "Your job:\n" +
                "1. Write ONE brief friendly sentence acknowledging ONLY what they just shared\n" +
                "2. Do NOT ask any questions\n" +
                "3. Do NOT mention topics you haven't asked about yet\n" +
                "4. ONLY include data from the user's actual message — never invent or assume\n" +
                (isLast
                    ? "5. Output 'PREFS_COMPLETE' on its own line, then the JSON\n\n" +
                      "JSON format (only what the user actually told you):\n" +
                      "{\"liked\":[\"item1\",\"item2\"],\"disliked\":[\"item1\"],\"cuisines\":[\"item1\"]}\n" +
                      "Use empty arrays [] for anything the user said nothing about.\n"
                    : "5. Output 'NEXT_PREF' on its own line and stop\n") +
                "Plain text only — no markdown, no 'AI:' prefix.";

        setInputDisabled(prefInput, true);
        HBox thinkingBubble = addThinkingBubble(prefChat);
        scrollToBottom(prefChatScroll);
        RetryStatusListener.set(delaySecs -> startCountdownInBubble(thinkingBubble, delaySecs));
        AppContext.get().getAi()
                .chat(system, String.join("\n", prefConversation))
                .thenAcceptAsync(reply -> Platform.runLater(() -> {
                    RetryStatusListener.set(null);
                    removeThinkingBubble(prefChat, thinkingBubble);
                    setInputDisabled(prefInput, false);
                    prefConversation.add("AI: " + reply);
                    if (reply.contains("PREFS_COMPLETE")) {
                        parsePrefsJson(reply);
                        String display = reply.substring(0, reply.indexOf("PREFS_COMPLETE")).strip();
                        display = stripConversationPrefixes(display);
                        if (!display.isBlank()) addChatBubble(prefChat, display, false);
                        addChatBubble(prefChat, "✅  Preferences saved! Hit Next to finish.", false);
                    } else if (reply.contains("NEXT_PREF")) {
                        prefStep++;
                        String display = reply.substring(0, reply.indexOf("NEXT_PREF")).strip();
                        display = stripConversationPrefixes(display);
                        if (!display.isBlank()) addChatBubble(prefChat, display, false);
                        askNextPrefTopic();
                    } else {
                        String display = stripConversationPrefixes(reply);
                        if (!display.isBlank()) addChatBubble(prefChat, display, false);
                    }
                    scrollToBottom(prefChatScroll);
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        RetryStatusListener.set(null);
                        removeThinkingBubble(prefChat, thinkingBubble);
                        setInputDisabled(prefInput, false);
                        String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                        addChatBubble(prefChat, "⚠️ " + (msg != null ? msg : "Something went wrong. Please try again."), false);
                    });
                    return null;
                });
    }

    // -------------------------------------------------------------------------
    // JSON parsers
    // -------------------------------------------------------------------------

    /**
     * Strips conversation history echoes the model sometimes outputs.
     * Only strips lines that are clearly conversation-history prefixes
     * (i.e. the reply contains BOTH "User:" and "AI:" lines — history echo).
     * If the reply is just a normal response, returns it as-is to avoid
     * stripping real content and causing blank bubbles.
     */
    private String stripConversationPrefixes(String text) {
        if (text == null || text.isBlank()) return "";
        List<String> lines = Arrays.asList(text.split("\n"));
        boolean hasEcho = lines.stream().anyMatch(l -> l.strip().startsWith("User:"))
                       && lines.stream().anyMatch(l -> l.strip().startsWith("AI:"));
        if (!hasEcho) {
            // Not a history echo — just return as-is (but strip a leading "AI: " prefix if present)
            String stripped = text.strip();
            if (stripped.startsWith("AI: ")) stripped = stripped.substring(4).strip();
            if (stripped.startsWith("AI:"))  stripped = stripped.substring(3).strip();
            return stripped;
        }
        // History echo detected — filter out all User:/AI: prefixed lines
        return lines.stream()
                .map(String::strip)
                .filter(line -> !line.startsWith("User:"))
                .filter(line -> !line.startsWith("AI:"))
                .filter(line -> !line.startsWith("Is this the Freezer"))
                .filter(line -> !line.startsWith("Is this the last"))
                .filter(line -> !line.equals("NEXT_CATEGORY"))
                .filter(line -> !line.equals("NEXT_PREF"))
                .filter(line -> !line.equals("PANTRY_COMPLETE"))
                .filter(line -> !line.equals("PREFS_COMPLETE"))
                .filter(line -> !line.isBlank())
                .collect(Collectors.joining("\n"))
                .strip();
    }

    private void parsePantryJson(String text) {
        try {
            int s = text.indexOf('{'), e = text.lastIndexOf('}');
            if (s < 0 || e < 0) return;
            var om = new com.fasterxml.jackson.databind.ObjectMapper();
            var node = om.readTree(text.substring(s, e + 1));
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
            var om = new com.fasterxml.jackson.databind.ObjectMapper();
            var node = om.readTree(text.substring(s, e + 1));
            profile.setLikedFoods(jsonArrayToList(node.path("liked")));
            profile.setDislikedFoods(jsonArrayToList(node.path("disliked")));
            profile.setCuisinePreferences(jsonArrayToList(node.path("cuisines")));
            AppContext.get().saveProfile();
        } catch (Exception ignored) {}
    }

    private List<String> jsonArrayToList(com.fasterxml.jackson.databind.JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node.isArray()) node.forEach(n -> { if (!n.asText().isBlank()) list.add(n.asText()); });
        return list;
    }

    // -------------------------------------------------------------------------
    // Navigation
    // -------------------------------------------------------------------------

    private void onNext() {
        switch (currentStep) {
            case 0 -> saveStep1();
            case 1 -> saveStep2();
        }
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
        profile.setDietaryRestrictions(restrictionsChips.getItems());
        profile.setAllergies(allergiesChips.getItems());
        AppContext.get().saveProfile();
    }

    private void saveStep2() {
        List<String> selected = new ArrayList<>();
        applianceToggles.forEach((name, btn) -> { if (btn.isSelected()) selected.add(name); });
        profile.setAppliances(selected);
        AppContext.get().saveProfile();
    }

    // -------------------------------------------------------------------------
    // UI helpers
    // -------------------------------------------------------------------------

    private VBox buildHeader() {
        HBox titleRow = emojiText("🍳", "  RecipeApp  —  Setup", 20,
                "-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";", 4);
        titleRow.setPadding(new Insets(16, 32, 16, 32));
        VBox header = new VBox(titleRow);
        header.setStyle(TOP_BAR_STYLE);
        return header;
    }

    private HBox buildStepIndicator() {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(16, 0, 8, 0));
        String[] labels = {"About You", "Appliances", "Pantry", "Preferences", "Done"};

        for (int i = 0; i < TOTAL_STEPS; i++) {
            row.getChildren().add(buildStepCircle(i + 1, labels[i], i));
            if (i < TOTAL_STEPS - 1) {
                Region line = new Region();
                line.setPrefWidth(32);
                line.setPrefHeight(2);
                line.setStyle("-fx-background-color: " + C_BORDER + ";");
                row.getChildren().add(line);
            }
        }
        return row;
    }

    private VBox buildStepCircle(int num, String label, int stepIndex) {
        Label circle = new Label(String.valueOf(num));
        circle.setAlignment(Pos.CENTER);
        circle.setStyle(
                "-fx-min-width: 32px; -fx-min-height: 32px; -fx-max-width: 32px; -fx-max-height: 32px;" +
                "-fx-background-radius: 50%; -fx-alignment: center;" +
                "-fx-font-size: 13px; -fx-font-weight: bold;"
        );
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 10px; -fx-text-fill: " + C_MUTED + ";");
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
                if (idx < currentStep) {
                    circle.setText("✓");
                    circle.setStyle(circle.getStyle() +
                            "-fx-background-color: " + C_GREEN + "; -fx-text-fill: white;");
                } else if (idx == currentStep) {
                    circle.setStyle(circle.getStyle() +
                            "-fx-background-color: " + C_ACCENT + "; -fx-text-fill: " + C_BG + ";");
                } else {
                    circle.setStyle(circle.getStyle() +
                            "-fx-background-color: " + C_SURFACE2 + "; -fx-text-fill: " + C_MUTED + ";" +
                            "-fx-border-color: " + C_BORDER + "; -fx-border-width: 2; -fx-border-radius: 50%;");
                }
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

        Label hint = new Label("You can update everything in Settings later.");
        hint.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 11px; -fx-font-style: italic;");

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(12, hint, spacer, backBtn, nextBtn);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14, 48, 20, 48));
        row.setStyle("-fx-background-color: " + C_BG + "; " +
                "-fx-border-color: " + C_BORDER + "; -fx-border-width: 1 0 0 0;");
        return row;
    }

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");
        return l;
    }

    private void scrollToBottom(ScrollPane sp) {
        // Re-lock auto-scroll and jump to bottom immediately.
        // The heightProperty listener will keep it there as new content arrives.
        if (sp == pantryChatScroll) pantryChatLocked = true;
        if (sp == prefChatScroll)   prefChatLocked   = true;
        Platform.runLater(() -> sp.setVvalue(sp.getVmax()));
    }

    private void setInputDisabled(TextField f, boolean d) { if (f != null) f.setDisable(d); }
}
