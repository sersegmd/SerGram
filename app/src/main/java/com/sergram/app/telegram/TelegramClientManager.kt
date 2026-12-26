package com.sergram.app.telegram

import android.content.Context
import android.os.Build
import com.sergram.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class TelegramClientManager(private val context: Context) {

    private var client: Client? = null

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Initializing)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatSummary>>(emptyList())
    val chats: StateFlow<List<ChatSummary>> = _chats.asStateFlow()

    private val _activeChatMessages = MutableStateFlow<List<ChatMessageUi>>(emptyList())
    val activeChatMessages: StateFlow<List<ChatMessageUi>> = _activeChatMessages.asStateFlow()

    private val _archive = MutableStateFlow<List<ArchiveEntry>>(emptyList())
    val archive: StateFlow<List<ArchiveEntry>> = _archive.asStateFlow()

    private val _connectionLabel = MutableStateFlow("Connecting...")
    val connectionLabel: StateFlow<String> = _connectionLabel.asStateFlow()

    private val rawChats = ConcurrentHashMap<Long, TdApi.Chat>()
    private val rawUsers = ConcurrentHashMap<Long, TdApi.User>()
    private val messageCache = ConcurrentHashMap<Long, ConcurrentHashMap<Long, ChatMessageUi>>()
    private val deletedIdsByChat = ConcurrentHashMap<Long, MutableSet<Long>>()

    @Volatile
    private var activeChatId: Long? = null

    @Volatile
    private var pendingPhone: String = ""

    @Volatile
    private var ghostModeEnabled: Boolean = false

    @Volatile
    private var hideReadReceipts: Boolean = true

    @Volatile
    private var hideTyping: Boolean = true

    @Volatile
    private var hideOnline: Boolean = true

    @Volatile
    private var antiDeleteEnabled: Boolean = true

    @Volatile
    private var trackEditsEnabled: Boolean = true

    fun start() {
        if (client != null) return
        if (BuildConfig.TELEGRAM_API_ID <= 0 || BuildConfig.TELEGRAM_API_HASH.isBlank()) {
            _authState.value = AuthUiState.CredentialsMissing
            _connectionLabel.value = "Offline"
            return
        }

        runCatching {
            client = Client.create(
                { obj -> handleUpdate(obj) },
                { _ -> _connectionLabel.value = "Reconnecting..." },
                { _ -> _connectionLabel.value = "Reconnecting..." }
            )
        }.onFailure {
            _authState.value = AuthUiState.CredentialsMissing
            _connectionLabel.value = "Unavailable"
        }
    }

    fun syncPrivacySettings(
        ghostMode: Boolean,
        antiDelete: Boolean,
        trackEdits: Boolean,
        readReceiptsOff: Boolean,
        typingOff: Boolean,
        onlineOff: Boolean
    ) {
        ghostModeEnabled = ghostMode
        antiDeleteEnabled = antiDelete
        trackEditsEnabled = trackEdits
        hideReadReceipts = readReceiptsOff
        hideTyping = typingOff
        hideOnline = onlineOff

        if (_authState.value is AuthUiState.Ready) {
            val stayOffline = ghostMode && onlineOff
            client?.send(
                TdApi.SetOption("online", TdApi.OptionValueBoolean(!stayOffline)),
                {}
            )
        }
    }

    fun submitPhone(phone: String) {
        val cleaned = phone.trim()
        if (cleaned.isEmpty()) return
        pendingPhone = cleaned
        _authState.value = AuthUiState.WaitPhone(loading = true)
        client?.send(TdApi.SetAuthenticationPhoneNumber(cleaned, null)) { res ->
            if (res is TdApi.Error) {
                _authState.value = AuthUiState.WaitPhone(error = friendlyAuthError(res.message))
            }
        }
    }

    fun submitCode(code: String) {
        val cleaned = code.trim()
        if (cleaned.isEmpty()) return
        _authState.value = AuthUiState.WaitCode(phone = pendingPhone, loading = true)
        client?.send(TdApi.CheckAuthenticationCode(cleaned)) { res ->
            if (res is TdApi.Error) {
                _authState.value = AuthUiState.WaitCode(
                    phone = pendingPhone,
                    error = friendlyAuthError(res.message)
                )
            }
        }
    }

    fun submitPassword(password: String, hint: String) {
        if (password.isEmpty()) return
        _authState.value = AuthUiState.WaitPassword(hint = hint, loading = true)
        client?.send(TdApi.CheckAuthenticationPassword(password)) { res ->
            if (res is TdApi.Error) {
                _authState.value = AuthUiState.WaitPassword(
                    hint = hint,
                    error = friendlyAuthError(res.message)
                )
            }
        }
    }

    fun logout() {
        client?.send(TdApi.LogOut()) {}
        rawChats.clear()
        messageCache.clear()
        deletedIdsByChat.clear()
        _chats.value = emptyList()
        _activeChatMessages.value = emptyList()
        _currentUser.value = null
    }

    fun openChat(chatId: Long) {
        activeChatId = chatId
        val cached = messageCache[chatId]?.values
            ?.sortedBy { it.timestamp }
            .orEmpty()
        _activeChatMessages.value = cached
        loadHistory(chatId)
        if (!shouldSuppressReadReceipts()) {
            markChatRead(chatId)
        }
    }

    fun closeChat() {
        activeChatId = null
        _activeChatMessages.value = emptyList()
    }

    fun loadHistory(chatId: Long, fromMessageId: Long = 0L, limit: Int = 50) {
        client?.send(TdApi.GetChatHistory(chatId, fromMessageId, 0, limit, false)) { res ->
            if (res is TdApi.Messages) {
                val map = messageCache.getOrPut(chatId) { ConcurrentHashMap() }
                val deletedSet = deletedIdsByChat[chatId].orEmpty()
                res.messages?.forEach { msg ->
                    val ui = msg.toUi(isDeleted = msg.id in deletedSet)
                    val prev = map[msg.id]
                    if (prev != null && prev.editHistory.isNotEmpty()) {
                        map[msg.id] = ui.copy(editHistory = prev.editHistory)
                    } else {
                        map[msg.id] = ui
                    }
                }
                if (activeChatId == chatId) {
                    _activeChatMessages.value = map.values.sortedBy { it.timestamp }
                }
            }
        }
    }

    fun sendTextMessage(chatId: Long, text: String, silentOverride: Boolean? = null) {
        val body = text.trim()
        if (body.isEmpty()) return
        val silent = silentOverride ?: ghostModeEnabled
        val options = TdApi.MessageSendOptions().apply {
            disableNotification = silent
        }
        val content = TdApi.InputMessageText(
            TdApi.FormattedText(body, emptyArray()),
            null,
            false
        )
        client?.send(TdApi.SendMessage(chatId, null, null, options, null, content)) { res ->
            if (res is TdApi.Message) {
                val map = messageCache.getOrPut(chatId) { ConcurrentHashMap() }
                map[res.id] = res.toUi(isDeleted = false)
                if (activeChatId == chatId) {
                    _activeChatMessages.value = map.values.sortedBy { it.timestamp }
                }
            }
        }
    }

    fun sendTypingIndicator(chatId: Long) {
        if (ghostModeEnabled && hideTyping) return
        client?.send(TdApi.SendChatAction(chatId, null, "", TdApi.ChatActionTyping())) {}
    }

    fun markChatRead(chatId: Long, localOnly: Boolean = false) {
        if (localOnly) {
            rawChats[chatId]?.unreadCount = 0
            publishChats()
            return
        }
        val ids = messageCache[chatId]?.keys?.toLongArray() ?: return
        if (ids.isEmpty()) return
        client?.send(TdApi.ViewMessages(chatId, ids, null, true)) {}
    }

    fun deleteMessage(chatId: Long, messageId: Long, revoke: Boolean) {
        client?.send(TdApi.DeleteMessages(chatId, longArrayOf(messageId), revoke)) {}
    }

    fun clearArchive() {
        _archive.value = emptyList()
    }

    fun removeArchiveEntry(id: String) {
        _archive.update { list -> list.filterNot { it.id == id } }
    }

    fun refreshChats() {
        client?.send(TdApi.LoadChats(TdApi.ChatListMain(), 40)) {}
    }

    private fun shouldSuppressReadReceipts(): Boolean = ghostModeEnabled && hideReadReceipts

    private fun handleUpdate(obj: TdApi.Object) {
        when (obj) {
            is TdApi.UpdateAuthorizationState -> handleAuthState(obj.authorizationState)
            is TdApi.UpdateConnectionState -> handleConnectionState(obj.state)
            is TdApi.UpdateUser -> {
                rawUsers[obj.user.id] = obj.user
                if (_currentUser.value?.id == obj.user.id) {
                    _currentUser.value = obj.user.toProfile()
                }
            }
            is TdApi.UpdateNewChat -> {
                rawChats[obj.chat.id] = obj.chat
                publishChats()
            }
            is TdApi.UpdateChatTitle -> {
                rawChats[obj.chatId]?.let { it.title = obj.title }
                publishChats()
            }
            is TdApi.UpdateChatLastMessage -> {
                rawChats[obj.chatId]?.let { chat ->
                    chat.lastMessage = obj.lastMessage
                    obj.positions?.firstOrNull { it.list is TdApi.ChatListMain }?.let { pos ->
                        chat.positions = obj.positions
                    }
                }
                publishChats()
            }
            is TdApi.UpdateChatPosition -> {
                rawChats[obj.chatId]?.let { chat ->
                    val existing = chat.positions?.filterNot {
                        it.list.javaClass == obj.position.list.javaClass
                    }.orEmpty()
                    chat.positions = (existing + obj.position).toTypedArray()
                }
                publishChats()
            }
            is TdApi.UpdateChatReadInbox -> {
                rawChats[obj.chatId]?.unreadCount = obj.unreadCount
                publishChats()
            }
            is TdApi.UpdateNewMessage -> {
                val msg = obj.message
                val map = messageCache.getOrPut(msg.chatId) { ConcurrentHashMap() }
                map[msg.id] = msg.toUi(isDeleted = false)
                if (activeChatId == msg.chatId) {
                    _activeChatMessages.value = map.values.sortedBy { it.timestamp }
                    if (!shouldSuppressReadReceipts() && !msg.isOutgoing) {
                        client?.send(TdApi.ViewMessages(msg.chatId, longArrayOf(msg.id), null, true)) {}
                    }
                }
            }
            is TdApi.UpdateMessageContent -> {
                val chatId = obj.chatId
                val map = messageCache[chatId] ?: return
                val previous = map[obj.messageId] ?: return
                val newText = extractText(obj.newContent)
                if (newText != previous.text) {
                    val updatedHistory = if (trackEditsEnabled) {
                        previous.editHistory + previous.text
                    } else {
                        previous.editHistory
                    }
                    val updated = previous.copy(text = newText, editHistory = updatedHistory)
                    map[obj.messageId] = updated
                    if (trackEditsEnabled && previous.text.isNotBlank()) {
                        val chatTitle = rawChats[chatId]?.title ?: "Chat"
                        _archive.update { current ->
                            listOf(
                                ArchiveEntry(
                                    id = "edit_${chatId}_${obj.messageId}_${System.currentTimeMillis()}",
                                    chatId = chatId,
                                    chatTitle = chatTitle,
                                    senderName = previous.senderName,
                                    messageId = obj.messageId,
                                    originalText = previous.text,
                                    updatedText = newText,
                                    timestamp = System.currentTimeMillis() / 1000L,
                                    type = ArchiveEntryType.EDITED
                                )
                            ) + current
                        }
                    }
                    if (activeChatId == chatId) {
                        _activeChatMessages.value = map.values.sortedBy { it.timestamp }
                    }
                }
            }
            is TdApi.UpdateDeleteMessages -> {
                if (!obj.isPermanent && !obj.fromCache) return
                val chatId = obj.chatId
                val map = messageCache[chatId] ?: return
                val chatTitle = rawChats[chatId]?.title ?: "Chat"
                val deletedSet = deletedIdsByChat.getOrPut(chatId) { ConcurrentHashMap.newKeySet() }

                obj.messageIds?.forEach { msgId ->
                    val existing = map[msgId]
                    if (antiDeleteEnabled && existing != null) {
                        deletedSet.add(msgId)
                        map[msgId] = existing.copy(isDeleted = true)
                        _archive.update { current ->
                            val already = current.any {
                                it.type == ArchiveEntryType.DELETED &&
                                    it.chatId == chatId &&
                                    it.messageId == msgId
                            }
                            if (already) current else listOf(
                                ArchiveEntry(
                                    id = "del_${chatId}_$msgId",
                                    chatId = chatId,
                                    chatTitle = chatTitle,
                                    senderName = existing.senderName,
                                    messageId = msgId,
                                    originalText = existing.text.ifBlank { existing.mediaLabel ?: "Media message" },
                                    timestamp = existing.timestamp,
                                    type = ArchiveEntryType.DELETED
                                )
                            ) + current
                        }
                    } else if (!antiDeleteEnabled) {
                        map.remove(msgId)
                    }
                }
                if (activeChatId == chatId) {
                    _activeChatMessages.value = map.values.sortedBy { it.timestamp }
                }
                publishChats()
            }
        }
    }

    private fun handleConnectionState(state: TdApi.ConnectionState) {
        _connectionLabel.value = when (state) {
            is TdApi.ConnectionStateReady -> "Connected"
            is TdApi.ConnectionStateConnecting -> "Connecting..."
            is TdApi.ConnectionStateUpdating -> "Updating..."
            is TdApi.ConnectionStateWaitingForNetwork -> "Waiting for network"
            else -> "Connecting..."
        }
    }

    private fun handleAuthState(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                val dbDir = File(context.filesDir, "sg_store").absolutePath
                val filesDir = File(context.filesDir, "sg_media").absolutePath
                val request = TdApi.SetTdlibParameters().apply {
                    useTestDc = false
                    databaseDirectory = dbDir
                    filesDirectory = filesDir
                    databaseEncryptionKey = ByteArray(0)
                    useFileDatabase = true
                    useChatInfoDatabase = true
                    useMessageDatabase = true
                    useSecretChats = true
                    apiId = BuildConfig.TELEGRAM_API_ID
                    apiHash = BuildConfig.TELEGRAM_API_HASH
                    systemLanguageCode = Locale.getDefault().toLanguageTag().ifBlank { "en" }
                    deviceModel = Build.MODEL.ifBlank { "Android" }
                    systemVersion = Build.VERSION.RELEASE.ifBlank { "" }
                    applicationVersion = BuildConfig.VERSION_NAME
                }
                client?.send(request) {}
            }
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _authState.value = AuthUiState.WaitPhone()
            }
            is TdApi.AuthorizationStateWaitCode -> {
                _authState.value = AuthUiState.WaitCode(phone = pendingPhone)
            }
            is TdApi.AuthorizationStateWaitPassword -> {
                _authState.value = AuthUiState.WaitPassword(hint = state.passwordHint.orEmpty())
            }
            is TdApi.AuthorizationStateReady -> {
                _authState.value = AuthUiState.Ready
                syncPrivacySettings(
                    ghostMode = ghostModeEnabled,
                    antiDelete = antiDeleteEnabled,
                    trackEdits = trackEditsEnabled,
                    readReceiptsOff = hideReadReceipts,
                    typingOff = hideTyping,
                    onlineOff = hideOnline
                )
                client?.send(TdApi.GetMe()) { res ->
                    if (res is TdApi.User) {
                        rawUsers[res.id] = res
                        _currentUser.value = res.toProfile()
                    }
                }
                refreshChats()
            }
            is TdApi.AuthorizationStateClosed -> {
                client = null
            }
            else -> Unit
        }
    }

    private fun publishChats() {
        val list = rawChats.values.mapNotNull { chat ->
            val mainPos = chat.positions?.firstOrNull { it.list is TdApi.ChatListMain }
            val order = mainPos?.order ?: return@mapNotNull null
            if (order == 0L) return@mapNotNull null
            val last = chat.lastMessage
            val deleted = last != null && (deletedIdsByChat[chat.id]?.contains(last.id) == true)
            ChatSummary(
                id = chat.id,
                title = chat.title.ifBlank { "Chat" },
                lastMessage = last?.let { extractText(it.content) }.orEmpty(),
                lastTimestamp = last?.date?.toLong() ?: 0L,
                unreadCount = chat.unreadCount,
                isMuted = (chat.notificationSettings?.muteFor ?: 0) > 0,
                isPinned = mainPos.isPinned,
                kind = when (chat.type) {
                    is TdApi.ChatTypePrivate -> ChatKind.PRIVATE
                    is TdApi.ChatTypeSecret -> ChatKind.SECRET
                    is TdApi.ChatTypeSupergroup -> {
                        if ((chat.type as TdApi.ChatTypeSupergroup).isChannel) ChatKind.CHANNEL
                        else ChatKind.GROUP
                    }
                    else -> ChatKind.GROUP
                },
                lastMessageOutgoing = last?.isOutgoing ?: false,
                lastMessageDeleted = deleted,
                order = order
            )
        }.sortedWith(compareByDescending<ChatSummary> { it.isPinned }.thenByDescending { it.order })
        _chats.value = list
    }

    private fun TdApi.Message.toUi(isDeleted: Boolean): ChatMessageUi {
        val senderName = when (val s = senderId) {
            is TdApi.MessageSenderUser -> rawUsers[s.userId]?.displayName() ?: "User"
            is TdApi.MessageSenderChat -> rawChats[s.chatId]?.title ?: "Channel"
            else -> "Member"
        }
        return ChatMessageUi(
            id = id,
            chatId = chatId,
            senderName = if (isOutgoing) "You" else senderName,
            text = extractText(content),
            timestamp = date.toLong(),
            isOutgoing = isOutgoing,
            isDeleted = isDeleted,
            mediaLabel = extractMediaLabel(content)
        )
    }

    private fun extractText(content: TdApi.MessageContent?): String = when (content) {
        is TdApi.MessageText -> content.text?.text.orEmpty()
        is TdApi.MessagePhoto -> content.caption?.text?.ifBlank { "Photo" } ?: "Photo"
        is TdApi.MessageVideo -> content.caption?.text?.ifBlank { "Video" } ?: "Video"
        is TdApi.MessageVoiceNote -> content.caption?.text?.ifBlank { "Voice message" } ?: "Voice message"
        is TdApi.MessageVideoNote -> "Video message"
        is TdApi.MessageAudio -> content.audio?.title?.ifBlank { "Audio" } ?: "Audio"
        is TdApi.MessageDocument -> content.document?.fileName?.ifBlank { "File" } ?: "File"
        is TdApi.MessageSticker -> "${content.sticker?.emoji.orEmpty()} Sticker".trim()
        is TdApi.MessageAnimation -> content.caption?.text?.ifBlank { "GIF" } ?: "GIF"
        is TdApi.MessagePoll -> "Poll: ${content.poll?.question?.text.orEmpty()}"
        is TdApi.MessageLocation -> "Location"
        is TdApi.MessageContact -> "Contact: ${content.contact?.firstName.orEmpty()}"
        null -> ""
        else -> "Message"
    }

    private fun extractMediaLabel(content: TdApi.MessageContent?): String? = when (content) {
        is TdApi.MessagePhoto -> "Photo"
        is TdApi.MessageVideo -> "Video"
        is TdApi.MessageVoiceNote -> "Voice message"
        is TdApi.MessageVideoNote -> "Video message"
        is TdApi.MessageAudio -> "Audio"
        is TdApi.MessageDocument -> content.document?.fileName ?: "File"
        is TdApi.MessageSticker -> "Sticker"
        is TdApi.MessageAnimation -> "GIF"
        else -> null
    }

    private fun TdApi.User.displayName(): String =
        listOf(firstName, lastName).filter { !it.isNullOrBlank() }.joinToString(" ").ifBlank { "User" }

    private fun TdApi.User.toProfile(): UserProfile = UserProfile(
        id = id,
        fullName = displayName(),
        username = usernames?.activeUsernames?.firstOrNull().orEmpty(),
        phone = phoneNumber.orEmpty()
    )

    private fun friendlyAuthError(raw: String?): String {
        val msg = raw.orEmpty().uppercase()
        return when {
            msg.contains("PHONE_NUMBER_INVALID") -> "Please enter a valid phone number with country code."
            msg.contains("PHONE_CODE_INVALID") -> "That code doesn't match. Please try again."
            msg.contains("PHONE_CODE_EXPIRED") -> "That code expired. Request a new one."
            msg.contains("PASSWORD_HASH_INVALID") -> "Incorrect password. Please try again."
            msg.contains("FLOOD_WAIT") -> "Too many attempts. Please wait a moment and try again."
            else -> raw?.ifBlank { "Something went wrong. Please try again." } ?: "Please try again."
        }
    }
}
