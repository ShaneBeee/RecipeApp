package com.github.shanebeee.recipeapp.ui;

import com.github.shanebeee.recipeapp.AppContext;
import com.github.shanebeee.recipeapp.ai.AIProviderType;
import com.github.shanebeee.recipeapp.model.Pantry;
import com.github.shanebeee.recipeapp.model.UserProfile;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SettingsScreen extends BaseScreen {

    private final ScreenNavigator navigator;
    private final UserProfile profile;
    private final Pantry pantry;

    private TextField nameField;
    private ChipInputField restrictionsChips, allergiesChips;
    private ChipInputField pantryChips, spicesChips, fridgeChips, freezerChips;
    private ChipInputField likedChips, dislikedChips, cuisinesChips;
    private final Map<String, ToggleButton> applianceToggles = new LinkedHashMap<>();
    private ChipInputField applianceCustomChips;
    private ToggleGroup providerToggle;
    private PasswordField apiKeyField;
    private TextFlow keyHintFlow;
    private Hyperlink keyHintLink;

    private static final String[][] PRESET_APPLIANCES = {
            {"🌬️", "Air Fryer"},      {"⚡",  "Instant Pot"},
            {"🍳",  "Cast Iron Pan"},  {"🥘",  "Slow Cooker"},
            {"🔥",  "BBQ / Grill"},    {"🍞",  "Bread Maker"},
            {"🧇",  "Waffle Iron"},    {"🥞",  "Griddle"},
            {"🫙",  "Blender"},        {"⚙️", "Food Processor"},
            {"🍵",  "Rice Cooker"},    {"☕",  "Coffee Maker"},
            {"🫖",  "Keurig"},         {"🥪",  "Toaster / Toaster Oven"},
            {"📡",  "Microwave"},      {"🌡️", "Sous Vide"},
            {"🍕",  "Pizza Stone"},    {"🧃",  "Juicer"},
            {"🍨",  "Ice Cream Maker"},{"🥗",  "Stand Mixer"},
    };

    public SettingsScreen(ScreenNavigator navigator) {
        this.navigator = navigator;
        this.profile = AppContext.get().getProfile();
        this.pantry = profile.getPantry();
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
        Button backBtn = new Button("← Back");
        backBtn.getStyleClass().add("button");
        backBtn.setOnAction(e -> navigator.showMain());

        Label title = new Label("Settings");
        title.getStyleClass().add("label-heading");

        Button saveBtn = new Button("Save Changes");
        saveBtn.setGraphic(emojiLabel("💾", 13));
        saveBtn.getStyleClass().addAll("button", "button-primary");
        saveBtn.setOnAction(e -> saveAll());

        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(16, backBtn, title, spacer, saveBtn);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(16, 32, 16, 32));
        bar.setStyle(TOP_BAR_STYLE);
        return bar;
    }

    private ScrollPane buildContent() {
        VBox content = new VBox(28);
        content.setPadding(new Insets(32, 64, 48, 64));
        content.getChildren().addAll(
                section("👤", "Profile",                          buildProfileSection()),
                section("🥦", "Dietary Restrictions & Allergies", buildDietarySection()),
                section("🧺", "Pantry Inventory",                 buildPantrySection()),
                section("❤️", "Food Preferences",                 buildPrefsSection()),
                section("🍳", "Kitchen Appliances",               buildAppliancesSection()),
                section("🤖", "AI Provider & API Key",            buildProviderSection()),
                buildResetSection()
        );
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.getStyleClass().add("scroll-pane");
        return sp;
    }

    private VBox buildProfileSection() {
        nameField = new TextField(profile.getUserName());
        nameField.setMaxWidth(320);
        nameField.setPromptText("What should we call you?");
        return labeled("Your name", nameField);
    }

    private VBox buildDietarySection() {
        restrictionsChips = new ChipInputField("Type and press Enter  (e.g. vegetarian, gluten-free…)", profile.getDietaryRestrictions());
        allergiesChips    = new ChipInputField("Type and press Enter  (e.g. peanuts, shellfish…)",       profile.getAllergies());
        return new VBox(16, chipGroup("Dietary Restrictions", restrictionsChips), chipGroup("Allergies", allergiesChips));
    }

    private VBox buildPantrySection() {
        pantryChips  = new ChipInputField("pasta, canned tomatoes, olive oil…", pantry.getPantryItems());
        spicesChips  = new ChipInputField("salt, pepper, cumin…",               pantry.getSpices());
        fridgeChips  = new ChipInputField("eggs, milk, cheddar, broccoli…",     pantry.getFridgeItems());
        freezerChips = new ChipInputField("chicken breasts, frozen peas…",      pantry.getFreezerItems());
        return new VBox(16,
                chipGroup("Pantry  (dry goods, canned, pasta, sauces)", pantryChips),
                chipGroup("Spices & Seasonings", spicesChips),
                chipGroup("Fridge", fridgeChips),
                chipGroup("Freezer", freezerChips));
    }

    private VBox buildPrefsSection() {
        likedChips    = new ChipInputField("chicken, garlic, mushrooms…", profile.getLikedFoods());
        dislikedChips = new ChipInputField("cilantro, blue cheese…",      profile.getDislikedFoods());
        cuisinesChips = new ChipInputField("Italian, Thai, Mexican…",     profile.getCuisinePreferences());
        return new VBox(16,
                chipGroup("Foods You Like", likedChips),
                chipGroup("Foods You Dislike / Avoid", dislikedChips),
                chipGroup("Favourite Cuisines", cuisinesChips));
    }

    private VBox buildAppliancesSection() {
        List<String> owned = profile.getAppliances();

        Label hint = new Label("Click to toggle — highlighted means you have it");
        hint.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");

        FlowPane grid = new FlowPane(10, 10);
        grid.setMaxWidth(Double.MAX_VALUE);
        grid.setPadding(new Insets(4, 0, 8, 0));

        for (String[] ap : PRESET_APPLIANCES) {
            String icon = ap[0];
            String name = ap[1];
            boolean have = owned.contains(name);

            Label iconLbl = emojiLabel(icon, 14);
            Label textLbl = new Label(name);
            textLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (have ? C_TEXT : C_MUTED) + ";");
            HBox btnContent = new HBox(6, iconLbl, textLbl);
            btnContent.setAlignment(Pos.CENTER_LEFT);

            ToggleButton btn = new ToggleButton();
            btn.setGraphic(btnContent);
            btn.setSelected(have);
            applyApplianceToggleStyle(btn, have);
            btn.selectedProperty().addListener((obs, wasOn, isOn) -> {
                applyApplianceToggleStyle(btn, isOn);
                textLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (isOn ? C_TEXT : C_MUTED) + ";");
            });
            applianceToggles.put(name, btn);
            grid.getChildren().add(btn);
        }

        List<String> presetNames = List.of(PRESET_APPLIANCES).stream().map(a -> a[1]).toList();
        List<String> customOwned = owned.stream().filter(a -> !presetNames.contains(a)).toList();
        applianceCustomChips = new ChipInputField("Any others? Type and press Enter  (e.g. Thermomix, Traeger…)", customOwned);

        return new VBox(12, hint, grid, subLabel("Other appliances"), applianceCustomChips);
    }

    private void applyApplianceToggleStyle(ToggleButton btn, boolean selected) {
        if (selected) {
            btn.setStyle("-fx-background-color: derive(" + C_ACCENT + ", -45%); -fx-border-color: " + C_ACCENT + ";" +
                    "-fx-border-radius: 8; -fx-background-radius: 8; -fx-border-width: 1.5;" +
                    "-fx-padding: 7 14 7 10; -fx-cursor: hand;" +
                    "-fx-effect: dropshadow(gaussian, rgba(201,168,76,0.35), 6, 0, 0, 1);");
        } else {
            btn.setStyle("-fx-background-color: " + C_SURFACE + "; -fx-border-color: " + C_BORDER + ";" +
                    "-fx-border-radius: 8; -fx-background-radius: 8; -fx-border-width: 1;" +
                    "-fx-padding: 7 14 7 10; -fx-cursor: hand;");
        }
    }

    private VBox buildProviderSection() {
        AIProviderType current = AppContext.get().getProviderType();
        providerToggle = new ToggleGroup();

        RadioButton geminiRadio = new RadioButton(AIProviderType.GEMINI.displayName + "  (Free tier ✓)");
        geminiRadio.setToggleGroup(providerToggle);
        geminiRadio.setUserData(AIProviderType.GEMINI);
        geminiRadio.setStyle("-fx-text-fill: " + C_TEXT + ";");

        RadioButton openaiRadio = new RadioButton(AIProviderType.OPENAI.displayName + "  (Pay per token)");
        openaiRadio.setToggleGroup(providerToggle);
        openaiRadio.setUserData(AIProviderType.OPENAI);
        openaiRadio.setStyle("-fx-text-fill: " + C_TEXT + ";");

        if (current == AIProviderType.GEMINI) geminiRadio.setSelected(true);
        else openaiRadio.setSelected(true);

        keyHintFlow = new TextFlow();
        keyHintLink = new Hyperlink();
        keyHintLink.setStyle("-fx-text-fill: " + C_ACCENT + "; -fx-font-size: 12px; " +
                "-fx-border-color: transparent; -fx-padding: 0; -fx-underline: true;");

        apiKeyField = new PasswordField();
        apiKeyField.setText(AppContext.get().getStorage().loadApiKey());
        apiKeyField.setMaxWidth(460);

        Runnable updateHint = () -> {
            AIProviderType sel = (AIProviderType) providerToggle.getSelectedToggle().getUserData();
            Text prefix = new Text("Get a key at: ");
            prefix.setStyle("-fx-fill: " + C_MUTED + "; -fx-font-size: 12px;");
            keyHintLink.setText(sel.keyUrl);
            keyHintLink.setOnAction(e -> ApiKeyScreen.openUrl("https://" + sel.keyUrl));
            keyHintFlow.getChildren().setAll(prefix, keyHintLink);
            apiKeyField.setPromptText(sel.keyHint);
        };
        providerToggle.selectedToggleProperty().addListener((obs, o, n) -> updateHint.run());
        updateHint.run();

        Label storageNote = new Label("Stored in OS Preferences — never in plain text files.");
        storageNote.getStyleClass().add("label-muted");

        Button validateBtn = new Button("Test Key");
        validateBtn.getStyleClass().add("button");
        Label validateResult = new Label("");
        validateResult.getStyleClass().add("label-muted");
        ProgressIndicator mini = new ProgressIndicator();
        mini.setPrefSize(16, 16);
        mini.setVisible(false);

        validateBtn.setOnAction(e -> {
            String key = apiKeyField.getText().strip();
            if (key.isBlank()) return;
            AIProviderType sel = (AIProviderType) providerToggle.getSelectedToggle().getUserData();
            validateBtn.setDisable(true);
            mini.setVisible(true);
            validateResult.setText("");
            AppContext.get().configureProvider(sel, key);
            AppContext.get().getAi().validateApiKey(key).thenAcceptAsync(valid ->
                    Platform.runLater(() -> {
                        mini.setVisible(false);
                        validateBtn.setDisable(false);
                        validateResult.setText(valid ? "✅ Key is valid!" : "❌ Key validation failed");
                        validateResult.setStyle(valid
                                ? "-fx-text-fill: " + C_GREEN + ";"
                                : "-fx-text-fill: " + C_DANGER + ";");
                    }));
        });

        HBox validateRow = new HBox(10, validateBtn, mini, validateResult);
        validateRow.setAlignment(Pos.CENTER_LEFT);

        return new VBox(12,
                subLabel("Choose AI Provider"), geminiRadio, openaiRadio,
                subLabel("API Key"), apiKeyField, keyHintFlow,
                validateRow, storageNote);
    }

    private VBox buildResetSection() {
        HBox heading = emojiText("⚠️", "  Reset App", 16,
                "-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: " + C_DANGER + ";", 4);

        Label desc = new Label("Deletes your profile, pantry, recipe history, and API key. " +
                "The app will return to the initial setup screen. This cannot be undone.");
        desc.getStyleClass().add("label-muted");
        desc.setWrapText(true);
        desc.setMaxWidth(Double.MAX_VALUE);

        String dataDir = AppContext.get().getStorage().getAppDir().toAbsolutePath().toString();
        Label pathNote = new Label("Data folder: " + dataDir);
        pathNote.setStyle("-fx-font-size: 11px; -fx-text-fill: #2a3040; -fx-font-family: monospace;");

        Button resetBtn = new Button("Reset Everything");
        resetBtn.setGraphic(emojiLabel("🗑", 13));
        resetBtn.setStyle("-fx-background-color: #2a1020; -fx-text-fill: " + C_DANGER + "; " +
                "-fx-border-color: " + C_DANGER + "; -fx-border-radius: 6; -fx-background-radius: 6; " +
                "-fx-border-width: 1; -fx-padding: 8 18 8 14; -fx-cursor: hand;");

        resetBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Reset App");
            confirm.setHeaderText("Are you sure?");
            confirm.setContentText("This will delete your profile, pantry, all saved recipes, and your API key.\n\n" +
                    "The app will go back to the first-launch setup screen.");
            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    AppContext.get().getStorage().resetAll();
                    AppContext.reset();
                    navigator.showApiKeySetup();
                }
            });
        });

        VBox card = new VBox(12, heading, new Separator(), desc, pathNote, resetBtn);
        card.setStyle("-fx-background-color: " + C_BG + "; -fx-background-radius: 10; " +
                "-fx-border-color: " + C_DANGER + "; -fx-border-radius: 10; -fx-border-width: 1; " +
                "-fx-padding: 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 10, 0, 0, 3);");
        return card;
    }

    private void saveAll() {
        profile.setUserName(nameField.getText().strip());
        profile.setDietaryRestrictions(restrictionsChips.getItems());
        profile.setAllergies(allergiesChips.getItems());
        pantry.setPantryItems(pantryChips.getItems());
        pantry.setSpices(spicesChips.getItems());
        pantry.setFridgeItems(fridgeChips.getItems());
        pantry.setFreezerItems(freezerChips.getItems());
        profile.setLikedFoods(likedChips.getItems());
        profile.setDislikedFoods(dislikedChips.getItems());
        profile.setCuisinePreferences(cuisinesChips.getItems());

        List<String> allAppliances = new ArrayList<>();
        applianceToggles.forEach((name, btn) -> { if (btn.isSelected()) allAppliances.add(name); });
        allAppliances.addAll(applianceCustomChips.getItems());
        profile.setAppliances(allAppliances);
        AppContext.get().saveProfile();

        AIProviderType sel = (AIProviderType) providerToggle.getSelectedToggle().getUserData();
        String key = apiKeyField.getText().strip();
        if (!key.isBlank()) AppContext.get().configureProvider(sel, key);
        else AppContext.get().getStorage().saveProviderType(sel);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Saved");
        alert.setHeaderText(null);
        alert.setContentText("Settings saved! The AI will use your updated profile on the next request.");
        alert.showAndWait();
    }

    private VBox section(String emoji, String title, VBox inner) {
        HBox heading = emojiText(emoji, "  " + title, 18,
                "-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + C_TEXT + ";", 4);
        inner.setMaxWidth(Double.MAX_VALUE);
        VBox card = new VBox(16, heading, new Separator(), inner);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private VBox chipGroup(String label, ChipInputField field) {
        Label hint = new Label("Press  Enter  or  ,  to add  ·  click  ✕  to remove");
        hint.setStyle("-fx-text-fill: #2a3040; -fx-font-size: 10px;");
        VBox group = new VBox(6, subLabel(label), field, hint);
        group.setMaxWidth(Double.MAX_VALUE);
        return group;
    }

    private VBox labeled(String label, Control field) {
        return new VBox(6, subLabel(label), field);
    }

    private Label subLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill: " + C_MUTED + "; -fx-font-size: 12px; -fx-font-style: italic;");
        return l;
    }
}
