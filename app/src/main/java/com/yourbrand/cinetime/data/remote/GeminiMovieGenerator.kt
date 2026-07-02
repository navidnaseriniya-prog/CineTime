package com.yourbrand.cinetime.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.yourbrand.cinetime.BuildConfig
import com.yourbrand.cinetime.data.model.Movie
import com.yourbrand.cinetime.data.model.TVShow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiConfig? = null,
    val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent?
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

class GeminiMovieGenerator(private val geminiApiKey: String) {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val apiService: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }

    suspend fun generateMovie(title: String): Movie? = withContext(Dispatchers.IO) {
        if (geminiApiKey.isBlank()) return@withContext null

        val prompt = """
            Generate detailed movie information for a movie titled "$title".
            Return a single JSON object matching this structure:
            {
              "id": 999123,
              "title": "Movie Title",
              "original_title": "Original Title",
              "poster_path": "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
              "backdrop_path": "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=1000",
              "overview": "Overview of the movie...",
              "genres": [{"id": 1, "name": "Action"}],
              "runtime": 120,
              "release_date": "2026-06-01",
              "status": "Released",
              "vote_average": 7.8,
              "vote_count": 1250,
              "popularity": 450.5,
              "imdb_id": "tt1234567",
              "homepage": "https://example.com",
              "production_companies": [{"id": 1, "name": "Warner Bros. Pictures", "logo_path": null, "origin_country": "US"}],
              "spoken_languages": [{"english_name": "English", "name": "English"}],
              "production_countries": [{"iso_3166_1": "US", "name": "United States"}]
            }
            Do not enclose in markdown. Return raw JSON. Use realistic data. If poster_path and backdrop_path are generated, use high-quality cinematic placeholder URLs from Unsplash (related to movies or cinematic scenes).
        """.trimIndent()

        try {
            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                generationConfig = GeminiConfig(responseMimeType = "application/json", temperature = 0.2f)
            )
            val response = apiService.generateContent(geminiApiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: return@withContext null
            
            moshi.adapter(Movie::class.java).fromJson(jsonText)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun generateTVShow(title: String): TVShow? = withContext(Dispatchers.IO) {
        if (geminiApiKey.isBlank()) return@withContext null

        val prompt = """
            Generate detailed TV show information for a TV show titled "$title".
            Return a single JSON object matching this structure:
            {
              "id": 999456,
              "name": "TV Show Name",
              "original_name": "Original Name",
              "poster_path": "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
              "backdrop_path": "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=1000",
              "overview": "Overview of the TV show...",
              "genres": [{"id": 18, "name": "Drama"}],
              "first_air_date": "2025-01-15",
              "status": "Returning Series",
              "vote_average": 8.5,
              "vote_count": 920,
              "popularity": 320.4,
              "imdb_id": "tt2345678",
              "number_of_seasons": 2,
              "number_of_episodes": 16,
              "homepage": "https://example.com",
              "seasons": [
                {
                  "id": 101,
                  "name": "Season 1",
                  "season_number": 1,
                  "episode_count": 8,
                  "air_date": "2025-01-15",
                  "poster_path": "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
                  "episodes": [
                    {
                      "id": 1001,
                      "name": "Episode 1: Pilot",
                      "overview": "The pilot episode of this drama...",
                      "episode_number": 1,
                      "season_number": 1,
                      "air_date": "2025-01-15",
                      "still_path": "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
                      "vote_average": 8.0
                    }
                  ]
                }
              ]
            }
            Ensure you include episodes with all fields for each season in 'seasons' list. Use realistic data. Return raw JSON without markdown formatting.
        """.trimIndent()

        try {
            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                generationConfig = GeminiConfig(responseMimeType = "application/json", temperature = 0.2f)
            )
            val response = apiService.generateContent(geminiApiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: return@withContext null
            
            moshi.adapter(TVShow::class.java).fromJson(jsonText)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun generateSearchResults(query: String): List<SearchResultItem> = withContext(Dispatchers.IO) {
        if (geminiApiKey.isBlank()) return@withContext emptyList()

        val prompt = """
            Create 5 cinematic search results (movies or TV shows) matching the query "$query".
            Return a JSON array of objects matching this exact structure:
            [
              {
                "id": 999001,
                "media_type": "movie",
                "title": "Movie Title",
                "name": null,
                "poster_path": "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
                "profile_path": null,
                "known_for_department": null,
                "overview": "Brief description..."
              },
              {
                "id": 999002,
                "media_type": "tv",
                "title": null,
                "name": "TV Show Title",
                "poster_path": "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=500",
                "profile_path": null,
                "known_for_department": null,
                "overview": "Brief description..."
              }
            ]
            Only return raw JSON, no markdown wrappers. Generate realistic names/titles related to "$query" that aren't already fully copyrighted if they're original, or real ones if they exist. Use high quality cinematic images from Unsplash.
        """.trimIndent()

        try {
            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
                generationConfig = GeminiConfig(responseMimeType = "application/json", temperature = 0.4f)
            )
            val response = apiService.generateContent(geminiApiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: return@withContext emptyList()
            
            val type = com.squareup.moshi.Types.newParameterizedType(List::class.java, SearchResultItem::class.java)
            moshi.adapter<List<SearchResultItem>>(type).fromJson(jsonText) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
