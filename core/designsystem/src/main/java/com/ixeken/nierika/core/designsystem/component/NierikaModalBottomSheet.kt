package com.ixeken.nierika.core.designsystem.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

/**
 * Envoltorio canonico para ModalBottomSheet que preserva la animacion de salida completa
 * antes de desmontar el nodo de composicion, restringe el arrastre al tirador superior
 * y registra BackHandler de forma centralizada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NierikaModalBottomSheet(
    isVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    ),
    containerColor: Color = MaterialTheme.tokens.modalSheet.containerSurface,
    contentColor: Color = MaterialTheme.tokens.colors.onSurface,
    shape: Shape = MaterialTheme.tokens.modalSheet.topCorner,
    dragHandle: @Composable (() -> Unit)? = {
        val handleColor = MaterialTheme.tokens.colors.onSurfaceVariant.copy(alpha = 0.4f)
        BottomSheetDefaults.DragHandle(
            color = handleColor,
            modifier = Modifier.pointerInput(onDismiss) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 24f) {
                        onDismiss()
                    }
                }
            }
        )
    },
    content: @Composable ColumnScope.() -> Unit
) {
    var isMounted by remember { mutableStateOf(isVisible) }

    LaunchedEffect(isVisible) {
        if (isVisible) {
            val wasMounted = isMounted
            isMounted = true
            if (wasMounted && !sheetState.isVisible) {
                sheetState.show()
            }
        } else if (isMounted) {
            try {
                if (sheetState.isVisible) {
                    sheetState.hide()
                }
            } finally {
                isMounted = false
            }
        }
    }

    if (!isMounted) return

    BackHandler(enabled = isVisible, onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = containerColor,
        contentColor = contentColor,
        shape = shape,
        dragHandle = dragHandle,
        modifier = modifier,
        content = content
    )
}
