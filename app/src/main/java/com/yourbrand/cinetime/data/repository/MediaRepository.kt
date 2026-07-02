package com.yourbrand.cinetime.data.repository

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.yourbrand.cinetime.BuildConfig
import com.yourbrand.cinetime.data.local.*
import com.yourbrand.cinetime.data.model.*
import com.yourbrand.cinetime.data.remote.GeminiMovieGenerator
import com.yourbrand.cinetime.data.remote.SearchResultItem
import com.yourbrand.cinetime.data.remote.TmdbApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class MediaRepository(
    private val watchlistDao: WatchlistDao,
    private val cachedContentDao: CachedContentDao,
    private val recentSearchDao: RecentSearchDao,
    private val preferencesManager: PreferencesManager,
    context: Context
) {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    private val tmdbRetrofit: TmdbApiService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.themoviedb.org/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        retrofit.create(TmdbApiService::class.java)
    }

    // Expose flows for watchlist and searches
    val watchlistFlow: Flow<List<WatchlistItem>> = watchlistDao.getAllItems()
    val recentSearchesFlow: Flow<List<RecentSearch>> = recentSearchDao.getRecentSearches()

    fun getWatchlistItemFlow(id: String): Flow<WatchlistItem?> = watchlistDao.getItemByIdFlow(id)

    // Helper to get active keys
    private suspend fun getTmdbKey(): String = preferencesManager.tmdbApiKeyFlow.first()
    private fun getGeminiKey(): String = BuildConfig.GEMINI_API_KEY

    private fun getGeminiGenerator(): GeminiMovieGenerator? {
        val key = getGeminiKey()
        return if (key.isNotBlank() && key != "MY_GEMINI_API_KEY") GeminiMovieGenerator(key) else null
    }

    // --- Discover Movies / TV Lists ---
    suspend fun getTrendingMovies(): List<Movie> = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext tmdbRetrofit.getTrendingMovies(key).results
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        PreseededLibrary.movies
    }

    suspend fun getPopularMovies(): List<Movie> = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext tmdbRetrofit.getPopularMovies(key).results
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        PreseededLibrary.movies
    }

    suspend fun getPopularTVShows(): List<TVShow> = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext tmdbRetrofit.getPopularTVShows(key).results
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        PreseededLibrary.tvShows
    }

    suspend fun getTopRatedMovies(): List<Movie> = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext tmdbRetrofit.getTopRatedMovies(key).results
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        PreseededLibrary.movies.reversed()
    }

    suspend fun getUpcomingMovies(): List<Movie> = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext tmdbRetrofit.getUpcomingMovies(key).results
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        PreseededLibrary.movies
    }

    suspend fun getNowPlayingMovies(): List<Movie> = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext tmdbRetrofit.getNowPlayingMovies(key).results
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        PreseededLibrary.movies
    }

    // --- Details & Caching ---
    suspend fun getMovieDetails(id: Int): Movie = withContext(Dispatchers.IO) {
        val cacheId = "movie_$id"
        // Try Room Cache first (Offline support requirement)
        val cached = cachedContentDao.getCacheById(cacheId)
        if (cached != null) {
            try {
                moshi.adapter(Movie::class.java).fromJson(cached.json)?.let { return@withContext it }
            } catch (e: Exception) { e.printStackTrace() }
        }

        // Live fetch
        val key = getTmdbKey()
        var movie: Movie? = null
        if (key.isNotBlank()) {
            try {
                movie = tmdbRetrofit.getMovieDetails(id, key)
            } catch (e: Exception) { e.printStackTrace() }
        }

        if (movie == null) {
            // Find in preseeded
            movie = PreseededLibrary.movies.find { it.id == id }
        }

        if (movie == null) {
            // Try Gemini
            val gemini = getGeminiGenerator()
            if (gemini != null) {
                movie = gemini.generateMovie("Movie ID $id")
            }
        }

        // Ultimate fallback so the UI never crashes
        if (movie == null) {
            movie = Movie(
                id = id,
                title = "Unknown Movie",
                originalTitle = "Unknown",
                posterPath = null,
                backdropPath = null,
                overview = "Details currently unavailable.",
                genres = emptyList(),
                runtime = 0,
                releaseDate = "",
                status = "Unknown",
                voteAverage = 0.0,
                voteCount = 0,
                popularity = 0.0,
                imdbId = "",
                homepage = null,
                productionCompanies = emptyList(),
                spokenLanguages = emptyList(),
                productionCountries = emptyList()
            )
        }

        // Save Cache
        try {
            val json = moshi.adapter(Movie::class.java).toJson(movie)
            cachedContentDao.insertCache(CachedContent(cacheId, "MOVIE", json, System.currentTimeMillis()))
        } catch (e: Exception) { e.printStackTrace() }

        movie
    }

    suspend fun getTVShowDetails(id: Int): TVShow = withContext(Dispatchers.IO) {
        val cacheId = "tv_$id"
        // Try Room Cache
        val cached = cachedContentDao.getCacheById(cacheId)
        if (cached != null) {
            try {
                moshi.adapter(TVShow::class.java).fromJson(cached.json)?.let { return@withContext it }
            } catch (e: Exception) { e.printStackTrace() }
        }

        val key = getTmdbKey()
        var tvShow: TVShow? = null
        if (key.isNotBlank()) {
            try {
                tvShow = tmdbRetrofit.getTVShowDetails(id, key)
            } catch (e: Exception) { e.printStackTrace() }
        }

        if (tvShow == null) {
            tvShow = PreseededLibrary.tvShows.find { it.id == id }
        }

        if (tvShow == null) {
            val gemini = getGeminiGenerator()
            if (gemini != null) {
                tvShow = gemini.generateTVShow("TV Show ID $id")
            }
        }

        if (tvShow == null) {
            tvShow = TVShow(
                id = id,
                name = "Unknown TV Show",
                originalName = "Unknown",
                posterPath = null,
                backdropPath = null,
                overview = "Details currently unavailable.",
                genres = emptyList(),
                firstAirDate = "",
                status = "Unknown",
                voteAverage = 0.0,
                voteCount = 0,
                popularity = 0.0,
                seasons = emptyList(),
                numberOfSeasons = 0,
                numberOfEpisodes = 0
            )
        }

        // Cache
        try {
            val json = moshi.adapter(TVShow::class.java).toJson(tvShow)
            cachedContentDao.insertCache(CachedContent(cacheId, "TV", json, System.currentTimeMillis()))
        } catch (e: Exception) { e.printStackTrace() }

        tvShow
    }

    suspend fun getCredits(id: Int, isMovie: Boolean): Credits = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext if (isMovie) {
                    tmdbRetrofit.getMovieCredits(id, key)
                } else {
                    tmdbRetrofit.getTVShowCredits(id, key)
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        PreseededLibrary.getCredits(id, isMovie)
    }

    suspend fun getVideos(id: Int, isMovie: Boolean): VideoResults = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext if (isMovie) {
                    tmdbRetrofit.getMovieVideos(id, key)
                } else {
                    tmdbRetrofit.getTVShowVideos(id, key)
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        PreseededLibrary.getVideos(id, isMovie)
    }

    suspend fun getRecommendations(id: Int, isMovie: Boolean): List<SearchResultItem> = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                if (isMovie) {
                    return@withContext tmdbRetrofit.getMovieRecommendations(id, key).results.map {
                        SearchResultItem(it.id, "movie", null, it.title, it.posterPath, null, null, it.overview)
                    }
                } else {
                    return@withContext tmdbRetrofit.getTVShowRecommendations(id, key).results.map {
                        SearchResultItem(it.id, "tv", it.name, null, it.posterPath, null, null, it.overview)
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        if (isMovie) {
            PreseededLibrary.movies.filter { it.id != id }.map {
                SearchResultItem(it.id, "movie", null, it.title, it.posterPath, null, null, it.overview)
            }
        } else {
            PreseededLibrary.tvShows.filter { it.id != id }.map {
                SearchResultItem(it.id, "tv", it.name, null, it.posterPath, null, null, it.overview)
            }
        }
    }

    suspend fun getSimilarTitles(id: Int, isMovie: Boolean): List<SearchResultItem> = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                if (isMovie) {
                    return@withContext tmdbRetrofit.getMovieSimilar(id, key).results.map {
                        SearchResultItem(it.id, "movie", null, it.title, it.posterPath, null, null, it.overview)
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        getRecommendations(id, isMovie)
    }

    suspend fun getSeasonDetails(tvId: Int, seasonNumber: Int): Season = withContext(Dispatchers.IO) {
        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext tmdbRetrofit.getSeasonDetails(tvId, seasonNumber, key)
            } catch (e: Exception) { e.printStackTrace() }
        }
        val tv = PreseededLibrary.tvShows.find { it.id == tvId }
        val season = tv?.seasons?.find { it.seasonNumber == seasonNumber }
        season ?: Season(id = 9990 + seasonNumber, name = "Season $seasonNumber", seasonNumber = seasonNumber, episodeCount = 0, airDate = "", posterPath = null, episodes = emptyList())
    }

    // --- Search with Multi-Fallback ---
    suspend fun searchMulti(query: String): List<SearchResultItem> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        recentSearchDao.insertSearch(RecentSearch(query, System.currentTimeMillis()))

        val key = getTmdbKey()
        if (key.isNotBlank()) {
            try {
                return@withContext tmdbRetrofit.searchMulti(key, query).results
            } catch (e: Exception) { e.printStackTrace() }
        }

        // Try Gemini Generator
        val gemini = getGeminiGenerator()
        if (gemini != null) {
            val results = gemini.generateSearchResults(query)
            if (results.isNotEmpty()) {
                return@withContext results
            }
        }

        // Offline pre-seeded query fallback
        val results = mutableListOf<SearchResultItem>()
        PreseededLibrary.movies.filter { it.title.contains(query, ignoreCase = true) }.forEach {
            results.add(SearchResultItem(it.id, "movie", null, it.title, it.posterPath, null, null, it.overview))
        }
        PreseededLibrary.tvShows.filter { it.name.contains(query, ignoreCase = true) }.forEach {
            results.add(SearchResultItem(it.id, "tv", it.name, null, it.posterPath, null, null, it.overview))
        }
        results
    }

    // --- Watchlist Action Operations ---
    suspend fun addToWatchlist(
        tmdbId: Int,
        title: String,
        posterPath: String?,
        backdropPath: String?,
        isMovie: Boolean,
        status: String = "WATCHLIST"
    ) = withContext(Dispatchers.IO) {
        val id = if (isMovie) "movie_$tmdbId" else "tv_$tmdbId"
        val existing = watchlistDao.getItemById(id)
        
        var totalSeasons = 1
        var totalEpisodes = 1
        if (!isMovie) {
            val details = getTVShowDetails(tmdbId)
            totalSeasons = details.numberOfSeasons ?: 1
            totalEpisodes = details.numberOfEpisodes ?: 1
        }

        val item = WatchlistItem(
            id = id,
            tmdbId = tmdbId,
            imdbId = if (isMovie) getMovieDetails(tmdbId).imdbId else getTVShowDetails(tmdbId).imdbId,
            title = title,
            posterPath = posterPath,
            backdropPath = backdropPath,
            isMovie = isMovie,
            status = status,
            isFavorite = existing?.isFavorite ?: false,
            rating = existing?.rating,
            watchedDate = if (isMovie && status == "COMPLETED") System.currentTimeMillis() else existing?.watchedDate,
            currentSeason = existing?.currentSeason ?: 1,
            currentEpisode = existing?.currentEpisode ?: 1,
            totalSeasons = totalSeasons,
            totalEpisodes = totalEpisodes,
            episodesWatchedCount = existing?.episodesWatchedCount ?: 0,
            lastWatchedTime = System.currentTimeMillis()
        )
        watchlistDao.insertItem(item)
    }

    suspend fun updateWatchlistItem(item: WatchlistItem) = withContext(Dispatchers.IO) {
        watchlistDao.insertItem(item.copy(lastWatchedTime = System.currentTimeMillis()))
    }

    suspend fun removeFromWatchlist(id: String) = withContext(Dispatchers.IO) {
        watchlistDao.deleteItemById(id)
    }

    suspend fun clearWatchlist() = withContext(Dispatchers.IO) {
        watchlistDao.clearAll()
    }

    suspend fun toggleFavorite(id: String) = withContext(Dispatchers.IO) {
        val existing = watchlistDao.getItemById(id)
        if (existing != null) {
            watchlistDao.insertItem(existing.copy(isFavorite = !existing.isFavorite, lastWatchedTime = System.currentTimeMillis()))
        }
    }

    suspend fun rateItem(id: String, rating: Int) = withContext(Dispatchers.IO) {
        val existing = watchlistDao.getItemById(id)
        if (existing != null) {
            watchlistDao.insertItem(existing.copy(rating = rating, lastWatchedTime = System.currentTimeMillis()))
        }
    }

    suspend fun deleteRecentSearch(query: String) = withContext(Dispatchers.IO) {
        recentSearchDao.deleteSearch(query)
    }

    suspend fun clearRecentSearches() = withContext(Dispatchers.IO) {
        recentSearchDao.clearSearches()
    }

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        cachedContentDao.clearAllCache()
    }
}
