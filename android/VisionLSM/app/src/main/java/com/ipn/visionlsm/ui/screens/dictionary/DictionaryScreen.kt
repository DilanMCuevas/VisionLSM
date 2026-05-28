package com.ipn.visionlsm.ui.screens.dictionary

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ipn.visionlsm.R

private val ColorAzulLSM = Color(0xFF007AFF)

/**
 * Pantalla del Diccionario de la aplicación.
 * Despliega la lámina de referencia visual del abecedario de la Lengua de Señas Mexicana (LSM)
 * e implementa soporte interactivo para gestos multitáctiles con adaptación dinámica a Modo Oscuro
 * y un sistema inteligente de scroll bloqueable para orientaciones horizontales (Landscape).
 * @author Dilan Cuevas
 */
@Composable
fun DictionaryScreen(
    navController: NavHostController
) {
    val isDarkMode = isSystemInDarkTheme()

    // Paleta de colores dinámica según el tema del sistema
    val bgColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF7F7F7)
    val cardColor = if (isDarkMode) Color(0xFF1C1C1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color.Black
    val subtitleColor = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF6E6E73)
    val backButtonBg = if (isDarkMode) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)
    val backButtonIcon = if (isDarkMode) Color.White else Color.Black
    val borderColor = if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFFE5E5EA)
    val cardElevation = if (isDarkMode) 0.dp else 8.dp

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // Control de scroll de la pantalla general
    val scrollState = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                /* * OPTIMIZACIÓN DE SCROLL: Bloquea el scroll general de la pantalla mediante
                 * su propiedad 'enabled' únicamente si el usuario está haciendo zoom en el abecedario,
                 * evitando conflictos de intercepción de gestos táctiles.
                 */
                .verticalScroll(scrollState, enabled = scale == 1f)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {

            // Encabezado
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier
                        .size(44.dp)
                        .background(backButtonBg, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Regresar",
                        tint = backButtonIcon
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = "Diccionario",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = textColor
                    )

                    Text(
                        text = "Lengua de Señas Mexicana",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Tarjeta Informativa Principal
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (isDarkMode) 0.dp else 10.dp, RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                color = ColorAzulLSM
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = "Diccionario",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "Abecedario LSM",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )

                        Text(
                            text = "Referencia visual de las señas utilizadas por el prototipo",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Haz zoom con dos dedos y arrastra la imagen para consultar mejor cada seña.",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = subtitleColor
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Contenedor de la lámina adaptativa optimizado para evitar cortes en landscape
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .shadow(cardElevation, RoundedCornerShape(26.dp)),
                shape = RoundedCornerShape(26.dp),
                color = cardColor
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .border(
                            width = 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(cardColor)
                        .pointerInput(Unit) {
                            // El doble toque siempre está activo para poder entrar y salir del zoom
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.2f
                                    }
                                }
                            )
                        }
                        .pointerInput(scale) {
                            // Si la escala es 1f, este pointerInput se reinicia y NO intercepta nada
                            // dejando que el scroll vertical de la pantalla funcione libremente desde adentro.
                            if (scale > 1f) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                                    scale = newScale

                                    offset = if (newScale > 1f) {
                                        offset + pan
                                    } else {
                                        Offset.Zero
                                    }
                                }
                            }
                        }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.abecedario_lsm),
                        contentDescription = "Abecedario de Lengua de Señas Mexicana",
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            ),
                        // Fit calcula la proporción exacta en base al alto sin recortar el final
                        contentScale = ContentScale.Fit
                    )
                }
            }

            // Espaciador final para dar holgura estética al scroll
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}