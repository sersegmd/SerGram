package com.sergram;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.Base64;

import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SerGram Local & Shared Profile Customization model (strictly separated from Telegram's
 * TLRPC.User server profile and Telegram Premium entitlements).
 *
 * Modes:
 * - Personal Local Mode (sharedMode = false): visible only on this device inside SerGram.
 * - SerGram Shared Mode (sharedMode = true): produces a versioned, compact `sgp1:<base64url>`
 *   metadata tag that SerGram users can explicitly share or place in their bio. Other SerGram
 *   clients safely decode and render it locally without modifying Telegram's server data, while
 *   official Telegram clients continue displaying the standard profile normally.
 */
public final class SerGramProfileCustomization {

    public static final int FORMAT_VERSION = 1;
    public static final int CARD_STANDARD = 0;
    public static final int CARD_COMPACT = 1;
    public static final int CARD_BANNER = 2;

    public static final String SHARE_PREFIX = "sgp1:";
    private static final Pattern SHARE_TAG_PATTERN = Pattern.compile("sgp1:([A-Za-z0-9_-]{8,512})");

    private static final String PREFS_NAME = "sergram_profile_custom";
    private static final String KEY_LOCAL_PREFIX = "p_local_";
    private static final String KEY_SHARED_CACHE_PREFIX = "p_shared_";
    private static final String KEY_READ_SHARED = "read_shared_enabled";

    private static final ConcurrentHashMap<Long, ProfileStyle> MEM_LOCAL = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Long, ProfileStyle> MEM_SHARED = new ConcurrentHashMap<>();

    public static final class ThemePreset {
        public final String name;
        public final int accent;
        public final int bgStart;
        public final int bgEnd;
        public final int nameColor;
        public final int badgeColor;

        ThemePreset(String name, int accent, int bgStart, int bgEnd, int nameColor, int badgeColor) {
            this.name = name;
            this.accent = accent;
            this.bgStart = bgStart;
            this.bgEnd = bgEnd;
            this.nameColor = nameColor;
            this.badgeColor = badgeColor;
        }
    }

    public static final ThemePreset[] PRESETS = new ThemePreset[]{
            new ThemePreset("Midnight Blue", 0xFF5EA8FF, 0xFF10243E, 0xFF1C3F68, 0xFFFFFFFF, 0xFF5EA8FF),
            new ThemePreset("Royal Violet", 0xFFB388FF, 0xFF21163A, 0xFF472C78, 0xFFF3ECFF, 0xFFB388FF),
            new ThemePreset("Emerald Jade", 0xFF34D399, 0xFF0C2A24, 0xFF135244, 0xFFE6FFF6, 0xFF34D399),
            new ThemePreset("Sunset Ember", 0xFFFF8A65, 0xFF351916, 0xFF6B2E24, 0xFFFFF1EC, 0xFFFF8A65),
            new ThemePreset("Rose Velvet", 0xFFF472B6, 0xFF341428, 0xFF64244C, 0xFFFFECF5, 0xFFF472B6),
            new ThemePreset("Ocean Teal", 0xFF22D3EE, 0xFF0D2B33, 0xFF164E63, 0xFFE8FBFF, 0xFF22D3EE),
            new ThemePreset("Amber Gold", 0xFFFBBF24, 0xFF33260C, 0xFF5F4613, 0xFFFFF8E1, 0xFFFBBF24),
            new ThemePreset("Obsidian Noir", 0xFF94A3B8, 0xFF0B0F14, 0xFF1E293B, 0xFFF8FAFC, 0xFF64748B),
    };

    public static final class ProfileStyle {
        public int version = FORMAT_VERSION;
        public boolean sharedMode = false;
        public int accentColor = 0xFF5EA8FF;
        public int bgStartColor = 0xFF10243E;
        public int bgEndColor = 0xFF1C3F68;
        public int gradientAngle = 135; // 0, 45, 90, 135, 180
        public int nameColor = 0xFFFFFFFF;
        public long customEmojiId = 0L;
        public String customEmojiAlt = "";
        public String badgeText = "";
        public int badgeColor = 0xFF5EA8FF;
        public int cardStyle = CARD_STANDARD;
        public long updatedAt = 0L;

        public ProfileStyle copy() {
            ProfileStyle c = new ProfileStyle();
            c.version = this.version;
            c.sharedMode = this.sharedMode;
            c.accentColor = this.accentColor;
            c.bgStartColor = this.bgStartColor;
            c.bgEndColor = this.bgEndColor;
            c.gradientAngle = this.gradientAngle;
            c.nameColor = this.nameColor;
            c.customEmojiId = this.customEmojiId;
            c.customEmojiAlt = this.customEmojiAlt;
            c.badgeText = this.badgeText;
            c.badgeColor = this.badgeColor;
            c.cardStyle = this.cardStyle;
            c.updatedAt = this.updatedAt;
            return c;
        }
    }

    private SerGramProfileCustomization() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isReadSharedEnabled() {
        return prefs().getBoolean(KEY_READ_SHARED, true);
    }

