package com.hiddenvision.ai.cv

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.hiddenvision.ai.core.model.BoundingBoxNorm
import com.hiddenvision.ai.core.model.DetectedObject
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.abs

data class ModelMetadata(
    val name: String,
    val version: String,
    val runtime: String,
    val requiresNetwork: Boolean = false
)

/**
 * Replaceable object detection contract so LiteRT / custom TFLite models
 * can be swapped in cleanly without modifying UI or ViewModels.
 */
interface ObjectDetector {
    val metadata: ModelMetadata
    suspend fun detect(frame: RgbFrame, bitmapHint: Bitmap? = null): List<DetectedObject>
}

/**
 * Deterministic, offline pure-Kotlin region & edge salience detector.
 * Identifies prominent visible foreground objects without fabricating semantic classes
 * when visual evidence is ambiguous.
 */
class CvRegionObjectDetector(
    private val preprocessor: ImagePreprocessor = ImagePreprocessor()
) : ObjectDetector {

    override val metadata = ModelMetadata(
        name = "HV-RegionSalience",
        version = "1.0.0",
        runtime = "Kotlin-CV (CPU, offline)",
        requiresNetwork = false
    )

    override suspend fun detect(frame: RgbFrame, bitmapHint: Bitmap?): List<DetectedObject> {
        val pre = preprocessor.preprocess(frame, maxDimension = 320)
        val edges = pre.edgeMagnitude
        val w = edges.width
        val h = edges.height
        val total = w * h

        val mask = BooleanArray(total) { i -> edges.luma[i] > 58f }
        val minArea = (total * 0.008f).toInt().coerceAtLeast(100)
        val blobs = ConnectedComponents.findBlobs(mask, w, h, minArea)
            .sortedByDescending { it.area }
            .take(6)

        return blobs.mapNotNull { blob ->
            val box = BoundingBoxNorm(
                left = (blob.minX / w.toFloat()).coerceIn(0f, 1f),
                top = (blob.minY / h.toFloat()).coerceIn(0f, 1f),
                right = ((blob.maxX + 1) / w.toFloat()).coerceIn(0f, 1f),
                bottom = ((blob.maxY + 1) / h.toFloat()).coerceIn(0f, 1f)
            )
            if (box.area > 0.88f || box.area < 0.015f) return@mapNotNull null

            val edgeDensity = blob.area.toFloat() / ((blob.width * blob.height).coerceAtLeast(1)).toFloat()
            val confidence = (0.42f + edgeDensity.coerceIn(0f, 0.45f) * 0.9f).coerceIn(0.35f, 0.89f)
            val aspect = blob.aspectRatio
            val coarseLabel = when {
                aspect in 0.82f..1.22f -> "Square / Compact Object"
                aspect > 1.6f -> "Wide Horizontal Object"
                aspect < 0.62f -> "Tall Vertical Object"
                else -> "Visible Foreground Object"
            }

            DetectedObject(
                id = UUID.randomUUID().toString(),
                label = coarseLabel,
                confidence = confidence,
                box = box,
                positionDescription = describePosition(box.centerX, box.centerY),
                isUncertain = confidence < 0.55f,
                source = metadata.name
            )
        }
    }

    companion object {
        fun describePosition(cx: Float, cy: Float): String {
            val horiz = when {
                cx < 0.35f -> "Left"
                cx > 0.65f -> "Right"
                else -> "Center"
            }
            val vert = when {
                cy < 0.35f -> "Top"
                cy > 0.65f -> "Bottom"
                else -> "Middle"
            }
            return "$vert-$horiz"
        }
    }
}

/**
 * On-device ML Kit object detector adapter with graceful fallback to CvRegionObjectDetector.
 */
class ObjectDetectionEngine(
    private val fallbackDetector: ObjectDetector = CvRegionObjectDetector()
) {
    private val mlKitDetector by lazy {
        runCatching {
            val options = ObjectDetectorOptions.Builder()
                .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
                .enableMultipleObjects()
                .enableClassification()
                .build()
            ObjectDetection.getClient(options)
        }.getOrNull()
    }

    fun getActiveModelMetadata(): ModelMetadata {
        return if (mlKitDetector != null) {
            ModelMetadata(
                name = "MLKit-ObjectDetection + HV-RegionSalience",
                version = "17.0.2",
                runtime = "On-Device (CPU/GPU, offline)",
                requiresNetwork = false
            )
        } else {
            fallbackDetector.metadata
        }
    }

    suspend fun detectObjects(frame: RgbFrame, bitmapHint: Bitmap? = null): List<DetectedObject> {
        val mlKit = mlKitDetector
        if (mlKit != null && bitmapHint != null) {
            val mlResults = runMlKit(mlKit, bitmapHint)
            if (mlResults.isNotEmpty()) {
                return mlResults
            }
        }
        return fallbackDetector.detect(frame, bitmapHint)
    }

    private suspend fun runMlKit(
        detector: com.google.mlkit.vision.objects.ObjectDetector,
        bitmap: Bitmap
    ): List<DetectedObject> = suspendCancellableCoroutine { cont ->
        runCatching {
            val image = InputImage.fromBitmap(bitmap, 0)
            detector.process(image)
                .addOnSuccessListener { detected ->
                    val w = bitmap.width.coerceAtLeast(1).toFloat()
                    val h = bitmap.height.coerceAtLeast(1).toFloat()
                    val list = detected.mapNotNull { obj ->
                        val rect = obj.boundingBox
                        val box = BoundingBoxNorm(
                            left = (rect.left / w).coerceIn(0f, 1f),
                            top = (rect.top / h).coerceIn(0f, 1f),
                            right = (rect.right / w).coerceIn(0f, 1f),
                            bottom = (rect.bottom / h).coerceIn(0f, 1f)
                        )
                        val bestLabel = obj.labels.maxByOrNull { it.confidence }
                        val conf = bestLabel?.confidence ?: 0.55f
                        if (conf < 0.35f) return@mapNotNull null
                        val name = bestLabel?.text?.takeIf { it.isNotBlank() } ?: "Detected Object"
                        DetectedObject(
                            id = UUID.randomUUID().toString(),
                            label = name,
                            confidence = conf,
                            box = box,
                            positionDescription = CvRegionObjectDetector.describePosition(box.centerX, box.centerY),
                            isUncertain = conf < 0.58f,
                            source = "MLKit-OnDevice"
                        )
                    }
                    if (cont.isActive) cont.resume(list)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyList())
                }
        }.onFailure {
            if (cont.isActive) cont.resume(emptyList())
        }
    }
}
