package com.sergram.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sergram.app.data.ChangelogLang
import com.sergram.app.data.ChangelogRelease
import com.sergram.app.data.NavBarStyle
import com.sergram.app.data.StoredPrefs
import com.sergram.app.telegram.UserProfile
import com.sergram.app.ui.components.GlassCard
import com.sergram.app.ui.components.SectionHeading
import com.sergram.app.ui.components.SerGramSwitchRow
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.theme.AccentStyle
import com.sergram.app.ui.theme.LocalSerGramColors
import com.sergram.app.ui.theme.ThemeMode

@Composable
fun ReleasesScreen(
    changelogs: List<ChangelogRelease>,
    prefs: StoredPrefs,
    currentUser: UserProfile?,
    onLogout: () -> Unit,
    onSetLang: (ChangelogLang) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentStyle: (AccentStyle) -> Unit,
    onSetNavBarStyle: (NavBarStyle) -> Unit,
    onSetCompactRows: (Boolean) -> Unit,
    onResetAll: () -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val ext = LocalSerGramColors.current
    var showPreferences by remember { mutableStateOf(true) }
    var expandedId by remember(changelogs) { mutableStateOf(changelogs.firstOrNull()?.id) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_updates"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (showPreferences) "Settings" else "What's New",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (showPreferences) "Account, theme and layout"
                        else "Latest improvements and updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!showPreferences) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChangelogLang.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.changelogLang == lang,
                                onClick = { onSetLang(lang) },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = showPreferences,
                    onClick = { showPreferences = true },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    label = { Text("Settings") }
                )
                SegmentedButton(
                    selected = !showPreferences,
                    onClick = { showPreferences = false },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    label = { Text("What's New") }
                )
            }
        }

        if (!showPreferences) {
            itemsIndexed(changelogs, key = { _, rel -> rel.id }) { index, release ->
                val isExpanded = expandedId == release.id
                val entries = if (prefs.changelogLang == ChangelogLang.UK) {
                    release.uk.ifEmpty { release.en }
                } else {
                    release.en.ifEmpty { release.uk }
                }

                GlassCard(onClick = { expandedId = if (isExpanded) null else release.id }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = release.date,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (index == 0) {
                                StatusPill(text = "Latest", color = ext.activeGreen)
                            }
                            Text(
                                text = "${entries.size} highlights",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isExpanded) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            entries.forEach { line ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeading(title = "Stay connected")
                Spacer(Modifier.height(8.dp))
                GlassCard {
                    LinkRow(
                        icon = Icons.Rounded.Send,
                        title = "Updates channel",
                        subtitle = "News and announcements",
                        onClick = { openUrl("https://t.me/SeerGram") }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    LinkRow(
                        icon = Icons.Rounded.NewReleases,
                        title = "Latest downloads",
                        subtitle = "Get the newest version of SerGram",
                        onClick = { openUrl("https://github.com/sersegmd/SerGram/releases") }
                    )
                }
            }
        } else {
            if (currentUser != null) {
                item {
                    SectionHeading(title = "Account")
                    Spacer(Modifier.height(8.dp))
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currentUser.fullName.firstOrNull()?.uppercase() ?: "S",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentUser.fullName.ifBlank { "Telegram user" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val subtitle = buildString {
                                    if (currentUser.username.isNotBlank()) append("@${currentUser.username}")
                                    if (currentUser.phone.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append("+${currentUser.phone.trimStart('+')}")
                                    }
                                }.ifBlank { "Connected" }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { confirmLogout = true },
                                modifier = Modifier.testTag("settings_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out",
                                    tint = ext.dangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Sign out", color = ext.dangerRed)
                            }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Accent color",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentStyle.entries.forEach { accent ->
                            FilterChip(
                                selected = prefs.accentStyle == accent,
                                onClick = { onSetAccentStyle(accent) },
                                label = { Text(accent.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Navigation style",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NavBarStyle.entries.forEach { style ->
                            FilterChip(
                                selected = prefs.navBarStyle == style,
                                onClick = { onSetNavBarStyle(style) },
                                label = { Text(style.label) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SerGramSwitchRow(
                        icon = Icons.Rounded.Compress,
                        title = "Compact layout",
                        subtitle = "Show cleaner rows with less text",
                        checked = prefs.compactRows,
                        onCheckedChange = onSetCompactRows
                    )
                }
            }

            item {
                GlassCard(onClick = { confirmReset = true }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ext.dangerRed.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = ext.dangerRed
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reset preferences",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.dangerRed
                            )
                            Text(
                                text = "Restore default settings, filters and saved items",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Sign out of SerGram?") },
            text = { Text("You will be disconnected from your account on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        onLogout()
                        confirmLogout = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.dangerRed)
                ) {
                    Text("Sign out")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Cancel") }
            }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all settings?") },
            text = { Text("Your saved choices, filters, theme and bookmarks will return to their defaults.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        confirmReset = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.dangerRed)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open link",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
