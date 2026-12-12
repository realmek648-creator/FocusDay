package com.focusday.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.focusday.app.ui.home.HomeScreen
import com.focusday.app.ui.taskdetail.TaskDetailScreen
import com.focusday.app.ui.tasklist.TaskListScreen
import com.focusday.app.ui.theme.FocusDayTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FocusDayTheme {
                FocusDayNavHost()
            }
        }
    }
}

@Composable
private fun FocusDayNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onOpenSmartList = { type ->
                    navController.navigate("list/${type.name}/-1")
                },
                onOpenCustomList = { listId ->
                    navController.navigate("list/NONE/$listId")
                },
                onOpenTaskDetail = { taskId ->
                    navController.navigate("detail/$taskId")
                }
            )
        }

        composable(
            route = "list/{smartType}/{customListId}",
            arguments = listOf(
                navArgument("smartType") { type = NavType.StringType },
                navArgument("customListId") { type = NavType.LongType }
            )
        ) {
            TaskListScreen(
                onBack = { navController.popBackStack() },
                onOpenTaskDetail = { taskId ->
                    navController.navigate("detail/$taskId")
                }
            )
        }

        composable(
            route = "detail/{taskId}",
            arguments = listOf(
                navArgument("taskId") { type = NavType.LongType }
            )
        ) {
            TaskDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
