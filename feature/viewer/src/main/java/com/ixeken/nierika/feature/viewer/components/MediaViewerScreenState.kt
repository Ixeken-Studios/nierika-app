package com.ixeken.nierika.feature.viewer.components

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ixeken.nierika.core.domain.model.MediaItem
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.Year
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * Titular de estado reactivo para la presentación visual, formato de fechas,
 * adaptación responsiva a pantallas plegables/tablets y control de las barras del sistema.
 */
class MediaViewerScreenState(
    val context: Context,
    val configuration: Configuration,
    val view: View
) {
    val isLandscape: Boolean
        get() = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val isCompactLandscape: Boolean
        get() = isLandscape && configuration.screenHeightDp < 520

    val screenWidthDp: Int
        get() = configuration.screenWidthDp

    val adaptiveHorizontalPadding: Dp
        get() = when {
            screenWidthDp >= 840 -> 32.dp
            screenWidthDp >= 600 -> 24.dp
            else -> 16.dp
        }
}

/**
 * Recuerda y calcula el estado adaptativo de pantalla y formatos de fecha del visor.
 */
@Composable
fun rememberMediaViewerScreenState(): MediaViewerScreenState {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val view = LocalView.current

    return remember(context, configuration, view) {
        MediaViewerScreenState(context, configuration, view)
    }
}

/**
 * Observa dinámicamente si la actividad entra o sale del modo Picture-in-Picture.
 */
@Composable
fun rememberPipModeState(activity: Activity?): Boolean {
    var isInPipMode by remember { mutableStateOf(activity?.isInPictureInPictureMode == true) }
    DisposableEffect(activity) {
        val act = activity as? ComponentActivity ?: return@DisposableEffect onDispose {}
        val consumer = Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { info ->
            isInPipMode = info.isInPictureInPictureMode
        }
        act.addOnPictureInPictureModeChangedListener(consumer)
        onDispose { act.removeOnPictureInPictureModeChangedListener(consumer) }
    }
    return isInPipMode
}

/**
 * Auto-ocultamiento inteligente de controles tras 3.5s si se reproduce video y no hay interacción.
 */
@Composable
fun AutoHideControlsEffect(
    isControlsVisible: Boolean,
    isVideo: Boolean,
    hasActiveInteraction: Boolean,
    lastInteractionTime: Long,
    onHideControls: () -> Unit
) {
    LaunchedEffect(isControlsVisible, isVideo, hasActiveInteraction, lastInteractionTime) {
        if (isControlsVisible && isVideo && !hasActiveInteraction) {
            val elapsed = System.currentTimeMillis() - lastInteractionTime
            val remaining = (3500L - elapsed).coerceAtLeast(0L)
            delay(remaining)
            onHideControls()
        }
    }
}

/**
 * Gestiona el comportamiento inmersivo de las barras de estado del sistema (Edge-to-Edge).
 */
@Composable
fun ManageSystemBarsVisibility(
    view: View,
    areControlsVisible: Boolean
) {
    DisposableEffect(areControlsVisible) {
        val window = (view.context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        val originalLightStatusBars = insetsController?.isAppearanceLightStatusBars ?: false

        insetsController?.isAppearanceLightStatusBars = false
        insetsController?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        if (areControlsVisible) {
            insetsController?.show(WindowInsetsCompat.Type.statusBars())
        } else {
            insetsController?.hide(WindowInsetsCompat.Type.statusBars())
        }

        onDispose {
            insetsController?.isAppearanceLightStatusBars = originalLightStatusBars
            insetsController?.show(WindowInsetsCompat.Type.statusBars())
        }
    }
}

/**
 * Memoriza las cadenas de fecha y hora localizadas para la barra superior del visor.
 *
 * Se consulta el formato nativo del sistema para respetar la preferencia horaria de 12 o 24
 * horas configurada en el dispositivo del usuario, así como el orden de día y mes de su región.
 * Si el medio fue capturado en un año distinto al actual, se anexa automáticamente el año
 * para brindar contexto cronológico sin saturar innecesariamente las fotos del año en curso.
 */
@Composable
fun rememberFormattedDateLines(item: MediaItem): Triple<String, String, String> {
    val context = LocalContext.current
    return remember(item.dateTakenMillis, context) {
        runCatching {
            if (item.dateTakenMillis <= 0L) {
                return@runCatching Triple("", "", "")
            }
            val locale = Locale.getDefault()
            val zoneId = ZoneId.systemDefault()
            val itemYear = Instant.ofEpochMilli(item.dateTakenMillis).atZone(zoneId).year
            val currentYear = Year.now(zoneId).value
            val skeleton = if (itemYear == currentYear) "MMMMd" else "yMMMMd"
            val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton)
            val dateText = SimpleDateFormat(pattern, locale).format(Date(item.dateTakenMillis))
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            val systemTimeFormat = android.text.format.DateFormat.getTimeFormat(context)
            val timeText = systemTimeFormat.format(Date(item.dateTakenMillis))
            val compactLine = "$dateText • $timeText"
            Triple(dateText, timeText, compactLine)
        }.getOrDefault(Triple("", "", ""))
    }
}
