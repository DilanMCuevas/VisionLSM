package com.ipn.visionlsm.ml.logic

import java.util.LinkedList
import java.util.Queue

/**
 * Estados del ciclo de vida de captura para la máquina de estados.
 */
enum class CaptureState {
    IDLE,               // Estado de reposo: Esperando una seña dominante válida.
    DETECTING,          // Estado de evaluación: Seña en análisis acumulando tiempo de estabilidad.
    CONFIRMED_FLASH,    // Estado de confirmación: Disparo de evento visual por captura exitosa.
    WAITING_RELEASE     // Estado de bloqueo preventivo: Exige limpiar o cambiar de seña antes de redisparar.
}

/**
 * Data class inmutable que encapsula el estado atómico de la UI para Jetpack Compose.
 */
data class CaptureUiState(
    val state: CaptureState = CaptureState.IDLE,
    val liveLabel: String = "...",
    val committedText: String = "",
    val progress: Float = 0f,
    val glow: Boolean = false,
    val message: String = "Haz una seña"
)

/**
 * Máquina de Estados Determinista (FSM) para la consolidación de Señas de la LSM.
 * Implementa una ventana de votación móvil (filtro de mayoría simple) y un temporizador
 * de estabilidad para mitigar el ruido de inferencia de TFLite y las transiciones espurias de la mano.
 * @author Dilan Cuevas
 */
