package com.todaylab.sketchmind.presentation.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.todaylab.sketchmind.ui.game.GameRoomRoute
import com.todaylab.sketchmind.ui.home.HomeRoute
import timber.log.Timber

@RequiresApi(Build.VERSION_CODES.O)
fun NavGraphBuilder.mainNavGraph(navController: NavHostController) {
    composable(AppRoute.Main.route) {
        HomeRoute(
            navToGameRoom = { title, roomId ->
                navController.navigate(AppRoute.GameRoom.createRoute(title, roomId))
            }
        )
    }
    composable(
        route = AppRoute.GameRoom.route,
        arguments = listOf(
            navArgument("title") { type = NavType.StringType },
            navArgument("roomId") { type = NavType.IntType }
        )

    ) { backStackEntry ->
        val title = backStackEntry.arguments?.getString("title") ?: ""
        val roomId = backStackEntry.arguments?.getInt("roomId") ?: -1
        Timber.e("전달받은 roomId: $roomId")

        GameRoomRoute(
            title = title,
            roomId = roomId,
            popBackStack = { navController.popBackStack() }
        )
    }
}