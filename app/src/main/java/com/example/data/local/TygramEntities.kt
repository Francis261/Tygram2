package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Long,
    val firstName: String,
    val lastName: String,
    val username: String?,
    val phone: String?,
    val bio: String?,
    val avatarPath: String?,
    val isContact: Boolean = false,
    val isSelf: Boolean = false,
    val isOnline: Boolean = false,
    val lastSeenSec: Long = 0L,
    val isVerified: Boolean = false,
)

@Entity(
    tableName = "channels",
    indices = [Index(value = ["username"]), Index(value = ["isJoined"])],
)
data class ChannelEntity(
    @PrimaryKey val id: Long,
    val accessHash: Long,
    val title: String,
    val username: String?,
    val about: String?,
    val avatarPath: String?,
    val subscriberCount: Int = 0,
    val isVerified: Boolean = false,
    val isBroadcast: Boolean = true,
    val isJoined: Boolean = true,
    val isMuted: Boolean = false,
    val linkedDiscussionId: Long? = null,
    val lastSyncedMsgId: Int = 0,
)

/**
 * Chronological channel feed entry. Composite key (channelId, messageId) guarantees
 * duplicate-free incremental synchronization from Telegram MTProto updates.
 */
@Entity(
    tableName = "feed_posts",
    primaryKeys = ["channelId", "messageId"],
    indices = [
        Index(value = ["dateEpochSec"]),
        Index(value = ["isBookmarked"]),
        Index(value = ["isRead"]),
        Index(value = ["mediaType"]),
        Index(value = ["isHidden"]),
    ],
)
data class FeedPostEntity(
    val channelId: Long,
    val messageId: Int,
    val channelTitle: String,
    val channelUsername: String?,
    val channelAvatarPath: String?,
    val isVerified: Boolean = false,
    val text: String,
    val dateEpochSec: Long,
    val editDateEpochSec: Long = 0L,
    val views: Int = 0,
    val forwards: Int = 0,
    val repliesCount: Int = 0,
    val groupedId: Long = 0L,
    val mediaType: String = "none", // none | photo | video | album | document | link | poll | voice
    val mediaLocalPath: String? = null,
    val mediaPreviewPath: String? = null,
    val mediaCaption: String? = null,
    val pollQuestion: String? = null,
    val forwardedFrom: String? = null,
    val reactionsSummary: String? = null,
    val userReaction: String? = null,
    val postLink: String? = null,
    val isBookmarked: Boolean = false,
    val isRead: Boolean = false,
    val isHidden: Boolean = false,
    val isChannelMuted: Boolean = false,
)

@Entity(
    tableName = "chat_dialogs",
    indices = [
        Index(value = ["isArchived", "isPinned", "lastDateEpochSec"]),
        Index(value = ["folderId"]),
    ],
)
data class ChatDialogEntity(
    @PrimaryKey val peerId: Long,
    val peerType: String, // user | chat | channel
    val accessHash: Long = 0L,
    val title: String,
    val username: String?,
    val avatarPath: String?,
    val lastMessagePreview: String,
    val lastDateEpochSec: Long,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isArchived: Boolean = false,
    val isVerified: Boolean = false,
    val isOnline: Boolean = false,
    val isTyping: Boolean = false,
    val draftText: String? = null,
    val folderId: Int = 0,
)

@Entity(
    tableName = "chat_messages",
    primaryKeys = ["peerId", "messageId"],
    indices = [Index(value = ["peerId", "dateEpochSec"])],
)
data class ChatMessageEntity(
    val peerId: Long,
    val messageId: Int,
    val senderName: String,
    val isOutgoing: Boolean,
    val text: String,
    val dateEpochSec: Long,
    val editDateEpochSec: Long = 0L,
    val replyToMsgId: Int? = null,
    val mediaType: String = "none",
    val mediaLocalPath: String? = null,
    val isRead: Boolean = false,
    val reactionsSummary: String? = null,
)

@Entity(tableName = "drafts")
data class DraftEntity(
    @PrimaryKey val peerId: Long,
    val text: String,
    val replyToMsgId: Int? = null,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["category", "timestampMs"]), Index(value = ["isRead"])],
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val category: String, // mentions | replies | messages | reactions | channels | system
    val title: String,
    val body: String,
    val peerId: Long? = null,
    val messageId: Int? = null,
    val timestampMs: Long,
    val isRead: Boolean = false,
)

@Entity(tableName = "chat_folders")
data class ChatFolderEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val sortOrder: Int,
)

@Entity(tableName = "media_metadata")
data class MediaMetadataEntity(
    @PrimaryKey val mediaKey: String,
    val peerId: Long,
    val messageId: Int,
    val mimeType: String,
    val fileSizeBytes: Long,
    val localPath: String,
    val cachedAtMs: Long,
)

@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val key: String,
    val pts: Int = 0,
    val qts: Int = 0,
    val dateEpochSec: Long = 0L,
    val seq: Int = 0,
    val updatedAtMs: Long = 0L,
)
