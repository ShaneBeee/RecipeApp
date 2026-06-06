package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.ai.AIProviderType;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.awt.Desktop;
import java.net.URI;

public class ApiKeyScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private AIProviderType selectedProvider = AIProviderType.GEMINI;

    public ApiKeyScreen(ScreenNavigator navigator) {
        this.navigator = navigator;
    }

    @Override
    public Parent getRoot() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("screen-root");
        applyStyles(root);

        VBox center = new VBox(24);
        center.setAlignment(Pos.TOP_CENTER);
        center.setPadding(new Insets(48, 80, 48, 80));
        center.setMaxWidth(620);

        Label title = new Label("🍳 RecipeApp");
        title.getStyleClass().add("label-title");

        Label subtitle = new Label("Your personal AI-powered kitchen companion");
        subtitle.getStyleClass().add("label-subheading");

        Separator sep = new Separator();
        VBox.setMargin(sep, new Insets(4, 0, 4, 0));

        Label chooseLabel = new Label("Choose your AI provider");
        chooseLabel.getStyleClass().add("label-heading");

        Label chooseHint = new Label("Not sure? Start with Gemini — it has a free tier, no credit card needed.");
        chooseHint.getStyleClass().add("label-muted");
        chooseHint.setWrapText(true);

        HBox providerRow = new HBox(16);
        providerRow.setAlignment(Pos.CENTER);

        ToggleGroup toggleGroup = new ToggleGroup();
        VBox geminiCard = buildProviderCard(AIProviderType.GEMINI, toggleGroup, true);
        VBox openaiCard = buildProviderCard(AIProviderType.OPENAI, toggleGroup, false);
        providerRow.getChildren().addAll(geminiCard, openaiCard);

        VBox infoCard = new VBox(14);
        infoCard.getStyleClass().add("card");
        infoCard.setMaxWidth(520);

        Label infoHeading = new Label();
        infoHeading.getStyleClass().add("label-subheading");

        TextFlow infoText = new TextFlow();
        infoText.setMaxWidth(480);
        infoText.setPrefWidth(480);

        Separator innerSep = new Separator();
        VBox.setMargin(innerSep, new Insets(2, 0, 2, 0));

        Label keyLabel = new Label("API Key:");
        keyLabel.getStyleClass().add("label-muted");

        PasswordField keyField = new PasswordField();
        keyField.setMaxWidth(Double.MAX_VALUE);

        Label errorLabel = new Label("");
        errorLabel.setStyle("-fx-text-fill: " + C_DANGER + "; -fx-font-size: 12px;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        Button continueBtn = new Button("Validate & Continue  →");
        continueBtn.getStyleClass().addAll("button", "button-primary");
        continueBtn.setMaxWidth(Double.MAX_VALUE);
        continueBtn.setDisable(true);

        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(22, 22);
        spinner.setVisible(false);

        HBox btnRow = new HBox(12, continueBtn, spinner);
        btnRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(continueBtn, Priority.ALWAYS);

        infoCard.getChildren().addAll(infoHeading, infoText, innerSep, keyLabel, keyField, errorLabel, btnRow);

        Runnable updateInfo = () -> {
            infoHeading.setText(selectedProvider.displayName);
            infoText.getChildren().clear();
            keyField.clear();
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
            continueBtn.setDisable(true);

            if (selectedProvider == AIProviderType.GEMINI) {
                addInfoText(infoText, "Gemini 1.5 Flash is Google's fast, capable model with a ",
                    "generous free tier", " — no credit card required.\n\nGet a free key at: ");
                addLink(infoText, "aistudio.google.com/app/apikey", "https://aistudio.google.com/app/apikey");
                keyField.setPromptText("AIza...");
            } else {
                addInfoText(infoText, "GPT-4o is OpenAI's most capable model. Usage is ",
                    "pay-per-token", " — you'll need to add credits to your account.\n\nGet a key at: ");
                addLink(infoText, "platform.openai.com/api-keys", "https://platform.openai.com/api-keys");
                keyField.setPromptText("sk-proj-...");
            }
        };

        toggleGroup.selectedToggleProperty().addListener((obs, old, newToggle) -> {
            if (newToggle != null) {
                selectedProvider = (AIProviderType) newToggle.getUserData();
                updateInfo.run();
            }
        });
        keyField.textProperty().addListener((obs, old, val) -> continueBtn.setDisable(val == null || val.isBlank()));
        updateInfo.run();

        continueBtn.setOnAction(e -> {
            String key = keyField.getText().strip();
            continueBtn.setDisable(true);
            spinner.setVisible(true);
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
            AppContext.get().configureProvider(selectedProvider, key);
            AppContext.get().getAi().validateApiKey(key).thenAcceptAsync(valid ->
                Platform.runLater(() -> {
                    spinner.setVisible(false);
                    if (valid) {
                        if (!AppContext.get().getProfile().isOnboardingComplete()) navigator.showOnboarding();
                        else navigator.showMain();
                    } else {
                        errorLabel.setText("❌ Key validation failed — please double-check and try again.");
                        errorLabel.setVisible(true);
                        errorLabel.setManaged(true);
                        continueBtn.setDisable(false);
                    }
                })
            );
        });

        center.getChildren().addAll(title, subtitle, sep, chooseLabel, chooseHint, providerRow, infoCard);

        StackPane wrapper = new StackPane(center);
        wrapper.setStyle("-fx-background-color: " + C_BG + ";");
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll-pane");
        scroll.setStyle("-fx-background-color: " + C_BG + ";");
        root.setCenter(scroll);
        return root;
    }

    private VBox buildProviderCard(AIProviderType type, ToggleGroup group, boolean selected) {
        RadioButton radio = new RadioButton();
        radio.setToggleGroup(group);
        radio.setUserData(type);
        radio.setSelected(selected);
        radio.setStyle("-fx-text-fill: transparent;");

        String icon = (type == AIProviderType.GEMINI) ? "✦" : "⬡";
        String color = (type == AIProviderType.GEMINI) ? "#4285f4" : "#10a37f";

        Label iconLabel = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 28px; -fx-text-fill: " + color + ";");

        Label nameLabel = new Label(type.displayName);
        nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: " + C_TEXT + "; -fx-font-size: 13px;");
        nameLabel.setWrapText(true);
        nameLabel.setMaxWidth(160);

        Label badgeLabel;
        if (type == AIProviderType.GEMINI) {
            badgeLabel = new Label("Free tier ✓");
            badgeLabel.setStyle("-fx-background-color: derive(" + C_GREEN + ", -30%); " +
                "-fx-text-fill: #6aaa88; -fx-background-radius: 20; -fx-padding: 2 10 2 10; -fx-font-size: 11px;");
        } else {
            badgeLabel = new Label("Pay per use");
            badgeLabel.setStyle("-fx-background-color: derive(" + C_ACCENT + ", -50%); " +
                "-fx-text-fill: " + C_ACCENT + "; -fx-background-radius: 20; -fx-padding: 2 10 2 10; -fx-font-size: 11px;");
        }

        VBox card = new VBox(10, radio, iconLabel, nameLabel, badgeLabel);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(190);
        card.getStyleClass().add("card");
        card.setStyle(card.getStyle() + "-fx-cursor: hand;");
        card.setOnMouseClicked(e -> radio.setSelected(true));
        radio.selectedProperty().addListener((obs, was, isSelected) -> applyCardStyle(card, isSelected));
        applyCardStyle(card, selected);
        return card;
    }

    private void applyCardStyle(VBox card, boolean selected) {
        if (selected) {
            card.setStyle("-fx-background-color: " + C_SURFACE2 + "; -fx-background-radius: 10; " +
                "-fx-border-color: " + C_ACCENT + "; -fx-border-radius: 10; -fx-border-width: 2; " +
                "-fx-padding: 20; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(201,168,76,0.3), 12, 0, 0, 3);");
        } else {
            card.setStyle("-fx-background-color: " + C_SURFACE + "; -fx-background-radius: 10; " +
                "-fx-border-color: " + C_BORDER + "; -fx-border-radius: 10; -fx-border-width: 1; " +
                "-fx-padding: 20; -fx-cursor: hand;");
        }
    }

    private void addInfoText(TextFlow flow, String before, String bold, String after) {
        Text t1 = new Text(before);
        t1.setStyle("-fx-fill: " + C_MUTED + "; -fx-font-size: 13px;");
        Text t2 = new Text(bold);
        t2.setStyle("-fx-fill: " + C_TEXT + "; -fx-font-size: 13px; -fx-font-weight: bold;");
        Text t3 = new Text(after);
        t3.setStyle("-fx-fill: " + C_MUTED + "; -fx-font-size: 13px;");
        flow.getChildren().addAll(t1, t2, t3);
    }

    private void addLink(TextFlow flow, String label, String url) {
        Hyperlink link = new Hyperlink(label);
        link.setStyle("-fx-text-fill: " + C_ACCENT + "; -fx-font-size: 13px; " +
            "-fx-border-color: transparent; -fx-padding: 0; -fx-underline: true;");
        link.setOnAction(e -> openUrl(url));
        flow.getChildren().add(link);
    }

    static void openUrl(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE))
                Desktop.getDesktop().browse(new URI(url));
        } catch (Exception ignored) {
        }
    }

}
