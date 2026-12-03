package com.practice.goaltracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.practice.goaltracker.R
import com.practice.goaltracker.ui.theme.GoalTheme
import com.practice.goaltracker.ui.theme.MoneyColors

/** "Are you sure?" before a goal is deleted. Delete is red, Cancel is quiet. */
@Composable
fun ConfirmDeleteDialog(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val red = MoneyColors.signalRed(GoalTheme.colors.isDark)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = GoalTheme.colors.card,
        icon = {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(red.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = red, modifier = Modifier.size(26.dp))
            }
        },
        title = {
            Text(
                text = stringResource(R.string.delete_confirm_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.delete_confirm_text, name),
                style = MaterialTheme.typography.bodyMedium,
                color = GoalTheme.colors.mute,
                textAlign = TextAlign.Center,
            )
        },
        confirmButton = {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(red)
                    .clickable(role = Role.Button, onClick = onConfirm)
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.action_delete),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = GoalTheme.colors.mute)
            }
        },
    )
}
