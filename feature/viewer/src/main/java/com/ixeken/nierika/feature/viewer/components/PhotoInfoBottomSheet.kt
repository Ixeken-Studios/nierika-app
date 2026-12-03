package com.ixeken.nierika.feature.viewer.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.exifinterface.media.ExifInterface
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.AddTagDialog
import com.ixeken.nierika.core.designsystem.component.ButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.FilledTonalButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaModalBottomSheet
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedGroup
import com.ixeken.nierika.core.designsystem.component.NierikaSegmentedShapes
import com.ixeken.nierika.core.designsystem.util.nierikaPopScale
import kotlinx.coroutines.delay
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldDefaults
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldTrailingIcon
import com.ixeken.nierika.core.designsystem.component.TextButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.mediastore.getFilePathFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formatea la fecha de captura con skeleton regional de cuatro digitos respetando la ordenacion local.
 */
private fun formatHeaderDate(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    return runCatching {
        val locale = Locale.getDefault()
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "yMMMMd")
        SimpleDateFormat(pattern, locale).format(Date(timestampMillis))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }.getOrDefault("")
}

/**
 * Formatea la hora local respetando la preferencia de 12 o 24 horas del dispositivo.
 */
private fun formatHeaderTime(context: Context, timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    return runCatching {
        android.text.format.DateFormat.getTimeFormat(context).format(Date(timestampMillis))
    }.getOrDefault("")
}

/**
 * Copia la ruta visible al portapapeles del sistema y muestra confirmacion breve al usuario.
 */
private fun copyPathToClipboard(context: Context, path: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText(context.getString(R.string.info_path_title), path)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, context.getString(R.string.path_copied_to_clipboard), Toast.LENGTH_SHORT).show()
}

