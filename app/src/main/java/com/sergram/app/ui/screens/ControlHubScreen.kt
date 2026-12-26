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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FilterAlt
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
import com.sergram.app.data.RegexActionMode
import com.sergram.app.data.RepoMeta
import com.sergram.app.data.SerGramDefaults
import com.sergram.app.data.StoredPrefs
import com.sergram.app.ui.components.GlassCard
import com.sergram.app.ui.components.MetricBadge
import com.sergram.app.ui.components.RegexTesterSheet
import com.sergram.app.ui.components.SectionHeading
import com.sergram.app.ui.components.SerGramSwitchRow
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.theme.LocalSerGramColors

@Composable
fun ControlHubScreen(
    prefs: StoredPrefs,
    repoMeta: RepoMeta,
    totalFeatures: Int,
    activeFeatures: Int,
    onTogglePrivacy: (String, Boolean) -> Unit,
    onAddRegexRule: (String, String, RegexActionMode) -> Unit,
    onToggleRegexRule: (String) -> Unit,
    onDeleteRegexRule: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenEngines: () -> Unit,
    onOpenReleases: () -> Unit,
    contentPadding: PaddingValues
) {
    val ext = LocalSerGramColors.current
    var showRegexSheet by remember { mutableStateOf(false) }

    val enabledPrivacyCount = remember(prefs.privacyStates) {
        prefs.privacyStates.values.count { it }
    }
    val ghostOn = prefs.privacyStates["ghost_mode"] == true

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_hub"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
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
                                    text = "v${repoMeta.versionName}",
                                    color = MaterialTheme.colorScheme.primary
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
                            label = "$activeFeatures active",
                            color = ext.activeGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            value = "${repoMeta.totalPatches}",
                            label = "Patches",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadge(
                            value = "$enabledPrivacyCount/${SerGramDefaults.privacyToggles.size}",
                            label = if (ghostOn) "Ghost ON" else "Privacy",
                            color = if (ghostOn) ext.pluginViolet else ext.cautionAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick-access Category Tiles
        item {
            SectionHeading(title = "Settings → SerGram")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.Shield,
                        title = "Privacy",
                        subtitle = "Ghost & archive",
                        tint = ext.pluginViolet,
                        onClick = { onOpenCategory("privacy & protection") },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Rounded.LockOpen,
                        title = "Unlocks",
                        subtitle = "Protected chats",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onOpenCategory("unlocks & restrictions") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.Translate,
                        title = "Translation & AI",
                        subtitle = "Offline & LLM",
                        tint = ext.inheritedCyan,
                        onClick = { onOpenCategory("translation & ai") },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Rounded.Palette,
                        title = "Appearance",
                        subtitle = "Glass & tabs",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = { onOpenCategory("appearance & customization") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Interactive Privacy & Protection Controls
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
                    val icon = iconForToggle(def.key)
                    val accent = when (def.key) {
                        "ghost_mode" -> ext.pluginViolet
                        "adblock" -> ext.activeGreen
                        "allow_screenshots", "protected_chats" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    SerGramSwitchRow(
                        icon = icon,
                        title = def.title,
                        subtitle = def.subtitle,
                        badge = def.featureId,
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

        // Live Regex Filter Tester CTA
        item {
            GlassCard(
                onClick = { showRegexSheet = true },
                modifier = Modifier.testTag("open_regex_tester")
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
                            imageVector = Icons.Rounded.FilterAlt,
                            contentDescription = null,
                            tint = ext.cautionAmber,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Regex Filter & Text Cleaner",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(text = "FE013", color = ext.cautionAmber)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${prefs.regexRules.count { it.enabled }} active rules · Tap to test live matching & edit",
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

        // Shortcuts to Engines & Releases
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile(
                    icon = Icons.Rounded.Extension,
                    title = "Plugin Engines",
                    subtitle = if (prefs.scannerEnabled) "Scanner v${repoMeta.scanner.version} ON" else "Scanner OFF",
                    tint = ext.pluginViolet,
                    onClick = onOpenEngines,
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Rounded.NewReleases,
                    title = "What's New",
                    subtitle = "EN / UK changelog",
                    tint = ext.activeGreen,
                    onClick = onOpenReleases,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showRegexSheet) {
        RegexTesterSheet(
            rules = prefs.regexRules,
            onToggleRule = onToggleRegexRule,
            onDeleteRule = onDeleteRegexRule,
            onAddRule = onAddRegexRule,
            onDismiss = { showRegexSheet = false }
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
