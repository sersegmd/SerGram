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
    val telegramMirror: Boolean = true,
    val safeMode: Boolean = false,
    val compatMode: Boolean = false,
    val unsafeMode: Boolean = false,
    val scannerEnabled: Boolean = true,
    val inugramEngineEnabled: Boolean = true,
    val exteraEngineEnabled: Boolean = false,
    val privacyStates: Map<String, Boolean> = SerGramDefaults.privacyToggles.associate { it.key to it.defaultEnabled },
    val bookmarkedFeatures: Set<String> = emptySet(),
    val reviewedGrants: Set<String> = emptySet(),
    val regexRules: List<RegexRule> = SerGramDefaults.defaultRegexRules
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_STYLE = stringPreferencesKey("accent_style")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val COMPACT_ROWS = booleanPreferencesKey("compact_rows")
        val CHANGELOG_LANG = stringPreferencesKey("changelog_lang")
        val TELEGRAM_MIRROR = booleanPreferencesKey("telegram_mirror")
        val SAFE_MODE = booleanPreferencesKey("safe_mode")
        val COMPAT_MODE = booleanPreferencesKey("compat_mode")
        val UNSAFE_MODE = booleanPreferencesKey("unsafe_mode")
        val SCANNER_ENABLED = booleanPreferencesKey("scanner_enabled")
        val INUGRAM_ENGINE = booleanPreferencesKey("inugram_engine")
        val EXTERA_ENGINE = booleanPreferencesKey("extera_engine")
        val BOOKMARKS = stringSetPreferencesKey("bookmarks")
        val REVIEWED_GRANTS = stringSetPreferencesKey("reviewed_grants")
        val REGEX_RULES = stringPreferencesKey("regex_rules")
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
            telegramMirror = prefs[Keys.TELEGRAM_MIRROR] ?: true,
            safeMode = prefs[Keys.SAFE_MODE] ?: false,
            compatMode = prefs[Keys.COMPAT_MODE] ?: false,
            unsafeMode = prefs[Keys.UNSAFE_MODE] ?: false,
            scannerEnabled = prefs[Keys.SCANNER_ENABLED] ?: true,
            inugramEngineEnabled = prefs[Keys.INUGRAM_ENGINE] ?: true,
            exteraEngineEnabled = prefs[Keys.EXTERA_ENGINE] ?: false,
            privacyStates = privacyMap,
            bookmarkedFeatures = prefs[Keys.BOOKMARKS] ?: emptySet(),
            reviewedGrants = prefs[Keys.REVIEWED_GRANTS] ?: emptySet(),
            regexRules = decodeRegexRules(prefs[Keys.REGEX_RULES]) ?: SerGramDefaults.defaultRegexRules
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

    suspend fun toggleGrantReviewed(grantName: String) {
        context.sergramDataStore.edit { prefs ->
            val current = prefs[Keys.REVIEWED_GRANTS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(grantName)) current.remove(grantName)
            prefs[Keys.REVIEWED_GRANTS] = current
        }
    }

    suspend fun setEngineFlag(flag: String, value: Boolean) {
        context.sergramDataStore.edit { prefs ->
            when (flag) {
                "telegram_mirror" -> prefs[Keys.TELEGRAM_MIRROR] = value
                "safe_mode" -> prefs[Keys.SAFE_MODE] = value
                "compat_mode" -> prefs[Keys.COMPAT_MODE] = value
                "unsafe_mode" -> prefs[Keys.UNSAFE_MODE] = value
                "scanner_enabled" -> prefs[Keys.SCANNER_ENABLED] = value
                "inugram_engine" -> prefs[Keys.INUGRAM_ENGINE] = value
                "extera_engine" -> prefs[Keys.EXTERA_ENGINE] = value
            }
        }
    }

    suspend fun saveRegexRules(rules: List<RegexRule>) {
        context.sergramDataStore.edit { it[Keys.REGEX_RULES] = encodeRegexRules(rules) }
    }

    suspend fun resetAll() {
        context.sergramDataStore.edit { it.clear() }
    }

    private fun encodeRegexRules(rules: List<RegexRule>): String {
        val arr = JSONArray()
        rules.forEach { rule ->
            arr.put(
                JSONObject()
                    .put("id", rule.id)
                    .put("name", rule.name)
                    .put("pattern", rule.pattern)
                    .put("mode", rule.mode.name)
                    .put("enabled", rule.enabled)
            )
        }
        return arr.toString()
    }

    private fun decodeRegexRules(raw: String?): List<RegexRule>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RegexRule(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            pattern = o.getString("pattern"),
                            mode = runCatching { RegexActionMode.valueOf(o.getString("mode")) }
                                .getOrDefault(RegexActionMode.CLEAN),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrNull()
    }
}
