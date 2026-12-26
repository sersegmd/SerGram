package com.sergram.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sergram.app.ui.theme.AccentStyle
import com.sergram.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.sergramDataStore: DataStore<Preferences> by preferencesDataStore(name = "sergram_prefs")

data class StoredPrefs(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentStyle: AccentStyle = AccentStyle.SAPPHIRE,
    val navBarStyle: NavBarStyle = NavBarStyle.FLOATING_PILL,
    val compactRows: Boolean = false,
    val changelogLang: ChangelogLang = ChangelogLang.EN,
    val mirrorDownloads: Boolean = true,
    val safeMode: Boolean = false,
    val smoothMode: Boolean = false,
    val fullAccess: Boolean = false,
    val safetyProtection: Boolean = true,
    val standardAddonsEnabled: Boolean = true,
    val extendedAddonsEnabled: Boolean = false,
    val privacyStates: Map<String, Boolean> = SerGramDefaults.privacyToggles.associate { it.key to it.defaultEnabled },
    val bookmarkedFeatures: Set<String> = emptySet(),
    val reviewedPermissions: Set<String> = emptySet(),
    val filterRules: List<MessageFilterRule> = SerGramDefaults.defaultFilterRules
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_STYLE = stringPreferencesKey("accent_style")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val COMPACT_ROWS = booleanPreferencesKey("compact_rows")
        val CHANGELOG_LANG = stringPreferencesKey("changelog_lang")
        val MIRROR_DOWNLOADS = booleanPreferencesKey("mirror_downloads")
        val SAFE_MODE = booleanPreferencesKey("safe_mode")
        val SMOOTH_MODE = booleanPreferencesKey("smooth_mode")
        val FULL_ACCESS = booleanPreferencesKey("full_access")
        val SAFETY_PROTECTION = booleanPreferencesKey("safety_protection")
        val STANDARD_ADDONS = booleanPreferencesKey("standard_addons")
        val EXTENDED_ADDONS = booleanPreferencesKey("extended_addons")
        val BOOKMARKS = stringSetPreferencesKey("bookmarks")
        val REVIEWED_PERMISSIONS = stringSetPreferencesKey("reviewed_permissions")
        val FILTER_RULES = stringPreferencesKey("filter_rules")
    }

    val prefsFlow: Flow<StoredPrefs> = context.sergramDataStore.data.map { prefs ->
        val privacyMap = SerGramDefaults.privacyToggles.associate { def ->
            def.key to (prefs[booleanPreferencesKey("privacy_${def.key}")] ?: def.defaultEnabled)
        }
        StoredPrefs(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            accentStyle = prefs[Keys.ACCENT_STYLE]?.let { runCatching { AccentStyle.valueOf(it) }.getOrNull() } ?: AccentStyle.SAPPHIRE,
            navBarStyle = prefs[Keys.NAV_BAR_STYLE]?.let { runCatching { NavBarStyle.valueOf(it) }.getOrNull() } ?: NavBarStyle.FLOATING_PILL,
            compactRows = prefs[Keys.COMPACT_ROWS] ?: false,
            changelogLang = if (prefs[Keys.CHANGELOG_LANG] == "uk") ChangelogLang.UK else ChangelogLang.EN,
            mirrorDownloads = prefs[Keys.MIRROR_DOWNLOADS] ?: true,
            safeMode = prefs[Keys.SAFE_MODE] ?: false,
            smoothMode = prefs[Keys.SMOOTH_MODE] ?: false,
            fullAccess = prefs[Keys.FULL_ACCESS] ?: false,
            safetyProtection = prefs[Keys.SAFETY_PROTECTION] ?: true,
            standardAddonsEnabled = prefs[Keys.STANDARD_ADDONS] ?: true,
            extendedAddonsEnabled = prefs[Keys.EXTENDED_ADDONS] ?: false,
            privacyStates = privacyMap,
            bookmarkedFeatures = prefs[Keys.BOOKMARKS] ?: emptySet(),
            reviewedPermissions = prefs[Keys.REVIEWED_PERMISSIONS] ?: emptySet(),
            filterRules = decodeFilterRules(prefs[Keys.FILTER_RULES]) ?: SerGramDefaults.defaultFilterRules
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sergramDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentStyle(style: AccentStyle) {
        context.sergramDataStore.edit { it[Keys.ACCENT_STYLE] = style.name }
    }

    suspend fun setNavBarStyle(style: NavBarStyle) {
        context.sergramDataStore.edit { it[Keys.NAV_BAR_STYLE] = style.name }
    }

    suspend fun setCompactRows(value: Boolean) {
        context.sergramDataStore.edit { it[Keys.COMPACT_ROWS] = value }
    }

    suspend fun setChangelogLang(lang: ChangelogLang) {
        context.sergramDataStore.edit { it[Keys.CHANGELOG_LANG] = lang.code }
    }

    suspend fun setPrivacyToggle(key: String, value: Boolean) {
        context.sergramDataStore.edit { it[booleanPreferencesKey("privacy_$key")] = value }
    }

    suspend fun toggleBookmark(featureId: String) {
        context.sergramDataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(featureId)) current.remove(featureId)
            prefs[Keys.BOOKMARKS] = current
        }
    }

    suspend fun togglePermissionReviewed(permissionId: String) {
        context.sergramDataStore.edit { prefs ->
            val current = prefs[Keys.REVIEWED_PERMISSIONS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(permissionId)) current.remove(permissionId)
            prefs[Keys.REVIEWED_PERMISSIONS] = current
        }
    }

    suspend fun setAddonFlag(flag: String, value: Boolean) {
        context.sergramDataStore.edit { prefs ->
            when (flag) {
                "mirror_downloads" -> prefs[Keys.MIRROR_DOWNLOADS] = value
                "safe_mode" -> prefs[Keys.SAFE_MODE] = value
                "smooth_mode" -> prefs[Keys.SMOOTH_MODE] = value
                "full_access" -> prefs[Keys.FULL_ACCESS] = value
                "safety_protection" -> prefs[Keys.SAFETY_PROTECTION] = value
                "standard_addons" -> prefs[Keys.STANDARD_ADDONS] = value
                "extended_addons" -> prefs[Keys.EXTENDED_ADDONS] = value
            }
        }
    }

    suspend fun saveFilterRules(rules: List<MessageFilterRule>) {
        context.sergramDataStore.edit { it[Keys.FILTER_RULES] = encodeFilterRules(rules) }
    }

    suspend fun resetAll() {
        context.sergramDataStore.edit { it.clear() }
    }

    private fun encodeFilterRules(rules: List<MessageFilterRule>): String {
        val arr = JSONArray()
        rules.forEach { rule ->
            arr.put(
                JSONObject()
                    .put("id", rule.id)
                    .put("name", rule.name)
                    .put("phrase", rule.phrase)
                    .put("mode", rule.mode.name)
                    .put("enabled", rule.enabled)
            )
        }
        return arr.toString()
    }

    private fun decodeFilterRules(raw: String?): List<MessageFilterRule>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        MessageFilterRule(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            phrase = o.getString("phrase"),
                            mode = runCatching { FilterActionMode.valueOf(o.getString("mode")) }
                                .getOrDefault(FilterActionMode.REMOVE),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrNull()
    }
}
