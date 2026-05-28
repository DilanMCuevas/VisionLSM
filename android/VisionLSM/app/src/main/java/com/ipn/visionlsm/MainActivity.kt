package com.ipn.visionlsm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.room.Room
import com.ipn.visionlsm.data.local.AppDatabase
import com.ipn.visionlsm.ui.navigation.AppNavGraph
import com.ipn.visionlsm.ui.theme.VisionLSMTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Instanciamos la Base de Datos
        // Usamos .fallbackToDestructiveMigration() para que la app no truene
        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        ).fallbackToDestructiveMigration()
            .build()

        setContent {
            VisionLSMTheme {
                // 2. Le pasamos la 'db' al NavGraph para que pueda
                // alimentar a los ViewModels.
                AppNavGraph(db = db)
            }
        }
    }
}