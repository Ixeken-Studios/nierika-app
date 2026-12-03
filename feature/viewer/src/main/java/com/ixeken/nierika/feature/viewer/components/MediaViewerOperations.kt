package com.ixeken.nierika.feature.viewer.components

import android.app.Activity
import android.app.WallpaperManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.ixeken.nierika.core.designsystem.R
import com.ixeken.nierika.core.domain.model.MediaItem
import com.ixeken.nierika.core.mediastore.ExifRemovalResult
import com.ixeken.nierika.core.mediastore.RenameResult
import com.ixeken.nierika.core.mediastore.StoragePermissionHelper
import com.ixeken.nierika.core.mediastore.UpdateDateTimeResult
import com.ixeken.nierika.core.mediastore.VideoFrameExtractor
import com.ixeken.nierika.core.mediastore.removeExifMetadata
import com.ixeken.nierika.core.mediastore.renameMediaFile
import com.ixeken.nierika.core.mediastore.updateMediaDateTime
import com.ixeken.nierika.feature.editor.EditorActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Resuelve el ancho y alto verticales efectivos tras aplicar la rotacion EXIF
 * para empatar exactamente el espacio de coordenadas devuelto por ML Kit.
 */
internal fun resolveUprightDimensions(width: Int, height: Int, rotationDegrees: Int): Pair<Int, Int> {
    val normalized = ((rotationDegrees % 360) + 360) % 360
    return when (normalized) {
        90, 270 -> height to width
        else -> width to height
    }
}

/**
 * Decodifica la imagen con submuestreo preventivo a 2048 px y orientacion EXIF real para evitar
 * picos de memoria en fotos de 50-200 MP y garantizar coordenadas alineadas en ML Kit.
 */
suspend fun prepareInputImageForOcr(context: Context, uri: Uri): InputImage = withContext(Dispatchers.IO) {
    val rotationDegrees = runCatching {
        context.contentResolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
    }.getOrDefault(0)

    val bitmap = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var inSampleSize = 1
        while (bounds.outWidth / inSampleSize > 3200 || bounds.outHeight / inSampleSize > 3200) {
            inSampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOptions) }
    }.getOrNull()

    if (bitmap != null) {
        InputImage.fromBitmap(bitmap, rotationDegrees)
    } else {
        InputImage.fromFilePath(context, uri)
    }
}

/**
 * Titular de estado y despachador de operaciones del visor de fotos y videos.
 * Centraliza los contratos de Activity Result (MediaStore intents con confirmación del sistema,
 * permisos de almacenamiento y editor de imágenes) y las acciones asíncronas de OCR y video.
 */
