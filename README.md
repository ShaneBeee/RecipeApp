# RecipeApp

A personal AI-powered recipe assistant built with Java 25, JavaFX, and OpenAI GPT-4o.

## Features

- **First-launch onboarding** — the AI interviews you about your pantry (dry goods, spices, fridge, freezer) and food preferences
- **"What's for dinner?"** — describe what you're in the mood for, and get 3 AI-generated recipe suggestions
- **Thumbs up/down** on suggestions, or ask for 3 more
- **Full recipe view** — tap a suggestion to get the complete ingredients & instructions (AI-generated, locally cached)
- **Post-cook rating** — 1–5 stars + a free-form chat about what you liked, changed, or would do differently
- **AI learns over time** — every rating and note is summarized and fed back as context on future requests
- **Settings** — edit your pantry, dietary restrictions, allergies, and preferences any time

## Data storage

All data is stored locally at `~/RecipeApp/`:
- `profile.json` — your name, dietary info, pantry, preferences, recipe history summaries
- `recipes.json` — cached recipes with ratings and notes
- `app.log` — rotating application log

Your OpenAI API key is stored in the OS keychain via Java `Preferences` (not in plain JSON files).

## Requirements

- Java 25
- Gradle 9.5.0 (uses the Kotlin DSL)
- An OpenAI API key (`sk-proj-...`) — get one at https://platform.openai.com/api-keys

## Running

```bash
./gradlew run
```

Or open in IntelliJ IDEA and run `Main`.

## Project structure

```
src/main/java/com/github/shanebeee/recipeapp/
├── Main.java                     — App entry point
├── AppContext.java                — Singleton holding all services + state
├── ai/
│   ├── AIProvider.java            — Interface (swap providers easily)
│   └── OpenAIProvider.java        — GPT-4o via Java HttpClient
├── model/
│   ├── UserProfile.java           — Name, dietary info, preferences, history
│   ├── Pantry.java                — Four food categories
│   ├── Recipe.java                — Recipe + rating + notes
│   └── RecipeCache.java           — Collection of all cached recipes
├── storage/
│   └── JsonStorage.java           — Read/write JSON + OS keychain for API key
└── ui/
    ├── BaseScreen.java            — Stylesheet loader base class
    ├── ScreenNavigator.java       — Central navigation controller
    ├── ApiKeyScreen.java          — First-launch API key setup
    ├── OnboardingScreen.java      — 4-step onboarding wizard
    ├── MainScreen.java            — "What's for dinner?" hub
    ├── RecipeSuggestScreen.java   — 3 suggestion cards w/ thumbs
    ├── RecipeDetailScreen.java    — Full recipe view
    ├── RecipeRatingScreen.java    — Post-cook stars + chat
    ├── HistoryScreen.java         — All past recipes
    └── SettingsScreen.java        — Edit profile, pantry, preferences
```

## Adding a second AI provider (Gemini, etc.)

1. Implement `AIProvider` interface in a new class, e.g. `GeminiProvider.java`
2. Add a provider selection UI in `ApiKeyScreen`
3. Update `AppContext.getAi()` to return the selected provider

The rest of the app needs zero changes — all AI calls go through the `AIProvider` interface.
