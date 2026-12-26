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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sergram.app.data.FeatureItem
import com.sergram.app.data.RepoMeta
import com.sergram.app.ui.components.FeatureDetailSheet
import com.sergram.app.ui.components.GlassCard
import com.sergram.app.ui.components.StatusPill
import com.sergram.app.ui.components.statusColorFor

@Composable
fun FeaturesScreen(
    features: List<FeatureItem>,
    repoMeta: RepoMeta,
    bookmarks: Set<String>,
    query: String,
    selectedCategory: String,
    selectedStatus: String,
    selectedOrigin: String,
    compact: Boolean,
    onQueryChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onStatusSelect: (String) -> Unit,
    onOriginSelect: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onCopied: (String) -> Unit,
    contentPadding: PaddingValues
) {
    var inspected by remember { mutableStateOf<FeatureItem?>(null) }
    var showPatches by remember { mutableStateOf(false) }

    val categories = remember(features) {
        listOf("All", "Saved") + features.map { it.category }.distinct().sorted()
    }
    val statuses = listOf("All", "active", "inherited", "plugin", "experimental", "removed")
    val origins = listOf("All", "SerGram", "inugram")

    val filtered = remember(features, bookmarks, query, selectedCategory, selectedStatus, selectedOrigin) {
        val q = query.trim().lowercase()
        features.filter { item ->
            val matchCat = when (selectedCategory) {
                "All" -> true
                "Saved" -> item.id in bookmarks
                else -> item.category == selectedCategory
            }
            val matchStatus = selectedStatus == "All" || item.status.contains(selectedStatus)
            val matchOrigin = selectedOrigin == "All" || item.origin.equals(selectedOrigin, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                item.id.lowercase().contains(q) ||
                item.name.lowercase().contains(q) ||
                item.details.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            matchCat && matchStatus && matchOrigin && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_features"),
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
                        text = "Features Catalog",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${filtered.size} of ${features.size} items · FEATURES.md",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilterChip(
                    selected = showPatches,
                    onClick = { showPatches = !showPatches },
                    label = { Text("${repoMeta.totalPatches} patches") }
                )
            }
        }

        if (showPatches) {
            item {
                GlassCard {
                    Text(
                        text = "Patch stack breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    val maxCount = repoMeta.patchAreas.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        repoMeta.patchAreas.take(10).forEach { area ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = area.area,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${area.count}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { area.count.toFloat() / maxCount.toFloat() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search ID, feature or details...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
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
                    .testTag("features_search_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onCategorySelect(cat) },
                            label = {
                                val text = if (cat == "Saved") "Saved (${bookmarks.size})"
                                else cat.replaceFirstChar { it.uppercase() }
                                Text(text, maxLines = 1)
                            }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(origins) { origin ->
                        FilterChip(
                            selected = selectedOrigin == origin,
                            onClick = { onOriginSelect(origin) },
                            label = { Text(origin) }
                        )
                    }
                    items(statuses.drop(1)) { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { onStatusSelect(if (selectedStatus == st) "All" else st) },
                            label = { Text(st.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No matching features",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Try clearing your search or switching filters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val isSaved = item.id in bookmarks
                GlassCard(onClick = { inspected = item }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.id,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                StatusPill(
                                    text = item.status,
                                    color = statusColorFor(item.status)
                                )
                                Text(
                                    text = item.origin,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = item.name.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!compact && item.details.isNotBlank()) {
                                Text(
                                    text = item.details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { onToggleBookmark(item.id) }) {
                            Icon(
                                imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Bookmark feature",
                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    inspected?.let { feature ->
        FeatureDetailSheet(
            feature = feature,
            isBookmarked = feature.id in bookmarks,
            onToggleBookmark = { onToggleBookmark(feature.id) },
            onCopied = onCopied,
            onDismiss = { inspected = null }
        )
    }
}
