package com.ipn.visionlsm.data.local.dao

import androidx.room.*
import com.ipn.visionlsm.data.local.entities.HistorialEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO para la tabla `historial_conversaciones`. Maneja el CRUD del historial de traducciones.
 * @author Dilan Cuevas
 */
@Dao
interface HistorialDao {

    /** Inserta un nuevo registro de conversación en la base de datos. */
    @Insert
    suspend fun insertarHistorial(historial: HistorialEntity)

    /** Obtiene el historial completo ordenado por fecha de forma descendente y reactiva (Flow). */
    @Query("""
        SELECT * FROM historial_conversaciones
        ORDER BY timestamp DESC
    """)
    fun obtenerHistorial(): Flow<List<HistorialEntity>>

    /** Elimina un registro específico del historial. */
    @Delete
    suspend fun eliminarHistorial(historial: HistorialEntity)

    /** Vacía por completo la tabla de historial. */
    @Query("DELETE FROM historial_conversaciones")
    suspend fun limpiarHistorial()
}