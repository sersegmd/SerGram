package com.sergram.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sergram.app.data.ChangelogLang
import com.sergram.app.data.ChangelogRelease
import com.sergram.app.data.FeatureItem
import com.sergram.app.data.GrantsCatalog
import com.sergram.app.data.NavBarStyle
import com.sergram.app.data.PreferencesStore
import com.sergram.app.data.RegexActionMode
import com.sergram.app.data.RegexRule
import com.sergram.app.data.RepoMeta
import com.sergram.app.data.ScannerMeta
import com.sergram.app.data.SerGramRepository
import com.sergram.app.data.StoredPrefs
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

sealed interface RepoUiState {
    data object Loading : RepoUiState
    data class Ready(
        val features: List<FeatureItem>,
        val changelogs: List<ChangelogRelease>,
        val grantsCatalog: GrantsCatalog,
        val repoMeta: RepoMeta
    ) : RepoUiState
}

class SerGramViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SerGramRepository(application)
    private val store = PreferencesStore(application)

    private val _repoState = MutableStateFlow<RepoUiState>(RepoUiState.Loading)
    val repoState: StateFlow<RepoUiState> = _repoState.asStateFlow()

    val prefs: StateFlow<StoredPrefs> = store.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StoredPrefs()
    )

    private val _featureQuery = MutableStateFlow("")
    val featureQuery: StateFlow<String> = _featureQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedStatus = MutableStateFlow("All")
    val selectedStatus: StateFlow<String> = _selectedStatus.asStateFlow()

    private val _selectedOrigin = MutableStateFlow("All")
    val selectedOrigin: StateFlow<String> = _selectedOrigin.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                RepoUiState.Ready(
                    features = repository.loadFeatures(),
                    changelogs = repository.loadChangelogs(),
                    grantsCatalog = repository.loadGrantsCatalog(),
                    repoMeta = repository.loadRepoMeta()
                )
            }
            _repoState.value = loaded
        }
    }

    fun updateFeatureQuery(query: String) {
        _featureQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectStatus(status: String) {
        _selectedStatus.value = status
    }

    fun selectOrigin(origin: String) {
        _selectedOrigin.value = origin
    }

    fun openFeatureCategory(category: String) {
        _featureQuery.value = ""
        _selectedStatus.value = "All"
        _selectedOrigin.value = "All"
        _selectedCategory.value = category
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { store.setThemeMode(mode) }
    fun setAccentStyle(style: AccentStyle) = viewModelScope.launch { store.setAccentStyle(style) }
    fun setNavBarStyle(style: NavBarStyle) = viewModelScope.launch { store.setNavBarStyle(style) }
    fun setCompactRows(value: Boolean) = viewModelScope.launch { store.setCompactRows(value) }
    fun setChangelogLang(lang: ChangelogLang) = viewModelScope.launch { store.setChangelogLang(lang) }
    fun setPrivacyToggle(key: String, value: Boolean) = viewModelScope.launch { store.setPrivacyToggle(key, value) }
    fun toggleBookmark(featureId: String) = viewModelScope.launch { store.toggleBookmark(featureId) }
    fun toggleGrantReviewed(grantName: String) = viewModelScope.launch { store.toggleGrantReviewed(grantName) }
    fun setEngineFlag(flag: String, value: Boolean) = viewModelScope.launch { store.setEngineFlag(flag, value) }

    fun addRegexRule(name: String, pattern: String, mode: RegexActionMode) = viewModelScope.launch {
        val current = prefs.value.regexRules
        val updated = current + RegexRule(
            id = "rule_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            pattern = pattern.trim(),
            mode = mode,
            enabled = true
        )
        store.saveRegexRules(updated)
    }

    fun toggleRegexRule(id: String) = viewModelScope.launch {
        val updated = prefs.value.regexRules.map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        }
        store.saveRegexRules(updated)
    }

    fun deleteRegexRule(id: String) = viewModelScope.launch {
        val updated = prefs.value.regexRules.filterNot { it.id == id }
        store.saveRegexRules(updated)
    }

    fun resetAllPreferences() = viewModelScope.launch {
        store.resetAll()
    }
}

fun emptyScannerMeta(): ScannerMeta = ScannerMeta("1.1.0", emptyMap())
