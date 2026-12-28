package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FeedPostEntity
import com.example.ui.components.FeedPostRow
import com.example.ui.components.TygramEmptyState
import com.example.ui.util.FormatUtils

@Composable
fun BookmarksScreen(
    posts: List<FeedPostEntity>,
    onBack: () -> Unit,
    onOpenChannel: (Long) -> Unit,
    onOpenMedia: (FeedPostEntity) -> Unit,
    onBookmarkToggle: (FeedPostEntity) -> Unit,
    onMuteChannel: (Long) -> Unit,
    onHidePost: (FeedPostEntity) -> Unit,
    onReact: (FeedPostEntity, String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(stringResource(R.string.profile_bookmarks), style = MaterialTheme.typography.titleLarge)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
            if (posts.isEmpty()) {
                TygramEmptyState(
                    icon = Icons.Outlined.BookmarkBorder,
                    title = "No saved posts",
                    body = "Bookmark channel posts from the feed to keep them available offline in Room.",
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(posts, key = { "${it.channelId}_${it.messageId}" }) { post ->
                        FeedPostRow(
                            post = post,
                            onOpenChannel = onOpenChannel,
                            onOpenMedia = onOpenMedia,
                            onOpenComments = {},
                            onBookmarkToggle = onBookmarkToggle,
                            onShare = {},
                            onCopyLink = {},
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

@Composable
fun ChannelDetailScreen(
    channel: ChannelEntity?,
    posts: List<FeedPostEntity>,
    onBack: () -> Unit,
    onOpenMedia: (FeedPostEntity) -> Unit,
    onBookmarkToggle: (FeedPostEntity) -> Unit,
    onMuteChannel: (Long) -> Unit,
    onHidePost: (FeedPostEntity) -> Unit,
    onReact: (FeedPostEntity, String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(channel?.title ?: "Channel", style = MaterialTheme.typography.titleLarge)
            }
            if (channel != null && !channel.about.isNullOrBlank()) {
                Text(
                    text = channel.about,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
            if (posts.isEmpty()) {
                TygramEmptyState(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = "No cached posts",
                    body = "Posts from this channel will appear here after MTProto synchronization.",
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(posts, key = { "${it.channelId}_${it.messageId}" }) { post ->
                        FeedPostRow(
                            post = post,
                            onOpenChannel = {},
                            onOpenMedia = onOpenMedia,
                            onOpenComments = {},
                            onBookmarkToggle = onBookmarkToggle,
                            onShare = {},
                            onCopyLink = {},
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

@Composable
fun ConversationScreen(
    messages: List<ChatMessageEntity>,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 640.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text("Conversation", style = MaterialTheme.typography.titleLarge)
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
            if (messages.isEmpty()) {
                TygramEmptyState(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    title = "No messages synced",
                    body = "Sign in with Telegram via gotd/td MTProto to load and send messages in this conversation.",
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(messages, key = { "${it.peerId}_${it.messageId}" }) { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "${msg.senderName} · ${FormatUtils.relativeTime(msg.dateEpochSec)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(text = msg.text, style = MaterialTheme.typography.bodyLarge)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}
