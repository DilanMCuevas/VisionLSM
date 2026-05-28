package com.ipn.visionlsm.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ipn.visionlsm.data.local.dao.UsuarioDao
import com.ipn.visionlsm.data.local.entities.UsuarioEntity
import kotlinx.coroutines.launch
import java.util.UUID

class LoginViewModel(private val usuarioDao: UsuarioDao) : ViewModel() {

    // Función para guardar al usuario de forma asíncrona
    fun registrarUsuario(nombre: String, alFinalizar: () -> Unit) {
        viewModelScope.launch {
            val nuevoUsuario = UsuarioEntity(
                id = UUID.randomUUID().toString(), // Generamos un ID único
                nombre = nombre
            )
            usuarioDao.guardarUsuario(nuevoUsuario)
            alFinalizar() // Le avisamos a la UI que ya puede navegar al Home
        }
    }
}