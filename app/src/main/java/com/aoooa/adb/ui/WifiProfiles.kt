package com.aoooa.adb.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aoooa.adb.Prefs
import com.aoooa.adb.adb.TcpEndpoint
import com.aoooa.adb.ui.connect.acceptsTcpAddressDraft
import com.aoooa.adb.ui.i18n.Strings
import com.aoooa.adb.ui.i18n.localized
import com.aoooa.adb.ui.i18n.tcpConnect

@Composable
internal fun WifiProfiles(s: Strings, current: String, onSelect: (String) -> Unit) {
    val title = s.localized("Wi-Fi 配置", "Wi-Fi profiles", "Профили Wi-Fi")
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Bookmarks, null)
        Spacer(Modifier.width(8.dp))
        Text(title)
    }
    if (!open) return

    var profiles by remember { mutableStateOf(Prefs.wifiProfiles) }
    var editing by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<String?>(null) }
    fun save(updated: Map<String, TcpEndpoint>) {
        Prefs.wifiProfiles = updated
        profiles = updated
    }
    val original = editing
    val remove = removing
    if (original != null) {
        var name by remember(original) { mutableStateOf(original) }
        var address by remember(original) { mutableStateOf(profiles[original]?.display ?: current) }
        val endpoint = TcpEndpoint.parse(address)?.takeIf { acceptsTcpAddressDraft(it.display) }
        val duplicate = name.trim() != original && name.trim() in profiles
        AdaptiveActionDialog(
            onDismissRequest = { editing = null }, title = { Text(title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, singleLine = true, isError = duplicate,
                        label = { Text(s.localized("名称", "Name", "Название")) })
                    if (duplicate) Text(s.localized("名称已存在", "Name already in use", "Это имя уже занято"))
                    OutlinedTextField(address, { address = it }, singleLine = true,
                        isError = address.isNotBlank() && endpoint == null, label = { Text(s.tcpConnect.hint) })
                    Text(endpoint?.display ?: s.tcpConnect.invalid)
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank() && !duplicate && endpoint != null, onClick = {
                    save(profiles - original + (name.trim() to requireNotNull(endpoint)))
                    editing = null
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(s.cancel) } }
        )
    } else if (remove != null) {
        AdaptiveActionDialog(
            onDismissRequest = { removing = null }, title = { Text(s.delete) },
            text = { ScrollableDialogText("$remove\n${profiles.getValue(remove).display}") },
            confirmButton = { Button(onClick = { save(profiles - remove); removing = null }) { Text(s.delete) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(s.cancel) } }
        )
    } else {
        AdaptiveActionDialog(
            onDismissRequest = { open = false }, title = { Text(title) },
            text = {
                LazyColumn {
                    item { Text(s.localized("选择后仅填入地址。", "Selecting a profile only fills in the address.",
                        "Выберите профиль, чтобы подставить адрес без подключения.")) }
                    items(profiles.keys.toList(), key = { it }) { name ->
                        val address = profiles.getValue(name).display
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { onSelect(address); open = false }
                                .padding(vertical = 12.dp)) {
                                Text(name)
                                Text(address, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { editing = name }) { Icon(Icons.Filled.Edit, "${s.edit}: $name") }
                            IconButton(onClick = { removing = name }) { Icon(Icons.Filled.Delete, "${s.delete}: $name") }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { editing = "" }) { Text(s.add) } },
            dismissButton = { TextButton(onClick = { open = false }) { Text(s.close) } }
        )
    }
}
