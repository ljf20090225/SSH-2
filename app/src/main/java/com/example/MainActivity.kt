package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.ServerViewModel
import com.example.ui.screens.ServerCabinScreen
import com.example.ui.screens.ServerListScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val viewModel: ServerViewModel = viewModel()

                NavHost(
                    navController = navController,
                    startDestination = "server_list",
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable("server_list") {
                        ServerListScreen(
                            viewModel = viewModel,
                            onNavigateToCabin = {
                                navController.navigate("server_cabin")
                            }
                        )
                    }
                    composable("server_cabin") {
                        ServerCabinScreen(
                            viewModel = viewModel,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}
