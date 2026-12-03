package com.practice.goaltracker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.MoneyColors

enum class ConfirmKind { Delete, DeleteEntry, Archive, Unarchive }

/** The look of a notice: which colour family the icon and the main button use. */
enum class NoticeTone { Success, Info, Error }

/**
 * One popup card for the whole app: a round icon with soft rings, a title, one line of text and
 * one or two buttons. [shake] makes the card and icon wobble when it opens (used for "are you sure").
 */
@Composable
private fun PopupCard(
    icon: Int,
    accent: Color,
    title: String,
    message: String,
    shake: Boolean,
    onDismiss: () -> Unit,
    buttons: @Composable () -> Unit,
) {
    val colors = GoalTheme.colors
    val haptics = LocalHapticFeedback.current
    val reach = with(LocalDensity.current) { 18.dp.toPx() }
    // 0 -> 1 over the shake; the wave decays, so it settles like a real wobble.
    val progress = remember { Animatable(0f) }
    val pop = remember { Animatable(if (shake) 1f else 0.6f) }
    LaunchedEffect(Unit) {
        if (shake) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            progress.animateTo(1f, tween(760, easing = LinearEasing))
        } else {
            pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
        }
    }
    val wave = if (shake) {
        (Math.sin(progress.value * 2.0 * Math.PI * 4.0) * (1.0 - progress.value)).toFloat()
    } else {
        0f
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 300.dp)
                .fillMaxWidth()
                .graphicsLayer { translationX = wave * reach }
                .clip(RoundedCornerShape(28.dp))
                .background(colors.card)
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                        rotationZ = wave * 16f
                    }
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.mute,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            buttons()
        }
    }
}

/** "Are you sure?" for a goal. Shakes when it opens. Two choices: the action, and Keep. */
@Composable
fun ConfirmGoalDialog(
    kind: ConfirmKind,
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GoalTheme.colors
    val accent = when (kind) {
        ConfirmKind.Delete, ConfirmKind.DeleteEntry -> MoneyColors.signalRed(colors.isDark)
        else -> Color(0xFF5E7A8C)
    }
    val title = when (kind) {
        ConfirmKind.Delete -> R.string.delete_confirm_title
        ConfirmKind.DeleteEntry -> R.string.delete_entry_title
        ConfirmKind.Archive -> R.string.archive_confirm_title
        ConfirmKind.Unarchive -> R.string.unarchive_confirm_title
    }
    val text = when (kind) {
        ConfirmKind.Delete -> R.string.delete_confirm_text
        ConfirmKind.DeleteEntry -> R.string.delete_entry_text
        ConfirmKind.Archive -> R.string.archive_confirm_text
        ConfirmKind.Unarchive -> R.string.unarchive_confirm_text
    }
    val action = when (kind) {
        ConfirmKind.Delete, ConfirmKind.DeleteEntry -> R.string.action_delete
        ConfirmKind.Archive -> R.string.detail_archive
        ConfirmKind.Unarchive -> R.string.detail_unarchive
    }
    PopupCard(
        icon = if (kind == ConfirmKind.Delete || kind == ConfirmKind.DeleteEntry) R.drawable.ic_delete else R.drawable.ic_archive,
        accent = accent,
        title = stringResource(title),
        message = stringResource(text, name),
        shake = true,
        onDismiss = onDismiss,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PopupButton(
                label = stringResource(R.string.action_keep),
                background = colors.key,
                content = MaterialTheme.colorScheme.onBackground,
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            PopupButton(
                label = stringResource(action),
                background = accent,
                content = Color.White,
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** A short "it worked" (or "it did not work") message with one Got it button. */
@Composable
fun NoticeDialog(
    icon: Int,
    tone: NoticeTone,
    title: String,
    message: String,
    onDismiss: () -> Unit,
) {
    val colors = GoalTheme.colors
    val accent = when (tone) {
        NoticeTone.Success -> MoneyColors.signalGreen(colors.isDark)
        NoticeTone.Info -> Color(0xFF5E7A8C)
        NoticeTone.Error -> MoneyColors.signalRed(colors.isDark)
    }
    PopupCard(icon = icon, accent = accent, title = title, message = message, shake = false, onDismiss = onDismiss) {
        PopupButton(
            label = stringResource(R.string.action_got_it),
            background = accent,
            content = Color.White,
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PopupButton(
    label: String,
    background: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .height(46.dp)
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = content)
    }
}
