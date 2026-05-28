package com.ipn.visionlsm.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import com.ipn.visionlsm.ui.navigation.AppDestinations
import androidx.compose.foundation.BorderStroke

private val ColorAzulLSM = Color(0xFF007AFF)
private val ColorRojoLSM = Color(0xFFFF3B30)

/**
 * Pantalla de Configuración de la aplicación.
 * Permite gestionar las opciones del modelo, consultar documentos legales y borrar datos locales.
 * @author Dilan Cuevas
 */
@Composable
fun SettingsScreen(
    navController: NavHostController,
    nombreUsuario: String = "Usuario"
) {
    val isDarkMode = isSystemInDarkTheme()

    // Paleta dinámica basada en el tema del sistema
    val bgColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF7F7F7)
    val textColor = if (isDarkMode) Color.White else Color.Black
    val subtitleColor = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF6E6E73)
    val backButtonBg = if (isDarkMode) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)
    val backButtonIcon = if (isDarkMode) Color.White else Color.Black

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Encabezado
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier
                        .size(44.dp)
                        .background(backButtonBg, CircleShape)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Regresar", tint = backButtonIcon)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text("Configuración", fontSize = 28.sp, fontWeight = FontWeight.Black, color = textColor)
                    Text("Ajustes de VisionLSM", fontSize = 14.sp, color = subtitleColor)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Tarjeta de Perfil de Usuario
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
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(42.dp))

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(nombreUsuario, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("Perfil local de usuario", fontSize = 13.sp, color = Color.White.copy(alpha = 0.88f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Lista de Opciones
            SettingsItem(
                icon = Icons.Default.SmartToy,
                title = "Modelo de reconocimiento",
                subtitle = "MLP optimizado en TensorFlow Lite"
            )

            SettingsItem(
                icon = Icons.Default.Description,
                title = "Aviso de privacidad",
                subtitle = "Consulta el tratamiento de información",
                onClick = {
                    navController.navigate(AppDestinations.PRIVACY)
                }
            )

            SettingsItem(
                icon = Icons.Default.Gavel,
                title = "Términos de uso",
                subtitle = "Consulta las condiciones generales",
                onClick = {
                    navController.navigate(AppDestinations.TERMS)
                }
            )

            SettingsItem(
                icon = Icons.Default.Delete,
                title = "Limpiar historial",
                subtitle = "Eliminar registros guardados localmente"
            )

            SettingsItem(
                icon = Icons.Default.Info,
                title = "Acerca de VisionLSM",
                subtitle = "Versión prototipo académico"
            )

            Spacer(modifier = Modifier.weight(1f))

            // Acción destructiva: Eliminar Perfil
            OutlinedButton(
                onClick = { },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ColorRojoLSM),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ColorRojoLSM)
            ) {
                Text("Eliminar perfil local", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Componente interactivo para cada fila de opción en la configuración.
 * Modifica dinámicamente sus contenedores y contraste para asegurar legibilidad en Modo Oscuro.
 */
@Composable
private fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit = {}
) {
    val isDarkMode = isSystemInDarkTheme()

    val itemBgColor = if (isDarkMode) Color(0xFF1C1C1E) else Color.White
    val itemTextColor = if (isDarkMode) Color.White else Color.Black
    val itemSubtitleColor = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF6E6E73)
    val iconBoxBg = if (isDarkMode) ColorAzulLSM.copy(alpha = 0.22f) else ColorAzulLSM.copy(alpha = 0.12f)
    val itemElevation = if (isDarkMode) 0.dp else 4.dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .shadow(itemElevation, RoundedCornerShape(22.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        color = itemBgColor
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(iconBoxBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ColorAzulLSM)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = itemTextColor)
                Text(subtitle, fontSize = 13.sp, color = itemSubtitleColor)
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = itemSubtitleColor
            )
        }
    }
}