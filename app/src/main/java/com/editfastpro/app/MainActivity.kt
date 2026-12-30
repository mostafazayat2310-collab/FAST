package com.editfastpro.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.editfastpro.app.ui.screens.BrandSettingsScreen
import com.editfastpro.app.ui.screens.EditorScreen
import com.editfastpro.app.ui.screens.HomeScreen
import com.editfastpro.app.ui.theme.EditFastProTheme
import com.editfastpro.app.ui.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EditFastProTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val navController = rememberNavController()
                    val vm: EditorViewModel = viewModel()

                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                viewModel = vm,
                                onOpenEditor = { navController.navigate("editor") },
                                onOpenBrand = { navController.navigate("brand") }
                            )
                        }
                        composable("editor") {
                            EditorScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() },
                                onOpenBrand = { navController.navigate("brand") }
                            )
                        }
                        composable("brand") {
                            BrandSettingsScreen(
                                viewModel = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
