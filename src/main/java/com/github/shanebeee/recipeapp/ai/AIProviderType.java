package com.github.shanebeee.recipeapp.ai;

/**
 * Supported AI providers. Stored in OS Preferences alongside the API key.
 */
public enum AIProviderType {
    OPENAI("OpenAI GPT-4o", "platform.openai.com/api-keys", "sk-..."),
    GEMINI("Google Gemini (Free Tier)", "aistudio.google.com/app/apikey", "AIza...");

    public final String displayName;
    public final String keyUrl;
    public final String keyHint;

    AIProviderType(String displayName, String keyUrl, String keyHint) {
        this.displayName = displayName;
        this.keyUrl = keyUrl;
        this.keyHint = keyHint;
    }

}
