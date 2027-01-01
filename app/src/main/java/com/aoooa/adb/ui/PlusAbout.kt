package com.aoooa.adb.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aoooa.adb.BuildConfig
import com.aoooa.adb.ui.i18n.DiagnosticsStrings
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.i18n.Strings
import com.aoooa.adb.ui.i18n.localized

internal val isPlusBuild = BuildConfig.APPLICATION_ID == "com.github.saksonovdev.aoooa.adb"
internal const val FORK = "https://github.com/saksonovdev/aoooa-adbplus"
private const val ORIGINAL = "https://github.com/aoooa101/aoooa-adb-android"
private const val AUTHOR_ORCID = "0009-0006-1511-466X"

internal class ProjectLinks(val ref: String, val lang: String, val open: (String) -> Unit) {
    val help = if (isPlusBuild) "$FORK/blob/$ref/docs/${I18n.helpFile(lang)}"
        else "$ORIGINAL/blob/main/docs/${when (lang) {
            "zh" -> "help.md"
            "ru" -> "help_ru.md"
            else -> "help_en.md"
        }}"
    val feedback = if (isPlusBuild) "$FORK/issues" else "$ORIGINAL/issues/new/choose"
}

@Composable
internal fun projectLinks(lang: String): ProjectLinks {
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val ref = remember(context) {
        if (isPlusBuild) context.assets.open("plus-source.txt").bufferedReader().use { it.readText().trim() } else "main"
    }
    return ProjectLinks(ref, lang) { url ->
        try {
            browser.openUri(url)
        } catch (e: RuntimeException) {
            if (e !is IllegalArgumentException && e !is android.content.ActivityNotFoundException && e !is SecurityException) throw e
            context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("URL", url))
            Toast.makeText(context, DiagnosticsStrings(lang).linkCopied, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
internal fun PlusAbout(s: Strings) {
    val context = LocalContext.current
    val lang = s.localized("zh", "en", "ru")
    val links = projectLinks(lang)
    val ref = links.ref
    val open = links.open
    val releaseDay = BuildConfig.VERSION_NAME.substringBefore('-').split('.')
    val releaseDate = if (lang == "ru") releaseDay.reversed().joinToString(".") else releaseDay.joinToString("-")
    val source = s.localized("此版本的源代码", "Source for this build", "Исходный код этой сборки")
    val gpl = s.localized("GNU GPL 第 3 版", "GNU GPL version 3", "Лицензия GNU GPL v3")
    val notices = s.localized("第三方声明", "Third-party notices", "Сторонние компоненты")
    var document by remember { mutableStateOf<String?>(null) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            s.localized(
                "aoooa-adb 的非官方分支",
                "Unofficial fork of aoooa-adb",
                "Неофициальный форк aoooa-adb"
            ),
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
        )
        TextButton(
            onClick = { open("https://orcid.org/$AUTHOR_ORCID") },
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
        ) {
            val author = "© 2026 aoooa\nORCID $AUTHOR_ORCID"
            Text(
                // Figure dashes allow line breaks between groups and keep accessibility offsets aligned.
                author.replace('-', '\u2012'),
                modifier = Modifier.semantics { text = AnnotatedString(author) },
                style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading),
                textAlign = TextAlign.Center
            )
        }
        Text(
            "ADB+ © saksonovdev · $releaseDate",
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
        )
        val action = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        Button(onClick = { open("$FORK/tree/$ref") }, modifier = action) {
            Text(source, textAlign = TextAlign.Center)
        }
        OutlinedButton(onClick = { open("$FORK/archive/$ref.zip") }, modifier = action) {
            Text(s.localized("下载源代码 (ZIP)", "Download source (ZIP)", "Скачать исходники (ZIP)"), textAlign = TextAlign.Center)
        }
        OutlinedButton(onClick = { open("$FORK/releases") }, modifier = action) {
            Text(s.localized("Aoooa ADB+ 版本", "Aoooa ADB+ releases", "Релизы Aoooa ADB+"), textAlign = TextAlign.Center)
        }
        var showObtainium by remember { mutableStateOf(false) }
        OutlinedButton(onClick = { showObtainium = true }, modifier = action) {
            Text(s.localized("通过 Obtainium 更新", "Updates via Obtainium", "Обновления через Obtainium"),
                textAlign = TextAlign.Center)
        }
        if (showObtainium) ObtainiumDialog(s, onDismiss = { showObtainium = false })
        OutlinedButton(onClick = { open(ORIGINAL) }, modifier = action) {
            Text(s.localized("原项目 aoooa-adb", "Original aoooa-adb project", "Оригинальный проект aoooa-adb"), textAlign = TextAlign.Center)
        }
        val showHelp = helpAction(links)
        OutlinedButton(onClick = showHelp, modifier = action) {
            Text(s.aboutHelpDocs, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            s.localized(
                "您可以根据 GNU GPL 第 3 版或任何更高版本修改并重新分发此程序。本程序不提供任何担保。",
                "You may modify and redistribute this program under GNU GPL version 3 or any later version. It comes without warranty.",
                "Программу можно изменять и распространять на условиях GNU GPL версии 3 или любой более поздней версии. Гарантии не предоставляются."
            ),
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center
        )
        OutlinedButton(onClick = { document = "LICENSE" }, modifier = action) {
            Text(gpl, textAlign = TextAlign.Center)
        }
        OutlinedButton(onClick = { document = "THIRD_PARTY_NOTICES" }, modifier = action) {
            Text(notices, textAlign = TextAlign.Center)
        }
    }

    document?.let { file ->
        val paragraphs = remember(file) {
            context.assets.open(file).bufferedReader().use { it.readText() }.split("\n\n")
        }
        AdaptiveActionDialog(
            onDismissRequest = { document = null },
            title = { Text(if (file == "LICENSE") gpl else notices) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(paragraphs) { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { document = null }) { Text(s.close) } }
        )
    }
}
