package com.github.shanebeee.recipeapp.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Objects;

/**
 * Base class for all screens.
 * <p>
 * Midnight & Gold palette constants are defined here so inline styles
 * across all screens stay in sync with the CSS variables.
 */
public abstract class BaseScreen {

    protected static final String CSS = Objects.requireNonNull(
        BaseScreen.class.getResource("/com/github/shanebeee/recipeapp/styles.css")
    ).toExternalForm();

    // ── Palette constants (match CSS variables) ──
    protected static final String C_BG = "#0d1117";
    protected static final String C_SURFACE = "#131920";
    protected static final String C_SURFACE2 = "#1e2535";
    protected static final String C_BORDER = "#2a3040";
    protected static final String C_TEXT = "#e8dfc8";
    protected static final String C_MUTED = "#5a6878";
    protected static final String C_ACCENT = "#c9a84c";
    protected static final String C_DANGER = "#c84848";
    protected static final String C_GREEN = "#4a8a6a";

    /**
     * Top-bar style used by every screen.
     */
    protected static final String TOP_BAR_STYLE =
        "-fx-background-color: " + C_SURFACE + "; " +
            "-fx-border-color: " + C_BORDER + "; " +
            "-fx-border-width: 0 0 1 0;";

    protected void applyStyles(Region root) {
        if (!root.getStylesheets().contains(CSS)) root.getStylesheets().add(CSS);
    }

    public abstract Parent getRoot();

    // -------------------------------------------------------------------------
    // Emoji helpers
    // -------------------------------------------------------------------------

    protected static Label emojiLabel(String emoji, double size) {
        Label lbl = new Label(emoji);
        lbl.setStyle("-fx-font-family: 'Apple Color Emoji', 'Segoe UI Emoji', 'Noto Color Emoji', sans-serif;" +
            "-fx-font-size: " + size + "px;");
        return lbl;
    }

    protected static HBox emojiText(String[] emojis, String text,
                                    double emojiSize, String textStyle, double spacing) {
        HBox icons = new HBox(2);
        icons.setAlignment(Pos.CENTER_LEFT);
        for (String e : emojis) icons.getChildren().add(emojiLabel(e, emojiSize));
        Label lbl = new Label(text);
        if (textStyle != null && !textStyle.isBlank()) lbl.setStyle(textStyle);
        HBox outer = new HBox(spacing, icons, lbl);
        outer.setAlignment(Pos.CENTER_LEFT);
        return outer;
    }

    protected static HBox emojiText(String emoji, String text,
                                    double emojiSize, String textStyle, double spacing) {
        return emojiText(new String[]{emoji}, text, emojiSize, textStyle, spacing);
    }

    protected static Button emojiNavButton(String[] emojis, String text, boolean active) {
        String style = "-fx-text-fill: " + (active ? C_ACCENT : C_MUTED) +
            "; -fx-font-size: 13px; -fx-font-family: 'Georgia, serif';";
        HBox content = emojiText(emojis, text, 14, style, 8);
        Button btn = new Button();
        btn.setGraphic(content);
        btn.getStyleClass().add(active ? "nav-button-active" : "nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        return btn;
    }

    protected static Button emojiNavButton(String emoji, String text, boolean active) {
        return emojiNavButton(new String[]{emoji}, text, active);
    }

    // -------------------------------------------------------------------------
    // Chat bubble helpers
    // -------------------------------------------------------------------------

    protected static void addChatBubble(VBox chat, String text, boolean isUser) {
        HBox row;
        if (isUser) {
            Label bubble = new Label(text);
            bubble.setWrapText(true);
            bubble.setMaxWidth(520);
            bubble.getStyleClass().add("chat-bubble-user");
            row = new HBox(bubble);
            row.setAlignment(Pos.CENTER_RIGHT);
        } else {
            VBox rendered = MarkdownRenderer.render(text);
            rendered.setMaxWidth(540);
            VBox bubble = new VBox(rendered);
            bubble.getStyleClass().add("chat-bubble-ai");
            bubble.setMaxWidth(560);
            row = new HBox(bubble);
            row.setAlignment(Pos.CENTER_LEFT);
        }
        row.setPadding(new Insets(2, 0, 2, 0));
        chat.getChildren().add(row);
    }

    /**
     * Adds an animated "thinking" bubble (bouncing dots) to the chat.
     * Returns the row node — pass it to removeThinkingBubble() when the reply arrives.
     */
    protected static HBox addThinkingBubble(VBox chat) {
        Label dot1 = new Label("●");
        Label dot2 = new Label("●");
        Label dot3 = new Label("●");
        String dotStyle = "-fx-font-size: 8px; -fx-text-fill: " + C_MUTED + ";";
        dot1.setStyle(dotStyle);
        dot2.setStyle(dotStyle);
        dot3.setStyle(dotStyle);

        HBox dots = new HBox(4, dot1, dot2, dot3);
        dots.setAlignment(Pos.CENTER_LEFT);

        VBox bubble = new VBox(dots);
        bubble.getStyleClass().add("chat-bubble-ai");
        bubble.setMaxWidth(80);

        HBox row = new HBox(bubble);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(2, 0, 2, 0));
        row.setUserData("thinking");
        chat.getChildren().add(row);

        // Animate the dots — each fades in and out on a staggered delay
        animateDot(dot1, 0);
        animateDot(dot2, 200);
        animateDot(dot3, 400);

        return row;
    }