/**
 * Modal BottomSheet Material 3 Expressive con los metadatos, etiquetas y acciones de archivo.
 *
 * Delega el contenedor y el cierre restringido al tirador en [NierikaModalBottomSheet] y retiene
 * los metadatos EXIF por URI para evitar parpadeos durante la animacion de salida.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoInfoBottomSheet(
    isVisible: Boolean,
    mediaItem: MediaItem?,
    tags: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onRemoveMetadata: () -> Unit = {},
    onRenameFile: (String) -> Unit = {},
    onUpdateDateTime: (Long) -> Unit = {},
    onAddTag: (String) -> Unit = {},
    onRemoveTag: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var displayedMediaItem by remember { mutableStateOf(mediaItem) }
    LaunchedEffect(mediaItem) {
        if (mediaItem != null) {
            displayedMediaItem = mediaItem
        }
    }
    val currentItem = mediaItem ?: displayedMediaItem ?: return

    val context = LocalContext.current
    var exifDetails by remember(currentItem.uri) { mutableStateOf<PhotoExifDetails?>(null) }
    var filePath by remember(currentItem.uri) { mutableStateOf<String?>(null) }
    var isLoaded by remember(currentItem.uri) { mutableStateOf(false) }
    var isRenameDialogVisible by remember { mutableStateOf(false) }
    var isEditDateTimeDialogVisible by remember { mutableStateOf(false) }
    var isAddTagDialogVisible by remember { mutableStateOf(false) }

    LaunchedEffect(currentItem.uri, isVisible) {
        if (!isVisible) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(currentItem.uri)
                filePath = context.getFilePathFromUri(uri)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    val model = exif.getAttribute(ExifInterface.TAG_MODEL)
                    val make = exif.getAttribute(ExifInterface.TAG_MAKE)
                    val camera = when {
                        !model.isNullOrBlank() && !make.isNullOrBlank() -> {
                            if (model.contains(make, ignoreCase = true)) model else "$make $model"
                        }
                        !model.isNullOrBlank() -> model
                        !make.isNullOrBlank() -> make
                        else -> null
                    }

                    val lens = exif.getAttribute(ExifInterface.TAG_LENS_MODEL)
                        ?: exif.getAttribute(ExifInterface.TAG_LENS_MAKE)
                    val fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER)
                    val isoSpeed = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
                    val focal = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0)
                    val exposureRaw = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)
                    val softwareVal = exif.getAttribute(ExifInterface.TAG_SOFTWARE)

                    val flashInt = exif.getAttributeInt(ExifInterface.TAG_FLASH, -1)
                    val flashText = when {
                        flashInt < 0 -> null
                        (flashInt and 1) != 0 -> context.getString(R.string.exif_flash_fired)
                        else -> context.getString(R.string.exif_flash_off)
                    }

                    val latLongArray = exif.latLong
                    val altitudeVal = exif.getAltitude(Double.NaN).let { if (it.isNaN()) null else it }

                    exifDetails = PhotoExifDetails(
                        cameraModel = camera,
                        lensModel = lens,
                        aperture = if (!fNumber.isNullOrBlank()) "f/$fNumber" else null,
                        iso = if (!isoSpeed.isNullOrBlank()) "ISO $isoSpeed" else null,
                        focalLength = if (focal > 0.0) String.format(Locale.getDefault(), "%.1f mm", focal) else null,
                        exposureTime = formatExposureTime(exposureRaw),
                        flash = flashText,
                        software = softwareVal,
                        latitude = latLongArray?.getOrNull(0),
                        longitude = latLongArray?.getOrNull(1),
                        altitude = altitudeVal
                    )
                }
            } catch (_: Exception) {
                exifDetails = null
            } finally {
                isLoaded = true
            }
        }
    }

    if (isRenameDialogVisible) {
        RenameFileDialog(
            currentDisplayName = currentItem.displayName,
            onDismiss = { isRenameDialogVisible = false },
            onConfirmRename = { newFullName ->
                onRenameFile(newFullName)
                isRenameDialogVisible = false
            }
        )
    }

    if (isEditDateTimeDialogVisible) {
        EditDateTimeDialog(
            initialTimestampMillis = currentItem.dateTakenMillis,
            onDismiss = { isEditDateTimeDialogVisible = false },
            onConfirm = { newTimestampMillis ->
                onUpdateDateTime(newTimestampMillis)
                isEditDateTimeDialogVisible = false
            }
        )
    }

    if (isAddTagDialogVisible) {
        AddTagDialog(
            existingTags = tags,
            onDismiss = { isAddTagDialogVisible = false },
            onConfirmAddTag = { newTag ->
                onAddTag(newTag)
                isAddTagDialogVisible = false
            }
        )
    }

    NierikaModalBottomSheet(
        isVisible = isVisible,
        onDismiss = onDismiss,
        modifier = modifier
    ) {
        PhotoInfoBodyCards(
            mediaItem = currentItem,
            tags = tags,
            exifDetails = exifDetails,
            filePath = filePath,
            isLoaded = isLoaded,
            onEditDateTimeClick = { isEditDateTimeDialogVisible = true },
            onAddTagClick = { isAddTagDialogVisible = true },
            onRemoveTag = onRemoveTag,
            onRenameClick = { isRenameDialogVisible = true },
            onRemoveMetadata = {
                onDismiss()
                onRemoveMetadata()
            }
        )
    }
}

/**
 * Contenido modular del panel de informacion organizado en cabecera hero abierta,
 * telemetria EXIF en Grid, lista segmentada de archivo y accion destructiva final.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoInfoBodyCards(
    mediaItem: MediaItem,
    tags: List<String>,
    exifDetails: PhotoExifDetails?,
    filePath: String?,
    isLoaded: Boolean,
    onEditDateTimeClick: () -> Unit,
    onAddTagClick: () -> Unit,
    onRemoveTag: (String) -> Unit,
    onRenameClick: () -> Unit,
    onRemoveMetadata: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val tokens = MaterialTheme.tokens

    val isVideo = mediaItem.mimeType.startsWith("video/")
    val formattedDate = remember(mediaItem.dateTakenMillis) {
        formatHeaderDate(mediaItem.dateTakenMillis)
    }
    val formattedSize = remember(mediaItem.sizeBytes) {
        formatFileSize(mediaItem.sizeBytes)
    }
    val hasValidDimensions = mediaItem.width > 0 && mediaItem.height > 0
    val headerSubtitle = remember(mediaItem.dateTakenMillis, mediaItem.width, mediaItem.height, mediaItem.sizeBytes, isVideo, context) {
        val timeStr = formatHeaderTime(context, mediaItem.dateTakenMillis)
        val mpValue = if (hasValidDimensions) (mediaItem.width.toLong() * mediaItem.height) / 1_000_000.0 else 0.0
        val mpStr = if (hasValidDimensions && mpValue >= 0.1 && !isVideo) {
            String.format(Locale.getDefault(), "%.1f MP", mpValue)
        } else null
        listOfNotNull(
            timeStr.takeIf { it.isNotBlank() },
            mpStr,
            formattedSize.takeIf { it.isNotBlank() }
        ).joinToString(" • ")
    }
    val dimensionsSubtitle = remember(mediaItem.width, mediaItem.height, formattedSize) {
        if (hasValidDimensions) {
            val ratio = formatAspectRatioLabel(mediaItem.width, mediaItem.height)
            listOfNotNull("${mediaItem.width} × ${mediaItem.height}", ratio).joinToString(" • ")
        } else {
            formattedSize
        }
    }
    val displayPath = filePath ?: mediaItem.uri
    val subtitleStyle = MaterialTheme.typography.bodyMedium
    val tabularSubtitleStyle = remember(subtitleStyle) {
        subtitleStyle.copy(fontFeatureSettings = "tnum")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = tokens.spacing.screenPadding)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
    ) {
        // 1. Cabecera hero abierta con fecha, resumen compacto y etiquetas inline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (formattedDate.isNotBlank()) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.colors.onSurface
                        )
                    }
                    if (headerSubtitle.isNotBlank()) {
                        Text(
                            text = headerSubtitle,
                            style = tabularSubtitleStyle,
                            color = tokens.colors.onSurfaceVariant
                        )
                    }
                }

                NierikaPlainTooltipBox(tooltipText = stringResource(R.string.edit_date_time_title)) {
                    IconButtonWithAnimatedShape(
                        onClick = onEditDateTimeClick,
                        buttonSize = 40.dp,
                        containerColor = tokens.colors.surfaceContainerHigh,
                        contentColor = tokens.colors.primary
                    ) {
                        Icon(
                            painter = painterResource(NierikaIcons.EditCalendar),
                            contentDescription = stringResource(R.string.edit_date_time_title),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)
            ) {
                tags.forEach { tag ->
                    key(tag) {
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 32.dp)
                                .clip(tokens.shapes.small)
                                .background(tokens.colors.surfaceContainerHigh)
                                .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = tokens.colors.onSurface
                            )

                            NierikaPlainTooltipBox(
                                tooltipText = stringResource(R.string.tooltip_remove_tag)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            onRemoveTag(tag)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(NierikaIcons.Close),
                                        contentDescription = stringResource(R.string.tooltip_remove_tag),
                                        tint = tokens.colors.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 32.dp)
                        .clip(tokens.shapes.pill)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onAddTagClick()
                        }
                        .background(tokens.colors.surfaceContainerHigh)
                        .padding(horizontal = tokens.spacing.mediumGap, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(tokens.spacing.inlineGap)
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Add),
                        contentDescription = null,
                        tint = tokens.colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_add_tag),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.colors.primary
                    )
                }
            }
        }

        // 2. Telemetria EXIF de camara y exposicion
        PhotoMetadataSection(
            exifDetails = exifDetails,
            isLoaded = isLoaded
        )

        // 3. Grupo segmentado de archivo y ubicacion GPS
        val hasGps = exifDetails?.hasGpsData == true
        val fileGroupCount = if (hasGps) 4 else 3
        val mediaIcon = when {
            mediaItem.isGif -> NierikaIcons.Gif
            isVideo -> NierikaIcons.Videocam
            else -> NierikaIcons.Image
        }

        NierikaSegmentedGroup {
            InfoItemRow(
                icon = mediaIcon,
                title = stringResource(R.string.info_label_title),
                subtitle = mediaItem.displayName,
                isScrollable = true,
                shape = NierikaSegmentedShapes.forIndex(0, fileGroupCount),
                trailingAction = {
                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.action_edit)) {
                        IconButtonWithAnimatedShape(
                            onClick = onRenameClick,
                            buttonSize = 40.dp,
                            containerColor = tokens.colors.surfaceContainerHigh,
                            contentColor = tokens.colors.primary
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.Edit),
                                contentDescription = stringResource(R.string.action_edit),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )

            InfoItemRow(
                icon = NierikaIcons.AspectRatio,
                title = stringResource(R.string.info_dimensions_title),
                subtitle = dimensionsSubtitle,
                shape = NierikaSegmentedShapes.forIndex(1, fileGroupCount)
            )

            InfoItemRow(
                icon = NierikaIcons.Folder,
                title = stringResource(R.string.info_path_title),
                subtitle = displayPath,
                isScrollable = true,
                shape = NierikaSegmentedShapes.forIndex(2, fileGroupCount),
                trailingAction = {
                    var isPathCopied by remember(displayPath) { mutableStateOf(false) }
                    var copyPopTrigger by remember(displayPath) { mutableIntStateOf(0) }
                    LaunchedEffect(copyPopTrigger) {
                        if (copyPopTrigger > 0) {
                            isPathCopied = true
                            delay(1400L)
                            isPathCopied = false
                        }
                    }

                    NierikaPlainTooltipBox(tooltipText = stringResource(R.string.action_copy_path)) {
                        IconButtonWithAnimatedShape(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                copyPathToClipboard(context, displayPath)
                                copyPopTrigger++
                            },
                            buttonSize = 40.dp,
                            containerColor = tokens.colors.surfaceContainerHigh,
                            contentColor = if (isPathCopied) tokens.microMotion.copySuccessColor else tokens.colors.primary
                        ) {
                            Icon(
                                painter = painterResource(if (isPathCopied) NierikaIcons.Check else NierikaIcons.FileCopy),
                                contentDescription = stringResource(R.string.action_copy_path),
                                modifier = Modifier
                                    .size(18.dp)
                                    .nierikaPopScale(trigger = copyPopTrigger, initialScale = 0.64f)
                            )
                        }
                    }
                }
            )

            if (hasGps) {
                PhotoLocationSection(
                    exifDetails = exifDetails,
                    shape = NierikaSegmentedShapes.forIndex(3, fileGroupCount)
                )
            }
        }

        // 4. Accion destructiva de saneamiento EXIF al pie
        if (exifDetails?.hasAnyExifData == true) {
            FilledTonalButtonWithAnimatedShape(
                onClick = onRemoveMetadata,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.colors.errorContainer,
                    contentColor = tokens.colors.onErrorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(tokens.spacing.touchTargetMin)
            ) {
                Icon(
                    painter = painterResource(NierikaIcons.DeleteSweep),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(tokens.spacing.elementGap))
                Text(
                    text = stringResource(R.string.action_remove_metadata),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.spacing.elementGap))
    }
}

/**
 * Diálogo Material 3 Expressive para renombrar el archivo protegiendo y preservando la extensión original.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RenameFileDialog(
    currentDisplayName: String,
    onDismiss: () -> Unit,
    onConfirmRename: (String) -> Unit
) {
    val tokens = MaterialTheme.tokens
    val dotIndex = currentDisplayName.lastIndexOf('.')
    val baseName = if (dotIndex > 0) currentDisplayName.substring(0, dotIndex) else currentDisplayName
    val extension = if (dotIndex > 0) currentDisplayName.substring(dotIndex) else ""

    val nameState = rememberTextFieldState(baseName)
    val hasText by remember { derivedStateOf { nameState.text.isNotEmpty() } }
    val canSave by remember(baseName) {
        derivedStateOf {
            val trimmed = nameState.text.toString().trim()
            trimmed.isNotEmpty() && trimmed != baseName
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_rename_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.elementGap)) {
                TextField(
                    state = nameState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    labelPosition = TextFieldLabelPosition.Above(),
                    label = { Text(stringResource(R.string.dialog_rename_hint)) },
                    shape = tokens.textField.fieldShape,
                    suffix = if (extension.isNotEmpty()) {
                        {
                            Text(
                                text = extension,
                                color = tokens.colors.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else null,
                    trailingIcon = {
                        NierikaTextFieldTrailingIcon(
                            hasText = hasText,
                            isError = false,
                            onClear = { nameState.clearText() }
                        )
                    },
                    colors = NierikaTextFieldDefaults.tonalColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            ButtonWithAnimatedShape(
                onClick = {
                    val finalName = nameState.text.toString().trim() + extension
                    onConfirmRename(finalName)
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.colors.primary,
                    contentColor = tokens.colors.onPrimary
                )
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButtonWithAnimatedShape(
                onClick = onDismiss
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.Medium
                )
            }
        },
        shape = tokens.shapes.large,
        containerColor = tokens.colors.surfaceContainerHigh,
        textContentColor = tokens.colors.onSurface
    )
}
