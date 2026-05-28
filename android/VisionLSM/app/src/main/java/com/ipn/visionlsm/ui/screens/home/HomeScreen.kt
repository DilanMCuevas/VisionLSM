package com.ipn.visionlsm.ui.screens.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipn.visionlsm.ui.navigation.AppDestinations

/**
 * Pantalla principal (Dashboard) de la aplicación.
 * Provee accesos directos al módulo de la cámara (intérprete) y las herramientas de apoyo.
 * Soporta renderizado adaptativo basado en el tema del sistema (Dark / Light Mode) e incluye
 * soporte de scroll vertical dinámico para visualización correcta en orientación horizontal (Landscape).
 * @author Dilan Cuevas
 */
@Composable
fun HomeScreen(
    nombreUsuario: String,
    navController: androidx.navigation.NavHostController
) {
    val isDarkMode = isSystemInDarkTheme()

    val azulPrimario = Color(0xFF007AFF)
    val bgColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF5F5F5)
    val textColor = if (isDarkMode) Color.White else Color.Black
    val subtitleColor = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF555555)
    val profileBoxBg = if (isDarkMode) Color.White.copy(alpha = 0.08f) else azulPrimario.copy(alpha = 0.1f)

    // Estado para controlar y permitir el scroll vertical de la pantalla
    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                // Se agrega soporte de scroll vertical para evitar desbordamiento en modo horizontal
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Header: Saludo de usuario y perfil
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Hola de nuevo,", color = subtitleColor, fontSize = 16.sp)
                    Text(nombreUsuario, color = textColor, fontSize = 32.sp, fontWeight = FontWeight.Black)
                }
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(profileBoxBg, CircleShape)
                        .clickable {
                            navController.navigate(AppDestinations.SETTINGS)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        null,
                        tint = azulPrimario,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Tarjeta Principal: Acceso al Intérprete LSM
            Surface(
                modifier = Modifier.fillMaxWidth().height(210.dp).clickable { navController.navigate(AppDestinations.CAMERA) },
                shape = RoundedCornerShape(28.dp),
                color = azulPrimario,
                shadowElevation = if (isDarkMode) 0.dp else 6.dp
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.Bottom) {
                    Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("Iniciar Intérprete", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Traducción de señas continuas", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            Text("Herramientas de apoyo", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))

            // Fila de herramientas secundarias
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SecondaryCard(
                    title = "Diccionario",
                    icon = Icons.Default.MenuBook,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        navController.navigate(AppDestinations.DICTIONARY)
                    }
                )
                SecondaryCard(
                    title = "Historial",
                    icon = Icons.Default.History,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        navController.navigate(AppDestinations.HISTORY)
                    }
                )
            }

            // Colchón de espacio inferior para que el scroll respire correctamente en horizontal
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

/**
 * Componente modular para tarjetas de navegación secundaria del Dashboard.
 * Aplica el azul sólido de la marca en modo oscuro con elementos en blanco
 * para homologar el peso visual con la tarjeta principal del intérprete.
 */
@Composable
fun SecondaryCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val isDarkMode = isSystemInDarkTheme()
    val azulPrimario = Color(0xFF007AFF)

    val cardBgColor = if (isDarkMode) azulPrimario else Color.White
    val contentColor = if (isDarkMode) Color.White else azulPrimario
    val cardTextColor = if (isDarkMode) Color.White else Color.Black
    val cardElevation = if (isDarkMode) 0.dp else 4.dp

    Surface(
        modifier = modifier
            .height(120.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        color = cardBgColor,
        shadowElevation = cardElevation
    ) {
        Column(
            Modifier.fillMaxSize(),
            Arrangement.Center,
            Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = contentColor, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, color = cardTextColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}