class SignCaptureStateMachine(
    private val minConfidence: Float = 0.45f,    // Umbral mínimo de certeza matemática para validar un frame.
    private val stableTimeMs: Long = 200L,       // Ventana temporal de histéresis (0.2s) para consolidar una predicción.
    private val flashDurationMs: Long = 150L,    // Tiempo de persistencia en milisegundos del feedback visual.
    private val windowSize: Int = 5              // Tamaño del buffer dinámico de frames (Muestreo móvil).
) {
    private var currentState = CaptureState.IDLE
    private var candidateStartMs: Long = 0L
    private var confirmedText: String = ""
    private var lastConfirmedLabel: String? = null
    private var flashStartMs: Long = 0L

    /**
     * Buffer de memoria circular que almacena las últimas [windowSize] predicciones.
     * Funciona como filtro pasa-bajas para promediar las clasificaciones del modelo.
     */
    private val predictionWindow: Queue<String> = LinkedList()

    /** Restablece por completo todos los registros e hilos internos a los valores de fábrica. */
    fun resetAll(): CaptureUiState {
        currentState = CaptureState.IDLE
        predictionWindow.clear()
        candidateStartMs = 0L
        confirmedText = ""
        lastConfirmedLabel = null
        flashStartMs = 0L
        return buildUiState()
    }

    /** Limpia exclusivamente la cadena de texto traducida en la UI sin reiniciar la máquina. */
    fun clearText(): CaptureUiState {
        confirmedText = ""
        return buildUiState()
    }

    /** Inserta un espacio explícito en el texto acumulado y transiciona a bloqueo preventivo. */
    fun addSpace(): CaptureUiState {
        confirmedText += " "
        currentState = CaptureState.WAITING_RELEASE
        return buildUiState(message = "Espacio")
    }

    /** Elimina el último caracter consolidado (Comportamiento de tecla de retroceso). */
    fun deleteLast(): CaptureUiState {
        if (confirmedText.isNotEmpty()) {
            confirmedText = confirmedText.dropLast(1)
        }
        return buildUiState()
    }

    /**
     * Orquestador principal de transiciones de estado.
     * Evalúa el frame de inferencia actual, actualiza la ventana móvil y despacha el nuevo estado de UI.
     * * @param label Letra o seña clasificada por la red neuronal de TFLite.
     * @param confidence Nivel de probabilidad del clasificador (0.0 a 1.0).
     * @param nowMs Marca de tiempo del sistema para sincronizar retardos físicos no bloqueantes.
     */
    fun processPrediction(
        label: String,
        confidence: Float,
        nowMs: Long = System.currentTimeMillis()
    ): CaptureUiState {

        // CRÍTICO: Filtrado estricto de anomalías de inferencia y ruido base
        val isPointValid = label != "..." && label != "ERR" && label != "?" && confidence >= minConfidence

        // Inserción de la muestra en el buffer dinámico de votación lineal
        predictionWindow.add(if (isPointValid) label else "?")

        // Mantenimiento de la ventana deslizante: Remueve el frame más antiguo por FIFO (First-In, First-Out)
        if (predictionWindow.size > windowSize) {
            predictionWindow.poll()
        }

        // Ejecución del algoritmo estadístico de mayoría simple sobre la ventana móvil
        val winningLabel = getWinnerFromWindow()

        // Evaluación de la lógica de transiciones de la FSM (Finite State Machine)
        when (currentState) {
            CaptureState.IDLE -> {
                // Permanecer en reposo si no existe una seña dominante definida por la votación
                if (winningLabel == null || winningLabel == "?") {
                    return buildUiState(state = CaptureState.IDLE, liveLabel = "...", progress = 0f)
                }

                // Transición: Inicialización de temporizador al detectar un nuevo patrón estable
                candidateStartMs = nowMs
                currentState = CaptureState.DETECTING
                return buildUiState(state = CaptureState.DETECTING, liveLabel = winningLabel)
            }

            CaptureState.DETECTING -> {
                // Abortar si la seña pierde dominancia o se vuelve ruidosa dentro del buffer móvil
                if (winningLabel == null || winningLabel == "?") {
                    currentState = CaptureState.IDLE
                    predictionWindow.clear()
                    return buildUiState(state = CaptureState.IDLE, progress = 0f)
                }

                // Cálculo lineal del porcentaje de progreso temporal hacia la confirmación
                val elapsed = nowMs - candidateStartMs
                val progress = (elapsed.toFloat() / stableTimeMs).coerceIn(0f, 1f)

                // Transición por Éxito: Se cumplió satisfactoriamente la ventana de estabilidad (0.2s)
                if (elapsed >= stableTimeMs) {
                    confirmedText += winningLabel
                    lastConfirmedLabel = winningLabel
                    currentState = CaptureState.CONFIRMED_FLASH
                    flashStartMs = nowMs
                    predictionWindow.clear() // Vacía el buffer para evitar sobremuestreo inmediato
                    return buildUiState(state = CaptureState.CONFIRMED_FLASH, liveLabel = winningLabel, progress = 1f, glow = true)
                }

                return buildUiState(state = CaptureState.DETECTING, liveLabel = winningLabel, progress = progress)
            }

            CaptureState.CONFIRMED_FLASH -> {
                // Control del feedback visual: Mantiene activo el destello por el tiempo configurado
                if (nowMs - flashStartMs >= flashDurationMs) {
                    currentState = CaptureState.WAITING_RELEASE
                }
                return buildUiState(state = CaptureState.CONFIRMED_FLASH, liveLabel = lastConfirmedLabel ?: "...", progress = 1f, glow = true)
            }

            CaptureState.WAITING_RELEASE -> {
                /*
                 * ANTI-REPETICIÓN: Mecanismo de Debounce por Software.
                 * Bloquea la inserción duplicada de la misma letra en bucle infinito.
                 * Solo libera la máquina hacia IDLE cuando la mano rompe la postura o cambia de seña.
                 */
                if (winningLabel == null || winningLabel == "?" || winningLabel != lastConfirmedLabel) {
                    currentState = CaptureState.IDLE
                    return buildUiState(state = CaptureState.IDLE, liveLabel = winningLabel ?: "...")
                }
                return buildUiState(state = CaptureState.WAITING_RELEASE, liveLabel = winningLabel, progress = 0f)
            }
        }
    }

    /**
     * Algoritmo estadístico de Moda y Mayoría Simple.
     * Agrupa los elementos contenidos en la cola, calcula las frecuencias lineales
     * de cada etiqueta y extrae el ganador absoluto de la ventana deslizante.
     */
    private fun getWinnerFromWindow(): String? {
        if (predictionWindow.isEmpty()) return null

        // Mapeo asociativo: Clave (Etiqueta) -> Valor (Lista de ocurrencias coincidentes)
        val counts = predictionWindow.groupBy { it }
        val winner = counts.maxByOrNull { it.value.size }

        // Retorna el ganador de la moda estadística sin exigir cuotas restrictivas
        return winner?.key
    }

    /**
     * Factoría encargada de empaquetar y construir el estado inmutable [CaptureUiState]
     * mapeando el estado de la lógica hacia cadenas semánticas claras para el usuario final.
     */
    private fun buildUiState(
        state: CaptureState = currentState,
        liveLabel: String = "...",
        progress: Float = 0f,
        glow: Boolean = false,
        message: String = ""
    ): CaptureUiState {
        val statusMessage = when (state) {
            CaptureState.IDLE -> "Haz una seña"
            CaptureState.DETECTING -> "Mantén la seña"
            CaptureState.CONFIRMED_FLASH -> "¡Capturado!"
            CaptureState.WAITING_RELEASE -> "Suelta para continuar"
        }

        return CaptureUiState(
            state = state,
            liveLabel = if (liveLabel == "?") "..." else liveLabel,
            committedText = confirmedText,
            progress = progress,
            glow = glow,
            message = statusMessage
        )
    }
}