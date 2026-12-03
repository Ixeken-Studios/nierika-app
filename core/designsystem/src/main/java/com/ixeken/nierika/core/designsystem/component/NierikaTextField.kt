package com.ixeken.nierika.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaHorizontalShake

/**
 * Proveedor unificado de estilos Material 3 Expressive para campos de texto en Nierika.
 * Reutiliza `TextFieldDefaults.tonalColors()` cacheado en `ColorScheme` para eliminar asignaciones
 * por recomposicion y mantener paridad cromatica en Claro, Oscuro, Negro Puro OLED y Dynamic Color.
 */
object NierikaTextFieldDefaults {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun tonalColors(): TextFieldColors = TextFieldDefaults.tonalColors()
}

/**
 * Icono posterior reutilizable para campos Expressive.
 * Prioriza el glifo semantico de error y ofrece limpieza rapida cuando existe texto capturado.
 */
@Composable
fun NierikaTextFieldTrailingIcon(
    hasText: Boolean,
    isError: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    when {
        isError -> {
            Icon(
                painter = painterResource(NierikaIcons.Error),
                contentDescription = stringResource(R.string.action_error_description),
                tint = tokens.textField.errorColor,
                modifier = modifier.size(tokens.textField.iconSize)
            )
        }
        hasText -> {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onClear()
                },
                modifier = modifier
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.Close),
                    contentDescription = stringResource(R.string.action_clear),
                    tint = tokens.textField.supportingColor,
                    modifier = Modifier.size(NierikaPrimitives.space20)
                )
            }
        }
    }
}

/**
 * Texto inferior reutilizable que sustituye apoyo por mensaje de error con region TalkBack viva.
 */
@Composable
fun NierikaTextFieldSupportingText(
    errorMessage: String? = null,
    supportingText: String? = null,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    when {
        !errorMessage.isNullOrEmpty() -> {
            Text(
                text = errorMessage,
                color = tokens.textField.errorColor,
                style = MaterialTheme.typography.bodySmall,
                modifier = modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                }
            )
        }
        !supportingText.isNullOrEmpty() -> {
            Text(
                text = supportingText,
                color = tokens.textField.supportingColor,
                style = MaterialTheme.typography.bodySmall,
                modifier = modifier
            )
        }
    }
}

/**
 * Campo seguro Material 3 Expressive basado en `SecureTextField` tonal sin bordes
 * para captura y verificacion de PIN en la boveda privada.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NierikaSecurePinField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    errorMessage: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    onKeyboardAction: (() -> Unit)? = null
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    var isPinVisible by rememberSaveable { mutableStateOf(false) }
    var errorShakeTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(isError, errorMessage) {
        if (isError) {
            haptic.performHapticFeedback(HapticFeedbackType.Reject)
            errorShakeTrigger++
        }
    }

    SecureTextField(
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .nierikaHorizontalShake(trigger = errorShakeTrigger),
        labelPosition = TextFieldLabelPosition.Above(),
        label = { Text(text = label) },
        textObfuscationMode = if (isPinVisible) {
            TextObfuscationMode.Visible
        } else {
            TextObfuscationMode.RevealLastTyped
        },
        isError = isError,
        supportingText = if (!errorMessage.isNullOrEmpty()) {
            { NierikaTextFieldSupportingText(errorMessage = errorMessage) }
        } else null,
        trailingIcon = {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    isPinVisible = !isPinVisible
                }
            ) {
                Icon(
                    painter = painterResource(
                        if (isPinVisible) NierikaIcons.VisibilityOff else NierikaIcons.Visibility
                    ),
                    contentDescription = stringResource(
                        if (isPinVisible) R.string.action_hide_pin else R.string.action_show_pin
                    ),
                    tint = if (isError) tokens.textField.errorColor else tokens.textField.supportingColor,
                    modifier = Modifier.size(NierikaPrimitives.space20)
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = imeAction
        ),
        onKeyboardAction = onKeyboardAction?.let { action ->
            KeyboardActionHandler { action() }
        },
        shape = tokens.textField.fieldShape,
        colors = NierikaTextFieldDefaults.tonalColors()
    )
}
