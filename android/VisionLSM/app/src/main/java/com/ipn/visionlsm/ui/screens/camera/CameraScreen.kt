package com.ipn.visionlsm.ui.screens.camera

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.Size
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.ipn.visionlsm.data.local.AppDatabase
import com.ipn.visionlsm.data.local.entities.HistorialEntity
import com.ipn.visionlsm.ml.classifier.LsmAnalyzer
import com.ipn.visionlsm.ml.classifier.LsmClassifier
import com.ipn.visionlsm.ml.logic.CaptureState
import com.ipn.visionlsm.ml.logic.SignCaptureStateMachine
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import androidx.compose.foundation.clickable

private const val TAG = "CameraScreen"

private val ColorAzulLSM = Color(0xFF007AFF)
private val ColorGrisFondo = Color(0xFF1C1C1E)
private val ColorRojoLSM = Color(0xFFFF3B30)
private val ColorVerdeLSM = Color(0xFF34C759)

/**
 * Módulo Orquestador de la Cámara e Intérprete en tiempo real de VisionLSM.
 * Coordina de manera síncrona el ciclo de vida de CameraX, la inyección del pipeline
 * de visión por computadora y la actualización asíncrona de los hilos de la UI en Compose.
 * @author Dilan Cuevas
 */
@Composable
fun CameraScreen(
    navController: androidx.navigation.NavHostController,
    db: AppDatabase
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current

    // Contextos de Corrutinas y DAOs locales de persistencia Room
    val coroutineScope = rememberCoroutineScope()
    val historialDao = remember { db.historialDao() }
    val usuarioDao = remember { db.usuarioDao() }

    // Detección de dimensiones dinámicas del hardware
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val isTabletLandscape = isTablet && isLandscape

    // Handler enlazado explícitamente al Looper principal de la interfaz de usuario
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    // Estados de memoria del cuadro delimitador de la mano (Bounding Box)
    var handBox by remember { mutableStateOf<RectF?>(null) }
    var mappedHandBox by remember { mutableStateOf<RectF?>(null) }

    // Estados de diagnóstico de rendimiento de inferencia en milisegundos
    var infTime by remember { mutableLongStateOf(0L) }
    var confScore by remember { mutableFloatStateOf(0f) }

    // Estados atómicos de persistencia visual en el Grafo de Compose
    var letraDetectada by rememberSaveable { mutableStateOf("...") }
    var fraseCompleta by rememberSaveable { mutableStateOf("") }
    var statusText by rememberSaveable { mutableStateOf("Haz una seña") }
    var glowActive by rememberSaveable { mutableStateOf(false) }
    var captureProgress by rememberSaveable { mutableFloatStateOf(0f) }
    var captureState by rememberSaveable { mutableStateOf(CaptureState.IDLE.name) }

    /**
     * Persiste asíncronamente el contenido acumulado de la traducción en Room.
     * Consulta el perfil del usuario activo para inyectar la llave foránea correspondiente.
     */
    fun guardarHistorialSiHayTexto() {
        val texto = fraseCompleta.trim()
        if (texto.isBlank()) return

        coroutineScope.launch {
            try {
                val usuario = usuarioDao.obtenerUsuarioActivo()
                if (usuario != null) {
                    historialDao.insertarHistorial(
                        HistorialEntity(
                            usuarioId = usuario.id,
                            textoTraducido = texto
                        )
                    )
                    Log.d(TAG, "Historial guardado: $texto")
                } else {
                    Log.w(TAG, "No se guardó historial: no hay usuario activo")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error guardando historial", e)
            }
        }
    }

    // Flag reactivo de verificación del permiso de la Cámara del sistema
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED
        )
    }

    // Instancia del contenedor de renderizado nativo de CameraX
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Inicialización del clasificador TFLite y la máquina de estados lógicos
    val classifier = remember {
        LsmClassifier(
            context = context,
            modelAssetPath = "models/model_lsm_v3.tflite",
            labelsAssetPath = "models/labels.txt"
        )
    }

    val stateMachine = remember {
        SignCaptureStateMachine(
            minConfidence = 0.60f,
            stableTimeMs = 600L,
            flashDurationMs = 250L
        )
    }

    // CRÍTICO: Executor de un solo hilo para procesar el flujo de frames de análisis en paralelo sin congelar la UI
    val cameraExecutor: ExecutorService = remember {
        Executors.newSingleThreadExecutor()
    }

    /**
     * Instancia de intercepción del ciclo de análisis.
     * Cacha de forma asíncrona la inferencia del LsmAnalyzer y despacha un hilo de mensajería (post)
     * al Main Looper de Android Studio para actualizar de forma segura el árbol de la UI en Compose.
     */
    val analyzer = remember {
        LsmAnalyzer(context, classifier) { letra, confianza, box, tiempo ->
            val uiState = stateMachine.processPrediction(letra, confianza)

            mainHandler.post {
                letraDetectada = uiState.liveLabel
                fraseCompleta = uiState.committedText
                statusText = uiState.message
                glowActive = uiState.glow
                captureProgress = uiState.progress
                captureState = uiState.state.name

                handBox = box
                confScore = confianza
                infTime = tiempo
            }
        }
    }

    // Gestor asíncrono para el disparo del intent de permisos del sistema operativo
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    /**
     * EFECTO CRÍTICO: Orquestador del ciclo de vida de la Cámara de Google (CameraX).
     * Se suscribe al ciclo de vida del LifecycleOwner del fragmento, calcula relaciones de aspecto
     * nativas de 16:9 y vincula síncronamente los Casos de Uso de Previsualización (Preview) e
     * Inyección de Código (ImageAnalysis) de forma atómica.
     */
    DisposableEffect(lifecycleOwner, hasCameraPermission, configuration.orientation) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null

        if (hasCameraPermission) {
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    boundProvider = cameraProvider

                    val rotation = previewView.display?.rotation ?: Surface.ROTATION_0

                    // Configuración del caso de uso de previsualización en pantalla
                    val preview = Preview.Builder()
                        .setTargetAspectRatio(AspectRatio.RATIO_16_9)
                        .setTargetRotation(rotation)
                        .build()
                        .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                    // Configuración estratégica de resolución HD para el pipeline de ML
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(1280, 720))
                        .setTargetRotation(rotation)
                        // Descarta frames intermedios si el hilo está saturado para priorizar la fluidez
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also {
                            it.clearAnalyzer()
                            it.setAnalyzer(cameraExecutor, analyzer)
                        }

                    cameraProvider.unbindAll()

                    // Vinculación atómica al ciclo de vida nativo de la App
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        preview,
                        imageAnalysis
                    )

                    Log.d(TAG, "CameraX OK rotation=$rotation landscape=$isLandscape tablet=$isTablet")

                } catch (e: Exception) {
                    Log.e(TAG, "Error CameraX", e)
                    mainHandler.post { statusText = "No se pudo iniciar cámara" }
                }
            }, ContextCompat.getMainExecutor(context))
        }

        onDispose {
            try {
                boundProvider?.unbindAll()
            } catch (e: Exception) {
                Log.e(TAG, "Error liberando CameraX", e)
            }
        }
    }

    /** EFECTO DE LIMPIEZA: Apaga los ejecutores de subprocesos y libera la memoria RAM asignada a TFLite al salir de la pantalla. */
    DisposableEffect(Unit) {
        onDispose {
            try {
                cameraExecutor.shutdown()
                classifier.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error cerrando recursos", e)
            }
        }
    }

    // Interpolaciones de estados dinámicos para animaciones fluidas del Bounding Box y barras a 60FPS
    val animatedProgress by animateFloatAsState(
        targetValue = captureProgress,
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "captureProgress"
    )

    val animatedLeft by animateFloatAsState(targetValue = mappedHandBox?.left ?: 0f, animationSpec = tween(durationMillis = 90, easing = LinearEasing), label = "boxLeft")
    val animatedTop by animateFloatAsState(targetValue = mappedHandBox?.top ?: 0f, animationSpec = tween(durationMillis = 90, easing = LinearEasing), label = "boxTop")
    val animatedRight by animateFloatAsState(targetValue = mappedHandBox?.right ?: 0f, animationSpec = tween(durationMillis = 90, easing = LinearEasing), label = "boxRight")
    val animatedBottom by animateFloatAsState(targetValue = mappedHandBox?.bottom ?: 0f, animationSpec = tween(durationMillis = 90, easing = LinearEasing), label = "boxBottom")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            // Inyección del contenedor View nativo de Android dentro del grafo declarativo de Jetpack Compose
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Canvas en superposición (Overlay) encargado de dibujar el Bounding Box sobre la mano
            Canvas(modifier = Modifier.fillMaxSize()) {
                handBox?.let { box ->
                    val mapped = mapNormalizedBoxToFillCenter(
                        box = box,
                        viewWidth = size.width,
                        viewHeight = size.height,
                        isLandscape = isLandscape
                    )

                    mappedHandBox = mapped

                    val width = animatedRight - animatedLeft
                    val height = animatedBottom - animatedTop

                    if (width > 0f && height > 0f) {
                        drawRoundRect(
                            color = if (glowActive) ColorVerdeLSM else ColorRojoLSM,
                            topLeft = Offset(animatedLeft, animatedTop),
                            size = androidx.compose.ui.geometry.Size(width, height),
                            cornerRadius = CornerRadius(24.dp.toPx()),
                            style = Stroke(width = 4.dp.toPx())
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Se necesita permiso de cámara", color = Color.White)
            }
        }

        // DESPACHO DE DISEÑOS RESPONSIVOS SEGÚN HARDWARE Y ORIENTACIÓN
        when {
            isTabletLandscape -> {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    HeaderCompacto(navController)
                    Spacer(modifier = Modifier.weight(1f))
                    PanelResultados(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                        isLandscape = true, isTabletLandscape = true,
                        letra = letraDetectada, frase = fraseCompleta, status = statusText, progreso = animatedProgress, captureState = captureState,
                        onClear = {
                            val uiState = stateMachine.clearText()
                            fraseCompleta = uiState.committedText
                            letraDetectada = uiState.liveLabel
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        },
                        onSpace = {
                            guardarHistorialSiHayTexto()
                            val uiState = stateMachine.addSpace()
                            fraseCompleta = uiState.committedText
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        },
                        onBack = {
                            val uiState = stateMachine.deleteLast()
                            fraseCompleta = uiState.committedText
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        }
                    )
                }
            }

            isLandscape -> {
                Row(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        HeaderCompacto(navController)
                    }
                    PanelResultados(
                        modifier = Modifier.width(360.dp).fillMaxHeight().padding(16.dp),
                        isLandscape = true, isTabletLandscape = false,
                        letra = letraDetectada, frase = fraseCompleta, status = statusText, progreso = animatedProgress, captureState = captureState,
                        onClear = {
                            val uiState = stateMachine.clearText()
                            fraseCompleta = uiState.committedText
                            letraDetectada = uiState.liveLabel
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        },
                        onSpace = {
                            guardarHistorialSiHayTexto()
                            val uiState = stateMachine.addSpace()
                            fraseCompleta = uiState.committedText
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        },
                        onBack = {
                            val uiState = stateMachine.deleteLast()
                            fraseCompleta = uiState.committedText
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        }
                    )
                }
            }

            else -> {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    HeaderCompacto(navController)
                    Spacer(modifier = Modifier.weight(1f))
                    PanelResultados(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        isLandscape = false, isTabletLandscape = false,
                        letra = letraDetectada, frase = fraseCompleta, status = statusText, progreso = animatedProgress, captureState = captureState,
                        onClear = {
                            val uiState = stateMachine.clearText()
                            fraseCompleta = uiState.committedText
                            letraDetectada = uiState.liveLabel
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        },
                        onSpace = {
                            guardarHistorialSiHayTexto()
                            val uiState = stateMachine.addSpace()
                            fraseCompleta = uiState.committedText
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        },
                        onBack = {
                            val uiState = stateMachine.deleteLast()
                            fraseCompleta = uiState.committedText
                            statusText = uiState.message
                            captureProgress = uiState.progress
                            captureState = uiState.state.name
                            glowActive = false
                        }
                    )
                }
            }
        }

        // Widget flotante superior con métricas duras de telemetría de IA
        Surface(
            modifier = Modifier
                .align(if (isLandscape) Alignment.TopStart else Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = if (isLandscape) 80.dp else 16.dp, start = 16.dp, end = 16.dp),
            color = Color.Black.copy(alpha = 0.7f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("DEBUG MODE", color = ColorAzulLSM, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text("Infer: ${infTime}ms", color = Color.White, fontSize = 11.sp)
                Text("Conf: ${(confScore * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                Text("Label: $letraDetectada", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Botón de guardado persistente Room
        if (fraseCompleta.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = if (isTabletLandscape) 28.dp else 20.dp, bottom = if (isTabletLandscape) 190.dp else 145.dp)
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(50))
                    .clickable { guardarHistorialSiHayTexto() },
                shape = RoundedCornerShape(50),
                color = ColorVerdeLSM
            ) {
                Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "GUARDAR", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, letterSpacing = 0.8.sp)
                }
            }
        }
    }
}

