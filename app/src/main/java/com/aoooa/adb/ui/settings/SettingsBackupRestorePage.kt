package com.aoooa.adb.ui.settings

import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import com.aoooa.adb.ui.i18n.localized
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoooa.adb.ui.SettingsSubPage
import com.aoooa.adb.ui.i18n.Strings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 备份与恢复二级视图：负责应用配置与 ADB 密钥凭据的导出与导入
 */
@Composable
internal fun SettingsBackupRestorePage(
    s: Strings,
    onExport: (String, Boolean) -> Unit,
    importBackupLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    onExportKey: () -> Unit,
    onImportKey: () -> Unit,
    onNavigate: (SettingsSubPage) -> Unit,
) {
    var sensitive by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onNavigate(SettingsSubPage.ROOT) }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = s.back)
            }
            Text(
                text = s.settingsBackupTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 软件配置备份与恢复
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(s.backupAppConfigTitle, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(s.localized("外观、语言、扫描设置和命令", "Appearance, language, scan settings and commands",
                            "Оформление, язык, параметры поиска устройств и команды"), style = MaterialTheme.typography.bodySmall)
                        McpExportChoice(s, sensitive) { sensitive = it }
                        Spacer(Modifier.height(12.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val ts = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                    onExport("aoooa_adb_backup_$ts.json", sensitive)
                                    sensitive = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.backupExportConfigBtn, textAlign = TextAlign.Center)
                            }

                            OutlinedButton(
                                onClick = {
                                    importBackupLauncher.launch(arrayOf("application/json", "text/*"))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.backupImportConfigBtn, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }

            // ADB 密钥凭据迁移（换机免重新授权）
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(s.backupKeyTitle, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(s.backupKeyDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onExportKey() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.backupExportKeyBtn, textAlign = TextAlign.Center)
                            }

                            OutlinedButton(
                                onClick = { onImportKey() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.backupImportKeyBtn, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun McpExportChoice(s: Strings, checked: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onCheckedChange = change)
        Text(s.localized("包含 MCP 设置和令牌", "Include MCP settings and token", "Добавить настройки и токен MCP"))
    }
    if (checked) Text(s.localized(
        "令牌、端口和规则将以明文保存。请勿分享此文件。",
        "The token, port and rules are saved in plain text. Keep this file private.",
        "Токен, порт и правила сохранятся без шифрования. Не передавайте файл другим людям."
    ), color = MaterialTheme.colorScheme.error)
}
