package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FeedPostEntity
import com.example.data.model.FeedFilter
import com.example.data.prefs.FeedSortOrder
import com.example.engine.EngineDiagnostics
import com.example.ui.components.EngineStatusPill
import com.example.ui.components.FeedPostRow
import com.example.ui.components.TygramEmptyState
import com.example.ui.components.TygramMark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    posts: List<FeedPostEntity>,
    selectedFilter: FeedFilter,
    sortOrder: FeedSortOrder,
    isRefreshing: Boolean,
    diagnostics: EngineDiagnostics,
    onSelectFilter: (FeedFilter) -> Unit,
    onSelectSort: (FeedSortOrder) -> Unit,
    onRefresh: () -> Unit,
    onOpenChannel: (Long) -> Unit,
    onOpenMedia: (FeedPostEntity) -> Unit,
    onOpenComments: (FeedPostEntity) -> Unit,
    onBookmarkToggle: (FeedPostEntity) -> Unit,
    onMuteChannel: (Long) -> Unit,
    onHidePost: (FeedPostEntity) -> Unit,
    onReact: (FeedPostEntity, String) -> Unit,
    onNavigateToAuth: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Minimal Twitter/X-style top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TygramMark(size = 24.dp)
                Text(
                    text = stringResource(R.string.feed_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                EngineStatusPill(
                    isReady = diagnostics.nativeLibraryLoaded && diagnostics.apiCredentialsConfigured,
                    label = if (diagnostics.nativeLibraryLoaded) "MTProto" else "Offline",
                    onClick = onOpenDiagnostics,
                    modifier = Modifier.testTag("feed_status_pill"),
                )
                Box {
                    IconButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.testTag("feed_sort_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sort,
                            contentDescription = "Sort feed",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                    ) {
                        FeedSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (order == sortOrder) "${order.label}  ✓" else order.label,
                                    )
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onSelectSort(order)
                                },
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("feed_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        // Minimal horizontal filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FeedFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                        selectedLabelColor = MaterialTheme.colorScheme.background,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedFilter == filter,
                        borderColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier.testTag("feed_filter_${filter.name.lowercase()}"),
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (posts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (selectedFilter != FeedFilter.ALL) {
                        TygramEmptyState(
                            icon = Icons.Outlined.FilterList,
                            title = stringResource(R.string.feed_filter_empty_title),
                            body = stringResource(R.string.feed_filter_empty_body),
                            primaryActionLabel = stringResource(R.string.feed_clear_filter),
                            onPrimaryAction = { onSelectFilter(FeedFilter.ALL) },
                            primaryTestTag = "feed_clear_filter_button",
                        )
                    } else {
                        TygramEmptyState(
                            icon = Icons.Outlined.DynamicFeed,
                            title = stringResource(R.string.feed_empty_title),
                            body = stringResource(R.string.feed_empty_body) + "\n\n" + stringResource(R.string.feed_empty_offline_tip),
                            primaryActionLabel = stringResource(R.string.feed_sign_in_cta),
                            onPrimaryAction = onNavigateToAuth,
                            primaryTestTag = "feed_connect_cta",
                            secondaryActionLabel = stringResource(R.string.feed_view_diagnostics),
                            onSecondaryAction = onOpenDiagnostics,
                            secondaryTestTag = "feed_diagnostics_cta",
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp)
                            .testTag("feed_timeline_list"),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(
                            items = posts,
                            key = { "${it.channelId}_${it.messageId}" },
                        ) { post ->
                            FeedPostRow(
                                post = post,
                                onOpenChannel = onOpenChannel,
                                onOpenMedia = onOpenMedia,
                                onOpenComments = onOpenComments,
                                onBookmarkToggle = onBookmarkToggle,
                                onShare = { item -> sharePost(context, item) },
                                onCopyLink = { item ->
                                    copyLink(context, item.postLink.orEmpty())
                                    onShowMessage(context.getString(R.string.copied_link))
                                },
                                onMuteChannel = onMuteChannel,
                                onHidePost = onHidePost,
                                onReact = onReact,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sharePost(context: Context, post: FeedPostEntity) {
    val body = buildString {
        append(post.channelTitle)
        if (!post.channelUsername.isNullOrBlank()) append(" (@${post.channelUsername})")
        if (post.text.isNotBlank()) {
            append("\n\n")
            append(post.text)
        }
        if (!post.postLink.isNullOrBlank()) {
            append("\n\n")
            append(post.postLink)
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Share post"))
}

private fun copyLink(context: Context, link: String) {
    if (link.isBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Post link", link))
}
