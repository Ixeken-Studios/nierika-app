package com.ixeken.nierika.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.ixeken.nierika.core.designsystem.util.nierikaVerticalSlideTransform
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import java.text.DateFormatSymbols
import java.util.Locale

/**
 * Barra superior prominente de la aplicacion que implementa Material 3 Expressive.
 * Muestra el imagotipo de Nierika centrado verticalmente junto al titulo y subtitulo animado
 * empleando transiciones espaciales simetricas sin desvanecimiento alfa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NierikaTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    backgroundColor: Color = Color.Transparent,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    showAppLogo: Boolean = true,
    appLogoRes: Int = R.drawable.nierika_logo,
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0)
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val isContentLight = contentColor.luminance() > 0.5f
    val shadowColor = if (isContentLight) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.85f)
    val textShadow = remember(density, shadowColor) {
        with(density) {
            Shadow(
                color = shadowColor,
                offset = Offset.Zero,
                blurRadius = 3.dp.toPx()
            )
        }
    }

    TopAppBar(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                modifier = Modifier
                    .padding(vertical = tokens.spacing.inlineGap)
                    .then(
                        if (isLandscape && !showAppLogo) {
                            Modifier.offset(x = -tokens.spacing.inlineGap)
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (showAppLogo) {
                    Image(
                        painter = painterResource(appLogoRes),
                        contentDescription = null,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Column(
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        color = { contentColor },
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        style = MaterialTheme.typography.headlineLarge.copy(shadow = textShadow)
                    )
                    if (subtitleContent != null) {
                        subtitleContent()
                    } else {
                        var displayedSubtitle by remember { mutableStateOf(subtitle) }
                        if (!subtitle.isNullOrBlank()) {
                            displayedSubtitle = subtitle
                        }

                        AnimatedVisibility(
                            visible = !subtitle.isNullOrBlank(),
                            enter = slideInVertically(animationSpec = motionScheme.fastSpatialSpec()) { it },
                            exit = slideOutVertically(animationSpec = motionScheme.fastSpatialSpec()) { it },
                            modifier = Modifier.clipToBounds()
                        ) {
                            val currentDisplay = displayedSubtitle.orEmpty()
                            if (currentDisplay.isNotBlank()) {
                                NierikaSegmentedSubtitle(
                                    subtitle = currentDisplay,
                                    contentColor = contentColor,
                                    isContentLight = isContentLight,
                                    textShadow = textShadow
                                )
                            }
                        }
                    }
                }
            }
        },
        navigationIcon = navigationIcon,
        actions = actions,
        windowInsets = windowInsets,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = backgroundColor,
            scrolledContainerColor = backgroundColor,
            titleContentColor = contentColor,
            actionIconContentColor = contentColor
        ),
        modifier = modifier
    )
}

/**
 * Representa un fragmento semantico del subtitulo de la barra superior.
 * Permite aislar palabras y numeros de separadores y puntuacion para actualizar
 * unicamente los glifos que cambian sin recomponer la linea completa.
 */
@Immutable
internal data class SubtitleSegment(
    val text: String,
    val isSeparator: Boolean
)

/**
 * Expresion regular precompilada para dividir texto en palabras o numeros consecutivos
 * frente a separadores de puntuacion y espacios en blanco sin asignaciones ciclicas.
 */
private val SUBTITLE_SEGMENT_REGEX = Regex("""\p{L}+|\p{N}+|[^\p{L}\p{N}]+""")

/**
 * Divide una cadena de texto en segmentos de contenido y separadores de puntuacion.
 * Garantiza que la union de todos los segmentos reconstruya fielmente la cadena original
 * sin perder espacios ni caracteres tipograficos en ningun idioma.
 */
internal fun splitSubtitleSegments(text: String): List<SubtitleSegment> {
    if (text.isEmpty()) return emptyList()
    val matches = SUBTITLE_SEGMENT_REGEX.findAll(text)
    return matches.map { match ->
        val value = match.value
        val isSeparator = !value.any { it.isLetterOrDigit() }
        SubtitleSegment(
            text = value,
            isSeparator = isSeparator
        )
    }.toList()
}

