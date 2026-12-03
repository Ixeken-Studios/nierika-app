package com.ixeken.nierika.feature.viewer.components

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
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimeInputDefaults
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimeScroll
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.FilledTonalButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedButtonGroup
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.NierikaHorizontalAnimatedContent
import java.util.Calendar
import java.util.TimeZone

private enum class EditDateTimeMode {
    DATE,
    TIME
}

/**
 * Dialogo modal Material 3 Expressive para ajustar interactivamente la fecha y hora de captura de un archivo.
 * Mantiene `DatePicker` para fecha y emplea `TimeScroll` con paleta vibrante y alternancia a `TimeInput`
 * para la seleccion de hora.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditDateTimeDialog(
    initialTimestampMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current
    val initialCalendar = remember(initialTimestampMillis) {
        Calendar.getInstance().apply {
            timeInMillis = if (initialTimestampMillis > 0) initialTimestampMillis else System.currentTimeMillis()
        }
    }

    // Inicializar estado del DatePicker con el dia en UTC para evitar desfases de zona horaria
    val utcInitialDateMillis = remember(initialCalendar) {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(
                initialCalendar.get(Calendar.YEAR),
                initialCalendar.get(Calendar.MONTH),
                initialCalendar.get(Calendar.DAY_OF_MONTH),
                0, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
        }
        utcCal.timeInMillis
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = utcInitialDateMillis
    )

    val context = LocalContext.current
    val isSystem24Hour = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialCalendar.get(Calendar.HOUR_OF_DAY),
        initialMinute = initialCalendar.get(Calendar.MINUTE),
        is24Hour = isSystem24Hour
    )

    var currentMode by remember { mutableStateOf(EditDateTimeMode.DATE) }
    var isKeyboardTimeInput by remember { mutableStateOf(false) }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.timePicker.dialogPadding, vertical = tokens.spacing.sectionGap)
    ) {
        Surface(
            shape = tokens.shapes.large,
            color = tokens.timePicker.dialogSurface,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(tokens.timePicker.dialogPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.edit_date_time_title),
                    style = tokens.typography.title,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.onSurface
                )

                Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

                val dateLabel = stringResource(R.string.action_change_date)
                val timeLabel = stringResource(R.string.action_change_time)

                NierikaConnectedButtonGroup(
                    items = listOf(EditDateTimeMode.DATE, EditDateTimeMode.TIME),
                    selectedItem = currentMode,
                    onItemSelected = { currentMode = it },
                    labelProvider = { mode ->
                        when (mode) {
                            EditDateTimeMode.DATE -> dateLabel
                            EditDateTimeMode.TIME -> timeLabel
                        }
                    },
                    iconProvider = { mode ->
                        when (mode) {
                            EditDateTimeMode.DATE -> NierikaIcons.CalendarToday
                            EditDateTimeMode.TIME -> NierikaIcons.Schedule
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(tokens.spacing.screenPadding))

                NierikaHorizontalAnimatedContent(
                    targetState = currentMode,
                    isForward = { initial, target -> target.ordinal >= initial.ordinal },
                    contentAlignment = Alignment.Center,
                    label = "dateTimeModeTransition",
                    modifier = Modifier.fillMaxWidth()
                ) { mode ->
                    when (mode) {
                        EditDateTimeMode.DATE -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(tokens.timePicker.panelShape)
                                    .background(tokens.timePicker.panelSurface)
                                    .padding(tokens.spacing.elementGap),
                                contentAlignment = Alignment.Center
                            ) {
                                DatePicker(
                                    state = datePickerState,
                                    title = null,
                                    headline = null,
                                    showModeToggle = false,
                                    colors = DatePickerDefaults.colors(
                                        containerColor = tokens.timePicker.panelSurface,
                                        selectedDayContainerColor = tokens.colors.primary,
                                        selectedDayContentColor = tokens.colors.onPrimary,
                                        todayDateBorderColor = tokens.colors.primary
                                    )
                                )
                            }
                        }
                        EditDateTimeMode.TIME -> {
                            val vibrantColors = TimePickerDefaults.vibrantColors(
                                containerColor = tokens.timePicker.panelSurface
                            )
                            val pickerShapes = TimePickerDefaults.shapes(
                                timeFieldShape = tokens.timePicker.timeFieldShape,
                                periodSelectorShape = tokens.timePicker.periodSelectorShape
                            )
                            val modeToggleButton: @Composable () -> Unit = {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        isKeyboardTimeInput = !isKeyboardTimeInput
                                    },
                                    modifier = Modifier.size(tokens.spacing.touchTargetMin)
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (isKeyboardTimeInput) NierikaIcons.Schedule else NierikaIcons.Keyboard
                                        ),
                                        contentDescription = stringResource(
                                            if (isKeyboardTimeInput) {
                                                R.string.time_picker_switch_to_scroll
                                            } else {
                                                R.string.time_picker_switch_to_keyboard
                                            }
                                        ),
                                        tint = tokens.colors.onSurfaceVariant
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(tokens.timePicker.panelShape)
                                    .background(tokens.timePicker.panelSurface)
                                    .padding(
                                        vertical = tokens.spacing.sectionGap,
                                        horizontal = tokens.spacing.mediumGap
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when (isKeyboardTimeInput) {
                                    true -> {
                                        TimeInput(
                                            state = timePickerState,
                                            shapes = pickerShapes,
                                            toggle = modeToggleButton,
                                            colors = TimeInputDefaults.vibrantColors(
                                                containerColor = tokens.timePicker.panelSurface
                                            )
                                        )
                                    }
                                    false -> {
                                        TimeScroll(
                                            state = timePickerState,
                                            shapes = pickerShapes,
                                            toggle = modeToggleButton,
                                            colors = vibrantColors
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(tokens.timePicker.dialogPadding))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButtonWithAnimatedShape(
                        onClick = onDismiss,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = tokens.colors.surfaceContainerHighest,
                            contentColor = tokens.colors.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(tokens.button.minHeight)
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = tokens.typography.label,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    ButtonWithAnimatedShape(
                        onClick = {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = datePickerState.selectedDateMillis ?: utcInitialDateMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    timePickerState.hour,
                                    timePickerState.minute,
                                    0
                                )
                                set(Calendar.MILLISECOND, 0)
                            }
                            onConfirm(localCal.timeInMillis)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.colors.primary,
                            contentColor = tokens.colors.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(tokens.button.minHeight)
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            style = tokens.typography.label,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
