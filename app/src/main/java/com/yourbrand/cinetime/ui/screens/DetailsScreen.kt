package com.yourbrand.cinetime.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.yourbrand.cinetime.data.local.WatchlistItem
import com.yourbrand.cinetime.data.model.*
import com.yourbrand.cinetime.data.remote.SearchResultItem
import com.yourbrand.cinetime.ui.viewmodel.DetailUiState
import com.yourbrand.cinetime.ui.viewmodel.DetailsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    id: Int,
    isMovie: Boolean,
    viewModel: DetailsViewModel,
    onNavigateToDetails: (Int, Boolean) -> Unit,
    onNavigateBack: () -> Unit
) {
    val detailState by viewModel.detailState.collectAsState()
    val watchlistStatus by viewModel.watchlistStatus.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(id, isMovie) {
        viewModel.loadDetails(id, isMovie)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    val shareTitle = when (val state = detailState) {
                        is DetailUiState.MovieSuccess -> state.movie.title
                        is DetailUiState.TVSuccess -> state.tvShow.name
                        else -> "Title"
                    }
                    IconButton(onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "Check out $shareTitle on CineTime!")
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, null)
                        context.startActivity(shareIntent)
                    }) {
                        Icon(imageVector = Icons.Outlined.Share, contentDescription = "Share", tint = Color.White)
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.testTag("details_screen")
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = detailState) {
                is DetailUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is DetailUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Failed to load: ${state.message}", color = Color.Red, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadDetails(id, isMovie) }) {
                            Text("Retry")
                        }
                    }
                }
                is DetailUiState.MovieSuccess -> {
                    MovieDetailsContent(
                        movie = state.movie,
                        credits = state.credits,
                        videos = state.videos,
                        recs = state.recommendations,
                        similar = state.similar,
                        watchlist = watchlistStatus,
                        viewModel = viewModel,
                        onNavigateToDetails = onNavigateToDetails,
                        modifier = Modifier.padding(top = 0.dp)
                    )
                }
                is DetailUiState.TVSuccess -> {
                    TVShowDetailsContent(
                        tvShow = state.tvShow,
                        credits = state.credits,
                        videos = state.videos,
                        recs = state.recommendations,
                        watchlist = watchlistStatus,
                        viewModel = viewModel,
                        onNavigateToDetails = onNavigateToDetails,
                        modifier = Modifier.padding(top = 0.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MovieDetailsContent(
    movie: Movie,
    credits: Credits,
    videos: VideoResults,
    recs: List<SearchResultItem>,
    similar: List<SearchResultItem>,
    watchlist: WatchlistItem?,
    viewModel: DetailsViewModel,
    onNavigateToDetails: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Backdrop Image Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
        ) {
            AsyncImage(
                model = movie.backdropPath ?: "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=1000",
                contentDescription = movie.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
        }

        // Overlay Poster Info Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-60).dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .width(110.dp)
                    .height(165.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                AsyncImage(
                    model = movie.posterPath ?: "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = movie.title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (!movie.originalTitle.isNullOrBlank() && movie.originalTitle != movie.title) {
                    Text(
                        text = "Original: ${movie.originalTitle}",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format("%.1f", movie.voteAverage ?: 0.0),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "${movie.runtime} min",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Release: ${movie.releaseDate ?: "N/A"}",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }
        }

        // Main action buttons (Watchlist, Completed status)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-40).dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isAdded = watchlist != null
                Button(
                    onClick = {
                        viewModel.toggleWatchlist(movie.id, movie.title, movie.posterPath, movie.backdropPath, true)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAdded) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.primary,
                        contentColor = if (isAdded) MaterialTheme.colorScheme.primary else Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isAdded) "On Watchlist" else "Add Watchlist")
                }

                IconButton(
                    onClick = {
                        viewModel.toggleFavorite(movie.id, movie.title, movie.posterPath, movie.backdropPath, true)
                    },
                    modifier = Modifier.background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(50)
                    )
                ) {
                    Icon(
                        imageVector = if (watchlist?.isFavorite == true) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (watchlist?.isFavorite == true) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick Status picker if added
            if (watchlist != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val statuses = listOf("WATCHING", "COMPLETED", "PLANNED", "DROPPED")
                    statuses.forEach { status ->
                        val isCurrent = watchlist.status == status
                        SuggestionChip(
                            onClick = {
                                viewModel.updateStatus(movie.id, movie.title, movie.posterPath, movie.backdropPath, true, status)
                            },
                            label = { Text(status, fontSize = 11.sp) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                                labelColor = if (isCurrent) MaterialTheme.colorScheme.primary else Color.Gray
                            )
                        )
                    }
                }

                // Interactive Rating (1-10 Slider)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Your Rating: ${watchlist.rating ?: "None"} / 10", fontWeight = FontWeight.SemiBold)
                var sliderVal by remember { mutableFloatStateOf((watchlist.rating ?: 5).toFloat()) }
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        onValueChangeFinished = {
                            viewModel.rate(movie.id, movie.title, movie.posterPath, movie.backdropPath, true, sliderVal.toInt())
                        },
                        valueRange = 1f..10f,
                        steps = 8,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("${sliderVal.toInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Overview", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = movie.overview,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                lineHeight = 22.sp
            )

            // Dynamic Trailer link
            val trailer = videos.results.firstOrNull { it.type == "Trailer" }
            if (trailer != null) {
                Spacer(modifier = Modifier.height(24.dp))
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clickable {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.youtube.com/watch?v=${trailer.key}")
                            )
                            context.startActivity(intent)
                        }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(imageVector = Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(48.dp), tint = Color.Red)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Play Official Trailer", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Cast Carousel
            if (credits.cast.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text("Cast", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(credits.cast) { actor ->
                        CastCard(actor)
                    }
                }
            }

            // Recommendations
            if (recs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text("Recommendations", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recs) { item ->
                        SearchResultItemCard(item) {
                            onNavigateToDetails(item.id, item.mediaType == "movie")
                        }
                    }
                }
            }

            // Similar
            if (similar.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text("Similar Titles", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(similar) { item ->
                        SearchResultItemCard(item) {
                            onNavigateToDetails(item.id, item.mediaType == "movie")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TVShowDetailsContent(
    tvShow: TVShow,
    credits: Credits,
    videos: VideoResults,
    recs: List<SearchResultItem>,
    watchlist: WatchlistItem?,
    viewModel: DetailsViewModel,
    onNavigateToDetails: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    var selectedSeasonNumber by remember { mutableIntStateOf(1) }
    var seasonDetails by remember { mutableStateOf<Season?>(null) }

    // Load Season details when selectedSeasonNumber changes
    LaunchedEffect(selectedSeasonNumber, tvShow.id) {
        val s = tvShow.seasons?.find { it.seasonNumber == selectedSeasonNumber }
        if (s != null) {
            // Use mock episodes or load from repository if available
            seasonDetails = s
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Backdrop Image Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
        ) {
            AsyncImage(
                model = tvShow.backdropPath ?: "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=1000",
                contentDescription = tvShow.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.8f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
        }

        // Overlay Poster Info Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-60).dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .width(110.dp)
                    .height(165.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                AsyncImage(
                    model = tvShow.posterPath ?: "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
                    contentDescription = tvShow.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = tvShow.name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Rating",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format("%.1f", tvShow.voteAverage ?: 0.0),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "${tvShow.numberOfSeasons ?: 1} Seasons",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "First Air: ${tvShow.firstAirDate ?: "N/A"}",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }
        }

        // Main action buttons (Watchlist, Watching status)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-40).dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isAdded = watchlist != null
                Button(
                    onClick = {
                        viewModel.toggleWatchlist(tvShow.id, tvShow.name, tvShow.posterPath, tvShow.backdropPath, false)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAdded) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.primary,
                        contentColor = if (isAdded) MaterialTheme.colorScheme.primary else Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isAdded) "On Watchlist" else "Add Watchlist")
                }

                IconButton(
                    onClick = {
                        viewModel.toggleFavorite(tvShow.id, tvShow.name, tvShow.posterPath, tvShow.backdropPath, false)
                    },
                    modifier = Modifier.background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(50)
                    )
                ) {
                    Icon(
                        imageVector = if (watchlist?.isFavorite == true) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (watchlist?.isFavorite == true) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick Status picker
            if (watchlist != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val statuses = listOf("WATCHING", "COMPLETED", "PLANNED", "DROPPED")
                    statuses.forEach { status ->
                        val isCurrent = watchlist.status == status
                        SuggestionChip(
                            onClick = {
                                viewModel.updateStatus(tvShow.id, tvShow.name, tvShow.posterPath, tvShow.backdropPath, false, status)
                            },
                            label = { Text(status, fontSize = 11.sp) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                                labelColor = if (isCurrent) MaterialTheme.colorScheme.primary else Color.Gray
                            )
                        )
                    }
                }

                // Star rating 1 to 10
                Spacer(modifier = Modifier.height(16.dp))
                Text("Your Rating: ${watchlist.rating ?: "None"} / 10", fontWeight = FontWeight.SemiBold)
                var sliderVal by remember { mutableFloatStateOf((watchlist.rating ?: 5).toFloat()) }
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        onValueChangeFinished = {
                            viewModel.rate(tvShow.id, tvShow.name, tvShow.posterPath, tvShow.backdropPath, false, sliderVal.toInt())
                        },
                        valueRange = 1f..10f,
                        steps = 8,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("${sliderVal.toInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                // TV Show watch progress widget
                Spacer(modifier = Modifier.height(20.dp))
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Watch Progress", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Current Season: ${watchlist.currentSeason}")
                            Text("Current Episode: ${watchlist.currentEpisode}")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Overview", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tvShow.overview,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                lineHeight = 22.sp
            )

            // Seasons selector and Episode details
            if (!tvShow.seasons.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text("Seasons", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tvShow.seasons) { season ->
                        val isSelected = season.seasonNumber == selectedSeasonNumber
                        Button(
                            onClick = { selectedSeasonNumber = season.seasonNumber },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("Season ${season.seasonNumber}")
                        }
                    }
                }

                seasonDetails?.episodes?.let { episodes ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Episodes", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    episodes.forEach { episode ->
                        EpisodeRow(
                            episode = episode,
                            isWatched = watchlist != null && (
                                    (episode.seasonNumber < watchlist.currentSeason) ||
                                            (episode.seasonNumber == watchlist.currentSeason && episode.episodeNumber <= watchlist.currentEpisode)
                                    ),
                            onWatchedToggle = {
                                if (watchlist != null) {
                                    viewModel.updateTVProgress(tvShow.id, episode.seasonNumber, episode.episodeNumber)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            // Cast Carousel
            if (credits.cast.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text("Cast", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(credits.cast) { actor ->
                        CastCard(actor)
                    }
                }
            }

            // Recommendations
            if (recs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                Text("Recommendations", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recs) { item ->
                        SearchResultItemCard(item) {
                            onNavigateToDetails(item.id, item.mediaType == "movie")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EpisodeRow(episode: Episode, isWatched: Boolean, onWatchedToggle: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Episode ${episode.episodeNumber}: ${episode.name}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = episode.overview,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Air Date: ${episode.airDate ?: "N/A"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(onClick = onWatchedToggle) {
                Icon(
                    imageVector = if (isWatched) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Watched",
                    tint = if (isWatched) MaterialTheme.colorScheme.primary else Color.Gray,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun CastCard(actor: CastMember) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(80.dp)
    ) {
        AsyncImage(
            model = actor.profilePath ?: "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150",
            contentDescription = actor.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(30.dp))
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = actor.name,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Text(
            text = actor.character,
            fontSize = 10.sp,
            color = Color.Gray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
