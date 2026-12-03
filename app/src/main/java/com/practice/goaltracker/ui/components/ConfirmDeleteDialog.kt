package com.practice.goaltracker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.MoneyColors

enum class ConfirmKind { Delete, Archive, Unarchive }

/**
 * "Are you sure?" for a goal. The card gives a short shake when it opens. Two choices:
 * the action (red for Delete) and Keep.
 */
@Composable
fun ConfirmGoalDialog(
    kind: ConfirmKind,
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GoalTheme.colors
    val accent = when (kind) {
        ConfirmKind.Delete -> MoneyColors.signalRed(colors.isDark)
        else -> Color(0xFF5E7A8C)
    }
    val title = when (kind) {
        ConfirmKind.Delete -> R.string.delete_confirm_title
        ConfirmKind.Archive -> R.string.archive_confirm_title
        ConfirmKind.Unarchive -> R.string.unarchive_confirm_title
    }
    val text = when (kind) {
        ConfirmKind.Delete -> R.string.delete_confirm_text
        ConfirmKind.Archive -> R.string.archive_confirm_text
        ConfirmKind.Unarchive -> R.string.unarchive_confirm_text
    }
    val action = when (kind) {
        ConfirmKind.Delete -> R.string.action_delete
        ConfirmKind.Archive -> R.string.detail_archive
        ConfirmKind.Unarchive -> R.string.detail_unarchive
    }
    val icon = if (kind == ConfirmKind.Delete) R.drawable.ic_delete else R.drawable.ic_archive

    // A quick left-right shake as the card appears.
    val shake = remember { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    val shakePx = with(LocalDensity.current) { 9.dp.toPx() }
    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        shake.animateTo(
            0f,
            keyframes {
                durationMillis = 460
                0f at 0
                -shakePx at 60
                shakePx at 130
                -shakePx * 0.8f at 200
                shakePx * 0.6f at 270
                -shakePx * 0.35f at 340
                shakePx * 0.15f at 400
                0f at 460
            },
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = shake.value }
                .clip(RoundedCornerShape(28.dp))
                .background(colors.card)
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(60.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(text, name),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mute,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(
                    label = stringResource(R.string.action_keep),
                    background = colors.key,
                    content = MaterialTheme.colorScheme.onBackground,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                DialogButton(
                    label = stringResource(action),
                    background = accent,
                    content = Color.White,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DialogButton(
    label: String,
    background: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = content)
    }
}
