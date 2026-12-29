package com.aoooa.adb.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.aoooa.adb.ui.i18n.Strings
import com.aoooa.adb.ui.i18n.localized

@Composable
internal fun ConfirmRunOption(s: Strings, checked: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, change)
        Text(s.localized("执行前确认", "Confirm before running", "Спрашивать перед запуском"))
    }
}

@Composable
internal fun ConfirmCommand(
    s: Strings, action: String, command: String, target: String,
    onDismiss: () -> Unit, onConfirm: () -> Unit
) {
    AdaptiveActionDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.localized("执行命令？", "Run command?", "Выполнить команду?")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(action)
                Text(target, color = MaterialTheme.colorScheme.primary)
                Text(command, fontFamily = FontFamily.Monospace)
                Text(s.localized("此操作可能无法撤销。", "This action may be irreversible.",
                    "Это действие может быть необратимым."))
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(s.cancel) } },
        confirmButton = { Button(onClick = onConfirm) { Text(s.confirm) } }
    )
}