/**
 * Mapeador e Interpolar de coordenadas normalizadas (0.0 a 1.0) provenientes del modelo de ML
 * hacia los pixeles reales absolutos de la pantalla física del dispositivo.
 * Aplica lógica de escalamiento tipo "Aspect Ratio Crop" (Fill Center) y corrección de offsets simétricos.
 */
private fun mapNormalizedBoxToFillCenter(
    box: RectF,
    viewWidth: Float,
    viewHeight: Float,
    isLandscape: Boolean
): RectF {
    val sourceAspect = if (isLandscape) 16f / 9f else 9f / 16f
    val viewAspect = viewWidth / viewHeight

    val drawnWidth: Float
    val drawnHeight: Float
    val offsetX: Float
    val offsetY: Float

    // Ecuaciones de compensación geométrica para pantallas que rompen el aspecto 16:9 de la cámara
    if (viewAspect > sourceAspect) {
        drawnWidth = viewWidth
        drawnHeight = viewWidth / sourceAspect
        offsetX = 0f
        offsetY = (viewHeight - drawnHeight) / 2f
    } else {
        drawnHeight = viewHeight
        drawnWidth = viewHeight * sourceAspect
        offsetX = (viewWidth - drawnWidth) / 2f
        offsetY = 0f
    }

    val rawLeft = offsetX + box.left * drawnWidth
    val rawTop = offsetY + box.top * drawnHeight
    val rawRight = offsetX + box.right * drawnWidth
    val rawBottom = offsetY + box.bottom * drawnHeight

    if (isLandscape) {
        return RectF(rawLeft, rawTop, rawRight, rawBottom)
    }

    // Ajustes ergonómicos complementarios para corregir la distorsión anamórfica en modo vertical
    val rawWidth = rawRight - rawLeft
    val rawHeight = rawBottom - rawTop

    val adjustedWidth = rawWidth * 1.18f
    val adjustedHeight = rawHeight * 0.82f

    val centerX = rawLeft + rawWidth / 2f
    val centerY = rawTop + rawHeight / 2f

    return RectF(
        centerX - adjustedWidth / 2f,
        centerY - adjustedHeight / 2f,
        centerX + adjustedWidth / 2f,
        centerY + adjustedHeight / 2f
    )
}

