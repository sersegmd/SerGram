package com.sergram.app.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sergram.app.data.GrantsCatalog
import com.sergram.app.data.ScannerMeta
import com.sergram.app.data.StoredPrefs
import com.sergram.app.ui.components.GlassCard
import com.sergram.app.ui.components.SectionHeading
import com.sergram.app.ui.components.SerGramSwitchRow
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.components.tierColorFor
import com.sergram.app.ui.theme.LocalSerGramColors
import kotlinx.coroutines.delay

private enum class EngineSection(val label: String) {
    ENGINES("Engines"),
    GRANTS("JS Grants"),
    SCANNER("Scanner")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnginesScreen(
    prefs: StoredPrefs,
    grantsCatalog: GrantsCatalog,
    scannerMeta: ScannerMeta,
    onSetFlag: (String, Boolean) -> Unit,
    onToggleGrantReviewed: (String) -> Unit,
    onCopied: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val ext = LocalSerGramColors.current
    val clipboard = LocalClipboardManager.current
    var section by remember { mutableStateOf(EngineSection.ENGINES) }
    var showUnsafeDialog by remember { mutableStateOf(false) }
    var showDisableScannerDialog by remember { mutableStateOf(false) }

    val deviceAbis = remember { Build.SUPPORTED_ABIS.toList() }
    val primaryAbi = deviceAbis.firstOrNull().orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_engines"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Plugin Engines",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Dual JS/Python runtime, grants API v${grantsCatalog.pluginApi} & local scanner",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                EngineSection.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = section == item,
                        onClick = { section = item },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = EngineSection.entries.size
                        ),
                        label = { Text(item.label, maxLines = 1) }
                    )
                }
            }
        }

        when (section) {
            EngineSection.ENGINES -> {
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
                                        imageVector = Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text(
                                        text = "inugram",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "JavaScript & TypeScript · QuickJS runtime",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(
                                text = if (prefs.inugramEngineEnabled) "Enabled" else "Off",
                                color = if (prefs.inugramEngineEnabled) ext.activeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.Code,
                            title = "Enable inugram JS engine",
                            subtitle = "Sandboxed grant-gated JS plugins with inu CLI support",
                            checked = prefs.inugramEngineEnabled,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("inugram_engine", it) }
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
                                        imageVector = Icons.Rounded.Terminal,
                                        contentDescription = null,
                                        tint = ext.pluginViolet
                                    )
                                }
                                Column {
                                    Text(
                                        text = "exteraGram",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Python 3.11 · Elyx & Xposed hooks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(
                                text = if (prefs.exteraEngineEnabled) "Enabled" else "Off",
                                color = if (prefs.exteraEngineEnabled) ext.activeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.Terminal,
                            title = "Enable exteraGram Python engine",
                            subtitle = "Run Python, Elyx and DEX plugins alongside JS",
                            checked = prefs.exteraEngineEnabled,
                            accentColor = ext.pluginViolet,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("extera_engine", it) }
                        )
                    }
                }

                item {
                    SectionHeading(title = "Runtime & distribution")
                    Spacer(Modifier.height(8.dp))
                    GlassCard {
                        SerGramSwitchRow(
                            icon = Icons.Rounded.CloudDownload,
                            title = "Telegram mirror",
                            subtitle = "Download signed engines from @SeerGram first, GitHub fallback",
                            checked = prefs.telegramMirror,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("telegram_mirror", it) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.HealthAndSafety,
                            title = "Safe mode",
                            subtitle = "Disable all plugins at launch if a plugin crashes the app",
                            checked = prefs.safeMode,
                            accentColor = ext.cautionAmber,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("safe_mode", it) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.Tune,
                            title = "Compatibility mode",
                            subtitle = "Prevents hook failures by disabling ART Profile Saver",
                            checked = prefs.compatMode,
                            compact = prefs.compactRows,
                            onCheckedChange = { onSetFlag("compat_mode", it) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.GppMaybe,
                            title = "Unsafe mode",
                            subtitle = if (prefs.unsafeMode) {
                                "ON · All permission checks bypassed"
                            } else {
                                "Run plugins without permission restrictions"
                            },
                            checked = prefs.unsafeMode,
                            accentColor = ext.dangerRed,
                            compact = prefs.compactRows,
                            onCheckedChange = { enable ->
                                if (enable) showUnsafeDialog = true else onSetFlag("unsafe_mode", false)
                            }
                        )
                    }
                }

                item {
                    SectionHeading(title = "Access levels")
                    Spacer(Modifier.height(8.dp))
                    GlassCard {
                        AccessLevelRow("Isolated", "Only own menus, dialogs and settings. No messages, files or network.", ext.activeGreen)
                        Spacer(Modifier.height(10.dp))
                        AccessLevelRow("Limited", "You grant permissions one by one; the app enforces them.", ext.cautionAmber)
                        Spacer(Modifier.height(10.dp))
                        AccessLevelRow("Trusted", "Unlocks hooks — rewriting app code. Nothing below can be enforced.", ext.dangerRed)
                    }
                }
            }

            EngineSection.GRANTS -> {
                item {
                    GlassCard {
                        Text(
                            text = "Account-takeover guard",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Refused under every grant except unsafe.disableApiFiltering (${grantsCatalog.takeoverNames.size} methods + ${grantsCatalog.takeoverPrefixes.joinToString()} prefix).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            grantsCatalog.takeoverNames.take(8).forEach { method ->
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.dangerRed,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ext.dangerRed.copy(alpha = 0.12f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                items(grantsCatalog.grants, key = { it.name }) { grant ->
                    val reviewed = grant.name in prefs.reviewedGrants
                    GlassCard(onClick = { onToggleGrantReviewed(grant.name) }) {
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
                                        text = grant.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    StatusPill(
                                        text = grant.tier,
                                        color = tierColorFor(grant.tier)
                                    )
                                }
                                Text(
                                    text = grant.description.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (grant.scopes != "none") {
                                    Text(
                                        text = "Scope: ${grant.scopes}" +
                                            if (grant.values.isNotEmpty()) " (${grant.values.take(4).joinToString()})" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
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

            EngineSection.SCANNER -> {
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
                                            (if (prefs.scannerEnabled) ext.activeGreen else ext.dangerRed)
                                                .copy(alpha = 0.16f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (prefs.scannerEnabled) ext.activeGreen else ext.dangerRed
                                    )
                                }
                                Column {
                                    Text(
                                        text = "SerGram Scanner v${scannerMeta.version}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Isolated process · Pre-install risk analysis",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            StatusPill(
                                text = if (prefs.scannerEnabled) "Active" else "Removed",
                                color = if (prefs.scannerEnabled) ext.activeGreen else ext.dangerRed
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SerGramSwitchRow(
                            icon = Icons.Rounded.Security,
                            title = "Enable local plugin scanner",
                            subtitle = "Blocks critical findings before installing plugins",
                            badge = "FE151",
                            checked = prefs.scannerEnabled,
                            accentColor = ext.activeGreen,
                            onCheckedChange = { enable ->
                                if (enable) onSetFlag("scanner_enabled", true)
                                else showDisableScannerDialog = true
                            }
                        )
                    }
                }

                item {
                    GlassCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "This device ABIs: ${deviceAbis.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                item {
                    SectionHeading(title = "Pinned SHA-256 module digests")
                }

                items(scannerMeta.digests.entries.toList(), key = { it.key }) { (abi, digest) ->
                    val matchesDevice = abi == primaryAbi
                    GlassCard(
                        borderColor = if (matchesDevice) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else null
                    ) {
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
                                    text = abi,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (matchesDevice) {
                                    StatusPill(text = "Device match", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(digest))
                                    onCopied("Copied $abi SHA-256")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy digest",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = digest,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    clipboard.setText(AnnotatedString(digest))
                                    onCopied("Copied $abi SHA-256")
                                }
                                .padding(10.dp)
                        )
                    }
                }
            }
        }
    }

    if (showUnsafeDialog) {
        AlertDialog(
            onDismissRequest = { showUnsafeDialog = false },
            title = { Text("Enable unsafe mode?") },
            text = {
                Text(
                    "This removes every check between plugins and your data. A plugin will be able to read your chats, send messages as you, take your files and run native code with no restrictions whatsoever."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetFlag("unsafe_mode", true)
                        showUnsafeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.dangerRed)
                ) {
                    Text("Turn on anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnsafeDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDisableScannerDialog) {
        DisableScannerCountdownDialog(
            onConfirm = {
                onSetFlag("scanner_enabled", false)
                showDisableScannerDialog = false
            },
            onDismiss = { showDisableScannerDialog = false }
        )
    }
}

@Composable
private fun AccessLevelRow(name: String, description: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatusPill(text = name, color = color, modifier = Modifier.width(82.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DisableScannerCountdownDialog(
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
        title = { Text("Turn off SerGram Scanner?") },
        text = {
            Text(
                "Disabling the local scanner removes the module and skips pre-install risk checks for plugins. Critical findings will no longer be blocked."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = secondsLeft == 0,
                colors = ButtonDefaults.buttonColors(containerColor = ext.dangerRed)
            ) {
                Text(if (secondsLeft > 0) "Disable ($secondsLeft)" else "Disable & remove")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep enabled") }
        }
    )
}
