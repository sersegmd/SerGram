package com.sergram;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SerGramConfig {

    private static final String PREFS_NAME = "sergram_prefs";
    private static final String RELEASES_API = "https://api.github.com/repos/sersegmd/SerGram/releases/latest";
    private static final int MAX_HISTORY_ITEMS = 200;
    private static final int MAX_REVISIONS_PER_MSG = 5;
    private static final int MAX_HISTORY_CHARS = 180_000;
    public static final int REQ_UNLOCK_CHAT = 991020;

    // Ghost Mode (OFF by default to protect account & API ID)
    public static final String KEY_GHOST_MODE = "ghost_mode";
    public static final String KEY_HIDE_READ = "hide_read_receipts";
    public static final String KEY_HIDE_TYPING = "hide_typing";
    public static final String KEY_HIDE_ONLINE = "hide_online";
    public static final String KEY_SEND_SILENT_GHOST = "send_silent_ghost";

    // Privacy overrides (ToS-sensitive overrides default to OFF)
    public static final String KEY_ANTI_DELETE = "anti_delete";
    public static final String KEY_DELETED_BADGE = "deleted_badge";
    public static final String KEY_TRACK_EDITS = "track_edits";
    public static final String KEY_FORWARD_NO_QUOTE = "forward_no_quote";
    public static final String KEY_STRIP_EXIF = "strip_exif";
    public static final String KEY_HIDE_PHONE = "hide_phone";
    public static final String KEY_FORCE_CALL_RELAY = "force_call_relay";
    public static final String KEY_ALLOW_SCREENSHOTS = "allow_screenshots";
    public static final String KEY_BYPASS_NO_FORWARDS = "bypass_no_forwards";

    // Locked chats & privacy previews
    public static final String KEY_AUTO_RELOCK_CHATS = "auto_relock_chats";
    public static final String KEY_HIDE_LOCKED_PREVIEW = "hide_locked_preview";
    public static final String KEY_HIDE_LOCKED_NOTIF = "hide_locked_notif";

    // Chat tools & clean links
    public static final String KEY_BLOCK_SPONSORED = "block_sponsored";
    public static final String KEY_FILTERS_ENABLED = "filters_enabled";
    public static final String KEY_FILTERS_LIST = "filters_list";
    public static final String KEY_QUICK_TRANSLATE = "quick_translate";
    public static final String KEY_TRANSLATE_LANG = "translate_lang";
    public static final String KEY_HIDE_STORIES = "hide_stories";
    public static final String KEY_ZALGO_FILTER = "zalgo_filter";
    public static final String KEY_CALCULATOR = "calculator_enabled";
    public static final String KEY_CLEAN_URLS = "clean_urls";

    // Verified action confirmations
    public static final String KEY_CONFIRM_CALL = "confirm_call";
    public static final String KEY_CONFIRM_VOICE = "confirm_voice";
    public static final String KEY_CONFIRM_STICKER = "confirm_sticker";

    public static final String[] TRANSLATE_LANG_CODES = {"ar", "fr", "en", "es", "tr", "ru", "uk"};
    public static final String[] TRANSLATE_LANG_LABELS = {
        "Arabic (العربية)",
        "French (Français)",
        "English",
        "Spanish (Español)",
        "Turkish (Türkçe)",
        "Russian (Русский)",
        "Ukrainian (Українська)"
    };

    private static final String[] BACKUP_BOOL_KEYS = {
        KEY_GHOST_MODE,
        KEY_HIDE_READ,
        KEY_HIDE_TYPING,
        KEY_HIDE_ONLINE,
        KEY_SEND_SILENT_GHOST,
        KEY_ANTI_DELETE,
        KEY_DELETED_BADGE,
        KEY_TRACK_EDITS,
        KEY_FORWARD_NO_QUOTE,
        KEY_STRIP_EXIF,
        KEY_HIDE_PHONE,
        KEY_FORCE_CALL_RELAY,
        KEY_ALLOW_SCREENSHOTS,
        KEY_BYPASS_NO_FORWARDS,
        KEY_AUTO_RELOCK_CHATS,
        KEY_HIDE_LOCKED_PREVIEW,
        KEY_HIDE_LOCKED_NOTIF,
        KEY_BLOCK_SPONSORED,
        KEY_FILTERS_ENABLED,
        KEY_QUICK_TRANSLATE,
        KEY_HIDE_STORIES,
        KEY_ZALGO_FILTER,
        KEY_CALCULATOR,
        KEY_CLEAN_URLS,
        KEY_CONFIRM_CALL,
        KEY_CONFIRM_VOICE,
        KEY_CONFIRM_STICKER
    };

    private static final Set<String> TRACKING_PARAMS = new HashSet<>(Arrays.asList(
        "fbclid", "gclid", "dclid", "msclkid", "gbraid", "wbraid",
        "mc_cid", "mc_eid", "igsh", "igshid", "si", "ref_src", "ref_url",
        "spm", "vero_id", "vero_conv", "mkt_tok", "yclid", "wickedid",
        "twclid", "tt_from", "share_app_id", "checksum", "_hsenc", "_hsmi",
        "oly_anon_id", "oly_enc_id", "s_kwcid", "rb_gid"
    ));

    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>\"']+");

    private static final String KEY_DELETED_CHANNEL_IDS = "deleted_ch_ids_json";
    private static final String KEY_DELETED_PRIVATE_IDS = "deleted_pm_ids_json";
    private static final String KEY_EDIT_HISTORY = "edit_history_json";
    private static final String KEY_LOCKED_CHATS = "locked_chats_set";
    private static final String LOCK_OVERLAY_TAG = "sergram_lock_overlay";

    private static final Set<Long> manualReadAllowed = ConcurrentHashMap.newKeySet();
    private static final Set<Long> unlockedSessionChats = ConcurrentHashMap.newKeySet();
    private static final Set<String> deletedChannelCache = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> deletedPrivateCache = ConcurrentHashMap.newKeySet();
    private static volatile boolean deletedLoaded = false;

    private static volatile long pendingUnlockDialogId = 0L;
    private static volatile Runnable pendingUnlockSuccess = null;
    private static volatile Runnable pendingUnlockCancel = null;

    private static final AtomicBoolean lifecycleRegistered = new AtomicBoolean(false);
    private static volatile int startedActivities = 0;
    private static volatile WeakReference<Activity> currentActivityRef = new WeakReference<>(null);

    private static final AtomicBoolean bypassCallOnce = new AtomicBoolean(false);
    private static final AtomicBoolean bypassVoiceOnce = new AtomicBoolean(false);
    private static final AtomicBoolean bypassStickerOnce = new AtomicBoolean(false);

    public static final class HistoryEntry {
        public static final int TYPE_EDITED = 0;
        public static final int TYPE_DELETED_CHANNEL = 1;
        public static final int TYPE_DELETED_PRIVATE = 2;

        public final int type;
        public final String key;
        public final long timestamp;
        public final String oldText;
        public final String newText;
        public final String title;
        public final String body;

        HistoryEntry(int type, String key, long timestamp, String oldText, String newText, String title, String body) {
            this.type = type;
            this.key = key;
            this.timestamp = timestamp;
            this.oldText = oldText != null ? oldText : "";
            this.newText = newText != null ? newText : "";
            this.title = title;
            this.body = body;
        }

        public boolean isDeleted() {
            return type != TYPE_EDITED;
        }
    }

    private static SharedPreferences prefs() {
        ensureLifecycleRegistered();
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void ensureLifecycleRegistered() {
        if (lifecycleRegistered.get()) {
            return;
        }
        try {
            Context appCtx = ApplicationLoader.applicationContext;
            if (appCtx instanceof Application && lifecycleRegistered.compareAndSet(false, true)) {
                ((Application) appCtx).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                    @Override
                    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                        currentActivityRef = new WeakReference<>(activity);
                    }

                    @Override
                    public void onActivityStarted(Activity activity) {
                        startedActivities++;
                        currentActivityRef = new WeakReference<>(activity);
                    }

                    @Override
                    public void onActivityResumed(Activity activity) {
                        currentActivityRef = new WeakReference<>(activity);
                    }

                    @Override
                    public void onActivityPaused(Activity activity) {
                    }

                    @Override
                    public void onActivityStopped(Activity activity) {
                        startedActivities = Math.max(0, startedActivities - 1);
                        if (startedActivities == 0 && pendingUnlockDialogId == 0L && shouldAutoRelockChats()) {
                            clearUnlockedSessions();
                        }
                    }

                    @Override
                    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
                    }

                    @Override
                    public void onActivityDestroyed(Activity activity) {
                        Activity cur = currentActivityRef.get();
                        if (cur == activity) {
                            currentActivityRef = new WeakReference<>(null);
                        }
                    }
                });
            }
        } catch (Throwable ignored) {
        }
    }

    public static Activity getForegroundActivity() {
        return currentActivityRef.get();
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

    // Opt-in defaults (OFF for ToS-sensitive features)
    public static boolean isGhostMode() { return getBool(KEY_GHOST_MODE, false); }
    public static boolean shouldHideRead() { return isGhostMode() && getBool(KEY_HIDE_READ, false); }
    public static boolean shouldHideTyping() { return isGhostMode() && getBool(KEY_HIDE_TYPING, false); }
    public static boolean shouldHideOnline() { return isGhostMode() && getBool(KEY_HIDE_ONLINE, false); }
    public static boolean shouldSendSilent() { return isGhostMode() && getBool(KEY_SEND_SILENT_GHOST, false); }
    public static boolean shouldKeepDeleted() { return getBool(KEY_ANTI_DELETE, false); }
    public static boolean shouldShowDeletedBadge() { return shouldKeepDeleted() && getBool(KEY_DELETED_BADGE, false); }
    public static boolean shouldTrackEdits() { return getBool(KEY_TRACK_EDITS, false); }
    public static boolean shouldForwardNoQuote() { return getBool(KEY_FORWARD_NO_QUOTE, false); }
    public static boolean shouldStripExif() { return getBool(KEY_STRIP_EXIF, true); }
    public static boolean shouldHidePhone() { return getBool(KEY_HIDE_PHONE, false); }
    public static boolean shouldForceCallRelay() { return getBool(KEY_FORCE_CALL_RELAY, false); }
    public static boolean isAllowScreenshots() { return getBool(KEY_ALLOW_SCREENSHOTS, false); }
    public static boolean shouldBypassNoForwards() { return getBool(KEY_BYPASS_NO_FORWARDS, false); }
    public static boolean shouldAutoRelockChats() { return getBool(KEY_AUTO_RELOCK_CHATS, true); }
    public static boolean shouldHideLockedPreview() { return getBool(KEY_HIDE_LOCKED_PREVIEW, true); }
    public static boolean shouldHideLockedNotif() { return getBool(KEY_HIDE_LOCKED_NOTIF, true); }
    public static boolean shouldBlockAds() { return getBool(KEY_BLOCK_SPONSORED, false); }
    public static boolean areFiltersEnabled() { return getBool(KEY_FILTERS_ENABLED, true); }
    public static boolean isQuickTranslateEnabled() { return getBool(KEY_QUICK_TRANSLATE, true); }
    public static String getTranslateLang() { return getString(KEY_TRANSLATE_LANG, "ar"); }
    public static boolean shouldHideStories() { return getBool(KEY_HIDE_STORIES, false); }
    public static boolean isZalgoEnabled() { return getBool(KEY_ZALGO_FILTER, true); }
    public static boolean isCalculatorEnabled() { return getBool(KEY_CALCULATOR, true); }
    public static boolean shouldCleanUrls() { return getBool(KEY_CLEAN_URLS, true); }
    public static boolean shouldConfirmCall() { return getBool(KEY_CONFIRM_CALL, false); }
    public static boolean shouldConfirmVoice() { return getBool(KEY_CONFIRM_VOICE, false); }
    public static boolean shouldConfirmSticker() { return getBool(KEY_CONFIRM_STICKER, false); }

    public static void grantCallBypass() { bypassCallOnce.set(true); }
    public static boolean consumeCallBypass() { return bypassCallOnce.getAndSet(false); }
    public static void grantVoiceBypass() { bypassVoiceOnce.set(true); }
    public static boolean consumeVoiceBypass() { return bypassVoiceOnce.getAndSet(false); }
    public static void grantStickerBypass() { bypassStickerOnce.set(true); }
    public static boolean consumeStickerBypass() { return bypassStickerOnce.getAndSet(false); }

    public static boolean isVoiceSendParams(String path, TLRPC.Document document) {
        if (!TextUtils.isEmpty(path)) {
            String lower = path.toLowerCase(Locale.US);
            if (lower.endsWith(".ogg") || lower.endsWith(".oga") || lower.endsWith(".opus")) {
                return true;
            }
        }
        if (document != null && document.attributes != null) {
            for (int i = 0; i < document.attributes.size(); i++) {
                TLRPC.DocumentAttribute attr = document.attributes.get(i);
                if (attr instanceof TLRPC.TL_documentAttributeAudio && ((TLRPC.TL_documentAttributeAudio) attr).voice) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isStickerSendParams(TLRPC.Document document) {
        if (document != null && document.attributes != null) {
            for (int i = 0; i < document.attributes.size(); i++) {
                if (document.attributes.get(i) instanceof TLRPC.TL_documentAttributeSticker) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean maybeConfirmSend(boolean isVoice, boolean isSticker, Runnable resendAction) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            return false;
        }
        Activity activity = getForegroundActivity();
        if (activity == null || activity.isFinishing()) {
            return false;
        }
        if (isVoice && shouldConfirmVoice()) {
            if (consumeVoiceBypass()) {
                return false;
            }
            showConfirmDialog(
                activity,
                "Send voice message?",
                "Confirm before sending this voice note.",
                "Send",
                () -> {
                    grantVoiceBypass();
                    resendAction.run();
                }
            );
            return true;
        }
        if (isSticker && shouldConfirmSticker()) {
            if (consumeStickerBypass()) {
                return false;
            }
            showConfirmDialog(
                activity,
                "Send sticker?",
                "Confirm before sending this sticker.",
                "Send",
                () -> {
                    grantStickerBypass();
                    resendAction.run();
                }
            );
            return true;
        }
        return false;
    }

    public static void showConfirmDialog(Activity activity, String title, String message, String confirmLabel, Runnable onConfirm) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        try {
            new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(confirmLabel, (d, w) -> {
                    if (onConfirm != null) {
                        onConfirm.run();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
        } catch (Throwable ignored) {
        }
    }

    public static String getTranslateLangLabel(String code) {
        if (code != null) {
            for (int i = 0; i < TRANSLATE_LANG_CODES.length; i++) {
                if (TRANSLATE_LANG_CODES[i].equalsIgnoreCase(code)) {
                    return TRANSLATE_LANG_LABELS[i];
                }
            }
        }
        return code != null ? code.toUpperCase(Locale.US) : "AR";
    }

    public static void allowManualReadOnce(long dialogId) {
        manualReadAllowed.add(dialogId);
    }

    public static boolean shouldHideReadFor(long dialogId) {
        if (manualReadAllowed.remove(dialogId)) {
            return false;
        }
        return shouldHideRead();
    }

    // ---- Clean URLs ----

    private static boolean isTrackingParam(String key) {
        if (TextUtils.isEmpty(key)) {
            return false;
        }
        String lower = key.toLowerCase(Locale.US);
        return lower.startsWith("utm_") || TRACKING_PARAMS.contains(lower);
    }

    public static Uri cleanUrlUri(Uri uri) {
        if (!shouldCleanUrls() || uri == null || !uri.isHierarchical()) {
            return uri;
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            return uri;
        }
        String lowerScheme = scheme.toLowerCase(Locale.US);
        if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
            return uri;
        }
        try {
            Set<String> names = uri.getQueryParameterNames();
            if (names == null || names.isEmpty()) {
                return uri;
            }
            boolean changed = false;
            for (String n : names) {
                if (isTrackingParam(n)) {
                    changed = true;
                    break;
                }
            }
            if (!changed) {
                return uri;
            }
            Uri.Builder b = uri.buildUpon().clearQuery();
            for (String n : names) {
                if (isTrackingParam(n)) {
                    continue;
                }
                List<String> vals = uri.getQueryParameters(n);
                for (String v : vals) {
                    b.appendQueryParameter(n, v);
                }
            }
            return b.build();
        } catch (Throwable ignored) {
            return uri;
        }
    }

    public static String cleanUrl(String rawUrl) {
        if (!shouldCleanUrls() || TextUtils.isEmpty(rawUrl)) {
            return rawUrl;
        }
        try {
            Uri parsed = Uri.parse(rawUrl);
            Uri cleaned = cleanUrlUri(parsed);
            return cleaned != null ? cleaned.toString() : rawUrl;
        } catch (Throwable ignored) {
            return rawUrl;
        }
    }

    public static String cleanUrlsInText(String text) {
        if (!shouldCleanUrls() || TextUtils.isEmpty(text) || !text.contains("http")) {
            return text;
        }
        Matcher m = URL_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();
        boolean any = false;
        while (m.find()) {
            String raw = m.group();
            String trailing = "";
            while (raw.length() > 1) {
                char last = raw.charAt(raw.length() - 1);
                if (last == '.' || last == ',' || last == '!' || last == '?' || last == ')' || last == ']' || last == ';') {
                    trailing = last + trailing;
                    raw = raw.substring(0, raw.length() - 1);
                } else {
                    break;
                }
            }
            String cleaned = cleanUrl(raw);
            if (!cleaned.equals(raw)) {
                any = true;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(cleaned + trailing));
        }
        if (!any) {
            return text;
        }
        m.appendTail(sb);
        return sb.toString();
    }

    // ---- Anti-delete & Edit history ----

    private static synchronized void ensureDeletedLoaded() {
        if (deletedLoaded) {
            return;
        }
        deletedLoaded = true;
        try {
            JSONArray ch = new JSONArray(getString(KEY_DELETED_CHANNEL_IDS, "[]"));
            for (int i = 0; i < ch.length(); i++) {
                String k = ch.optString(i, "");
                if (!k.isEmpty()) {
                    deletedChannelCache.add(k);
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            JSONArray pm = new JSONArray(getString(KEY_DELETED_PRIVATE_IDS, "[]"));
            for (int i = 0; i < pm.length(); i++) {
                int id = pm.optInt(i, 0);
                if (id > 0) {
                    deletedPrivateCache.add(id);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void markChannelMessageDeleted(long channelDialogId, int msgId) {
        if (!shouldKeepDeleted() || msgId <= 0 || channelDialogId == 0L) {
            return;
        }
        ensureDeletedLoaded();
        long normalized = channelDialogId > 0 ? -channelDialogId : channelDialogId;
        String key = normalized + ":" + msgId;
        if (deletedChannelCache.add(key)) {
            try {
                List<String> list = new ArrayList<>(deletedChannelCache);
                if (list.size() > MAX_HISTORY_ITEMS) {
                    list = list.subList(list.size() - MAX_HISTORY_ITEMS, list.size());
                    deletedChannelCache.clear();
                    deletedChannelCache.addAll(list);
                }
                JSONArray arr = new JSONArray();
                for (String k : list) {
                    arr.put(k);
                }
                setString(KEY_DELETED_CHANNEL_IDS, arr.toString());
            } catch (Throwable ignored) {
            }
        }
    }

    public static void markPrivateMessageDeleted(int msgId) {
        if (!shouldKeepDeleted() || msgId <= 0) {
            return;
        }
        ensureDeletedLoaded();
        if (deletedPrivateCache.add(msgId)) {
            try {
                List<Integer> list = new ArrayList<>(deletedPrivateCache);
                if (list.size() > MAX_HISTORY_ITEMS) {
                    list = list.subList(list.size() - MAX_HISTORY_ITEMS, list.size());
                    deletedPrivateCache.clear();
                    deletedPrivateCache.addAll(list);
                }
                JSONArray arr = new JSONArray();
                for (Integer id : list) {
                    arr.put(id);
                }
                setString(KEY_DELETED_PRIVATE_IDS, arr.toString());
            } catch (Throwable ignored) {
            }
        }
    }

    public static boolean isMessageDeleted(long dialogId, int msgId, boolean isChannel) {
        if (msgId <= 0) {
            return false;
        }
        ensureDeletedLoaded();
        if (isChannel) {
            long normalized = dialogId > 0 ? -dialogId : dialogId;
            return deletedChannelCache.contains(normalized + ":" + msgId);
        }
        return deletedPrivateCache.contains(msgId);
    }

    public static boolean isMessageDeleted(long dialogId, int msgId) {
        if (msgId <= 0) {
            return false;
        }
        return isMessageDeleted(dialogId, msgId, dialogId < 0);
    }

    public static void recordEdit(long dialogId, int msgId, String previousText, String newText) {
        if (!shouldTrackEdits() || msgId <= 0) {
            return;
        }
        if (TextUtils.isEmpty(previousText) || previousText.equals(newText)) {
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
                if (last != null && previousText.equals(last.optString("old"))) {
                    return;
                }
            }
            JSONObject entry = new JSONObject();
            entry.put("old", previousText);
            entry.put("new", newText != null ? newText : "");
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
            String serialized = root.toString();
            while (serialized.length() > MAX_HISTORY_CHARS && root.length() > 0) {
                Iterator<String> it = root.keys();
                if (it.hasNext()) {
                    root.remove(it.next());
                    serialized = root.toString();
                } else {
                    break;
                }
            }
            setString(KEY_EDIT_HISTORY, serialized);
        } catch (Throwable ignored) {
        }
    }

    public static List<HistoryEntry> getHistoryEntries() {
        List<HistoryEntry> out = new ArrayList<>();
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
                for (int i = arr.length() - 1; i >= 0; i--) {
                    JSONObject item = arr.optJSONObject(i);
                    if (item == null) {
                        continue;
                    }
                    long ts = item.optLong("ts", 0);
                    String oldT = item.optString("old", "");
                    String newT = item.optString("new", "");
                    String title = "Edited · #" + key + " · " + fmt.format(new Date(ts));
                    StringBuilder sb = new StringBuilder();
                    sb.append("Before: ").append(oldT);
                    if (!newT.isEmpty()) {
                        sb.append("\nAfter: ").append(newT);
                    }
                    out.add(new HistoryEntry(HistoryEntry.TYPE_EDITED, key, ts, oldT, newT, title, sb.toString()));
                }
            }
        } catch (Throwable ignored) {
        }
        Collections.sort(out, (a, b) -> Long.compare(b.timestamp, a.timestamp));
        ensureDeletedLoaded();
        for (String key : deletedChannelCache) {
            out.add(new HistoryEntry(
                HistoryEntry.TYPE_DELETED_CHANNEL,
                key,
                0L,
                "",
                "",
                "Deleted (channel) · #" + key,
                "Message deleted in channel #" + key
            ));
        }
        for (Integer msgId : deletedPrivateCache) {
            String k = String.valueOf(msgId);
            out.add(new HistoryEntry(
                HistoryEntry.TYPE_DELETED_PRIVATE,
                k,
                0L,
                "",
                "",
                "Deleted (chat/group) · msg #" + msgId,
                "Message #" + msgId + " deleted in private chat or basic group"
            ));
        }
        return out;
    }

    public static List<String> getAllHistoryEntries() {
        List<String> out = new ArrayList<>();
        for (HistoryEntry e : getHistoryEntries()) {
            out.add(e.title + "\n" + e.body);
        }
        return out;
    }

    public static void clearHistory() {
        deletedChannelCache.clear();
        deletedPrivateCache.clear();
        setString(KEY_DELETED_CHANNEL_IDS, "[]");
        setString(KEY_DELETED_PRIVATE_IDS, "[]");
        setString(KEY_EDIT_HISTORY, "{}");
    }

    // ---- Backup & Restore (JSON) ----

    public static String exportBackupJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("schema", 1);
            root.put("app", "SerGram");
            root.put("exported_at", System.currentTimeMillis());

            JSONObject bools = new JSONObject();
            for (String key : BACKUP_BOOL_KEYS) {
                if (prefs().contains(key)) {
                    bools.put(key, prefs().getBoolean(key, false));
                }
            }
            root.put("settings", bools);
            root.put(KEY_TRANSLATE_LANG, getTranslateLang());

            JSONArray filterArr = new JSONArray();
            for (String line : getFilterLines()) {
                filterArr.put(line);
            }
            root.put(KEY_FILTERS_LIST, filterArr);

            JSONArray lockedArr = new JSONArray();
            for (String id : getLockedChatIds()) {
                lockedArr.put(id);
            }
            root.put(KEY_LOCKED_CHATS, lockedArr);
            return root.toString(2);
        } catch (Throwable ignored) {
            return "{}";
        }
    }

    public static int importBackupJson(String jsonText) {
        if (TextUtils.isEmpty(jsonText)) {
            return -1;
        }
        try {
            JSONObject root = new JSONObject(jsonText.trim());
            int schema = root.optInt("schema", -1);
            if (schema != 1 && !"SerGram".equals(root.optString("app", ""))) {
                return -1;
            }
            int restored = 0;
            SharedPreferences.Editor editor = prefs().edit();
            Set<String> allowedBools = new HashSet<>(Arrays.asList(BACKUP_BOOL_KEYS));

            JSONObject bools = root.optJSONObject("settings");
            if (bools != null) {
                Iterator<String> it = bools.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    if (allowedBools.contains(k) && bools.opt(k) instanceof Boolean) {
                        editor.putBoolean(k, bools.getBoolean(k));
                        restored++;
                    }
                }
            }
            String lang = root.optString(KEY_TRANSLATE_LANG, "").trim();
            if (!lang.isEmpty() && lang.length() <= 10) {
                editor.putString(KEY_TRANSLATE_LANG, lang);
                restored++;
            }
            JSONArray filterArr = root.optJSONArray(KEY_FILTERS_LIST);
            if (filterArr != null) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < filterArr.length(); i++) {
                    String line = filterArr.optString(i, "").trim();
                    if (!line.isEmpty()) {
                        sb.append(line).append('\n');
                    }
                }
                editor.putString(KEY_FILTERS_LIST, sb.toString());
                restored++;
            }
            JSONArray lockedArr = root.optJSONArray(KEY_LOCKED_CHATS);
            if (lockedArr != null) {
                Set<String> locked = new HashSet<>();
                for (int i = 0; i < lockedArr.length(); i++) {
                    String id = lockedArr.optString(i, "").trim();
                    if (!id.isEmpty()) {
                        locked.add(id);
                    }
                }
                editor.putStringSet(KEY_LOCKED_CHATS, locked);
                clearUnlockedSessions();
                restored++;
            }
            editor.apply();
            return restored;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    public static void shareText(Activity activity, String title, String text) {
        if (activity == null || TextUtils.isEmpty(text)) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_SUBJECT, title);
            intent.putExtra(Intent.EXTRA_TEXT, text);
            activity.startActivity(Intent.createChooser(intent, title));
        } catch (Throwable ignored) {
            Toast.makeText(activity, "Could not open share menu", Toast.LENGTH_SHORT).show();
        }
    }

    public static String formatPhoneIfAllowed(String formattedPhone) {
        return shouldHidePhone() ? "Hidden" : formattedPhone;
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

    // ---- Locked chats ----

    public static Set<String> getLockedChatIds() {
        try {
            return new HashSet<>(prefs().getStringSet(KEY_LOCKED_CHATS, new HashSet<>()));
        } catch (Throwable ignored) {
            return new HashSet<>();
        }
    }

    public static boolean isChatLocked(long dialogId) {
        return dialogId != 0L && getLockedChatIds().contains(String.valueOf(dialogId));
    }

    public static boolean isChatUnlockedThisSession(long dialogId) {
        ensureLifecycleRegistered();
        return unlockedSessionChats.contains(dialogId);
    }

    public static CharSequence maskLockedPreview(long dialogId, CharSequence preview) {
        if (shouldHideLockedPreview() && isChatLocked(dialogId) && !isChatUnlockedThisSession(dialogId)) {
            return "Locked chat · Message hidden";
        }
        return preview;
    }

    public static String maskLockedNotification(long dialogId, String text) {
        if (shouldHideLockedNotif() && isChatLocked(dialogId) && !isChatUnlockedThisSession(dialogId)) {
            return "New message in locked chat";
        }
        return text;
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

    public static void attachLockOverlay(BaseFragment fragment, long dialogId) {
        if (fragment == null || fragment.fragmentView == null) {
            return;
        }
        if (!isChatLocked(dialogId) || isChatUnlockedThisSession(dialogId)) {
            return;
        }
        if (!(fragment.fragmentView instanceof FrameLayout)) {
            return;
        }
        FrameLayout root = (FrameLayout) fragment.fragmentView;
        if (root.findViewWithTag(LOCK_OVERLAY_TAG) != null) {
            return;
        }
        Context ctx = root.getContext();
        FrameLayout overlay = new FrameLayout(ctx);
        overlay.setTag(LOCK_OVERLAY_TAG);
        overlay.setBackgroundColor(Color.parseColor("#0D1117"));
        overlay.setClickable(true);
        overlay.setFocusable(true);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(64, 64, 64, 64);

        TextView title = new TextView(ctx);
        title.setText("Protected Chat");
        title.setTextSize(20f);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        TextView sub = new TextView(ctx);
        sub.setText("Verify your device lock to view messages in this chat.");
        sub.setTextSize(14f);
        sub.setTextColor(Color.parseColor("#9BA3B4"));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 16, 0, 48);
        col.addView(sub);

        Runnable launchUnlock = () -> {
            Activity act = fragment.getParentActivity();
            if (act == null) {
                return;
            }
            boolean launched = requestDeviceUnlock(
                act,
                dialogId,
                () -> {
                    overlay.setVisibility(View.GONE);
                    if (overlay.getParent() instanceof ViewGroup) {
                        ((ViewGroup) overlay.getParent()).removeView(overlay);
                    }
                },
                fragment::finishFragment
            );
            if (!launched) {
                Toast.makeText(act, "Set a device PIN or screen lock in Android Settings to use chat lock.", Toast.LENGTH_LONG).show();
                fragment.finishFragment();
            }
        };

        Button unlockBtn = new Button(ctx);
        unlockBtn.setText("Unlock");
        unlockBtn.setOnClickListener(v -> launchUnlock.run());
        col.addView(unlockBtn);

        Button backBtn = new Button(ctx);
        backBtn.setText("Back");
        backBtn.setOnClickListener(v -> fragment.finishFragment());
        col.addView(backBtn);

        overlay.addView(col, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            Gravity.CENTER
        ));
        root.addView(overlay, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ));
        new Handler(Looper.getMainLooper()).post(launchUnlock);
    }

    public static boolean requestDeviceUnlock(Activity activity, long dialogId, Runnable onSuccess, Runnable onCancel) {
        if (activity == null) {
            return false;
        }
        try {
            KeyguardManager km = (KeyguardManager) activity.getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null && km.isKeyguardSecure()) {
                Intent intent = km.createConfirmDeviceCredentialIntent("SerGram", "Unlock protected chat");
                if (intent != null) {
                    pendingUnlockDialogId = dialogId;
                    pendingUnlockSuccess = onSuccess;
                    pendingUnlockCancel = onCancel;
                    activity.startActivityForResult(intent, REQ_UNLOCK_CHAT);
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean onActivityUnlockResult(int requestCode, int resultCode) {
        if (requestCode != REQ_UNLOCK_CHAT) {
            return false;
        }
        long did = pendingUnlockDialogId;
        Runnable ok = pendingUnlockSuccess;
        Runnable cancel = pendingUnlockCancel;
        pendingUnlockDialogId = 0L;
        pendingUnlockSuccess = null;
        pendingUnlockCancel = null;

        if (resultCode == Activity.RESULT_OK && did != 0L) {
            unlockedSessionChats.add(did);
            if (ok != null) {
                new Handler(Looper.getMainLooper()).post(ok);
            }
        } else {
            if (cancel != null) {
                new Handler(Looper.getMainLooper()).post(cancel);
            }
        }
        return true;
    }

    // ---- Filters & Translate ----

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
            if (context != null) {
                Toast.makeText(context, "No text to translate", Toast.LENGTH_SHORT).show();
            }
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
        if (shouldCleanUrls()) {
            result = cleanUrlsInText(result);
        }
        if (isZalgoEnabled()) {
            result = cleanZalgo(result);
        }
        return result;
    }

    public static String processIncomingText(long dialogId, int msgId, String input) {
        return processIncomingText(dialogId, msgId, dialogId < 0, input);
    }

    public static String processIncomingText(long dialogId, int msgId, boolean isChannel, String input) {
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
        if (shouldShowDeletedBadge() && isMessageDeleted(dialogId, msgId, isChannel) && !result.startsWith("[Deleted]")) {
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
                if (eat('+')) x += parseTerm();
                else if (eat('-')) x -= parseTerm();
                else return x;
            }
        }

        private double parseTerm() {
            double x = parseFactor();
            for (;;) {
                if (eat('*')) x *= parseFactor();
                else if (eat('/')) x /= parseFactor();
                else if (eat('%')) x %= parseFactor();
                else return x;
            }
        }

        private double parseFactor() {
            if (eat('+')) return parseFactor();
            if (eat('-')) return -parseFactor();
            double x;
            int startPos = this.pos;
            if (eat('(')) {
                x = parseExpression();
                if (!eat(')')) throw new IllegalArgumentException("Missing paren");
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                x = Double.parseDouble(s.substring(startPos, this.pos));
            } else {
                throw new IllegalArgumentException("Unexpected token");
            }
            if (eat('^')) x = Math.pow(x, parseFactor());
            return x;
        }
    }
}
