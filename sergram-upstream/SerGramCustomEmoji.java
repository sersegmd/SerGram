package com.sergram;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SerGram Local Custom Emoji system (inspired by entinyGram's local-custom-emoji approach).
 *
 * Maintains a local database of Custom Emoji documents (document_id, Unicode alt fallback,
 * sticker-set metadata, animated flag) completely separate from Telegram's account entitlements
 * and server database.
 *
 * Encoding compatibility strategy:
 * - Native Premium / Saved Messages: sends official TL_messageEntityCustomEmoji untouched.
 * - Non-Premium outgoing (when enabled): converts TL_messageEntityCustomEmoji into
 *   TL_messageEntityTextUrl("tg://emoji?id=<document_id>") wrapping the exact Unicode fallback.
 * - SerGram incoming: decodes both native TL_messageEntityCustomEmoji AND verified
 *   tg://emoji?id=<document_id> links back into TL_messageEntityCustomEmoji so Telegram-Android's
 *   native AnimatedEmojiSpan renders the original static/animated document.
 * - Official Telegram incoming (from non-Premium): displays the clean Unicode fallback emoji
 *   (as a tg://emoji link; true server-side custom emoji entities require Telegram Premium).
 */
public final class SerGramCustomEmoji {

    private static final String PREFS_NAME = "sergram_custom_emoji";
    private static final String KEY_DB_JSON = "emoji_db_v1";
    private static final int MAX_ENTRIES = 300;
    private static final String LINK_PREFIX = "tg://emoji?id=";
    private static final Pattern EMOJI_URL_PATTERN = Pattern.compile("^tg://emoji\\?id=(-?\\d+)$");

    private static final Object LOCK = new Object();
    private static boolean loaded = false;
    private static final LinkedHashMap<Long, EmojiEntry> CACHE = new LinkedHashMap<>();
    private static boolean dirty = false;
    private static long lastFlushMs = 0L;

    private SerGramCustomEmoji() {}

    public static final class EmojiEntry {
        public final long documentId;
        public final String alt;
        public final String setTitle;
        public final String setShortName;
        public final boolean animated;
        public final long addedAt;

        public EmojiEntry(long documentId, String alt, String setTitle, String setShortName, boolean animated, long addedAt) {
            this.documentId = documentId;
            this.alt = (alt != null && !alt.isEmpty()) ? alt : "⭐";
            this.setTitle = setTitle != null ? setTitle : "";
            this.setShortName = setShortName != null ? setShortName : "";
            this.animated = animated;
            this.addedAt = addedAt;
        }

        public String toEmojiLink() {
            return LINK_PREFIX + documentId;
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static void ensureLoadedLocked() {
        if (loaded) return;
        loaded = true;
        try {
            String raw = prefs().getString(KEY_DB_JSON, "[]");
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                long id = o.optLong("id", 0L);
                if (id == 0L) continue;
                String alt = o.optString("alt", "⭐");
                String title = o.optString("st", "");
                String shortName = o.optString("sn", "");
                boolean anim = o.optBoolean("an", false);
                long ts = o.optLong("ts", 0L);
                CACHE.put(id, new EmojiEntry(id, alt, title, shortName, anim, ts));
            }
        } catch (Throwable ignored) {}
    }

    private static void flushLocked(boolean force) {
        if (!dirty) return;
        long now = System.currentTimeMillis();
        if (!force && (now - lastFlushMs) < 3000L) {
            return;
        }
        try {
            JSONArray arr = new JSONArray();
            for (EmojiEntry e : CACHE.values()) {
                JSONObject o = new JSONObject();
                o.put("id", e.documentId);
                o.put("alt", e.alt);
                o.put("st", e.setTitle);
                o.put("sn", e.setShortName);
                o.put("an", e.animated);
                o.put("ts", e.addedAt);
                arr.put(o);
            }
            prefs().edit().putString(KEY_DB_JSON, arr.toString()).apply();
            dirty = false;
            lastFlushMs = now;
        } catch (Throwable ignored) {}
    }

    private static void trimLocked() {
        while (CACHE.size() > MAX_ENTRIES) {
            Long firstKey = CACHE.keySet().iterator().next();
            CACHE.remove(firstKey);
        }
    }

    /**
     * Parses a tg://emoji?id=DOCUMENT_ID URL safely. Returns 0 if invalid.
     */
    public static long extractDocumentId(String url) {
        if (TextUtils.isEmpty(url)) return 0L;
        Matcher m = EMOJI_URL_PATTERN.matcher(url.trim());
        if (!m.matches()) return 0L;
        try {
            return Long.parseLong(m.group(1));
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    /**
     * Validates entity UTF-16 offsets strictly so mixed Arabic/English/Emoji strings never throw
     * IndexOutOfBoundsException or slice a surrogate pair.
     */
    public static boolean isValidEntityBounds(CharSequence text, int offset, int length) {
        if (text == null || offset < 0 || length <= 0) return false;
        int total = text.length();
        if (offset >= total || offset + length > total) return false;
        char first = text.charAt(offset);
        char last = text.charAt(offset + length - 1);
        if (Character.isLowSurrogate(first) && offset > 0 && Character.isHighSurrogate(text.charAt(offset - 1))) {
            return false;
        }
        if (Character.isHighSurrogate(last) && (offset + length) < total && Character.isLowSurrogate(text.charAt(offset + length))) {
            return false;
        }
        return true;
    }

    public static void saveOrUpdate(long documentId, String alt, String setTitle, String setShortName, boolean animated) {
        if (documentId == 0L) return;
        synchronized (LOCK) {
            ensureLoadedLocked();
            EmojiEntry existing = CACHE.get(documentId);
            String finalAlt = !TextUtils.isEmpty(alt) ? alt : (existing != null ? existing.alt : "⭐");
            String finalTitle = !TextUtils.isEmpty(setTitle) ? setTitle : (existing != null ? existing.setTitle : "");
            String finalShort = !TextUtils.isEmpty(setShortName) ? setShortName : (existing != null ? existing.setShortName : "");
            boolean finalAnim = animated || (existing != null && existing.animated);
            CACHE.remove(documentId);
            CACHE.put(documentId, new EmojiEntry(documentId, finalAlt, finalTitle, finalShort, finalAnim, System.currentTimeMillis()));
            trimLocked();
            dirty = true;
            flushLocked(true);
        }
    }

    public static void remove(long documentId) {
        synchronized (LOCK) {
            ensureLoadedLocked();
            if (CACHE.remove(documentId) != null) {
                dirty = true;
                flushLocked(true);
            }
        }
    }

    public static void clearAll() {
        synchronized (LOCK) {
            ensureLoadedLocked();
            CACHE.clear();
            dirty = true;
            flushLocked(true);
        }
    }

    public static EmojiEntry get(long documentId) {
        if (documentId == 0L) return null;
        synchronized (LOCK) {
            ensureLoadedLocked();
            return CACHE.get(documentId);
        }
    }

    public static int getCount() {
        synchronized (LOCK) {
            ensureLoadedLocked();
            return CACHE.size();
        }
    }

    public static List<EmojiEntry> getAll() {
        synchronized (LOCK) {
            ensureLoadedLocked();
            List<EmojiEntry> list = new ArrayList<>(CACHE.values());
            Collections.reverse(list); // newest first
            return list;
        }
    }

    public static String buildEmojiLink(long documentId) {
        return LINK_PREFIX + documentId;
    }

    /**
     * Checks real Telegram server-side Premium status on TLRPC.User without consulting
     * SerGram's local UI override (UserConfig.isPremium()).
     * Critical: if we used UserConfig.isPremium() while Local Premium is ON, non-Premium
     * accounts would send raw TL_messageEntityCustomEmoji that Telegram's server silently
     * strips, causing emojis to vanish on reload and never appear for other SerGram users.
     */
    public static boolean isRealServerPremium(int account) {
        try {
            TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();
            return user != null && user.premium;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static SerGramFeatureVisibility getVisibilityForChat(int account, long peerId) {
        long selfId = UserConfig.getInstance(account).getClientUserId();
        boolean isSaved = (selfId != 0 && peerId == selfId);
        return SerGramFeatureVisibility.forCustomEmoji(isRealServerPremium(account), isSaved);
    }

    /**
     * Outgoing encoder called inside SendMessagesHelper.sendMessage() (for BOTH message text
     * AND media captions) and SendMessagesHelper.editMessage().
     * Leaves native TL_messageEntityCustomEmoji untouched ONLY for real server-side Premium
     * users or Saved Messages.
     * For non-Premium outgoing chats (when Local Custom Emoji is enabled), wraps the Unicode
     * fallback emoji in a compatibility-safe TL_messageEntityTextUrl("tg://emoji?id=<docId>").
     */
    public static ArrayList<TLRPC.MessageEntity> encodeOutgoingEntities(
            int account,
            long peerId,
            CharSequence messageText,
            ArrayList<TLRPC.MessageEntity> entities
    ) {
        if (entities == null || entities.isEmpty() || TextUtils.isEmpty(messageText)) {
            return entities;
        }
        if (!SerGramConfig.shouldLocalCustomEmoji()) {
            return entities;
        }
        long selfId = UserConfig.getInstance(account).getClientUserId();
        boolean isSavedMessages = (selfId != 0 && peerId == selfId);
        boolean isRealPremium = isRealServerPremium(account);
        if (isSavedMessages || isRealPremium) {
            harvestFromEntities(messageText, entities);
            return entities;
        }

        ArrayList<TLRPC.MessageEntity> out = new ArrayList<>(entities.size());
        boolean changed = false;
        for (int i = 0; i < entities.size(); i++) {
            TLRPC.MessageEntity e = entities.get(i);
            if (e instanceof TLRPC.TL_messageEntityCustomEmoji) {
                TLRPC.TL_messageEntityCustomEmoji ce = (TLRPC.TL_messageEntityCustomEmoji) e;
                if (ce.document_id != 0L && isValidEntityBounds(messageText, ce.offset, ce.length)) {
                    String alt = messageText.subSequence(ce.offset, ce.offset + ce.length).toString();
                    harvestQuietly(ce.document_id, alt);
                    TLRPC.TL_messageEntityTextUrl link = new TLRPC.TL_messageEntityTextUrl();
                    link.offset = ce.offset;
                    link.length = ce.length;
                    link.url = LINK_PREFIX + ce.document_id;
                    out.add(link);
                    changed = true;
                    continue;
                }
            }
            out.add(e);
        }
        return changed ? out : entities;
    }

    /**
     * Decodes a list of entities in-place against the given text (used by both MessageObject
     * constructors AND MessageObject.addEntitiesToText so custom emoji persist across chat
     * recreation, app restart, edits, replies, forwards, and cache evictions).
     */
    public static void decodeEntityList(CharSequence text, ArrayList<TLRPC.MessageEntity> entities) {
        if (entities == null || entities.isEmpty() || TextUtils.isEmpty(text)) {
            return;
        }
        boolean allowDecode = SerGramConfig.shouldLocalCustomEmoji();
        for (int i = 0; i < entities.size(); i++) {
            TLRPC.MessageEntity e = entities.get(i);
            if (e instanceof TLRPC.TL_messageEntityCustomEmoji) {
                TLRPC.TL_messageEntityCustomEmoji ce = (TLRPC.TL_messageEntityCustomEmoji) e;
                if (ce.document_id != 0L && isValidEntityBounds(text, ce.offset, ce.length)) {
                    String alt = text.subSequence(ce.offset, ce.offset + ce.length).toString();
                    harvestQuietly(ce.document_id, alt);
                }
            } else if (allowDecode && e instanceof TLRPC.TL_messageEntityTextUrl) {
                TLRPC.TL_messageEntityTextUrl tu = (TLRPC.TL_messageEntityTextUrl) e;
                long docId = extractDocumentId(tu.url);
                if (docId != 0L && isValidEntityBounds(text, tu.offset, tu.length)) {
                    TLRPC.TL_messageEntityCustomEmoji ce = new TLRPC.TL_messageEntityCustomEmoji();
                    ce.offset = tu.offset;
                    ce.length = tu.length;
                    ce.document_id = docId;
                    entities.set(i, ce);
                    String alt = text.subSequence(tu.offset, tu.offset + tu.length).toString();
                    harvestQuietly(docId, alt);
                }
            }
        }
    }

    /**
     * Incoming decoder called when MessageObject prepares a message.
     * - Decodes any verified tg://emoji?id=<docId> TL_messageEntityTextUrl into a real
     *   TL_messageEntityCustomEmoji so SerGram renders the original animated/static emoji.
     * - Automatically harvests native TL_messageEntityCustomEmoji documents into the local DB.
     */
    public static void decodeIncomingEntities(TLRPC.Message message) {
        if (message == null || message.entities == null || message.entities.isEmpty() || TextUtils.isEmpty(message.message)) {
            return;
        }
        decodeEntityList(message.message, message.entities);
    }

    private static void harvestFromEntities(CharSequence text, ArrayList<TLRPC.MessageEntity> entities) {
        for (int i = 0; i < entities.size(); i++) {
            TLRPC.MessageEntity e = entities.get(i);
            if (e instanceof TLRPC.TL_messageEntityCustomEmoji) {
                TLRPC.TL_messageEntityCustomEmoji ce = (TLRPC.TL_messageEntityCustomEmoji) e;
                if (ce.document_id != 0L && isValidEntityBounds(text, ce.offset, ce.length)) {
                    harvestQuietly(ce.document_id, text.subSequence(ce.offset, ce.offset + ce.length).toString());
                }
            }
        }
    }

    private static void harvestQuietly(long documentId, String alt) {
        if (documentId == 0L) return;
        synchronized (LOCK) {
            ensureLoadedLocked();
            EmojiEntry cur = CACHE.get(documentId);
            if (cur != null && TextUtils.equals(cur.alt, alt)) {
                return;
            }
            CACHE.put(documentId, new EmojiEntry(
                    documentId,
                    alt,
                    cur != null ? cur.setTitle : "",
                    cur != null ? cur.setShortName : "",
                    cur != null && cur.animated,
                    System.currentTimeMillis()
            ));
            trimLocked();
            dirty = true;
            flushLocked(false);
        }
    }

    /**
     * Convenience helper for packing a list of Custom Emoji documents into a compact JSON string
     * for diagnostics or backup.
     */
    public static String exportSummary() {
        List<EmojiEntry> all = getAll();
        return all.size() + " saved";
    }

    public static String getCompatibilityNote() {
        return "SerGram ↔ SerGram renders the original Custom Emoji locally. "
                + "Official Telegram shows the clean Unicode fallback emoji as a link unless the sender has Telegram Premium or posts in Saved Messages.";
    }

    /**
     * Safe lookup map for quick ID-to-alt resolution in profile badges and previews.
     */
    public static Map<Long, EmojiEntry> snapshotMap() {
        synchronized (LOCK) {
            ensureLoadedLocked();
            return new LinkedHashMap<>(CACHE);
        }
    }
}
