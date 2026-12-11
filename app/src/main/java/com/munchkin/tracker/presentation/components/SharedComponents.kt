package com.munchkin.tracker.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.munchkin.tracker.domain.model.Gender
import com.munchkin.tracker.ui.theme.*

@Composable
fun GameTimer(seconds: Long, modifier: Modifier = Modifier) {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    val text = if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = OnSurfaceVariant,
        modifier = modifier
    )
}

@Composable
fun GenderIcon(gender: Gender, size: Dp = 16.dp) {
    val (icon, color) = when (gender) {
        Gender.MALE -> "♂" to Primary
        Gender.FEMALE -> "♀" to Tertiary
    }
    Text(text = icon, color = color, fontSize = size.value.sp)
}

@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = OnBackground,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "Подтвердить",
    dismissText: String = "Отмена",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBright,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = Primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissText, color = OnSurfaceVariant) }
        }
    )
}
