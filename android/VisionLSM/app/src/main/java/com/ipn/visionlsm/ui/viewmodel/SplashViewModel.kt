package com.ipn.visionlsm.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.ipn.visionlsm.data.local.dao.UsuarioDao

class SplashViewModel(private val usuarioDao: UsuarioDao) : ViewModel() {

    /**
     * Verifica si existe al menos un usuario registrado en la base de datos local.
     * Se usa para decidir si enviamos al usuario al Login o directo al Home.
     */
    suspend fun existeUsuario(): Boolean {
        val usuario = usuarioDao.obtenerUsuarioActivo()
        return usuario != null
    }
}