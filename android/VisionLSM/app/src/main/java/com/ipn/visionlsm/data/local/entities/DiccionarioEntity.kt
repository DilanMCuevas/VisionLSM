package com.ipn.visionlsm.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diccionario_referencia")
data class DiccionarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val etiquetaModelo: String, // Ej: "A", "GRACIAS"
    val categoria: String,      // Ej: "Alfabeto", "Saludos"
    val pathImagenGuia: String, // Nombre del recurso en drawable
    val descripcion: String     // Tip técnico de cómo poner la mano
)