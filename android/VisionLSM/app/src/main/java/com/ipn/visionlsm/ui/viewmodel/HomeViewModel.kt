package com.ipn.visionlsm.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ipn.visionlsm.data.local.dao.UsuarioDao
import kotlinx.coroutines.launch

class HomeViewModel(private val usuarioDao: UsuarioDao) : ViewModel() {

    var nombreUsuario by mutableStateOf("Cargando...")
        private set

    init {
        obtenerNombre()
    }

    private fun obtenerNombre() {
        viewModelScope.launch {
            val usuario = usuarioDao.obtenerUsuarioActivo()
            nombreUsuario = usuario?.nombre ?: "Usuario"
        }
    }
}