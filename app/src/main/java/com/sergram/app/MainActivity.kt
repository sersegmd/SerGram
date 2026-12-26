package com.sergram.app

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sergram.app.telegram.AuthUiState
import com.sergram.app.ui.components.SerGramBottomNav
import com.sergram.app.ui.components.SerGramTab
import com.sergram.app.ui.screens.ArchiveScreen
import com.sergram.app.ui.screens.AuthScreen
import com.sergram.app.ui.screens.ChatDetailScreen
import com.sergram.app.ui.screens.ChatsScreen
import com.sergram.app.ui.screens.ControlHubScreen
import com.sergram.app.ui.screens.FeaturesScreen
import com.sergram.app.ui.screens.ReleasesScreen
import com.sergram.app.ui.state.AppDataState
import com.sergram.app.ui.state.SerGramViewModel
import com.sergram.app.ui.theme.SerGramTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SerGramApp()
        }
    }
}

@Composable
private fun SerGramApp(vm: SerGramViewModel = viewModel()) {
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val dataState by vm.dataState.collectAsStateWithLifecycle()
    val authState by vm.authState.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val chats by vm.chats.collectAsStateWithLifecycle()
    val openedChat by vm.openedChat.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val archive by vm.archive.collectAsStateWithLifecycle()
    val connectionLabel by vm.connectionLabel.collectAsStateWithLifecycle()
    val query by vm.featureQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val selectedStatus by vm.selectedStatus.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(SerGramTab.CHATS) }
    var browseWithoutKeys by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val allowScreenshots = prefs.privacyStates["allow_screenshots"] == true
    LaunchedEffect(allowScreenshots) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        if (allowScreenshots) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val showToast: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    val showMainTabs = authState is AuthUiState.Ready ||
        (authState is AuthUiState.CredentialsMissing && browseWithoutKeys)

    SerGramTheme(
        themeMode = prefs.themeMode,
        accentStyle = prefs.accentStyle
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showMainTabs && openedChat == null) {
                    SerGramBottomNav(
                        style = prefs.navBarStyle,
                        currentTab = currentTab,
                        onSelect = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            when {
                !showMainTabs -> {
                    AuthScreen(
                        authState = authState,
                        onSubmitPhone = vm::submitPhone,
                        onSubmitCode = vm::submitCode,
                        onSubmitPassword = vm::submitPassword,
                        onBrowsePreview = if (authState is AuthUiState.CredentialsMissing) {
                            {
                                browseWithoutKeys = true
                                currentTab = SerGramTab.PRIVACY
                            }
                        } else null,
                        contentPadding = innerPadding
                    )
                }

                openedChat != null -> {
                    val chat = openedChat ?: return@Scaffold
                    ChatDetailScreen(
                        chat = chat,
                        messages = activeMessages,
                        prefs = prefs,
                        onBack = vm::closeChat,
                        onSend = vm::sendMessage,
                        onTyping = vm::onTyping,
                        onMarkReadLocal = { vm.markChatReadLocal(chat.id) },
                        onMarkReadRemote = { vm.markChatReadRemote(chat.id) },
                        onDeleteMessage = { msgId, forBoth ->
                            vm.deleteMessage(chat.id, msgId, forBoth)
                        },
                        onCopied = showToast,
                        topPadding = innerPadding
                    )
                }

                else -> {
                    when (val state = dataState) {
                        AppDataState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        is AppDataState.Ready -> {
                            Crossfade(
                                targetState = currentTab,
                                animationSpec = spring(),
                                label = "tabCrossfade"
                            ) { tab ->
                                when (tab) {
                                    SerGramTab.CHATS -> {
                                        if (authState is AuthUiState.Ready) {
                                            ChatsScreen(
                                                chats = chats,
                                                connectionLabel = connectionLabel,
                                                prefs = prefs,
                                                onOpenChat = vm::openChat,
                                                onToggleGhost = {
                                                    val current = prefs.privacyStates["ghost_mode"] == true
                                                    vm.setPrivacyToggle("ghost_mode", !current)
                                                    showToast(
                                                        if (!current) "Ghost mode enabled"
                                                        else "Ghost mode turned off"
                                                    )
                                                },
                                                onRefresh = vm::refreshChats,
                                                onMarkReadLocal = vm::markChatReadLocal,
                                                contentPadding = innerPadding
                                            )
                                        } else {
                                            AuthScreen(
                                                authState = authState,
                                                onSubmitPhone = vm::submitPhone,
                                                onSubmitCode = vm::submitCode,
                                                onSubmitPassword = vm::submitPassword,
                                                onBrowsePreview = null,
                                                contentPadding = innerPadding
                                            )
                                        }
                                    }

                                    SerGramTab.ARCHIVE -> ArchiveScreen(
                                        entries = archive,
                                        onRemove = vm::removeArchiveEntry,
                                        onClearAll = {
                                            vm.clearArchive()
                                            showToast("Saved history cleared")
                                        },
                                        onCopied = showToast,
                                        contentPadding = innerPadding
                                    )

                                    SerGramTab.PRIVACY -> ControlHubScreen(
                                        prefs = prefs,
                                        totalFeatures = state.features.size,
                                        onTogglePrivacy = vm::setPrivacyToggle,
                                        onAddFilterRule = vm::addFilterRule,
                                        onToggleFilterRule = vm::toggleFilterRule,
                                        onDeleteFilterRule = vm::deleteFilterRule,
                                        onOpenCategory = { cat ->
                                            vm.selectCategory(cat)
                                            vm.updateFeatureQuery("")
                                            vm.selectStatus("All")
                                            currentTab = SerGramTab.EXPLORE
                                        },
                                        onOpenArchive = { currentTab = SerGramTab.ARCHIVE },
                                        onOpenSettings = { currentTab = SerGramTab.SETTINGS },
                                        contentPadding = innerPadding
                                    )

                                    SerGramTab.EXPLORE -> FeaturesScreen(
                                        features = state.features,
                                        bookmarks = prefs.bookmarkedFeatures,
                                        query = query,
                                        selectedCategory = selectedCategory,
                                        selectedStatus = selectedStatus,
                                        compact = prefs.compactRows,
                                        onQueryChange = vm::updateFeatureQuery,
                                        onCategorySelect = vm::selectCategory,
                                        onStatusSelect = vm::selectStatus,
                                        onToggleBookmark = vm::toggleBookmark,
                                        onCopied = showToast,
                                        contentPadding = innerPadding
                                    )

                                    SerGramTab.SETTINGS -> ReleasesScreen(
                                        changelogs = state.changelogs,
                                        prefs = prefs,
                                        currentUser = currentUser,
                                        onLogout = {
                                            vm.logout()
                                            showToast("Signed out")
                                        },
                                        onSetLang = vm::setChangelogLang,
                                        onSetThemeMode = vm::setThemeMode,
                                        onSetAccentStyle = vm::setAccentStyle,
                                        onSetNavBarStyle = vm::setNavBarStyle,
                                        onSetCompactRows = vm::setCompactRows,
                                        onResetAll = {
                                            vm.resetAllPreferences()
                                            showToast("Settings reset to defaults")
                                        },
                                        contentPadding = innerPadding
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
