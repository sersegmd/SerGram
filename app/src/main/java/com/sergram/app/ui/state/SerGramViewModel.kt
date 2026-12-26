package com.sergram.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sergram.app.data.ChangelogLang
import com.sergram.app.data.ChangelogRelease
import com.sergram.app.data.FeatureItem
import com.sergram.app.data.FilterActionMode
import com.sergram.app.data.MessageFilterRule
import com.sergram.app.data.NavBarStyle
import com.sergram.app.data.PermissionItem
import com.sergram.app.data.PreferencesStore
import com.sergram.app.data.SerGramRepository
import com.sergram.app.data.StoredPrefs
import com.sergram.app.telegram.ArchiveEntry
import com.sergram.app.telegram.AuthUiState
import com.sergram.app.telegram.ChatMessageUi
import com.sergram.app.telegram.ChatSummary
import com.sergram.app.telegram.TelegramClientManager
import com.sergram.app.telegram.TextTools
import com.sergram.app.telegram.UserProfile
import com.sergram.app.ui.theme.AccentStyle
import com.sergram.app.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface AppDataState {
    data object Loading : AppDataState
    data class Ready(
        val features: List<FeatureItem>,
        val changelogs: List<ChangelogRelease>,
        val permissions: List<PermissionItem>
    ) : AppDataState
}

class SerGramViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SerGramRepository(application)
    private val store = PreferencesStore(application)
    private val telegram = TelegramClientManager(application)

    private val _dataState = MutableStateFlow<AppDataState>(AppDataState.Loading)
    val dataState: StateFlow<AppDataState> = _dataState.asStateFlow()

    val prefs: StateFlow<StoredPrefs> = store.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StoredPrefs()
    )

    val authState: StateFlow<AuthUiState> = telegram.authState
    val currentUser: StateFlow<UserProfile?> = telegram.currentUser
    val chats: StateFlow<List<ChatSummary>> = telegram.chats
    val activeMessages: StateFlow<List<ChatMessageUi>> = telegram.activeChatMessages
    val archive: StateFlow<List<ArchiveEntry>> = telegram.archive
    val connectionLabel: StateFlow<String> = telegram.connectionLabel

    private val _openedChat = MutableStateFlow<ChatSummary?>(null)
    val openedChat: StateFlow<ChatSummary?> = _openedChat.asStateFlow()

    private val _featureQuery = MutableStateFlow("")
    val featureQuery: StateFlow<String> = _featureQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedStatus = MutableStateFlow("All")
    val selectedStatus: StateFlow<String> = _selectedStatus.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                AppDataState.Ready(
                    features = repository.loadFeatures(),
                    changelogs = repository.loadChangelogs(),
                    permissions = repository.loadPermissions()
                )
            }
            _dataState.value = loaded
        }

        viewModelScope.launch {
            prefs.collect { p ->
                telegram.syncPrivacySettings(
                    ghostMode = p.privacyStates["ghost_mode"] == true,
                    antiDelete = p.privacyStates["anti_delete"] != false,
                    trackEdits = p.privacyStates["track_edits"] != false,
                    readReceiptsOff = p.privacyStates["hide_read_receipts"] != false,
                    typingOff = p.privacyStates["hide_typing"] != false,
                    onlineOff = p.privacyStates["hide_online"] != false
                )
            }
        }

        telegram.start()
    }

    fun submitPhone(phone: String) = telegram.submitPhone(phone)
    fun submitCode(code: String) = telegram.submitCode(code)
    fun submitPassword(password: String, hint: String) = telegram.submitPassword(password, hint)
    fun logout() {
        _openedChat.value = null
        telegram.logout()
    }

    fun openChat(chat: ChatSummary) {
        _openedChat.value = chat
        telegram.openChat(chat.id)
    }

    fun closeChat() {
        _openedChat.value = null
        telegram.closeChat()
    }

    fun sendMessage(rawText: String, silentOverride: Boolean? = null) {
        val chat = _openedChat.value ?: return
        val processed = if (prefs.value.privacyStates["calculator"] != false) {
            TextTools.tryCalculateMessage(rawText)
        } else {
            rawText
        }
        telegram.sendTextMessage(chat.id, processed, silentOverride)
    }

    fun onTyping() {
        val chat = _openedChat.value ?: return
        telegram.sendTypingIndicator(chat.id)
    }

    fun markChatReadLocal(chatId: Long) = telegram.markChatRead(chatId, localOnly = true)
    fun markChatReadRemote(chatId: Long) = telegram.markChatRead(chatId, localOnly = false)
    fun deleteMessage(chatId: Long, messageId: Long, forBoth: Boolean) =
        telegram.deleteMessage(chatId, messageId, forBoth)

    fun refreshChats() = telegram.refreshChats()
    fun clearArchive() = telegram.clearArchive()
    fun removeArchiveEntry(id: String) = telegram.removeArchiveEntry(id)

    fun updateFeatureQuery(query: String) {
        _featureQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectStatus(status: String) {
        _selectedStatus.value = status
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { store.setThemeMode(mode) }
    fun setAccentStyle(style: AccentStyle) = viewModelScope.launch { store.setAccentStyle(style) }
    fun setNavBarStyle(style: NavBarStyle) = viewModelScope.launch { store.setNavBarStyle(style) }
    fun setCompactRows(value: Boolean) = viewModelScope.launch { store.setCompactRows(value) }
    fun setChangelogLang(lang: ChangelogLang) = viewModelScope.launch { store.setChangelogLang(lang) }
    fun setPrivacyToggle(key: String, value: Boolean) = viewModelScope.launch { store.setPrivacyToggle(key, value) }
    fun toggleBookmark(featureId: String) = viewModelScope.launch { store.toggleBookmark(featureId) }
    fun togglePermissionReviewed(permissionId: String) = viewModelScope.launch { store.togglePermissionReviewed(permissionId) }
    fun setAddonFlag(flag: String, value: Boolean) = viewModelScope.launch { store.setAddonFlag(flag, value) }

    fun addFilterRule(name: String, phrase: String, mode: FilterActionMode) = viewModelScope.launch {
        val current = prefs.value.filterRules
        val updated = current + MessageFilterRule(
            id = "rule_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            phrase = phrase.trim(),
            mode = mode,
            enabled = true
        )
        store.saveFilterRules(updated)
    }

    fun toggleFilterRule(id: String) = viewModelScope.launch {
        val updated = prefs.value.filterRules.map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        }
        store.saveFilterRules(updated)
    }

    fun deleteFilterRule(id: String) = viewModelScope.launch {
        val updated = prefs.value.filterRules.filterNot { it.id == id }
        store.saveFilterRules(updated)
    }

    fun resetAllPreferences() = viewModelScope.launch {
        store.resetAll()
    }
}
