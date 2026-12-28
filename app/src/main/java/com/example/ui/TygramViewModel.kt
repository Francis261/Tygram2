package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChannelEntity
import com.example.data.local.ChatDialogEntity
import com.example.data.local.ChatFolderEntity
import com.example.data.local.FeedPostEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.UserEntity
import com.example.data.model.CacheStats
import com.example.data.model.CountryCode
import com.example.data.model.CountryCodes
import com.example.data.model.FeedFilter
import com.example.data.model.NotificationCategory
import com.example.data.model.SearchFilter
import com.example.data.prefs.AccentPreset
import com.example.data.prefs.FeedSortOrder
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.data.repository.TygramRepository
import com.example.engine.EngineDiagnostics
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AuthUiStep {
    PHONE,
    CODE,
    PASSWORD,
}

data class AuthUiState(
    val selectedCountry: CountryCode = CountryCodes.all.first(),
    val phoneNumber: String = "",
    val verificationCode: String = "",
    val twoStepPassword: String = "",
    val step: AuthUiStep = AuthUiStep.PHONE,
    val isQrTab: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TygramViewModel(
    private val repository: TygramRepository,
) : ViewModel() {

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _feedFilter = MutableStateFlow(FeedFilter.ALL)
    val feedFilter: StateFlow<FeedFilter> = _feedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _notificationCategory = MutableStateFlow(NotificationCategory.ALL)
    val notificationCategory: StateFlow<NotificationCategory> = _notificationCategory.asStateFlow()

    private val _selectedFolderId = MutableStateFlow(0)
    val selectedFolderId: StateFlow<Int> = _selectedFolderId.asStateFlow()

    private val _showArchivedChats = MutableStateFlow(false)
    val showArchivedChats: StateFlow<Boolean> = _showArchivedChats.asStateFlow()

    private val _isRefreshingFeed = MutableStateFlow(false)
    val isRefreshingFeed: StateFlow<Boolean> = _isRefreshingFeed.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val userPreferences: StateFlow<UserPreferences> = repository.userPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val cacheStats: StateFlow<CacheStats> = repository.cacheStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CacheStats())

    val selfUser: StateFlow<UserEntity?> = repository.selfUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val joinedChannels: StateFlow<List<ChannelEntity>> = repository.joinedChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarkedPosts: StateFlow<List<FeedPostEntity>> = repository.bookmarkedPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatFolders: StateFlow<List<ChatFolderEntity>> = repository.chatFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val filteredFeedPosts: StateFlow<List<FeedPostEntity>> = combine(
        repository.feedPosts,
        _feedFilter,
        userPreferences,
    ) { posts, filter, prefs ->
        val filtered = when (filter) {
            FeedFilter.ALL -> posts
            FeedFilter.UNREAD -> posts.filter { !it.isRead }
            FeedFilter.PHOTOS -> posts.filter { it.mediaType == "photo" || it.mediaType == "album" }
            FeedFilter.VIDEOS -> posts.filter { it.mediaType == "video" }
            FeedFilter.LINKS -> posts.filter { it.mediaType == "link" || !it.postLink.isNullOrBlank() }
            FeedFilter.MEDIA -> posts.filter { it.mediaType in setOf("photo", "video", "album", "document") }
            FeedFilter.BOOKMARKED -> posts.filter { it.isBookmarked }
        }
        when (prefs.feedSortOrder) {
            FeedSortOrder.NEWEST -> filtered.sortedWith(compareByDescending<FeedPostEntity> { it.dateEpochSec }.thenByDescending { it.messageId })
            FeedSortOrder.OLDEST -> filtered.sortedWith(compareBy<FeedPostEntity> { it.dateEpochSec }.thenBy { it.messageId })
            FeedSortOrder.MOST_VIEWED -> filtered.sortedByDescending { it.views }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchChannelsResults: StateFlow<List<ChannelEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repository.searchChannels(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchPostsResults: StateFlow<List<FeedPostEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repository.searchFeedPosts(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchDialogsResults: StateFlow<List<ChatDialogEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repository.searchDialogs(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleDialogs: StateFlow<List<ChatDialogEntity>> = combine(
        repository.activeDialogs,
        repository.archivedDialogs,
        _showArchivedChats,
        _selectedFolderId,
    ) { active, archived, showArchived, folderId ->
        val source = if (showArchived) archived else active
        if (folderId == 0) source else source.filter { it.folderId == folderId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredNotifications: StateFlow<List<NotificationEntity>> = combine(
        repository.notifications,
        _notificationCategory,
    ) { items, category ->
        if (category == NotificationCategory.ALL) items else items.filter { it.category == category.key }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getDiagnostics(): EngineDiagnostics = repository.diagnostics()

    // --- Auth actions ---
    fun selectCountry(country: CountryCode) {
        _authState.value = _authState.value.copy(selectedCountry = country, errorMessage = null)
    }

    fun updatePhoneNumber(value: String) {
        _authState.value = _authState.value.copy(phoneNumber = value.filter { it.isDigit() || it == ' ' }, errorMessage = null)
    }

    fun updateVerificationCode(value: String) {
        _authState.value = _authState.value.copy(verificationCode = value.filter { it.isDigit() }.take(6), errorMessage = null)
    }

    fun updateTwoStepPassword(value: String) {
        _authState.value = _authState.value.copy(twoStepPassword = value, errorMessage = null)
    }

    fun setAuthQrTab(isQr: Boolean) {
        _authState.value = _authState.value.copy(isQrTab = isQr, errorMessage = null)
    }

    fun resetAuthToPhone() {
        _authState.value = _authState.value.copy(step = AuthUiStep.PHONE, verificationCode = "", twoStepPassword = "", errorMessage = null)
    }

    fun requestLoginCode() {
        val state = _authState.value
        val digits = state.phoneNumber.filter { it.isDigit() }
        if (digits.length < 6) {
            _authState.value = state.copy(errorMessage = "Enter a valid phone number.")
            return
        }
        val e164 = "${state.selectedCountry.dialCode}$digits"
        _authState.value = state.copy(isSubmitting = true, errorMessage = null)
        val result = repository.requestLoginCode(e164)
        _authState.value = _authState.value.copy(
            isSubmitting = false,
            step = if (result.isSuccess) AuthUiStep.CODE else AuthUiStep.PHONE,
            errorMessage = result.exceptionOrNull()?.message,
        )
    }

    fun verifyLoginCode() {
        val code = _authState.value.verificationCode
        if (code.length < 5) {
            _authState.value = _authState.value.copy(errorMessage = "Enter the 5-digit verification code from Telegram.")
            return
        }
        _authState.value = _authState.value.copy(isSubmitting = true, errorMessage = null)
        val result = repository.verifyLoginCode(code)
        _authState.value = _authState.value.copy(
            isSubmitting = false,
            errorMessage = result.exceptionOrNull()?.message,
        )
    }

    fun verifyTwoStepPassword() {
        val pwd = _authState.value.twoStepPassword
        if (pwd.isBlank()) {
            _authState.value = _authState.value.copy(errorMessage = "Enter your two-step verification password.")
            return
        }
        _authState.value = _authState.value.copy(isSubmitting = true, errorMessage = null)
        val result = repository.verifyTwoStepPassword(pwd)
        _authState.value = _authState.value.copy(
            isSubmitting = false,
            errorMessage = result.exceptionOrNull()?.message,
        )
    }

    fun enterOfflineWorkspace() {
        viewModelScope.launch {
            repository.setOfflineWorkspaceEntered(true)
        }
    }

    // --- Feed actions ---
    fun selectFeedFilter(filter: FeedFilter) {
        _feedFilter.value = filter
    }

    fun setFeedSortOrder(order: FeedSortOrder) {
        viewModelScope.launch { repository.setFeedSortOrder(order) }
    }

    fun refreshFeed() {
        viewModelScope.launch {
            _isRefreshingFeed.value = true
            val result = repository.syncFeedChannels()
            _isRefreshingFeed.value = false
            result.exceptionOrNull()?.message?.let { _snackbarMessage.tryEmit(it) }
        }
    }

    fun toggleBookmark(post: FeedPostEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(post.channelId, post.messageId, post.isBookmarked)
            _snackbarMessage.tryEmit(if (post.isBookmarked) "Removed from bookmarks" else "Saved to bookmarks")
        }
    }

    fun hidePost(post: FeedPostEntity) {
        viewModelScope.launch {
            repository.hidePost(post.channelId, post.messageId)
            _snackbarMessage.tryEmit("Post hidden from feed")
        }
    }

    fun muteChannel(channelId: Long) {
        viewModelScope.launch {
            repository.setChannelMuted(channelId, true)
            _snackbarMessage.tryEmit("Channel muted")
        }
    }

    fun setReaction(post: FeedPostEntity, emoji: String) {
        viewModelScope.launch {
            val next = if (post.userReaction == emoji) null else emoji
            repository.setPostReaction(post.channelId, post.messageId, next)
        }
    }

    fun notifyMessage(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    // --- Search actions ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun submitSearch(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            repository.addRecentSearch(query)
        }
    }

    fun selectSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch { repository.removeRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { repository.clearRecentSearches() }
    }

    // --- Chats & Notifications ---
    fun selectChatFolder(folderId: Int) {
        _selectedFolderId.value = folderId
    }

    fun setShowArchivedChats(archived: Boolean) {
        _showArchivedChats.value = archived
    }

    fun selectNotificationCategory(category: NotificationCategory) {
        _notificationCategory.value = category
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
            _snackbarMessage.tryEmit("Notifications marked as read")
        }
    }

    // --- Preferences & Account ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { repository.setAccentPreset(preset) }
    }

    fun setNotificationToggle(
        mentions: Boolean? = null,
        replies: Boolean? = null,
        channels: Boolean? = null,
        reactions: Boolean? = null,
    ) {
        viewModelScope.launch { repository.setNotificationToggle(mentions, replies, channels, reactions) }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            repository.clearLocalCache()
            _snackbarMessage.tryEmit("Local cache cleared")
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _authState.value = AuthUiState()
            _snackbarMessage.tryEmit("Session cleared")
        }
    }

    fun observeChannel(channelId: Long) = repository.observeChannel(channelId)
    fun observeChannelPosts(channelId: Long) = repository.observeChannelPosts(channelId)
    fun observeMessages(peerId: Long) = repository.observeMessages(peerId)

    companion object {
        fun factory(repository: TygramRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TygramViewModel(repository) as T
                }
            }
    }
}
