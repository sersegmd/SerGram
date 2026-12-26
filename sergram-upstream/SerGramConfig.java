package com.sergram;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public final class SerGramConfig {

    private static final String PREFS_NAME = "sergram_prefs";
    private static final String RELEASES_API = "https://api.github.com/repos/sersegmd/SerGram/releases/latest";
    private static final int MAX_HISTORY_ITEMS = 250;
    private static final int MAX_REVISIONS_PER_MSG = 5;

    public static final String KEY_GHOST_MODE = "ghost_mode";
    public static final String KEY_HIDE_READ = "hide_read_receipts";
    public static final String KEY_HIDE_TYPING = "hide_typing";
    public static final String KEY_HIDE_ONLINE = "hide_online";
    public static final String KEY_SEND_SILENT_GHOST = "send_silent_ghost";

    public static final String KEY_ANTI_DELETE = "anti_delete";
    public static final String KEY_DELETED_BADGE = "deleted_badge";
    public static final String KEY_TRACK_EDITS = "track_edits";
    public static final String KEY_FORWARD_NO_QUOTE = "forward_no_quote";
    public static final String KEY_STRIP_EXIF = "strip_exif";
    public static final String KEY_HIDE_PHONE = "hide_phone";
    public static final String KEY_FORCE_CALL_RELAY = "force_call_relay";
    public static final String KEY_ALLOW_SCREENSHOTS = "allow_screenshots";
    public static final String KEY_BYPASS_NO_FORWARDS = "bypass_no_forwards";

    public static final String KEY_BLOCK_SPONSORED = "block_sponsored";
    public static final String KEY_FILTERS_ENABLED = "filters_enabled";
    public static final String KEY_FILTERS_LIST = "filters_list";
    public static final String KEY_CONFIRM_CALL = "confirm_call";
    public static final String KEY_CONFIRM_VOICE = "confirm_voice";
    public static final String KEY_CONFIRM_STICKER = "confirm_sticker";
    public static final String KEY_QUICK_TRANSLATE = "quick_translate";
    public static final String KEY_TRANSLATE_LANG = "translate_lang";
    public static final String KEY_HIDE_STORIES = "hide_stories";
    public static final String KEY_HIDE_PREMIUM_PROMO = "hide_premium_promo";
    public static final String KEY_DISABLE_REACTION_NOISE = "disable_reaction_noise";

    public static final String KEY_ZALGO_FILTER = "zalgo_filter";
    public static final String KEY_CALCULATOR = "calculator_enabled";

    private static final String KEY_DELETED_IDS = "deleted_ids_json";
    private static final String KEY_EDIT_HISTORY = "edit_history_json";
    private static final String KEY_LOCKED_CHATS = "locked_chats_set";

    private static final Set<Long> manualReadAllowed = ConcurrentHashMap.newKeySet();
    private static final Set<Long> unlockedSessionChats = ConcurrentHashMap.newKeySet();
    private static final Set<String> deletedCache = ConcurrentHashMap.newKeySet();
    private static boolean deletedLoaded = false;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean getBool(String key, boolean defaultValue) {
        try {
            return prefs().getBoolean(key, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
        }
    }

    public static void setBool(String key, boolean value) {
        try {
            prefs().edit().putBoolean(key, value).apply();
        } catch (Throwable ignored) {
        }
    }

    public static String getString(String key, String defaultValue) {
        try {
            return prefs().getString(key, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
        }
    }

    public static void setString(String key, String value) {
        try {
            prefs().edit().putString(key, value).apply();
        } catch (Throwable ignored) {
        }
    }

    public static boolean isGhostMode() { return getBool(KEY_GHOST_MODE, false); }
    public static boolean shouldHideRead() { return isGhostMode() && getBool(KEY_HIDE_READ, true); }
    public static boolean shouldHideTyping() { return isGhostMode() && getBool(KEY_HIDE_TYPING, true); }
    public static boolean shouldHideOnline() { return isGhostMode() && getBool(KEY_HIDE_ONLINE, true); }
    public static boolean shouldSendSilent() { return isGhostMode() && getBool(KEY_SEND_SILENT_GHOST, true); }
    public static boolean shouldKeepDeleted() { return getBool(KEY_ANTI_DELETE, true); }
    public static boolean shouldShowDeletedBadge() { return shouldKeepDeleted() && getBool(KEY_DELETED_BADGE, true); }
    public static boolean shouldTrackEdits() { return getBool(KEY_TRACK_EDITS, true); }
    public static boolean shouldForwardNoQuote() { return getBool(KEY_FORWARD_NO_QUOTE, false); }
    public static boolean shouldStripExif() { return getBool(KEY_STRIP_EXIF, true); }
    public static boolean shouldHidePhone() { return getBool(KEY_HIDE_PHONE, false); }
    public static boolean shouldForceCallRelay() { return getBool(KEY_FORCE_CALL_RELAY, false); }
    public static boolean isAllowScreenshots() { return getBool(KEY_ALLOW_SCREENSHOTS, true); }
    public static boolean shouldBypassNoForwards() { return getBool(KEY_BYPASS_NO_FORWARDS, true); }
    public static boolean shouldBlockAds() { return getBool(KEY_BLOCK_SPONSORED, true); }
    public static boolean areFiltersEnabled() { return getBool(KEY_FILTERS_ENABLED, true); }
    public static boolean shouldConfirmCall() { return getBool(KEY_CONFIRM_CALL, true); }
    public static boolean shouldConfirmVoice() { return getBool(KEY_CONFIRM_VOICE, false); }
    public static boolean shouldConfirmSticker() { return getBool(KEY_CONFIRM_STICKER, false); }
    public static boolean isQuickTranslateEnabled() { return getBool(KEY_QUICK_TRANSLATE, true); }
    public static String getTranslateLang() { return getString(KEY_TRANSLATE_LANG, "ar"); }
    public static boolean shouldHideStories() { return getBool(KEY_HIDE_STORIES, false); }
    public static boolean shouldHidePremiumPromo() { return getBool(KEY_HIDE_PREMIUM_PROMO, false); }
    public static boolean isZalgoEnabled() { return getBool(KEY_ZALGO_FILTER, true); }
    public static boolean isCalculatorEnabled() { return getBool(KEY_CALCULATOR, true); }

    public static void allowManualReadOnce(long dialogId) {
        manualReadAllowed.add(dialogId);
    }

    public static boolean shouldHideReadFor(long dialogId) {
        if (manualReadAllowed.remove(dialogId)) {
            return false;
        }
        return shouldHideRead();
    }

    private static void ensureDeletedLoaded() {
        if (deletedLoaded) {
            return;
        }
        deletedLoaded = true;
        try {
            JSONArray arr = new JSONArray(getString(KEY_DELETED_IDS, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                deletedCache.add(arr.optString(i));
            }
        } catch (Throwable ignored) {
        }
    }

    public static void markMessageDeleted(long dialogId, int msgId) {
        if (!shouldKeepDeleted() || msgId <= 0) {
            return;
        }
        ensureDeletedLoaded();
        String key = dialogId + ":" + msgId;
        if (deletedCache.add(key)) {
            try {
                List<String> list = new ArrayList<>(deletedCache);
                if (list.size() > MAX_HISTORY_ITEMS) {
                    list = list.subList(list.size() - MAX_HISTORY_ITEMS, list.size());
                    deletedCache.clear();
                    deletedCache.addAll(list);
                }
                JSONArray arr = new JSONArray();
                for (String k : list) {
                    arr.put(k);
                }
                setString(KEY_DELETED_IDS, arr.toString());
            } catch (Throwable ignored) {
            }
        }
    }

    public static boolean isMessageDeleted(long dialogId, int msgId) {
        if (msgId <= 0) {
            return false;
        }
        ensureDeletedLoaded();
        return deletedCache.contains(dialogId + ":" + msgId);
    }

    public static List<String> getDeletedKeys() {
        ensureDeletedLoaded();
        return new ArrayList<>(deletedCache);
    }

    public static void recordEdit(long dialogId, int msgId, String previousText) {
        if (!shouldTrackEdits() || msgId <= 0 || TextUtils.isEmpty(previousText)) {
            return;
        }
        try {
            JSONObject root = new JSONObject(getString(KEY_EDIT_HISTORY, "{}"));
            String key = dialogId + ":" + msgId;
            JSONArray revisions = root.optJSONArray(key);
            if (revisions == null) {
                revisions = new JSONArray();
            }
            if (revisions.length() > 0) {
                JSONObject last = revisions.optJSONObject(revisions.length() - 1);
                if (last != null && previousText.equals(last.optString("t"))) {
                    return;
                }
            }
            JSONObject entry = new JSONObject();
            entry.put("t", previousText);
            entry.put("ts", System.currentTimeMillis());
            revisions.put(entry);
            while (revisions.length() > MAX_REVISIONS_PER_MSG) {
                revisions.remove(0);
            }
            root.put(key, revisions);
            while (root.length() > MAX_HISTORY_ITEMS) {
                Iterator<String> it = root.keys();
                if (it.hasNext()) {
                    root.remove(it.next());
                } else {
                    break;
                }
            }
            setString(KEY_EDIT_HISTORY, root.toString());
        } catch (Throwable ignored) {
        }
    }

    public static List<String> getAllHistoryEntries() {
        List<String> out = new ArrayList<>();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        try {
            JSONObject root = new JSONObject(getString(KEY_EDIT_HISTORY, "{}"));
            Iterator<String> keys = root.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONArray arr = root.optJSONArray(key);
                if (arr == null || arr.length() == 0) {
                    continue;
                }
                StringBuilder sb = new StringBuilder();
                sb.append("Edited · #").append(key).append("\n");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject item = arr.optJSONObject(i);
                    if (item == null) {
                        continue;
                    }
                    String ts = fmt.format(new Date(item.optLong("ts", 0)));
                    sb.append("[").append(ts).append("] ").append(item.optString("t")).append("\n");
                }
                out.add(sb.toString().trim());
            }
        } catch (Throwable ignored) {
        }
        ensureDeletedLoaded();
        for (String key : deletedCache) {
            out.add("Deleted · #" + key + " (preserved locally)");
        }
        return out;
    }

    public static void clearHistory() {
        deletedCache.clear();
        setString(KEY_DELETED_IDS, "[]");
        setString(KEY_EDIT_HISTORY, "{}");
    }

    public static String formatPhoneIfAllowed(String formattedPhone) {
        if (shouldHidePhone()) {
            return "Hidden";
        }
        return formattedPhone;
    }

    public static void stripJpegExif(String filePath) {
        if (!shouldStripExif() || TextUtils.isEmpty(filePath)) {
            return;
        }
        String lower = filePath.toLowerCase(Locale.US);
        if (!lower.endsWith(".jpg") && !lower.endsWith(".jpeg")) {
            return;
        }
        try {
            ExifInterface exif = new ExifInterface(filePath);
            String[] tags = {
                ExifInterface.TAG_MAKE,
                ExifInterface.TAG_MODEL,
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_ALTITUDE,
                ExifInterface.TAG_GPS_ALTITUDE_REF,
                ExifInterface.TAG_GPS_TIMESTAMP,
                ExifInterface.TAG_GPS_DATESTAMP,
                ExifInterface.TAG_DATETIME,
                ExifInterface.TAG_DATETIME_DIGITIZED,
                ExifInterface.TAG_DATETIME_ORIGINAL,
                ExifInterface.TAG_ARTIST,
                ExifInterface.TAG_COPYRIGHT,
                ExifInterface.TAG_IMAGE_DESCRIPTION,
                ExifInterface.TAG_SOFTWARE
            };
            for (String tag : tags) {
                exif.setAttribute(tag, null);
            }
            exif.saveAttributes();
        } catch (Throwable ignored) {
        }
    }

    public static Set<String> getLockedChatIds() {
        try {
            return new HashSet<>(prefs().getStringSet(KEY_LOCKED_CHATS, new HashSet<>()));
        } catch (Throwable ignored) {
            return new HashSet<>();
        }
    }

    public static boolean isChatLocked(long dialogId) {
        return getLockedChatIds().contains(String.valueOf(dialogId));
    }

    public static boolean isChatUnlockedThisSession(long dialogId) {
        return unlockedSessionChats.contains(dialogId);
    }

    public static void markChatUnlocked(long dialogId) {
        unlockedSessionChats.add(dialogId);
    }

    public static void clearUnlockedSessions() {
        unlockedSessionChats.clear();
    }

    public static boolean toggleChatLock(long dialogId) {
        Set<String> set = getLockedChatIds();
        String key = String.valueOf(dialogId);
        boolean locked;
        if (set.contains(key)) {
            set.remove(key);
            unlockedSessionChats.remove(dialogId);
            locked = false;
        } else {
            set.add(key);
            locked = true;
        }
        prefs().edit().putStringSet(KEY_LOCKED_CHATS, set).apply();
        return locked;
    }

    public static boolean requestDeviceUnlock(Activity activity, int requestCode) {
        if (activity == null) {
            return false;
        }
        try {
            KeyguardManager km = (KeyguardManager) activity.getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null && km.isKeyguardSecure()) {
                Intent intent = km.createConfirmDeviceCredentialIntent("SerGram", "Unlock protected chat");
                if (intent != null) {
                    activity.startActivityForResult(intent, requestCode);
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static List<String> getFilterLines() {
        String raw = getString(KEY_FILTERS_LIST, "#sponsored|HIDE\npromo code|REMOVE\n");
        List<String> lines = new ArrayList<>();
        for (String line : raw.split("\n")) {
            String t = line.trim();
            if (!t.isEmpty()) {
                lines.add(t);
            }
        }
        return lines;
    }

    public static void saveFilterLines(List<String> lines) {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            if (!TextUtils.isEmpty(line)) {
                sb.append(line.trim()).append('\n');
            }
        }
        setString(KEY_FILTERS_LIST, sb.toString());
    }

    public static String applyFilters(String input) {
        if (!areFiltersEnabled() || TextUtils.isEmpty(input)) {
            return input;
        }
        String result = input;
        for (String line : getFilterLines()) {
            String[] parts = line.split("\\|", 2);
            String phrase = parts[0].trim();
            String mode = parts.length > 1 ? parts[1].trim().toUpperCase(Locale.US) : "HIDE";
            if (phrase.isEmpty()) {
                continue;
            }
            Pattern p = Pattern.compile(Pattern.quote(phrase), Pattern.CASE_INSENSITIVE);
            if (p.matcher(result).find()) {
                if ("HIDE".equals(mode)) {
                    return "[Filtered message]";
                } else if ("BLUR".equals(mode)) {
                    result = p.matcher(result).replaceAll("•••••");
                } else {
                    result = p.matcher(result).replaceAll("").replaceAll("\\s{2,}", " ").trim();
                }
            }
        }
        return result;
    }

    public static void openQuickTranslate(Context context, String text) {
        if (context == null || TextUtils.isEmpty(text)) {
            return;
        }
        try {
            String lang = Uri.encode(getTranslateLang());
            String encoded = Uri.encode(text);
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://translate.google.com/?sl=auto&tl=" + lang + "&text=" + encoded));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable ignored) {
            Toast.makeText(context, "Could not open translator", Toast.LENGTH_SHORT).show();
        }
    }

    public static void copyToClipboard(Context context, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("SerGram", text));
                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable ignored) {
        }
    }

    public static void checkForUpdate(Activity activity) {
        if (activity == null) {
            return;
        }
        Toast.makeText(activity, "Checking for updates...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String latestTag = null;
            String releaseUrl = null;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(RELEASES_API).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "SerGram-Android");
                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();
                    JSONObject obj = new JSONObject(sb.toString());
                    latestTag = obj.optString("tag_name", "").trim();
                    String html = obj.optString("html_url", "").trim();
                    if (html.startsWith("https://")) {
                        releaseUrl = html;
                    }
                }
                conn.disconnect();
            } catch (Throwable ignored) {
            }

            final String fTag = latestTag;
            final String fUrl = releaseUrl;
            String currentVer = "";
            try {
                PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
                currentVer = info.versionName != null ? info.versionName : "";
            } catch (Throwable ignored) {
            }
            final String fCurrent = currentVer;

            new Handler(Looper.getMainLooper()).post(() -> {
                if (activity.isFinishing()) {
                    return;
                }
                if (TextUtils.isEmpty(fTag) || TextUtils.isEmpty(fUrl)) {
                    Toast.makeText(activity, "No newer release found right now", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (fTag.equalsIgnoreCase(fCurrent) || fTag.equalsIgnoreCase("v" + fCurrent)) {
                    Toast.makeText(activity, "SerGram is up to date (" + fTag + ")", Toast.LENGTH_SHORT).show();
                    return;
                }
                new AlertDialog.Builder(activity)
                    .setTitle("Update available: " + fTag)
                    .setMessage("A newer release of SerGram is ready. Open the release page to download it?")
                    .setPositiveButton("Open", (d, w) -> {
                        try {
                            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(fUrl)));
                        } catch (Throwable ignored) {
                        }
                    })
                    .setNegativeButton("Later", null)
                    .show();
            });
        }).start();
    }

    public static String processOutgoingText(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String result = input;
        if (isCalculatorEnabled()) {
            result = tryCalculate(result);
        }
        if (isZalgoEnabled()) {
            result = cleanZalgo(result);
        }
        return result;
    }

    public static String processIncomingText(long dialogId, int msgId, String input) {
        if (TextUtils.isEmpty(input)) {
            return input;
        }
        String result = input;
        if (isZalgoEnabled()) {
            result = cleanZalgo(result);
        }
        if (areFiltersEnabled()) {
            result = applyFilters(result);
        }
        if (shouldShowDeletedBadge() && isMessageDeleted(dialogId, msgId) && !result.startsWith("[Deleted]")) {
            result = "[Deleted] " + result;
        }
        return result;
    }

    public static String cleanZalgo(String input) {
        if (TextUtils.isEmpty(input)) {
            return input;
        }
        StringBuilder sb = new StringBuilder(input.length());
        int combiningCount = 0;
        for (int i = 0; i < input.length(); ) {
            int cp = input.codePointAt(i);
            int type = Character.getType(cp);
            boolean isCombining = type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK;
            if (isCombining) {
                combiningCount++;
                if (combiningCount <= 1) {
                    sb.appendCodePoint(cp);
                }
            } else {
                combiningCount = 0;
                sb.appendCodePoint(cp);
            }
            i += Character.charCount(cp);
        }
        return sb.toString();
    }

    public static String tryCalculate(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (!trimmed.startsWith("=") || trimmed.length() < 2) {
            return input;
        }
        String expr = trimmed.substring(1).trim();
        if (expr.isEmpty()) {
            return input;
        }
        try {
            double value = new ExpressionParser(expr).parse();
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                return input;
            }
            String formatted;
            if (Math.abs(value - Math.rint(value)) < 1e-10 && Math.abs(value) < 1e15) {
                formatted = String.valueOf(Math.round(value));
            } else {
                DecimalFormat df = new DecimalFormat("0.######", DecimalFormatSymbols.getInstance(Locale.US));
                formatted = df.format(value);
            }
            return expr + " = " + formatted;
        } catch (RuntimeException ignored) {
            return input;
        }
    }

    private static final class ExpressionParser {
        private final String s;
        private int pos = -1;
        private int ch;

        ExpressionParser(String expr) {
            this.s = expr.replace('×', '*').replace('÷', '/').replace(',', '.');
            nextChar();
        }

        private void nextChar() {
            ch = (++pos < s.length()) ? s.charAt(pos) : -1;
        }

        private boolean eat(int target) {
            while (ch == ' ') {
                nextChar();
            }
            if (ch == target) {
                nextChar();
                return true;
            }
            return false;
        }

        double parse() {
            double x = parseExpression();
            if (pos < s.length()) {
                throw new IllegalArgumentException("Unexpected char");
            }
            return x;
        }

        private double parseExpression() {
            double x = parseTerm();
            for (;;) {
                if (eat('+')) {
                    x += parseTerm();
                } else if (eat('-')) {
                    x -= parseTerm();
                } else {
                    return x;
                }
            }
        }

        private double parseTerm() {
            double x = parseFactor();
            for (;;) {
                if (eat('*')) {
                    x *= parseFactor();
                } else if (eat('/')) {
                    x /= parseFactor();
                } else if (eat('%')) {
                    x %= parseFactor();
                } else {
                    return x;
                }
            }
        }

        private double parseFactor() {
            if (eat('+')) {
                return parseFactor();
            }
            if (eat('-')) {
                return -parseFactor();
            }
            double x;
            int startPos = this.pos;
            if (eat('(')) {
                x = parseExpression();
                if (!eat(')')) {
                    throw new IllegalArgumentException("Missing paren");
                }
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') {
                    nextChar();
                }
                x = Double.parseDouble(s.substring(startPos, this.pos));
            } else {
                throw new IllegalArgumentException("Unexpected token");
            }
            if (eat('^')) {
                x = Math.pow(x, parseFactor());
            }
            return x;
        }
    }
}
