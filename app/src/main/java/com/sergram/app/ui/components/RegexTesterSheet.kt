package com.sergram.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sergram.app.data.FilterActionMode
import com.sergram.app.data.MessageFilterRule
import com.sergram.app.ui.theme.LocalSerGramColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageFiltersSheet(
    rules: List<MessageFilterRule>,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onAddRule: (String, String, FilterActionMode) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalSerGramColors.current

    var sampleText by remember {
        mutableStateOf("Use our promo code today for free shipping! #sponsored [spoiler] Big surprise inside")
    }
    var newName by remember { mutableStateOf("") }
    var newPhrase by remember { mutableStateOf("") }
    var newMode by remember { mutableStateOf(FilterActionMode.REMOVE) }

    val evaluation = remember(sampleText, rules) {
        evaluateMessageFilters(sampleText, rules)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column {
                    Text(
                        text = "Message Filters",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Automatically hide, blur or remove unwanted words",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = sampleText,
                onValueChange = { sampleText = it },
                label = { Text("Try a message") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("filter_sample_input"),
                minLines = 2,
                maxLines = 4
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusPill(
                            text = when {
                                evaluation.hidden -> "Hidden"
                                evaluation.matchesCount > 0 -> "${evaluation.matchesCount} filtered"
                                else -> "No changes"
                            },
                            color = when {
                                evaluation.hidden -> ext.dangerRed
                                evaluation.matchesCount > 0 -> ext.cautionAmber
                                else -> ext.activeGreen
                            }
                        )
                    }
                    Text(
                        text = if (evaluation.hidden) {
                            "This message would be hidden by: ${evaluation.matchedRules.joinToString(", ")}"
                        } else {
                            evaluation.output.ifBlank { "Nothing left to show." }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (evaluation.hidden) ext.dangerRed else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Your filters (${rules.count { it.enabled }} active)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            rules.forEach { rule ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = rule.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StatusPill(
                                text = rule.mode.label,
                                color = when (rule.mode) {
                                    FilterActionMode.HIDE -> ext.dangerRed
                                    FilterActionMode.BLUR -> ext.cautionAmber
                                    FilterActionMode.REMOVE -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "\"${rule.phrase}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { onToggleRule(rule.id) }
                    )
                    IconButton(onClick = { onDeleteRule(rule.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove filter",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "New filter",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newPhrase,
                onValueChange = { newPhrase = it },
                label = { Text("Word or phrase to match") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterActionMode.entries.forEach { mode ->
                    FilterChip(
                        selected = newMode == mode,
                        onClick = { newMode = mode },
                        label = { Text(mode.label) }
                    )
                }
            }
            Button(
                onClick = {
                    if (newName.isNotBlank() && newPhrase.isNotBlank()) {
                        onAddRule(newName, newPhrase, newMode)
                        newName = ""
                        newPhrase = ""
                    }
                },
                enabled = newName.isNotBlank() && newPhrase.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("filter_add_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add filter")
            }
        }
    }
}

private data class FilterEvalResult(
    val output: String,
    val hidden: Boolean,
    val matchesCount: Int,
    val matchedRules: List<String>
)

private fun evaluateMessageFilters(text: String, rules: List<MessageFilterRule>): FilterEvalResult {
    var result = text
    var hidden = false
    var count = 0
    val hitNames = mutableListOf<String>()

    rules.filter { it.enabled && it.phrase.isNotBlank() }.forEach { rule ->
        val needle = rule.phrase.trim()
        val matcher = Regex(Regex.escape(needle), RegexOption.IGNORE_CASE)
        val matches = matcher.findAll(result).toList()
        if (matches.isNotEmpty()) {
            count += matches.size
            hitNames.add(rule.name)
            when (rule.mode) {
                FilterActionMode.HIDE -> hidden = true
                FilterActionMode.REMOVE -> result = matcher.replace(result, "").replace(Regex("\\s{2,}"), " ").trim()
                FilterActionMode.BLUR -> result = matcher.replace(result) { m -> "░".repeat(m.value.length.coerceAtMost(16)) }
            }
        }
    }
    return FilterEvalResult(result, hidden, count, hitNames)
}
