package com.aoooa.adb.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aoooa.adb.ui.i18n.I18n
import com.aoooa.adb.ui.i18n.localized
import kotlinx.coroutines.launch

@Composable
internal fun helpAction(links: ProjectLinks): () -> Unit {
    if (!isPlusBuild) return { links.open(links.help) }
    var visible by remember { mutableStateOf(false) }
    if (visible) key(links.lang) { OfflineGuide(links) { visible = false } }
    return { visible = true }
}

private val link = Regex("""\[([^]]+)]\(([^)]+)\)""")

internal fun guideBlocks(markdown: String): List<String> {
    // Replace the source document's GitHub anchor list with a native outline.
    var outline = false
    return markdown.replace("\r\n", "\n").split(Regex("\n\\s*\n")).mapNotNull { block ->
        val text = block.trim()
        if (text.startsWith("## ")) outline = text in setOf("## Содержание", "## Contents", "## 目录")
        if (outline || text.isEmpty() || text == "---") null else text
    }
}

@Composable
private fun OfflineGuide(links: ProjectLinks, close: () -> Unit) {
    val context = LocalContext.current
    val s = I18n.forLanguage(links.lang)
    val blocks = remember(links.lang) {
        val path = "docs/${I18n.helpFile(links.lang)}"
        context.assets.open(path).bufferedReader().use { guideBlocks(it.readText()) }
    }
    val contents = s.localized("目录", "Contents", "Содержание")
    val scroll = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(onClick = { expanded = true }) { Icon(Icons.Filled.Menu, contents) }
                        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                            blocks.forEachIndexed { index, block ->
                                if (block.startsWith("## ")) DropdownMenuItem(
                                    text = { Text(block.removePrefix("## ")) },
                                    onClick = {
                                        expanded = false
                                        scope.launch { scroll.scrollToItem(index) }
                                    }
                                )
                            }
                        }
                    }
                    Text(s.aboutHelpDocs, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { links.open(links.help) }) { Icon(Icons.Filled.OpenInNew, "GitHub") }
                    IconButton(onClick = close) { Icon(Icons.Filled.Close, s.close) }
                }
                LazyColumn(state = scroll, contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(blocks.size) { index ->
                        val block = blocks[index]
                        val code = block.startsWith('`') && block.endsWith('`') && block.count { it == '`' } == 2
                        val text = if (code) block.drop(1).dropLast(1) else block
                            .trimStart('#', ' ').replace("**", "").replace(link, "$1")
                            .replace(Regex("\n(?![-*|]|\\d+\\.)\\s*"), " ")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SelectionContainer(Modifier.weight(1f)) {
                                Text(text, style = when {
                                    code -> MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                    block.startsWith('#') -> MaterialTheme.typography.titleLarge
                                    else -> MaterialTheme.typography.bodyMedium
                                })
                            }
                            if (code) IconButton(onClick = {
                                context.getSystemService(ClipboardManager::class.java)
                                    .setPrimaryClip(ClipData.newPlainText("ADB", text))
                                Toast.makeText(context, s.localized("已复制", "Copied", "Скопировано"), Toast.LENGTH_SHORT).show()
                            }) { Icon(Icons.Filled.ContentCopy, "${s.copy}: $text") }
                        }
                    }
                }
            }
        }
    }
}
