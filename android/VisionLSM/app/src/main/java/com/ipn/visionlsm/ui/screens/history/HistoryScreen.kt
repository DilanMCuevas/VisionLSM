package com.ipn.visionlsm.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ipn.visionlsm.data.local.AppDatabase
import com.ipn.visionlsm.data.local.entities.HistorialEntity
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ColorAzulLSM = Color(0xFF007AFF)

/**
 * Pantalla que despliega el historial local de traducciones guardadas.
 * Consume de forma reactiva un flujo de datos (Flow) de Room, soporta borrado de registros
 * de forma asíncrona mediante corrutinas y se adapta nativamente a Modo Oscuro.
 * @author Dilan Cuevas
 */
@Composable
fun HistoryScreen(
    navController: NavHostController,
    db: AppDatabase
) {
    val isDarkMode = isSystemInDarkTheme()

    // Paleta de adaptativa
    val bgColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF7F7F7)
    val textColor = if (isDarkMode) Color.White else Color.Black
    val subtitleColor = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF6E6E73)
    val backButtonBg = if (isDarkMode) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)
    val backButtonIcon = if (isDarkMode) Color.White else Color.Black

    val coroutineScope = rememberCoroutineScope()
    val historialDao = remember { db.historialDao() }

    // Colección asíncrona del estado reactivo de la base de datos
    val items by historialDao
        .obtenerHistorial()
        .collectAsState(initial = emptyList())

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
                        text = "Historial",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = textColor
                    )

                    Text(
                        text = "Reconocimientos guardados",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Tarjeta de Resumen (Contador de registros)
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
                        imageVector = Icons.Default.History,
                        contentDescription = "Historial",
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "${items.size} registros",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )

                        Text(
                            text = "Últimas palabras generadas por el intérprete",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Aquí se muestran las palabras o secuencias generadas durante el reconocimiento.",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = subtitleColor
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Lista adaptativa basada en la existencia de datos
            if (items.isEmpty()) {
                EmptyHistoryState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = items,
                        key = { it.id }
                    ) { item ->
                        HistoryCard(
                            item = item,
                            onDelete = {
                                coroutineScope.launch {
                                    historialDao.eliminarHistorial(item)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Componente de UI que renderiza de forma estilizada cada fila o ítem del historial. */
@Composable
private fun HistoryCard(
    item: HistorialEntity,
    onDelete: () -> Unit
) {
    val isDarkMode = isSystemInDarkTheme()
    val cardColor = if (isDarkMode) Color(0xFF1C1C1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color.Black
    val subtitleColor = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF6E6E73)
    val deleteIconColor = if (isDarkMode) Color.White else Color(0xFF1C1C1E)
    val borderColor = if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFFE5E5EA)
    val cardElevation = if (isDarkMode) 0.dp else 5.dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(cardElevation, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = cardColor
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(ColorAzulLSM.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.TextFields,
                    contentDescription = "Texto",
                    tint = ColorAzulLSM
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.textoTraducido,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = formatearFecha(item.timestamp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtitleColor
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(42.dp)
                    .border(1.dp, borderColor, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Eliminar",
                    tint = deleteIconColor
                )
            }
        }
    }
}

/** Parsea un timestamp en milisegundos a un formato string comprensible para el usuario. */
private fun formatearFecha(timestamp: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault())
    return formato.format(Date(timestamp))
}

/** Despliega un contenedor informativo cuando la tabla de la base de datos se encuentra vacía. */
@Composable
private fun EmptyHistoryState() {
    val isDarkMode = isSystemInDarkTheme()
    val cardColor = if (isDarkMode) Color(0xFF1C1C1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color.Black
    val subtitleColor = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF6E6E73)
    val cardElevation = if (isDarkMode) 0.dp else 8.dp

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(cardElevation, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = ColorAzulLSM
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Sin historial",
                    tint = textColor,
                    modifier = Modifier.size(54.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Sin registros",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor
                )

                Text(
                    text = "Cuando generes palabras desde el intérprete, aparecerán en esta sección.",
                    fontSize = 14.sp,
                    color = subtitleColor,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}