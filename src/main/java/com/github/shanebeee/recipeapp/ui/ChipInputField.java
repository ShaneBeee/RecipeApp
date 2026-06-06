package com.github.shanebeee.recipeapp.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * A tag/chip input field.
 *
 * Chips display in a wrapping FlowPane. The text input sits on its own row
 * below the chips so the placeholder text is always fully visible.
 *
 * Initial values are split on commas to handle legacy comma-separated strings.
 */
public class ChipInputField extends VBox {

    private final FlowPane chipPane;
    private final TextField input;
    private final List<String> items = new ArrayList<>();
    private Consumer<List<String>> onChanged;

    public ChipInputField(String placeholder, List<String> initial) {
        setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(this, Priority.ALWAYS);
        setSpacing(0);

        // ── Chip display area ──
        chipPane = new FlowPane(6, 6);
        chipPane.setMaxWidth(Double.MAX_VALUE);
        chipPane.setPrefWrapLength(1);
        // Hide the chip pane when empty so it doesn't add extra space
        chipPane.setVisible(false);
        chipPane.setManaged(false);

        // ── Text input — always full width on its own row ──
        input = new TextField();
        input.setPromptText(placeholder);
        input.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(input, Priority.ALWAYS);
        input.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-border-color: transparent;" +
                "-fx-text-fill: #e8dfc8;" +
                "-fx-font-family: 'Georgia, serif';" +
                "-fx-font-size: 13px;" +
                "-fx-prompt-text-fill: #5a6878;" +
                "-fx-padding: 4 8 4 4;"
        );

        input.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.COMMA) {
                e.consume();
                commitInput();
            } else if (e.getCode() == KeyCode.BACK_SPACE
                    && input.getText().isEmpty()
                    && !items.isEmpty()) {
                removeItem(items.getLast());
            }
        });

        input.textProperty().addListener((obs, old, val) -> {
            if (val != null && val.endsWith(",")) {
                input.setText(val.substring(0, val.length() - 1));
                commitInput();
            }
        });

        // ── Outer wrapper — chips on top, input below ──
        VBox wrapper = new VBox(4, chipPane, input);
        wrapper.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(wrapper, Priority.ALWAYS);
        HBox.setHgrow(wrapper, Priority.ALWAYS);
        setWrapperStyle(wrapper, false);

        wrapper.setOnMouseClicked(e -> input.requestFocus());
        input.focusedProperty().addListener((obs, was, focused) ->
                setWrapperStyle(wrapper, focused));

        getChildren().add(wrapper);

        // Populate initial items — split on commas to handle legacy data
        if (initial != null) {
            initial.forEach(entry -> {
                if (entry != null && entry.contains(",")) {
                    for (String part : entry.split(",")) {
                        String clean = part.strip();
                        if (!clean.isBlank()) addItem(clean);
                    }
                } else {
                    addItem(entry);
                }
            });
        }
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    public List<String> getItems() { return new ArrayList<>(items); }
    public void setOnChanged(Consumer<List<String>> cb) { this.onChanged = cb; }

    // -------------------------------------------------------------------------
    // Internal
    // -------------------------------------------------------------------------

    private void commitInput() {
        String text = input.getText().strip();
        if (!text.isBlank()) addItem(text);
        input.clear();
    }

    private void addItem(String text) {
        String clean = text == null ? "" : text.strip();
        if (clean.isBlank() || items.contains(clean)) return;
        items.add(clean);
        chipPane.getChildren().add(buildChip(clean));
        // Show chip pane now that it has content
        chipPane.setVisible(true);
        chipPane.setManaged(true);
        notifyChanged();
    }

    private void removeItem(String text) {
        items.remove(text);
        chipPane.getChildren().removeIf(n -> n instanceof HBox h && text.equals(h.getUserData()));
        // Hide chip pane again if empty
        if (items.isEmpty()) {
            chipPane.setVisible(false);
            chipPane.setManaged(false);
        }
        notifyChanged();
    }

    private HBox buildChip(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-text-fill: #e8dfc8; -fx-font-size: 12px;");

        String base = "-fx-background-color: transparent; -fx-border-color: transparent; " +
                "-fx-font-size: 10px; -fx-padding: 0 0 0 4; -fx-cursor: hand;";
        Button remove = new Button("✕");
        remove.setStyle(base + "-fx-text-fill: #5a6878;");
        remove.setOnAction(e -> removeItem(text));
        remove.setOnMouseEntered(e -> remove.setStyle(base + "-fx-text-fill: #c9a84c;"));
        remove.setOnMouseExited(e  -> remove.setStyle(base + "-fx-text-fill: #5a6878;"));

        HBox chip = new HBox(4, lbl, remove);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.setUserData(text);
        chip.setStyle(
                "-fx-background-color: #263040;" +
                "-fx-background-radius: 20;" +
                "-fx-border-color: #3a5060;" +
                "-fx-border-radius: 20;" +
                "-fx-border-width: 1;" +
                "-fx-padding: 4 8 4 10;"
        );
        return chip;
    }

    private void setWrapperStyle(VBox wrapper, boolean focused) {
        wrapper.setStyle(
                "-fx-background-color: #1e2535;" +
                "-fx-border-color: " + (focused ? "#c9a84c" : "#2a3040") + ";" +
                "-fx-border-radius: 8;" +
                "-fx-background-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-padding: 8 10 8 10;"
        );
    }

    private void notifyChanged() {
        if (onChanged != null) onChanged.accept(getItems());
    }
}
