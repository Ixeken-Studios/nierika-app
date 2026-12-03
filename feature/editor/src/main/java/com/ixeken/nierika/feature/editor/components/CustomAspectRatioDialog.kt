package com.ixeken.nierika.feature.editor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldDefaults
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

private val DecimalInputTransformation = InputTransformation {
    var hasDot = false
    val filtered = buildString(length) {
        for (i in 0 until length) {
            val ch = charAt(i)
            when {
                ch.isDigit() -> append(ch)
                ch == '.' && !hasDot -> {
                    hasDot = true
                    append(ch)
                }
            }
        }
    }
    if (filtered != asCharSequence().toString()) {
        replace(0, length, filtered)
    }
}

/**
 * Dialogo modal M3 Expressive para ingresar una relacion de aspecto personalizada X : Y
 * usando `TextField` tonal basado en `TextFieldState` y `TextFieldLabelPosition.Above()`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomAspectRatioDialog(
    initialPair: Pair<Float, Float>?,
    onDismiss: () -> Unit,
    onConfirm: (Pair<Float, Float>) -> Unit
) {
    val tokens = MaterialTheme.tokens
    val widthState = rememberTextFieldState(initialPair?.first?.toString()?.removeSuffix(".0") ?: "2")
    val heightState = rememberTextFieldState(initialPair?.second?.toString()?.removeSuffix(".0") ?: "1")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.custom_aspect_ratio_title),
                style = tokens.typography.title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = tokens.spacing.elementGap),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    state = widthState,
                    inputTransformation = DecimalInputTransformation,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    labelPosition = TextFieldLabelPosition.Above(),
                    label = { Text(stringResource(R.string.custom_aspect_ratio_width)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = tokens.textField.fieldShape,
                    colors = NierikaTextFieldDefaults.tonalColors(),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ":",
                    style = tokens.typography.headline,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.onSurface
                )
                TextField(
                    state = heightState,
                    inputTransformation = DecimalInputTransformation,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    labelPosition = TextFieldLabelPosition.Above(),
                    label = { Text(stringResource(R.string.custom_aspect_ratio_height)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = tokens.textField.fieldShape,
                    colors = NierikaTextFieldDefaults.tonalColors(),
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            ButtonWithAnimatedShape(
                onClick = {
                    val w = widthState.text.toString().toFloatOrNull() ?: 1f
                    val h = heightState.text.toString().toFloatOrNull() ?: 1f
                    if (w > 0f && h > 0f) {
                        onConfirm(Pair(w, h))
                    }
                }
            ) {
                Text(
                    text = stringResource(R.string.action_done),
                    style = tokens.typography.label,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    style = tokens.typography.label
                )
            }
        }
    )
}
