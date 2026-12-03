package com.ixeken.nierika.feature.collections

import androidx.activity.compose.BackHandler
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.util.predictiveBackSlide
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.ixeken.nierika.core.designsystem.component.HorizontalFloatingToolbar
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedToolbarButton
import com.ixeken.nierika.core.designsystem.component.TextButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.rememberToolbarScrollVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ixeken.nierika.core.designsystem.component.NierikaBackButton
import com.ixeken.nierika.core.designsystem.component.NierikaPhotoGridItem
import com.ixeken.nierika.core.designsystem.component.NierikaPlainTooltipBox
import com.ixeken.nierika.core.designsystem.component.NierikaSelectionTopBarSwitcher
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.theme.tokens.NierikaPrimitives
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.ProvideMediaTransitionTracker
import com.ixeken.nierika.core.designsystem.util.SyncLazyGridWithTransitionTracker
import com.ixeken.nierika.core.designsystem.util.getGridItemShape
import com.ixeken.nierika.core.designsystem.util.photoGridDragSelect
import com.ixeken.nierika.core.designsystem.util.rememberMediaCellMorphProgress
import com.ixeken.nierika.core.designsystem.util.rememberMediaViewerTransition
import com.ixeken.nierika.core.designsystem.util.syncSelectionStateList
import com.ixeken.nierika.core.designsystem.util.trackMediaBounds
import com.ixeken.nierika.core.domain.model.MediaItem

/**
 * Pantalla detallada de la categoría Trash (Papelera).
 * Muestra los elementos multimedia eliminados con soporte completo de selección múltiple,
 * diálogo de confirmación de permisos del sistema y sincronización simétrica.
 */
