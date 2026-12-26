package com.sergram.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sergram.app.data.PermissionItem
import com.sergram.app.data.StoredPrefs
import com.sergram.app.ui.components.GlassCard
import com.sergram.app.ui.components.SectionHeading
import com.sergram.app.ui.components.SerGramSwitchRow
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.components.tierColorFor
import com.sergram.app.ui.theme.LocalSerGramColors
import kotlinx.coroutines.delay

private enum class AddonSection(val label: String) {
    ADDONS("Add-ons"),
    PERMISSIONS("Permissions"),
    SAFETY("Safety")
}

@Composable
fun EnginesScreen(
    prefs: StoredPrefs,
    permissions: List<PermissionItem>,
    onSetFlag: (String, Boolean) -> Unit,
    onTogglePermissionReviewed: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val ext = LocalSerGramColors.current
    var section by remember { mutableStateOf(AddonSection.ADDONS) }
    var showFullAccessDialog by remember { mutableStateOf(false) }
    var showDisableSafetyDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_addons"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Add-ons & Safety",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Personalize your experience while staying in control",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AddonSection.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = section == item,
                        onClick = { section = item },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AddonSection.entries.size
                        ),
                        label = { Text(item.label, maxLines = 1) }
                    )
                }
            }
        }

        when (section) {
            AddonSection.ADDONS -> {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Extension,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Standard Add-ons",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Lightweight tools for menus, filters and shortcuts",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(
                                text = if (prefs.standardAddonsEnabled) "On" else "Off",
                                color = if (prefs.standardAddonsEnabled) ext.activeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.Extension,
                            title = "Enable standard add-ons",
                            subtitle = "Always protected by individual permission controls",
                            checked = prefs.standardAddonsEnabled,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("standard_addons", it) }
                        )
                    }
                }

                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ext.pluginViolet.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = ext.pluginViolet
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Extended Add-ons",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Extra visual tweaks, themes and community packs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(
                                text = if (prefs.extendedAddonsEnabled) "On" else "Off",
                                color = if (prefs.extendedAddonsEnabled) ext.activeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Enable extended add-ons",
                            subtitle = "Optional community extensions alongside standard ones",
                            checked = prefs.extendedAddonsEnabled,
                            accentColor = ext.pluginViolet,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("extended_addons", it) }
                        )
                    }
                }

                item {
                    SectionHeading(title = "Downloads & stability")
                    Spacer(Modifier.height(8.dp))
                    GlassCard {
                        SerGramSwitchRow(
                            icon = Icons.Rounded.CloudDownload,
                            title = "Fast channel downloads",
                            subtitle = "Fetch updates from the official channel first",
                            checked = prefs.mirrorDownloads,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("mirror_downloads", it) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.HealthAndSafety,
                            title = "Safe mode",
                            subtitle = "Pause all add-ons if anything slows down the app",
                            checked = prefs.safeMode,
                            accentColor = ext.cautionAmber,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("safe_mode", it) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.Tune,
                            title = "Smooth compatibility",
                            subtitle = "Extra stability safeguards across devices",
                            checked = prefs.smoothMode,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("smooth_mode", it) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.GppMaybe,
                            title = "Full access mode",
                            subtitle = if (prefs.fullAccess) {
                                "On · Trusted add-ons run without limits"
                            } else {
                                "Allow only extensions you fully trust"
                            },
                            checked = prefs.fullAccess,
                            accentColor = ext.dangerRed,
                            compact = prefs.compactRows,
                            onCheckedChange = { enable ->
                                if (enable) showFullAccessDialog = true else onSetFlag("full_access", false)
                            }
                        )
                    }
                }

                item {
                    SectionHeading(title = "Trust levels")
                    Spacer(Modifier.height(8.dp))
                    GlassCard {
                        TrustLevelRow("Basic", "Own menus and settings only. No access to chats or files.", ext.activeGreen)
                        Spacer(Modifier.height(10.dp))
                        TrustLevelRow("Guided", "You approve each permission one at a time.", ext.cautionAmber)
                        Spacer(Modifier.height(10.dp))
                        TrustLevelRow("Full Trust", "Broad control for extensions from authors you know.", ext.dangerRed)
                    }
                }
            }

            AddonSection.PERMISSIONS -> {
                item {
                    GlassCard {
                        Text(
                            text = "Account safety lock",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Sensitive account actions like login sessions, passkeys, phone changes and deletion are always protected and blocked from add-ons.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(permissions, key = { it.id }) { perm ->
                    val reviewed = perm.id in prefs.reviewedPermissions
                    GlassCard(onClick = { onTogglePermissionReviewed(perm.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = perm.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    StatusPill(
                                        text = perm.tier,
                                        color = tierColorFor(perm.tier)
                                    )
                                }
                                Text(
                                    text = perm.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (reviewed) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Reviewed",
                                    tint = ext.activeGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            AddonSection.SAFETY -> {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            (if (prefs.safetyProtection) ext.activeGreen else ext.dangerRed)
                                                .copy(alpha = 0.16f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (prefs.safetyProtection) ext.activeGreen else ext.dangerRed
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Safety Protection",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Automatic checks before any add-on is enabled",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(
                                text = if (prefs.safetyProtection) "Active" else "Paused",
                                color = if (prefs.safetyProtection) ext.activeGreen else ext.dangerRed
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.Security,
                            title = "Keep safety checks enabled",
                            subtitle = "Automatically blocks risky behavior before installation",
                            checked = prefs.safetyProtection,
                            accentColor = ext.activeGreen,
                            onCheckedChange = { enable ->
                                if (enable) onSetFlag("safety_protection", true)
                                else showDisableSafetyDialog = true
                            }
                        )
                    }
                }

                item {
                    SectionHeading(title = "Protection summary")
                    Spacer(Modifier.height(8.dp))
                    GlassCard {
                        SafetySummaryRow(
                            title = "Verified downloads",
                            subtitle = "Every update is checked automatically before installing",
                            color = ext.activeGreen
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        SafetySummaryRow(
                            title = "Isolated privacy guard",
                            subtitle = "Your login and personal chats stay shielded by default",
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        SafetySummaryRow(
                            title = "Optimized for your device",
                            subtitle = "Smooth performance tuned automatically for this phone",
                            color = ext.pluginViolet
                        )
                    }
                }
            }
        }
    }

    if (showFullAccessDialog) {
        AlertDialog(
            onDismissRequest = { showFullAccessDialog = false },
            title = { Text("Enable full access?") },
            text = {
                Text(
                    "This removes safety checks for add-ons. Only turn it on if you completely trust everything you install."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetFlag("full_access", true)
                        showFullAccessDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.dangerRed)
                ) {
                    Text("Turn on")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFullAccessDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDisableSafetyDialog) {
        DisableSafetyCountdownDialog(
            onConfirm = {
                onSetFlag("safety_protection", false)
                showDisableSafetyDialog = false
            },
            onDismiss = { showDisableSafetyDialog = false }
        )
    }
}

@Composable
private fun TrustLevelRow(name: String, description: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatusPill(text = name, color = color, modifier = Modifier.width(88.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SafetySummaryRow(title: String, subtitle: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DisableSafetyCountdownDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSerGramColors.current
    var secondsLeft by remember { mutableIntStateOf(10) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft--
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pause safety checks?") },
        text = {
            Text(
                "Turning this off skips automatic checks before enabling new add-ons. We recommend keeping it on."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = secondsLeft == 0,
                colors = ButtonDefaults.buttonColors(containerColor = ext.dangerRed)
            ) {
                Text(if (secondsLeft > 0) "Pause ($secondsLeft)" else "Pause checks")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep protected") }
        }
    )
}
