package com.sergram.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.sergram.app.data.StoredPrefs
import com.sergram.app.telegram.ChatMessageUi
import com.sergram.app.telegram.ChatSummary
import com.sergram.app.telegram.TextTools
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.theme.LocalSerGramColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    chat: ChatSummary,
    messages: List<ChatMessageUi>,
    prefs: StoredPrefs,
    onBack: () -> Unit,
    onSend: (String, Boolean?) -> Unit,
    onTyping: () -> Unit,
    onMarkReadLocal: () -> Unit,
    onMarkReadRemote: () -> Unit,
    onDeleteMessage: (Long, Boolean) -> Unit,
    onCopied: (String) -> Unit,
    topPadding: PaddingValues
) {
    BackHandler { onBack() }

    val ext = LocalSerGramColors.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<ChatMessageUi?>(null) }

    val ghostOn = prefs.privacyStates["ghost_mode"] == true
    val cleanZalgo = prefs.privacyStates["zalgo_filter"] != false
    val applyFilters = prefs.privacyStates["adblock"] != false
    val calcOn = prefs.privacyStates["calculator"] != false

    val calcPreview = remember(draft, calcOn) {
        if (!calcOn || !draft.trim().startsWith("=")) null
        else TextTools.tryCalculateMessage(draft).takeIf { it != draft }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = topPadding.calculateTopPadding())
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = chat.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (ghostOn) {
                            StatusPill(text = "Ghost", color = ext.pluginViolet)
                        }
                    }
                    Text(
                        text = if (ghostOn) "Reading privately · silent send" else "${messages.size} messages loaded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Chat options")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Mark read locally") },
                            leadingIcon = { Icon(Icons.Rounded.DoneAll, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onMarkReadLocal()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Send read receipt") },
                            leadingIcon = { Icon(Icons.Rounded.DoneAll, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onMarkReadRemote()
                            }
                        )
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val raw = if (cleanZalgo) TextTools.cleanZalgo(msg.text) else msg.text
                val outcome = if (applyFilters) TextTools.applyFilters(raw, prefs.filterRules)
                else com.sergram.app.telegram.FilterOutcome(raw, false, 0)

                if (!outcome.hidden) {
                    MessageBubble(
                        message = msg,
                        shownText = outcome.text.ifBlank { msg.mediaLabel ?: "Message" },
                        onClick = { selectedMessage = msg }
                    )
                }
            }
        }

        // Calculator live preview chip
        if (calcPreview != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = "Preview: $calcPreview", color = MaterialTheme.colorScheme.primary)
            }
        }

        // Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        if (it.isNotEmpty()) onTyping()
                    },
                    placeholder = { Text(if (ghostOn) "Write silently..." else "Message...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSend(draft, true)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsOff,
                        contentDescription = "Send silently",
                        tint = if (draft.isNotBlank()) ext.pluginViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSend(draft, null)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (draft.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = if (draft.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    selectedMessage?.let { msg ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedMessage = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = msg.senderName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (msg.isDeleted) {
                        StatusPill(text = "Deleted", color = ext.dangerRed)
                    }
                    if (msg.editHistory.isNotEmpty()) {
                        StatusPill(text = "${msg.editHistory.size} edit(s)", color = ext.cautionAmber)
                    }
                }

                if (msg.editHistory.isNotEmpty()) {
                    val prev = msg.editHistory.last()
                    val diffTokens = remember(prev, msg.text) {
                        TextTools.computeWordDiff(prev, msg.text)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                diffTokens.forEachIndexed { idx, tok ->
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
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(msg.text))
                            onCopied("Message copied")
                            selectedMessage = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy")
                    }
                    if (!msg.isDeleted) {
                        OutlinedButton(
                            onClick = {
                                onDeleteMessage(msg.id, msg.isOutgoing)
                                selectedMessage = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = ext.dangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", color = ext.dangerRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessageUi,
    shownText: String,
    onClick: () -> Unit
) {
    val ext = LocalSerGramColors.current
    val bg = when {
        message.isDeleted -> ext.dangerRed.copy(alpha = 0.14f)
        message.isOutgoing -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = when {
        message.isDeleted -> MaterialTheme.colorScheme.onSurface
        message.isOutgoing -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val metaColor = if (message.isOutgoing && !message.isDeleted) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isOutgoing) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (message.isOutgoing) 18.dp else 5.dp,
                        bottomEnd = if (message.isOutgoing) 5.dp else 18.dp
                    )
                )
                .background(bg)
                .clickable(onClick = onClick)
                .padding(horizontal = 13.dp, vertical = 9.dp)
        ) {
            if (!message.isOutgoing) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = shownText,
                style = MaterialTheme.typography.bodyLarge,
                color = fg
            )
            Spacer(Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.End)
            ) {
                if (message.isDeleted) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Deleted",
                        tint = ext.dangerRed,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Deleted",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.dangerRed
                    )
                }
                if (message.editHistory.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Edited",
                        tint = metaColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "edited",
                        style = MaterialTheme.typography.labelSmall,
                        color = metaColor
                    )
                }
                Text(
                    text = TextTools.formatTimestamp(message.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = metaColor
                )
            }
        }
    }
}
