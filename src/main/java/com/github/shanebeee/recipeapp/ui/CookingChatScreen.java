package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.ai.RetryStatusListener;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

public class CookingChatScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private final List<String> chatHistory = new ArrayList<>();
    private VBox chatBox;
    private ScrollPane chatScroll;
    private boolean chatScrollLocked = true;
    private TextField inputField;
    private Button sendBtn;

    private static final String[] QUICK_QUESTIONS = {
            "What's the difference between sautéing and stir-frying?",
            "How do I know when oil is hot enough?",
            "What can I substitute for buttermilk?",
            "How do I properly season a cast iron pan?",
            "Tips for getting crispy skin on chicken?",
            "What does 'fold in' mean when baking?",
            "How do I fix an oversalted dish?",
            "Best way to store fresh herbs?",
    };

    public CookingChatScreen(ScreenNavigator navigator) {
        this.navigator = navigator;
    }

    @Override
    public Parent getRoot() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("screen-root");
        applyStyles(root);
        root.setLeft(new MainScreen(navigator, MainScreen.Tab.CHAT).buildSidebarPublic());
        root.setCenter(buildChatContent());
        return root;
    }

    private BorderPane buildChatContent() {
        BorderPane panel = new BorderPane();

        Label titleText = new Label("Ask My Chef");
        titleText.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";");

        Label sub = new Label("Your personal chef is here — ask anything about cooking, techniques, substitutions, and more.");
        sub.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");
        sub.setWrapText(true);

        VBox titleGroup = new VBox(4, titleText, sub);
        titleGroup.setPadding(new Insets(16, 32, 16, 32));
        titleGroup.setStyle(TOP_BAR_STYLE);
        panel.setTop(titleGroup);

        chatBox = new VBox(12);
        chatBox.setPadding(new Insets(20, 32, 20, 32));
        chatBox.getChildren().add(buildQuickQuestions());

        chatScroll = new ScrollPane(chatBox);
        chatScroll.setFitToWidth(true);
        chatScroll.getStyleClass().add("scroll-pane");
        // Auto-scroll locked to bottom unless user scrolls up
        chatScroll.vvalueProperty().addListener((obs, oldVal, newVal) ->
                chatScrollLocked = newVal.doubleValue() >= chatScroll.getVmax() - 0.01);
        chatBox.heightProperty().addListener((obs, oldH, newH) -> {
            if (chatScrollLocked) Platform.runLater(() -> chatScroll.setVvalue(chatScroll.getVmax()));
        });
        panel.setCenter(chatScroll);

        panel.setBottom(buildInputBar());
        return panel;
    }

    private VBox buildQuickQuestions() {
        Label hint = new Label("Not sure where to start? Ask your chef one of these:");
        hint.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 13px; -fx-font-style: italic;");

        FlowPane chips = new FlowPane(8, 8);
        chips.setPadding(new Insets(8, 0, 8, 0));

        for (String q : QUICK_QUESTIONS) {
            Button chip = new Button(q);
            chip.setWrapText(true);
            styleChip(chip, false);
            chip.setOnMouseEntered(e -> styleChip(chip, true));
            chip.setOnMouseExited(e  -> styleChip(chip, false));
            chip.setOnAction(e -> sendMessage(q));
            chips.getChildren().add(chip);
        }

        VBox box = new VBox(8, hint, chips);
        box.setUserData("quick-questions");
        box.setPadding(new Insets(8, 0, 16, 0));
        return box;
    }

    private void styleChip(Button chip, boolean hover) {
        chip.setStyle(
                "-fx-background-color: " + (hover ? C_SURFACE2 : C_SURFACE) + ";" +
                "-fx-text-fill: "        + (hover ? C_ACCENT   : "#8a7a50")  + ";" +
                "-fx-border-color: "     + (hover ? C_ACCENT   : C_BORDER)   + ";" +
                "-fx-border-radius: 20; -fx-background-radius: 20;" +
                "-fx-border-width: 1; -fx-padding: 6 14 6 14;" +
                "-fx-font-size: 12px; -fx-cursor: hand;" +
                "-fx-font-family: 'Georgia, serif';"
        );
    }

    private HBox buildInputBar() {
        inputField = new TextField();
        inputField.setPromptText("Ask your chef anything…");
        HBox.setHgrow(inputField, Priority.ALWAYS);

        sendBtn = new Button("Ask");
        sendBtn.getStyleClass().addAll("button", "button-primary");
        sendBtn.setDisable(true);

        Button clearBtn = new Button("Clear");
        String clearBase  = "-fx-background-color: transparent; -fx-text-fill: #3a4050; " +
                "-fx-border-color: transparent; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 8 12 8 12;";
        String clearHover = "-fx-background-color: transparent; -fx-text-fill: " + C_MUTED + "; " +
                "-fx-border-color: transparent; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 8 12 8 12;";
        clearBtn.setStyle(clearBase);
        clearBtn.setOnMouseEntered(e -> clearBtn.setStyle(clearHover));
        clearBtn.setOnMouseExited(e  -> clearBtn.setStyle(clearBase));
        clearBtn.setOnAction(e -> clearChat());

        inputField.textProperty().addListener((obs, old, val) ->
                sendBtn.setDisable(val == null || val.isBlank()));

        Runnable send = () -> {
            String msg = inputField.getText().strip();
            if (msg.isBlank()) return;
            inputField.clear();
            sendMessage(msg);
        };
        sendBtn.setOnAction(e -> send.run());
        inputField.setOnAction(e -> send.run());

        HBox bar = new HBox(10, inputField, sendBtn, clearBtn);
        bar.setAlignment(Pos.CENTER);
        bar.setPadding(new Insets(14, 32, 18, 32));
        bar.setStyle("-fx-background-color: " + C_BG + "; -fx-border-color: " + C_BORDER + "; -fx-border-width: 1 0 0 0;");
        return bar;
    }

    private void sendMessage(String userMessage) {
        chatBox.getChildren().removeIf(n ->
                n instanceof VBox v && "quick-questions".equals(v.getUserData()));

        addChatBubble(chatBox, userMessage, true);
        chatHistory.add("User: " + userMessage);
        scrollToBottom();

        HBox thinkingBubble = addThinkingBubble(chatBox);
        scrollToBottom();

        // Show feedback in the bubble if the AI needs to retry
        RetryStatusListener.set(delaySecs -> startCountdownInBubble(thinkingBubble, delaySecs));

        inputField.setDisable(true);
        sendBtn.setDisable(true);

        AppContext.get().getAi()
                .chat(buildSystemContext(), buildConversationPrompt())
                .thenAcceptAsync(reply -> Platform.runLater(() -> {
                    RetryStatusListener.set(null);
                    removeThinkingBubble(chatBox, thinkingBubble);
                    inputField.setDisable(false);
                    sendBtn.setDisable(inputField.getText().isBlank());
                    inputField.requestFocus();
                    chatHistory.add("AI: " + reply);
                    addChatBubble(chatBox, reply, false);
                    scrollToBottom();
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        removeThinkingBubble(chatBox, thinkingBubble);
                        inputField.setDisable(false);
                        addChatBubble(chatBox, "Sorry, I couldn't connect. Please check your API key and try again.", false);
                    });
                    return null;
                });
    }

    private String buildSystemContext() {
        String name = AppContext.get().getProfile().getUserName();
        String address = name.isBlank() ? "Chef" : name;
        // Use lightweight chat context — skips pantry inventory to save ~200-300 tokens per message
        return AppContext.get().getProfile().toAiChatContext() + "\n\n" +
                "You are the user's personal chef. Be warm, encouraging, and speak like a knowledgeable " +
                "but approachable culinary professional. Address the user as '" + address + "' occasionally. " +
                "Answer any cooking-related questions: techniques, substitutions, conversions, food science, " +
                "tips, knife skills, storage, pairing, baking — anything culinary. " +
                "Keep answers concise and practical. Reference their pantry, dietary needs, and appliances " +
                "where relevant. If asked something completely unrelated to food or cooking, " +
                "politely redirect back to the kitchen.";
    }

    private String buildConversationPrompt() {
        List<String> recent = chatHistory.size() > 20
                ? chatHistory.subList(chatHistory.size() - 20, chatHistory.size())
                : chatHistory;
        return String.join("\n", recent);
    }

    private void clearChat() {
        chatHistory.clear();
        chatBox.getChildren().clear();
        chatBox.getChildren().add(buildQuickQuestions());
    }

    private void scrollToBottom() {
        chatScrollLocked = true;
        Platform.runLater(() -> chatScroll.setVvalue(chatScroll.getVmax()));
    }
}
