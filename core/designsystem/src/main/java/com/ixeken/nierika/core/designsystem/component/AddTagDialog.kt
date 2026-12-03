package com.ixeken.nierika.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens

private val LetterOnlyInputTransformation = InputTransformation {
    val filtered = buildString(length) {
        for (i in 0 until length) {
            val ch = charAt(i)
            if (ch.isLetter()) append(ch)
        }
    }
    if (filtered != asCharSequence().toString()) {
        replace(0, length, filtered)
    }
}

/**
 * Dialogo unificado Material 3 Expressive para agregar una nueva etiqueta (#tag) a fotos o albumes.
 * Permite estrictamente una sola palabra compuesta unicamente por letras usando `TextField` tonal
 * con `TextFieldState`, `InputTransformation` y `TextFieldLabelPosition.Above()`.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddTagDialog(
    existingTags: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onConfirmAddTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tagState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens

    val isDuplicate by remember(existingTags) {
        derivedStateOf {
            val current = tagState.text.toString()
            current.isNotEmpty() && existingTags.any { it.equals(current, ignoreCase = true) }
        }
    }
    val hasText by remember {
        derivedStateOf { tagState.text.isNotEmpty() }
    }
    val canAdd by remember(existingTags) {
        derivedStateOf {
            val trimmed = tagState.text.toString().trim()
            trimmed.isNotBlank() && existingTags.none { it.equals(trimmed, ignoreCase = true) }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier
    ) {
        Surface(
            shape = tokens.shapes.large,
            color = tokens.colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(tokens.spacing.sectionGap),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
            ) {
                Box(
                    modifier = Modifier
                        .size(tokens.spacing.touchTargetMin)
                        .clip(tokens.shapes.pill)
                        .background(tokens.colors.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Tag),
                        contentDescription = null,
                        tint = tokens.colors.onPrimaryContainer,
                        modifier = Modifier.size(tokens.textField.iconSize)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
                ) {
                    Text(
                        text = stringResource(R.string.add_tag_dialog_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.colors.onSurface
                    )
                    Text(
                        text = stringResource(R.string.add_tag_dialog_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.colors.onSurfaceVariant
                    )
                }

                TextField(
                    state = tagState,
                    inputTransformation = LetterOnlyInputTransformation,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    labelPosition = TextFieldLabelPosition.Above(),
                    label = { Text(text = stringResource(R.string.info_tags_title)) },
                    prefix = {
                        Text(
                            text = "#",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.colors.primary
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.add_tag_dialog_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textField.placeholderColor
                        )
                    },
                    trailingIcon = {
                        NierikaTextFieldTrailingIcon(
                            hasText = hasText,
                            isError = isDuplicate,
                            onClear = { tagState.clearText() }
                        )
                    },
                    isError = isDuplicate,
                    supportingText = if (isDuplicate) {
                        {
                            NierikaTextFieldSupportingText(
                                errorMessage = stringResource(R.string.tag_already_exists)
                            )
                        }
                    } else null,
                    shape = tokens.textField.fieldShape,
                    colors = NierikaTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    onKeyboardAction = KeyboardActionHandler {
                        val trimmed = tagState.text.toString().trim()
                        if (trimmed.isNotBlank() && !isDuplicate) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onConfirmAddTag(trimmed)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Spacer(modifier = Modifier.height(tokens.spacing.inlineGap))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = tokens.shapes.medium,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = tokens.colors.onSurfaceVariant
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    TextButton(
                        onClick = {
                            val trimmed = tagState.text.toString().trim()
                            if (canAdd) {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onConfirmAddTag(trimmed)
                            }
                        },
                        enabled = canAdd,
                        shape = tokens.shapes.medium,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = tokens.colors.primary,
                            disabledContentColor = tokens.colors.onSurface.copy(alpha = 0.38f)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.action_add_tag),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
