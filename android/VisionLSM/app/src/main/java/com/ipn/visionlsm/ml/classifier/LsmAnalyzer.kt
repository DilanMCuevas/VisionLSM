package com.ipn.visionlsm.ml.classifier

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Analizador de imágenes en tiempo real para el reconocimiento de Lengua de Señas Mexicana (LSM).
 * Conecta el flujo de CameraX con MediaPipe Hand Landmarker y el clasificador personalizado de señas.
 * @author Dilan Cuevas
 */
class LsmAnalyzer(
    context: Context,
    private val classifier: LsmClassifier,
    private val onResult: (String, Float, RectF?, Long) -> Unit
) : ImageAnalysis.Analyzer {

    /** Bandera atómica para asegurar el cierre seguro del detector entre hilos. */
    private val isClosed = AtomicBoolean(false)

    /** Instancia del modelo MediaPipe para detectar y extraer los puntos clave de la mano. */
    private val handLandmarker: HandLandmarker? = try {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("models/hand_landmarker.task")
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.VIDEO)
            .setNumHands(1)
            .setMinHandDetectionConfidence(0.5f)
            .build()

        HandLandmarker.createFromOptions(context, options)
    } catch (e: Exception) {
        null
    }

    /**
     * Procesa cada frame de la cámara, rota/espejea el bitmap, extrae landmarks de MediaPipe
     * y clasifica la seña correspondiente midiendo el tiempo de ejecución.
     * Garantiza la liberación manual de memoria de los bitmaps para prevenir Memory Leaks.
     */
    @ExperimentalGetImage
    override fun analyze(image: ImageProxy) {
        if (isClosed.get() || handLandmarker == null) {
            image.close()
            return
        }

        var bitmap: Bitmap? = null
        var processedBitmap: Bitmap? = null

        try {
            bitmap = image.toBitmap()

            val matrix = Matrix().apply {
                postRotate(image.imageInfo.rotationDegrees.toFloat())
                postScale(-1f, 1f)
            }

            processedBitmap = Bitmap.createBitmap(
                bitmap,
                0,
                0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )

            val mpImage: MPImage = BitmapImageBuilder(processedBitmap).build()

            val result: HandLandmarkerResult = handLandmarker.detectForVideo(
                mpImage,
                image.imageInfo.timestamp / 1_000_000L
            )

            if (result.landmarks().isEmpty()) {
                onResult("...", 0f, null, 0L)
                return
            }

            val hand = result.landmarks()[0]
            val box = calculateBoundingBox(hand)
            val features = extractFeatures(hand)

            val inferenceStart = System.currentTimeMillis()
            val cls = classifier.classify(features)
            val inferenceTime = System.currentTimeMillis() - inferenceStart

            onResult(cls.label, cls.confidence, box, inferenceTime)

        } finally {
            bitmap?.recycle()
            processedBitmap?.recycle()
            image.close()
        }
    }

    /**
     * Calcula el cuadro delimitador (Bounding Box) de la mano en coordenadas normalizadas (0.0 a 1.0).
     * Encuentra los extremos del objeto detectado y aplica un margen de holgura (offset de 0.05)
     * para asegurar que la caja cubra adecuadamente la mano en la interfaz gráfica.
     */
    private fun calculateBoundingBox(landmarks: List<NormalizedLandmark>): RectF {
        var minX = 1f
        var minY = 1f
        var maxX = 0f
        var maxY = 0f

        for (l in landmarks) {
            minX = minOf(minX, l.x())
            minY = minOf(minY, l.y())
            maxX = maxOf(maxX, l.x())
            maxY = maxOf(maxY, l.y())
        }

        return RectF(
            minX - 0.05f,
            minY - 0.05f,
            maxX + 0.05f,
            maxY + 0.05f
        )
    }

    /**
     * Extrae las coordenadas (X, Y) de los 21 puntos clave y las escala respecto al ancho (w) y alto (h) de la mano.
     * Convierte los datos espaciales en un vector plano de 42 características (features) de tipo Float,
     * haciendo que la entrada del clasificador sea invariante al tamaño o distancia de la mano frente a la cámara.
     */
    private fun extractFeatures(handLandmarks: List<NormalizedLandmark>): FloatArray {
        val xList = FloatArray(21)
        val yList = FloatArray(21)

        var minX = 1f
        var minY = 1f

        for (i in 0 until 21) {
            xList[i] = handLandmarks[i].x()
            yList[i] = handLandmarks[i].y()

            if (xList[i] < minX) minX = xList[i]
            if (yList[i] < minY) minY = yList[i]
        }

        val w = xList.maxOrNull()!! - minX
        val h = yList.maxOrNull()!! - minY

        val f = FloatArray(42)

        for (i in 0 until 21) {
            f[i * 2] = (xList[i] - minX) / (if (w == 0f) 0.0001f else w)
            f[i * 2 + 1] = (yList[i] - minY) / (if (h == 0f) 0.0001f else h)
        }

        return f
    }

    /** Libera los recursos del modelo HandLandmarker de manera segura. */
    fun close() {
        if (isClosed.compareAndSet(false, true)) {
            handLandmarker?.close()
        }
    }
}