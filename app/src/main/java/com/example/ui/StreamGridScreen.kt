package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.XtreamLiveStream
import com.example.data.model.XtreamSeries
import com.example.data.model.XtreamVodStream
import com.example.viewmodel.XtreamViewModel

@Composable
fun StreamGridScreen(
    viewModel: XtreamViewModel,
    streamType: String, // "live", "movie", "series"
    categoryId: String,
    categoryName: String,
    onPlayMedia: (streamId: Int, name: String, logoUrl: String?, extension: String?) -> Unit,
    onNavigateToSeriesDetail: (seriesId: Int, seriesName: String, coverUrl: String?) -> Unit,
    onBack: () -> Unit
) {
    val streamsLoading by viewModel.streamsLoading.collectAsState()
    val streamsError by viewModel.streamsError.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    // Fetch data when categoryId changes (except favorites)
    LaunchedEffect(categoryId) {
        if (categoryId != "fav") {
            when (streamType) {
                "live" -> viewModel.fetchLiveStreams(categoryId)
                "movie" -> viewModel.fetchVodStreams(categoryId)
                "series" -> viewModel.fetchSeriesList(categoryId)
            }
        }
    }

    // Connect to streams
    val rawLiveStreams by viewModel.filteredLiveStreams.collectAsState()
    val rawVodStreams by viewModel.filteredVodStreams.collectAsState()
    val rawSeriesList by viewModel.filteredSeriesList.collectAsState()
    val allFavorites by viewModel.favorites.collectAsState()

    // Build lists dynamically based on whether we are loading the favorites pseudo-category
    val liveStreams = remember(categoryId, rawLiveStreams, allFavorites) {
        if (categoryId == "fav") {
            allFavorites.filter { it.streamType == "live" }.map { fav ->
                XtreamLiveStream(streamId = fav.streamId, name = fav.name, streamIcon = fav.logoUrl, categoryId = fav.categoryId)
            }
        } else rawLiveStreams
    }

    val vodStreams = remember(categoryId, rawVodStreams, allFavorites) {
        if (categoryId == "fav") {
            allFavorites.filter { it.streamType == "movie" }.map { fav ->
                XtreamVodStream(streamId = fav.streamId, name = fav.name, streamIcon = fav.logoUrl, categoryId = fav.categoryId)
            }
        } else rawVodStreams
    }

    val seriesList = remember(categoryId, rawSeriesList, allFavorites) {
        if (categoryId == "fav") {
            allFavorites.filter { it.streamType == "series" }.map { fav ->
                XtreamSeries(seriesId = fav.streamId, name = fav.name, cover = fav.logoUrl, categoryId = fav.categoryId)
            }
        } else rawSeriesList
    }

    val screenTitle = remember(categoryName, streamType) {
        if (categoryId == "fav") "المفضلة" else categoryName
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            // Header Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.testTag("stream_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "الرجوع",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Text(
                    text = screenTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Right,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 16.dp)
                )
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchQuery.value = it },
                placeholder = { Text("بحث بالاسم...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "بحث"
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .testTag("stream_search_input")
            )

            // Content Loading or Rendering
            if (streamsLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("streams_loading_indicator")
                    )
                }
            } else if (!streamsError.isNullOrBlank() && categoryId != "fav") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = streamsError ?: "حدث خطأ غير معروف",
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                // Check Empty State
                val isEmpty = when (streamType) {
                    "live" -> liveStreams.isEmpty()
                    "movie" -> vodStreams.isEmpty()
                    "series" -> seriesList.isEmpty()
                    else -> true
                }

                if (isEmpty) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Inbox,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "لا توجد عناصر لعرضها حالياً",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // Render Stream Items
                    LazyVerticalGrid(
                        columns = if (streamType == "live") GridCells.Fixed(1) else GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 16.dp)
                    ) {
                        when (streamType) {
                            "live" -> {
                                items(liveStreams) { item ->
                                    val isFavFlow = remember(item.streamId) { viewModel.isItemFavorite(item.streamId, "live") }
                                    val isFav by isFavFlow.collectAsState(initial = false)

                                    LiveChannelRow(
                                        channel = item,
                                        isFavorite = isFav,
                                        onClick = { onPlayMedia(item.streamId, item.name ?: "قناة", item.streamIcon, "ts") },
                                        onToggleFav = {
                                            viewModel.toggleFavorite(item.streamId, item.name ?: "قناة", "live", item.streamIcon, categoryId)
                                        }
                                    )
                                }
                            }
                            "movie" -> {
                                items(vodStreams) { item ->
                                    val isFavFlow = remember(item.streamId) { viewModel.isItemFavorite(item.streamId, "movie") }
                                    val isFav by isFavFlow.collectAsState(initial = false)

                                    MovieGridItem(
                                        movie = item,
                                        isFavorite = isFav,
                                        onClick = { onPlayMedia(item.streamId, item.name ?: "فيلم", item.streamIcon, item.containerExtension) },
                                        onToggleFav = {
                                            viewModel.toggleFavorite(item.streamId, item.name ?: "فيلم", "movie", item.streamIcon, categoryId)
                                        }
                                    )
                                }
                            }
                            "series" -> {
                                items(seriesList) { item ->
                                    val isFavFlow = remember(item.seriesId) { viewModel.isItemFavorite(item.seriesId, "series") }
                                    val isFav by isFavFlow.collectAsState(initial = false)

                                    SeriesGridItem(
                                        series = item,
                                        isFavorite = isFav,
                                        onClick = { onNavigateToSeriesDetail(item.seriesId, item.name ?: "مسلسل", item.cover) },
                                        onToggleFav = {
                                            viewModel.toggleFavorite(item.seriesId, item.name ?: "مسلسل", "series", item.cover, categoryId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveChannelRow(
    channel: XtreamLiveStream,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFav: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .testTag("channel_item_${channel.streamId}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Favorite Button
            IconButton(
                onClick = onToggleFav,
                modifier = Modifier.size(36.dp).testTag("channel_fav_toggle_${channel.streamId}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.FavoriteBorder,
                    contentDescription = "تفضيل",
                    tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Channel Name & Info
            Text(
                text = channel.name ?: "قناة غير معروفة",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Right,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )

            // Logo / Image on the right
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (!channel.streamIcon.isNullOrBlank()) {
                    AsyncImage(
                        model = channel.streamIcon,
                        contentDescription = channel.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MovieGridItem(
    movie: XtreamVodStream,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFav: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .testTag("movie_item_${movie.streamId}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.7f) // Vertical Movie Poster style
                    .background(Color.Black)
            ) {
                if (!movie.streamIcon.isNullOrBlank()) {
                    AsyncImage(
                        model = movie.streamIcon,
                        contentDescription = movie.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Small Favorite Star badge in the top right
                IconButton(
                    onClick = onToggleFav,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .size(30.dp)
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .testTag("movie_fav_toggle_${movie.streamId}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = movie.name ?: "فيلم",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            )
        }
    }
}

@Composable
fun SeriesGridItem(
    series: XtreamSeries,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFav: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .testTag("series_item_${series.seriesId}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.7f) // Vertical TV Series Poster style
                    .background(Color.Black)
            ) {
                if (!series.cover.isNullOrBlank()) {
                    AsyncImage(
                        model = series.cover,
                        contentDescription = series.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Small Favorite Star badge in top right
                IconButton(
                    onClick = onToggleFav,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .size(30.dp)
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .testTag("series_fav_toggle_${series.seriesId}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = null,
                        tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Text(
                text = series.name ?: "مسلسل",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            )
        }
    }
}