class MediaViewerOperations(
    val context: Context,
    val activity: Activity?,
    val coroutineScope: CoroutineScope,
    val onRefreshSilent: () -> Unit,
    val onEditSuccess: (String) -> Unit
) {
    var isEditingActive by mutableStateOf(false)
    var targetMediaUriToFocus by mutableStateOf<String?>(null)

    val localDateTimeOverrides = mutableStateMapOf<Long, Long>()
    var pendingExifRemovalUri by mutableStateOf<Uri?>(null)
    var pendingDateTimeUpdate by mutableStateOf<Pair<Uri, Long>?>(null)
    var pendingRenameFile by mutableStateOf<Pair<Uri, String>?>(null)

    var isOcrActive by mutableStateOf(false)
    var isOcrScanning by mutableStateOf(false)
    var ocrBlocks by mutableStateOf<List<MergedTextBlock>>(emptyList())
    var ocrImageWidth by mutableIntStateOf(0)
    var ocrImageHeight by mutableIntStateOf(0)

    private var textRecognizer: TextRecognizer? = null
    private var ocrJob: Job? = null
    private var ocrSourceMediaId: Long? = null

    var exifLauncher: ((IntentSenderRequest) -> Unit)? = null
    var storageLauncher: ((Intent) -> Unit)? = null
    var editorLauncher: ((Intent) -> Unit)? = null

    fun resolveItemWithOverrides(item: MediaItem): MediaItem {
        val overrideMillis = localDateTimeOverrides[item.id]
        return if (overrideMillis != null) item.copy(dateTakenMillis = overrideMillis) else item
    }

    fun launchEditor(item: MediaItem) {
        isEditingActive = true
        val intent = EditorActivity.createIntent(
            context = context,
            mediaUri = item.uri,
            isVideo = item.isVideo
        )
        editorLauncher?.invoke(intent)
    }

    fun renameFile(uri: Uri, newFullName: String) {
        coroutineScope.launch(Dispatchers.IO) {
            val result = context.renameMediaFile(uri, newFullName)
            withContext(Dispatchers.Main) {
                when (result) {
                    is RenameResult.Success -> {
                        Toast.makeText(context, context.getString(R.string.rename_success), Toast.LENGTH_SHORT).show()
                        onRefreshSilent()
                    }
                    is RenameResult.PermissionRequired -> {
                        val sender = result.intentSender
                        if (sender != null) {
                            pendingRenameFile = uri to newFullName
                            exifLauncher?.invoke(IntentSenderRequest.Builder(sender).build())
                        }
                    }
                    is RenameResult.Error -> {
                        val msg = result.message ?: context.getString(R.string.rename_error)
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun updateDateTime(uri: Uri, newTimestampMillis: Long, itemId: Long) {
        coroutineScope.launch(Dispatchers.IO) {
            val result = context.updateMediaDateTime(uri, newTimestampMillis)
            withContext(Dispatchers.Main) {
                when (result) {
                    is UpdateDateTimeResult.Success -> {
                        localDateTimeOverrides[itemId] = newTimestampMillis
                        Toast.makeText(context, context.getString(R.string.edit_date_time_success), Toast.LENGTH_SHORT).show()
                        onRefreshSilent()
                    }
                    is UpdateDateTimeResult.PermissionRequired -> {
                        val sender = result.intentSender
                        if (sender != null) {
                            pendingDateTimeUpdate = uri to newTimestampMillis
                            exifLauncher?.invoke(IntentSenderRequest.Builder(sender).build())
                        } else {
                            Toast.makeText(context, context.getString(R.string.edit_date_time_permission_required), Toast.LENGTH_SHORT).show()
                        }
                    }
                    is UpdateDateTimeResult.Error -> {
                        val msg = result.message ?: context.getString(R.string.edit_date_time_error)
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun removeExif(targetUri: Uri) {
        coroutineScope.launch(Dispatchers.IO) {
            val result = context.removeExifMetadata(targetUri)
            withContext(Dispatchers.Main) {
                when (result) {
                    is ExifRemovalResult.Success -> {
                        Toast.makeText(context, context.getString(R.string.remove_exif_success), Toast.LENGTH_SHORT).show()
                        onRefreshSilent()
                    }
                    is ExifRemovalResult.PermissionRequired -> {
                        pendingExifRemovalUri = targetUri
                        val sender = result.intentSender
                        if (sender != null) {
                            exifLauncher?.invoke(IntentSenderRequest.Builder(sender).build())
                        } else {
                            Toast.makeText(context, context.getString(R.string.remove_exif_storage_access_required), Toast.LENGTH_LONG).show()
                            storageLauncher?.invoke(StoragePermissionHelper.createManageStorageIntent(context))
                        }
                    }
                    is ExifRemovalResult.Error -> {
                        val errorMsg = result.message ?: context.getString(R.string.remove_exif_error)
                        Toast.makeText(context, "${context.getString(R.string.remove_exif_error)}: $errorMsg", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    fun saveVideoFrame(videoUri: String, positionMs: Long) {
        coroutineScope.launch {
            val result = VideoFrameExtractor.saveVideoFrame(
                context = context,
                videoUri = Uri.parse(videoUri),
                positionMs = positionMs
            )
            if (result.isSuccess) {
                onRefreshSilent()
                Toast.makeText(context, context.getString(R.string.video_frame_saved_success), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, context.getString(R.string.video_frame_save_error), Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun enterPip() {
        val act = activity
        if (act != null && !act.isFinishing && !act.isDestroyed && !act.isInPictureInPictureMode) {
            try {
                act.enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build())
            } catch (_: Throwable) {}
        }
    }

    fun openWith(item: MediaItem) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(item.uri), if (item.isVideo) "video/*" else "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, context.getString(R.string.menu_open_with))
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, e.localizedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Delega al selector nativo del sistema para recortar y aplicar la foto como fondo de pantalla
     * sin solicitar el permiso SET_WALLPAPER ni duplicar pantallas de recorte.
     */
    fun setAsWallpaper(item: MediaItem) {
        val uri = Uri.parse(item.uri)
        val mimeType = item.mimeType.takeIf { it.startsWith("image/") } ?: "image/*"
        try {
            val intent = WallpaperManager.getInstance(context)
                .getCropAndSetWallpaperIntent(uri)
                .apply { addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            context.startActivity(intent)
        } catch (_: IllegalArgumentException) {
            try {
                val attachIntent = Intent(Intent.ACTION_ATTACH_DATA).apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                    setDataAndType(uri, mimeType)
                    putExtra("mimeType", mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(attachIntent, context.getString(R.string.menu_set_as_wallpaper))
                )
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    e.localizedMessage ?: context.getString(R.string.wallpaper_set_error),
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                context,
                e.localizedMessage ?: context.getString(R.string.wallpaper_set_error),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun copyToClipboard(item: MediaItem) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newUri(context.contentResolver, "Image", Uri.parse(item.uri))
        clipboard.setPrimaryClip(clip)
    }

    fun shareMedia(item: MediaItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = if (item.isVideo) "video/*" else "image/*"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(item.uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, null))
    }

    /**
     * Cancela cualquier escaneo OCR en curso y cierra la superposicion para evitar carreras al paginar.
     */
    fun cancelOcr() {
        ocrJob?.cancel()
        ocrJob = null
        ocrSourceMediaId = null
        isOcrScanning = false
        isOcrActive = false
    }

    /**
     * Libera el cliente nativo de ML Kit al salir del visor para evitar fugas de memoria y Play Services.
     */
    fun closeOcr() {
        cancelOcr()
        textRecognizer?.close()
        textRecognizer = null
    }

    /**
     * Ejecuta reconocimiento de texto sobre el medio activo con proteccion contra doble disparo,
     * fusion de bloques fuera del hilo principal y aviso especifico si el modelo ML Kit no esta disponible.
     */
    fun detectTextOcr(item: MediaItem) {
        if (isOcrScanning && ocrSourceMediaId == item.id) return
        ocrJob?.cancel()
        ocrSourceMediaId = item.id
        isOcrScanning = true
        ocrJob = coroutineScope.launch {
            try {
                val uri = Uri.parse(item.uri)
                val inputImage = prepareInputImageForOcr(context, uri)
                val (uprightW, uprightH) = resolveUprightDimensions(
                    width = inputImage.width,
                    height = inputImage.height,
                    rotationDegrees = inputImage.rotationDegrees
                )

                val recognizer = textRecognizer
                    ?: TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).also { textRecognizer = it }

                val visionText = withContext(Dispatchers.IO) {
                    suspendCancellableCoroutine<Text> { continuation ->
                        recognizer.process(inputImage)
                            .addOnSuccessListener { result ->
                                if (continuation.isActive) continuation.resume(result)
                            }
                            .addOnFailureListener { error ->
                                if (continuation.isActive) continuation.resumeWithException(error)
                            }
                    }
                }

                val merged = withContext(Dispatchers.Default) {
                    OcrTextEngine.mergeBlocks(OcrTextEngine.toRawBlocks(visionText.textBlocks))
                }

                if (ocrSourceMediaId != item.id) return@launch
                if (merged.isEmpty()) {
                    Toast.makeText(context, context.getString(R.string.ocr_no_text_found), Toast.LENGTH_SHORT).show()
                } else {
                    ocrImageWidth = uprightW
                    ocrImageHeight = uprightH
                    ocrBlocks = merged
                    isOcrActive = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MlKitException) {
                Log.e("NierikaOCR", "ML Kit OCR fallo con codigo ${e.errorCode}", e)
                if (ocrSourceMediaId != item.id) return@launch
                Toast.makeText(context, context.getString(R.string.ocr_error_unavailable), Toast.LENGTH_SHORT).show()
            } catch (e: Throwable) {
                Log.e("NierikaOCR", "Error inesperado durante OCR", e)
                if (ocrSourceMediaId != item.id) return@launch
                Toast.makeText(context, context.getString(R.string.ocr_error_unavailable), Toast.LENGTH_SHORT).show()
            } finally {
                if (ocrSourceMediaId == item.id) {
                    isOcrScanning = false
                }
            }
        }
    }
}

/**
 * Crea y recuerda la instancia de operaciones conectando los contratos de ActivityResult.
 */
@Composable
fun rememberMediaViewerOperations(
    onRefreshSilent: () -> Unit,
    onEditSuccess: (String) -> Unit
): MediaViewerOperations {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val activity = remember(context) {
        var ctx = context
        while (ctx is android.content.ContextWrapper && ctx !is Activity) {
            ctx = ctx.baseContext
        }
        ctx as? Activity
    }

    val operations = remember(context, activity, coroutineScope) {
        MediaViewerOperations(
            context = context,
            activity = activity,
            coroutineScope = coroutineScope,
            onRefreshSilent = onRefreshSilent,
            onEditSuccess = onEditSuccess
        )
    }

    val exifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            operations.pendingExifRemovalUri?.let { uri ->
                operations.removeExif(uri)
            }
            operations.pendingDateTimeUpdate?.let { (uri, newTimestamp) ->
                coroutineScope.launch(Dispatchers.IO) {
                    val retryResult = context.updateMediaDateTime(uri, newTimestamp)
                    withContext(Dispatchers.Main) {
                        if (retryResult is UpdateDateTimeResult.Success) {
                            Toast.makeText(context, context.getString(R.string.edit_date_time_success), Toast.LENGTH_SHORT).show()
                            onRefreshSilent()
                        }
                    }
                }
            }
            operations.pendingRenameFile?.let { (uri, newName) ->
                operations.renameFile(uri, newName)
            }
        } else {
            Toast.makeText(context, context.getString(R.string.remove_exif_permission_denied), Toast.LENGTH_SHORT).show()
        }
        operations.pendingExifRemovalUri = null
        operations.pendingDateTimeUpdate = null
        operations.pendingRenameFile = null
    }

    val manageStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        operations.pendingExifRemovalUri?.let { uri ->
            operations.removeExif(uri)
        }
        operations.pendingExifRemovalUri = null
    }

    val editorLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        operations.isEditingActive = false
        if (result.resultCode == Activity.RESULT_OK) {
            val savedUri = result.data?.dataString ?: result.data?.getStringExtra(EditorActivity.EXTRA_SAVED_URI)
            if (!savedUri.isNullOrBlank()) {
                operations.targetMediaUriToFocus = savedUri
                onEditSuccess(savedUri)
            }
        }
    }

    operations.exifLauncher = { exifPermissionLauncher.launch(it) }
    operations.storageLauncher = { manageStorageLauncher.launch(it) }
    operations.editorLauncher = { editorLauncher.launch(it) }

    DisposableEffect(operations) {
        onDispose { operations.closeOcr() }
    }

    return operations
}
