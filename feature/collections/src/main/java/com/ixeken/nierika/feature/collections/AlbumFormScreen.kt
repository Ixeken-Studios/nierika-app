package com.ixeken.nierika.feature.collections

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.AddTagDialog
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldDefaults
import com.ixeken.nierika.core.designsystem.component.NierikaTextFieldTrailingIcon
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.ProvideMediaTransitionTracker
import com.ixeken.nierika.core.designsystem.util.getGridItemShape
import com.ixeken.nierika.core.domain.model.HazeEffectMode
import com.ixeken.nierika.core.domain.model.HazeGlassStylePreference
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.feature.collections.components.AlbumFormBottomBar
import com.ixeken.nierika.feature.collections.components.AlbumFormMediaGridCell
import com.ixeken.nierika.feature.collections.components.AlbumMediaCoverSection
import com.ixeken.nierika.feature.collections.components.AlbumTagsFlowSection
import com.ixeken.nierika.feature.collections.components.CoverPhotoSelectionSheet

enum class AlbumFormMode {
    NEW,
    EDIT
}

/**
 * Pantalla orquestadora para Crear Nuevo Album y Editar Album bajo Material 3 Expressive.
 * Ordena naturalmente campos Outlined (titulo y descripcion), etiquetas conectadas,
 * bloque segmentado multimedia/portada y grid reutilizando NierikaPhotoGridItem,
 * dejando Cerrar y Guardar en una barra inferior flotante al alcance del pulgar.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlbumFormScreen(
    mode: AlbumFormMode,
    initialTitle: String = "",
    initialDescription: String = "",
    initialCoverUri: String? = null,
    initialTags: List<String> = emptyList(),
    initialPhotos: List<MediaItem> = emptyList(),
    onCloseClick: () -> Unit,
    onSaveClick: (title: String, description: String, coverUri: String?, photos: List<MediaItem>, tags: List<String>) -> Unit,
    onAddPhotoClick: () -> Unit = {},
    onDeleteAlbumClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val titleState = rememberTextFieldState(initialTitle)
    val descriptionState = rememberTextFieldState(initialDescription)
    var coverUri by remember { mutableStateOf(initialCoverUri) }
    val selectedTags = remember { mutableStateListOf<String>().apply { addAll(initialTags) } }
    val selectedPhotos = remember { mutableStateListOf<MediaItem>().apply { addAll(initialPhotos) } }
    var isPhotoPickerVisible by remember { mutableStateOf(false) }
    var isCoverPickerVisible by remember { mutableStateOf(false) }
    var isAddTagDialogVisible by remember { mutableStateOf(false) }

    val oldestPhoto by remember {
        derivedStateOf {
            selectedPhotos.minByOrNull { it.dateTakenMillis.takeIf { d -> d > 0 } ?: it.dateModifiedMillis }
        }
    }
    val isSaveReady by remember(mode) {
        derivedStateOf {
            titleState.text.isNotBlank() || mode == AlbumFormMode.EDIT
        }
    }
    val isCustomCover = coverUri != null
    val effectiveCoverUri = coverUri ?: oldestPhoto?.uri

    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val tokens = MaterialTheme.tokens
    val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()

    BackHandler(onBack = {
        when {
            isAddTagDialogVisible -> isAddTagDialogVisible = false
            isCoverPickerVisible -> isCoverPickerVisible = false
            isPhotoPickerVisible -> isPhotoPickerVisible = false
            else -> onCloseClick()
        }
    })

    if (isAddTagDialogVisible) {
        AddTagDialog(
            existingTags = selectedTags.toList(),
            onDismiss = { isAddTagDialogVisible = false },
            onConfirmAddTag = { newTag ->
                if (!selectedTags.any { it.equals(newTag, ignoreCase = true) }) {
                    selectedTags.add(newTag)
                }
                isAddTagDialogVisible = false
            }
        )
    }

    // Aisla el rastreador de transiciones para que las miniaturas del borrador y selector no queden ocultas por el visor subyacente
    ProvideMediaTransitionTracker {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.colors.background)
                .pointerInput(Unit) {}
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = tokens.spacing.screenPadding,
                        vertical = tokens.spacing.mediumGap
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when (mode) {
                        AlbumFormMode.NEW -> stringResource(R.string.album_form_new_title)
                        AlbumFormMode.EDIT -> stringResource(R.string.album_form_edit_title)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.primary
                )

                if (selectedPhotos.isNotEmpty()) {
                    Text(
                        text = stringResource(
                            R.string.album_items_count,
                            selectedPhotos.size
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.colors.onSurfaceVariant
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = tokens.spacing.screenPadding,
                    end = tokens.spacing.screenPadding,
                    top = tokens.spacing.inlineGap,
                    bottom = 112.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(NierikaPrimitives.space4),
                verticalArrangement = Arrangement.spacedBy(NierikaPrimitives.space4)
            ) {
                item(
                    span = { GridItemSpan(maxLineSpan) },
                    key = "form_header",
                    contentType = "form_header"
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = tokens.spacing.elementGap),
                        verticalArrangement = Arrangement.spacedBy(tokens.spacing.mediumGap)
                    ) {
                        val hasTitle by remember { derivedStateOf { titleState.text.isNotEmpty() } }
                        TextField(
                            state = titleState,
                            modifier = Modifier.fillMaxWidth(),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            labelPosition = TextFieldLabelPosition.Above(),
                            label = {
                                Text(text = stringResource(R.string.album_form_album_title))
                            },
                            shape = tokens.textField.fieldShape,
                            colors = NierikaTextFieldDefaults.tonalColors(),
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = tokens.textField.textColor
                            ),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.album_form_add_a_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textField.placeholderColor
                                )
                            },
                            trailingIcon = {
                                NierikaTextFieldTrailingIcon(
                                    hasText = hasTitle,
                                    isError = false,
                                    onClear = { titleState.clearText() }
                                )
                            }
                        )

                        TextField(
                            state = descriptionState,
                            modifier = Modifier.fillMaxWidth(),
                            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 3),
                            labelPosition = TextFieldLabelPosition.Above(),
                            label = {
                                Text(text = stringResource(R.string.album_form_description_label))
                            },
                            shape = tokens.textField.fieldShape,
                            colors = NierikaTextFieldDefaults.tonalColors(),
                            textStyle = tokens.typography.body.copy(
                                color = tokens.textField.textColor
                            ),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.album_form_add_description),
                                    style = tokens.typography.body,
                                    color = tokens.textField.placeholderColor
                                )
                            }
                        )

                        AlbumTagsFlowSection(
                            selectedTags = selectedTags.toList(),
                            onAddTagClick = { isAddTagDialogVisible = true },
                            onRemoveTag = { tag -> selectedTags.remove(tag) }
                        )

                        AlbumMediaCoverSection(
                            hasMedia = selectedPhotos.isNotEmpty(),
                            effectiveCoverUri = effectiveCoverUri,
                            isCustomCover = isCustomCover,
                            onAddMediaClick = {
                                onAddPhotoClick()
                                isPhotoPickerVisible = true
                            },
                            onChangeCoverClick = { isCoverPickerVisible = true },
                            onResetCoverClick = { coverUri = null }
                        )
                    }
                }

                itemsIndexed(
                    items = selectedPhotos,
                    key = { _, photo -> photo.id },
                    contentType = { _, _ -> "photo_item" }
                ) { index, photo ->
                    val cellShape = getGridItemShape(
                        index = index,
                        totalCount = selectedPhotos.size,
                        columnsCount = 3,
                        cornerRadius = tokens.spacing.screenPadding
                    )
                    AlbumFormMediaGridCell(
                        photo = photo,
                        cellShape = cellShape,
                        isCover = photo.uri == effectiveCoverUri,
                        onSelectAsCover = { coverUri = photo.uri },
                        onRemoveClick = {
                            selectedPhotos.remove(photo)
                            if (coverUri == photo.uri) {
                                coverUri = null
                            }
                        }
                    )
                }
            }
        }

        AlbumFormBottomBar(
            mode = mode,
            isSaveReady = isSaveReady,
            onCloseClick = onCloseClick,
            onSaveClick = {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                val finalCover = coverUri ?: oldestPhoto?.uri
                onSaveClick(
                    titleState.text.toString(),
                    descriptionState.text.toString(),
                    finalCover,
                    selectedPhotos.toList(),
                    selectedTags.toList()
                )
            },
            onDeleteAlbumClick = onDeleteAlbumClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(10f)
        )

        AnimatedVisibility(
            visible = isCoverPickerVisible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(130f)
        ) {
            CoverPhotoSelectionSheet(
                photos = selectedPhotos,
                activeCoverUri = effectiveCoverUri,
                isCustomCover = isCustomCover,
                onDismiss = { isCoverPickerVisible = false },
                onSelectCover = { selectedUri ->
                    coverUri = selectedUri
                    isCoverPickerVisible = false
                },
                onResetToAuto = {
                    coverUri = null
                    isCoverPickerVisible = false
                },
                onPickFromLibrary = {
                    isCoverPickerVisible = false
                    isPhotoPickerVisible = true
                }
            )
        }

        AnimatedVisibility(
            visible = isPhotoPickerVisible,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            exit = slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(120f)
        ) {
            AlbumPhotoPickerScreen(
                albumTitle = titleState.text.toString(),
                initialSelectedPhotos = selectedPhotos,
                mediaPagingFlow = viewModel.mediaPagingData,
                initialLayoutMode = userPreferences.layoutMode,
                showDatesInGrid = userPreferences.showDatesInCollectionsGrid,
                groupPeriod = userPreferences.dateGroupPeriod,
                isGlass = userPreferences.hazeEffectMode == HazeEffectMode.GLASS,
                isGlassClear = userPreferences.hazeGlassStyle == HazeGlassStylePreference.CLEAR,
                onDismiss = { isPhotoPickerVisible = false },
                onPhotosSelected = { updatedList ->
                    selectedPhotos.clear()
                    selectedPhotos.addAll(updatedList)
                    if (coverUri != null && updatedList.none { it.uri == coverUri }) {
                        coverUri = null
                    }
                }
            )
        }
    }
    }
}
