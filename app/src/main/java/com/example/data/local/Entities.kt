package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "xtream_accounts")
data class XtreamAccount(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val serverUrl: String,
    val username: String,
    val password: String,
    val label: String,
    val lastActive: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_items")
data class FavoriteItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val accountId: Int,
    val streamId: Int,
    val name: String,
    val streamType: String, // "live", "movie", "series"
    val logoUrl: String? = null,
    val categoryId: String? = null
)

@Entity(tableName = "watch_history")
data class WatchHistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val accountId: Int,
    val streamId: Int,
    val name: String,
    val streamType: String, // "live", "movie", "series"
    val logoUrl: String? = null,
    val categoryId: String? = null,
    val lastWatched: Long = System.currentTimeMillis(),
    val position: Long = 0,
    val duration: Long = 0
)
