package com.aoooa.adb.ui

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

// With a keyboard in landscape the title and actions alone can exceed the
// available height. Let the whole form scroll within the dialog's safe area.
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CommandEditorDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable (viewportHeight: Dp) -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit
) {
    val size = availableDialogSize()
    // In split screen the platform already limits the dialog to the space
    // above the keyboard and inside the task. Compose 1.7 overrides both
    // dimensions when usePlatformDefaultWidth is false, losing that limit.
    val multiWindow = (LocalView.current.context as? Activity)?.isInMultiWindowMode == true
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = multiWindow, decorFitsSystemWindows = false)
    ) {
        // Compose 1.7 sets adjustResize through Android 11. Later floating
        // windows can pan the form a second time after IME padding is applied.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect {
                val mode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                if (window != null && window.attributes.softInputMode != mode) window.setSoftInputMode(mode)
            }
        }
        Surface(
            modifier = Modifier
                .width((size.width - 32.dp).coerceIn(0.dp, 720.dp))
                .heightIn(max = size.height)
                .safeDrawingPadding(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            BoxWithConstraints {
                val viewportHeight = maxHeight
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProvideTextStyle(MaterialTheme.typography.titleLarge, title)
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text(viewportHeight) }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dismissButton()
                        confirmButton()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CommandEditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    viewportHeight: Dp,
    maxLines: Int = Int.MAX_VALUE
) {
    // Let one line take its natural height if the label and padding would
    // otherwise squeeze out the text. Keep multiline input enabled.
    val density = LocalDensity.current
    val line = with(density) { LocalTextStyle.current.lineHeight.toDp() }
    val heightLimit = viewportHeight.coerceAtLeast(OutlinedTextFieldDefaults.MinHeight + line)
    val bottomPadding = OutlinedTextFieldDefaults.contentPadding().calculateBottomPadding()

    // Pasting more lines can grow an already focused field without resizing
    // its scroll container. Reveal the new bounds once, then allow free scrolling.
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var height by remember { mutableIntStateOf(0) }
    LaunchedEffect(focused, height, viewportHeight) {
        if (!focused || height == 0) return@LaunchedEffect
        val target = with(density) {
            if (height <= viewportHeight.roundToPx()) null else {
                // Only the editable line needs to fit above the keyboard.
                val bottom = height - bottomPadding.toPx()
                Rect(0f, bottom - minOf(line, viewportHeight).toPx(), 1f, bottom)
            }
        }
        requester.bringIntoView(target)
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        maxLines = maxLines,
        modifier = Modifier.fillMaxWidth()
            .heightIn(max = heightLimit)
            .bringIntoViewRequester(requester)
            .onFocusChanged { focused = it.isFocused }
            .onSizeChanged { height = it.height }
    )
}