/** Barra de navegación superior minimalista transparente. */
@Composable
fun HeaderCompacto(navController: androidx.navigation.NavHostController) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.size(40.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
        ) {
            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
        }
        Text(text = "VISIÓN LSM", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        Spacer(modifier = Modifier.width(40.dp))
    }
}

/**
 * Panel Inferior de Consolidación de Resultados.
 * Traduce de forma declarativa e interactiva las variaciones de la máquina de estados
 * mapeando barras de progreso, burbujas de texto reactivas y botones de control del buffer léxico.
 */
@Composable
fun PanelResultados(
    modifier: Modifier,
    isLandscape: Boolean,
    isTabletLandscape: Boolean,
    letra: String,
    frase: String,
    status: String,
    progreso: Float,
    captureState: String,
    onClear: () -> Unit,
    onSpace: () -> Unit,
    onBack: () -> Unit
) {
    Surface(
        modifier = modifier.shadow(
            elevation = if (isTabletLandscape) 20.dp else 12.dp,
            shape = RoundedCornerShape(if (isTabletLandscape) 32.dp else 28.dp),
            ambientColor = if (isTabletLandscape) ColorAzulLSM.copy(alpha = 0.22f) else Color.Transparent,
            spotColor = if (isTabletLandscape) ColorAzulLSM.copy(alpha = 0.22f) else Color.Transparent
        ),
        shape = RoundedCornerShape(if (isTabletLandscape) 32.dp else 28.dp),
        color = Color.White,
        shadowElevation = if (isTabletLandscape) 15.dp else 0.dp
    ) {
        if (isTabletLandscape) {
            // RENDERIZADO EXCLUSIVO PARA TABLETS EN HORIZONTAL (Estructura optimizada de 2 columnas)
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(0.25f)) {
                        Text(text = "VISIÓN LSM", color = ColorAzulLSM, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(text = letra, fontSize = 60.sp, fontWeight = FontWeight.Black, color = ColorAzulLSM)
                        Text(text = status, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(modifier = Modifier.weight(0.75f).padding(start = 20.dp), verticalArrangement = Arrangement.Center) {
                        Text(text = if (frase.isBlank()) "Esperando..." else frase, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(progress = { progreso }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = ColorAzulLSM, trackColor = Color(0xFFE5E5EA))
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = Color(0xFFEEEEEE), modifier = Modifier.padding(bottom = 15.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClear, modifier = Modifier.size(56.dp).background(ColorGrisFondo, CircleShape)) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Borrar todo", tint = Color.White)
                    }
                    Button(onClick = onSpace, colors = ButtonDefaults.buttonColors(containerColor = ColorAzulLSM), shape = RoundedCornerShape(20.dp), elevation = ButtonDefaults.buttonElevation(defaultElevation = 5.dp), modifier = Modifier.height(56.dp).width(180.dp)) {
                        Text(text = "ESPACIO", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = 1.sp)
                    }
                    IconButton(onClick = onBack, modifier = Modifier.size(56.dp).background(Color.White, CircleShape).border(1.dp, Color(0xFFEEEEEE), CircleShape)) {
                        Icon(imageVector = Icons.Default.Backspace, contentDescription = "Borrar última", tint = Color.Black)
                    }
                }
            }
        } else {
            // RENDERIZADO ESTÁNDAR COMPACTO (Celulares en Vertical u Horizontal ordinario)
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (isLandscape) {
                    Text(text = letra, fontSize = 64.sp, fontWeight = FontWeight.Black, color = ColorAzulLSM)
                    Text(text = status, fontSize = 10.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = if (frase.isBlank()) "..." else frase, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 2, color = Color.Black, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { progreso }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = ColorAzulLSM, trackColor = Color(0xFFE5E5EA))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(0.3f)) {
                            Text(text = letra, fontSize = 52.sp, fontWeight = FontWeight.Black, color = ColorAzulLSM)
                            Text(text = status, fontSize = 10.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(modifier = Modifier.weight(0.7f).padding(start = 12.dp)) {
                            Text(text = if (frase.isBlank()) "Esperando..." else frase, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(progress = { progreso }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = ColorAzulLSM, trackColor = Color(0xFFE5E5EA))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(onClick = onClear, modifier = Modifier.size(48.dp).background(ColorGrisFondo, CircleShape)) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Borrar todo", tint = Color.White)
                    }
                    Button(onClick = onSpace, modifier = Modifier.weight(1f).height(48.dp), colors = ButtonDefaults.buttonColors(containerColor = ColorAzulLSM), shape = RoundedCornerShape(16.dp)) {
                        Text(text = "ESPACIO", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).border(1.dp, Color(0xFFEEEEEE), CircleShape)) {
                        Icon(imageVector = Icons.Default.Backspace, contentDescription = "Borrar última letra", tint = Color.Black)
                    }
                }
            }
        }
    }
}