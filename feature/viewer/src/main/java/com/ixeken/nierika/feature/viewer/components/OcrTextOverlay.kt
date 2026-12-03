package com.ixeken.nierika.feature.viewer.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.text.Text
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.cascadeItemEntrance
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.MotionStyle
import com.ixeken.nierika.core.designsystem.theme.motionStyle
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Representacion inmutable y desacoplada de ML Kit para un bloque OCR crudo con altura media de linea.
 */
@Immutable
data class OcrRawBlock(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val avgLineHeight: Float
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
}

/**
 * Modelo inmutable de bloque de texto fusionado con identidad persistente para Strong Skipping y LazyColumn.
 */
@Immutable
data class MergedTextBlock(
    val id: String,
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

/**
 * Coordenadas proyectadas en pixeles dentro del contenedor visual en modo ContentScale.Fit.
 */
@Immutable
internal data class ProjectedOcrRect(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float
)

/**
 * Motor puro de normalizacion, fusion de parrafos y proyeccion espacial de bloques OCR.
 * Vive en un objeto dedicado para mantener su bytecode desacoplado de las lambdas Composable en pruebas JVM.
 */
internal object OcrTextEngine {

    /**
     * Convierte bloques de ML Kit a modelos puros e inmutables para liberar las referencias nativas
     * y permitir pruebas unitarias deterministas sin depender de Android Framework.
     */
    fun toRawBlocks(blocks: List<Text.TextBlock>): List<OcrRawBlock> =
        blocks.mapNotNull { block ->
            val box = block.boundingBox ?: return@mapNotNull null
            val cleanText = block.text.trim()
            if (cleanText.isEmpty()) return@mapNotNull null
            val lineHeights = block.lines.mapNotNull { line ->
                line.boundingBox?.height()?.takeIf { it > 0 }
            }
            val avgLineHeight = if (lineHeights.isNotEmpty()) {
                lineHeights.average().toFloat()
            } else {
                box.height().coerceAtLeast(1).toFloat()
            }
            OcrRawBlock(
                text = cleanText,
                left = box.left,
                top = box.top,
                right = box.right,
                bottom = box.bottom,
                avgLineHeight = avgLineHeight
            )
        }

    /**
     * Fusiona bloques cercanos midiendo la brecha vertical contra la altura promedio de linea
     * para evitar el efecto bola de nieve en parrafos largos y preservar orden natural de lectura.
     */
    fun mergeBlocks(blocks: List<OcrRawBlock>): List<MergedTextBlock> {
        val sorted = blocks
            .filter { it.text.isNotBlank() && it.width > 0 && it.height > 0 }
            .sortedWith(compareBy<OcrRawBlock>({ it.top }, { it.left }))
        if (sorted.isEmpty()) return emptyList()

        val visited = BooleanArray(sorted.size)
        val merged = mutableListOf<MergedTextBlock>()

        for (i in sorted.indices) {
            if (visited[i]) continue
            visited[i] = true

            val cluster = mutableListOf(sorted[i])
            var boxLeft = sorted[i].left
            var boxTop = sorted[i].top
            var boxRight = sorted[i].right
            var boxBottom = sorted[i].bottom
            var lineHeightSum = sorted[i].avgLineHeight

            var mergedAny: Boolean
            do {
                mergedAny = false
                val clusterLineHeight = lineHeightSum / cluster.size
                for (j in sorted.indices) {
                    if (visited[j]) continue
                    val other = sorted[j]
                    val verticalGap = maxOf(0, maxOf(other.top - boxBottom, boxTop - other.bottom))
                    val horizontalOverlap = maxOf(0, minOf(boxRight, other.right) - maxOf(boxLeft, other.left))
                    val minWidth = minOf(boxRight - boxLeft, other.width).coerceAtLeast(1)

                    val referenceLineHeight = maxOf(clusterLineHeight, other.avgLineHeight)
                    val isVerticallyClose = verticalGap <= referenceLineHeight * 1.45f
                    val isHorizontallyOverlapping = (horizontalOverlap.toFloat() / minWidth.toFloat()) >= 0.25f

                    if (isVerticallyClose && isHorizontallyOverlapping) {
                        visited[j] = true
                        cluster.add(other)
                        boxLeft = minOf(boxLeft, other.left)
                        boxTop = minOf(boxTop, other.top)
                        boxRight = maxOf(boxRight, other.right)
                        boxBottom = maxOf(boxBottom, other.bottom)
                        lineHeightSum += other.avgLineHeight
                        mergedAny = true
                    }
                }
            } while (mergedAny)

            val joinedText = cluster
                .sortedWith(compareBy<OcrRawBlock>({ it.top }, { it.left }))
                .joinToString("\n") { it.text }

            merged.add(
                MergedTextBlock(
                    id = "${boxLeft}_${boxTop}_${boxRight}_${boxBottom}_${merged.size}",
                    text = joinedText,
                    left = boxLeft,
                    top = boxTop,
                    right = boxRight,
                    bottom = boxBottom
                )
            )
        }

        return merged.sortedWith(compareBy<MergedTextBlock>({ it.top }, { it.left }))
    }

    /**
     * Proyecta un bloque del espacio de pixeles verticales de ML Kit al area exacta de ContentScale.Fit.
     */
    fun projectRect(
        block: MergedTextBlock,
        imageWidth: Int,
        imageHeight: Int,
        containerWidthPx: Float,
        containerHeightPx: Float
    ): ProjectedOcrRect? {
        if (imageWidth <= 0 || imageHeight <= 0 || containerWidthPx <= 0f || containerHeightPx <= 0f) return null
        val imgAspect = imageWidth.toFloat() / imageHeight.toFloat()
        val containerAspect = containerWidthPx / containerHeightPx
        val (dispWidth, dispHeight) = if (imgAspect > containerAspect) {
            containerWidthPx to (containerWidthPx / imgAspect)
        } else {
            (containerHeightPx * imgAspect) to containerHeightPx
        }
        val offsetX = (containerWidthPx - dispWidth) * 0.5f
        val offsetY = (containerHeightPx - dispHeight) * 0.5f
        val scaleX = dispWidth / imageWidth.toFloat()
        val scaleY = dispHeight / imageHeight.toFloat()
        return ProjectedOcrRect(
            leftPx = offsetX + block.left * scaleX,
            topPx = offsetY + block.top * scaleY,
            widthPx = (block.right - block.left) * scaleX,
            heightPx = (block.bottom - block.top) * scaleY
        )
    }
}

/**
 * Copia texto OCR al portapapeles del sistema y muestra confirmacion breve al usuario.
 */
internal fun copyOcrTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, context.getString(R.string.ocr_copied_to_clipboard), Toast.LENGTH_SHORT).show()
}

