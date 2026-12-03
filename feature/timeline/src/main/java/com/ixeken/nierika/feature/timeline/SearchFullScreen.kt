package com.ixeken.nierika.feature.timeline

import androidx.activity.compose.BackHandler
import com.ixeken.nierika.core.designsystem.icon.NierikaIcons
import com.ixeken.nierika.core.designsystem.theme.tokens.tokens
import com.ixeken.nierika.core.designsystem.util.predictiveBackScale
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridFlow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.ixeken.nierika.core.designsystem.util.SyncLazyGridWithTransitionTracker
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import com.ixeken.nierika.core.designsystem.component.NierikaSecurePinField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.designsystem.component.IconButtonWithAnimatedShape
import com.ixeken.nierika.core.designsystem.component.NierikaBackButton
import com.ixeken.nierika.core.designsystem.component.NierikaConnectedFlowButtonGroup
import com.ixeken.nierika.core.designsystem.component.NierikaPhotoGridItem
import com.ixeken.nierika.core.designsystem.theme.nierikaMotionScheme
import com.ixeken.nierika.core.designsystem.util.BiometricHelper
import com.ixeken.nierika.core.domain.model.Album
import com.ixeken.nierika.core.domain.model.MediaItem
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pantalla completa de Búsqueda de Material 3 Expressive.
 * Despliega barra superior acoplada, carrusel de Filter Chips, sugerencias rápidas de tags,
 * álbumes coincidentes y retícula unificada de fotos y vídeos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchFullScreen(
    onCloseClick: () -> Unit,
    onMediaClick: (MediaItem, List<MediaItem>) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onNavigateToVault: () -> Unit = {},
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var isVaultSetupDialogVisible by remember { mutableStateOf(false) }
    var isVaultUnlockDialogVisible by remember { mutableStateOf(false) }
    val vaultPinState = remember { TextFieldState() }
    val vaultConfirmPinState = remember { TextFieldState() }
    var vaultPinError by remember { mutableStateOf<String?>(null) }

    val searchQueryState = rememberTextFieldState(uiState.query)

    LaunchedEffect(searchQueryState) {
        snapshotFlow { searchQueryState.text.toString() }
            .collect { text ->
                viewModel.onQueryChange(text)
            }
    }

    val handleVaultClick: () -> Unit = {
        keyboardController?.hide()
        if (!uiState.isVaultConfigured) {
            vaultPinState.clearText()
            vaultConfirmPinState.clearText()
            vaultPinError = null
            isVaultSetupDialogVisible = true
        } else {
            val activity = context as? androidx.fragment.app.FragmentActivity
            if (activity != null && BiometricHelper.canAuthenticate(context)) {
                BiometricHelper.showBiometricPrompt(
                    activity = activity,
                    title = context.getString(R.string.vault_title),
                    subtitle = context.getString(R.string.vault_enter_pin_subtitle),
                    onSuccess = {
                        onNavigateToVault()
                    },
                    onError = {
                        vaultPinState.clearText()
                        vaultPinError = null
                        isVaultUnlockDialogVisible = true
                    }
                )
            } else {
                vaultPinState.clearText()
                vaultPinError = null
                isVaultUnlockDialogVisible = true
            }
        }
    }



    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Modal DatePickerDialog de Material 3 Expressive
    if (uiState.isDatePickerVisible) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.selectedDateMillis ?: System.currentTimeMillis()
        )

        DatePickerDialog(
            onDismissRequest = { viewModel.onDismissDatePicker() },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        viewModel.onDateSelected(datePickerState.selectedDateMillis)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_apply),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        viewModel.onDismissDatePicker()
                    }
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .predictiveBackScale(enabled = enabled) {
                keyboardController?.hide()
                onCloseClick()
            },
        color = MaterialTheme.tokens.colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 1. Barra de Búsqueda Superior Acoplada (M3E Full-Screen Search Bar)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MaterialTheme.tokens.spacing.screenPadding, vertical = MaterialTheme.tokens.spacing.elementGap),
                shape = MaterialTheme.tokens.shapes.large,
                color = MaterialTheme.tokens.colors.surfaceContainerHigh,
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Botón Atrás
                    NierikaBackButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            keyboardController?.hide()
                            onCloseClick()
                        }
                    )

                    // Campo de entrada de texto
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (uiState.query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        BasicTextField(
                            state = searchQueryState,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Search
                            ),
                            onKeyboardAction = {
                                keyboardController?.hide()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }

                    // Botón Limpiar
                    if (searchQueryState.text.isNotEmpty()) {
                        IconButtonWithAnimatedShape(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                searchQueryState.clearText()
                                viewModel.onClearQuery()
                            },
                            buttonSize = 36.dp
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.Close),
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2. Grupo Conectado de Filtros con FlowRow M3 Expressive (sin bordes)
            val filterItems = remember {
                listOf(
                    SearchFilter.ALL,
                    SearchFilter.FAVORITES,
                    SearchFilter.PHOTOS,
                    SearchFilter.VIDEOS,
                    SearchFilter.ALBUMS,
                    SearchFilter.TAGS,
                    SearchFilter.DATE
                )
            }

            val allFilterLabel = stringResource(R.string.search_filter_all)
            val favoritesFilterLabel = stringResource(R.string.search_filter_favorites)
            val photosFilterLabel = stringResource(R.string.search_filter_photos)
            val videosFilterLabel = stringResource(R.string.search_filter_videos)
            val albumsFilterLabel = stringResource(R.string.search_filter_albums)
            val tagsFilterLabel = stringResource(R.string.search_filter_tags)
            val dateFilterLabel = stringResource(R.string.search_filter_date)

            val formattedDateLabel = remember(uiState.selectedDateMillis) {
                if (uiState.selectedDateMillis != null) {
                    val date = Date(uiState.selectedDateMillis!!)
                    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(date)
                } else null
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                NierikaConnectedFlowButtonGroup(
                    items = filterItems,
                    isSelected = { filter ->
                        when (filter) {
                            SearchFilter.ALL -> uiState.selectedFilter == SearchFilter.ALL && uiState.selectedDateMillis == null
                            SearchFilter.DATE -> uiState.selectedDateMillis != null || uiState.selectedFilter == SearchFilter.DATE
                            else -> uiState.selectedFilter == filter
                        }
                    },
                    onItemSelected = { filter ->
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        when (filter) {
                            SearchFilter.ALL -> {
                                viewModel.onFilterSelect(SearchFilter.ALL)
                                viewModel.onClearDateFilter()
                            }
                            SearchFilter.DATE -> {
                                viewModel.onFilterSelect(SearchFilter.DATE)
                            }
                            else -> {
                                viewModel.onFilterSelect(filter)
                            }
                        }
                    },
                    labelProvider = { filter ->
                        when (filter) {
                            SearchFilter.ALL -> allFilterLabel
                            SearchFilter.FAVORITES -> favoritesFilterLabel
                            SearchFilter.PHOTOS -> photosFilterLabel
                            SearchFilter.VIDEOS -> videosFilterLabel
                            SearchFilter.ALBUMS -> albumsFilterLabel
                            SearchFilter.TAGS -> tagsFilterLabel
                            SearchFilter.DATE -> formattedDateLabel ?: dateFilterLabel
                        }
                    },
                    iconProvider = { filter ->
                        when (filter) {
                            SearchFilter.ALL -> null
                            SearchFilter.FAVORITES -> NierikaIcons.Favorite
                            SearchFilter.PHOTOS -> NierikaIcons.Image
                            SearchFilter.VIDEOS -> NierikaIcons.Videocam
                            SearchFilter.ALBUMS -> NierikaIcons.Folder
                            SearchFilter.TAGS -> NierikaIcons.Tag
                            SearchFilter.DATE -> NierikaIcons.DateRange
                        }
                    },
                    trailingIconProvider = { filter ->
                        if (filter == SearchFilter.DATE && uiState.selectedDateMillis != null) {
                            NierikaIcons.Close
                        } else null
                    },
                    onTrailingIconClick = { filter ->
                        if (filter == SearchFilter.DATE) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            viewModel.onClearDateFilter()
                        }
                    },
                    contentPadding = PaddingValues(vertical = 7.dp, horizontal = 12.dp),
                    fontSize = 13.sp,
                    iconSize = 16.dp
                )
            }

            // 3. Contenido de Resultados / Bóveda / Resumen Inicial
            if (uiState.isVaultTriggerMatch) {
                // Tarjeta de Disparador Discreto de la Bóveda Oculta
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VaultSearchTriggerCard(
                        isConfigured = uiState.isVaultConfigured,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            handleVaultClick()
                        }
                    )
                }
            } else if (!uiState.isSearching) {
                // Estado inicial con categorías, álbumes destacados y sugerencias
                SearchInitialOverview(
                    uiState = uiState,
                    onFilterSelect = { filter ->
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        viewModel.onFilterSelect(filter)
                    },
                    onAlbumClick = { album ->
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onAlbumClick(album)
                    },
                    onTagSelect = { tag ->
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        searchQueryState.setTextAndPlaceCursorAtEnd("#$tag")
                        viewModel.onTagSelect(tag)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else if (uiState.isSearching && uiState.matchingAlbums.isEmpty() && uiState.matchingMedia.isEmpty()) {
                // Estado sin resultados
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(NierikaIcons.SearchOff),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.search_no_results_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = stringResource(R.string.search_no_results_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Retícula Unificada de Resultados
                val searchGridState = rememberLazyGridState()
                SyncLazyGridWithTransitionTracker(gridState = searchGridState) { activeKey ->
                    val mediaIdx = uiState.matchingMedia.indexOfFirst { it.uri == activeKey }
                    if (mediaIdx != -1) {
                        val headerOffset = (if (uiState.matchingAlbums.isNotEmpty()) 1 else 0) + 1
                        headerOffset + mediaIdx
                    } else {
                        -1
                    }
                }
                LazyVerticalGrid(
                    state = searchGridState,
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 80.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Sección de Álbumes coincidentes
                    if (uiState.matchingAlbums.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, contentType = "albums_section") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.search_section_albums) + " (${uiState.matchingAlbums.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = uiState.matchingAlbums,
                                        key = { it.id },
                                        contentType = { "album_card" }
                                    ) { album ->
                                        AlbumSearchCard(
                                            album = album,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                                onAlbumClick(album)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Encabezado de Fotos y Vídeos
                    if (uiState.matchingMedia.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, contentType = "media_header") {
                            Text(
                                text = stringResource(R.string.search_section_media) + " (${uiState.matchingMedia.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                            )
                        }

                        // Celdas unificadas TimelinePhotoGridItem
                        items(
                            items = uiState.matchingMedia,
                            key = { it.id },
                            contentType = { "photo_item" }
                        ) { mediaItem ->
                            NierikaPhotoGridItem(
                                uri = mediaItem.uri,
                                displayName = mediaItem.displayName,
                                isVideo = mediaItem.isVideo,
                                isGif = mediaItem.isGif,
                                durationMillis = mediaItem.durationMillis,
                                isFavorite = mediaItem.isFavorite,
                                isSelected = false,
                                isSelectionModeActive = false,
                                cellShape = RoundedCornerShape(12.dp),
                                targetRatio = 1f,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    onMediaClick(mediaItem, uiState.matchingMedia)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Diálogo de Configuración de PIN de la Bóveda
        if (isVaultSetupDialogVisible) {
            AlertDialog(
                onDismissRequest = { isVaultSetupDialogVisible = false },
                title = { Text(text = stringResource(R.string.vault_setup_title)) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.vault_setup_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        NierikaSecurePinField(
                            state = vaultPinState,
                            label = stringResource(R.string.vault_pin_hint),
                            isError = vaultPinError != null,
                            imeAction = ImeAction.Next
                        )

                        NierikaSecurePinField(
                            state = vaultConfirmPinState,
                            label = stringResource(R.string.vault_pin_confirm_hint),
                            isError = vaultPinError != null,
                            errorMessage = vaultPinError,
                            imeAction = ImeAction.Done
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val pin = vaultPinState.text.toString().trim()
                            val confirmPin = vaultConfirmPinState.text.toString().trim()
                            when {
                                pin.length < 4 -> {
                                    vaultPinError = context.getString(R.string.vault_pin_invalid)
                                }
                                pin != confirmPin -> {
                                    vaultPinError = context.getString(R.string.vault_pin_mismatch)
                                }
                                else -> {
                                    viewModel.setVaultPin(pin)
                                    isVaultSetupDialogVisible = false
                                    onNavigateToVault()
                                }
                            }
                        }
                    ) {
                        Text(text = stringResource(R.string.vault_action_set_pin))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isVaultSetupDialogVisible = false }) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                }
            )
        }

        // Diálogo de Desbloqueo por PIN de la Bóveda
        if (isVaultUnlockDialogVisible) {
            val coroutineScope = rememberCoroutineScope()
            AlertDialog(
                onDismissRequest = { isVaultUnlockDialogVisible = false },
                title = { Text(text = stringResource(R.string.vault_enter_pin_title)) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.vault_enter_pin_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        NierikaSecurePinField(
                            state = vaultPinState,
                            label = stringResource(R.string.vault_pin_hint),
                            isError = vaultPinError != null,
                            errorMessage = vaultPinError,
                            imeAction = ImeAction.Done
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val isCorrect = viewModel.verifyVaultPin(vaultPinState.text.toString().trim())
                                if (isCorrect) {
                                    isVaultUnlockDialogVisible = false
                                    onNavigateToVault()
                                } else {
                                    vaultPinError = context.getString(R.string.vault_pin_incorrect)
                                }
                            }
                        }
                    ) {
                        Text(text = stringResource(R.string.vault_action_unlock))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isVaultUnlockDialogVisible = false }) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                }
            )
        }
    }
}

/**
 * Mosaico interactivo de categoría para la pantalla de búsqueda con estilo Material 3 Expressive.
 * Centraliza contenedor elevado surfaceContainerHigh, icono semántico y contador dinámico.
 */
@Composable
private fun CategorySearchTile(
    label: String,
    count: Int,
    @DrawableRes icon: Int,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onClick()
        },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Vista de resumen inicial cuando no hay búsqueda activa ni consultas de texto.
 * Despliega mosaicos de acceso rápido por categoría, carrusel de álbumes principales
 * y sugerencias de etiquetas disponibles sin bordes perimetrales.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun SearchInitialOverview(
    uiState: SearchUiState,
    onFilterSelect: (SearchFilter) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onTagSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Mosaico de Categorías Rápidas
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.search_section_categories),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Grid(
                config = {
                    val cols = if (constraints.maxWidth >= 560.dp.roundToPx()) 4 else 2
                    repeat(cols) { column(1.fr) }
                    flow = GridFlow.Row
                    gap(10.dp)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                CategorySearchTile(
                    label = stringResource(R.string.category_favorites),
                    count = uiState.favoritesCount,
                    icon = NierikaIcons.Favorite,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { onFilterSelect(SearchFilter.FAVORITES) },
                    modifier = Modifier.fillMaxWidth()
                )

                CategorySearchTile(
                    label = stringResource(R.string.category_videos),
                    count = uiState.videosCount,
                    icon = NierikaIcons.Videocam,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { onFilterSelect(SearchFilter.VIDEOS) },
                    modifier = Modifier.fillMaxWidth()
                )

                CategorySearchTile(
                    label = stringResource(R.string.search_filter_photos),
                    count = uiState.photosCount,
                    icon = NierikaIcons.Image,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { onFilterSelect(SearchFilter.PHOTOS) },
                    modifier = Modifier.fillMaxWidth()
                )

                CategorySearchTile(
                    label = stringResource(R.string.search_filter_albums),
                    count = uiState.initialAlbums.size,
                    icon = NierikaIcons.Folder,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { onFilterSelect(SearchFilter.ALBUMS) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. Carrusel Horizontal de Álbumes Destacados
        if (uiState.initialAlbums.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.search_section_albums),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.initialAlbums,
                        key = { it.id },
                        contentType = { "album_card" }
                    ) { album ->
                        AlbumSearchCard(
                            album = album,
                            onClick = { onAlbumClick(album) }
                        )
                    }
                }
            }
        }

        // 3. Sugerencias de Etiquetas
        if (uiState.availableTags.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(NierikaIcons.Tag),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.search_recent_suggestions),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.availableTags.forEach { tag ->
                        key(tag) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        onTagSelect(tag)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

/**
 * Tarjeta horizontal representativa de álbum encontrado en la búsqueda.
 */
@Composable
private fun AlbumSearchCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .width(160.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (!album.coverUri.isNullOrEmpty()) {
                    AsyncImage(
                        model = album.coverUri,
                        contentDescription = album.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(NierikaIcons.Folder),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.album_items_count, album.itemCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VaultSearchTriggerCard(
    isConfigured: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                painter = painterResource(NierikaIcons.Lock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.vault_search_trigger_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isConfigured) {
                        stringResource(R.string.vault_search_trigger_subtitle)
                    } else {
                        stringResource(R.string.vault_search_setup_subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
