package com.ipn.visionlsm.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey

@Entity(
    tableName = "historial_conversaciones",
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuarioId"],
            onDelete = ForeignKey.CASCADE // Si sw borra al usuario, se borra su historial
        )
    ]
)
data class HistorialEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val usuarioId: String,
    val textoTraducido: String,
    val timestamp: Long = System.currentTimeMillis(),
    val esFavorito: Boolean = false
)