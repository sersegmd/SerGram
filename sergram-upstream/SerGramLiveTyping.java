package com.sergram;

import android.text.TextUtils;
import android.util.LongSparseArray;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ConnectionsManager;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SerGram Live Typing — native MTProto real-time draft preview using
 * {@link TLRPC.TL_messages_setTyping}, {@link TLRPC.TL_sendMessageTextDraftAction},
 * and {@link TLRPC.TL_update.TL_updateUserTyping}.
 *
 * Security & privacy invariants:
 * - Strictly opt-in via a single mutual toggle ({@link SerGramConfig#KEY_LIVE_TYPING}).
 *   Both peers must enable it for previews to be sent or shown.
 * - Sender NEVER sees their own preview bubble.
 * - Unsent draft text lives strictly in volatile memory (never written to disk/prefs/DB).
 * - Cleared immediately on send, empty text, chat exit, toggle-off, or TTL expiry.
 */
public final class SerGramLiveTyping {

    private static final long DEBOUNCE_MS = 180L;
    private static final long MIN_SEND_INTERVAL_MS = 320L;
    private static final long DRAFT_TTL_MS = 8000L;
    private static final int MAX_DRAFT_CHARS = 4096;

    // Dedicated ephemeral negative ID range far below Telegram's normal pending IDs
    // so live preview bubbles never collide with real messages or persist to SQLite.
    private static final int EPHEMERAL_ID_START = -1_950_000_000;
    private static final int EPHEMERAL_ID_MIN = -2_050_000_000;
    private static final AtomicInteger NEXT_LOCAL_ID = new AtomicInteger(EPHEMERAL_ID_START);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern FLOOD_WAIT_PATTERN = Pattern.compile("FLOOD_WAIT_(\\d+)");

    // In-memory state per account -> keyed by dialogId + topicId.
    private static final ConcurrentHashMap<Integer, LongSparseArray<OutgoingSession>> OUTGOING =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, LongSparseArray<IncomingDraft>> INCOMING =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Integer, Long> FLOOD_WAIT_UNTIL_MS =
            new ConcurrentHashMap<>();
    private static final Set<Integer> ACTIVE_DRAFT_IDS =
            java.util.Collections.synchronizedSet(new HashSet<>());

    private SerGramLiveTyping() {}

    public static final class DraftUpdateEvent {
        public final long userId;
        public final int topicId;
        public final MessageObject messageObject;
        public final boolean isNew;

        DraftUpdateEvent(long userId, int topicId, MessageObject messageObject, boolean isNew) {
            this.userId = userId;
            this.topicId = topicId;
            this.messageObject = messageObject;
            this.isNew = isNew;
        }
    }

    public static final class DraftDeleteEvent {
        public final long userId;
        public final int topicId;
        public final int localMessageId;

        DraftDeleteEvent(long userId, int topicId, int localMessageId) {
            this.userId = userId;
            this.topicId = topicId;
            this.localMessageId = localMessageId;
        }
    }

    private static final class OutgoingSession {
        final int account;
        final long dialogId;
        final int topicId;
        long randomId;
        long lastSendMs;
        String lastSentText = "";
        String pendingText;
        boolean hasPending;
        final Runnable flushRunnable;

        OutgoingSession(int account, long dialogId, int topicId) {
            this.account = account;
            this.dialogId = dialogId;
            this.topicId = topicId;
            this.flushRunnable = () -> flushOutgoing(this);
        }
    }

    private static final class IncomingDraft {
        final int account;
        final long userId;
        final int topicId;
        long randomId;
        int localMessageId;
        MessageObject messageObject;
        Runnable expiryRunnable;

        IncomingDraft(int account, long userId, int topicId, long randomId, int localMessageId) {
            this.account = account;
            this.userId = userId;
            this.topicId = topicId;
            this.randomId = randomId;
            this.localMessageId = localMessageId;
        }
    }

    private static long makeKey(long dialogId, int topicId) {
        return (dialogId * 1315423911L) ^ (topicId & 0xffffffffL);
    }

    private static int nextEphemeralMessageId() {
        while (true) {
            int cur = NEXT_LOCAL_ID.get();
            int next = (cur <= EPHEMERAL_ID_MIN) ? EPHEMERAL_ID_START : (cur - 1);
            if (NEXT_LOCAL_ID.compareAndSet(cur, next)) {
                return cur;
            }
        }
    }

    private static long nextRandomId(int account) {
        long rid = 0L;
        try {
            rid = SendMessagesHelper.getInstance(account).getNextRandomId();
        } catch (Throwable ignored) {}
        if (rid == 0L) {
            rid = RANDOM.nextLong();
            if (rid == 0L) rid = 1L;
        }
        return rid;
    }

    private static LongSparseArray<OutgoingSession> outgoingMap(int account) {
        LongSparseArray<OutgoingSession> map = OUTGOING.get(account);
        if (map == null) {
            map = new LongSparseArray<>();
            LongSparseArray<OutgoingSession> prev = OUTGOING.putIfAbsent(account, map);
            if (prev != null) map = prev;
        }
        return map;
    }

    private static LongSparseArray<IncomingDraft> incomingMap(int account) {
        LongSparseArray<IncomingDraft> map = INCOMING.get(account);
        if (map == null) {
            map = new LongSparseArray<>();
            LongSparseArray<IncomingDraft> prev = INCOMING.putIfAbsent(account, map);
            if (prev != null) map = prev;
        }
        return map;
    }

    /**
     * Checks whether a chat is eligible for 1-on-1 Live Typing draft exchange.
     */
    private static boolean isEligibleUserChat(int account, long dialogId) {
        if (dialogId <= 0) return false;
        long selfId = UserConfig.getInstance(account).getClientUserId();
        if (selfId == 0 || dialogId == selfId) return false;
        TLRPC.User user = MessagesController.getInstance(account).getUser(dialogId);
        if (user == null || user.bot || UserObject.isBot(user) || user.deleted || user.self) {
            return false;
        }
        return true;
    }

    /**
     * Truncates cleanly without splitting a UTF-16 surrogate pair (safe for emojis & Arabic).
     */
    private static String clampDraftText(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        if (raw.length() <= MAX_DRAFT_CHARS) return raw;
        int end = MAX_DRAFT_CHARS;
        if (Character.isHighSurrogate(raw.charAt(end - 1))) {
            end--;
        }
        return raw.substring(0, end);
    }

    private static boolean isFloodLimited(int account) {
        Long until = FLOOD_WAIT_UNTIL_MS.get(account);
        return until != null && System.currentTimeMillis() < until;
    }

    private static void handleRpcError(int account, String errorText) {
        if (TextUtils.isEmpty(errorText)) return;
        String upper = errorText.toUpperCase(Locale.US);
        Matcher m = FLOOD_WAIT_PATTERN.matcher(upper);
        if (m.find()) {
            try {
                long secs = Long.parseLong(m.group(1));
                long backoffMs = Math.min(Math.max(secs, 1L), 120L) * 1000L;
                FLOOD_WAIT_UNTIL_MS.put(account, System.currentTimeMillis() + backoffMs);
            } catch (Throwable ignored) {}
        }
    }

    // =========================================================================
    // Public query helpers for UI & cell rendering
    // =========================================================================

    public static boolean isLiveDraftMessageId(int messageId) {
        return ACTIVE_DRAFT_IDS.contains(messageId);
    }

    public static boolean isLiveDraftMessage(long dialogId, int messageId) {
        return dialogId > 0 && ACTIVE_DRAFT_IDS.contains(messageId);
    }

    /**
     * Returns an existing active incoming preview for the chat (if user reopens the chat before expiry).
     */
    public static MessageObject getActiveIncomingDraft(int account, long dialogId, int topicId) {
        if (!SerGramConfig.isLiveTypingEnabled() || !isEligibleUserChat(account, dialogId)) {
            return null;
        }
        long key = makeKey(dialogId, topicId);
        synchronized (INCOMING) {
            IncomingDraft d = incomingMap(account).get(key);
            return d != null ? d.messageObject : null;
        }
    }

    /**
     * Called immediately when the user toggles the single mutual "Live Typing" switch.
     * Turning it OFF immediately clears every active outgoing & incoming draft preview.
     */
    public static void onToggleChanged(boolean enabled) {
        if (enabled) return;
        AndroidUtilities.runOnUIThread(() -> {
            // Clear all outgoing draft sessions and send empty clear packets
            for (Integer acc : new ArrayList<>(OUTGOING.keySet())) {
                ArrayList<OutgoingSession> list = new ArrayList<>();
                synchronized (OUTGOING) {
                    LongSparseArray<OutgoingSession> map = OUTGOING.get(acc);
                    if (map != null) {
                        for (int i = 0; i < map.size(); i++) {
                            list.add(map.valueAt(i));
                        }
                        map.clear();
                    }
                }
                for (OutgoingSession s : list) {
                    AndroidUtilities.cancelRunOnUIThread(s.flushRunnable);
                    if (s.randomId != 0 && !TextUtils.isEmpty(s.lastSentText)) {
                        sendDraftPacket(s.account, s.dialogId, s.topicId, s.randomId, "");
                    }
                    s.lastSentText = "";
                    s.pendingText = null;
                    s.hasPending = false;
                    s.randomId = 0;
                }
            }
            // Clear all active incoming draft bubbles
            for (Integer acc : new ArrayList<>(INCOMING.keySet())) {
                ArrayList<IncomingDraft> list = new ArrayList<>();
                synchronized (INCOMING) {
                    LongSparseArray<IncomingDraft> map = INCOMING.get(acc);
                    if (map != null) {
                        for (int i = 0; i < map.size(); i++) {
                            list.add(map.valueAt(i));
                        }
                        map.clear();
                    }
                }
                for (IncomingDraft d : list) {
                    if (d.expiryRunnable != null) {
                        AndroidUtilities.cancelRunOnUIThread(d.expiryRunnable);
                    }
                    ACTIVE_DRAFT_IDS.remove(d.localMessageId);
                    NotificationCenter.getInstance(acc).postNotificationName(
                            NotificationCenter.sergramLiveTypingDelete,
                            new DraftDeleteEvent(d.userId, d.topicId, d.localMessageId)
                    );
                }
            }
        });
    }

    // =========================================================================
    // SENDER PIPELINE (never shows preview inside the sender's own UI!)
    // =========================================================================

    public static void onComposerTextChanged(
            int account,
            long dialogId,
            int topicId,
            String rawText,
            boolean isEditing,
            boolean isScheduled
    ) {
        if (!SerGramConfig.isLiveTypingEnabled()
                || isEditing
                || isScheduled
                || SerGramConfig.shouldHideTyping()
                || !isEligibleUserChat(account, dialogId)) {
            clearOutgoingDraft(account, dialogId, topicId, true);
            return;
        }

        final String safeText = clampDraftText(rawText);
        final boolean isEmpty = safeText.trim().isEmpty();
        final long key = makeKey(dialogId, topicId);

        OutgoingSession session;
        synchronized (OUTGOING) {
            LongSparseArray<OutgoingSession> map = outgoingMap(account);
            session = map.get(key);
            if (isEmpty && (session == null || (session.randomId == 0 && TextUtils.isEmpty(session.lastSentText)))) {
                return;
            }
            if (session == null) {
                session = new OutgoingSession(account, dialogId, topicId);
                map.put(key, session);
            }
            session.pendingText = isEmpty ? "" : safeText;
            session.hasPending = true;
        }

        AndroidUtilities.cancelRunOnUIThread(session.flushRunnable);

        if (isEmpty) {
            // Clear recipient preview immediately when composer becomes empty.
            flushOutgoing(session);
            return;
        }

        long now = System.currentTimeMillis();
        long sinceLast = now - session.lastSendMs;
        long delay = DEBOUNCE_MS;
        if (sinceLast < MIN_SEND_INTERVAL_MS) {
            delay = Math.max(delay, MIN_SEND_INTERVAL_MS - sinceLast);
        }
        Long floodUntil = FLOOD_WAIT_UNTIL_MS.get(account);
        if (floodUntil != null && floodUntil > now) {
            delay = Math.max(delay, floodUntil - now);
        }
        AndroidUtilities.runOnUIThread(session.flushRunnable, delay);
    }

    private static void flushOutgoing(OutgoingSession session) {
        if (session == null) return;
        String textToSend;
        long rid;
        synchronized (OUTGOING) {
            if (!session.hasPending) return;
            textToSend = session.pendingText != null ? session.pendingText : "";
            session.hasPending = false;
            session.pendingText = null;

            if (!SerGramConfig.isLiveTypingEnabled() || SerGramConfig.shouldHideTyping()) {
                if (session.randomId != 0 && !TextUtils.isEmpty(session.lastSentText)) {
                    rid = session.randomId;
                    session.randomId = 0;
                    session.lastSentText = "";
                    sendDraftPacket(session.account, session.dialogId, session.topicId, rid, "");
                }
                return;
            }

            if (textToSend.equals(session.lastSentText)) {
                return;
            }

            if (textToSend.isEmpty()) {
                rid = session.randomId;
                session.randomId = 0;
                session.lastSentText = "";
                session.lastSendMs = System.currentTimeMillis();
                if (rid != 0) {
                    sendDraftPacket(session.account, session.dialogId, session.topicId, rid, "");
                }
                return;
            }

            if (isFloodLimited(session.account)) {
                // Re-queue latest text after cooldown so final state stays accurate.
                session.pendingText = textToSend;
                session.hasPending = true;
                long waitMs = Math.max(MIN_SEND_INTERVAL_MS, FLOOD_WAIT_UNTIL_MS.get(session.account) - System.currentTimeMillis());
                AndroidUtilities.runOnUIThread(session.flushRunnable, waitMs);
                return;
            }

            if (session.randomId == 0) {
                session.randomId = nextRandomId(session.account);
            }
            rid = session.randomId;
            session.lastSentText = textToSend;
            session.lastSendMs = System.currentTimeMillis();
        }

        sendDraftPacket(session.account, session.dialogId, session.topicId, rid, textToSend);
    }

    public static void clearOutgoingDraft(int account, long dialogId, int topicId, boolean sendClearPacket) {
        if (dialogId <= 0) return;
        long key = makeKey(dialogId, topicId);
        OutgoingSession session;
        long rid = 0L;
        boolean needSend = false;
        synchronized (OUTGOING) {
            LongSparseArray<OutgoingSession> map = OUTGOING.get(account);
            session = map != null ? map.get(key) : null;
            if (session == null) return;
            AndroidUtilities.cancelRunOnUIThread(session.flushRunnable);
            rid = session.randomId;
            needSend = sendClearPacket && rid != 0L && !TextUtils.isEmpty(session.lastSentText);
            session.randomId = 0L;
            session.lastSentText = "";
            session.pendingText = null;
            session.hasPending = false;
            map.remove(key);
        }
        if (needSend && !isFloodLimited(account)) {
            sendDraftPacket(account, dialogId, topicId, rid, "");
        }
    }

    private static void sendDraftPacket(int account, long dialogId, int topicId, long randomId, String text) {
        try {
            MessagesController mc = MessagesController.getInstance(account);
            TLRPC.InputPeer peer = mc.getInputPeer(dialogId);
            if (peer == null || peer instanceof TLRPC.TL_inputPeerEmpty) {
                return;
            }
            TLRPC.TL_messages_setTyping req = new TLRPC.TL_messages_setTyping();
            req.peer = peer;
            if (topicId != 0) {
                req.flags |= TLObject.FLAG_0;
                req.top_msg_id = topicId;
            }
            TLRPC.TL_sendMessageTextDraftAction action = new TLRPC.TL_sendMessageTextDraftAction();
            action.can_stop = false;
            action.keep_on_stop = false;
            action.random_id = randomId;
            TLRPC.TL_textWithEntities tw = new TLRPC.TL_textWithEntities();
            tw.text = text != null ? text : "";
            tw.entities = new ArrayList<>();
            action.text = tw;
            req.action = action;

            ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> {
                if (error != null) {
                    handleRpcError(account, error.text);
                }
            });
        } catch (Throwable ignored) {}
    }

    // =========================================================================
    // RECEIVER PIPELINE (shows live bubble ONLY on recipient side)
    // =========================================================================

    /**
     * Handles an incoming {@link TLRPC.TL_sendMessageTextDraftAction} from a 1-on-1 user peer.
     * Returns true if handled by SerGram Live Typing (caller must skip BotForumHelper).
     */
    public static boolean onIncomingDraftUpdate(
            int account,
            long userId,
            int topicId,
            TLRPC.TL_sendMessageTextDraftAction action
    ) {
        if (action == null || userId <= 0) return false;
        long selfId = UserConfig.getInstance(account).getClientUserId();
        // NEVER display a Live Typing preview for our own user ID.
        if (userId == selfId) return true;

        TLRPC.User user = MessagesController.getInstance(account).getUser(userId);
        // Let Telegram's native BotForumHelper continue handling bot streaming drafts.
        if (user != null && (user.bot || UserObject.isBot(user))) {
            return false;
        }

        // Mutual toggle requirement: ignore all incoming drafts if user turned Live Typing OFF.
        if (!SerGramConfig.isLiveTypingEnabled()) {
            return true;
        }

        final long randomId = action.random_id;
        final String draftText = (action.text != null && action.text.text != null) ? clampDraftText(action.text.text) : "";
        final ArrayList<TLRPC.MessageEntity> entities =
                (action.text != null && action.text.entities != null)
                        ? new ArrayList<>(action.text.entities)
                        : new ArrayList<>();

        AndroidUtilities.runOnUIThread(() -> {
            if (!SerGramConfig.isLiveTypingEnabled()) {
                return;
            }
            if (draftText.trim().isEmpty()) {
                removeIncomingDraft(account, userId, topicId, randomId, false);
                return;
            }
            upsertIncomingDraft(account, userId, topicId, randomId, draftText, entities);
        });
        return true;
    }

    private static void upsertIncomingDraft(
            int account,
            long userId,
            int topicId,
            long randomId,
            String draftText,
            ArrayList<TLRPC.MessageEntity> entities
    ) {
        long key = makeKey(userId, topicId);
        IncomingDraft draft;
        boolean isNew;
        int replacedOldId = 0;

        synchronized (INCOMING) {
            LongSparseArray<IncomingDraft> map = incomingMap(account);
            draft = map.get(key);
            if (draft != null && draft.randomId != randomId) {
                // Sender started a new draft random_id — replace previous stale bubble cleanly.
                if (draft.expiryRunnable != null) {
                    AndroidUtilities.cancelRunOnUIThread(draft.expiryRunnable);
                }
                replacedOldId = draft.localMessageId;
                ACTIVE_DRAFT_IDS.remove(replacedOldId);
                draft = null;
            }
            if (draft == null) {
                isNew = true;
                draft = new IncomingDraft(account, userId, topicId, randomId, nextEphemeralMessageId());
                map.put(key, draft);
                ACTIVE_DRAFT_IDS.add(draft.localMessageId);
            } else {
                isNew = false;
                if (draft.expiryRunnable != null) {
                    AndroidUtilities.cancelRunOnUIThread(draft.expiryRunnable);
                }
            }
        }

        if (replacedOldId != 0) {
            NotificationCenter.getInstance(account).postNotificationName(
                    NotificationCenter.sergramLiveTypingDelete,
                    new DraftDeleteEvent(userId, topicId, replacedOldId)
            );
        }

        MessagesController mc = MessagesController.getInstance(account);
        TLRPC.Message msg = new TLRPC.TL_message();
        msg.dialog_id = userId;
        msg.peer_id = mc.getPeer(userId);
        msg.from_id = mc.getPeer(userId);
        msg.id = msg.local_id = draft.localMessageId;
        msg.random_id = randomId;
        msg.out = false;
        msg.unread = false;
        msg.message = draftText;
        msg.entities = entities;
        if (!entities.isEmpty()) {
            msg.flags |= 128;
        }
        msg.date = ConnectionsManager.getInstance(account).getCurrentTime();
        msg.media = new TLRPC.TL_messageMediaEmpty();
        msg.flags |= 512;
        if (topicId != 0) {
            msg.reply_to = new TLRPC.TL_messageReplyHeader();
            msg.flags |= 16;
            msg.reply_to.forum_topic = true;
            msg.reply_to.reply_to_top_id = topicId;
            msg.reply_to.flags |= 2;
        }

        MessageObject messageObject = new MessageObject(account, msg, false, true);
        messageObject.isBotPendingDraft = false;
        messageObject.resetLayout();
        draft.messageObject = messageObject;

        final int expectedLocalId = draft.localMessageId;
        draft.expiryRunnable = () -> removeIncomingDraft(account, userId, topicId, randomId, true, expectedLocalId);
        AndroidUtilities.runOnUIThread(draft.expiryRunnable, DRAFT_TTL_MS);

        NotificationCenter.getInstance(account).postNotificationName(
                NotificationCenter.sergramLiveTypingUpdate,
                new DraftUpdateEvent(userId, topicId, messageObject, isNew)
        );
    }

    private static void removeIncomingDraft(int account, long userId, int topicId, long randomId, boolean isExpiry) {
        removeIncomingDraft(account, userId, topicId, randomId, isExpiry, 0);
    }

    private static void removeIncomingDraft(
            int account,
            long userId,
            int topicId,
            long randomId,
            boolean isExpiry,
            int expectedLocalId
    ) {
        long key = makeKey(userId, topicId);
        int localId = 0;
        synchronized (INCOMING) {
            LongSparseArray<IncomingDraft> map = INCOMING.get(account);
            IncomingDraft draft = map != null ? map.get(key) : null;
            if (draft == null) return;
            if (isExpiry && (draft.randomId != randomId || (expectedLocalId != 0 && draft.localMessageId != expectedLocalId))) {
                return;
            }
            if (!isExpiry && randomId != 0 && draft.randomId != randomId) {
                return;
            }
            if (draft.expiryRunnable != null) {
                AndroidUtilities.cancelRunOnUIThread(draft.expiryRunnable);
            }
            localId = draft.localMessageId;
            ACTIVE_DRAFT_IDS.remove(localId);
            map.remove(key);
        }
        if (localId != 0) {
            NotificationCenter.getInstance(account).postNotificationName(
                    NotificationCenter.sergramLiveTypingDelete,
                    new DraftDeleteEvent(userId, topicId, localId)
            );
        }
    }

    /**
     * Clears any active incoming preview as soon as a real final message arrives from the sender.
     */
    public static void onIncomingMessagesReceived(
            int account,
            long dialogId,
            int topicId,
            ArrayList<MessageObject> messages
    ) {
        if (dialogId <= 0 || messages == null || messages.isEmpty()) return;
        boolean hasRealIncoming = false;
        for (int i = 0; i < messages.size(); i++) {
            MessageObject mo = messages.get(i);
            if (mo != null && !mo.isOut() && mo.getId() > 0 && !ACTIVE_DRAFT_IDS.contains(mo.getId())) {
                hasRealIncoming = true;
                break;
            }
        }
        if (hasRealIncoming) {
            removeIncomingDraft(account, dialogId, topicId, 0L, false);
        }
    }
}
