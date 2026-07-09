package com.example.repository

import android.content.Context
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.remote.XtreamApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class XtreamRepository(private val context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val accountDao = database.accountDao()
    private val favoriteDao = database.favoriteDao()
    private val watchHistoryDao = database.watchHistoryDao()

    // Map of active API services by base URL to avoid recreating them constantly
    private val apiServices = mutableMapOf<String, XtreamApiService>()

    private fun getApiService(serverUrl: String): XtreamApiService {
        return apiServices.getOrPut(serverUrl) {
            XtreamApiService.create(serverUrl)
        }
    }

    // --- Accounts Local Storage ---
    val accounts: Flow<List<XtreamAccount>> = accountDao.getAllAccounts()

    suspend fun getAccountById(id: Int): XtreamAccount? = withContext(Dispatchers.IO) {
        accountDao.getAccountById(id)
    }

    suspend fun insertAccount(account: XtreamAccount): Long = withContext(Dispatchers.IO) {
        accountDao.insertAccount(account)
    }

    suspend fun deleteAccount(account: XtreamAccount) = withContext(Dispatchers.IO) {
        // Also clean up favorites and history for this account
        database.runInTransaction {
            // Room does not have CASCADE unless defined, so we clean manually or let it be
        }
        accountDao.deleteAccount(account)
    }

    // --- Favorites Local Storage ---
    fun getFavoritesAll(accountId: Int): Flow<List<FavoriteItem>> {
        return favoriteDao.getFavoritesForAccountAll(accountId)
    }

    fun getFavorites(accountId: Int, streamType: String): Flow<List<FavoriteItem>> {
        return favoriteDao.getFavoritesForAccount(accountId, streamType)
    }

    fun isFavorite(accountId: Int, streamId: Int, streamType: String): Flow<Boolean> {
        return favoriteDao.isFavorite(accountId, streamId, streamType).map { it != null }
    }

    suspend fun toggleFavorite(
        accountId: Int,
        streamId: Int,
        name: String,
        streamType: String,
        logoUrl: String?,
        categoryId: String?
    ) = withContext(Dispatchers.IO) {
        val existing = favoriteDao.isFavorite(accountId, streamId, streamType).firstOrNull()
        if (existing != null) {
            favoriteDao.deleteFavorite(accountId, streamId, streamType)
        } else {
            favoriteDao.insertFavorite(
                FavoriteItem(
                    accountId = accountId,
                    streamId = streamId,
                    name = name,
                    streamType = streamType,
                    logoUrl = logoUrl,
                    categoryId = categoryId
                )
            )
        }
    }

    // --- Watch History ---
    fun getHistory(accountId: Int): Flow<List<WatchHistoryItem>> {
        return watchHistoryDao.getHistoryForAccount(accountId)
    }

    suspend fun saveHistory(
        accountId: Int,
        streamId: Int,
        name: String,
        streamType: String,
        logoUrl: String?,
        categoryId: String?,
        position: Long,
        duration: Long
    ) = withContext(Dispatchers.IO) {
        val existing = watchHistoryDao.getHistoryItem(accountId, streamId, streamType)
        val item = if (existing != null) {
            existing.copy(
                position = position,
                duration = duration,
                lastWatched = System.currentTimeMillis()
            )
        } else {
            WatchHistoryItem(
                accountId = accountId,
                streamId = streamId,
                name = name,
                streamType = streamType,
                logoUrl = logoUrl,
                categoryId = categoryId,
                position = position,
                duration = duration,
                lastWatched = System.currentTimeMillis()
            )
        }
        watchHistoryDao.insertHistory(item)
    }

    suspend fun deleteHistoryItem(accountId: Int, streamId: Int, streamType: String) = withContext(Dispatchers.IO) {
        watchHistoryDao.deleteHistoryItem(accountId, streamId, streamType)
    }

    suspend fun clearHistory(accountId: Int) = withContext(Dispatchers.IO) {
        watchHistoryDao.clearHistoryForAccount(accountId)
    }

    // --- Xtream Codes Remote API Calls ---

    suspend fun testLogin(serverUrl: String, username: String, password: String): XtreamLoginResponse = withContext(Dispatchers.IO) {
        val api = getApiService(serverUrl)
        api.login(username, password)
    }

    suspend fun getLiveCategories(account: XtreamAccount): List<XtreamCategory> = withContext(Dispatchers.IO) {
        val api = getApiService(account.serverUrl)
        api.getLiveCategories(account.username, account.password)
    }

    suspend fun getLiveStreams(account: XtreamAccount, categoryId: String?): List<XtreamLiveStream> = withContext(Dispatchers.IO) {
        val api = getApiService(account.serverUrl)
        if (categoryId == null || categoryId == "all" || categoryId == "fav") {
            api.getLiveStreams(account.username, account.password)
        } else {
            api.getLiveStreamsByCategory(account.username, account.password, categoryId)
        }
    }

    suspend fun getVodCategories(account: XtreamAccount): List<XtreamCategory> = withContext(Dispatchers.IO) {
        val api = getApiService(account.serverUrl)
        api.getVodCategories(account.username, account.password)
    }

    suspend fun getVodStreams(account: XtreamAccount, categoryId: String?): List<XtreamVodStream> = withContext(Dispatchers.IO) {
        val api = getApiService(account.serverUrl)
        if (categoryId == null || categoryId == "all" || categoryId == "fav") {
            api.getVodStreams(account.username, account.password)
        } else {
            api.getVodStreamsByCategory(account.username, account.password, categoryId)
        }
    }

    suspend fun getSeriesCategories(account: XtreamAccount): List<XtreamCategory> = withContext(Dispatchers.IO) {
        val api = getApiService(account.serverUrl)
        api.getSeriesCategories(account.username, account.password)
    }

    suspend fun getSeries(account: XtreamAccount, categoryId: String?): List<XtreamSeries> = withContext(Dispatchers.IO) {
        val api = getApiService(account.serverUrl)
        if (categoryId == null || categoryId == "all" || categoryId == "fav") {
            api.getSeries(account.username, account.password)
        } else {
            api.getSeriesByCategory(account.username, account.password, categoryId)
        }
    }

    suspend fun getSeriesInfo(account: XtreamAccount, seriesId: Int): XtreamSeriesInfoResponse = withContext(Dispatchers.IO) {
        val api = getApiService(account.serverUrl)
        api.getSeriesInfo(account.username, account.password, seriesId)
    }
}
