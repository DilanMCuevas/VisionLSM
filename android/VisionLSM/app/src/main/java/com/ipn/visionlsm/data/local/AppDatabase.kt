package com.ipn.visionlsm.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ipn.visionlsm.data.local.dao.HistorialDao
import com.ipn.visionlsm.data.local.dao.UsuarioDao
import com.ipn.visionlsm.data.local.entities.HistorialEntity
import com.ipn.visionlsm.data.local.entities.UsuarioEntity

/**
 * Base de datos principal de la aplicación utilizando Room.
 * Define las entidades cargadas, la versión del esquema y provee los accesos a los DAOs.
 * @author Dilan Cuevas
 */
@Database(
    entities = [
        UsuarioEntity::class,
        HistorialEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Provee el DAO para gestionar las operaciones de la tabla usuarios. */
    abstract fun usuarioDao(): UsuarioDao

    /** Provee el DAO para gestionar las operaciones del historial de conversaciones. */
    abstract fun historialDao(): HistorialDao

    companion object {
        /** Nombre del archivo de la base de datos SQLite en el almacenamiento local. */
        const val DATABASE_NAME = "vision_lsm_db"
    }
}