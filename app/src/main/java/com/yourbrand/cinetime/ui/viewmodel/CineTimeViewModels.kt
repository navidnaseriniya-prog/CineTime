package com.yourbrand.cinetime.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yourbrand.cinetime.data.local.RecentSearch
import com.yourbrand.cinetime.data.local.WatchlistItem
import com.yourbrand.cinetime.data.model.*
import com.yourbrand.cinetime.data.remote.SearchResultItem
import com.yourbrand.cinetime.data.repository.MediaRepository
import com.yourbrand.cinetime.data.local.PreferencesManager
import com.yourbrand.cinetime.data.importexport.TvTimeImporter
import com.yourbrand.cinetime.data.importexport.ImportReport
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// Simple generic ViewModelProvider.Factory for manual DI without Hilt plugin friction
class ViewModelFactory(
    private val mediaRepository: MediaRepository,
    private val preferencesManager: PreferencesManager,
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> {
                HomeViewModel(mediaRepository) as T
            }
            modelClass.isAssignableFrom(SearchViewModel::class.java) -> {
                SearchViewModel(mediaRepository) as T
            }
            modelClass.isAssignableFrom(DetailsViewModel::class.java) -> {
                DetailsViewModel(mediaRepository) as T
            }
            modelClass.isAssignableFrom(ProfileViewModel::class.java) -> {
                ProfileViewModel(mediaRepository) as T
            }
            modelClass.isAssignableFrom(ImportViewModel::class.java) -> {
                ImportViewModel(mediaRepository, context) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(preferencesManager, mediaRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

// --- HOME VIEW MODEL ---
class HomeViewModel(private val repository: MediaRepository) : ViewModel() {
    private val _trendingMovies = MutableStateFlow<List<Movie>>(emptyList())
    val trendingMovies = _trendingMovies.asStateFlow()

    private val _popularMovies = MutableStateFlow<List<Movie>>(emptyList())
    val popularMovies = _popularMovies.asStateFlow()

    private val _popularTVShows = MutableStateFlow<List<TVShow>>(emptyList())
    val popularTVShows = _popularTVShows.asStateFlow()

    private val _topRatedMovies = MutableStateFlow<List<Movie>>(emptyList())
    val topRatedMovies = _topRatedMovies.asStateFlow()

    private val _upcomingMovies = MutableStateFlow<List<Movie>>(emptyList())
    val upcomingMovies = _upcomingMovies.asStateFlow()

    private val _nowPlayingMovies = MutableStateFlow<List<Movie>>(emptyList())
    val nowPlayingMovies = _nowPlayingMovies.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    val watchlistItems: StateFlow<List<WatchlistItem>> = repository.watchlistFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Continue Watching filter: Series marked as WATCHING or movies marked as WATCHING
    val continueWatching: StateFlow<List<WatchlistItem>> = watchlistItems.map { items ->
        items.filter { it.status == "WATCHING" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recently Viewed / Interacted list
    val recentlyViewed: StateFlow<List<WatchlistItem>> = watchlistItems.map { items ->
        items.take(10)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recommendations based on watch history
    val recommendations: StateFlow<List<SearchResultItem>> = watchlistItems.map { items ->
        if (items.isEmpty()) emptyList() else {
            val mostRecent = items.first()
            repository.getRecommendations(mostRecent.tmdbId, mostRecent.isMovie).take(8)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                _trendingMovies.value = repository.getTrendingMovies()
                _popularMovies.value = repository.getPopularMovies()
                _popularTVShows.value = repository.getPopularTVShows()
                _topRatedMovies.value = repository.getTopRatedMovies()
                _upcomingMovies.value = repository.getUpcomingMovies()
                _nowPlayingMovies.value = repository.getNowPlayingMovies()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }
}

// --- SEARCH VIEW MODEL ---
sealed interface SearchUiState {
    object Idle : SearchUiState
    object Loading : SearchUiState
    data class Success(val results: List<SearchResultItem>) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

class SearchViewModel(private val repository: MediaRepository) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()

    private val _searchUiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val searchUiState = _searchUiState.asStateFlow()

    val recentSearches: StateFlow<List<RecentSearch>> = repository.recentSearchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filter values
    private val _selectedGenre = MutableStateFlow<String?>(null)
    val selectedGenre = _selectedGenre.asStateFlow()

    private val _selectedYear = MutableStateFlow<String?>(null)
    val selectedYear = _selectedYear.asStateFlow()

    private val _selectedSort = MutableStateFlow("Most Popular") // Newest, Oldest, Highest Rated, Most Popular
    val selectedSort = _selectedSort.asStateFlow()

    fun setQuery(q: String) {
        _query.value = q
        if (q.isBlank()) {
            _searchUiState.value = SearchUiState.Idle
        }
    }

    fun search() {
        val currentQuery = _query.value
        if (currentQuery.isBlank()) return

        viewModelScope.launch {
            _searchUiState.value = SearchUiState.Loading
            try {
                val results = repository.searchMulti(currentQuery)
                if (results.isEmpty()) {
                    _searchUiState.value = SearchUiState.Error("No titles found matching '$currentQuery'")
                } else {
                    _searchUiState.value = SearchUiState.Success(applyFiltersAndSort(results))
                }
            } catch (e: Exception) {
                _searchUiState.value = SearchUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }

    private fun applyFiltersAndSort(results: List<SearchResultItem>): List<SearchResultItem> {
        var filtered = results

        // Simple mock filtering based on parameters
        _selectedGenre.value?.let { genre ->
            filtered = filtered.filter { it.overview?.contains(genre, ignoreCase = true) == true }
        }

        // Simple mock sort
        return when (_selectedSort.value) {
            "Highest Rated" -> filtered.sortedByDescending { it.id % 10 } // mock rating metric
            "Newest" -> filtered.sortedByDescending { it.id }
            "Oldest" -> filtered.sortedBy { it.id }
            else -> filtered // Most Popular
        }
    }

    fun selectGenre(genre: String?) {
        _selectedGenre.value = genre
        search()
    }

    fun selectYear(year: String?) {
        _selectedYear.value = year
        search()
    }

    fun selectSort(sort: String) {
        _selectedSort.value = sort
        search()
    }

    fun deleteRecentSearch(q: String) {
        viewModelScope.launch { repository.deleteRecentSearch(q) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { repository.clearRecentSearches() }
    }
}

// --- DETAILS VIEW MODEL ---
sealed interface DetailUiState {
    object Loading : DetailUiState
    data class MovieSuccess(
        val movie: Movie,
        val credits: Credits,
        val videos: VideoResults,
        val recommendations: List<SearchResultItem>,
        val similar: List<SearchResultItem>
    ) : DetailUiState
    data class TVSuccess(
        val tvShow: TVShow,
        val credits: Credits,
        val videos: VideoResults,
        val recommendations: List<SearchResultItem>
    ) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

class DetailsViewModel(private val repository: MediaRepository) : ViewModel() {
    private val _detailState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val detailState = _detailState.asStateFlow()

    private val _watchlistStatus = MutableStateFlow<WatchlistItem?>(null)
    val watchlistStatus = _watchlistStatus.asStateFlow()

    private var currentJob: kotlinx.coroutines.Job? = null

    fun loadDetails(id: Int, isMovie: Boolean) {
        currentJob?.cancel()
        _detailState.value = DetailUiState.Loading
        _watchlistStatus.value = null

        // Collect local watchlist state in real-time
        viewModelScope.launch {
            val dbId = if (isMovie) "movie_$id" else "tv_$id"
            repository.getWatchlistItemFlow(dbId).collect {
                _watchlistStatus.value = it
            }
        }

        currentJob = viewModelScope.launch {
            try {
                if (isMovie) {
                    val movie = repository.getMovieDetails(id)
                    val credits = repository.getCredits(id, true)
                    val videos = repository.getVideos(id, true)
                    val recs = repository.getRecommendations(id, true)
                    val similar = repository.getSimilarTitles(id, true)
                    _detailState.value = DetailUiState.MovieSuccess(movie, credits, videos, recs, similar)
                } else {
                    val tvShow = repository.getTVShowDetails(id)
                    val credits = repository.getCredits(id, false)
                    val videos = repository.getVideos(id, false)
                    val recs = repository.getRecommendations(id, false)
                    _detailState.value = DetailUiState.TVSuccess(tvShow, credits, videos, recs)
                }
            } catch (e: Exception) {
                _detailState.value = DetailUiState.Error(e.message ?: "Failed to load details.")
            }
        }
    }

    fun toggleWatchlist(tmdbId: Int, title: String, poster: String?, backdrop: String?, isMovie: Boolean) {
        viewModelScope.launch {
            val id = if (isMovie) "movie_$tmdbId" else "tv_$tmdbId"
            val existing = _watchlistStatus.value
            if (existing != null) {
                repository.removeFromWatchlist(id)
            } else {
                repository.addToWatchlist(tmdbId, title, poster, backdrop, isMovie, "WATCHLIST")
            }
        }
    }

    fun updateStatus(tmdbId: Int, title: String, poster: String?, backdrop: String?, isMovie: Boolean, status: String) {
        viewModelScope.launch {
            val id = if (isMovie) "movie_$tmdbId" else "tv_$tmdbId"
            val existing = _watchlistStatus.value
            if (existing != null) {
                repository.updateWatchlistItem(existing.copy(status = status))
            } else {
                repository.addToWatchlist(tmdbId, title, poster, backdrop, isMovie, status)
            }
        }
    }

    fun toggleFavorite(tmdbId: Int, title: String, poster: String?, backdrop: String?, isMovie: Boolean) {
        viewModelScope.launch {
            val id = if (isMovie) "movie_$tmdbId" else "tv_$tmdbId"
            val existing = _watchlistStatus.value
            if (existing != null) {
                repository.toggleFavorite(id)
            } else {
                repository.addToWatchlist(tmdbId, title, poster, backdrop, isMovie, "NONE")
                repository.toggleFavorite(id)
            }
        }
    }

    fun rate(tmdbId: Int, title: String, poster: String?, backdrop: String?, isMovie: Boolean, rating: Int) {
        viewModelScope.launch {
            val id = if (isMovie) "movie_$tmdbId" else "tv_$tmdbId"
            val existing = _watchlistStatus.value
            if (existing != null) {
                repository.rateItem(id, rating)
            } else {
                repository.addToWatchlist(tmdbId, title, poster, backdrop, isMovie, "NONE")
                repository.rateItem(id, rating)
            }
        }
    }

    fun updateTVProgress(tvId: Int, currentSeason: Int, currentEpisode: Int) {
        viewModelScope.launch {
            val id = "tv_$tvId"
            val existing = _watchlistStatus.value
            if (existing != null) {
                // Calculate progress count (mock episode watched count)
                val episodesWatched = ((currentSeason - 1) * 8) + currentEpisode // assumes avg 8 eps per season
                repository.updateWatchlistItem(
                    existing.copy(
                        currentSeason = currentSeason,
                        currentEpisode = currentEpisode,
                        episodesWatchedCount = episodesWatched,
                        lastWatchedTime = System.currentTimeMillis()
                    )
                )
            }
        }
    }
}

// --- PROFILE VIEW MODEL ---
data class ProfileStats(
    val moviesCount: Int,
    val episodesCount: Int,
    val hoursCount: Double,
    val favoritesCount: Int,
    val watchlistCount: Int,
    val completedCount: Int,
    val watchingCount: Int
)

class ProfileViewModel(private val repository: MediaRepository) : ViewModel() {
    val stats: StateFlow<ProfileStats> = repository.watchlistFlow.map { items ->
        val movies = items.count { it.isMovie && it.status == "COMPLETED" }
        val episodes = items.filter { !it.isMovie }.sumOf { it.episodesWatchedCount }
        
        // Movie = 2 hrs, TV Episode = 45 mins
        val hours = (movies * 2.0) + (episodes * 0.75)
        
        val favorites = items.count { it.isFavorite }
        val watchlist = items.count { it.status == "WATCHLIST" }
        val completed = items.count { !it.isMovie && it.status == "COMPLETED" }
        val watching = items.count { it.status == "WATCHING" }

        ProfileStats(movies, episodes, hours, favorites, watchlist, completed, watching)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ProfileStats(0, 0, 0.0, 0, 0, 0, 0)
    )

    val favoriteItems: StateFlow<List<WatchlistItem>> = repository.watchlistFlow.map { items ->
        items.filter { it.isFavorite }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedSeries: StateFlow<List<WatchlistItem>> = repository.watchlistFlow.map { items ->
        items.filter { !it.isMovie && it.status == "COMPLETED" }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

// --- IMPORT VIEW MODEL ---
sealed interface ImportUiState {
    object Idle : ImportUiState
    object Parsing : ImportUiState
    data class Validated(val report: ImportReport) : ImportUiState
    data class Success(val summary: com.yourbrand.cinetime.data.importexport.ImportSummary) : ImportUiState
    data class Error(val message: String) : ImportUiState
}

class ImportViewModel(
    private val repository: MediaRepository,
    context: Context
) : ViewModel() {
    private val importer = TvTimeImporter(repository, context)

    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val importState = _importState.asStateFlow()

    fun handleBackupImport(rawContent: String) {
        _importState.value = ImportUiState.Parsing
        viewModelScope.launch {
            try {
                val genericItems = importer.validateAndParseBackup(rawContent)
                if (genericItems == null) {
                    _importState.value = ImportUiState.Error("Unsupported or invalid TV Time backup format. Ensure valid JSON or CSV.")
                } else {
                    val preview = importer.analyzeAndPreview(genericItems)
                    _importState.value = ImportUiState.Validated(preview)
                }
            } catch (e: Exception) {
                _importState.value = ImportUiState.Error("Parsing failed: ${e.message}")
            }
        }
    }

    fun handleFileImport(uri: android.net.Uri) {
        _importState.value = ImportUiState.Parsing
        viewModelScope.launch {
            try {
                val rawContent = importer.readUriContent(uri)
                if (rawContent.isBlank()) {
                    _importState.value = ImportUiState.Error("The selected file is empty or could not be read.")
                    return@launch
                }
                val genericItems = importer.validateAndParseBackup(rawContent)
                if (genericItems == null) {
                    _importState.value = ImportUiState.Error("Unsupported or invalid TV Time format. Ensure valid JSON or CSV with headers.")
                } else {
                    val preview = importer.analyzeAndPreview(genericItems)
                    _importState.value = ImportUiState.Validated(preview)
                }
            } catch (e: Exception) {
                _importState.value = ImportUiState.Error("Failed to read file: ${e.message}")
            }
        }
    }

    fun updateItemMatch(index: Int, selectedMatchId: Int) {
        val currentState = _importState.value
        if (currentState is ImportUiState.Validated) {
            val updatedDetails = currentState.report.details.toMutableList()
            if (index in updatedDetails.indices) {
                val detail = updatedDetails[index]
                updatedDetails[index] = detail.copy(selectedMatchId = selectedMatchId)
                val updatedReport = currentState.report.copy(details = updatedDetails)
                _importState.value = ImportUiState.Validated(updatedReport)
            }
        }
    }

    fun executeImport(report: ImportReport, mergeMode: Boolean) {
        viewModelScope.launch {
            _importState.value = ImportUiState.Parsing
            try {
                val summary = importer.executeImport(report, mergeMode)
                _importState.value = ImportUiState.Success(summary)
            } catch (e: Exception) {
                _importState.value = ImportUiState.Error("Import failed: ${e.message}")
            }
        }
    }

    fun resetState() {
        _importState.value = ImportUiState.Idle
    }
}

// --- SETTINGS VIEW MODEL ---
class SettingsViewModel(
    private val preferencesManager: PreferencesManager,
    private val repository: MediaRepository
) : ViewModel() {
    val darkMode = preferencesManager.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "dark")

    val dynamicColors = preferencesManager.dynamicColorsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val notificationsEnabled = preferencesManager.notificationsEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val tmdbApiKey = preferencesManager.tmdbApiKeyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun setDarkMode(mode: String) {
        viewModelScope.launch { preferencesManager.setDarkMode(mode) }
    }

    fun setDynamicColors(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setDynamicColors(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setNotificationsEnabled(enabled) }
    }

    fun setTmdbApiKey(key: String) {
        viewModelScope.launch { preferencesManager.setTmdbApiKey(key) }
    }

    fun clearCache() {
        viewModelScope.launch { repository.clearAllCache() }
    }
}
