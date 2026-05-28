package com.ipn.visionlsm.ui.screens.splash

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipn.visionlsm.R
import com.ipn.visionlsm.ui.viewmodel.SplashViewModel
import kotlinx.coroutines.delay

private val ColorAzulLSM = Color(0xFF007AFF)
private val ColorFondoClaro = Color(0xFFF5F5F5)
private val ColorFondoOscuro = Color(0xFF121212)

/**
 * Pantalla de presentación (Splash Screen) con animaciones de escala y rotación infinita.
 * Detecta dinámicamente la orientación del dispositivo (Celular, Landscape o Tablet) 
 * para reestructurar la interfaz de forma adaptativa y evitar desbordamientos visuales.
 * @author Dilan Cuevas
 */
@Composable
fun SplashScreen(
    viewModel: SplashViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val isDarkMode = isSystemInDarkTheme()
    val configuration = LocalConfiguration.current

    // Bandera para determinar si el dispositivo se encuentra en orientación horizontal
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val backgroundColor = if (isDarkMode) ColorFondoOscuro else ColorFondoClaro
    val textColor = if (isDarkMode) Color.White else Color.Black
    val secondaryTextColor = textColor.copy(alpha = 0.65f)

    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.85f) }

    val infiniteTransition = rememberInfiniteTransition(label = "loader_rotation")
    val rotation = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    LaunchedEffect(Unit) {
        alpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900)
        )

        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 900,
                easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
            )
        )

        val usuarioExiste = viewModel.existeUsuario()
        delay(1800)

        if (usuarioExiste) {
            onNavigateToHome()
        } else {
            onNavigateToLogin()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLandscape) {
                // DISEÑO ADAPTATIVO HORIZONTAL (Evita que el contenido colapse y se salga)
                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.visionlsm_logo1),
                        contentDescription = "Logo VisionLSM",
                        modifier = Modifier
                            .size(140.dp) // Reducción de escala controlada para landscape
                            .scale(scale.value)
                            .alpha(alpha.value),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(modifier = Modifier.width(24.dp))

                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "VISIÓN LSM",
                            fontSize = 28.sp,
                            letterSpacing = 3.sp,
                            fontWeight = FontWeight.Black,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Intérprete de Lengua de Señas Mexicana",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = secondaryTextColor
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
            } else {
                // DISEÑO ESTÁNDAR VERTICAL (Celulares en vertical y Tablets de cualquier tamaño)
                Spacer(modifier = Modifier.weight(0.9f))

                Image(
                    painter = painterResource(id = R.drawable.visionlsm_logo1),
                    contentDescription = "Logo VisionLSM",
                    modifier = Modifier
                        .size(320.dp)
                        .scale(scale.value)
                        .alpha(alpha.value),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "VISIÓN LSM",
                    fontSize = 36.sp,
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.Black,
                    color = textColor,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Intérprete de Lengua de Señas Mexicana",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondaryTextColor,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.weight(0.7f))
            }

            // Sección inferior del Cargador (Común e invariable en ambas orientaciones)
            CircularProgressIndicator(
                modifier = Modifier
                    .size(28.dp)
                    .rotate(rotation.value),
                color = ColorAzulLSM,
                strokeWidth = 3.dp,
                trackColor = ColorAzulLSM.copy(alpha = 0.15f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Cargando",
                fontSize = 12.sp,
                color = secondaryTextColor,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(if (isLandscape) 24.dp else 52.dp))
        }
    }
}