/**
 * Superposicion interactiva estilo Live Text sobre la foto en escala 1x con seleccion nativa,
 * haz de escaneo diferido en fase de dibujo y hoja modal estructurada por parrafos.
 */
@Composable
fun OcrTextOverlay(
    imageWidth: Int,
    imageHeight: Int,
    mergedBlocks: List<MergedTextBlock>,
    onClose: () -> Unit,
    onCopyAll: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val microTokens = tokens.microMotion
    val motionStyle = MaterialTheme.motionStyle
    val motionScheme = MaterialTheme.nierikaMotionScheme

    var isFormattedSheetVisible by remember { mutableStateOf(false) }
    var isCopyAllConfirmed by remember { mutableStateOf(false) }
    var copyAllPopTrigger by remember { mutableIntStateOf(0) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val fullText = remember(mergedBlocks) { mergedBlocks.joinToString("\n\n") { it.text } }

    LaunchedEffect(copyAllPopTrigger) {
        if (copyAllPopTrigger > 0) {
            isCopyAllConfirmed = true
            delay(1400L)
            isCopyAllConfirmed = false
        }
    }

    val scanBeamProgress = remember(mergedBlocks) { Animatable(0f) }
    LaunchedEffect(mergedBlocks, motionStyle) {
        if (motionStyle != MotionStyle.REDUCED) {
            scanBeamProgress.snapTo(0.01f)
            scanBeamProgress.animateTo(1f, animationSpec = motionScheme.slowEffectsSpec())
            scanBeamProgress.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
            .drawWithContent {
                drawContent()
                val p = scanBeamProgress.value
                if (p > 0.005f && p < 0.995f) {
                    val beamY = size.height * p
                    val beamPx = microTokens.scanBeamThickness.toPx()
                    val trailHeight = 44.dp.toPx()
                    val trailTop = (beamY - trailHeight).coerceAtLeast(0f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, microTokens.ocrBeamColor.copy(alpha = 0.36f)),
                            startY = trailTop,
                            endY = beamY
                        ),
                        topLeft = Offset(0f, trailTop),
                        size = Size(size.width, (beamY - trailTop).coerceAtLeast(0f))
                    )
                    drawRect(
                        color = microTokens.ocrBeamColor,
                        topLeft = Offset(0f, beamY - beamPx * 0.5f),
                        size = Size(size.width, beamPx)
                    )
                }
            }
    ) {
        if (imageWidth > 0 && imageHeight > 0 && containerSize.width > 0 && containerSize.height > 0) {
            SelectionContainer(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    mergedBlocks.forEachIndexed { blockIndex, block ->
                        key(block.id) {
                            val projected = OcrTextEngine.projectRect(
                                block = block,
                                imageWidth = imageWidth,
                                imageHeight = imageHeight,
                                containerWidthPx = containerSize.width.toFloat(),
                                containerHeightPx = containerSize.height.toFloat()
                            )
                            if (projected != null) {
                                val widthDp = with(density) { projected.widthPx.toDp() }.coerceAtLeast(20.dp)
                                val heightDp = with(density) { projected.heightPx.toDp() }.coerceAtLeast(14.dp)
                                val lineCount = block.text.lines().size.coerceAtLeast(1)
                                val estimatedFontSize = with(density) {
                                    ((projected.heightPx / lineCount) * 0.75f).toSp().value.coerceIn(10f, 48f).sp
                                }

                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset(projected.leftPx.roundToInt(), projected.topPx.roundToInt()) }
                                        .cascadeItemEntrance(index = blockIndex, key = mergedBlocks)
                                        .width(widthDp)
                                        .height(heightDp)
                                        .clip(tokens.shapes.small)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            copyOcrTextToClipboard(
                                                context = context,
                                                label = context.getString(R.string.menu_detect_text),
                                                text = block.text
                                            )
                                        }
                                        .background(tokens.colors.primary.copy(alpha = 0.22f))
                                        .border(
                                            width = 1.dp,
                                            color = tokens.colors.primary.copy(alpha = 0.65f),
                                            shape = tokens.shapes.small
                                        )
                                        .padding(horizontal = 2.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = block.text,
                                        fontSize = estimatedFontSize,
                                        lineHeight = estimatedFontSize * 1.15f,
                                        color = Color.Transparent,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        DisableSelection {
            AssistChip(
                onClick = { isFormattedSheetVisible = true },
                label = {
                    Text(
                        text = stringResource(R.string.ocr_text_blocks_found, mergedBlocks.size),
                        style = tokens.typography.label,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.colors.onSurface
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(NierikaIcons.DocumentScanner),
                        contentDescription = null,
                        tint = tokens.colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = tokens.colors.surfaceContainerHigh.copy(alpha = 0.92f)
                ),
                shape = tokens.shapes.medium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = tokens.spacing.mediumGap)
            )

            Surface(
                shape = tokens.shapes.extraLarge,
                color = tokens.colors.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = tokens.spacing.screenPadding)
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = tokens.spacing.mediumGap,
                        vertical = tokens.spacing.elementGap
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
                ) {
                    ButtonWithAnimatedShape(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            copyAllPopTrigger++
                            onCopyAll(fullText)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.button.primaryFill,
                            contentColor = tokens.button.onPrimary
                        ),
                        contentPadding = PaddingValues(
                            horizontal = tokens.spacing.screenPadding,
                            vertical = tokens.spacing.elementGap
                        )
                    ) {
                        Icon(
                            painter = painterResource(if (isCopyAllConfirmed) NierikaIcons.Check else NierikaIcons.FileCopy),
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .nierikaPopScale(trigger = copyAllPopTrigger, initialScale = 0.64f)
                        )
                        Spacer(modifier = Modifier.width(tokens.spacing.elementGap))
                        Text(
                            text = stringResource(R.string.ocr_action_copy_all),
                            style = tokens.typography.label,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButtonWithAnimatedShape(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isFormattedSheetVisible = true
                        },
                        containerColor = tokens.colors.surfaceContainerHighest,
                        contentColor = tokens.colors.onSurface,
                        buttonSize = 42.dp
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.ExpandLess),
                            contentDescription = stringResource(R.string.ocr_peek_expand_hint),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButtonWithAnimatedShape(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClose()
                        },
                        containerColor = tokens.colors.errorContainer,
                        contentColor = tokens.colors.onErrorContainer,
                        buttonSize = 42.dp
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.Close),
                            contentDescription = stringResource(R.string.action_close),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    OcrFormattedTextBottomSheet(
        isVisible = isFormattedSheetVisible,
        mergedBlocks = mergedBlocks,
        isCopyAllConfirmed = isCopyAllConfirmed,
        copyAllPopTrigger = copyAllPopTrigger,
        onDismiss = { isFormattedSheetVisible = false },
        onCopyAll = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            copyAllPopTrigger++
            onCopyAll(fullText)
        },
        onShare = {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, fullText)
                type = "text/plain"
            }
            context.startActivity(Intent.createChooser(sendIntent, null))
        }
    )
}

/**
 * Hoja modal Material 3 Expressive que despliega el texto detectado por parrafo con claves persistentes,
 * blancos tactiles accesibles de 48 dp y acciones de copiar individual, copiar todo y compartir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OcrFormattedTextBottomSheet(
    isVisible: Boolean,
    mergedBlocks: List<MergedTextBlock>,
    isCopyAllConfirmed: Boolean,
    copyAllPopTrigger: Int,
    onDismiss: () -> Unit,
    onCopyAll: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tokens = MaterialTheme.tokens
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.modalSheet.containerSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = tokens.spacing.screenPadding)
                .padding(bottom = tokens.spacing.sectionGap)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = tokens.spacing.screenPadding),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.menu_detect_text),
                        style = tokens.typography.title,
                        fontWeight = FontWeight.Bold,
                        color = tokens.colors.onSurface
                    )
                    Text(
                        text = stringResource(R.string.ocr_text_blocks_found, mergedBlocks.size),
                        style = tokens.typography.label,
                        color = tokens.colors.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
                ) {
                    IconButtonWithAnimatedShape(
                        onClick = onShare,
                        containerColor = tokens.colors.surfaceContainerHigh,
                        contentColor = tokens.colors.primary,
                        buttonSize = 40.dp
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.Share),
                            contentDescription = stringResource(R.string.ocr_action_share),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    ButtonWithAnimatedShape(
                        onClick = onCopyAll,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.button.primaryFill,
                            contentColor = tokens.button.onPrimary
                        ),
                        contentPadding = PaddingValues(
                            horizontal = tokens.spacing.mediumGap,
                            vertical = tokens.spacing.elementGap
                        )
                    ) {
                        Icon(
                            painter = painterResource(if (isCopyAllConfirmed) NierikaIcons.Check else NierikaIcons.FileCopy),
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.dp)
                                .nierikaPopScale(trigger = copyAllPopTrigger, initialScale = 0.64f)
                        )
                        Spacer(modifier = Modifier.width(tokens.spacing.inlineGap))
                        Text(
                            text = stringResource(R.string.ocr_action_copy_all),
                            style = tokens.typography.label,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(
                    items = mergedBlocks,
                    key = { _, block -> block.id },
                    contentType = { _, _ -> "ocr_paragraph_card" }
                ) { index, block ->
                    Card(
                        shape = tokens.card.corner,
                        colors = CardDefaults.cardColors(
                            containerColor = tokens.colors.surfaceContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(tokens.card.padding)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.ocr_paragraph_title, index + 1),
                                    style = tokens.typography.label,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.colors.primary
                                )

                                IconButtonWithAnimatedShape(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        copyOcrTextToClipboard(
                                            context = context,
                                            label = context.getString(R.string.ocr_paragraph_title, index + 1),
                                            text = block.text
                                        )
                                    },
                                    buttonSize = 36.dp,
                                    enforceMinTouchTarget = true,
                                    containerColor = tokens.colors.surfaceContainerHigh,
                                    contentColor = tokens.colors.onSurfaceVariant
                                ) {
                                    Icon(
                                        painter = painterResource(NierikaIcons.FileCopy),
                                        contentDescription = stringResource(R.string.ocr_action_copy_paragraph),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(tokens.spacing.elementGap))

                            SelectionContainer {
                                Text(
                                    text = block.text,
                                    style = tokens.typography.body,
                                    color = tokens.colors.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
