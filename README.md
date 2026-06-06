# RecipeApp

A personal AI-powered kitchen companion built with Java 25 + JavaFX. Suggests complete dinners based on what's in your pantry, learns from your feedback over time, and helps you become a more confident cook.

---

## Features

### 🍽 What's for Dinner?
- Describe what you're in the mood for, or pick a quick prompt
- Get 3 complete meal suggestions (main dish + sides) tailored to your pantry and preferences
- **Use What I Have mode** — suggestions only use ingredients you already own
- **Inspire Me mode** — suggests anything, with a shopping list of only what you need to buy
- **Tonight's Extras** — temporarily add ingredients you have today but don't normally stock (e.g. a bag of peppers), used for this session only, never saved

### 👨‍🍳 Ask My Chef
- A general cooking chat with your personal AI chef
- Ask anything: techniques, substitutions, conversions, food science, knife skills, storage tips
- Answers are tailored to your dietary needs, appliances, and food preferences
- Uses a lightweight context (no pantry data) to keep token usage low

### 📖 Full Recipe View
- View the complete recipe with ingredients and step-by-step instructions
- Recipes include all components of the meal (main + sides) with timing tips
- Toggle between original and AI-adjusted versions
- **Export to PDF** — clean A4 layout with gold headings, ideal for printing or loading on an iPad

### ⭐ Post-Cook Rating & Adjustment
- Rate recipes 1–5 stars after cooking
- Chat with the AI about what you liked, changed, or would do differently
- The AI automatically detects actionable feedback (e.g. "too spicy", "chicken was dry")
- Offers to **rewrite the recipe** based on your feedback — saved as an adjusted version alongside the original
- All feedback is summarised and fed back as context on future requests so the AI learns your preferences over time

### 📖 Recipe History
- All saved recipes in one place (saved when you view or thumbs-up a suggestion)
- Rate, view, or delete any past recipe
- Adjusted recipes are clearly marked with what was changed

### ⚙️ Settings
- Edit your name, dietary restrictions, allergies
- Full pantry management: dry goods, spices, fridge, freezer — all with chip-based inputs
- Food preferences: liked foods, disliked foods, favourite cuisines
- Kitchen appliances toggle — the AI adapts recipes to what you own (air fryer, Instant Pot, cast iron, etc.)
- Switch between Gemini and OpenAI providers, test your API key
- Reset app data

### 🤖 AI Providers
| Provider | Model | Tier | Notes |
|---|---|---|---|
| Google Gemini | `gemini-2.5-flash-lite` | Free | Default — fast, generous limits, no credit card needed |
| OpenAI | `gpt-4o` | Pay per token | Premium option |

Get a free Gemini key at: https://aistudio.google.com/app/apikey

---

## How the AI works

**What gets sent to the AI on each request:**

| Request type | Context sent |
|---|---|
| Recipe suggestions | Full profile + pantry + recipe history summaries |
| Full recipe fetch | Full profile + pantry + recipe history summaries |
| Recipe adjustment | Full profile + pantry + original recipe + feedback notes |
| Post-cook chat | Full profile + pantry + recipe history summaries |
| Ask My Chef chat | Lightweight profile (no pantry) |
| Detect adjustments | Lightweight profile (no pantry) |

**What never leaves your device:**
- Full recipe content (ingredients + instructions)
- Adjusted recipe content
- Shopping lists
- Raw user notes

Recipe history summaries are short one-liners like *"Chicken Stir Fry — rated 4/5, adjusted: reduce chilli heat"* — capped at 50 entries. Full recipe text is cached locally and never re-sent.

---

## Data storage

All data is stored locally at `~/RecipeApp/`:

| File | Contents |
|---|---|
| `profile.json` | Name, dietary info, pantry, preferences, recipe history summaries |
| `recipes.json` | Cached recipes with ratings, notes, adjusted versions, shopping lists |
| `app.log` | Rolling application log |

Your API key and provider choice are stored in the OS via Java `Preferences` — never in plain JSON files.

---

## Requirements

- Java 25
- Gradle 9.5.0 (Kotlin DSL)
- A Gemini API key (free) — https://aistudio.google.com/app/apikey
  - Or an OpenAI API key — https://platform.openai.com/api-keys

## Running

```bash
./gradlew run
```

Or open in IntelliJ IDEA and run `Main`.

---

## Project structure

```
src/main/java/com/github/shanebeee/recipeapp/
├── Main.java                      — App entry point
├── AppContext.java                 — Singleton: services, state, data migration
├── AppIcon.java                   — Programmatic dock icon (AWT-drawn frying pan)
│
├── ai/
│   ├── AIProvider.java            — Interface (swap providers without changing UI)
│   ├── AIProviderType.java        — Enum: GEMINI / OPENAI
│   ├── GeminiProvider.java        — Gemini 2.5 Flash Lite via REST + retry/backoff
│   └── OpenAIProvider.java        — GPT-4o via Java HttpClient
│
├── model/
│   ├── UserProfile.java           — Profile + pantry + history + AI context builders
│   ├── Pantry.java                — Four categories: pantry, spices, fridge, freezer
│   ├── Recipe.java                — Recipe + rating + notes + adjusted version + shopping list
│   └── RecipeCache.java           — Local recipe collection
│
├── storage/
│   └── JsonStorage.java           — JSON read/write + OS Preferences for API key
│
└── ui/
    ├── BaseScreen.java            — Palette constants, shared helpers, chat bubbles
    ├── ScreenNavigator.java       — Single-scene navigation (no flicker)
    ├── ApiKeyScreen.java          — Provider selection + API key setup
    ├── OnboardingScreen.java      — 4-step onboarding wizard (AI-assisted pantry setup)
    ├── MainScreen.java            — Dinner hub: mode toggle, tonight's extras, quick prompts
    ├── CookingChatScreen.java     — Ask My Chef general cooking chat
    ├── RecipeSuggestScreen.java   — 3 suggestion cards with meal components + shopping lists
    ├── RecipeDetailScreen.java    — Full recipe view with PDF export + adjusted toggle
    ├── RecipeRatingScreen.java    — Post-cook stars + chat + AI adjustment offer
    ├── RecipePdfExporter.java     — Pure-Java AWT PDF generator (A4, markdown-aware)
    ├── HistoryScreen.java         — Recipe history with delete
    ├── SettingsScreen.java        — Full profile/pantry/preferences editor
    ├── ChipInputField.java        — Reusable tag/chip input component
    └── MarkdownRenderer.java      — Renders ## headings, **bold**, bullets → JavaFX nodes
```

---

## Design

**Theme:** Midnight & Gold  
**Palette:** Deep navy backgrounds (`#0d1117`), warm linen text (`#e8dfc8`), amber-gold accents (`#c9a84c`)  
**Font:** Georgia (serif) throughout  
**CSS:** `src/main/resources/com/github/shanebeee/recipeapp/styles.css`

---

## Known limitations / future ideas

- App icon is a programmatically-drawn frying pan — replace with a proper `.icns` by dropping `icon.png` into resources
- Meal planner (plan the week + generate a combined shopping list)
- Recipe History search and filter
- Push notification at dinner time ("what's for dinner tonight?")
