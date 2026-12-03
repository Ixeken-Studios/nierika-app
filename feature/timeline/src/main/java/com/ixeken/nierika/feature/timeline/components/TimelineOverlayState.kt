package com.ixeken.nierika.feature.timeline.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ixeken.nierika.core.domain.model.MediaItem

/**
 * Gestor de estado de navegacion para las capas modales y superpuestas de Timeline.
 * Centraliza la visibilidad de visores, hojas modales, busqueda y dialogos
 * para mantener la composicion de TimelineScreen limpia, desacoplada y predecible.
 */
class TimelineOverlayState {
    var isSettingsVisible by mutableStateOf(false)
    var settingsSessionId by mutableIntStateOf(0)
        private set

    fun openSettings() {
        settingsSessionId++
        isSettingsVisible = true
    }
    var isViewerVisible by mutableStateOf(false)
    var activeViewerMediaId by mutableStateOf<Long?>(null)
    var activeViewerMediaIndex by mutableIntStateOf(0)
    var isSearchVisible by mutableStateOf(false)
    var isVaultVisible by mutableStateOf(false)
    var isAddToAlbumVisible by mutableStateOf(false)
    var isCreateAlbumVisible by mutableStateOf(false)
    var isDeleteConfirmVisible by mutableStateOf(false)
    var externalMediaItem by mutableStateOf<MediaItem?>(null)
    var toastMessage by mutableStateOf<String?>(null)

    val hasActiveOverlay: Boolean
        get() = externalMediaItem != null ||
                isViewerVisible ||
                isSearchVisible ||
                isSettingsVisible ||
                isVaultVisible ||
                isAddToAlbumVisible ||
                isCreateAlbumVisible ||
                isDeleteConfirmVisible

    fun dismissTopOverlay(onDismissExternalView: (() -> Unit)? = null) {
        when {
            externalMediaItem != null -> {
                externalMediaItem = null
                onDismissExternalView?.invoke()
            }
            isViewerVisible -> {
                isViewerVisible = false
                onDismissExternalView?.invoke()
            }
            isSearchVisible -> isSearchVisible = false
            isVaultVisible -> isVaultVisible = false
            isCreateAlbumVisible -> isCreateAlbumVisible = false
            isAddToAlbumVisible -> isAddToAlbumVisible = false
            isDeleteConfirmVisible -> isDeleteConfirmVisible = false
            isSettingsVisible -> isSettingsVisible = false
        }
    }

    fun openViewer(item: MediaItem, index: Int) {
        activeViewerMediaIndex = index
        activeViewerMediaId = item.id
        isViewerVisible = true
    }

    fun showToast(message: String) {
        toastMessage = message
    }
}

/**
 * Recuerda la instancia de estado de capas modales a lo largo de recomposiciones.
 */
@Composable
fun rememberTimelineOverlayState(): TimelineOverlayState {
    return remember { TimelineOverlayState() }
}
