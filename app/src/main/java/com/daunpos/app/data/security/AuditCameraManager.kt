package com.daunpos.app.data.security

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.daunpos.app.data.formatRupiah
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/**
 * Event-triggered front camera capture engine for DaunPOS Anti-Fraud Selfie Audit Log.
 * Runs fully asynchronously so cashier operations never block or lag.
 * Includes anti-spam cooldown, barcode-scanner collision guard, auto-exposure warm-up,
 * watermark stamping, JPEG 65% compression (~30-50 KB), and private internal storage.
 */
object AuditCameraManager {

    private const val TAG = "DaunPOSAuditCamera"
    private const val COOLDOWN_MS = 3_000L
    private const val EXPOSURE_WARMUP_MS = 420L
    private const val JPEG_QUALITY = 65

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val captureExecutor = Executors.newSingleThreadExecutor()
    private val captureMutex = Mutex()

    @Volatile
    private var lifecycleOwnerRef: WeakReference<LifecycleOwner>? = null

    @Volatile
    private var lastCaptureAtMs: Long = 0L

    /** Set true while BarcodeScannerDialog holds CameraX to prevent camera resource collision. */
    @Volatile
    var isExternalCameraBusy: Boolean = false

    fun attachLifecycleOwner(owner: LifecycleOwner) {
        lifecycleOwnerRef = WeakReference(owner)
    }

    fun detachLifecycleOwner(owner: LifecycleOwner) {
        if (lifecycleOwnerRef?.get() === owner) {
            lifecycleOwnerRef = null
        }
    }

    fun hasCameraPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun photosRootDir(context: Context): File = File(context.filesDir, "audit_logs")

    fun captureAsync(
        context: Context,
        entryId: String,
        eventLabel: String,
        actorName: String,
        amount: Int?,
        timestampMs: Long = System.currentTimeMillis(),
        bypassCooldown: Boolean = false,
        onSaved: (String) -> Unit
    ) {
        val appCtx = context.applicationContext
        if (isExternalCameraBusy || !hasCameraPermission(appCtx)) return

        val now = System.currentTimeMillis()
        if (!bypassCooldown && now - lastCaptureAtMs < COOLDOWN_MS) return

        val owner = lifecycleOwnerRef?.get() ?: return
        if (!owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return

        scope.launch {
            if (!captureMutex.tryLock()) return@launch
            try {
                if (isExternalCameraBusy) return@launch
                val currentNow = System.currentTimeMillis()
                if (!bypassCooldown && currentNow - lastCaptureAtMs < COOLDOWN_MS) return@launch

                val captured = captureFrontFrame(appCtx, owner) ?: return@launch
                lastCaptureAtMs = System.currentTimeMillis()

                val rawBitmap = BitmapFactory.decodeByteArray(captured.jpegBytes, 0, captured.jpegBytes.size)
                    ?: return@launch

                val prepared = AuditWatermarkUtils.rotateAndResizeBitmap(
                    source = rawBitmap,
                    rotationDegrees = captured.rotationDegrees,
                    maxDimension = 640
                )
                if (prepared !== rawBitmap) rawBitmap.recycle()

                val watermarked = AuditWatermarkUtils.addAuditWatermark(
                    original = prepared,
                    timestampText = AuditWatermarkUtils.formatWatermarkTimestamp(timestampMs),
                    eventLabel = eventLabel,
                    actorName = actorName,
                    amountText = amount?.let { formatRupiah(it) }.orEmpty()
                )

                val outFile = AuditWatermarkUtils.buildAuditPhotoFile(
                    photosRootDir = photosRootDir(appCtx),
                    timestampMs = timestampMs,
                    entryId = entryId
                )
                FileOutputStream(outFile).use { fos ->
                    watermarked.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
                }
                watermarked.recycle()
                if (prepared !== watermarked && !prepared.isRecycled) {
                    prepared.recycle()
                }

                onSaved(outFile.absolutePath)
            } catch (t: Throwable) {
                Log.w(TAG, "Selfie audit capture skipped: ${t.message}")
            } finally {
                captureMutex.unlock()
            }
        }
    }

    private data class CapturedFrame(
        val jpegBytes: ByteArray,
        val rotationDegrees: Int
    )

    private suspend fun captureFrontFrame(
        appContext: Context,
        owner: LifecycleOwner
    ): CapturedFrame? {
        val cameraProvider = getCameraProvider(appContext) ?: return null
        val hasFront = runCatching {
            cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
        }.getOrDefault(false)
        if (!hasFront) return null

        val resolutionSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(480, 640),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                )
            )
            .build()

        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setResolutionSelector(resolutionSelector)
            .build()

        val bound = withContext(Dispatchers.Main) {
            if (!owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) || isExternalCameraBusy) {
                return@withContext false
            }
            runCatching {
                cameraProvider.bindToLifecycle(
                    owner,
                    CameraSelector.DEFAULT_FRONT_CAMERA,
                    imageCapture
                )
                true
            }.onFailure { err ->
                Log.w(TAG, "bindToLifecycle failed: ${err.message}")
            }.getOrDefault(false)
        }
        if (!bound) return null

        return try {
            // Brief auto-exposure warm-up so first front-camera frame isn't dark/black
            delay(EXPOSURE_WARMUP_MS)
            if (isExternalCameraBusy) return null
            takeInMemoryPhoto(imageCapture)
        } finally {
            withContext(Dispatchers.Main) {
                runCatching { cameraProvider.unbind(imageCapture) }
            }
        }
    }

    private suspend fun getCameraProvider(appContext: Context): ProcessCameraProvider? =
        suspendCancellableCoroutine { cont ->
            val future = ProcessCameraProvider.getInstance(appContext)
            future.addListener(
                {
                    val provider = runCatching { future.get() }.getOrNull()
                    if (cont.isActive) cont.resume(provider)
                },
                ContextCompat.getMainExecutor(appContext)
            )
        }

    private suspend fun takeInMemoryPhoto(imageCapture: ImageCapture): CapturedFrame? =
        suspendCancellableCoroutine { cont ->
            imageCapture.takePicture(
                captureExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val frame = runCatching {
                            val buffer = image.planes.firstOrNull()?.buffer ?: return@runCatching null
                            val bytes = ByteArray(buffer.remaining())
                            buffer.get(bytes)
                            CapturedFrame(
                                jpegBytes = bytes,
                                rotationDegrees = image.imageInfo.rotationDegrees
                            )
                        }.getOrNull()
                        image.close()
                        if (cont.isActive) cont.resume(frame)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.w(TAG, "takePicture error: ${exception.message}")
                        if (cont.isActive) cont.resume(null)
                    }
                }
            )
        }
}
