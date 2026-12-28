package com.example.data.repository

import com.example.data.local.ChannelEntity
import com.example.data.local.ChatDialogEntity
import com.example.data.local.ChatFolderEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DraftEntity
import com.example.data.local.FeedPostEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.TygramDatabase
import com.example.data.local.UserEntity
import com.example.data.model.CacheStats
import com.example.data.prefs.AccentPreset
import com.example.data.prefs.FeedSortOrder
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.TygramPreferences
import com.example.data.prefs.UserPreferences
import com.example.engine.EngineDiagnostics
import com.example.engine.GotdNativeBridge
import com.example.security.SessionKeystoreVault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class TygramRepository(
    private val database: TygramDatabase,
    private val preferences: TygramPreferences,
    private val bridge: GotdNativeBridge,
    private val vault: SessionKeystoreVault,
) {
    val userPreferences: Flow<UserPreferences> = preferences.preferencesFlow

    val feedPosts: Flow<List<FeedPostEntity>> = database.feedDao().observeAllPosts()
    val bookmarkedPosts: Flow<List<FeedPostEntity>> = database.feedDao().observeBookmarkedPosts()
    val joinedChannels: Flow<List<ChannelEntity>> = database.channelDao().observeJoinedChannels()

    val activeDialogs: Flow<List<ChatDialogEntity>> = database.chatDao().observeDialogs(archived = false)
    val archivedDialogs: Flow<List<ChatDialogEntity>> = database.chatDao().observeDialogs(archived = true)
    val chatFolders: Flow<List<ChatFolderEntity>> = database.chatDao().observeFolders()

    val selfUser: Flow<UserEntity?> = database.userDao().observeSelf()
    val contacts: Flow<List<UserEntity>> = database.userDao().observeContacts()

    val notifications: Flow<List<NotificationEntity>> = database.notificationDao().observeAll()
    val unreadNotificationCount: Flow<Int> = database.notificationDao().observeUnreadCount()

    val cacheStats: Flow<CacheStats> = combine(
        database.feedDao().observePostCount(),
        database.channelDao().observeChannelCount(),
        database.chatDao().observeDialogCount(),
        database.feedDao().observeBookmarkCount(),
        database.syncDao().observeCachedMediaBytes(),
    ) { posts, channels, dialogs, bookmarks, mediaBytes ->
        CacheStats(
            postCount = posts,
            channelCount = channels,
            dialogCount = dialogs,
            bookmarkCount = bookmarks,
            mediaBytes = mediaBytes,
        )
    }

    fun observeChannel(channelId: Long): Flow<ChannelEntity?> =
        database.channelDao().observeChannel(channelId)

    fun observeChannelPosts(channelId: Long): Flow<List<FeedPostEntity>> =
        database.feedDao().observePostsByChannel(channelId)

    fun observeMessages(peerId: Long): Flow<List<ChatMessageEntity>> =
        database.chatDao().observeMessages(peerId)

    fun searchFeedPosts(query: String): Flow<List<FeedPostEntity>> =
        database.feedDao().searchPosts(query)

    fun searchChannels(query: String): Flow<List<ChannelEntity>> =
        database.channelDao().searchChannels(query)

    fun searchDialogs(query: String): Flow<List<ChatDialogEntity>> =
        database.chatDao().searchDialogs(query)

    suspend fun toggleBookmark(channelId: Long, messageId: Int, current: Boolean) {
        database.feedDao().setBookmarked(channelId, messageId, !current)
    }

    suspend fun hidePost(channelId: Long, messageId: Int) {
        database.feedDao().hidePost(channelId, messageId)
    }

    suspend fun markPostRead(channelId: Long, messageId: Int) {
        database.feedDao().markRead(channelId, messageId)
    }

    suspend fun setChannelMuted(channelId: Long, muted: Boolean) {
        database.channelDao().setMuted(channelId, muted)
        database.feedDao().setChannelMutedOnPosts(channelId, muted)
    }

    suspend fun setPostReaction(channelId: Long, messageId: Int, emoji: String?) {
        database.feedDao().setReaction(channelId, messageId, emoji)
    }

    suspend fun saveDraft(peerId: Long, text: String, replyToMsgId: Int? = null) {
        database.chatDao().saveDraft(
            DraftEntity(
                peerId = peerId,
                text = text,
                replyToMsgId = replyToMsgId,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun markAllNotificationsRead() {
        database.notificationDao().markAllRead()
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setAccentPreset(preset: AccentPreset) = preferences.setAccentPreset(preset)
    suspend fun setFeedSortOrder(order: FeedSortOrder) = preferences.setFeedSortOrder(order)
    suspend fun setOfflineWorkspaceEntered(entered: Boolean) = preferences.setOfflineWorkspaceEntered(entered)
    suspend fun addRecentSearch(query: String) = preferences.addRecentSearch(query)
    suspend fun removeRecentSearch(query: String) = preferences.removeRecentSearch(query)
    suspend fun clearRecentSearches() = preferences.clearRecentSearches()

    suspend fun setNotificationToggle(
        mentions: Boolean? = null,
        replies: Boolean? = null,
        channels: Boolean? = null,
        reactions: Boolean? = null,
    ) = preferences.setNotificationToggle(mentions, replies, channels, reactions)

    fun diagnostics(): EngineDiagnostics = bridge.diagnostics()

    fun requestLoginCode(fullPhoneE164: String): Result<Unit> = bridge.requestLoginCode(fullPhoneE164)
    fun verifyLoginCode(code: String): Result<Unit> = bridge.verifyLoginCode(code)
    fun verifyTwoStepPassword(password: String): Result<Unit> = bridge.verifyTwoStepPassword(password)
    fun syncFeedChannels(): Result<Int> = bridge.syncFeedChannels()

    suspend fun clearLocalCache() {
        database.feedDao().clearAll()
        database.channelDao().clearAll()
        database.chatDao().clearDialogs()
        database.chatDao().clearMessages()
        database.notificationDao().clearAll()
        database.syncDao().clearMediaMetadata()
        database.syncDao().clearSyncState()
    }

    suspend fun logout() {
        bridge.logout()
        vault.wipeSession()
        clearLocalCache()
        database.userDao().clearAll()
        preferences.setOfflineWorkspaceEntered(false)
    }
}
