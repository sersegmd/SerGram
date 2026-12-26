package com.sergram.app.telegram

enum class ChatKind {
    PRIVATE,
    GROUP,
    CHANNEL,
    SECRET
}

sealed interface AuthUiState {
    data object Initializing : AuthUiState
    data object CredentialsMissing : AuthUiState
    data class WaitPhone(val error: String? = null, val loading: Boolean = false) : AuthUiState
    data class WaitCode(val phone: String, val error: String? = null, val loading: Boolean = false) : AuthUiState
    data class WaitPassword(val hint: String, val error: String? = null, val loading: Boolean = false) : AuthUiState
    data object Ready : AuthUiState
}

data class UserProfile(
    val id: Long,
    val fullName: String,
    val username: String,
    val phone: String
)

data class ChatSummary(
    val id: Long,
    val title: String,
    val lastMessage: String,
    val lastTimestamp: Long,
    val unreadCount: Int,
    val isMuted: Boolean,
    val isPinned: Boolean,
    val kind: ChatKind,
    val lastMessageOutgoing: Boolean,
    val lastMessageDeleted: Boolean = false,
    val order: Long = 0L
)

data class ChatMessageUi(
    val id: Long,
    val chatId: Long,
    val senderName: String,
    val text: String,
    val timestamp: Long,
    val isOutgoing: Boolean,
    val isDeleted: Boolean = false,
    val editHistory: List<String> = emptyList(),
    val mediaLabel: String? = null
)

enum class ArchiveEntryType {
    DELETED,
    EDITED
}

data class ArchiveEntry(
    val id: String,
    val chatId: Long,
    val chatTitle: String,
    val senderName: String,
    val messageId: Long,
    val originalText: String,
    val updatedText: String? = null,
    val timestamp: Long,
    val type: ArchiveEntryType
)
