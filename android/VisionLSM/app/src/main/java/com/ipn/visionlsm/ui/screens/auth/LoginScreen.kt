package com.ipn.visionlsm.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ipn.visionlsm.ui.viewmodel.LoginViewModel

/**
 * Pantalla de registro e inicio del ciclo de vida del usuario en la aplicación.
 * Gestiona el formulario de registro de perfil, la adaptación dinámica de temas (Dark/Light)
 * y el flujo obligatorio de lectura y validación interactiva de los documentos legales.
 * @author Dilan Cuevas
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: (String) -> Unit
) {
    val isDarkMode = isSystemInDarkTheme()

    val azulLSM = Color(0xFF007AFF)
    val backgroundColor = if (isDarkMode) Color(0xFF121212) else Color(0xFFF5F5F5)
    val cardColor = if (isDarkMode) Color(0xFF1C1C1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color.Black
    val secondaryTextColor = textColor.copy(alpha = 0.62f)

    var nombre by remember { mutableStateOf("") }
    var terminosAceptados by remember { mutableStateOf(false) }
    var mostrarTerminos by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Crea tu Perfil",
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                color = textColor,
                letterSpacing = 1.sp
            )

            Text(
                text = "Configura tu herramienta de asistencia",
                fontSize = 14.sp,
                color = secondaryTextColor,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("¿Cómo te llamas?") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = azulLSM,
                    unfocusedBorderColor = textColor.copy(alpha = 0.18f),
                    focusedLabelColor = azulLSM,
                    unfocusedLabelColor = textColor.copy(alpha = 0.5f),
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    cursorColor = azulLSM,
                    focusedContainerColor = cardColor,
                    unfocusedContainerColor = cardColor
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = terminosAceptados,
                    onCheckedChange = { },
                    enabled = false,
                    colors = CheckboxDefaults.colors(
                        disabledUncheckedColor = textColor.copy(alpha = 0.25f),
                        disabledCheckedColor = azulLSM,
                        checkedColor = azulLSM
                    )
                )

                Text(
                    text = "Acepto los ",
                    color = secondaryTextColor,
                    fontSize = 12.sp
                )

                Text(
                    text = "Aviso de Privacidad y Términos de Uso",
                    color = azulLSM,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(textDecoration = TextDecoration.Underline),
                    modifier = Modifier.clickable { mostrarTerminos = true }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    if (nombre.isNotBlank() && terminosAceptados) {
                        viewModel.registrarUsuario(nombre) {
                            onLoginSuccess(nombre)
                        }
                    }
                },
                enabled = nombre.isNotBlank() && terminosAceptados,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = azulLSM,
                    contentColor = Color.White,
                    disabledContainerColor = azulLSM.copy(alpha = 0.28f),
                    disabledContentColor = Color.White.copy(alpha = 0.55f)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Text(
                    text = "COMENZAR",
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
            }
        }

        /*
         * Diálogo emergente que despliega los textos legales.
         * Calcula el fin del scroll mediante un estado derivado (derivedStateOf) para condicionar
         * la activación de las casillas de verificación, asegurando que el usuario lea todo el contenido.
         */
        if (mostrarTerminos) {
            val scrollState = rememberScrollState()

            val yaLeyoTodo by remember {
                derivedStateOf {
                    scrollState.value >= (scrollState.maxValue - 10) && scrollState.maxValue > 0
                }
            }

            var checkPrivacidad by remember { mutableStateOf(false) }
            var checkTerminos by remember { mutableStateOf(false) }

            AlertDialog(
                onDismissRequest = { mostrarTerminos = false },
                containerColor = cardColor,
                title = {
                    LegalHeader(
                        title = "Documentación Legal",
                        color = azulLSM
                    )
                },
                text = {
                    Column(modifier = Modifier.fillMaxHeight(0.7f)) {
                        Box(modifier = Modifier.weight(1f)) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(scrollState)
                                    .padding(end = 8.dp)
                            ) {
                                LegalHeader("AVISO DE PRIVACIDAD", azulLSM)

                                LegalSection(
                                    subtitle = "Responsable",
                                    body = "VisionLSM es una aplicación desarrollada como parte de un Trabajo Terminal del Instituto Politécnico Nacional. El tratamiento de la información se realiza únicamente con fines académicos, experimentales y tecnológicos."
                                )

                                LegalSection(
                                    subtitle = "Datos tratados",
                                    body = "• Nombre de usuario proporcionado por el propio usuario.\n• Imágenes capturadas temporalmente por la cámara durante el reconocimiento.\n• Landmarks o puntos de referencia de la mano.\n• Resultados generados por el modelo de inteligencia artificial."
                                )

                                LegalSection(
                                    subtitle = "Procesamiento local",
                                    body = "El procesamiento principal se realiza dentro del dispositivo móvil. Durante el funcionamiento normal, la aplicación no envía imágenes, videos o datos personales a servidores externos para ejecutar el reconocimiento."
                                )

                                LegalSection(
                                    subtitle = "Datos no recopilados",
                                    body = "La aplicación no recopila información bancaria, contraseñas, ubicación GPS, contactos personales, mensajes privados, fotografías permanentes ni datos biométricos persistentes orientados a identificación personal."
                                )

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = textColor.copy(alpha = 0.16f))
                                Spacer(modifier = Modifier.height(16.dp))

                                LegalHeader("TÉRMINOS Y CONDICIONES", azulLSM)

                                LegalSection(
                                    subtitle = "Naturaleza del prototipo",
                                    body = "VisionLSM es un prototipo académico y experimental orientado al reconocimiento de señas mediante inteligencia artificial y visión por computadora."
                                )

                                LegalSection(
                                    subtitle = "Limitaciones",
                                    body = "El sistema puede presentar errores de clasificación. Su desempeño depende de factores como iluminación, distancia, orientación de la mano, fondo visual, oclusiones y capacidades del dispositivo móvil."
                                )

                                LegalSection(
                                    subtitle = "No sustitución profesional",
                                    body = "La aplicación no sustituye a intérpretes profesionales de Lengua de Señas Mexicana ni debe utilizarse como herramienta oficial de traducción o asistencia crítica."
                                )

                                LegalSection(
                                    subtitle = "Consentimiento",
                                    body = "Al continuar, el usuario declara haber leído, comprendido y aceptado el Aviso de Privacidad y los Términos y Condiciones de Uso."
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Column(
                            modifier = Modifier
                                .background(
                                    if (yaLeyoTodo) Color.Transparent
                                    else textColor.copy(alpha = 0.05f)
                                )
                                .padding(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checkPrivacidad,
                                    onCheckedChange = { checkPrivacidad = it },
                                    enabled = yaLeyoTodo,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = azulLSM,
                                        disabledCheckedColor = azulLSM.copy(alpha = 0.4f)
                                    )
                                )

                                Text(
                                    text = "He leído el Aviso de Privacidad",
                                    fontSize = 12.sp,
                                    color = if (yaLeyoTodo) textColor else textColor.copy(alpha = 0.35f)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checkTerminos,
                                    onCheckedChange = { checkTerminos = it },
                                    enabled = yaLeyoTodo,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = azulLSM,
                                        disabledCheckedColor = azulLSM.copy(alpha = 0.4f)
                                    )
                                )

                                Text(
                                    text = "Acepto los Términos y Condiciones",
                                    fontSize = 12.sp,
                                    color = if (yaLeyoTodo) textColor else textColor.copy(alpha = 0.35f)
                                )
                            }

                            if (!yaLeyoTodo) {
                                Text(
                                    text = "Desliza hasta el final para aceptar",
                                    color = azulLSM,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            terminosAceptados = true
                            mostrarTerminos = false
                        },
                        enabled = checkPrivacidad && checkTerminos,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = azulLSM,
                            contentColor = Color.White
                        )
                    ) {
                        Text("CONFIRMAR")
                    }
                }
            )
        }
    }
}

/** Componente de UI reutilizable para formatear las cabeceras de los bloques legales en el diálogo. */
@Composable
fun LegalHeader(title: String, color: Color) {
    Text(
        text = title,
        color = color,
        fontSize = 18.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

/** Componente de UI reutilizable para estructurar y justificar de forma estilizada cada sección legal. */
@Composable
fun LegalSection(
    subtitle: String,
    body: String
) {
    val isDarkMode = isSystemInDarkTheme()
    val textColor = if (isDarkMode) Color.White else Color.Black

    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Text(
            text = subtitle,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        Text(
            text = body,
            color = textColor.copy(alpha = 0.72f),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Justify
        )
    }
}