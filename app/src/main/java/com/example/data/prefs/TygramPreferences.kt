package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tygramDataStore: DataStore<Preferences> by preferencesDataStore(name = "tygram_prefs")

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class AccentPreset(val label: String, val hex: Long) {
    SKY("Signal Blue", 0xFF1D9BF0),
    EMERALD("Mint", 0xFF10B981),
    AMBER("Amber", 0xFFF59E0B),
    CORAL("Coral", 0xFFF43F5E),
    VIOLET("Iris", 0xFF8B5CF6),
    MONO("Monochrome", 0xFFE7E9EA),
}

enum class FeedSortOrder(val label: String) {
    NEWEST("Latest"),
    OLDEST("Oldest"),
    MOST_VIEWED("Most viewed"),
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.SKY,
    val feedSortOrder: FeedSortOrder = FeedSortOrder.NEWEST,
    val recentSearches: List<String> = emptyList(),
    val offlineWorkspaceEntered: Boolean = false,
    val notifyMentions: Boolean = true,
    val notifyReplies: Boolean = true,
    val notifyChannelPosts: Boolean = true,
    val notifyReactions: Boolean = false,
)

class TygramPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val FEED_SORT = stringPreferencesKey("feed_sort")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val OFFLINE_ENTERED = booleanPreferencesKey("offline_workspace_entered")
        val NOTIFY_MENTIONS = booleanPreferencesKey("notify_mentions")
        val NOTIFY_REPLIES = booleanPreferencesKey("notify_replies")
        val NOTIFY_CHANNELS = booleanPreferencesKey("notify_channels")
        val NOTIFY_REACTIONS = booleanPreferencesKey("notify_reactions")
    }

    private companion object {
        const val SEARCH_DELIMITER = "\u001F"
        const val MAX_SEARCH_HISTORY = 12
    }

    val preferencesFlow: Flow<UserPreferences> = context.tygramDataStore.data.map { prefs ->
        val theme = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }
            .getOrDefault(ThemeMode.DARK)
        val accent = runCatching { AccentPreset.valueOf(prefs[Keys.ACCENT_PRESET] ?: AccentPreset.SKY.name) }
            .getOrDefault(AccentPreset.SKY)
        val sort = runCatching { FeedSortOrder.valueOf(prefs[Keys.FEED_SORT] ?: FeedSortOrder.NEWEST.name) }
            .getOrDefault(FeedSortOrder.NEWEST)
        val rawSearches = prefs[Keys.RECENT_SEARCHES].orEmpty()
        val searches = if (rawSearches.isBlank()) emptyList() else rawSearches.split(SEARCH_DELIMITER)

        UserPreferences(
            themeMode = theme,
            accentPreset = accent,
            feedSortOrder = sort,
            recentSearches = searches,
            offlineWorkspaceEntered = prefs[Keys.OFFLINE_ENTERED] ?: false,
            notifyMentions = prefs[Keys.NOTIFY_MENTIONS] ?: true,
            notifyReplies = prefs[Keys.NOTIFY_REPLIES] ?: true,
            notifyChannelPosts = prefs[Keys.NOTIFY_CHANNELS] ?: true,
            notifyReactions = prefs[Keys.NOTIFY_REACTIONS] ?: false,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tygramDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.tygramDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setFeedSortOrder(order: FeedSortOrder) {
        context.tygramDataStore.edit { it[Keys.FEED_SORT] = order.name }
    }

    suspend fun setOfflineWorkspaceEntered(entered: Boolean) {
        context.tygramDataStore.edit { it[Keys.OFFLINE_ENTERED] = entered }
    }

    suspend fun addRecentSearch(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return
        context.tygramDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]
                .orEmpty()
                .split(SEARCH_DELIMITER)
                .filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + current).take(MAX_SEARCH_HISTORY)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString(SEARCH_DELIMITER)
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.tygramDataStore.edit { prefs ->
            val updated = prefs[Keys.RECENT_SEARCHES]
                .orEmpty()
                .split(SEARCH_DELIMITER)
                .filter { it.isNotBlank() && it != query }
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString(SEARCH_DELIMITER)
        }
    }

    suspend fun clearRecentSearches() {
        context.tygramDataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun setNotificationToggle(
        mentions: Boolean? = null,
        replies: Boolean? = null,
        channels: Boolean? = null,
        reactions: Boolean? = null,
    ) {
        context.tygramDataStore.edit { prefs ->
            mentions?.let { prefs[Keys.NOTIFY_MENTIONS] = it }
            replies?.let { prefs[Keys.NOTIFY_REPLIES] = it }
            channels?.let { prefs[Keys.NOTIFY_CHANNELS] = it }
            reactions?.let { prefs[Keys.NOTIFY_REACTIONS] = it }
        }
    }
}
