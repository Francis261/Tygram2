package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TygramPositive
import com.example.ui.theme.TygramWarning
import com.example.ui.util.FormatUtils

/** Minimalist geometric Tygram mark combining a timeline bar with a sleek paper plane. */
@Composable
fun TygramMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    primaryColor: Color = MaterialTheme.colorScheme.onBackground,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Left horizontal timeline wing
        drawRect(
            color = primaryColor,
            topLeft = Offset(w * 0.08f, h * 0.44f),
            size = androidx.compose.ui.geometry.Size(w * 0.30f, h * 0.13f),
        )
        // Right horizontal timeline wing
        drawRect(
            color = primaryColor,
            topLeft = Offset(w * 0.68f, h * 0.44f),
            size = androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.13f),
        )
        // Stem forming T
        drawRect(
            color = primaryColor,
            topLeft = Offset(w * 0.44f, h * 0.56f),
            size = androidx.compose.ui.geometry.Size(w * 0.13f, h * 0.34f),
        )
        // Accent notch
        val notch = Path().apply {
            moveTo(w * 0.42f, h * 0.43f)
            lineTo(w * 0.50f, h * 0.51f)
            lineTo(w * 0.42f, h * 0.59f)
            close()
        }
        drawPath(path = notch, color = accentColor)

        // Geometric plane silhouette intersecting top
        val plane = Path().apply {
            moveTo(w * 0.26f, h * 0.35f)
            lineTo(w * 0.80f, h * 0.12f)
            lineTo(w * 0.63f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.45f)
            close()
        }
        drawPath(path = plane, color = primaryColor)
    }
}

@Composable
fun TygramAvatar(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    showOnlineDot: Boolean = false,
) {
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = FormatUtils.initials(label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(TygramPositive)
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
            )
        }
    }
}

@Composable
fun EngineStatusPill(
    isReady: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (isReady) TygramPositive else TygramWarning
    val icon = if (isReady) Icons.Outlined.Lock else Icons.Outlined.WifiOff
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
        )
    }
}

@Composable
fun TygramEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    primaryTestTag: String = "empty_primary_button",
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryTestTag: String = "empty_secondary_button",
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp)
            .widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (primaryActionLabel != null && onPrimaryAction != null) {
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onPrimaryAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(48.dp)
                    .testTag(primaryTestTag),
            ) {
                Text(primaryActionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSecondaryAction,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(48.dp)
                    .testTag(secondaryTestTag),
            ) {
                Text(
                    secondaryActionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
    }
}

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = "Verified channel",
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.size(15.dp),
    )
}
