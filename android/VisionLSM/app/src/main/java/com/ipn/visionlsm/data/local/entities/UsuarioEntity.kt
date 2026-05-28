package com.ipn.visionlsm.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val id: String, //ID de dispositivo
    val nombre: String,
    val umbralIA: Float = 0.5f,
    val modoOscuro: Boolean = true,
    val fechaRegistro: Long = System.currentTimeMillis()
)