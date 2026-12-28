package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserEntity
import com.example.data.model.CacheStats
import com.example.data.prefs.AccentPreset
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.engine.EngineDiagnostics
import com.example.ui.components.TygramAvatar
import com.example.ui.util.FormatUtils

@Composable
fun ProfileScreen(
    selfUser: UserEntity?,
    prefs: UserPreferences,
    cacheStats: CacheStats,
    diagnostics: EngineDiagnostics,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onToggleNotify: (mentions: Boolean?, replies: Boolean?, channels: Boolean?, reactions: Boolean?) -> Unit,
    onClearCache: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onLogout: () -> Unit,
) {
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )

            // Account header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TygramAvatar(
                    label = selfUser?.let { "${it.firstName} ${it.lastName}" } ?: "Tygram",
                    size = 58.dp,
                    showOnlineDot = selfUser?.isOnline == true,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selfUser?.let { "${it.firstName} ${it.lastName}".trim() }
                            ?: stringResource(R.string.profile_not_connected),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = selfUser?.username?.let { "@$it" }
                            ?: stringResource(R.string.profile_not_connected_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (selfUser == null) {
                Button(
                    onClick = onNavigateToAuth,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .height(48.dp)
                        .testTag("profile_sign_in_button"),
                ) {
                    Text(stringResource(R.string.feed_sign_in_cta))
                }
            }

            // Local Room cache counters
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatPill("Posts", cacheStats.postCount.toString())
                StatPill("Channels", cacheStats.channelCount.toString())
                StatPill("Chats", cacheStats.dialogCount.toString())
                StatPill("Saved", cacheStats.bookmarkCount.toString())
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

            // Appearance section
            ProfileSectionHeader(Icons.Outlined.Palette, stringResource(R.string.profile_appearance))
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = prefs.themeMode == mode,
                        onClick = { onSelectTheme(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                        modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                    ) {
                        Text(mode.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Text(
                text = stringResource(R.string.settings_accent_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccentPreset.entries.forEach { preset ->
                    val selected = prefs.accentPreset == preset
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onSelectAccent(preset) }
                            .testTag("accent_${preset.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (selected) 30.dp else 24.dp)
                                .clip(CircleShape)
                                .background(Color(preset.hex))
                                .then(
                                    if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                    else Modifier,
                                ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

            // Shortcuts
            ProfileRowItem(
                icon = Icons.Outlined.BookmarkBorder,
                title = stringResource(R.string.profile_bookmarks),
                subtitle = "${cacheStats.bookmarkCount} saved locally in Room",
                onClick = onOpenBookmarks,
                testTag = "profile_bookmarks_row",
            )
            ProfileRowItem(
                icon = Icons.Outlined.Memory,
                title = stringResource(R.string.profile_diagnostics),
                subtitle = if (diagnostics.nativeLibraryLoaded) diagnostics.engineVersion else "Native library pending build",
                onClick = onOpenDiagnostics,
                testTag = "profile_diagnostics_row",
            )
            ProfileRowItem(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.profile_privacy),
                subtitle = if (diagnostics.keystoreAvailable) "Android Keystore AES-256-GCM active" else "Keystore unavailable",
                onClick = onOpenDiagnostics,
            )
            ProfileRowItem(
                icon = Icons.Outlined.Devices,
                title = stringResource(R.string.profile_devices),
                subtitle = if (diagnostics.hasEncryptedSession) "Encrypted session present" else "No active Telegram session",
                onClick = onNavigateToAuth,
            )

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

            // Notification toggles
            ProfileSectionHeader(Icons.Outlined.Notifications, stringResource(R.string.profile_notifications))
            ToggleRow("Channel posts", prefs.notifyChannelPosts) { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onToggleNotify(null, null, enabled, null)
            }
            ToggleRow("Mentions", prefs.notifyMentions) { onToggleNotify(it, null, null, null) }
            ToggleRow("Replies", prefs.notifyReplies) { onToggleNotify(null, it, null, null) }
            ToggleRow("Reactions", prefs.notifyReactions) { onToggleNotify(null, null, null, it) }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

            ProfileSectionHeader(Icons.Outlined.Storage, stringResource(R.string.profile_storage))
            ProfileRowItem(
                icon = Icons.Outlined.DeleteOutline,
                title = stringResource(R.string.settings_clear_cache),
                subtitle = "Media cache: ${FormatUtils.formatBytes(cacheStats.mediaBytes)}",
                onClick = onClearCache,
                testTag = "profile_clear_cache_row",
            )
            if (selfUser != null || diagnostics.hasEncryptedSession) {
                ProfileRowItem(
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    title = stringResource(R.string.profile_logout),
                    subtitle = "Wipes encrypted session and local cache",
                    onClick = onLogout,
                    tint = MaterialTheme.colorScheme.error,
                    testTag = "profile_logout_row",
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProfileSectionHeader(icon: ImageVector, title: String) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun ProfileRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = tint)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
