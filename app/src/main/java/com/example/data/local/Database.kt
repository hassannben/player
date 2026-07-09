package com.example.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface XtreamAccountDao {
    @Query("SELECT * FROM xtream_accounts ORDER BY lastActive DESC")
    fun getAllAccounts(): Flow<List<XtreamAccount>>

    @Query("SELECT * FROM xtream_accounts WHERE id = :id")
    suspend fun getAccountById(id: Int): XtreamAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: XtreamAccount): Long

    @Delete
    suspend fun deleteAccount(account: XtreamAccount)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_items WHERE accountId = :accountId ORDER BY id DESC")
    fun getFavoritesForAccountAll(accountId: Int): Flow<List<FavoriteItem>>

    @Query("SELECT * FROM favorite_items WHERE accountId = :accountId AND streamType = :streamType ORDER BY id DESC")
    fun getFavoritesForAccount(accountId: Int, streamType: String): Flow<List<FavoriteItem>>

    @Query("SELECT * FROM favorite_items WHERE accountId = :accountId AND streamId = :streamId AND streamType = :streamType LIMIT 1")
    fun isFavorite(accountId: Int, streamId: Int, streamType: String): Flow<FavoriteItem?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(item: FavoriteItem)

    @Query("DELETE FROM favorite_items WHERE accountId = :accountId AND streamId = :streamId AND streamType = :streamType")
    suspend fun deleteFavorite(accountId: Int, streamId: Int, streamType: String)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history WHERE accountId = :accountId ORDER BY lastWatched DESC LIMIT 50")
    fun getHistoryForAccount(accountId: Int): Flow<List<WatchHistoryItem>>

    @Query("SELECT * FROM watch_history WHERE accountId = :accountId AND streamId = :streamId AND streamType = :streamType LIMIT 1")
    suspend fun getHistoryItem(accountId: Int, streamId: Int, streamType: String): WatchHistoryItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: WatchHistoryItem)

    @Query("DELETE FROM watch_history WHERE accountId = :accountId AND streamId = :streamId AND streamType = :streamType")
    suspend fun deleteHistoryItem(accountId: Int, streamId: Int, streamType: String)

    @Query("DELETE FROM watch_history WHERE accountId = :accountId")
    suspend fun clearHistoryForAccount(accountId: Int)
}

@Database(
    entities = [XtreamAccount::class, FavoriteItem::class, WatchHistoryItem::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): XtreamAccountDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun watchHistoryDao(): WatchHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "xtream_player_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
