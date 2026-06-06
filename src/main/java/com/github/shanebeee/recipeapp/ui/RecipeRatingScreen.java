package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.model.Recipe;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Post-cook screen: 1–5 star rating + chat about what the user liked/changed.
 * After the chat, the AI analyses feedback and offers to rewrite the recipe if
 * a clear improvement is detected (e.g. "too spicy", "chicken was dry").
 */
public class RecipeRatingScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private final Recipe recipe;
    private int selectedRating = 0;

    private final List<String> chatHistory = new ArrayList<>();
    private VBox chatBox;
    private ScrollPane chatScroll;
    private TextField chatInput;
    private boolean chatStarted = false;

    // Adjustment offer — shown after chat settles
    private VBox adjustmentOfferBox;
    private String detectedAdjustment = "";

    public RecipeRatingScreen(ScreenNavigator navigator, Recipe recipe) {
        this.navigator = navigator;
        this.recipe = recipe;
    }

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
        Button backBtn = new Button("← Back to Recipe");
        backBtn.getStyleClass().add("button");
        backBtn.setOnAction(e -> navigator.showRecipeDetail(recipe));

        Label title = new Label("How did it go?");
        title.getStyleClass().add("label-heading");

        HBox bar = new HBox(16, backBtn, title);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(16, 32, 16, 32));
        bar.setStyle(TOP_BAR_STYLE);
        return bar;
    }

    private VBox buildContent() {
        VBox content = new VBox(24);
        content.setPadding(new Insets(32, 64, 32, 64));
        content.setMaxWidth(700);

        Label recipeName = new Label(recipe.getTitle());
        recipeName.getStyleClass().add("label-heading");

        Label ratingLabel = new Label("How would you rate this recipe?");
        ratingLabel.getStyleClass().add("label-subheading");

        HBox stars = buildStarRating();
        Separator sep = new Separator();

        Label chatLabel = new Label("Tell me about it — what did you like, change, or would do differently?");
        chatLabel.getStyleClass().add("label-subheading");
        chatLabel.setWrapText(true);

        chatBox = new VBox(10);
        chatBox.setPadding(new Insets(12));

        chatScroll = new ScrollPane(chatBox);
        chatScroll.setFitToWidth(true);
        chatScroll.setPrefHeight(240);
        chatScroll.getStyleClass().add("scroll-pane");

        chatInput = new TextField();
        chatInput.setPromptText("Share your thoughts…");
        HBox.setHgrow(chatInput, Priority.ALWAYS);

        Button sendBtn = new Button("Send");
        sendBtn.getStyleClass().addAll("button", "button-primary");

        HBox inputRow = new HBox(10, chatInput, sendBtn);
        inputRow.setAlignment(Pos.CENTER_LEFT);

        Runnable send = () -> {
            String msg = chatInput.getText().strip();
            if (msg.isEmpty()) return;
            chatInput.clear();
            addChatBubble(chatBox, msg, true);
            chatHistory.add("User: " + msg);
            scrollToBottom();
            sendChatMessage(msg);
        };
        sendBtn.setOnAction(e -> send.run());
        chatInput.setOnAction(e -> send.run());

        // Adjustment offer panel — hidden until AI detects something actionable
        adjustmentOfferBox = new VBox(0);
        adjustmentOfferBox.setVisible(false);
        adjustmentOfferBox.setManaged(false);

        Button doneBtn = new Button("Save & Back to Home");
        doneBtn.setGraphic(emojiLabel("✅", 14));
        doneBtn.getStyleClass().addAll("button", "button-primary");
        doneBtn.setPrefWidth(260);
        doneBtn.setOnAction(e -> saveAndFinish());

        content.getChildren().addAll(
                recipeName, ratingLabel, stars, sep,
                chatLabel, chatScroll, inputRow,
                adjustmentOfferBox,
                doneBtn);

        Platform.runLater(() -> { if (!chatStarted) { chatStarted = true; startRatingChat(); } });
        return content;
    }

    // -------------------------------------------------------------------------
    // Star rating
    // -------------------------------------------------------------------------

    private HBox buildStarRating() {
        HBox row = new HBox(4);
        row.setAlignment(Pos.CENTER_LEFT);
        Button[] starBtns = new Button[5];
        for (int i = 1; i <= 5; i++) {
            final int star = i;
            Button btn = new Button("☆");
            btn.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; " +
                    "-fx-font-size: 32px; -fx-cursor: hand; -fx-text-fill: " + C_MUTED + ";");
            btn.setOnAction(e -> {
                selectedRating = star;
                recipe.setRating(star);
                AppContext.get().getRecipeCache().updateRecipe(recipe);
                AppContext.get().saveRecipeCache();
                updateStars(starBtns, star);
            });
            starBtns[i - 1] = btn;
            row.getChildren().add(btn);
        }
        if (recipe.getRating() > 0) updateStars(starBtns, recipe.getRating());
        return row;
    }

    private void updateStars(Button[] btns, int rating) {
        for (int i = 0; i < btns.length; i++) {
            btns[i].setText(i < rating ? "★" : "☆");
            btns[i].setStyle("-fx-background-color: transparent; -fx-border-color: transparent; " +
                    "-fx-font-size: 32px; -fx-cursor: hand; -fx-text-fill: " +
                    (i < rating ? C_ACCENT : C_MUTED) + ";");
        }
    }

    // -------------------------------------------------------------------------
    // Chat
    // -------------------------------------------------------------------------

    private void startRatingChat() {
        String msg = "How did " + recipe.getTitle() + " turn out? Did anything surprise you, " +
                "or did you make any substitutions or tweaks?";
        chatHistory.add("AI: " + msg);
        addChatBubble(chatBox, msg, false);
    }

    private void sendChatMessage(String userMsg) {
        String system = "You are a friendly cooking assistant helping the user reflect on a recipe they just made: "
                + recipe.getTitle() + ". Ask what they liked, what they'd change, and any substitutions. "
                + "Keep responses short and warm. After 2-3 exchanges, wrap up naturally. Plain text only.";

        chatInput.setDisable(true);
        AppContext.get().getAi().chat(system, String.join("\n", chatHistory))
                .thenAcceptAsync(reply -> Platform.runLater(() -> {
                    chatInput.setDisable(false);
                    chatHistory.add("AI: " + reply);
                    addChatBubble(chatBox, reply, false);
                    scrollToBottom();

                    // Save notes
                    recipe.setUserNotes(String.join(" | ", chatHistory));
                    AppContext.get().getRecipeCache().updateRecipe(recipe);
                    AppContext.get().saveRecipeCache();

                    // After each exchange, check if feedback suggests an actionable adjustment
                    checkForAdjustmentOpportunity();
                }));
    }

    // -------------------------------------------------------------------------
    // Adjustment detection & offer
    // -------------------------------------------------------------------------

    private void checkForAdjustmentOpportunity() {
        // Only check if we have at least one user message and the recipe has full content
        if (chatHistory.size() < 2 || recipe.getFullContent() == null) return;
        // Don't re-check if we already found something
        if (!detectedAdjustment.isBlank()) return;

        String userFeedback = chatHistory.stream()
                .filter(l -> l.startsWith("User: "))
                .map(l -> l.substring(6))
                .reduce("", (a, b) -> a + " " + b);

        // Lightweight context is sufficient for feedback analysis — no pantry needed
        String systemCtx = AppContext.get().getProfile().toAiChatContext();

        AppContext.get().getAi().detectAdjustments(systemCtx, userFeedback)
                .thenAcceptAsync(suggestion -> Platform.runLater(() -> {
                    if (suggestion != null && !suggestion.isBlank()) {
                        detectedAdjustment = suggestion;
                        showAdjustmentOffer(suggestion);
                    }
                }));
    }

    private void showAdjustmentOffer(String suggestion) {
        adjustmentOfferBox.getChildren().clear();

        // Card styled with a gold accent border
        VBox card = new VBox(12);
        card.setStyle(
                "-fx-background-color: " + C_SURFACE2 + ";" +
                "-fx-border-color: " + C_ACCENT + ";" +
                "-fx-border-radius: 10; -fx-background-radius: 10;" +
                "-fx-border-width: 1;" +
                "-fx-padding: 16 20 16 20;"
        );

        Label icon = emojiLabel("✨", 18);
        Label offerLabel = new Label("Want me to adjust this recipe?");
        offerLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + C_ACCENT + ";");

        HBox titleRow = new HBox(8, icon, offerLabel);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label detail = new Label("I noticed: " + suggestion +
                ". I can rewrite the recipe to fix that — just tell me what you'd like changed.");
        detail.setStyle("-fx-font-size: 13px; -fx-text-fill: " + C_TEXT + "; -fx-wrap-text: true;");
        detail.setWrapText(true);

        // Text field for the user's specific request
        TextField requestField = new TextField();
        requestField.setPromptText("e.g. \"Make it less spicy\" or \"How to keep the chicken moist\"");
        requestField.setText(suggestion); // pre-fill with detected suggestion

        Button adjustBtn = new Button("Rewrite Recipe  →");
        adjustBtn.getStyleClass().addAll("button", "button-primary");

        Button dismissBtn = new Button("No thanks");
        dismissBtn.getStyleClass().add("button-ghost");
        dismissBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: " + C_MUTED +
                "; -fx-border-color: transparent; -fx-cursor: hand; -fx-font-size: 12px;");
        dismissBtn.setOnAction(e -> {
            adjustmentOfferBox.setVisible(false);
            adjustmentOfferBox.setManaged(false);
        });

        HBox btnRow = new HBox(12, adjustBtn, dismissBtn);
        btnRow.setAlignment(Pos.CENTER_LEFT);

        adjustBtn.setOnAction(e -> {
            String request = requestField.getText().strip();
            if (request.isBlank()) return;
            launchAdjustment(request, card);
        });

        card.getChildren().addAll(titleRow, detail, requestField, btnRow);
        adjustmentOfferBox.getChildren().add(card);
        adjustmentOfferBox.setVisible(true);
        adjustmentOfferBox.setManaged(true);
    }

    private void launchAdjustment(String adjustmentRequest, VBox card) {
        // Show loading state inside the card
        card.getChildren().clear();
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(28, 28);
        Label loadingLabel = new Label("Rewriting the recipe…");
        loadingLabel.setStyle("-fx-text-fill: " + C_ACCENT + "; -fx-font-size: 13px;");
        HBox loadingRow = new HBox(12, spinner, loadingLabel);
        loadingRow.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(loadingRow);

        String systemCtx = AppContext.get().getProfile().toAiSystemContext();
        String feedbackNotes = String.join("\n", chatHistory);

        AppContext.get().getAi()
                .adjustRecipe(systemCtx, recipe, feedbackNotes, adjustmentRequest)
                .thenAcceptAsync(adjustedContent -> Platform.runLater(() -> {
                    // Save the adjusted content on the recipe
                    recipe.setAdjustedContent(adjustedContent);
                    recipe.setAdjustmentSummary(adjustmentRequest);
                    AppContext.get().getRecipeCache().updateRecipe(recipe);
                    AppContext.get().saveRecipeCache();

                    // Also note it in the profile's learning context
                    AppContext.get().getProfile().addRecipeHistorySummary(
                            recipe.getTitle() + " — adjusted: " + adjustmentRequest);
                    AppContext.get().saveProfile();

                    // Show success and a button to view the adjusted version
                    card.getChildren().clear();
                    Label doneIcon = emojiLabel("✅", 16);
                    Label doneLabel = new Label("Recipe rewritten! You can view the adjusted version from the recipe screen.");
                    doneLabel.setStyle("-fx-text-fill: " + C_TEXT + "; -fx-font-size: 13px;");
                    doneLabel.setWrapText(true);

                    Button viewBtn = new Button("View Adjusted Recipe  →");
                    viewBtn.getStyleClass().addAll("button", "button-primary");
                    viewBtn.setOnAction(e -> {
                        saveAndFinish();
                        navigator.showRecipeDetail(recipe);
                    });

                    HBox doneRow = new HBox(8, doneIcon, doneLabel);
                    doneRow.setAlignment(Pos.CENTER_LEFT);
                    card.getChildren().addAll(doneRow, viewBtn);
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        card.getChildren().clear();
                        Label err = new Label("Couldn't rewrite the recipe right now. Please try again later.");
                        err.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px;");
                        card.getChildren().add(err);
                    });
                    return null;
                });
    }

    // -------------------------------------------------------------------------
    // Finish
    // -------------------------------------------------------------------------

    private void saveAndFinish() {
        if (selectedRating > 0 || !chatHistory.isEmpty()) {
            AppContext.get().getProfile().addRecipeHistorySummary(recipe.toHistorySummary());
            AppContext.get().saveProfile();
        }
        navigator.showMain();
    }

    private void scrollToBottom() { Platform.runLater(() -> chatScroll.setVvalue(1.0)); }
}
