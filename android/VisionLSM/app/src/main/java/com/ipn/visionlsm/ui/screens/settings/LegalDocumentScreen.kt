package com.ipn.visionlsm.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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

private val ColorAzulLSM = Color(0xFF007AFF)

/**
 * Modelo de datos que representa una sección o cláusula dentro de un documento legal.
 * @property title Título o encabezado de la cláusula.
 * @property body Contenido textual detallado de la sección.
 */
data class LegalSection(
    val title: String,
    val body: String
)

/**
 * Pantalla genérica para la visualización de documentos legales (Aviso de Privacidad / Términos de Uso).
 * Renderiza dinámicamente una lista de [LegalSection] con soporte nativo para Modo Oscuro.
 * @author Dilan Cuevas
 */
@Composable
fun LegalDocumentScreen(
    navController: NavHostController,
    title: String,
    subtitle: String,
    sections: List<LegalSection>
) {
    val isDarkMode = isSystemInDarkTheme()

    // Configuración dinámica de colores según el tema activo del dispositivo
    val bgColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF7F7F7)
    val cardColor = if (isDarkMode) Color(0xFF1C1C1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color.Black
    val subtitleColor = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF6E6E73)
    val backButtonBg = if (isDarkMode) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)
    val backButtonIcon = if (isDarkMode) Color.White else Color.Black
    val cardElevation = if (isDarkMode) 0.dp else 4.dp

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
            // Encabezado con título adaptativo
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
                    Text(title, fontSize = 26.sp, fontWeight = FontWeight.Black, color = textColor)
                    Text(subtitle, fontSize = 14.sp, color = subtitleColor)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Contenedor con scroll vertical para las cláusulas del documento
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                sections.forEach { section ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .shadow(cardElevation, RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        color = cardColor
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = section.title,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ColorAzulLSM
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = section.body,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}