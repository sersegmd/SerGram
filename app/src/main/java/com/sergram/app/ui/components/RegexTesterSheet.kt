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
import androidx.compose.material.icons.rounded.FilterAlt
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
import com.sergram.app.data.RegexActionMode
import com.sergram.app.data.RegexRule
import com.sergram.app.ui.theme.LocalSerGramColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegexTesterSheet(
    rules: List<RegexRule>,
    onToggleRule: (String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onAddRule: (String, String, RegexActionMode) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalSerGramColors.current

    var sampleText by remember {
        mutableStateOf("Check out https://example.com/news?utm_source=tg&ref=123 #sponsored [spoiler]secret ending")
    }
    var newName by remember { mutableStateOf("") }
    var newPattern by remember { mutableStateOf("") }
    var newMode by remember { mutableStateOf(RegexActionMode.CLEAN) }

    val patternError = remember(newPattern) {
        if (newPattern.isBlank()) null
        else runCatching { Regex(newPattern) }.exceptionOrNull()?.message
    }

    val evaluation = remember(sampleText, rules) {
        evaluateRegexRules(sampleText, rules)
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
                        imageVector = Icons.Rounded.FilterAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column {
                    Text(
                        text = "Regex Filter & Text Cleaner",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "FE013 · Test live rules against sample message text",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = sampleText,
                onValueChange = { sampleText = it },
                label = { Text("Sample message") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regex_sample_input"),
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
                            text = "PREVIEW RESULT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusPill(
                            text = when {
                                evaluation.hidden -> "Hidden (${evaluation.matchedRules.joinToString()})"
                                evaluation.matchesCount > 0 -> "${evaluation.matchesCount} matched"
                                else -> "Clean pass"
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
                            "[Message hidden by rule: ${evaluation.matchedRules.joinToString(", ")}]"
                        } else {
                            evaluation.output.ifBlank { "(empty after cleaning)" }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (evaluation.hidden) ext.dangerRed else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Active rules (${rules.count { it.enabled }}/${rules.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            rules.forEach { rule ->
                val valid = remember(rule.pattern) { runCatching { Regex(rule.pattern) }.isSuccess }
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
                                    RegexActionMode.HIDE -> ext.dangerRed
                                    RegexActionMode.SPOILER -> ext.cautionAmber
                                    RegexActionMode.CLEAN -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = rule.pattern,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (valid) MaterialTheme.colorScheme.onSurfaceVariant else ext.dangerRed
                        )
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { onToggleRule(rule.id) }
                    )
                    IconButton(onClick = { onDeleteRule(rule.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete rule",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Add new rule",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Rule name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newPattern,
                onValueChange = { newPattern = it },
                label = { Text("Regex pattern") },
                singleLine = true,
                isError = patternError != null,
                supportingText = patternError?.let { err -> { Text(err) } },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RegexActionMode.entries.forEach { mode ->
                    FilterChip(
                        selected = newMode == mode,
                        onClick = { newMode = mode },
                        label = { Text(mode.label) }
                    )
                }
            }
            Button(
                onClick = {
                    if (newName.isNotBlank() && newPattern.isNotBlank() && patternError == null) {
                        onAddRule(newName, newPattern, newMode)
                        newName = ""
                        newPattern = ""
                    }
                },
                enabled = newName.isNotBlank() && newPattern.isNotBlank() && patternError == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("regex_add_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add filter rule")
            }
        }
    }
}

private data class RegexEvalResult(
    val output: String,
    val hidden: Boolean,
    val matchesCount: Int,
    val matchedRules: List<String>
)

private fun evaluateRegexRules(text: String, rules: List<RegexRule>): RegexEvalResult {
    var result = text
    var hidden = false
    var count = 0
    val hitNames = mutableListOf<String>()

    rules.filter { it.enabled }.forEach { rule ->
        val regex = runCatching { Regex(rule.pattern) }.getOrNull() ?: return@forEach
        val matches = regex.findAll(result).toList()
        if (matches.isNotEmpty()) {
            count += matches.size
            hitNames.add(rule.name)
            when (rule.mode) {
                RegexActionMode.HIDE -> hidden = true
                RegexActionMode.CLEAN -> result = regex.replace(result, "").replace(Regex("\\s{2,}"), " ").trim()
                RegexActionMode.SPOILER -> result = regex.replace(result) { m -> "░".repeat(m.value.length.coerceAtMost(18)) }
            }
        }
    }
    return RegexEvalResult(result, hidden, count, hitNames)
}
