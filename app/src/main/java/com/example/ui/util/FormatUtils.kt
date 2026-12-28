package com.example.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    fun relativeTime(epochSec: Long): String {
        if (epochSec <= 0L) return ""
        val nowSec = System.currentTimeMillis() / 1000L
        val diff = (nowSec - epochSec).coerceAtLeast(0L)
        return when {
            diff < 60L -> "${diff}s"
            diff < 3600L -> "${diff / 60L}m"
            diff < 86_400L -> "${diff / 3600L}h"
            diff < 604_800L -> "${diff / 86_400L}d"
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochSec * 1000L))
        }
    }

    fun compactCount(value: Int): String = when {
        value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000f)
        value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000f)
        else -> value.toString()
    }

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0L -> "0 B"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f))
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "T"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.getDefault())
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase(Locale.getDefault())
        }
    }
}
