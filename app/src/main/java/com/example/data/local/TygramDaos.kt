package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedDao {
    @Query(
        """
        SELECT * FROM feed_posts
        WHERE isHidden = 0 AND isChannelMuted = 0
        ORDER BY dateEpochSec DESC, messageId DESC
        LIMIT :limit
        """,
    )
    fun observeAllPosts(limit: Int = 200): Flow<List<FeedPostEntity>>

    @Query("SELECT * FROM feed_posts WHERE isBookmarked = 1 ORDER BY dateEpochSec DESC")
    fun observeBookmarkedPosts(): Flow<List<FeedPostEntity>>

    @Query(
        """
        SELECT * FROM feed_posts
        WHERE isHidden = 0
          AND (channelTitle LIKE '%' || :query || '%'
            OR COALESCE(channelUsername, '') LIKE '%' || :query || '%'
            OR text LIKE '%' || :query || '%')
        ORDER BY dateEpochSec DESC
        LIMIT 80
        """,
    )
    fun searchPosts(query: String): Flow<List<FeedPostEntity>>

    @Query("SELECT * FROM feed_posts WHERE channelId = :channelId AND messageId = :messageId LIMIT 1")
    suspend fun getPost(channelId: Long, messageId: Int): FeedPostEntity?

    @Query("SELECT * FROM feed_posts WHERE channelId = :channelId ORDER BY dateEpochSec DESC, messageId DESC")
    fun observePostsByChannel(channelId: Long): Flow<List<FeedPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPosts(posts: List<FeedPostEntity>)

    @Query("UPDATE feed_posts SET isBookmarked = :bookmarked WHERE channelId = :channelId AND messageId = :messageId")
    suspend fun setBookmarked(channelId: Long, messageId: Int, bookmarked: Boolean)

    @Query("UPDATE feed_posts SET isHidden = 1 WHERE channelId = :channelId AND messageId = :messageId")
    suspend fun hidePost(channelId: Long, messageId: Int)

    @Query("UPDATE feed_posts SET isRead = 1 WHERE channelId = :channelId AND messageId = :messageId")
    suspend fun markRead(channelId: Long, messageId: Int)

    @Query("UPDATE feed_posts SET isChannelMuted = :muted WHERE channelId = :channelId")
    suspend fun setChannelMutedOnPosts(channelId: Long, muted: Boolean)

    @Query("UPDATE feed_posts SET userReaction = :emoji WHERE channelId = :channelId AND messageId = :messageId")
    suspend fun setReaction(channelId: Long, messageId: Int, emoji: String?)

    @Query("SELECT COUNT(*) FROM feed_posts")
    fun observePostCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM feed_posts WHERE isBookmarked = 1")
    fun observeBookmarkCount(): Flow<Int>

    @Query("DELETE FROM feed_posts")
    suspend fun clearAll()
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels WHERE isJoined = 1 AND isBroadcast = 1 ORDER BY title ASC")
    fun observeJoinedChannels(): Flow<List<ChannelEntity>>

    @Query(
        """
        SELECT * FROM channels
        WHERE title LIKE '%' || :query || '%'
           OR COALESCE(username, '') LIKE '%' || :query || '%'
        ORDER BY subscriberCount DESC
        LIMIT 50
        """,
    )
    fun searchChannels(query: String): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    fun observeChannel(channelId: Long): Flow<ChannelEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannels(channels: List<ChannelEntity>)

    @Query("UPDATE channels SET isMuted = :muted WHERE id = :channelId")
    suspend fun setMuted(channelId: Long, muted: Boolean)

    @Query("UPDATE channels SET isJoined = :joined WHERE id = :channelId")
    suspend fun setJoined(channelId: Long, joined: Boolean)

    @Query("SELECT COUNT(*) FROM channels WHERE isJoined = 1")
    fun observeChannelCount(): Flow<Int>

    @Query("DELETE FROM channels")
    suspend fun clearAll()
}

@Dao
interface ChatDao {
    @Query(
        """
        SELECT * FROM chat_dialogs
        WHERE isArchived = :archived
        ORDER BY isPinned DESC, lastDateEpochSec DESC
        """,
    )
    fun observeDialogs(archived: Boolean = false): Flow<List<ChatDialogEntity>>

    @Query(
        """
        SELECT * FROM chat_dialogs
        WHERE title LIKE '%' || :query || '%'
           OR lastMessagePreview LIKE '%' || :query || '%'
        ORDER BY lastDateEpochSec DESC
        LIMIT 50
        """,
    )
    fun searchDialogs(query: String): Flow<List<ChatDialogEntity>>

    @Query("SELECT * FROM chat_messages WHERE peerId = :peerId ORDER BY dateEpochSec ASC, messageId ASC")
    fun observeMessages(peerId: Long): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDialogs(dialogs: List<ChatDialogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<ChatMessageEntity>)

    @Query("SELECT * FROM chat_folders ORDER BY sortOrder ASC")
    fun observeFolders(): Flow<List<ChatFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolders(folders: List<ChatFolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: DraftEntity)

    @Query("SELECT * FROM drafts WHERE peerId = :peerId LIMIT 1")
    suspend fun getDraft(peerId: Long): DraftEntity?

    @Query("SELECT COUNT(*) FROM chat_dialogs")
    fun observeDialogCount(): Flow<Int>

    @Query("DELETE FROM chat_dialogs")
    suspend fun clearDialogs()

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE isSelf = 1 LIMIT 1")
    fun observeSelf(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE isContact = 1 ORDER BY firstName ASC")
    fun observeContacts(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsers(users: List<UserEntity>)

    @Query("DELETE FROM users")
    suspend fun clearAll()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY timestampMs DESC LIMIT 150")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE category = :category ORDER BY timestampMs DESC LIMIT 150")
    fun observeByCategory(category: String): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(items: List<NotificationEntity>)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}

@Dao
interface SyncDao {
    @Query("SELECT * FROM sync_state WHERE key = :key LIMIT 1")
    suspend fun getState(key: String): SyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: SyncStateEntity)

    @Query("SELECT COALESCE(SUM(fileSizeBytes), 0) FROM media_metadata")
    fun observeCachedMediaBytes(): Flow<Long>

    @Query("DELETE FROM media_metadata")
    suspend fun clearMediaMetadata()

    @Query("DELETE FROM sync_state")
    suspend fun clearSyncState()
}
