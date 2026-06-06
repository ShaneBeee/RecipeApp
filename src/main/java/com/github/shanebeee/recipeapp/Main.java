package com.github.shanebeee.recipeapp;

import javafx.application.Application;
import javafx.stage.Stage;
import com.github.shanebeee.recipeapp.ui.ScreenNavigator;

/**
 * Application entry point.
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        AppContext.get();

        // Set the taskbar / dock icon
        AppIcon.apply(primaryStage);

        ScreenNavigator navigator = new ScreenNavigator(primaryStage);

        if (!AppContext.get().getStorage().isProviderConfigured()) {
            navigator.showApiKeySetup();
        } else if (!AppContext.get().getProfile().isOnboardingComplete()) {
            navigator.showOnboarding();
        } else {
            navigator.showMain();
        }

        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
