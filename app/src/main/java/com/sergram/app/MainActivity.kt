package com.sergram.app

import android.os.Bundle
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sergram.app.ui.components.SerGramBottomNav
import com.sergram.app.ui.components.SerGramTab
import com.sergram.app.ui.screens.ControlHubScreen
import com.sergram.app.ui.screens.EnginesScreen
import com.sergram.app.ui.screens.FeaturesScreen
import com.sergram.app.ui.screens.ReleasesScreen
import com.sergram.app.ui.state.RepoUiState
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
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val repoState by vm.repoState.collectAsStateWithLifecycle()
    val query by vm.featureQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val selectedStatus by vm.selectedStatus.collectAsStateWithLifecycle()
    val selectedOrigin by vm.selectedOrigin.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(SerGramTab.HUB) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showToast: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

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
                SerGramBottomNav(
                    style = prefs.navBarStyle,
                    currentTab = currentTab,
                    onSelect = { currentTab = it }
                )
            }
        ) { innerPadding ->
            when (val state = repoState) {
                RepoUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is RepoUiState.Ready -> {
                    val activeCount = remember(state.features) {
                        state.features.count { it.status.contains("active") }
                    }

                    Crossfade(
                        targetState = currentTab,
                        animationSpec = spring(),
                        label = "tabCrossfade"
                    ) { tab ->
                        when (tab) {
                            SerGramTab.HUB -> ControlHubScreen(
                                prefs = prefs,
                                repoMeta = state.repoMeta,
                                totalFeatures = state.features.size,
                                activeFeatures = activeCount,
                                onTogglePrivacy = vm::setPrivacyToggle,
                                onAddRegexRule = vm::addRegexRule,
                                onToggleRegexRule = vm::toggleRegexRule,
                                onDeleteRegexRule = vm::deleteRegexRule,
                                onOpenCategory = { cat ->
                                    vm.openFeatureCategory(cat)
                                    currentTab = SerGramTab.FEATURES
                                },
                                onOpenEngines = { currentTab = SerGramTab.ENGINES },
                                onOpenReleases = { currentTab = SerGramTab.RELEASES },
                                contentPadding = innerPadding
                            )

                            SerGramTab.FEATURES -> FeaturesScreen(
                                features = state.features,
                                repoMeta = state.repoMeta,
                                bookmarks = prefs.bookmarkedFeatures,
                                query = query,
                                selectedCategory = selectedCategory,
                                selectedStatus = selectedStatus,
                                selectedOrigin = selectedOrigin,
                                compact = prefs.compactRows,
                                onQueryChange = vm::updateFeatureQuery,
                                onCategorySelect = vm::selectCategory,
                                onStatusSelect = vm::selectStatus,
                                onOriginSelect = vm::selectOrigin,
                                onToggleBookmark = vm::toggleBookmark,
                                onCopied = showToast,
                                contentPadding = innerPadding
                            )

                            SerGramTab.ENGINES -> EnginesScreen(
                                prefs = prefs,
                                grantsCatalog = state.grantsCatalog,
                                scannerMeta = state.repoMeta.scanner,
                                onSetFlag = vm::setEngineFlag,
                                onToggleGrantReviewed = vm::toggleGrantReviewed,
                                onCopied = showToast,
                                contentPadding = innerPadding
                            )

                            SerGramTab.RELEASES -> ReleasesScreen(
                                changelogs = state.changelogs,
                                prefs = prefs,
                                onSetLang = vm::setChangelogLang,
                                onSetThemeMode = vm::setThemeMode,
                                onSetAccentStyle = vm::setAccentStyle,
                                onSetNavBarStyle = vm::setNavBarStyle,
                                onSetCompactRows = vm::setCompactRows,
                                onResetAll = {
                                    vm.resetAllPreferences()
                                    showToast("Local settings reset to defaults")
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
