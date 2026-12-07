package com.ixeken.nierika.feature.timeline.components

import android.app.Activity
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.feature.timeline.TimelineViewModel

/**
 * Gestor de operaciones multimedia destructivas y de restauracion mediante ActivityResultLaunchers.
 * Encapsula la orquestacion de IntentSender del sistema operativo para confirmar mutaciones
 * en MediaStore y sincronizar en tiempo real el repositorio local mediante refreshSilent.
 */
class TimelineMediaOperations(
    val requestPermanentDelete: (List<MediaItem>, (() -> Unit)?) -> Unit,
    val requestTrash: (List<MediaItem>, (() -> Unit)?) -> Unit,
    val requestRestore: (List<MediaItem>, (() -> Unit)?) -> Unit
)

/**
 * Recuerda e inicializa los launchers de actividad para borrado, envio a papelera y restauracion.
 * Al aislar estos tres contratos de IntentSender se reduce la sobrecarga de codigo en TimelineScreen
 * previniendo fugas de estado en las peticiones pendientes del framework de Android.
 */
@Composable
fun rememberTimelineMediaOperations(
    timelineViewModel: TimelineViewModel,
    context: Context
): TimelineMediaOperations {
    var pendingDeleteItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pendingDeleteOnAccepted by remember { mutableStateOf<(() -> Unit)?>(null) }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingDeleteItems.isNotEmpty()) {
                timelineViewModel.deletePermanentlyFromDb(pendingDeleteItems.map { it.id })
                pendingDeleteItems = emptyList()
            } else {
                timelineViewModel.refreshSilent()
            }
            pendingDeleteOnAccepted?.invoke()
        } else {
            pendingDeleteItems = emptyList()
        }
        pendingDeleteOnAccepted = null
    }

    val requestPermanentDelete: (List<MediaItem>, (() -> Unit)?) -> Unit = remember(context, timelineViewModel) {
        { items, onAccepted ->
            pendingDeleteItems = items
            pendingDeleteOnAccepted = onAccepted
            val intentSender = timelineViewModel.createDeleteIntentSender(context, items)
            if (intentSender != null) {
                deleteLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            } else {
                timelineViewModel.deletePermanentlyFromDb(items.map { it.id })
                pendingDeleteItems = emptyList()
                onAccepted?.invoke()
                pendingDeleteOnAccepted = null
            }
        }
    }

    var pendingTrashItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pendingTrashOnAccepted by remember { mutableStateOf<(() -> Unit)?>(null) }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingTrashItems.isNotEmpty()) {
                timelineViewModel.moveToTrashBatch(pendingTrashItems)
                pendingTrashItems = emptyList()
            } else {
                timelineViewModel.refreshSilent()
            }
            pendingTrashOnAccepted?.invoke()
        } else {
            pendingTrashItems = emptyList()
        }
        pendingTrashOnAccepted = null
    }

    val requestTrash: (List<MediaItem>, (() -> Unit)?) -> Unit = remember(context, timelineViewModel) {
        { items, onAccepted ->
            pendingTrashItems = items
            pendingTrashOnAccepted = onAccepted
            val intentSender = timelineViewModel.createTrashIntentSender(context, items, isTrash = true)
            if (intentSender != null) {
                trashLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            } else {
                timelineViewModel.moveToTrashBatch(items)
                pendingTrashItems = emptyList()
                onAccepted?.invoke()
                pendingTrashOnAccepted = null
            }
        }
    }

    var pendingRestoreItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var pendingRestoreOnAccepted by remember { mutableStateOf<(() -> Unit)?>(null) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingRestoreItems.isNotEmpty()) {
                timelineViewModel.restoreBatch(pendingRestoreItems)
                pendingRestoreItems = emptyList()
            } else {
                timelineViewModel.refreshSilent()
            }
            pendingRestoreOnAccepted?.invoke()
        } else {
            pendingRestoreItems = emptyList()
        }
        pendingRestoreOnAccepted = null
    }

    val requestRestore: (List<MediaItem>, (() -> Unit)?) -> Unit = remember(context, timelineViewModel) {
        { items, onAccepted ->
            pendingRestoreItems = items
            pendingRestoreOnAccepted = onAccepted
            val intentSender = timelineViewModel.createTrashIntentSender(context, items, isTrash = false)
            if (intentSender != null) {
                restoreLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            } else {
                timelineViewModel.restoreBatch(items)
                pendingRestoreItems = emptyList()
                onAccepted?.invoke()
                pendingRestoreOnAccepted = null
            }
        }
    }

    return remember(requestPermanentDelete, requestTrash, requestRestore) {
        TimelineMediaOperations(
            requestPermanentDelete = requestPermanentDelete,
            requestTrash = requestTrash,
            requestRestore = requestRestore
        )
    }
}
