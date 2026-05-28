package com.ipn.visionlsm.ui.screens.consent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Pantalla informativa de consentimiento y aviso de uso de hardware.
 * Explica al usuario la necesidad de acceder a la cámara y el procesamiento local de datos antes de iniciar la navegación principal.
 * @author Dilan Cuevas
 */
@Composable
fun ConsentScreen(
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Permisos y consentimiento",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "La aplicación utilizará la cámara para detectar señas y procesar la información dentro del dispositivo.",
            modifier = Modifier.padding(top = 16.dp, bottom = 24.dp)
        )

        Button(onClick = onContinue) {
            Text("Aceptar y continuar")
        }
    }
}