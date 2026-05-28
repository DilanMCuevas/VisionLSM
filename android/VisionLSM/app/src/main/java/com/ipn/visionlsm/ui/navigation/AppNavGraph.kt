package com.ipn.visionlsm.ui.navigation

import com.ipn.visionlsm.ui.viewmodel.HomeViewModel
import com.ipn.visionlsm.ui.screens.camera.CameraScreen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.*
import com.ipn.visionlsm.data.local.AppDatabase
import com.ipn.visionlsm.ui.screens.auth.LoginScreen
import com.ipn.visionlsm.ui.screens.home.HomeScreen
import com.ipn.visionlsm.ui.screens.splash.SplashScreen
import com.ipn.visionlsm.ui.viewmodel.LoginViewModel
import com.ipn.visionlsm.ui.viewmodel.SplashViewModel
import com.ipn.visionlsm.ui.screens.dictionary.DictionaryScreen
import com.ipn.visionlsm.ui.screens.history.HistoryScreen
import com.ipn.visionlsm.ui.screens.settings.SettingsScreen
import com.ipn.visionlsm.ui.screens.settings.LegalDocumentScreen
import com.ipn.visionlsm.ui.screens.settings.privacySections
import com.ipn.visionlsm.ui.screens.settings.termsSections

/**
 * Grafo de navegación principal de la aplicación.
 * Centraliza las rutas de Jetpack Compose Navigation, gestiona los ciclos de vida
 * de los ViewModels encapsulados y provee las dependencias de la base de datos local.
 * @author Dilan Cuevas
 */
@Composable
fun AppNavGraph(db: AppDatabase) {
    val navController = rememberNavController()
    val usuarioDao = db.usuarioDao()

    NavHost(
        navController = navController,
        startDestination = AppDestinations.SPLASH
    ) {
        // 1. SPLASH: Pantalla de carga y validación de sesión activa
        composable(AppDestinations.SPLASH) {
            // Retiene la instancia del ViewModel para evitar recreaciones durante la recomposición
            val splashViewModel = remember { SplashViewModel(usuarioDao) }

            SplashScreen(
                viewModel = splashViewModel,
                onNavigateToLogin = {
                    navController.navigate(AppDestinations.LOGIN) {
                        popUpTo(AppDestinations.SPLASH) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(AppDestinations.HOME) {
                        popUpTo(AppDestinations.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        // 2. LOGIN: Registro y persistencia del perfil de usuario
        composable(AppDestinations.LOGIN) {
            val loginViewModel = remember { LoginViewModel(usuarioDao) }

            LoginScreen(
                viewModel = loginViewModel,
                onLoginSuccess = { nombreUsuario ->
                    navController.navigate(AppDestinations.HOME) {
                        popUpTo(AppDestinations.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        // 3. HOME: Panel principal y accesos directos de la aplicación
        composable(AppDestinations.HOME) {
            val homeViewModel = remember { HomeViewModel(usuarioDao) }

            HomeScreen(
                nombreUsuario = homeViewModel.nombreUsuario,
                navController = navController
            )
        }

        // 4. CAMERA: Módulo de captura de video y traducción de LSM en tiempo real
        composable(route = AppDestinations.CAMERA) {
            CameraScreen(
                navController = navController,
                db = db
            )
        }

        // 5. DICTIONARY: Glosario de consultas visuales para señas registradas
        composable(AppDestinations.DICTIONARY) {
            DictionaryScreen(navController = navController)
        }

        // 6. HISTORY: Registro local de conversaciones y traducciones pasadas
        composable(AppDestinations.HISTORY) {
            HistoryScreen(
                navController = navController,
                db = db
            )
        }

        // 7. SETTINGS: Panel de configuración de la cuenta y opciones generales
        composable(AppDestinations.SETTINGS) {
            SettingsScreen(navController = navController)
        }

        // 8. PRIVACY: Visualizador del documento legal del Aviso de Privacidad
        composable(route = AppDestinations.PRIVACY) {
            LegalDocumentScreen(
                navController = navController,
                title = "Aviso de privacidad",
                subtitle = "Tratamiento de información",
                sections = privacySections
            )
        }

        // 9. TERMS: Visualizador del documento legal de Términos de Uso
        composable(route = AppDestinations.TERMS) {
            LegalDocumentScreen(
                navController = navController,
                title = "Términos de uso",
                subtitle = "Condiciones generales",
                sections = termsSections
            )
        }
    }
}