    public static void setReadSharedEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_READ_SHARED, enabled).apply();
    }

    public static void saveLocalStyle(long userId, ProfileStyle style) {
        if (userId == 0L || style == null) return;
        style.version = FORMAT_VERSION;
        style.updatedAt = System.currentTimeMillis();
        sanitize(style);
        String json = toJsonString(style);
        if (json == null) return;
        prefs().edit().putString(KEY_LOCAL_PREFIX + userId, json).apply();
        MEM_LOCAL.put(userId, style.copy());
    }

    public static void clearLocalStyle(long userId) {
        if (userId == 0L) return;
        prefs().edit().remove(KEY_LOCAL_PREFIX + userId).apply();
        MEM_LOCAL.remove(userId);
    }

    public static ProfileStyle getLocalStyle(long userId) {
        if (userId == 0L) return null;
        ProfileStyle mem = MEM_LOCAL.get(userId);
        if (mem != null) return mem.copy();
        String raw = prefs().getString(KEY_LOCAL_PREFIX + userId, null);
        if (TextUtils.isEmpty(raw)) return null;
        ProfileStyle parsed = fromJsonString(raw);
        if (parsed != null) {
            MEM_LOCAL.put(userId, parsed);
            return parsed.copy();
        }
        return null;
    }

    public static ProfileStyle getSharedStyle(long userId) {
        if (userId == 0L || !isReadSharedEnabled()) return null;
        ProfileStyle mem = MEM_SHARED.get(userId);
        if (mem != null) return mem.copy();
        String raw = prefs().getString(KEY_SHARED_CACHE_PREFIX + userId, null);
        if (TextUtils.isEmpty(raw)) return null;
        ProfileStyle parsed = fromJsonString(raw);
        if (parsed != null) {
            MEM_SHARED.put(userId, parsed);
            return parsed.copy();
        }
        return null;
    }

    /**
     * Resolves the effective style for rendering a profile (never modifies TLRPC.User!).
     * Priority: Personal Local Mode override -> cached SerGram Shared Mode tag -> null (default Telegram).
     */
    public static ProfileStyle getEffectiveStyle(long userId) {
        if (userId == 0L) return null;
        ProfileStyle local = getLocalStyle(userId);
        if (local != null) return local;
        return getSharedStyle(userId);
    }

    /**
     * Scans a user's bio/about text for a versioned `sgp1:<base64url>` customization tag.
     * Safe and read-only: ignores malformed/unsupported tags gracefully.
     */
    public static void extractAndCacheFromBio(long userId, String bio) {
        if (userId == 0L || TextUtils.isEmpty(bio) || !isReadSharedEnabled()) return;
        Matcher m = SHARE_TAG_PATTERN.matcher(bio);
        if (!m.find()) return;
        ProfileStyle parsed = decodeShareCode(SHARE_PREFIX + m.group(1));
        if (parsed == null) return;
        parsed.sharedMode = true;
        parsed.updatedAt = System.currentTimeMillis();
        String json = toJsonString(parsed);
        if (json != null) {
            prefs().edit().putString(KEY_SHARED_CACHE_PREFIX + userId, json).apply();
            MEM_SHARED.put(userId, parsed);
        }
    }

    public static String encodeShareCode(ProfileStyle style) {
        if (style == null) return "";
        try {
            ProfileStyle copy = style.copy();
            copy.sharedMode = true;
            copy.version = FORMAT_VERSION;
            sanitize(copy);
            JSONObject o = new JSONObject();
            o.put("v", copy.version);
            o.put("ac", copy.accentColor);
            o.put("b1", copy.bgStartColor);
            o.put("b2", copy.bgEndColor);
            o.put("ga", copy.gradientAngle);
            o.put("nc", copy.nameColor);
            if (copy.customEmojiId != 0L) o.put("ei", copy.customEmojiId);
            if (!TextUtils.isEmpty(copy.customEmojiAlt)) o.put("ea", copy.customEmojiAlt);
            if (!TextUtils.isEmpty(copy.badgeText)) o.put("bt", copy.badgeText);
            o.put("bc", copy.badgeColor);
            o.put("cs", copy.cardStyle);
            byte[] bytes = o.toString().getBytes(StandardCharsets.UTF_8);
            String b64 = Base64.encodeToString(bytes, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            return SHARE_PREFIX + b64;
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static ProfileStyle decodeShareCode(String code) {
        if (TextUtils.isEmpty(code)) return null;
        String trimmed = code.trim();
        Matcher m = SHARE_TAG_PATTERN.matcher(trimmed);
        if (!m.find()) return null;
        try {
            byte[] bytes = Base64.decode(m.group(1), Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            String json = new String(bytes, StandardCharsets.UTF_8);
            ProfileStyle style = fromJsonString(json);
            if (style != null) {
                style.sharedMode = true;
            }
            return style;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static String toJsonString(ProfileStyle s) {
        if (s == null) return null;
        try {
            JSONObject o = new JSONObject();
            o.put("v", s.version);
            o.put("sm", s.sharedMode);
            o.put("ac", s.accentColor);
            o.put("b1", s.bgStartColor);
            o.put("b2", s.bgEndColor);
            o.put("ga", s.gradientAngle);
            o.put("nc", s.nameColor);
            o.put("ei", s.customEmojiId);
            o.put("ea", s.customEmojiAlt != null ? s.customEmojiAlt : "");
            o.put("bt", s.badgeText != null ? s.badgeText : "");
            o.put("bc", s.badgeColor);
            o.put("cs", s.cardStyle);
            o.put("ts", s.updatedAt);
            return o.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static ProfileStyle fromJsonString(String raw) {
        if (TextUtils.isEmpty(raw)) return null;
        try {
            JSONObject o = new JSONObject(raw);
            ProfileStyle s = new ProfileStyle();
            int ver = o.optInt("v", 1);
            // Forward-safe: accept v1+ while clamping recognized fields cleanly.
            if (ver < 1) return null;
            s.version = ver;
            s.sharedMode = o.optBoolean("sm", false);
            s.accentColor = o.optInt("ac", s.accentColor);
            s.bgStartColor = o.optInt("b1", s.bgStartColor);
            s.bgEndColor = o.optInt("b2", s.bgEndColor);
            s.gradientAngle = o.optInt("ga", 135);
            s.nameColor = o.optInt("nc", 0xFFFFFFFF);
            s.customEmojiId = o.optLong("ei", 0L);
            s.customEmojiAlt = o.optString("ea", "");
            s.badgeText = o.optString("bt", "");
            s.badgeColor = o.optInt("bc", s.accentColor);
            s.cardStyle = o.optInt("cs", CARD_STANDARD);
            s.updatedAt = o.optLong("ts", 0L);
            sanitize(s);
            return s;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void sanitize(ProfileStyle s) {
        // Force opaque alpha on primary palette colors.
        s.accentColor |= 0xFF000000;
        s.bgStartColor |= 0xFF000000;
        s.bgEndColor |= 0xFF000000;
        s.nameColor |= 0xFF000000;
        s.badgeColor |= 0xFF000000;
        if (s.gradientAngle != 0 && s.gradientAngle != 45 && s.gradientAngle != 90
                && s.gradientAngle != 135 && s.gradientAngle != 180) {
            s.gradientAngle = 135;
        }
        if (s.cardStyle < CARD_STANDARD || s.cardStyle > CARD_BANNER) {
            s.cardStyle = CARD_STANDARD;
        }
        if (s.badgeText == null) s.badgeText = "";
        s.badgeText = s.badgeText.trim();
        if (s.badgeText.length() > 16) s.badgeText = s.badgeText.substring(0, 16);
        if (s.customEmojiAlt == null) s.customEmojiAlt = "";
        if (s.customEmojiAlt.length() > 16) s.customEmojiAlt = s.customEmojiAlt.substring(0, 16);
    }

    public static GradientDrawable.Orientation angleToOrientation(int angle) {
        switch (angle) {
            case 0: return GradientDrawable.Orientation.LEFT_RIGHT;
            case 45: return GradientDrawable.Orientation.BL_TR;
            case 90: return GradientDrawable.Orientation.BOTTOM_TOP;
            case 180: return GradientDrawable.Orientation.RIGHT_LEFT;
            default: return GradientDrawable.Orientation.TL_BR;
        }
    }

    public static GradientDrawable buildGradient(ProfileStyle style, float cornerRadiusPx) {
        int c1 = style != null ? style.bgStartColor : 0xFF10243E;
        int c2 = style != null ? style.bgEndColor : 0xFF1C3F68;
        int angle = style != null ? style.gradientAngle : 135;
        GradientDrawable gd = new GradientDrawable(angleToOrientation(angle), new int[]{c1, c2});
        gd.setCornerRadius(cornerRadiusPx);
        return gd;
    }

    public static String getCardStyleLabel(int cardStyle) {
        switch (cardStyle) {
            case CARD_COMPACT: return "Compact";
            case CARD_BANNER: return "Expressive Banner";
            default: return "Standard";
        }
    }

    public static String formatBadgeLabel(long userId) {
        ProfileStyle s = getEffectiveStyle(userId);
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        if (!TextUtils.isEmpty(s.customEmojiAlt)) {
            sb.append(s.customEmojiAlt).append(" ");
        }
        if (!TextUtils.isEmpty(s.badgeText)) {
            sb.append(s.badgeText);
        } else if (s.sharedMode) {
            sb.append("SerGram Shared");
        } else {
            sb.append("Local Style");
        }
        return sb.toString().trim();
    }

    /**
     * Strips any raw `sgp1:...` tag from a displayed bio string in SerGram so the profile stays crisp.
     */
    public static String cleanBioText(String bio) {
        if (TextUtils.isEmpty(bio)) return bio;
        return SHARE_TAG_PATTERN.matcher(bio).replaceAll("").trim();
    }

    public static int getCustomizedProfileCount() {
        return prefs().getAll().size();
    }
}
