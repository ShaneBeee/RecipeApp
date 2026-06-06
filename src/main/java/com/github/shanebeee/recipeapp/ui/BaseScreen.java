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

}
