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
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.ReplacementSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
    public static final String APP_VERSION_LABEL = "13.4.6 (7421)";
    public static final String DEVELOPER_NAME = "Serseg Mohamed Djihad";
    public static final String CONTACT_HANDLE = "@V_SH90";
    public static final String CONTACT_URL = "https://t.me/V_SH90";
    public static final String CHANNEL_HANDLE = "@SeerGram";
    public static final String CHANNEL_URL = "https://t.me/SeerGram";
    private static final int MAX_HISTORY_ITEMS = 200;
    private static final int MAX_REVISIONS_PER_MSG = 20;
    private static final int MAX_HISTORY_CHARS = 240_000;
    private static final int MAX_HISTORY_ITEMS_EXT = 600;
    private static final int MAX_REVISIONS_PER_MSG_EXT = 40;
    private static final int MAX_HISTORY_CHARS_EXT = 600_000;
    private static final long AUTO_UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L;
    public static final int REQ_UNLOCK_CHAT = 991020;

    // Ghost Mode (OFF by default to protect account & API ID)
    public static final String KEY_GHOST_MODE = "ghost_mode";
    public static final String KEY_HIDE_READ = "hide_read_receipts";
    public static final String KEY_HIDE_PLAYED_MEDIA = "hide_played_media";
    public static final String KEY_HIDE_STORY_VIEWS = "hide_story_views";
    public static final String KEY_HIDE_POST_VIEWS = "hide_post_views";
    public static final String KEY_HIDE_TYPING = "hide_typing";
    public static final String KEY_HIDE_ONLINE = "hide_online";
    public static final String KEY_HIDE_ONLINE_DOT = "hide_online_dot";
    public static final String KEY_SEND_SILENT_GHOST = "send_silent_ghost";
    public static final String KEY_SEND_SCHEDULED_GHOST = "send_scheduled_ghost";
    public static final String KEY_GHOST_HEADER_BADGE = "ghost_header_badge";
    public static final String KEY_GHOST_OVERRIDES = "ghost_overrides_set";

    // Profile info & design
    public static final String KEY_SHOW_ACCOUNT_INFO = "show_account_info";
    public static final String KEY_PROFILE_ID_FORMAT = "profile_id_format";
    public static final String KEY_SHOW_REG_DATE_DC = "show_reg_date_dc";
    public static final String KEY_SHOW_PHONE_COUNTRY = "show_phone_country";
    public static final String KEY_HIDE_GIFT_BUTTON = "hide_gift_button";
    public static final String KEY_HIDE_WALLET_BALANCE = "hide_wallet_balance";

    // Deleted & edited messages
    public static final String KEY_ANTI_DELETE = "anti_delete";
    public static final String KEY_DELETED_BADGE = "deleted_badge";
    public static final String KEY_DELETED_MARK_STYLE = "deleted_mark_style";
    public static final String KEY_DELETED_MARK_COLOR = "deleted_mark_color";
    public static final String KEY_SEMI_TRANSPARENT_DELETED = "semi_transparent_deleted";
    public static final String KEY_SAVE_MY_OWN_DELETED = "save_my_own_deleted";
    public static final String KEY_TRACK_EDITS = "track_edits";
    public static final String KEY_HIGHLIGHT_EDIT_DIFF = "highlight_edit_diff";
    public static final String KEY_COMPACT_EDIT_LABEL = "compact_edit_label";
    public static final String KEY_LIVE_TYPING = "live_typing";
    public static final String KEY_DONT_MARK_SECRET_VIEWED = "dont_mark_secret_viewed";
    public static final String KEY_SAVE_LAST_SEEN = "save_last_seen";
    public static final String KEY_SAVE_USER_INFO = "save_user_info";

    // Anonymity & Privacy overrides
    public static final String KEY_FORWARD_NO_QUOTE = "forward_no_quote";
    public static final String KEY_STRIP_EXIF = "strip_exif";
    public static final String KEY_HIDE_PHONE = "hide_phone";
    public static final String KEY_HIDE_SYSTEM_ACCOUNT = "hide_system_account";
    public static final String KEY_STREAMER_MODE = "streamer_mode";
    public static final String KEY_DISABLE_SENSITIVE_FILTER = "disable_sensitive_filter";
    public static final String KEY_DISABLE_UPLOAD_DRAFTS = "disable_upload_drafts";
    public static final String KEY_FORCE_CALL_RELAY = "force_call_relay";
    public static final String KEY_ALLOW_SCREENSHOTS = "allow_screenshots";
    public static final String KEY_BYPASS_NO_FORWARDS = "bypass_no_forwards";

    // Locked chats & privacy previews
    public static final String KEY_AUTO_RELOCK_CHATS = "auto_relock_chats";
    public static final String KEY_HIDE_LOCKED_PREVIEW = "hide_locked_preview";
    public static final String KEY_HIDE_LOCKED_NOTIF = "hide_locked_notif";

    // Restrictions bypass & Ads
    public static final String KEY_BLOCK_SPONSORED = "block_sponsored";
    public static final String KEY_HIDE_PROXY_SPONSOR = "hide_proxy_sponsor";
    public static final String KEY_HIDE_PREMIUM = "hide_premium";
    public static final String KEY_LOCAL_PREMIUM = "local_premium";
    public static final String KEY_LOCAL_CUSTOM_EMOJI = "local_custom_emoji";
    public static final String KEY_PROFILE_READ_SHARED = "profile_read_shared";
    public static final String KEY_SAVE_ANY_STORY = "save_any_story";
    public static final String KEY_UNLIMITED_FAV_STICKERS = "unlimited_fav_stickers";
    public static final String KEY_HIDE_STORIES = "hide_stories";

    // Chat tools, Messages, Input bar & clean links
    public static final String KEY_FILTERS_ENABLED = "filters_enabled";
    public static final String KEY_FILTERS_LIST = "filters_list";
    public static final String KEY_QUICK_TRANSLATE = "quick_translate";
    public static final String KEY_TRANSLATE_LANG = "translate_lang";
    public static final String KEY_ZALGO_FILTER = "zalgo_filter";
    public static final String KEY_CALCULATOR = "calculator_enabled";
    public static final String KEY_CLEAN_URLS = "clean_urls";
    public static final String KEY_CLEAN_URLS_PASTE = "clean_urls_paste";
    public static final String KEY_DISABLE_LINK_PREVIEWS = "disable_link_previews";
    public static final String KEY_DISABLE_NUMBER_ROUNDING = "disable_number_rounding";
    public static final String KEY_SHOW_SECONDS = "show_seconds";
    public static final String KEY_CLOCK_FORMAT = "clock_format";
    public static final String KEY_SHOW_MEDIA_SIZE = "show_media_size";
    public static final String KEY_CHAT_INPUT_TEXT_SIZE = "chat_input_text_size";
    public static final String KEY_CHAT_INPUT_MAX_LINES = "chat_input_max_lines";

    // Reactions, stickers & media
    public static final String KEY_USE_SYSTEM_EMOJI = "use_system_emoji";
    public static final String KEY_HIDE_TRENDING_STICKERS = "hide_trending_stickers";
    public static final String KEY_HIDE_MSG_REACTIONS = "hide_msg_reactions";
    public static final String KEY_DISABLE_VOLUME_PLAY_VIDEO = "disable_volume_play_video";
    public static final String KEY_CONFIRM_CALL = "confirm_call";
    public static final String KEY_CONFIRM_STICKER = "confirm_sticker";
    public static final String KEY_CONFIRM_GIF = "confirm_gif";

    // Interface, updates & system preferences
    public static final String KEY_AUTO_CHECK_UPDATES = "auto_check_updates";
    public static final String KEY_LAST_UPDATE_CHECK = "last_update_check";
    public static final String KEY_COMPACT_SETTINGS = "compact_settings";
    public static final String KEY_EXTERNAL_LINKS = "external_links";
    public static final String KEY_AUTO_LIMIT_HISTORY = "auto_limit_history";

    public static final String[] DELETED_MARK_STYLES = {"🗑 Deleted", "Deleted", "🗑", "×", "Hidden"};
    public static final String[] DELETED_MARK_STYLE_IDS = {"icon_text", "text", "icon", "cross", "hidden"};
    public static final String[] DELETED_MARK_COLOR_LABELS = {"Red", "Pink", "Purple", "Blue", "Cyan", "Orange", "Gray"};
    public static final int[] DELETED_MARK_COLORS = {
        0xFFEF5350, 0xFFEC407A, 0xFFAB47BC, 0xFF42A5F5, 0xFF26C6DA, 0xFFFFA726, 0xFF90A4AE
    };
    public static final String[] CLOCK_FORMAT_IDS = {"system", "24h", "12h"};
    public static final String[] CLOCK_FORMAT_LABELS = {"Use system setting", "24-hour (14:30)", "12-hour (2:30 PM)"};
    public static final String[] PROFILE_ID_FORMAT_IDS = {"bot_api", "raw"};
    public static final String[] PROFILE_ID_FORMAT_LABELS = {"Bot API ID", "Raw ID"};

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
        KEY_GHOST_MODE, KEY_HIDE_READ, KEY_HIDE_PLAYED_MEDIA, KEY_HIDE_STORY_VIEWS,
        KEY_HIDE_POST_VIEWS, KEY_HIDE_TYPING, KEY_HIDE_ONLINE, KEY_HIDE_ONLINE_DOT,
        KEY_SEND_SILENT_GHOST, KEY_SEND_SCHEDULED_GHOST, KEY_GHOST_HEADER_BADGE,
        KEY_SHOW_ACCOUNT_INFO, KEY_SHOW_REG_DATE_DC, KEY_SHOW_PHONE_COUNTRY,
        KEY_HIDE_GIFT_BUTTON, KEY_HIDE_WALLET_BALANCE,
        KEY_ANTI_DELETE, KEY_DELETED_BADGE, KEY_SEMI_TRANSPARENT_DELETED,
        KEY_SAVE_MY_OWN_DELETED, KEY_TRACK_EDITS, KEY_HIGHLIGHT_EDIT_DIFF,
        KEY_COMPACT_EDIT_LABEL, KEY_LIVE_TYPING, KEY_DONT_MARK_SECRET_VIEWED, KEY_SAVE_LAST_SEEN,
        KEY_SAVE_USER_INFO, KEY_FORWARD_NO_QUOTE, KEY_STRIP_EXIF, KEY_HIDE_PHONE,
        KEY_HIDE_SYSTEM_ACCOUNT, KEY_STREAMER_MODE, KEY_DISABLE_SENSITIVE_FILTER,
        KEY_DISABLE_UPLOAD_DRAFTS, KEY_FORCE_CALL_RELAY, KEY_ALLOW_SCREENSHOTS,
        KEY_BYPASS_NO_FORWARDS, KEY_AUTO_RELOCK_CHATS, KEY_HIDE_LOCKED_PREVIEW,
        KEY_HIDE_LOCKED_NOTIF, KEY_BLOCK_SPONSORED, KEY_HIDE_PROXY_SPONSOR,
        KEY_HIDE_PREMIUM, KEY_LOCAL_PREMIUM, KEY_LOCAL_CUSTOM_EMOJI, KEY_PROFILE_READ_SHARED, KEY_SAVE_ANY_STORY,
        KEY_UNLIMITED_FAV_STICKERS, KEY_HIDE_STORIES, KEY_FILTERS_ENABLED,
        KEY_QUICK_TRANSLATE, KEY_ZALGO_FILTER, KEY_CALCULATOR, KEY_CLEAN_URLS,
        KEY_CLEAN_URLS_PASTE, KEY_DISABLE_LINK_PREVIEWS, KEY_DISABLE_NUMBER_ROUNDING,
        KEY_SHOW_SECONDS, KEY_SHOW_MEDIA_SIZE, KEY_USE_SYSTEM_EMOJI,
        KEY_HIDE_TRENDING_STICKERS, KEY_HIDE_MSG_REACTIONS, KEY_DISABLE_VOLUME_PLAY_VIDEO,
        KEY_CONFIRM_CALL, KEY_CONFIRM_STICKER, KEY_CONFIRM_GIF,
        KEY_AUTO_CHECK_UPDATES, KEY_COMPACT_SETTINGS, KEY_EXTERNAL_LINKS,
        KEY_AUTO_LIMIT_HISTORY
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
    private static final String KEY_DELETED_SNIPPETS = "deleted_msg_snippets_json";
    private static final String KEY_EDIT_HISTORY = "edit_history_json";
    private static final String KEY_LOCKED_CHATS = "locked_chats_set";
    private static final String KEY_LAST_SEEN_CACHE = "saved_last_seen_json";
    private static final String KEY_USER_INFO_LOG = "saved_user_info_json";
    private static final String LOCK_OVERLAY_TAG = "sergram_lock_overlay";
    private static final String INTRO_OVERLAY_TAG = "sergram_intro_overlay";
    private static final AtomicBoolean introShownOnce = new AtomicBoolean(false);
    private static final AtomicBoolean bypassGifOnce = new AtomicBoolean(false);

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
    public static boolean shouldHidePlayedMedia() { return (isGhostMode() && getBool(KEY_HIDE_PLAYED_MEDIA, true)) || shouldDontMarkSecretViewed(); }
    public static boolean shouldHideStoryViews() { return isGhostMode() && getBool(KEY_HIDE_STORY_VIEWS, true); }
    public static boolean shouldHidePostViews() { return isGhostMode() && getBool(KEY_HIDE_POST_VIEWS, false); }
    public static boolean shouldHideTyping() { return isGhostMode() && getBool(KEY_HIDE_TYPING, false); }
    public static boolean shouldHideOnline() { return isGhostMode() && getBool(KEY_HIDE_ONLINE, false); }
    public static boolean shouldHideOnlineDot() { return getBool(KEY_HIDE_ONLINE_DOT, false); }
    public static boolean shouldSendSilent() { return isGhostMode() && getBool(KEY_SEND_SILENT_GHOST, false); }
    public static boolean shouldSendScheduledGhost() { return isGhostMode() && getBool(KEY_SEND_SCHEDULED_GHOST, false); }
    public static boolean shouldShowGhostHeaderBadge() { return getBool(KEY_GHOST_HEADER_BADGE, true); }

    public static boolean shouldShowAccountInfo() { return getBool(KEY_SHOW_ACCOUNT_INFO, true); }
    public static String getProfileIdFormat() { return getString(KEY_PROFILE_ID_FORMAT, "bot_api"); }
    public static boolean shouldShowRegDateDc() { return getBool(KEY_SHOW_REG_DATE_DC, true); }
    public static boolean shouldShowPhoneCountry() { return getBool(KEY_SHOW_PHONE_COUNTRY, true); }
    public static boolean shouldHideGiftButton() { return getBool(KEY_HIDE_GIFT_BUTTON, false) || shouldHidePremium(); }
    public static boolean shouldHideWalletBalance() { return getBool(KEY_HIDE_WALLET_BALANCE, false) || shouldHidePremium(); }

    public static boolean shouldKeepDeleted() { return getBool(KEY_ANTI_DELETE, false); }
    public static boolean shouldShowDeletedBadge() { return shouldKeepDeleted() && getBool(KEY_DELETED_BADGE, false); }
    public static String getDeletedMarkStyle() { return getString(KEY_DELETED_MARK_STYLE, "icon_text"); }
    public static int getDeletedMarkColorIndex() {
        try {
            int idx = prefs().getInt(KEY_DELETED_MARK_COLOR, 0);
            return (idx >= 0 && idx < DELETED_MARK_COLORS.length) ? idx : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }
    public static void setDeletedMarkColorIndex(int idx) {
        try {
            prefs().edit().putInt(KEY_DELETED_MARK_COLOR, idx).apply();
        } catch (Throwable ignored) {
        }
    }
    public static boolean shouldSemiTransparentDeleted() { return shouldKeepDeleted() && getBool(KEY_SEMI_TRANSPARENT_DELETED, false); }
    public static boolean shouldSaveMyOwnDeleted() { return getBool(KEY_SAVE_MY_OWN_DELETED, true); }
    public static boolean shouldTrackEdits() { return getBool(KEY_TRACK_EDITS, false); }
    public static boolean shouldHighlightEditDiff() { return getBool(KEY_HIGHLIGHT_EDIT_DIFF, true); }
    public static boolean shouldCompactEditLabel() { return getBool(KEY_COMPACT_EDIT_LABEL, false); }
    public static boolean isLiveTypingEnabled() { return getBool(KEY_LIVE_TYPING, false); }
    public static boolean shouldDontMarkSecretViewed() { return getBool(KEY_DONT_MARK_SECRET_VIEWED, false); }
    public static boolean shouldSaveLastSeen() { return getBool(KEY_SAVE_LAST_SEEN, false); }
    public static boolean shouldSaveUserInfo() { return getBool(KEY_SAVE_USER_INFO, false); }

    public static boolean shouldForwardNoQuote() { return getBool(KEY_FORWARD_NO_QUOTE, false); }
    public static boolean shouldStripExif() { return getBool(KEY_STRIP_EXIF, true); }
    public static boolean isStreamerMode() { return getBool(KEY_STREAMER_MODE, false); }
    public static boolean shouldHidePhone() { return getBool(KEY_HIDE_PHONE, false) || isStreamerMode(); }
    public static boolean shouldHideSystemAccount() { return getBool(KEY_HIDE_SYSTEM_ACCOUNT, false); }
    public static boolean shouldDisableSensitiveFilter() { return getBool(KEY_DISABLE_SENSITIVE_FILTER, false); }
    public static boolean shouldDisableUploadDrafts() { return getBool(KEY_DISABLE_UPLOAD_DRAFTS, false); }
    public static boolean shouldForceCallRelay() { return getBool(KEY_FORCE_CALL_RELAY, false); }
    public static boolean isAllowScreenshots() { return !isStreamerMode() && getBool(KEY_ALLOW_SCREENSHOTS, false); }
    public static boolean shouldBypassNoForwards() { return getBool(KEY_BYPASS_NO_FORWARDS, false); }
    public static boolean shouldAutoRelockChats() { return getBool(KEY_AUTO_RELOCK_CHATS, true); }
    public static boolean shouldHideLockedPreview() { return getBool(KEY_HIDE_LOCKED_PREVIEW, true); }
    public static boolean shouldHideLockedNotif() { return getBool(KEY_HIDE_LOCKED_NOTIF, true) || isStreamerMode(); }

    public static boolean shouldBlockAds() { return getBool(KEY_BLOCK_SPONSORED, false); }
    public static boolean shouldHideProxySponsor() { return getBool(KEY_HIDE_PROXY_SPONSOR, false); }
    public static boolean shouldHidePremium() { return getBool(KEY_HIDE_PREMIUM, false); }
    public static boolean shouldLocalPremium() { return getBool(KEY_LOCAL_PREMIUM, false) && !shouldHidePremium(); }
    public static boolean shouldLocalCustomEmoji() { return getBool(KEY_LOCAL_CUSTOM_EMOJI, true); }
    public static boolean shouldReadSharedProfileStyles() { return getBool(KEY_PROFILE_READ_SHARED, true); }
    public static boolean shouldSaveAnyStory() { return getBool(KEY_SAVE_ANY_STORY, false); }
    public static boolean shouldUnlimitedFavStickers() { return getBool(KEY_UNLIMITED_FAV_STICKERS, false); }
    public static boolean shouldHideStories() { return getBool(KEY_HIDE_STORIES, false); }

    public static boolean areFiltersEnabled() { return getBool(KEY_FILTERS_ENABLED, true); }
    public static boolean isQuickTranslateEnabled() { return getBool(KEY_QUICK_TRANSLATE, true); }
    public static String getTranslateLang() { return getString(KEY_TRANSLATE_LANG, "ar"); }
    public static boolean isZalgoEnabled() { return getBool(KEY_ZALGO_FILTER, true); }
    public static boolean isCalculatorEnabled() { return getBool(KEY_CALCULATOR, true); }
    public static boolean shouldCleanUrls() { return getBool(KEY_CLEAN_URLS, true); }
    public static boolean shouldCleanUrlsOnSend() { return getBool(KEY_CLEAN_URLS_PASTE, true); }
    public static boolean shouldDisableLinkPreviews() { return getBool(KEY_DISABLE_LINK_PREVIEWS, false); }
    public static boolean shouldDisableNumberRounding() { return getBool(KEY_DISABLE_NUMBER_ROUNDING, false); }
    public static boolean shouldShowSeconds() { return getBool(KEY_SHOW_SECONDS, true); }
    public static String getClockFormat() { return getString(KEY_CLOCK_FORMAT, "system"); }
    public static boolean shouldShowMediaSize() { return getBool(KEY_SHOW_MEDIA_SIZE, true); }
    public static int getChatInputTextSize() {
        try {
            int v = prefs().getInt(KEY_CHAT_INPUT_TEXT_SIZE, 18);
            return Math.max(14, Math.min(26, v));
        } catch (Throwable ignored) {
            return 18;
        }
    }
    public static void setChatInputTextSize(int v) {
        try { prefs().edit().putInt(KEY_CHAT_INPUT_TEXT_SIZE, Math.max(14, Math.min(26, v))).apply(); } catch (Throwable ignored) {}
    }
    public static int getChatInputMaxLines() {
        try {
            int v = prefs().getInt(KEY_CHAT_INPUT_MAX_LINES, 6);
            return Math.max(3, Math.min(12, v));
        } catch (Throwable ignored) {
            return 6;
        }
    }
    public static void setChatInputMaxLines(int v) {
        try { prefs().edit().putInt(KEY_CHAT_INPUT_MAX_LINES, Math.max(3, Math.min(12, v))).apply(); } catch (Throwable ignored) {}
    }

    public static boolean shouldUseSystemEmoji() { return getBool(KEY_USE_SYSTEM_EMOJI, false); }
    public static boolean shouldHideTrendingStickers() { return getBool(KEY_HIDE_TRENDING_STICKERS, false); }
    public static boolean shouldHideMsgReactions() { return getBool(KEY_HIDE_MSG_REACTIONS, false); }
    public static boolean shouldDisableVolumePlayVideo() { return getBool(KEY_DISABLE_VOLUME_PLAY_VIDEO, false); }
    public static boolean shouldConfirmCall() { return getBool(KEY_CONFIRM_CALL, false); }
    public static boolean shouldConfirmSticker() { return getBool(KEY_CONFIRM_STICKER, false); }
    public static boolean shouldConfirmGif() { return getBool(KEY_CONFIRM_GIF, false); }
    public static boolean shouldOpenLinksExternally() { return getBool(KEY_EXTERNAL_LINKS, false); }
    public static boolean shouldAutoLimitHistory() { return getBool(KEY_AUTO_LIMIT_HISTORY, true); }
    public static boolean shouldAutoCheckUpdates() { return getBool(KEY_AUTO_CHECK_UPDATES, true); }

    // Per-chat Ghost Mode overrides (chats excluded from Ghost Mode read/typing hiding)
    public static Set<String> getGhostOverrideIds() {
        try {
            Set<String> s = prefs().getStringSet(KEY_GHOST_OVERRIDES, Collections.emptySet());
            return s != null ? new HashSet<>(s) : new HashSet<>();
        } catch (Throwable ignored) {
            return new HashSet<>();
        }
    }

    public static boolean isChatGhostOverridden(long dialogId) {
        return getGhostOverrideIds().contains(String.valueOf(dialogId));
    }

    public static boolean toggleChatGhostOverride(long dialogId) {
        Set<String> set = getGhostOverrideIds();
        String key = String.valueOf(dialogId);
        boolean added;
        if (set.contains(key)) {
            set.remove(key);
            added = false;
        } else {
            set.add(key);
            added = true;
        }
        prefs().edit().putStringSet(KEY_GHOST_OVERRIDES, set).apply();
        return added;
    }

    public static void clearGhostOverrides() {
        prefs().edit().remove(KEY_GHOST_OVERRIDES).apply();
    }

    public static SimpleDateFormat buildDateFormatter(boolean includeDate) {
        String cf = getClockFormat();
        boolean use12h = "12h".equals(cf);
        boolean sec = shouldShowSeconds();
        String timePart = use12h ? (sec ? "hh:mm:ss a" : "hh:mm a") : (sec ? "HH:mm:ss" : "HH:mm");
        return new SimpleDateFormat(includeDate ? ("dd MMM yyyy · " + timePart) : timePart, Locale.US);
    }

    public static String formatDateTime(long millis, boolean includeDate) {
        return buildDateFormatter(includeDate).format(new Date(millis));
    }

    public static String getDeletedMarkLabel() {
        String style = getDeletedMarkStyle();
        switch (style) {
            case "text": return "Deleted";
            case "icon": return "🗑";
            case "cross": return "×";
            case "hidden": return "Hidden";
            default: return "🗑 Deleted";
        }
    }

    public static int getDeletedMarkAccentColor() {
        return DELETED_MARK_COLORS[getDeletedMarkColorIndex()];
    }

    public static String getClockFormatLabel() {
        String cf = getClockFormat();
        for (int i = 0; i < CLOCK_FORMAT_IDS.length; i++) {
            if (CLOCK_FORMAT_IDS[i].equals(cf)) {
                return CLOCK_FORMAT_LABELS[i];
            }
        }
        return CLOCK_FORMAT_LABELS[0];
    }

    public static String getProfileIdFormatLabel() {
        return "raw".equals(getProfileIdFormat()) ? PROFILE_ID_FORMAT_LABELS[1] : PROFILE_ID_FORMAT_LABELS[0];
    }

    public static String getDeletedMarkStyleLabel() {
        String st = getDeletedMarkStyle();
        for (int i = 0; i < DELETED_MARK_STYLE_IDS.length; i++) {
            if (DELETED_MARK_STYLE_IDS[i].equals(st)) {
                return DELETED_MARK_STYLES[i];
            }
        }
        return DELETED_MARK_STYLES[0];
    }

    public static void showIntroOverlay(Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        if (!introShownOnce.compareAndSet(false, true)) {
            return;
        }
        try {
            ViewGroup decor = activity.getWindow() != null ? (ViewGroup) activity.getWindow().getDecorView() : null;
            if (decor == null || decor.findViewWithTag(INTRO_OVERLAY_TAG) != null) {
                return;
            }
            final FrameLayout overlay = new FrameLayout(activity);
            overlay.setTag(INTRO_OVERLAY_TAG);
            overlay.setBackgroundColor(0xFF000000);
            overlay.setClickable(true);
            overlay.setFocusable(true);
            overlay.setElevation(dpPx(activity, 32));

            // Ambient radial glow behind the logo
            final View outerRing = new View(activity);
            GradientDrawable ringBg = new GradientDrawable();
            ringBg.setShape(GradientDrawable.OVAL);
            ringBg.setColor(0x00000000);
            ringBg.setStroke(dpPx(activity, 2), 0x664FC3F7);
            outerRing.setBackground(ringBg);
            outerRing.setAlpha(0f);
            outerRing.setScaleX(0.5f);
            outerRing.setScaleY(0.5f);
            overlay.addView(outerRing, new FrameLayout.LayoutParams(dpPx(activity, 170), dpPx(activity, 170), Gravity.CENTER));

            final View innerGlow = new View(activity);
            GradientDrawable glowBg = new GradientDrawable();
            glowBg.setShape(GradientDrawable.OVAL);
            glowBg.setGradientType(GradientDrawable.RADIAL_GRADIENT);
            glowBg.setGradientRadius(dpPx(activity, 95));
            glowBg.setColors(new int[]{0x552481CC, 0x00000000});
            innerGlow.setBackground(glowBg);
            innerGlow.setAlpha(0f);
            innerGlow.setScaleX(0.4f);
            innerGlow.setScaleY(0.4f);
            overlay.addView(innerGlow, new FrameLayout.LayoutParams(dpPx(activity, 190), dpPx(activity, 190), Gravity.CENTER));

            LinearLayout center = new LinearLayout(activity);
            center.setOrientation(LinearLayout.VERTICAL);
            center.setGravity(Gravity.CENTER_HORIZONTAL);

            final ImageView logo = new ImageView(activity);
            int resId = activity.getResources().getIdentifier("sergram_splash_logo", "drawable", activity.getPackageName());
            if (resId == 0) {
                resId = activity.getResources().getIdentifier("tg_splash_320", "drawable", activity.getPackageName());
            }
            if (resId == 0) {
                resId = activity.getApplicationInfo().icon;
            }
            if (resId != 0) {
                logo.setImageResource(resId);
            }
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            logo.setAlpha(0f);
            logo.setScaleX(0.45f);
            logo.setScaleY(0.45f);
            logo.setRotation(-12f);
            center.addView(logo, new LinearLayout.LayoutParams(dpPx(activity, 118), dpPx(activity, 118)));

            final TextView title = new TextView(activity);
            title.setText("SerGram");
            title.setTextColor(0xFFFFFFFF);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 28f);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setGravity(Gravity.CENTER);
            title.setAlpha(0f);
            title.setTranslationY(dpPx(activity, 18));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = dpPx(activity, 18);
            center.addView(title, tlp);

            final TextView sub = new TextView(activity);
            sub.setText("Your Messaging. Your Rules.");
            sub.setTextColor(0xFF8FB8DA);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
            sub.setGravity(Gravity.CENTER);
            sub.setAlpha(0f);
            sub.setTranslationY(dpPx(activity, 14));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dpPx(activity, 6);
            center.addView(sub, slp);

            final View barTrack = new View(activity);
            GradientDrawable barBg = new GradientDrawable();
            barBg.setShape(GradientDrawable.RECTANGLE);
            barBg.setCornerRadius(dpPx(activity, 3));
            barBg.setColors(new int[]{0xFF2481CC, 0xFF64B5F6});
            barTrack.setBackground(barBg);
            barTrack.setScaleX(0.05f);
            barTrack.setAlpha(0f);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dpPx(activity, 96), dpPx(activity, 3));
            blp.topMargin = dpPx(activity, 20);
            center.addView(barTrack, blp);

            overlay.addView(center, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
            decor.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            final Runnable dismiss = new Runnable() {
                private boolean done = false;
                @Override
                public void run() {
                    if (done) return;
                    done = true;
                    overlay.animate()
                        .alpha(0f)
                        .scaleX(1.04f)
                        .scaleY(1.04f)
                        .setDuration(320)
                        .setInterpolator(new DecelerateInterpolator())
                        .withEndAction(() -> {
                            try {
                                ViewGroup parent = (ViewGroup) overlay.getParent();
                                if (parent != null) parent.removeView(overlay);
                            } catch (Throwable ignored) {}
                        })
                        .start();
                }
            };

            overlay.setOnClickListener(v -> dismiss.run());

            // Stage 1: logo springs in + glow expands
            logo.animate().alpha(1f).scaleX(1f).scaleY(1f).rotation(0f).setDuration(680).setInterpolator(new OvershootInterpolator(1.25f)).start();
            innerGlow.animate().alpha(1f).scaleX(1.2f).scaleY(1.2f).setDuration(800).setInterpolator(new DecelerateInterpolator()).start();
            outerRing.animate().alpha(0.75f).scaleX(1.18f).scaleY(1.18f).setDuration(750).setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> outerRing.animate().alpha(0f).scaleX(1.48f).scaleY(1.48f).setDuration(650).start())
                .start();

            // Stage 2: title + tagline + shimmer bar slide in
            title.animate().alpha(1f).translationY(0f).setStartDelay(240).setDuration(460).setInterpolator(new DecelerateInterpolator()).start();
            sub.animate().alpha(0.95f).translationY(0f).setStartDelay(360).setDuration(460).setInterpolator(new DecelerateInterpolator()).start();
            barTrack.animate().alpha(0.9f).scaleX(1f).setStartDelay(420).setDuration(860).setInterpolator(new DecelerateInterpolator()).start();

            // Stage 3: smooth fade out after 1.55s
            new Handler(Looper.getMainLooper()).postDelayed(dismiss, 1550);
        } catch (Throwable ignored) {
        }
    }

    public static boolean toggleGhostMode() {
        boolean next = !isGhostMode();
        setBool(KEY_GHOST_MODE, next);
        return next;
    }

    public static void updateGhostMenuItem(org.telegram.ui.ActionBar.ActionBarMenuItem item) {
        if (item == null) {
            return;
        }
        try {
            boolean on = isGhostMode();
            android.widget.ImageView iv = item.getIconView();
            if (iv != null) {
                iv.setAlpha(on ? 1.0f : 0.62f);
                if (on) {
                    iv.setColorFilter(0xFF4FC3F7, android.graphics.PorterDuff.Mode.SRC_IN);
                } else {
                    iv.clearColorFilter();
                }
            }
            item.setContentDescription(on ? "Ghost Mode ON (tap to disable)" : "Ghost Mode OFF (tap to enable)");
        } catch (Throwable ignored) {
        }
    }

    private static int maxHistoryItems() {
        return shouldAutoLimitHistory() ? MAX_HISTORY_ITEMS : MAX_HISTORY_ITEMS_EXT;
    }

    private static int maxRevisionsPerMsg() {
        return shouldAutoLimitHistory() ? MAX_REVISIONS_PER_MSG : MAX_REVISIONS_PER_MSG_EXT;
    }

    private static int maxHistoryChars() {
        return shouldAutoLimitHistory() ? MAX_HISTORY_CHARS : MAX_HISTORY_CHARS_EXT;
    }

    public static void grantCallBypass() { bypassCallOnce.set(true); }
    public static boolean consumeCallBypass() { return bypassCallOnce.getAndSet(false); }
    public static void grantStickerBypass() { bypassStickerOnce.set(true); }
    public static boolean consumeStickerBypass() { return bypassStickerOnce.getAndSet(false); }
    public static void grantGifBypass() { bypassGifOnce.set(true); }
    public static boolean consumeGifBypass() { return bypassGifOnce.getAndSet(false); }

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

    public static boolean isGifSendParams(TLRPC.Document document) {
        if (document != null && document.attributes != null) {
            for (int i = 0; i < document.attributes.size(); i++) {
                if (document.attributes.get(i) instanceof TLRPC.TL_documentAttributeAnimated) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean maybeConfirmSend(boolean isSticker, Runnable resendAction) {
        return maybeConfirmSend(isSticker, false, resendAction);
    }

    public static boolean maybeConfirmSend(boolean isSticker, boolean isGif, Runnable resendAction) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            return false;
        }
        Activity activity = getForegroundActivity();
        if (activity == null || activity.isFinishing()) {
            return false;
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
        if (isGif && shouldConfirmGif()) {
            if (consumeGifBypass()) {
                return false;
            }
            showConfirmDialog(
                activity,
                "Send GIF?",
                "Confirm before sending this GIF.",
                "Send",
                () -> {
                    grantGifBypass();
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
        if (isChatGhostOverridden(dialogId)) {
            return false;
        }
        if (manualReadAllowed.remove(dialogId)) {
            return false;
        }
        return shouldHideRead();
    }

    public static String getGhostOverrideCountLabel() {
        int n = getGhostOverrideIds().size();
        return n == 0 ? "None" : (n + " chat(s)");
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

    private static void saveDeletedSnippet(String snippetKey, String text) {
        if (TextUtils.isEmpty(snippetKey)) {
            return;
        }
        try {
            JSONObject root = new JSONObject(getString(KEY_DELETED_SNIPPETS, "{}"));
            JSONObject obj = root.optJSONObject(snippetKey);
            if (obj == null) {
                obj = new JSONObject();
            }
            if (!TextUtils.isEmpty(text)) {
                String trimmed = text.length() > 1500 ? text.substring(0, 1500) : text;
                obj.put("text", trimmed);
            }
            if (!obj.has("ts") || obj.optLong("ts", 0L) <= 0L) {
                obj.put("ts", System.currentTimeMillis());
            }
            root.put(snippetKey, obj);
            int maxItems = maxHistoryItems() * 2;
            while (root.length() > maxItems) {
                Iterator<String> it = root.keys();
                if (it.hasNext()) {
                    root.remove(it.next());
                } else {
                    break;
                }
            }
            setString(KEY_DELETED_SNIPPETS, root.toString());
        } catch (Throwable ignored) {
        }
    }

    private static JSONObject loadDeletedSnippets() {
        try {
            return new JSONObject(getString(KEY_DELETED_SNIPPETS, "{}"));
        } catch (Throwable ignored) {
            return new JSONObject();
        }
    }

    public static void markChannelMessageDeleted(long channelDialogId, int msgId) {
        markChannelMessageDeleted(channelDialogId, msgId, null);
    }

    public static void markChannelMessageDeleted(long channelDialogId, int msgId, String text) {
        if (!shouldKeepDeleted() || msgId <= 0 || channelDialogId == 0L) {
            return;
        }
        ensureDeletedLoaded();
        long normalized = channelDialogId > 0 ? -channelDialogId : channelDialogId;
        String key = normalized + ":" + msgId;
        boolean added = deletedChannelCache.add(key);
        if (added) {
            try {
                int cap = maxHistoryItems();
                List<String> list = new ArrayList<>(deletedChannelCache);
                if (list.size() > cap) {
                    list = list.subList(list.size() - cap, list.size());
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
        if (added || !TextUtils.isEmpty(text)) {
            saveDeletedSnippet("ch:" + key, text);
        }
    }

    public static void markPrivateMessageDeleted(int msgId) {
        markPrivateMessageDeleted(msgId, null);
    }

    public static void markPrivateMessageDeleted(int msgId, String text) {
        if (!shouldKeepDeleted() || msgId <= 0) {
            return;
        }
        ensureDeletedLoaded();
        boolean added = deletedPrivateCache.add(msgId);
        if (added) {
            try {
                int cap = maxHistoryItems();
                List<Integer> list = new ArrayList<>(deletedPrivateCache);
                if (list.size() > cap) {
                    list = list.subList(list.size() - cap, list.size());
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
        if (added || !TextUtils.isEmpty(text)) {
            saveDeletedSnippet("pm:" + msgId, text);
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
            String safeNew = newText != null ? newText : "";
            if (revisions.length() > 0) {
                JSONObject last = revisions.optJSONObject(revisions.length() - 1);
                if (last != null
                    && previousText.equals(last.optString("old"))
                    && safeNew.equals(last.optString("new"))) {
                    return;
                }
            }
            JSONObject entry = new JSONObject();
            entry.put("old", previousText);
            entry.put("new", safeNew);
            entry.put("ts", System.currentTimeMillis());
            revisions.put(entry);
            int maxRevs = maxRevisionsPerMsg();
            while (revisions.length() > maxRevs) {
                revisions.remove(0);
            }
            root.put(key, revisions);
            int maxItems = maxHistoryItems();
            while (root.length() > maxItems) {
                Iterator<String> it = root.keys();
                if (it.hasNext()) {
                    root.remove(it.next());
                } else {
                    break;
                }
            }
            String serialized = root.toString();
            int maxChars = maxHistoryChars();
            while (serialized.length() > maxChars && root.length() > 0) {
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
        JSONObject snippets = loadDeletedSnippets();
        for (String key : deletedChannelCache) {
            JSONObject snip = snippets.optJSONObject("ch:" + key);
            long ts = snip != null ? snip.optLong("ts", 0L) : 0L;
            String savedText = snip != null ? snip.optString("text", "") : "";
            String when = ts > 0L ? (" · " + fmt.format(new Date(ts))) : "";
            String body = !savedText.isEmpty() ? savedText : ("Message deleted in channel #" + key);
            out.add(new HistoryEntry(
                HistoryEntry.TYPE_DELETED_CHANNEL,
                key,
                ts,
                savedText,
                "",
                "Deleted (channel) · #" + key + when,
                body
            ));
        }
        for (Integer msgId : deletedPrivateCache) {
            String k = String.valueOf(msgId);
            JSONObject snip = snippets.optJSONObject("pm:" + k);
            long ts = snip != null ? snip.optLong("ts", 0L) : 0L;
            String savedText = snip != null ? snip.optString("text", "") : "";
            String when = ts > 0L ? (" · " + fmt.format(new Date(ts))) : "";
            String body = !savedText.isEmpty() ? savedText : ("Message #" + msgId + " deleted in private chat or basic group");
            out.add(new HistoryEntry(
                HistoryEntry.TYPE_DELETED_PRIVATE,
                k,
                ts,
                savedText,
                "",
                "Deleted (chat/group) · msg #" + msgId + when,
                body
            ));
        }
        Collections.sort(out, (a, b) -> Long.compare(b.timestamp, a.timestamp));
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
        setString(KEY_DELETED_SNIPPETS, "{}");
        setString(KEY_EDIT_HISTORY, "{}");
    }

    public static JSONArray getEditRevisions(long dialogId, int msgId) {
        if (msgId <= 0) {
            return new JSONArray();
        }
        try {
            JSONObject root = new JSONObject(getString(KEY_EDIT_HISTORY, "{}"));
            JSONArray arr = root.optJSONArray(dialogId + ":" + msgId);
            return arr != null ? arr : new JSONArray();
        } catch (Throwable ignored) {
            return new JSONArray();
        }
    }

    public static int getEditRevisionCount(long dialogId, int msgId) {
        return getEditRevisions(dialogId, msgId).length();
    }

    private static int dpPx(Context ctx, float dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }

    private static LinearLayout makeDarkDialogCard(Context ctx, String headerLabel, int accentColor) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = dpPx(ctx, 12);
        card.setPadding(pad, dpPx(ctx, 10), pad, dpPx(ctx, 10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1A222E);
        bg.setCornerRadius(dpPx(ctx, 12));
        bg.setStroke(dpPx(ctx, 1), (accentColor & 0x00FFFFFF) | 0x40000000);
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = dpPx(ctx, 8);
        card.setLayoutParams(lp);
        if (!TextUtils.isEmpty(headerLabel)) {
            TextView h = new TextView(ctx);
            h.setText(headerLabel);
            h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            h.setTypeface(null, Typeface.BOLD);
            h.setTextColor(accentColor);
            h.setPadding(0, 0, 0, dpPx(ctx, 6));
            card.addView(h);
        }
        return card;
    }

    private static void addCopyableText(LinearLayout parent, Context ctx, String label, String text, int textColor) {
        if (!TextUtils.isEmpty(label)) {
            TextView lbl = new TextView(ctx);
            lbl.setText(label);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            lbl.setTextColor(0xFF8FA0B5);
            lbl.setPadding(0, dpPx(ctx, 2), 0, dpPx(ctx, 2));
            parent.addView(lbl);
        }
        TextView body = new TextView(ctx);
        body.setText(TextUtils.isEmpty(text) ? "(empty)" : text);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        body.setTextColor(textColor);
        body.setTextDirection(View.TEXT_DIRECTION_ANY_RTL);
        body.setTextIsSelectable(true);
        body.setPadding(0, 0, 0, dpPx(ctx, 4));
        if (!TextUtils.isEmpty(text)) {
            body.setOnClickListener(v -> copyToClipboard(ctx, text));
        }
        parent.addView(body);
    }

    private static SpannableStringBuilder buildWordDiff(String oldText, String newText) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        String[] a = (oldText != null ? oldText : "").split("\\s+");
        String[] b = (newText != null ? newText : "").split("\\s+");
        int m = a.length, n = b.length;
        if (m * n > 4000) {
            out.append(newText != null ? newText : "");
            return out;
        }
        int[][] dp = new int[m + 1][n + 1];
        for (int i = m - 1; i >= 0; i--) {
            for (int j = n - 1; j >= 0; j--) {
                if (a[i].equals(b[j])) dp[i][j] = 1 + dp[i + 1][j + 1];
                else dp[i][j] = Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }
        int i = 0, j = 0;
        while (i < m && j < n) {
            if (a[i].equals(b[j])) {
                if (out.length() > 0) out.append(" ");
                out.append(a[i]);
                i++; j++;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                if (!a[i].isEmpty()) {
                    if (out.length() > 0) out.append(" ");
                    int start = out.length();
                    out.append(a[i]);
                    out.setSpan(new ForegroundColorSpan(0xFFEF9A9A), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new StrikethroughSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                i++;
            } else {
                if (!b[j].isEmpty()) {
                    if (out.length() > 0) out.append(" ");
                    int start = out.length();
                    out.append(b[j]);
                    out.setSpan(new ForegroundColorSpan(0xFFA5D6A7), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    out.setSpan(new UnderlineSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                j++;
            }
        }
        while (i < m) {
            if (!a[i].isEmpty()) {
                if (out.length() > 0) out.append(" ");
                int start = out.length();
                out.append(a[i]);
                out.setSpan(new ForegroundColorSpan(0xFFEF9A9A), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new StrikethroughSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            i++;
        }
        while (j < n) {
            if (!b[j].isEmpty()) {
                if (out.length() > 0) out.append(" ");
                int start = out.length();
                out.append(b[j]);
                out.setSpan(new ForegroundColorSpan(0xFFA5D6A7), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                out.setSpan(new UnderlineSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            j++;
        }
        return out;
    }

    public static void showMessageEditHistoryDialog(Activity activity, long dialogId, int msgId, String currentText, int editDateSec) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        try {
            JSONArray revisions = getEditRevisions(dialogId, msgId);
            SimpleDateFormat fmt = buildDateFormatter(true);

            ScrollView scroll = new ScrollView(activity);
            scroll.setBackgroundColor(0xFF101620);
            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            int outer = dpPx(activity, 14);
            root.setPadding(outer, outer, outer, dpPx(activity, 6));
            scroll.addView(root);

            if (revisions.length() == 0) {
                String infoText = editDateSec > 0
                    ? ("Edited on " + fmt.format(new Date(editDateSec * 1000L)) + ".\nPrevious versions were not saved yet. Enable \"Track edit history\" in SerGram Settings to keep all future edits.")
                    : "No saved edits found for this message yet.";
                LinearLayout infoCard = makeDarkDialogCard(activity, "Edit Info", 0xFF64B5F6);
                addCopyableText(infoCard, activity, null, infoText, 0xFFD4DEE8);
                root.addView(infoCard);
                if (!TextUtils.isEmpty(currentText)) {
                    LinearLayout curCard = makeDarkDialogCard(activity, "Current message", 0xFF81C784);
                    addCopyableText(curCard, activity, null, currentText, 0xFFFFFFFF);
                    root.addView(curCard);
                }
            } else {
                TextView hint = new TextView(activity);
                hint.setText("Tap any text block to copy it. Showing " + revisions.length() + " recorded edit(s).");
                hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
                hint.setTextColor(0xFF8FA0B5);
                hint.setPadding(0, 0, 0, dpPx(activity, 10));
                root.addView(hint);

                String firstOld = revisions.optJSONObject(0) != null ? revisions.optJSONObject(0).optString("old", "") : "";
                LinearLayout origCard = makeDarkDialogCard(activity, "Original message (before edits)", 0xFFFFB74D);
                addCopyableText(origCard, activity, null, firstOld, 0xFFFFF3E0);
                root.addView(origCard);

                for (int i = 0; i < revisions.length(); i++) {
                    JSONObject item = revisions.optJSONObject(i);
                    if (item == null) {
                        continue;
                    }
                    String oldT = item.optString("old", "");
                    String newT = item.optString("new", "");
                    long ts = item.optLong("ts", 0L);
                    String when = ts > 0L ? fmt.format(new Date(ts)) : "Unknown time";
                    LinearLayout card = makeDarkDialogCard(activity, "Edit #" + (i + 1) + " · " + when, 0xFF64B5F6);
                    if (shouldHighlightEditDiff()) {
                        TextView diffLabel = new TextView(activity);
                        diffLabel.setText("Changes (added underlined · removed struck):");
                        diffLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                        diffLabel.setTextColor(0xFF8FA0B5);
                        card.addView(diffLabel);
                        TextView diffView = new TextView(activity);
                        diffView.setText(buildWordDiff(oldT, newT));
                        diffView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                        diffView.setTextColor(0xFFE6EDF5);
                        diffView.setTextDirection(View.TEXT_DIRECTION_ANY_RTL);
                        diffView.setPadding(0, dpPx(activity, 3), 0, dpPx(activity, 4));
                        diffView.setOnClickListener(v -> copyToClipboard(activity, newT));
                        card.addView(diffView);
                    } else {
                        addCopyableText(card, activity, "Before:", oldT, 0xFFEF9A9A);
                        addCopyableText(card, activity, "After:", newT, 0xFFA5D6A7);
                    }
                    root.addView(card);
                }

                if (!TextUtils.isEmpty(currentText)) {
                    LinearLayout curCard = makeDarkDialogCard(activity, "Current version", 0xFF4FC3F7);
                    addCopyableText(curCard, activity, null, currentText, 0xFFFFFFFF);
                    root.addView(curCard);
                }
            }

            final String copyTarget = !TextUtils.isEmpty(currentText)
                ? currentText
                : (revisions.length() > 0 && revisions.optJSONObject(0) != null ? revisions.optJSONObject(0).optString("old", "") : "");

            AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(revisions.length() > 0 ? ("Edit History (" + revisions.length() + ")") : "Edited Message")
                .setView(scroll)
                .setPositiveButton("Close", null);
            if (!TextUtils.isEmpty(copyTarget)) {
                builder.setNeutralButton("Copy current", (d, w) -> copyToClipboard(activity, copyTarget));
            }
            if (revisions.length() > 0) {
                final String origText = revisions.optJSONObject(0) != null ? revisions.optJSONObject(0).optString("old", "") : "";
                if (!TextUtils.isEmpty(origText)) {
                    builder.setNegativeButton("Copy original", (d, w) -> copyToClipboard(activity, origText));
                }
            }
            builder.show();
        } catch (Throwable ignored) {
        }
    }

    public static void showDeletedMessageDialog(Activity activity, String text, boolean isChannel, long dialogId, int msgId) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        try {
            long normalized = dialogId > 0 ? -dialogId : dialogId;
            String snippetKey = isChannel ? ("ch:" + normalized + ":" + msgId) : ("pm:" + msgId);
            JSONObject snip = loadDeletedSnippets().optJSONObject(snippetKey);
            String savedText = snip != null ? snip.optString("text", "") : "";
            long delTs = snip != null ? snip.optLong("ts", 0L) : 0L;
            String finalText = !TextUtils.isEmpty(text) ? text : savedText;

            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(0xFF101620);
            int pad = dpPx(activity, 14);
            root.setPadding(pad, pad, pad, dpPx(activity, 6));

            LinearLayout card = makeDarkDialogCard(activity, "DEL · Preserved locally", 0xFFEF5350);
            String scope = isChannel ? "Channel / Supergroup" : "Private chat / Basic group";
            addCopyableText(card, activity, "Source:", scope + " · Message #" + msgId, 0xFFCFD8DC);
            if (delTs > 0L) {
                SimpleDateFormat fmt = buildDateFormatter(true);
                addCopyableText(card, activity, "Deleted at:", fmt.format(new Date(delTs)), 0xFFEF9A9A);
            }
            if (!TextUtils.isEmpty(finalText)) {
                addCopyableText(card, activity, "Message content:", finalText, 0xFFFFFFFF);
            }
            root.addView(card);

            AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle("Deleted Message")
                .setView(root)
                .setPositiveButton("Close", null);
            if (!TextUtils.isEmpty(finalText)) {
                b.setNeutralButton("Copy text", (d, w) -> copyToClipboard(activity, finalText));
            }
            b.show();
        } catch (Throwable ignored) {
        }
    }

    public static String describeMessageMedia(TLRPC.Message msg) {
        if (msg == null || msg.media == null || msg.media instanceof TLRPC.TL_messageMediaEmpty) {
            return "Text message";
        }
        TLRPC.MessageMedia m = msg.media;
        if (m instanceof TLRPC.TL_messageMediaPhoto) {
            TLRPC.TL_messageMediaPhoto mp = (TLRPC.TL_messageMediaPhoto) m;
            if (mp.photo instanceof TLRPC.TL_photo && ((TLRPC.TL_photo) mp.photo).sizes != null) {
                int bestW = 0, bestH = 0, bestSize = 0;
                for (TLRPC.PhotoSize ps : ((TLRPC.TL_photo) mp.photo).sizes) {
                    if (ps != null && ps.w * ps.h > bestW * bestH) {
                        bestW = ps.w;
                        bestH = ps.h;
                        bestSize = ps.size;
                    }
                }
                if (bestW > 0 && bestH > 0) {
                    String extra = bestSize > 0 ? (" · " + formatFileSize(bestSize)) : "";
                    return "Photo (" + bestW + "×" + bestH + extra + ")";
                }
            }
            return "Photo";
        }
        if (m instanceof TLRPC.TL_messageMediaDocument) {
            TLRPC.TL_messageMediaDocument md = (TLRPC.TL_messageMediaDocument) m;
            if (md.document instanceof TLRPC.TL_document) {
                TLRPC.TL_document doc = (TLRPC.TL_document) md.document;
                String label = "File";
                String fileName = "";
                int duration = 0;
                int w = 0, h = 0;
                if (doc.attributes != null) {
                    for (TLRPC.DocumentAttribute a : doc.attributes) {
                        if (a instanceof TLRPC.TL_documentAttributeFilename) {
                            fileName = ((TLRPC.TL_documentAttributeFilename) a).file_name;
                        } else if (a instanceof TLRPC.TL_documentAttributeVideo) {
                            TLRPC.TL_documentAttributeVideo v = (TLRPC.TL_documentAttributeVideo) a;
                            label = v.round_message ? "Video note" : "Video";
                            duration = (int) Math.round(v.duration);
                            w = v.w;
                            h = v.h;
                        } else if (a instanceof TLRPC.TL_documentAttributeAudio) {
                            TLRPC.TL_documentAttributeAudio au = (TLRPC.TL_documentAttributeAudio) a;
                            label = au.voice ? "Voice message" : "Audio";
                            duration = (int) Math.round(au.duration);
                        } else if (a instanceof TLRPC.TL_documentAttributeSticker) {
                            label = "Sticker";
                        } else if (a instanceof TLRPC.TL_documentAttributeAnimated) {
                            label = "GIF / Animation";
                        }
                    }
                }
                StringBuilder sb = new StringBuilder(label);
                if (!TextUtils.isEmpty(fileName)) {
                    sb.append(" · ").append(fileName);
                }
                if (w > 0 && h > 0) {
                    sb.append(" · ").append(w).append("×").append(h);
                }
                if (duration > 0) {
                    sb.append(" · ").append(duration / 60).append(String.format(Locale.US, ":%02d", duration % 60));
                }
                if (doc.size > 0) {
                    sb.append(" · ").append(formatFileSize(doc.size));
                }
                return sb.toString();
            }
            return "Document";
        }
        if (m instanceof TLRPC.TL_messageMediaGeo || m instanceof TLRPC.TL_messageMediaGeoLive || m instanceof TLRPC.TL_messageMediaVenue) {
            return "Location";
        }
        if (m instanceof TLRPC.TL_messageMediaContact) {
            return "Contact";
        }
        if (m instanceof TLRPC.TL_messageMediaPoll) {
            return "Poll";
        }
        if (m instanceof TLRPC.TL_messageMediaWebPage) {
            return "Web link preview";
        }
        if (m instanceof TLRPC.TL_messageMediaDice) {
            return "Animated emoji / Dice";
        }
        return "Media attachment";
    }

    private static String formatFileSize(long bytes) {
        if (bytes < 1024L) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024L) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0));
    }

    public static String buildMessageLink(long dialogId, int msgId, boolean isChannel, String publicUsername) {
        if (msgId <= 0) {
            return "";
        }
        if (!TextUtils.isEmpty(publicUsername)) {
            return "https://t.me/" + publicUsername.trim().replace("@", "") + "/" + msgId;
        }
        if (isChannel && dialogId < 0L) {
            return "https://t.me/c/" + Math.abs(dialogId) + "/" + msgId;
        }
        return "";
    }

    public static void showMessageDetailsDialog(
        Activity activity,
        long dialogId,
        int msgId,
        long senderId,
        String senderName,
        TLRPC.Message msg,
        boolean isChannel,
        String publicUsername
    ) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        try {
            SimpleDateFormat fmt = buildDateFormatter(true);
            int sendSec = msg != null ? msg.date : 0;
            int editSec = msg != null ? msg.edit_date : 0;
            String media = shouldShowMediaSize() ? describeMessageMedia(msg) : (msg != null && msg.media != null ? "Media attachment" : "Text");
            String link = buildMessageLink(dialogId, msgId, isChannel, publicUsername);
            boolean deleted = isMessageDeleted(dialogId, msgId, isChannel);
            int edits = getEditRevisionCount(dialogId, msgId);

            ScrollView scroll = new ScrollView(activity);
            scroll.setBackgroundColor(0xFF101620);
            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            int pad = dpPx(activity, 14);
            root.setPadding(pad, pad, pad, dpPx(activity, 6));
            scroll.addView(root);

            LinearLayout idsCard = makeDarkDialogCard(activity, "Identifiers", 0xFF64B5F6);
            addCopyableText(idsCard, activity, "Message ID:", String.valueOf(msgId), 0xFFFFFFFF);
            addCopyableText(idsCard, activity, "Chat ID:", String.valueOf(dialogId), 0xFFD4DEE8);
            if (senderId != 0L) {
                String senderText = !TextUtils.isEmpty(senderName)
                    ? (senderName + " (" + senderId + ")")
                    : String.valueOf(senderId);
                addCopyableText(idsCard, activity, "Sender:", senderText, 0xFFFFFFFF);
            }
            root.addView(idsCard);

            LinearLayout timeCard = makeDarkDialogCard(activity, "Timestamps & Media", 0xFF81C784);
            if (sendSec > 0) {
                addCopyableText(timeCard, activity, "Sent:", fmt.format(new Date(sendSec * 1000L)), 0xFFFFFFFF);
            }
            if (editSec > 0) {
                String eLabel = edits > 0 ? ("Edited (" + edits + " saved):") : "Last edited:";
                addCopyableText(timeCard, activity, eLabel, fmt.format(new Date(editSec * 1000L)), 0xFFFFCC80);
            }
            addCopyableText(timeCard, activity, "Type:", media, 0xFFD4DEE8);
            if (deleted) {
                addCopyableText(timeCard, activity, "Status:", "Deleted (preserved locally)", 0xFFEF5350);
            }
            root.addView(timeCard);

            if (!TextUtils.isEmpty(link)) {
                LinearLayout linkCard = makeDarkDialogCard(activity, "Direct Link", 0xFFFFB74D);
                addCopyableText(linkCard, activity, null, link, 0xFF4FC3F7);
                root.addView(linkCard);
            }

            StringBuilder all = new StringBuilder();
            all.append("Message ID: ").append(msgId).append("\nChat ID: ").append(dialogId);
            if (senderId != 0L) {
                all.append("\nSender ID: ").append(senderId);
                if (!TextUtils.isEmpty(senderName)) {
                    all.append(" (").append(senderName).append(")");
                }
            }
            if (sendSec > 0) {
                all.append("\nSent: ").append(fmt.format(new Date(sendSec * 1000L)));
            }
            if (editSec > 0) {
                all.append("\nEdited: ").append(fmt.format(new Date(editSec * 1000L)));
            }
            all.append("\nType: ").append(media);
            if (!TextUtils.isEmpty(link)) {
                all.append("\nLink: ").append(link);
            }

            AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle("Message Details")
                .setView(scroll)
                .setPositiveButton("Close", null)
                .setNegativeButton("Copy All", (d, w) -> copyToClipboard(activity, all.toString()));
            if (!TextUtils.isEmpty(link)) {
                b.setNeutralButton("Copy Link", (d, w) -> copyToClipboard(activity, link));
            } else {
                b.setNeutralButton("Copy ID", (d, w) -> copyToClipboard(activity, String.valueOf(msgId)));
            }
            b.show();
        } catch (Throwable ignored) {
        }
    }

    // ---- Ghost header indicator & Profile account info ----

    public static CharSequence decorateChatTitle(CharSequence title) {
        if (title == null || !isGhostMode() || !shouldShowGhostHeaderBadge()) {
            return title;
        }
        String raw = title.toString();
        if (raw.isEmpty() || raw.contains("👻")) {
            return title;
        }
        return raw + " 👻";
    }

    private static final long[] ID_MILESTONES = {
        1L, 1_000_000L, 10_000_000L, 50_000_000L, 100_000_000L,
        200_000_000L, 300_000_000L, 450_000_000L, 600_000_000L,
        800_000_000L, 1_000_000_000L, 1_400_000_000L, 1_800_000_000L,
        2_100_000_000L, 5_000_000_000L, 5_800_000_000L, 6_500_000_000L,
        7_200_000_000L, 8_000_000_000L
    };

    private static final long[] DATE_MILESTONES_MS = {
        1376438400000L, // 2013-08-14
        1383264000000L, // 2013-11-01
        1391212800000L, // 2014-02-01
        1406851200000L, // 2014-08-01
        1420070400000L, // 2015-01-01
        1454284800000L, // 2016-02-01
        1480550400000L, // 2016-12-01
        1509494400000L, // 2017-11-01
        1530403200000L, // 2018-07-01
        1554076800000L, // 2019-04-01
        1575158400000L, // 2019-12-01
        1598918400000L, // 2020-09-01
        1619827200000L, // 2021-05-01
        1635724800000L, // 2021-11-01
        1640995200000L, // 2022-01-01
        1672531200000L, // 2023-01-01
        1696118400000L, // 2023-10-01
        1719792000000L, // 2024-07-01
        1751328000000L  // 2025-07-01
    };

    public static String estimateAccountCreationDate(long userId) {
        if (userId <= 0L) {
            return "Unknown";
        }
        long estMs;
        if (userId <= ID_MILESTONES[0]) {
            estMs = DATE_MILESTONES_MS[0];
        } else if (userId >= ID_MILESTONES[ID_MILESTONES.length - 1]) {
            estMs = DATE_MILESTONES_MS[DATE_MILESTONES_MS.length - 1];
        } else {
            estMs = DATE_MILESTONES_MS[DATE_MILESTONES_MS.length - 1];
            for (int i = 0; i < ID_MILESTONES.length - 1; i++) {
                long loId = ID_MILESTONES[i];
                long hiId = ID_MILESTONES[i + 1];
                if (userId >= loId && userId <= hiId) {
                    double frac = (double) (userId - loId) / (double) (hiId - loId);
                    estMs = DATE_MILESTONES_MS[i] + (long) (frac * (DATE_MILESTONES_MS[i + 1] - DATE_MILESTONES_MS[i]));
                    break;
                }
            }
        }
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("dd MMMM yyyy", Locale.US);
            return fmt.format(new Date(estMs));
        } catch (Throwable ignored) {
            return "Unknown";
        }
    }

    public static String detectCountryFromPhone(String phone) {
        if (TextUtils.isEmpty(phone)) {
            return "";
        }
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return "";
        }
        // Longest prefix match (3 digits -> 2 digits -> 1 digit)
        if (digits.length() >= 3) {
            String p3 = digits.substring(0, 3);
            switch (p3) {
                case "212": return "🇲🇦 Morocco";
                case "213": return "🇩🇿 Algeria";
                case "216": return "🇹🇳 Tunisia";
                case "218": return "🇱🇾 Libya";
                case "220": return "🇬🇲 Gambia";
                case "221": return "🇸🇳 Senegal";
                case "222": return "🇲🇷 Mauritania";
                case "223": return "🇲🇱 Mali";
                case "224": return "🇬🇳 Guinea";
                case "225": return "🇨🇮 Côte d'Ivoire";
                case "226": return "🇧🇫 Burkina Faso";
                case "227": return "🇳🇪 Niger";
                case "228": return "🇹🇬 Togo";
                case "229": return "🇧🇯 Benin";
                case "230": return "🇲🇺 Mauritius";
                case "231": return "🇱🇷 Liberia";
                case "232": return "🇸🇱 Sierra Leone";
                case "233": return "🇬🇭 Ghana";
                case "234": return "🇳🇬 Nigeria";
                case "235": return "🇹🇩 Chad";
                case "236": return "🇨🇫 Central African Republic";
                case "237": return "🇨🇲 Cameroon";
                case "240": return "🇬🇶 Equatorial Guinea";
                case "241": return "🇬🇦 Gabon";
                case "242": return "🇨🇬 Congo";
                case "243": return "🇨🇩 DR Congo";
                case "244": return "🇦🇴 Angola";
                case "249": return "🇸🇩 Sudan";
                case "250": return "🇷🇼 Rwanda";
                case "251": return "🇪🇹 Ethiopia";
                case "252": return "🇸🇴 Somalia";
                case "253": return "🇩🇯 Djibouti";
                case "254": return "🇰🇪 Kenya";
                case "255": return "🇹🇿 Tanzania";
                case "256": return "🇺🇬 Uganda";
                case "260": return "🇿🇲 Zambia";
                case "263": return "🇿🇼 Zimbabwe";
                case "351": return "🇵🇹 Portugal";
                case "352": return "🇱🇺 Luxembourg";
                case "353": return "🇮🇪 Ireland";
                case "354": return "🇮🇸 Iceland";
                case "355": return "🇦🇱 Albania";
                case "356": return "🇲🇹 Malta";
                case "357": return "🇨🇾 Cyprus";
                case "358": return "🇫🇮 Finland";
                case "359": return "🇧🇬 Bulgaria";
                case "370": return "🇱🇹 Lithuania";
                case "371": return "🇱🇻 Latvia";
                case "372": return "🇪🇪 Estonia";
                case "373": return "🇲🇩 Moldova";
                case "374": return "🇦🇲 Armenia";
                case "375": return "🇧🇾 Belarus";
                case "380": return "🇺🇦 Ukraine";
                case "381": return "🇷🇸 Serbia";
                case "385": return "🇭🇷 Croatia";
                case "386": return "🇸🇮 Slovenia";
                case "387": return "🇧🇦 Bosnia";
                case "420": return "🇨🇿 Czechia";
                case "421": return "🇸🇰 Slovakia";
                case "591": return "🇧🇴 Bolivia";
                case "593": return "🇪🇨 Ecuador";
                case "595": return "🇵🇾 Paraguay";
                case "598": return "🇺🇾 Uruguay";
                case "852": return "🇭🇰 Hong Kong";
                case "855": return "🇰🇭 Cambodia";
                case "880": return "🇧🇩 Bangladesh";
                case "886": return "🇹🇼 Taiwan";
                case "888": return "🌐 Anonymous (Fragment)";
                case "961": return "🇱🇧 Lebanon";
                case "962": return "🇯🇴 Jordan";
                case "963": return "🇸🇾 Syria";
                case "964": return "🇮🇶 Iraq";
                case "965": return "🇰🇼 Kuwait";
                case "966": return "🇸🇦 Saudi Arabia";
                case "967": return "🇾🇪 Yemen";
                case "968": return "🇴🇲 Oman";
                case "970": return "🇵🇸 Palestine";
                case "971": return "🇦🇪 United Arab Emirates";
                case "972": return "🇮🇱 Israel";
                case "973": return "🇧🇭 Bahrain";
                case "974": return "🇶🇦 Qatar";
                case "977": return "🇳🇵 Nepal";
                case "992": return "🇹🇯 Tajikistan";
                case "994": return "🇦🇿 Azerbaijan";
                case "995": return "🇬🇪 Georgia";
                case "996": return "🇰🇬 Kyrgyzstan";
                case "998": return "🇺🇿 Uzbekistan";
                default: break;
            }
        }
        if (digits.length() >= 2) {
            String p2 = digits.substring(0, 2);
            switch (p2) {
                case "20": return "🇪🇬 Egypt";
                case "27": return "🇿🇦 South Africa";
                case "30": return "🇬🇷 Greece";
                case "31": return "🇳🇱 Netherlands";
                case "32": return "🇧🇪 Belgium";
                case "33": return "🇫🇷 France";
                case "34": return "🇪🇸 Spain";
                case "36": return "🇭🇺 Hungary";
                case "39": return "🇮🇹 Italy";
                case "40": return "🇷🇴 Romania";
                case "41": return "🇨🇭 Switzerland";
                case "43": return "🇦🇹 Austria";
                case "44": return "🇬🇧 United Kingdom";
                case "45": return "🇩🇰 Denmark";
                case "46": return "🇸🇪 Sweden";
                case "47": return "🇳🇴 Norway";
                case "48": return "🇵🇱 Poland";
                case "49": return "🇩🇪 Germany";
                case "51": return "🇵🇪 Peru";
                case "52": return "🇲🇽 Mexico";
                case "53": return "🇨🇺 Cuba";
                case "54": return "🇦🇷 Argentina";
                case "55": return "🇧🇷 Brazil";
                case "56": return "🇨🇱 Chile";
                case "57": return "🇨🇴 Colombia";
                case "58": return "🇻🇪 Venezuela";
                case "60": return "🇲🇾 Malaysia";
                case "61": return "🇦🇺 Australia";
                case "62": return "🇮🇩 Indonesia";
                case "63": return "🇵🇭 Philippines";
                case "64": return "🇳🇿 New Zealand";
                case "65": return "🇸🇬 Singapore";
                case "66": return "🇹🇭 Thailand";
                case "81": return "🇯🇵 Japan";
                case "82": return "🇰🇷 South Korea";
                case "84": return "🇻🇳 Vietnam";
                case "86": return "🇨🇳 China";
                case "90": return "🇹🇷 Turkey";
                case "91": return "🇮🇳 India";
                case "92": return "🇵🇰 Pakistan";
                case "93": return "🇦🇫 Afghanistan";
                case "94": return "🇱🇰 Sri Lanka";
                case "98": return "🇮🇷 Iran";
                default: break;
            }
        }
        String p1 = digits.substring(0, 1);
        if ("1".equals(p1)) {
            return "🇺🇸/🇨🇦 North America";
        }
        if ("7".equals(p1)) {
            return "🇷🇺/🇰🇿 Russia / Kazakhstan";
        }
        return "";
    }

    public static String estimateUserDc(long userId) {
        if (userId <= 0) return "";
        if (userId < 1_000_000_000L) return "DC2";
        if (userId < 2_500_000_000L) return "DC4";
        if (userId < 5_000_000_000L) return "DC5";
        return "DC1/2";
    }

    public static void recordUserProfileSnapshot(long userId, String fullName, String username, String phone, int lastSeenSec) {
        if (userId <= 0) return;
        try {
            if (shouldSaveLastSeen() && lastSeenSec > 0) {
                JSONObject ls = new JSONObject(getString(KEY_LAST_SEEN_CACHE, "{}"));
                String k = String.valueOf(userId);
                if (lastSeenSec > ls.optInt(k, 0)) {
                    ls.put(k, lastSeenSec);
                    if (ls.length() > 400) {
                        Iterator<String> it = ls.keys();
                        if (it.hasNext()) { it.next(); it.remove(); }
                    }
                    setString(KEY_LAST_SEEN_CACHE, ls.toString());
                }
            }
            if (shouldSaveUserInfo()) {
                JSONObject log = new JSONObject(getString(KEY_USER_INFO_LOG, "{}"));
                String k = String.valueOf(userId);
                JSONArray arr = log.optJSONArray(k);
                if (arr == null) arr = new JSONArray();
                String sig = (fullName != null ? fullName : "") + "|" + (username != null ? username : "") + "|" + (phone != null ? phone : "");
                JSONObject last = arr.length() > 0 ? arr.optJSONObject(arr.length() - 1) : null;
                if (last == null || !sig.equals(last.optString("sig", ""))) {
                    JSONObject entry = new JSONObject();
                    entry.put("sig", sig);
                    entry.put("name", fullName != null ? fullName : "");
                    entry.put("user", username != null ? username : "");
                    entry.put("phone", phone != null ? phone : "");
                    entry.put("ts", System.currentTimeMillis());
                    arr.put(entry);
                    while (arr.length() > 10) arr.remove(0);
                    log.put(k, arr);
                    setString(KEY_USER_INFO_LOG, log.toString());
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static String getSavedLastSeenLabel(long userId) {
        try {
            JSONObject ls = new JSONObject(getString(KEY_LAST_SEEN_CACHE, "{}"));
            int sec = ls.optInt(String.valueOf(userId), 0);
            if (sec > 0) return formatDateTime(sec * 1000L, true);
        } catch (Throwable ignored) {}
        return "";
    }

    public static JSONArray getSavedUserInfoHistory(long userId) {
        try {
            JSONObject log = new JSONObject(getString(KEY_USER_INFO_LOG, "{}"));
            JSONArray arr = log.optJSONArray(String.valueOf(userId));
            return arr != null ? arr : new JSONArray();
        } catch (Throwable ignored) {
            return new JSONArray();
        }
    }

    public static String formatProfileInfoTitle(long userId) {
        return "raw".equals(getProfileIdFormat()) ? ("Raw ID: " + userId) : ("ID: " + userId);
    }

    public static String formatProfileInfoSubtitle(long userId, String phone) {
        StringBuilder sb = new StringBuilder();
        if (shouldShowRegDateDc()) {
            sb.append("Created (Est.): ").append(estimateAccountCreationDate(userId));
            String dc = estimateUserDc(userId);
            if (!dc.isEmpty()) sb.append(" · ").append(dc);
        }
        if (shouldShowPhoneCountry()) {
            String country = detectCountryFromPhone(phone);
            if (!country.isEmpty()) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append(country);
            }
        }
        if (sb.length() == 0) {
            sb.append("Tap to inspect account info");
        }
        return sb.toString();
    }

    public static void showAccountInfoDialog(Activity activity, long userId, String phone) {
        if (activity == null || activity.isFinishing() || userId <= 0L) {
            return;
        }
        try {
            String date = estimateAccountCreationDate(userId);
            String dc = estimateUserDc(userId);
            String country = detectCountryFromPhone(phone);
            String countryDisplay = !country.isEmpty() ? country : "Not available (phone number hidden)";
            String lastSeen = getSavedLastSeenLabel(userId);
            JSONArray hist = getSavedUserInfoHistory(userId);

            ScrollView scroll = new ScrollView(activity);
            scroll.setBackgroundColor(0xFF101620);
            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            int pad = dpPx(activity, 14);
            root.setPadding(pad, pad, pad, dpPx(activity, 6));
            scroll.addView(root);

            LinearLayout idCard = makeDarkDialogCard(activity, "Account ID (" + getProfileIdFormatLabel() + ")", 0xFF64B5F6);
            addCopyableText(idCard, activity, null, String.valueOf(userId), 0xFFFFFFFF);
            root.addView(idCard);

            if (shouldShowRegDateDc()) {
                LinearLayout dateCard = makeDarkDialogCard(activity, "Created & Data Center (Est.)", 0xFF81C784);
                addCopyableText(dateCard, activity, null, date + (!dc.isEmpty() ? (" · " + dc) : ""), 0xFFFFFFFF);
                TextView note = new TextView(activity);
                note.setText("Estimated from account ID range. Tap any value to copy.");
                note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
                note.setTextColor(0xFF8FA0B5);
                dateCard.addView(note);
                root.addView(dateCard);
            }

            if (shouldShowPhoneCountry()) {
                LinearLayout countryCard = makeDarkDialogCard(activity, "Country", 0xFFFFB74D);
                addCopyableText(countryCard, activity, null, countryDisplay, !country.isEmpty() ? 0xFFFFFFFF : 0xFF9EABB8);
                root.addView(countryCard);
            }

            if (!TextUtils.isEmpty(lastSeen)) {
                LinearLayout lsCard = makeDarkDialogCard(activity, "Last Saved Seen", 0xFF4FC3F7);
                addCopyableText(lsCard, activity, null, lastSeen, 0xFFFFFFFF);
                root.addView(lsCard);
            }

            if (hist.length() > 0) {
                LinearLayout hCard = makeDarkDialogCard(activity, "Saved Profile Changes (" + hist.length() + ")", 0xFFCE93D8);
                for (int i = hist.length() - 1; i >= 0; i--) {
                    JSONObject o = hist.optJSONObject(i);
                    if (o == null) continue;
                    String line = o.optString("name", "")
                        + (!o.optString("user", "").isEmpty() ? (" · @" + o.optString("user")) : "")
                        + (!o.optString("phone", "").isEmpty() ? (" · +" + o.optString("phone")) : "");
                    addCopyableText(hCard, activity, formatDateTime(o.optLong("ts", 0L), true), line, 0xFFE6EDF5);
                }
                root.addView(hCard);
            }

            String summary = "ID: " + userId + "\nCreated (Est.): " + date
                + (!dc.isEmpty() ? (" (" + dc + ")") : "")
                + (!country.isEmpty() ? "\nCountry: " + country : "")
                + (!TextUtils.isEmpty(lastSeen) ? "\nLast seen: " + lastSeen : "");

            new AlertDialog.Builder(activity)
                .setTitle("Account Information")
                .setView(scroll)
                .setPositiveButton("Close", null)
                .setNeutralButton("Copy ID", (d, w) -> copyToClipboard(activity, String.valueOf(userId)))
                .setNegativeButton("Copy All", (d, w) -> copyToClipboard(activity, summary))
                .show();
        } catch (Throwable ignored) {
        }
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
        return shouldHidePhone() ? "Mobile hidden" : formattedPhone;
    }

    public static void resetAllSettings() {
        try {
            prefs().edit().clear().apply();
            deletedChannelCache.clear();
            deletedPrivateCache.clear();
            unlockedSessionChats.clear();
            deletedLoaded = false;
        } catch (Throwable ignored) {
        }
    }

    public static String getLastUpdateCheckLabel() {
        long ts = 0L;
        try {
            ts = prefs().getLong(KEY_LAST_UPDATE_CHECK, 0L);
        } catch (Throwable ignored) {
        }
        if (ts <= 0L) {
            return "Not checked yet";
        }
        try {
            SimpleDateFormat fmt = new SimpleDateFormat("MMM d · HH:mm:ss", Locale.US);
            return "Last checked: " + fmt.format(new Date(ts));
        } catch (Throwable ignored) {
            return "Checked recently";
        }
    }

    public static void markUpdateCheckedNow() {
        try {
            prefs().edit().putLong(KEY_LAST_UPDATE_CHECK, System.currentTimeMillis()).apply();
        } catch (Throwable ignored) {
        }
    }

    public static void openExternalUrl(Context context, String url) {
        if (context == null || TextUtils.isEmpty(url)) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable ignored) {
            Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show();
        }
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

    public static void maybeAutoCheckForUpdate(Activity activity) {
        if (activity == null || !shouldAutoCheckUpdates()) {
            return;
        }
        try {
            long last = prefs().getLong(KEY_LAST_UPDATE_CHECK, 0L);
            if (System.currentTimeMillis() - last < AUTO_UPDATE_INTERVAL_MS) {
                return;
            }
        } catch (Throwable ignored) {
            return;
        }
        checkForUpdate(activity, true);
    }

    public static void checkForUpdate(Activity activity) {
        checkForUpdate(activity, false);
    }

    public static void checkForUpdate(Activity activity, boolean silent) {
        if (activity == null) {
            return;
        }
        markUpdateCheckedNow();
        if (!silent) {
            Toast.makeText(activity, "Checking for updates...", Toast.LENGTH_SHORT).show();
        }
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
                    if (!silent) {
                        Toast.makeText(activity, "No newer release found right now", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }
                if (fTag.equalsIgnoreCase(fCurrent) || fTag.equalsIgnoreCase("v" + fCurrent)) {
                    if (!silent) {
                        Toast.makeText(activity, "SerGram is up to date (" + fTag + ")", Toast.LENGTH_SHORT).show();
                    }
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
        if (shouldCleanUrlsOnSend()) {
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

    public static CharSequence formatMessageText(long dialogId, int msgId, boolean isChannel, CharSequence raw) {
        if (raw == null || raw.length() == 0) {
            return raw;
        }
        CharSequence result = raw;
        String plain = raw.toString();
        String transformed = plain;
        if (isZalgoEnabled()) {
            transformed = cleanZalgo(transformed);
        }
        if (areFiltersEnabled()) {
            transformed = applyFilters(transformed);
        }
        if (!plain.equals(transformed)) {
            result = transformed;
        }
        if (shouldShowDeletedBadge() && isMessageDeleted(dialogId, msgId, isChannel)) {
            String cur = result.toString();
            String badgeText = getDeletedMarkLabel();
            if (!cur.startsWith(badgeText) && !cur.startsWith("🗑 Deleted") && !cur.startsWith("Deleted ") && !cur.startsWith("[Deleted]")) {
                SpannableStringBuilder ssb = new SpannableStringBuilder();
                ssb.append(badgeText);
                ssb.setSpan(new DeletedBadgeSpan(getDeletedMarkAccentColor()), 0, badgeText.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                ssb.append("  ");
                ssb.append(result);
                return ssb;
            }
        }
        return result;
    }

    private static final class DeletedBadgeSpan extends ReplacementSpan {
        private final int textColor;
        private final int bgColor;
        private final int borderColor;
        private final RectF rect = new RectF();

        DeletedBadgeSpan(int accentColor) {
            this.textColor = accentColor;
            this.bgColor = (accentColor & 0x00FFFFFF) | 0x33000000;
            this.borderColor = (accentColor & 0x00FFFFFF) | 0x88000000;
        }

        @Override
        public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
            float origSize = paint.getTextSize();
            Typeface origTf = paint.getTypeface();
            paint.setTextSize(origSize * 0.82f);
            paint.setTypeface(Typeface.create(origTf, Typeface.BOLD));
            float padX = origSize * 0.36f;
            int width = Math.round(paint.measureText(text, start, end) + padX * 2f + origSize * 0.14f);
            paint.setTextSize(origSize);
            paint.setTypeface(origTf);
            return width;
        }

        @Override
        public void draw(Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint paint) {
            float origSize = paint.getTextSize();
            int origColor = paint.getColor();
            Paint.Style origStyle = paint.getStyle();
            float origStroke = paint.getStrokeWidth();
            Typeface origTf = paint.getTypeface();

            float badgeSize = origSize * 0.82f;
            paint.setTextSize(badgeSize);
            paint.setTypeface(Typeface.create(origTf, Typeface.BOLD));
            Paint.FontMetrics fm = paint.getFontMetrics();
            float textWidth = paint.measureText(text, start, end);
            float padX = origSize * 0.36f;
            float padY = origSize * 0.12f;
            float centerY = y + (fm.ascent + fm.descent) * 0.5f;
            float halfH = (fm.descent - fm.ascent) * 0.5f + padY;
            float radius = halfH;

            rect.set(x, centerY - halfH, x + textWidth + padX * 2f, centerY + halfH);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(bgColor);
            canvas.drawRoundRect(rect, radius, radius, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, origSize * 0.055f));
            paint.setColor(borderColor);
            canvas.drawRoundRect(rect, radius, radius, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(textColor);
            canvas.drawText(text, start, end, x + padX, centerY - (fm.ascent + fm.descent) * 0.5f, paint);

            paint.setTextSize(origSize);
            paint.setColor(origColor);
            paint.setStyle(origStyle);
            paint.setStrokeWidth(origStroke);
            paint.setTypeface(origTf);
        }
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

    private static final java.util.regex.Pattern REBRAND_MASK_PATTERN = java.util.regex.Pattern.compile(
        "https?://[^\\s<\"')]+|t\\.me/[^\\s<\"')]+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+|@[A-Za-z0-9_]+|\\b[A-Za-z0-9_-]*telegram[A-Za-z0-9_-]*(?:\\.[A-Za-z0-9_-]+)+|\\b[A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+)*\\.telegram(?:\\.[A-Za-z0-9_-]+)+",
        java.util.regex.Pattern.CASE_INSENSITIVE
    );
    private static final java.util.regex.Pattern REBRAND_WORD_PATTERN = java.util.regex.Pattern.compile(
        "(?:(?<=\\\\n)|(?<![A-Za-z0-9]))[Tt][Ee][Ll][Ee][Gg][Rr][Aa][Mm](?![A-Za-z0-9])"
    );
    private static final java.util.regex.Pattern REBRAND_AR_RU_PATTERN = java.util.regex.Pattern.compile(
        "تيليجرام|تليجرام|تليغرام|تلغرام|Телеграм|ТЕЛЕГРАМ"
    );

    /**
     * Sanitizes localized UI strings (including Telegram cloud language packs returned by
     * LocaleController) so standalone brand references display as "SerGram" while keeping
     * URLs, @handles, email addresses, domains, and package names untouched.
     */
    public static String rebrandText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        boolean hasLatin = text.indexOf("Telegram") >= 0
            || text.indexOf("TELEGRAM") >= 0
            || text.indexOf("telegram") >= 0;
        boolean hasNonLatin = text.indexOf("تيليجرام") >= 0
            || text.indexOf("تليجرام") >= 0
            || text.indexOf("تليغرام") >= 0
            || text.indexOf("تلغرام") >= 0
            || text.indexOf("Телеграм") >= 0
            || text.indexOf("ТЕЛЕГРАМ") >= 0;
        if (!hasLatin && !hasNonLatin) {
            return text;
        }
        try {
            java.util.ArrayList<String> masks = new java.util.ArrayList<>();
            java.util.regex.Matcher mm = REBRAND_MASK_PATTERN.matcher(text);
            StringBuffer sb = new StringBuffer();
            while (mm.find()) {
                int idx = masks.size();
                masks.add(mm.group(0));
                mm.appendReplacement(sb, "\u0000SG" + idx + "\u0000");
            }
            mm.appendTail(sb);
            String out = sb.toString();
            if (hasLatin) {
                out = REBRAND_WORD_PATTERN.matcher(out).replaceAll("SerGram");
            }
            if (hasNonLatin) {
                out = REBRAND_AR_RU_PATTERN.matcher(out).replaceAll("SerGram");
            }
            for (int i = 0; i < masks.size(); i++) {
                out = out.replace("\u0000SG" + i + "\u0000", masks.get(i));
            }
            return out;
        } catch (Throwable ignored) {
            return text;
        }
    }
}

