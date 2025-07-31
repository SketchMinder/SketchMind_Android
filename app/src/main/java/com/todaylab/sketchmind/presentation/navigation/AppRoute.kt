package com.todaylab.sketchmind.presentation.navigation

sealed class AppRoute(val route: String) {
    object Main : AppRoute("main")
    object GameRoom : AppRoute("game_room/{title}/{roomId}") {
        fun createRoute(title: String, roomId: Int) = "game_room/$title/$roomId"
    }
}