    private static void animateDot(Label dot, int delayMs) {
        javafx.animation.Timeline tl = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.ZERO,
                new javafx.animation.KeyValue(dot.opacityProperty(), 0.2)),
            new javafx.animation.KeyFrame(javafx.util.Duration.millis(400),
                new javafx.animation.KeyValue(dot.opacityProperty(), 1.0)),
            new javafx.animation.KeyFrame(javafx.util.Duration.millis(800),
                new javafx.animation.KeyValue(dot.opacityProperty(), 0.2))
        );
        tl.setDelay(javafx.util.Duration.millis(delayMs));
        tl.setCycleCount(javafx.animation.Animation.INDEFINITE);
        tl.play();
        // Store on the label so we can stop it when the bubble is removed
        dot.setUserData(tl);
    }

    /**
     * Removes a thinking bubble and stops its animations.
     */
    protected static void removeThinkingBubble(VBox chat, HBox thinkingRow) {
        if (thinkingRow == null) return;
        if (thinkingRow.getChildren().get(0) instanceof VBox bubble) {
            // Stop countdown timeline if present
            if (bubble.getUserData() instanceof javafx.animation.Timeline tl) tl.stop();
            // Stop dot animations if present
            if (!bubble.getChildren().isEmpty() && bubble.getChildren().get(0) instanceof HBox dots) {
                dots.getChildren().forEach(node -> {
                    if (node instanceof Label lbl && lbl.getUserData() instanceof javafx.animation.Timeline tl) {
                        tl.stop();
                    }
                });
            }
        }
        chat.getChildren().remove(thinkingRow);
    }

    /**
     * Updates the text of the last thinking bubble to show a retry status.
     */
    protected static void updateThinkingBubble(HBox thinkingRow, String message) {
        if (thinkingRow == null) return;
        javafx.application.Platform.runLater(() -> {
            if (thinkingRow.getChildren().get(0) instanceof VBox bubble) {
                bubble.getChildren().clear();
                Label lbl = new Label(message);
                lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + C_MUTED + "; -fx-font-style: italic;");
                bubble.getChildren().add(lbl);
                bubble.setMaxWidth(260);
            }
        });
    }

    /**
     * Shows a live countdown in the thinking bubble: "Rate limited — retrying in 16s"
     * ticking down every second. Stops automatically when it reaches 0.
     */
    protected static void startCountdownInBubble(HBox thinkingRow, int delaySecs) {
        if (thinkingRow == null) return;
        javafx.application.Platform.runLater(() -> {
            if (!(thinkingRow.getChildren().get(0) instanceof VBox bubble)) return;

            // Stop any dot animations first
            bubble.getChildren().forEach(node -> {
                if (node instanceof HBox dots) {
                    dots.getChildren().forEach(d -> {
                        if (d instanceof Label lbl
                                && lbl.getUserData() instanceof javafx.animation.Timeline tl) {
                            tl.stop();
                        }
                    });
                }
            });

            Label countdownLbl = new Label("Rate limited — retrying in " + delaySecs + "s");
            countdownLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + C_MUTED + "; -fx-font-style: italic;");
            bubble.getChildren().setAll(countdownLbl);
            bubble.setMaxWidth(260);

            // Tick down every second
            int[] remaining = {delaySecs};
            javafx.animation.Timeline countdown = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
                    remaining[0]--;
                    if (remaining[0] > 0) {
                        countdownLbl.setText("Rate limited — retrying in " + remaining[0] + "s");
                    } else {
                        countdownLbl.setText("Retrying…");
                    }
                })
            );
            countdown.setCycleCount(delaySecs);
            countdown.play();
            // Store timeline so removeThinkingBubble can stop it
            bubble.setUserData(countdown);
        });
    }

}
