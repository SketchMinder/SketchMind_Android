package com.todaylab.sketchmind

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.rememberNavController
import com.todaylab.sketchmind.presentation.navigation.AppNavGraph
import com.todaylab.sketchmind.ui.theme.SketchTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {

            SketchTheme {
                val navController = rememberNavController()

                LaunchedEffect(Unit) {
                    mainViewModel.getUserNickName()
                }

                AppNavGraph(navController = navController)
            }
        }

    }
}