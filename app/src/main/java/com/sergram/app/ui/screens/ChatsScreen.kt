package com.sergram.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sergram.app.data.StoredPrefs
import com.sergram.app.telegram.ChatKind
import com.sergram.app.telegram.ChatSummary
import com.sergram.app.telegram.TextTools
import com.sergram.app.ui.components.GlassCard
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.theme.LocalSerGramColors

private enum class ChatFolderFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    PEOPLE("People"),
    GROUPS("Groups"),
    CHANNELS("Channels")
}

@Composable
fun ChatsScreen(
    chats: List<ChatSummary>,
    connectionLabel: String,
    prefs: StoredPrefs,
    onOpenChat: (ChatSummary) -> Unit,
    onToggleGhost: () -> Unit,
    onRefresh: () -> Unit,
    onMarkReadLocal: (Long) -> Unit,
    contentPadding: PaddingValues
) {
    val ext = LocalSerGramColors.current
    var query by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf(ChatFolderFilter.ALL) }

    val ghostOn = prefs.privacyStates["ghost_mode"] == true
    val blurPreviews = prefs.privacyStates["hide_preview_spoiler"] == true
    val applyFilters = prefs.privacyStates["adblock"] != false
    val cleanZalgo = prefs.privacyStates["zalgo_filter"] != false
    val unreadFirst = prefs.privacyStates["unread_first"] == true

    val visibleChats = remember(chats, query, folder, unreadFirst, applyFilters, prefs.filterRules) {
        val q = query.trim().lowercase()
        val filtered = chats.filter { chat ->
            val matchFolder = when (folder) {
                ChatFolderFilter.ALL -> true
                ChatFolderFilter.UNREAD -> chat.unreadCount > 0
                ChatFolderFilter.PEOPLE -> chat.kind == ChatKind.PRIVATE || chat.kind == ChatKind.SECRET
                ChatFolderFilter.GROUPS -> chat.kind == ChatKind.GROUP
                ChatFolderFilter.CHANNELS -> chat.kind == ChatKind.CHANNEL
            }
            val matchQuery = q.isEmpty() ||
                chat.title.lowercase().contains(q) ||
                chat.lastMessage.lowercase().contains(q)
            val notHidden = if (applyFilters) {
                !TextTools.applyFilters(chat.lastMessage, prefs.filterRules).hidden
            } else true
            matchFolder && matchQuery && notHidden
        }
        if (unreadFirst) {
            filtered.sortedWith(
                compareByDescending<ChatSummary> { it.isPinned }
                    .thenByDescending { it.unreadCount > 0 }
                    .thenByDescending { it.order }
            )
        } else {
            filtered
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_chats"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Chats",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (ghostOn) {
                            StatusPill(text = "Ghost", color = ext.pluginViolet)
                        }
                    }
                    Text(
                        text = connectionLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (connectionLabel == "Connected") ext.activeGreen
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleGhost) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = "Toggle Ghost mode",
                            tint = if (ghostOn) ext.pluginViolet else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh chats",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search chats and messages...") },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chats_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChatFolderFilter.entries) { f ->
                    val unreadTotal = if (f == ChatFolderFilter.UNREAD) chats.count { it.unreadCount > 0 } else 0
                    FilterChip(
                        selected = folder == f,
                        onClick = { folder = f },
                        label = {
                            Text(if (unreadTotal > 0) "${f.label} ($unreadTotal)" else f.label)
                        }
                    )
                }
            }
        }

        if (visibleChats.isEmpty()) {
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
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (query.isNotBlank()) "No chats match your search" else "Your chats will appear here",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (query.isNotBlank()) "Try a different keyword or folder." else "Tap refresh to sync recent conversations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(visibleChats, key = { it.id }) { chat ->
                val rawPreview = if (cleanZalgo) TextTools.cleanZalgo(chat.lastMessage) else chat.lastMessage
                val filteredPreview = if (applyFilters) TextTools.applyFilters(rawPreview, prefs.filterRules).text else rawPreview
                val shownPreview = when {
                    blurPreviews -> "••••••••••••••••"
                    filteredPreview.isBlank() -> "No messages yet"
                    else -> filteredPreview
                }

                GlassCard(onClick = { onOpenChat(chat) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChatAvatar(title = chat.title, kind = chat.kind)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (chat.kind == ChatKind.SECRET) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = ext.activeGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = chat.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (chat.isMuted) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsOff,
                                            contentDescription = "Muted",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = TextTools.formatTimestamp(chat.lastTimestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (chat.unreadCount > 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (chat.lastMessageDeleted) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Deleted",
                                            tint = ext.dangerRed,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else if (chat.lastMessageOutgoing) {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = "Sent",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = shownPreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (chat.lastMessageDeleted) ext.dangerRed
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (chat.isPinned) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Pinned",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (chat.unreadCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (chat.isMuted) MaterialTheme.colorScheme.surfaceContainerHighest
                                                    else MaterialTheme.colorScheme.primary
                                                )
                                                .clickable { onMarkReadLocal(chat.id) }
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (chat.unreadCount > 99) "99+" else "${chat.unreadCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (chat.isMuted) MaterialTheme.colorScheme.onSurfaceVariant
                                                else Color.White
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
    }
}

@Composable
private fun ChatAvatar(title: String, kind: ChatKind) {
    val ext = LocalSerGramColors.current
    val bg = when (kind) {
        ChatKind.SECRET -> ext.activeGreen.copy(alpha = 0.2f)
        ChatKind.CHANNEL -> ext.pluginViolet.copy(alpha = 0.2f)
        ChatKind.GROUP -> ext.cautionAmber.copy(alpha = 0.2f)
        ChatKind.PRIVATE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
    }
    val fg = when (kind) {
        ChatKind.SECRET -> ext.activeGreen
        ChatKind.CHANNEL -> ext.pluginViolet
        ChatKind.GROUP -> ext.cautionAmber
        ChatKind.PRIVATE -> MaterialTheme.colorScheme.primary
    }
    val icon = when (kind) {
        ChatKind.CHANNEL -> Icons.Rounded.Campaign
        ChatKind.GROUP -> Icons.Rounded.Group
        ChatKind.SECRET -> Icons.Rounded.Lock
        ChatKind.PRIVATE -> Icons.Rounded.Person
    }
    val letter = title.trim().firstOrNull()?.uppercase()
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        if (letter != null && letter.first().isLetterOrDigit()) {
            Text(
                text = letter,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        } else {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
        }
    }
}
