package com.sergram;

/**
 * Declares the explicit visibility level of every SerGram feature so local overrides,
 * SerGram-to-SerGram shared formats, and Telegram server-native capabilities are never conflated.
 */
public enum SerGramFeatureVisibility {
    /**
     * Exists strictly in local device storage and affects rendering on this device only.
     * Never mutates Telegram's server profile or claims visibility to other users.
     */
    LOCAL_ONLY("Local Only"),

    /**
     * Exchanged via a documented, versioned SerGram-compatible representation.
     * Compatible SerGram clients decode it; official Telegram keeps a safe fallback.
     */
    SERGRAM_SHARED("SerGram Shared"),

    /**
     * Handled directly by Telegram's MTProto server and governed by real account entitlements
     * and server-side validation rules.
     */
    TELEGRAM_NATIVE("Telegram Native");

    private final String label;

    SerGramFeatureVisibility(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static SerGramFeatureVisibility forCustomEmoji(boolean isRealServerPremium, boolean isSavedMessages) {
        return (isRealServerPremium || isSavedMessages) ? TELEGRAM_NATIVE : SERGRAM_SHARED;
    }

    public static SerGramFeatureVisibility forProfileStyle(boolean sharedMode) {
        return sharedMode ? SERGRAM_SHARED : LOCAL_ONLY;
    }
}
