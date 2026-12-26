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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.sergram.app.telegram.ArchiveEntry
import com.sergram.app.telegram.ArchiveEntryType
import com.sergram.app.telegram.TextTools
import com.sergram.app.ui.components.GlassCard
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.theme.LocalSerGramColors

private enum class ArchiveFilter(val label: String) {
    ALL("All"),
    DELETED("Deleted"),
    EDITED("Edited")
}

@Composable
fun ArchiveScreen(
    entries: List<ArchiveEntry>,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    onCopied: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val ext = LocalSerGramColors.current
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ArchiveFilter.ALL) }
    var confirmClear by remember { mutableStateOf(false) }

    val visible = remember(entries, query, filter) {
        val q = query.trim().lowercase()
        entries.filter { e ->
            val matchType = when (filter) {
                ArchiveFilter.ALL -> true
                ArchiveFilter.DELETED -> e.type == ArchiveEntryType.DELETED
                ArchiveFilter.EDITED -> e.type == ArchiveEntryType.EDITED
            }
            val matchQuery = q.isEmpty() ||
                e.chatTitle.lowercase().contains(q) ||
                e.senderName.lowercase().contains(q) ||
                e.originalText.lowercase().contains(q) ||
                e.updatedText.orEmpty().lowercase().contains(q)
            matchType && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_archive"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Saved History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Deleted messages & edits kept privately on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (entries.isNotEmpty()) {
                    IconButton(onClick = { confirmClear = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear history",
                            tint = ext.dangerRed
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search deleted or edited messages...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArchiveFilter.entries.forEach { f ->
                    val count = when (f) {
                        ArchiveFilter.ALL -> entries.size
                        ArchiveFilter.DELETED -> entries.count { it.type == ArchiveEntryType.DELETED }
                        ArchiveFilter.EDITED -> entries.count { it.type == ArchiveEntryType.EDITED }
                    }
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text("${f.label} ($count)") }
                    )
                }
            }
        }

        if (visible.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Nothing saved yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Whenever someone deletes or edits a message in your chats, it will be saved here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(visible, key = { it.id }) { entry ->
                val isDeleted = entry.type == ArchiveEntryType.DELETED
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            StatusPill(
                                text = if (isDeleted) "Deleted" else "Edited",
                                color = if (isDeleted) ext.dangerRed else ext.cautionAmber
                            )
                            Text(
                                text = entry.chatTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = TextTools.formatTimestamp(entry.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = entry.senderName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(10.dp)
                    ) {
                        if (!isDeleted && entry.updatedText != null) {
                            val diff = remember(entry.originalText, entry.updatedText) {
                                TextTools.computeWordDiff(entry.originalText, entry.updatedText)
                            }
                            Text(
                                text = buildAnnotatedString {
                                    diff.forEachIndexed { idx, tok ->
                                        if (idx > 0) append(" ")
                                        when (tok.kind) {
                                            TextTools.DiffKind.SAME -> append(tok.text)
                                            TextTools.DiffKind.ADDED -> withStyle(
                                                SpanStyle(
                                                    color = ext.activeGreen,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            ) { append(tok.text) }
                                            TextTools.DiffKind.REMOVED -> withStyle(
                                                SpanStyle(
                                                    color = ext.dangerRed,
                                                    textDecoration = TextDecoration.LineThrough
                                                )
                                            ) { append(tok.text) }
                                        }
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Text(
                                text = entry.originalText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = {
                                val text = entry.updatedText ?: entry.originalText
                                clipboard.setText(AnnotatedString(text))
                                onCopied("Copied saved message")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onRemove(entry.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear saved history?") },
            text = { Text("All saved deleted messages and edit revisions on this device will be removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll()
                        confirmClear = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.dangerRed)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}
