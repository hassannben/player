package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.repository.XtreamRepository
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.PlayItem
import com.example.viewmodel.SeriesItem
import com.example.viewmodel.XtreamViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = XtreamRepository(applicationContext)
        val viewModel = XtreamViewModel(repository)

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = "login"
                ) {
                    composable("login") {
                        LoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = {
                                navController.navigate("dashboard") {
                                    popUpTo("login") { inclusive = true }
                                }
                            }
                        )
                    }

                    composable("dashboard") {
                        DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToLive = { navController.navigate("categories/live") },
                            onNavigateToMovies = { navController.navigate("categories/movie") },
                            onNavigateToSeries = { navController.navigate("categories/series") },
                            onResumePlayback = { streamId, streamType, name, logoUrl, categoryId, ext ->
                                viewModel.activePlayItem = PlayItem(
                                    streamId = streamId,
                                    streamType = streamType,
                                    name = name,
                                    logoUrl = logoUrl,
                                    categoryId = categoryId,
                                    containerExtension = ext ?: "mp4"
                                )
                                navController.navigate("player")
                            }
                        )
                    }

                    composable("categories/{streamType}") { backStackEntry ->
                        val streamType = backStackEntry.arguments?.getString("streamType") ?: "live"
                        CategoryListScreen(
                            viewModel = viewModel,
                            streamType = streamType,
                            onCategorySelected = { categoryId, categoryName ->
                                navController.navigate("streams/$streamType/$categoryId/$categoryName")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("streams/{streamType}/{categoryId}/{categoryName}") { backStackEntry ->
                        val streamType = backStackEntry.arguments?.getString("streamType") ?: "live"
                        val categoryId = backStackEntry.arguments?.getString("categoryId") ?: "all"
                        val categoryName = backStackEntry.arguments?.getString("categoryName") ?: "الكل"

                        StreamGridScreen(
                            viewModel = viewModel,
                            streamType = streamType,
                            categoryId = categoryId,
                            categoryName = categoryName,
                            onPlayMedia = { streamId, name, logoUrl, ext ->
                                viewModel.activePlayItem = PlayItem(
                                    streamId = streamId,
                                    streamType = streamType,
                                    name = name,
                                    logoUrl = logoUrl,
                                    categoryId = categoryId,
                                    containerExtension = ext ?: "mp4"
                                )
                                navController.navigate("player")
                            },
                            onNavigateToSeriesDetail = { seriesId, seriesName, coverUrl ->
                                viewModel.activeSeries = SeriesItem(
                                    seriesId = seriesId,
                                    name = seriesName,
                                    coverUrl = coverUrl
                                )
                                navController.navigate("series_detail")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("series_detail") {
                        val activeSeries = viewModel.activeSeries
                        if (activeSeries != null) {
                            SeriesDetailScreen(
                                viewModel = viewModel,
                                seriesId = activeSeries.seriesId,
                                seriesName = activeSeries.name,
                                coverUrl = activeSeries.coverUrl,
                                onPlayEpisode = { streamId, epName, ext ->
                                    viewModel.activePlayItem = PlayItem(
                                        streamId = streamId,
                                        streamType = "series",
                                        name = epName,
                                        logoUrl = activeSeries.coverUrl,
                                        categoryId = null,
                                        containerExtension = ext ?: "mp4"
                                    )
                                    navController.navigate("player")
                                },
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        }
                    }

                    composable("player") {
                        val activeItem = viewModel.activePlayItem
                        if (activeItem != null) {
                            PlayerScreen(
                                viewModel = viewModel,
                                streamId = activeItem.streamId,
                                streamType = activeItem.streamType,
                                streamName = activeItem.name,
                                logoUrl = activeItem.logoUrl,
                                categoryId = activeItem.categoryId,
                                containerExtension = activeItem.containerExtension,
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        }
                    }
                }
            }
        }
    }
}
