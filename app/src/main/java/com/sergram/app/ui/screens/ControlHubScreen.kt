package com.sergram.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sergram.app.R
import com.sergram.app.data.FilterActionMode
import com.sergram.app.data.SerGramDefaults
import com.sergram.app.data.StoredPrefs
import com.sergram.app.ui.components.GlassCard
import com.sergram.app.ui.components.MessageFiltersSheet
import com.sergram.app.ui.components.MetricBadge
import com.sergram.app.ui.components.SectionHeading
import com.sergram.app.ui.components.SerGramSwitchRow
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.theme.LocalSerGramColors

@Composable
fun ControlHubScreen(
    prefs: StoredPrefs,
    totalFeatures: Int,
    onTogglePrivacy: (String, Boolean) -> Unit,
    onAddFilterRule: (String, String, FilterActionMode) -> Unit,
    onToggleFilterRule: (String) -> Unit,
    onDeleteFilterRule: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenAddons: () -> Unit,
    onOpenUpdates: () -> Unit,
    contentPadding: PaddingValues
) {
    val ext = LocalSerGramColors.current
    var showFilterSheet by remember { mutableStateOf(false) }

    val enabledPrivacyCount = remember(prefs.privacyStates) {
        prefs.privacyStates.values.count { it }
    }
    val ghostOn = prefs.privacyStates["ghost_mode"] == true

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_home"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ext.heroTop, ext.glassSurface)
                        )
                    )
                    .border(1.dp, ext.glassBorder, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.sergram_logo),
                            contentDescription = "SerGram logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "SerGram",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                StatusPill(
                                    text = if (ghostOn) "Ghost" else "Ready",
                                    color = if (ghostOn) ext.pluginViolet else ext.activeGreen
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Your Telegram. Your Rules.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricBadge(
                            value = "$totalFeatures",
                            label = "Features",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            value = "$enabledPrivacyCount/${SerGramDefaults.privacyToggles.size}",
                            label = "Privacy on",
                            color = if (ghostOn) ext.pluginViolet else ext.activeGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            value = if (prefs.safetyProtection) "Protected" else "Paused",
                            label = "Safety",
                            color = if (prefs.safetyProtection) ext.activeGreen else ext.cautionAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            SectionHeading(title = "Browse by category")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.Shield,
                        title = "Privacy",
                        subtitle = "Ghost & history",
                        tint = ext.pluginViolet,
                        onClick = { onOpenCategory("Privacy") },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Rounded.LockOpen,
                        title = "Freedom",
                        subtitle = "Save & share",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onOpenCategory("Freedom & Access") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.Translate,
                        title = "Translation",
                        subtitle = "Chats & voice",
                        tint = ext.inheritedCyan,
                        onClick = { onOpenCategory("Translation") },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Rounded.Palette,
                        title = "Appearance",
                        subtitle = "Style & layout",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = { onOpenCategory("Appearance") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SectionHeading(
                title = "Privacy & Protection",
                trailing = {
                    StatusPill(
                        text = if (ghostOn) "Ghost active" else "Standard",
                        color = if (ghostOn) ext.pluginViolet else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
            Spacer(Modifier.height(10.dp))
            GlassCard {
                SerGramDefaults.privacyToggles.forEachIndexed { index, def ->
                    val checked = prefs.privacyStates[def.key] ?: def.defaultEnabled
                    val accent = when (def.key) {
                        "ghost_mode" -> ext.pluginViolet
                        "adblock" -> ext.activeGreen
                        "allow_screenshots", "protected_chats" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    SerGramSwitchRow(
                        icon = iconForToggle(def.key),
                        title = def.title,
                        subtitle = def.subtitle,
                        checked = checked,
                        accentColor = accent,
                        compact = prefs.compactRows,
                        onCheckedChange = { onTogglePrivacy(def.key, it) }
                    )
                    if (index < SerGramDefaults.privacyToggles.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(start = 52.dp)
                        )
                    }
                }
            }
        }

        item {
            GlassCard(
                onClick = { showFilterSheet = true },
                modifier = Modifier.testTag("open_message_filters")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ext.cautionAmber.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = null,
                            tint = ext.cautionAmber,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Message Filters",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${prefs.filterRules.count { it.enabled }} active · Tap to customize & preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile(
                    icon = Icons.Rounded.Extension,
                    title = "Add-ons",
                    subtitle = if (prefs.safetyProtection) "Safety checks on" else "Safety paused",
                    tint = ext.pluginViolet,
                    onClick = onOpenAddons,
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Rounded.NewReleases,
                    title = "What's New",
                    subtitle = "Latest improvements",
                    tint = ext.activeGreen,
                    onClick = onOpenUpdates,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showFilterSheet) {
        MessageFiltersSheet(
            rules = prefs.filterRules,
            onToggleRule = onToggleFilterRule,
            onDeleteRule = onDeleteFilterRule,
            onAddRule = onAddFilterRule,
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSerGramColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ext.glassSurface)
            .border(1.dp, ext.glassBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun iconForToggle(key: String): ImageVector = when (key) {
    "ghost_mode" -> Icons.Rounded.VisibilityOff
    "anti_delete" -> Icons.Rounded.DeleteSweep
    "allow_screenshots" -> Icons.Rounded.Screenshot
    "adblock" -> Icons.Rounded.Block
    "protected_chats" -> Icons.Rounded.LockOpen
    "strip_metadata" -> Icons.Rounded.PhotoLibrary
    "force_relay" -> Icons.Rounded.PhoneInTalk
    "zalgo_filter" -> Icons.Rounded.TextFields
    else -> Icons.Rounded.AutoAwesome
}
