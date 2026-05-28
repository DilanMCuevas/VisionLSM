package com.ipn.visionlsm.ml.classifier

import android.content.Context
import android.util.Log
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Data class que representa el resultado final de la inferencia del clasificador.
 * Contiene la etiqueta de la seña predicha y su nivel de confianza.
 */
data class ClassificationResult(
    val label: String,
    val confidence: Float
)

/**
 * Clasificador basado en TensorFlow Lite para interpretar señas de la LSM.
 * Consume un vector de características geométricas de 42 dimensiones y realiza
 * la calsificación continua.
 * @author Dilan Cuevas
 */
class LsmClassifier(
    context: Context,
    modelAssetPath: String = "models/model_lsm_v3.tflite",
    labelsAssetPath: String = "models/labels.txt"
) {

    companion object {
        private const val TAG = "LsmClassifier"
    }

    private var interpreter: Interpreter? = null
    private var labels: List<String> = emptyList()
    private val isClosed = AtomicBoolean(false)

    /**
     * Inicializa el intérprete de TFLite y carga la lista de etiquetas desde Assets.
     * Configura el modelo para ejecución multihilo (4 hilos) y delega hardware a través de
     * la API de Redes Neuronales de Android (NNAPI) para acelerar procesos.
     */
    init {
        try {
            // OPTIMIZACIÓN 1: Configurar hilos y aceleración
            val options = Interpreter.Options().apply {
                setNumThreads(4) // Usa 4 hilos para mejorar la latencia en móvil
                setUseNNAPI(true) // Activa la Neural Networks API si está disponible en Android
            }

            interpreter = Interpreter(
                FileUtil.loadMappedFile(context, modelAssetPath),
                options
            )

            labels = FileUtil.loadLabels(context, labelsAssetPath)

            Log.d(TAG, "Modelo cargado correctamente: $modelAssetPath")
            Log.d(TAG, "Input shape: ${interpreter?.getInputTensor(0)?.shape()?.contentToString()}")
        } catch (e: Exception) {
            Log.e(TAG, "Error inicializando TFLite: ${e.message}")
        }
    }

    /**
     * Ejecuta la inferencia sobre el vector de 42 características espaciales de tipo Float32.
     * Modela la entrada/salida para el intérprete, ejecuta la red neuronal en paralelo y
     * busca de forma lineal la probabilidad más alta (Softmax) para determinar la seña correcta.
     */
    fun classify(features42: FloatArray): ClassificationResult {
        if (isClosed.get()) return ClassificationResult("?", 0f)

        val localInterpreter = interpreter ?: return ClassificationResult("?", 0f)

        // Validación de consistencia con el entrenamiento (42 puntos)
        if (features42.size != 42) {
            Log.e(TAG, "Error: Se recibieron ${features42.size} features, se esperaban 42")
            return ClassificationResult("?", 0f)
        }

        return try {
            // Aseguramos que el input sea Float32 como en  entrenamiento
            val input = Array(1) { FloatArray(42) }
            System.arraycopy(features42, 0, input[0], 0, 42)

            val output = Array(1) { FloatArray(labels.size) }

            // Inferencia
            localInterpreter.run(input, output)

            // OPTIMIZACIÓN 2: Lógica de Softmax para obtener la mejor predicción
            var bestIndex = 0
            var bestScore = -1f

            for (i in output[0].indices) {
                if (output[0][i] > bestScore) {
                    bestScore = output[0][i]
                    bestIndex = i
                }
            }

            val label = if (bestIndex in labels.indices) labels[bestIndex] else "?"

            //  por qué falla una seña
            Log.d(TAG, "Predicción: $label | Confianza: $bestScore")

            ClassificationResult(
                label = label,
                confidence = bestScore
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error en la inferencia TFLite", e)
            ClassificationResult("?", 0f)
        }
    }

    /** Libera de forma segura la memoria del intérprete de TFLite mediante exclusión mutua atómica. */
    fun close() {
        if (isClosed.compareAndSet(false, true)) {
            try {
                interpreter?.close()
                interpreter = null
            } catch (e: Exception) {
                Log.e(TAG, "Error al cerrar el intérprete", e)
            }
        }
    }
}