@Composable
fun TrashCategoryDetailScreen(
    trashItems: List<MediaItem>,
    isDeleteConfirmationEnabled: Boolean = true,
    onBackClick: () -> Unit,
    onEmptyTrashClick: () -> Unit,
    onRestoreAllClick: () -> Unit = {},
    onRestoreItem: (MediaItem, onAccepted: () -> Unit) -> Unit = { _, onAccepted -> onAccepted() },
    onRestoreBatch: (List<MediaItem>) -> Unit = {},
    onDeleteItemPermanently: (MediaItem, onAccepted: () -> Unit) -> Unit = { _, onAccepted -> onAccepted() },
    onDeleteBatchPermanently: (List<MediaItem>) -> Unit = {},
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val motionScheme = MaterialTheme.nierikaMotionScheme
    val tokens = MaterialTheme.tokens
    val haptic = LocalHapticFeedback.current

    val sortedTrashItems = remember(trashItems) {
        trashItems.sortedByDescending { it.effectiveTrashedAtMillis }
    }

    val selectedMediaIds = remember { mutableStateListOf<Long>() }
    val isSelectionModeActive = selectedMediaIds.isNotEmpty()
    val scrollVisibility = rememberToolbarScrollVisibility(
        resetKey = isSelectionModeActive || sortedTrashItems.isEmpty()
    )

    var selectedPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var selectedPhotoId by remember { mutableStateOf<Long?>(null) }
    var displayedPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var displayedPhotoId by remember { mutableStateOf<Long?>(null) }
    if (selectedPhotoIndex != null) {
        displayedPhotoIndex = selectedPhotoIndex
        displayedPhotoId = selectedPhotoId
    }

    var showEmptyTrashDialog by remember { mutableStateOf(false) }
    var showRestoreAllDialog by remember { mutableStateOf(false) }
    var showDeleteSelectedDialog by remember { mutableStateOf(false) }

    val isAnySubStateActive = selectedPhotoIndex != null || isSelectionModeActive

    BackHandler(enabled = isAnySubStateActive, onBack = {
        when {
            selectedPhotoIndex != null -> {
                selectedPhotoIndex = null
                selectedPhotoId = null
            }
            isSelectionModeActive -> selectedMediaIds.clear()
            else -> onBackClick()
        }
    })

    ProvideMediaTransitionTracker {
        Box(
            modifier = modifier
                .fillMaxSize()
                .predictiveBackSlide(
                    enabled = enabled && !isAnySubStateActive,
                    onBack = onBackClick
                )
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Top Bar con transición fluida sincronizada tipo Timeline
                NierikaSelectionTopBarSwitcher(
                    isSelectionModeActive = isSelectionModeActive,
                    selectedCount = selectedMediaIds.size,
                    isAllSelected = selectedMediaIds.size == sortedTrashItems.size && sortedTrashItems.isNotEmpty(),
                    onClearSelection = { selectedMediaIds.clear() },
                    onToggleSelectAll = {
                        if (selectedMediaIds.size == sortedTrashItems.size) {
                            selectedMediaIds.clear()
                        } else {
                            selectedMediaIds.clear()
                            selectedMediaIds.addAll(sortedTrashItems.map { it.id })
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = tokens.spacing.screenPadding, vertical = tokens.spacing.mediumGap),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.screenPadding)
                        ) {
                            NierikaPlainTooltipBox(
                                tooltipText = stringResource(R.string.tooltip_back)
                            ) {
                                NierikaBackButton(onClick = onBackClick)
                            }

                            Text(
                                text = stringResource(R.string.category_trash),
                                color = tokens.colors.onBackground,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

            if (sortedTrashItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.Delete),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = stringResource(R.string.empty_trash_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.empty_trash_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val gridState = rememberLazyGridState()
                val orderedTrashIds = remember(sortedTrashItems) { sortedTrashItems.map { it.id } }
                SyncLazyGridWithTransitionTracker(gridState = gridState) { activeKey ->
                    sortedTrashItems.indexOfFirst { it.uri == activeKey }
                }
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollVisibility.nestedScrollConnection)
                        .photoGridDragSelect(
                            gridState = gridState,
                            orderedIds = orderedTrashIds,
                            selectedIds = selectedMediaIds,
                            isSelectionModeActive = isSelectionModeActive,
                            onSelectionChange = { updated -> syncSelectionStateList(selectedMediaIds, updated) },
                            startContentPadding = 4.dp
                        ),
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(
                        items = sortedTrashItems,
                        key = { _, photo -> photo.id },
                        contentType = { _, _ -> "photo_item" }
                    ) { index, photo ->
                        val isSelected = selectedMediaIds.contains(photo.id)
                        val selectionIndex = selectedMediaIds.indexOf(photo.id).takeIf { it >= 0 }?.let { it + 1 }
                        val cellShape = getGridItemShape(
                            index = index,
                            totalCount = sortedTrashItems.size,
                            columnsCount = 3,
                            cornerRadius = 16.dp
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.0f)
                                .trackMediaBounds(photo.uri)
                        ) {
                            NierikaPhotoGridItem(
                                uri = photo.uri,
                                displayName = photo.displayName,
                                isVideo = photo.isVideo,
                                isGif = photo.isGif,
                                durationMillis = photo.durationMillis,
                                isFavorite = false,
                                trashDaysRemaining = photo.daysRemainingInTrash,
                                isSelected = isSelected,
                                selectionIndex = selectionIndex,
                                isSelectionModeActive = isSelectionModeActive,
                                cellShape = cellShape,
                                targetRatio = 1.0f,
                                onClick = {
                                    if (isSelectionModeActive) {
                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        if (isSelected) {
                                            selectedMediaIds.remove(photo.id)
                                        } else {
                                            selectedMediaIds.add(photo.id)
                                        }
                                    } else {
                                        selectedPhotoIndex = index
                                        selectedPhotoId = photo.id
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isSelected) {
                                        selectedMediaIds.remove(photo.id)
                                    } else {
                                        selectedMediaIds.add(photo.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }



        val isViewerVisible = selectedPhotoIndex != null && sortedTrashItems.isNotEmpty()
        val selectedItemsList = sortedTrashItems.filter { selectedMediaIds.contains(it.id) }

        // Barra flotante M3 Expressive de papelera sin FAB satelite (Restaurar todo y Vaciar)
        TrashFloatingActionBar(
            visible = sortedTrashItems.isNotEmpty() && !isSelectionModeActive && !isViewerVisible && scrollVisibility.isVisible,
            leadingIcon = NierikaIcons.RestoreFromTrash,
            leadingLabel = stringResource(R.string.action_restore_all),
            leadingTooltip = stringResource(R.string.tooltip_restore_all_desc),
            onLeadingClick = {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                showRestoreAllDialog = true
            },
            trailingIcon = NierikaIcons.DeleteSweep,
            trailingLabel = stringResource(R.string.action_empty_trash),
            trailingTooltip = stringResource(R.string.tooltip_empty_trash_desc),
            onTrailingClick = {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                showEmptyTrashDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(10f)
        )

        // Barra flotante de Seleccion para Papelera (Restaurar + Eliminar definitivamente)
        TrashFloatingActionBar(
            visible = isSelectionModeActive && !isViewerVisible,
            leadingIcon = NierikaIcons.RestoreFromTrash,
            leadingLabel = stringResource(R.string.selection_action_restore),
            leadingTooltip = stringResource(R.string.action_restore_photo),
            onLeadingClick = {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onRestoreBatch(selectedItemsList)
                selectedMediaIds.clear()
            },
            trailingIcon = NierikaIcons.Delete,
            trailingLabel = stringResource(R.string.action_delete),
            trailingTooltip = stringResource(R.string.action_delete),
            onTrailingClick = {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                if (isDeleteConfirmationEnabled) {
                    showDeleteSelectedDialog = true
                } else {
                    onDeleteBatchPermanently(selectedItemsList)
                    selectedMediaIds.clear()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(20f)
        )

        // Cerrar visor automáticamente si la papelera queda vacía
        LaunchedEffect(sortedTrashItems.isEmpty()) {
            if (sortedTrashItems.isEmpty() && selectedPhotoIndex != null) {
                selectedPhotoIndex = null
                selectedPhotoId = null
            }
        }

        val resolvedIndex = remember(sortedTrashItems, displayedPhotoId, displayedPhotoIndex) {
            if (displayedPhotoId != null) {
                val found = sortedTrashItems.indexOfFirst { it.id == displayedPhotoId }
                if (found != -1) found else (displayedPhotoIndex ?: 0)
            } else {
                (displayedPhotoIndex ?: 0)
            }.coerceIn(0, sortedTrashItems.lastIndex.coerceAtLeast(0))
        }
        val activeViewerKey = sortedTrashItems.getOrNull(resolvedIndex)?.uri
        val (viewerEnter, viewerExit) = rememberMediaViewerTransition(
            isVisible = isViewerVisible,
            activeMediaKey = activeViewerKey,
            activeMediaIndex = resolvedIndex,
            columnsCount = 3
        )

        // Visor de foto en pantalla completa con opcion Restore y Delete permanente
        AnimatedVisibility(
            visible = isViewerVisible,
            enter = viewerEnter,
            exit = viewerExit,
            modifier = Modifier.fillMaxSize().zIndex(100f)
        ) {
            val morphProgress = rememberMediaCellMorphProgress()
            com.ixeken.nierika.feature.viewer.MediaDetailScreen(
                items = sortedTrashItems,
                initialIndex = resolvedIndex,
                isInTrash = true,
                isTransitionRunning = transition.isRunning,
                isPlaybackPaused = !isViewerVisible,
                cellMorphProgressProvider = { morphProgress.value },
                onRestoreConfirm = { item, onAccepted ->
                    onRestoreItem(item, onAccepted)
                },
                onDeletePermanentlyConfirm = { item, onAccepted ->
                    onDeleteItemPermanently(item, onAccepted)
                },
                onBackClick = {
                    selectedPhotoIndex = null
                    selectedPhotoId = null
                },
                onPageChange = { page, item ->
                    if (selectedPhotoIndex != null) {
                        selectedPhotoId = item.id
                        val found = sortedTrashItems.indexOfFirst { it.id == item.id }
                        selectedPhotoIndex = if (found != -1) found else page
                    }
                }
            )
        }

        // Diálogo de confirmación para restaurar todos
        if (showRestoreAllDialog) {
            AlertDialog(
                onDismissRequest = { showRestoreAllDialog = false },
                icon = {
                    Icon(
                        painter = painterResource(NierikaIcons.RestoreFromTrash),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.action_restore_all),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.restore_photo_subtitle),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButtonWithAnimatedShape(
                        onClick = {
                            showRestoreAllDialog = false
                            onRestoreAllClick()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_restore_all),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                dismissButton = {
                    TextButtonWithAnimatedShape(
                        onClick = { showRestoreAllDialog = false }
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }

        // Diálogo de confirmación para vaciar papelera
        if (showEmptyTrashDialog) {
            AlertDialog(
                onDismissRequest = { showEmptyTrashDialog = false },
                icon = {
                    Icon(
                        painter = painterResource(NierikaIcons.DeleteSweep),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.action_delete),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.delete_permanently_subtitle),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButtonWithAnimatedShape(
                        onClick = {
                            showEmptyTrashDialog = false
                            onEmptyTrashClick()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButtonWithAnimatedShape(
                        onClick = { showEmptyTrashDialog = false }
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }

        // Diálogo de confirmación para eliminar selección
        if (showDeleteSelectedDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteSelectedDialog = false },
                icon = {
                    Icon(
                        painter = painterResource(NierikaIcons.Delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.action_delete),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.delete_permanently_subtitle),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButtonWithAnimatedShape(
                        onClick = {
                            showDeleteSelectedDialog = false
                            val selectedItemsList = sortedTrashItems.filter { selectedMediaIds.contains(it.id) }
                            onDeleteBatchPermanently(selectedItemsList)
                            selectedMediaIds.clear()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButtonWithAnimatedShape(
                        onClick = { showDeleteSelectedDialog = false }
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
    }
    }
}

/**
 * Barra flotante compartida para papelera en modo normal y seleccion multiple.
 * Reutiliza HorizontalFloatingToolbar y botones conectados asimetricos con contraste semantico
 * entre restauracion segura y eliminacion permanente.
 */
@Composable
private fun TrashFloatingActionBar(
    visible: Boolean,
    @DrawableRes leadingIcon: Int,
    leadingLabel: String,
    leadingTooltip: String,
    onLeadingClick: () -> Unit,
    @DrawableRes trailingIcon: Int,
    trailingLabel: String,
    trailingTooltip: String,
    onTrailingClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = MaterialTheme.tokens
    val motionScheme = MaterialTheme.nierikaMotionScheme

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it * 3 },
            animationSpec = motionScheme.fastSpatialSpec()
        ),
        exit = slideOutVertically(
            targetOffsetY = { it * 3 },
            animationSpec = motionScheme.fastSpatialSpec()
        ),
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = tokens.spacing.screenPadding)
            .padding(bottom = tokens.spacing.screenPadding)
    ) {
        HorizontalFloatingToolbar(
            containerColor = tokens.colors.surfaceContainerHigh,
            shape = tokens.shapes.pill,
            contentPadding = PaddingValues(tokens.spacing.elementGap),
            horizontalArrangement = Arrangement.spacedBy(NierikaPrimitives.space2)
        ) {
            NierikaConnectedToolbarButton(
                icon = leadingIcon,
                label = leadingLabel,
                tooltipText = leadingTooltip,
                isLeading = true,
                containerColor = tokens.colors.primary,
                contentColor = tokens.colors.onPrimary,
                onClick = onLeadingClick
            )
            NierikaConnectedToolbarButton(
                icon = trailingIcon,
                label = trailingLabel,
                tooltipText = trailingTooltip,
                isLeading = false,
                containerColor = tokens.colors.errorContainer,
                contentColor = tokens.colors.onErrorContainer,
                onClick = onTrailingClick
            )
        }
    }
}
