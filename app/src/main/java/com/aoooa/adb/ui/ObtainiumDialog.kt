package com.aoooa.adb.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aoooa.adb.BuildConfig
import com.aoooa.adb.ui.i18n.Strings
import com.aoooa.adb.ui.i18n.localized
import org.json.JSONObject

private fun obtainiumUri(prereleases: Boolean): Uri {
    // Obtainium's single-app import expects a JSON string inside the app object.
    val settings = JSONObject()
        .put("includePrereleases", prereleases)
        .put("sortMethodChoice", "date")
        .put("versionSource", "source")
        // Override any global date-only extraction rule with the entire tag.
        .put("versionExtractionRegEx", "^.+$")
        .put("matchGroupToUse", "0")
        .put("installedVersionMatch", "name")
        // versionName is the exact tag. Its parenthesized suffix is outside
        // Obtainium's standard formats, including after an external update.
        .put("naiveStandardVersionDetection", true)
    val app = JSONObject()
        .put("id", BuildConfig.APPLICATION_ID)
        .put("url", FORK)
        .put("author", "saksonovdev")
        .put("name", "Aoooa ADB+")
        .put("additionalSettings", settings.toString())
    return Uri.Builder().scheme("obtainium").authority("app").appendPath(app.toString()).build()
}

private fun openObtainium(prereleases: Boolean, launch: (Intent) -> Unit): Boolean {
    val uri = obtainiumUri(prereleases)
    for (id in listOf("dev.imranr.obtainium", "dev.imranr.obtainium.fdroid")) {
        try {
            launch(Intent(Intent.ACTION_VIEW, uri).setPackage(id))
            return true
        } catch (_: ActivityNotFoundException) {
            continue
        } catch (_: SecurityException) {
            continue
        }
    }
    return false
}

@Composable
internal fun ObtainiumDialog(
    s: Strings, onDismiss: () -> Unit,
    launch: (Intent) -> Unit = LocalContext.current::startActivity
) {
    val context = LocalContext.current
    var prereleases by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    AdaptiveActionDialog(
        onDismissRequest = onDismiss,
        title = { Text("Obtainium") },
        text = {
            val scroll = rememberScrollState()
            LaunchedEffect(unavailable) { if (unavailable) scroll.scrollTo(0) }
            Column(Modifier.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (unavailable) Text(s.localized(
                    "无法打开 Obtainium。复制地址，安装 Obtainium 后点击“添加”，粘贴地址并选择下列设置。",
                    "Couldn’t open Obtainium. Copy the address, install Obtainium, tap Add, paste the address and choose the settings below.",
                    "Не удалось открыть Obtainium. Скопируйте адрес, установите Obtainium, нажмите «Добавить», вставьте адрес и выберите параметры ниже."
                ))
                Text(FORK)
                Text(s.localized(
                    "版本：完整发布标签（含序号）。按发布日期排序。",
                    "Version: full release tag including the build number. Sort by publication date.",
                    "Версия: полный тег с номером выпуска. Сортировка по дате публикации."
                ))
                Row(
                    Modifier.fillMaxWidth().toggleable(prereleases, role = Role.Checkbox) { prereleases = it },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(prereleases, onCheckedChange = null, modifier = Modifier.padding(12.dp))
                    Text(s.localized("包含预发布版本", "Include prereleases", "Включать тестовые выпуски"))
                }
                if (!unavailable) Text(s.localized(
                    "在 Obtainium 中确认导入并刷新列表。再次导入会覆盖此应用的设置。",
                    "Confirm the import in Obtainium and refresh the list. Reimporting replaces this app’s settings.",
                    "Подтвердите импорт в Obtainium и обновите список. Повторный импорт заменит настройки этого приложения в Obtainium."
                ))
                TextButton(onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("GitHub", FORK))
                    Toast.makeText(context, s.localized("已复制", "Copied", "Скопировано"), Toast.LENGTH_SHORT).show()
                }) { Text(s.localized("复制地址", "Copy address", "Скопировать адрес")) }
            }
        },
        confirmButton = {
            if (!unavailable) Button(onClick = {
                if (openObtainium(prereleases, launch)) onDismiss() else unavailable = true
            }) { Text(s.localized("打开", "Open", "Открыть")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}
