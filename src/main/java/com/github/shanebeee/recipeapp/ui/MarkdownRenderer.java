package com.github.shanebeee.recipeapp.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight Markdown → JavaFX node renderer.
 *
 * Supported syntax:
 *   ## Heading 2       → large bold label
 *   ### Heading 3      → medium bold label
 *   **bold**           → bold Text span inside a TextFlow
 *   *italic*           → italic Text span
 *   - item / * item    → bullet row
 *   1. item            → numbered row
 *   blank line         → vertical spacer
 *   plain text         → wrapping TextFlow with inline bold/italic support
 */
public class MarkdownRenderer {

    private static final String COLOR_TEXT       = "#e8dfc8";
    private static final String COLOR_MUTED      = "#5a6878";
    private static final String COLOR_ACCENT     = "#c9a84c";
    private static final String FONT_BODY        = "Georgia, serif";
    private static final double FONT_SIZE_BODY   = 14;
    private static final double FONT_SIZE_H2     = 22;
    private static final double FONT_SIZE_H3     = 17;

    private MarkdownRenderer() {}

    /**
     * Renders a Markdown string into a VBox of styled JavaFX nodes.
     * The VBox is ready to be placed directly in a layout.
     */
    public static VBox render(String markdown) {
        VBox root = new VBox(6);
        root.setStyle("-fx-background-color: transparent;");

        if (markdown == null || markdown.isBlank()) return root;

        String[] lines = markdown.split("\n", -1);

        for (String raw : lines) {
            String line = raw.stripTrailing();

            if (line.isBlank()) {
                // Blank line → small spacer
                root.getChildren().add(spacer(6));

            } else if (line.startsWith("## ")) {
                // H2
                root.getChildren().add(spacer(8));
                root.getChildren().add(heading(line.substring(3).strip(), FONT_SIZE_H2));
                root.getChildren().add(spacer(2));

            } else if (line.startsWith("### ")) {
                // H3
                root.getChildren().add(spacer(4));
                root.getChildren().add(heading(line.substring(4).strip(), FONT_SIZE_H3));

            } else if (line.matches("^([-*])\\s+.+")) {
                // Bullet list item
                String content = line.replaceFirst("^[-*]\\s+", "");
                root.getChildren().add(bulletRow("•", content));

            } else if (line.matches("^\\d+\\.\\s+.+")) {
                // Numbered list item
                String[] parts = line.split("\\s+", 2);
                String num     = parts[0];           // "1."
                String content = parts.length > 1 ? parts[1] : "";
                root.getChildren().add(bulletRow(num, content));

            } else {
                // Plain paragraph — parse inline bold/italic
                root.getChildren().add(inlineTextFlow(line));
            }
        }

        return root;
    }

    // -------------------------------------------------------------------------
    // Node builders
    // -------------------------------------------------------------------------

    private static Node spacer(double height) {
        javafx.scene.layout.Region r = new javafx.scene.layout.Region();
        r.setPrefHeight(height);
        return r;
    }

    private static Label heading(String text, double size) {
        Label l = new Label(text);
        l.setStyle(
                "-fx-font-size: " + size + "px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: " + COLOR_ACCENT + ";" +
                "-fx-font-family: '" + FONT_BODY + "';" +
                "-fx-wrap-text: true;"
        );
        l.setWrapText(true);
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    /** A bullet or numbered list row: marker on the left, wrapped text on the right. */
    private static HBox bulletRow(String marker, String content) {
        Label markerLbl = new Label(marker);
        markerLbl.setStyle(
                "-fx-text-fill: " + COLOR_ACCENT + ";" +
                "-fx-font-size: " + FONT_SIZE_BODY + "px;" +
                "-fx-font-family: '" + FONT_BODY + "';" +
                "-fx-min-width: 28px;" +
                "-fx-alignment: TOP_RIGHT;"
        );
        markerLbl.setMinWidth(28);

        TextFlow tf = buildInlineFlow(content);
        HBox.setHgrow(tf, javafx.scene.layout.Priority.ALWAYS);

        HBox row = new HBox(8, markerLbl, tf);
        row.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(row, new Insets(1, 0, 1, 0));
        return row;
    }

    /** A full-width TextFlow for a plain paragraph line. */
    private static TextFlow inlineTextFlow(String line) {
        TextFlow tf = buildInlineFlow(line);
        tf.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(tf, new Insets(1, 0, 1, 0));
        return tf;
    }

    /**
     * Parses a string for **bold** and *italic* markers and returns
     * a TextFlow with appropriately styled Text spans.
     */
    private static TextFlow buildInlineFlow(String text) {
        TextFlow flow = new TextFlow();
        flow.setMaxWidth(Double.MAX_VALUE);
        flow.setLineSpacing(3);

        List<Text> spans = parseInline(text);
        flow.getChildren().addAll(spans);
        return flow;
    }

    private static List<Text> parseInline(String text) {
        List<Text> result = new ArrayList<>();
        int i = 0;
        StringBuilder buf = new StringBuilder();

        while (i < text.length()) {
            // Check for **bold**
            if (i + 1 < text.length() && text.charAt(i) == '*' && text.charAt(i + 1) == '*') {
                // Flush buffer
                if (!buf.isEmpty()) { result.add(plainText(buf.toString())); buf.setLength(0); }
                int end = text.indexOf("**", i + 2);
                if (end == -1) {
                    // No closing **, treat as literal
                    buf.append("**");
                    i += 2;
                } else {
                    result.add(boldText(text.substring(i + 2, end)));
                    i = end + 2;
                }
            // Check for *italic* (single star, not double)
            } else if (text.charAt(i) == '*') {
                if (!buf.isEmpty()) { result.add(plainText(buf.toString())); buf.setLength(0); }
                int end = text.indexOf('*', i + 1);
                if (end == -1) {
                    buf.append('*');
                    i++;
                } else {
                    result.add(italicText(text.substring(i + 1, end)));
                    i = end + 1;
                }
            } else {
                buf.append(text.charAt(i));
                i++;
            }
        }
        if (!buf.isEmpty()) result.add(plainText(buf.toString()));
        return result;
    }

    private static Text plainText(String content) {
        Text t = new Text(content);
        t.setStyle(
                "-fx-fill: " + COLOR_TEXT + ";" +
                "-fx-font-size: " + FONT_SIZE_BODY + "px;" +
                "-fx-font-family: '" + FONT_BODY + "';"
        );
        return t;
    }

    private static Text boldText(String content) {
        Text t = new Text(content);
        t.setStyle(
                "-fx-fill: " + COLOR_TEXT + ";" +
                "-fx-font-size: " + FONT_SIZE_BODY + "px;" +
                "-fx-font-family: '" + FONT_BODY + "';" +
                "-fx-font-weight: bold;"
        );
        return t;
    }

    private static Text italicText(String content) {
        Text t = new Text(content);
        t.setStyle(
                "-fx-fill: " + COLOR_MUTED + ";" +
                "-fx-font-size: " + FONT_SIZE_BODY + "px;" +
                "-fx-font-family: '" + FONT_BODY + "';" +
                "-fx-font-style: italic;"
        );
        return t;
    }
}
