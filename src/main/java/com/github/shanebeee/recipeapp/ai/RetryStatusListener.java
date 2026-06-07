package com.github.shanebeee.recipeapp.ai;

/**
 * Simple global listener that GeminiProvider calls when it is about to retry
 * a request. UI screens can subscribe to this to show a countdown to the user.
 */
public class RetryStatusListener {

    public interface RetryCallback {
        /** Called with the number of seconds to wait before the next attempt. */
        void onRetrying(int delaySecs);
    }

    private static RetryCallback callback = null;

    /** Called by GeminiProvider before each retry attempt. */
    public static void notifyRetrying(int delaySecs) {
        if (callback != null) callback.onRetrying(delaySecs);
    }

    /** Register a callback to be invoked on retry. Pass null to clear. */
    public static void set(RetryCallback cb) {
        callback = cb;
    }
}
