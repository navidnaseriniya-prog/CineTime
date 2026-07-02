package com.yourbrand.cinetime.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist_items ORDER BY lastWatchedTime DESC")
    fun getAllItems(): Flow<List<WatchlistItem>>

    @Query("SELECT * FROM watchlist_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: String): WatchlistItem?

    @Query("SELECT * FROM watchlist_items WHERE id = :id LIMIT 1")
    fun getItemByIdFlow(id: String): Flow<WatchlistItem?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: WatchlistItem)

    @Query("DELETE FROM watchlist_items WHERE id = :id")
    suspend fun deleteItemById(id: String)

    @Query("DELETE FROM watchlist_items")
    suspend fun clearAll()
}

@Dao
interface CachedContentDao {
    @Query("SELECT * FROM cached_content WHERE id = :id LIMIT 1")
    suspend fun getCacheById(id: String): CachedContent?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCache(cache: CachedContent)

    @Query("DELETE FROM cached_content")
    suspend fun clearAllCache()
}

@Dao
interface RecentSearchDao {
    @Query("SELECT * FROM recent_searches ORDER BY timestamp DESC LIMIT 15")
    fun getRecentSearches(): Flow<List<RecentSearch>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(search: RecentSearch)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteSearch(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearSearches()
}