/**
 * Resuelve el orden cronologico u ordinal de un token para dirigir la fisica espacial del desplazamiento
 * en transiciones Material 3 Expressive, comparando dias, anos, meses y dias de la semana segun el Locale.
 */
internal fun resolveTokenRank(
    token: String,
    symbols: DateFormatSymbols,
    locale: Locale
): Int? {
    val numeric = token.toIntOrNull()
    if (numeric != null) return numeric

    val cleanToken = token.trim().lowercase(locale)
    val cleanWithoutDot = cleanToken.removeSuffix(".")

    val shortMonthIdx = symbols.shortMonths.indexOfFirst {
        it.isNotBlank() && (it.lowercase(locale) == cleanToken || it.lowercase(locale).removeSuffix(".") == cleanWithoutDot)
    }
    if (shortMonthIdx >= 0) return shortMonthIdx + 1

    val fullMonthIdx = symbols.months.indexOfFirst {
        it.isNotBlank() && it.lowercase(locale) == cleanToken
    }
    if (fullMonthIdx >= 0) return fullMonthIdx + 1

    val shortWeekdayIdx = symbols.shortWeekdays.indexOfFirst {
        it.isNotBlank() && (it.lowercase(locale) == cleanToken || it.lowercase(locale).removeSuffix(".") == cleanWithoutDot)
    }
    if (shortWeekdayIdx >= 0) return shortWeekdayIdx

    val fullWeekdayIdx = symbols.weekdays.indexOfFirst {
        it.isNotBlank() && it.lowercase(locale) == cleanToken
    }
    if (fullWeekdayIdx >= 0) return fullWeekdayIdx

    return null
}

/**
 * Renderiza texto cronologico o alfanumerico descomponiendolo en tokens individuales.
 * Unicamente desplaza verticalmente los fragmentos que cambian preservando inmoviles
 * los separadores y segmentos estaticos con fisica espacial M3 Expressive.
 */
@Composable
fun NierikaSegmentedText(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val locale = Locale.getDefault()
    val symbols = remember(locale) { DateFormatSymbols.getInstance(locale) }
    val segments = remember(text) { splitSubtitleSegments(text) }

    AnimatedContent(
        targetState = segments,
        contentKey = { it.size },
        transitionSpec = {
            nierikaVerticalSlideTransform(
                motionScheme = motionScheme,
                forward = targetState.size >= initialState.size
            )
        },
        modifier = modifier.clipToBounds(),
        label = "nierikaSegmentedTextSize"
    ) { renderedSegments ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.clipToBounds()
        ) {
            renderedSegments.forEachIndexed { index, segment ->
                if (segment.isSeparator) {
                    Text(
                        text = segment.text,
                        color = { color },
                        style = style,
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    key(index) {
                        AnimatedContent(
                            targetState = segment.text,
                            transitionSpec = {
                                val initialRank = resolveTokenRank(initialState, symbols, locale)
                                val targetRank = resolveTokenRank(targetState, symbols, locale)
                                val isForward = if (targetRank != null && initialRank != null && targetRank != initialRank) {
                                    targetRank < initialRank
                                } else {
                                    true
                                }
                                nierikaVerticalSlideTransform(
                                    motionScheme = motionScheme,
                                    forward = isForward
                                )
                            },
                            modifier = Modifier.clipToBounds(),
                            label = "nierikaSegmentedToken_$index"
                        ) { currentTokenText ->
                            Text(
                                text = currentTokenText,
                                color = { color },
                                style = style,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Renderiza el subtitulo animado de la barra superior delegando en [NierikaSegmentedText].
 */
@Composable
private fun NierikaSegmentedSubtitle(
    subtitle: String,
    contentColor: Color,
    isContentLight: Boolean,
    textShadow: Shadow,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val subtitleColor = if (isContentLight) contentColor.copy(alpha = 0.92f) else tokens.colors.onSurface
    val subtitleStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        shadow = textShadow
    )
    NierikaSegmentedText(
        text = subtitle,
        color = subtitleColor,
        style = subtitleStyle,
        modifier = modifier
    )
}
