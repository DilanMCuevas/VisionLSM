package com.ipn.visionlsm.data.local.dao

import androidx.room.*
import com.ipn.visionlsm.data.local.entities.UsuarioEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO para la tabla `usuarios`. Gestiona el ciclo de vida del perfil de usuario local y sesiones.
 * @author Dilan Cuevas
 */
@Dao
interface UsuarioDao {

    /** Guarda o actualiza el perfil del usuario. Si ya existe, reemplaza los datos antiguos. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarUsuario(usuario: UsuarioEntity)

    /** Obtiene el primer usuario disponible para verificar si existe una sesión activa al iniciar la app. */
    @Query("SELECT * FROM usuarios LIMIT 1")
    suspend fun obtenerUsuarioActivo(): UsuarioEntity?

    /** Obtiene de forma reactiva (Flow) la lista completa de usuarios registrados. */
    @Query("SELECT * FROM usuarios")
    fun obtenerTodosLosUsuarios(): Flow<List<UsuarioEntity>>

    /** Elimina un usuario específico de la base de datos (cierre o borrado de cuenta). */
    @Delete
    suspend fun eliminarUsuario(usuario: UsuarioEntity)
}