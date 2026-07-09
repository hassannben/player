package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.model.*
import com.example.repository.XtreamRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue


sealed class LoginState {
    object Idle : LoginState()
    object Loading : LoginState()
    data class Success(val account: XtreamAccount) : LoginState()
    data class Error(val message: String) : LoginState()
}

class XtreamViewModel(private val repository: XtreamRepository) : ViewModel() {

    // --- Account / Profile State ---
    val savedAccounts: StateFlow<List<XtreamAccount>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentAccount = MutableStateFlow<XtreamAccount?>(null)
    val currentAccountInfo = MutableStateFlow<UserInfo?>(null)
    val loginState = MutableStateFlow<LoginState>(LoginState.Idle)

    // --- Search state ---
    val searchQuery = MutableStateFlow("")

    // --- Categories State ---
    val liveCategories = MutableStateFlow<List<XtreamCategory>>(emptyList())
    val vodCategories = MutableStateFlow<List<XtreamCategory>>(emptyList())
    val seriesCategories = MutableStateFlow<List<XtreamCategory>>(emptyList())
    val categoriesLoading = MutableStateFlow(false)

    // --- Stream Items State ---
    val liveStreams = MutableStateFlow<List<XtreamLiveStream>>(emptyList())
    val vodStreams = MutableStateFlow<List<XtreamVodStream>>(emptyList())
    val seriesList = MutableStateFlow<List<XtreamSeries>>(emptyList())
    val streamsLoading = MutableStateFlow(false)
    val streamsError = MutableStateFlow<String?>(null)

    // --- Series Details State ---
    val activeSeriesInfo = MutableStateFlow<XtreamSeriesInfoResponse?>(null)
    val seriesInfoLoading = MutableStateFlow(false)

    // --- Local Favorites and History ---
    val favorites: StateFlow<List<FavoriteItem>> = currentAccount
        .flatMapLatest { account ->
            if (account != null) repository.getFavoritesAll(account.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryItem>> = currentAccount
        .flatMapLatest { account ->
            if (account != null) repository.getHistory(account.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered lists taking search query into account
    val filteredLiveStreams: StateFlow<List<XtreamLiveStream>> = combine(liveStreams, searchQuery) { streams, query ->
        if (query.isBlank()) streams
        else streams.filter { it.name?.contains(query, ignoreCase = true) == true }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredVodStreams: StateFlow<List<XtreamVodStream>> = combine(vodStreams, searchQuery) { streams, query ->
        if (query.isBlank()) streams
        else streams.filter { it.name?.contains(query, ignoreCase = true) == true }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSeriesList: StateFlow<List<XtreamSeries>> = combine(seriesList, searchQuery) { series, query ->
        if (query.isBlank()) series
        else series.filter { it.name?.contains(query, ignoreCase = true) == true }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Login Actions ---
    fun login(serverUrl: String, username: String, password: String, label: String) {
        viewModelScope.launch {
            loginState.value = LoginState.Loading
            try {
                var trimmedUrl = serverUrl.trim()
                if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
                    trimmedUrl = "http://$trimmedUrl"
                }
                val cleanUrl = if (trimmedUrl.endsWith("/")) trimmedUrl else "$trimmedUrl/"
                val response = repository.testLogin(cleanUrl, username.trim(), password.trim())
                
                if (response.userInfo != null && response.userInfo.status != "Expired") {
                    val account = XtreamAccount(
                        serverUrl = cleanUrl,
                        username = username.trim(),
                        password = password.trim(),
                        label = label.ifBlank { "سيرفر " + (System.currentTimeMillis() % 1000) }
                    )
                    val accountId = repository.insertAccount(account)
                    val savedAccount = account.copy(id = accountId.toInt())
                    currentAccount.value = savedAccount
                    currentAccountInfo.value = response.userInfo
                    loginState.value = LoginState.Success(savedAccount)
                    
                    fetchCategories(savedAccount)
                } else if (response.userInfo?.status == "Expired") {
                    loginState.value = LoginState.Error("الحساب منتهي الصلاحية!")
                } else {
                    loginState.value = LoginState.Error("بيانات الدخول غير صحيحة.")
                }
            } catch (e: Exception) {
                loginState.value = LoginState.Error("خطأ في الاتصال: ${e.localizedMessage ?: "غير معروف"}")
            }
        }
    }

    fun selectAccount(account: XtreamAccount) {
        viewModelScope.launch {
            var trimmedUrl = account.serverUrl.trim()
            if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
                trimmedUrl = "http://$trimmedUrl"
            }
            val cleanUrl = if (trimmedUrl.endsWith("/")) trimmedUrl else "$trimmedUrl/"
            val cleanAccount = account.copy(serverUrl = cleanUrl)

            currentAccount.value = cleanAccount
            loginState.value = LoginState.Loading
            try {
                val response = repository.testLogin(cleanAccount.serverUrl, cleanAccount.username, cleanAccount.password)
                currentAccountInfo.value = response.userInfo
                loginState.value = LoginState.Success(cleanAccount)
                
                // Update active timestamp
                repository.insertAccount(cleanAccount.copy(lastActive = System.currentTimeMillis()))
                
                fetchCategories(cleanAccount)
            } catch (e: Exception) {
                // Server offline or network failure, let them in anyway using local cache
                currentAccountInfo.value = UserInfo(status = "غير متصل (محلي)")
                loginState.value = LoginState.Success(cleanAccount)
                fetchCategories(cleanAccount)
            }
        }
    }

    fun logout() {
        currentAccount.value = null
        currentAccountInfo.value = null
        loginState.value = LoginState.Idle
        liveStreams.value = emptyList()
        vodStreams.value = emptyList()
        seriesList.value = emptyList()
        liveCategories.value = emptyList()
        vodCategories.value = emptyList()
        seriesCategories.value = emptyList()
    }

    fun deleteProfile(account: XtreamAccount) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            if (currentAccount.value?.id == account.id) {
                logout()
            }
        }
    }

    // --- Data Fetching ---
    fun fetchCategories(account: XtreamAccount) {
        viewModelScope.launch {
            categoriesLoading.value = true
            try {
                // Fetch in parallel
                val liveCats = repository.getLiveCategories(account)
                val vodCats = repository.getVodCategories(account)
                val seriesCats = repository.getSeriesCategories(account)
                
                liveCategories.value = liveCats
                vodCategories.value = vodCats
                seriesCategories.value = seriesCats
            } catch (e: Exception) {
                // Suppress categories fetch error
            } finally {
                categoriesLoading.value = false
            }
        }
    }

    fun fetchLiveStreams(categoryId: String?) {
        val account = currentAccount.value ?: return
        viewModelScope.launch {
            streamsLoading.value = true
            streamsError.value = null
            searchQuery.value = ""
            try {
                val streams = repository.getLiveStreams(account, categoryId)
                liveStreams.value = streams
            } catch (e: Exception) {
                streamsError.value = "فشل تحميل القنوات: ${e.localizedMessage}"
                liveStreams.value = emptyList()
            } finally {
                streamsLoading.value = false
            }
        }
    }

    fun fetchVodStreams(categoryId: String?) {
        val account = currentAccount.value ?: return
        viewModelScope.launch {
            streamsLoading.value = true
            streamsError.value = null
            searchQuery.value = ""
            try {
                val streams = repository.getVodStreams(account, categoryId)
                vodStreams.value = streams
            } catch (e: Exception) {
                streamsError.value = "فشل تحميل الأفلام: ${e.localizedMessage}"
                vodStreams.value = emptyList()
            } finally {
                streamsLoading.value = false
            }
        }
    }

    fun fetchSeriesList(categoryId: String?) {
        val account = currentAccount.value ?: return
        viewModelScope.launch {
            streamsLoading.value = true
            streamsError.value = null
            searchQuery.value = ""
            try {
                val series = repository.getSeries(account, categoryId)
                seriesList.value = series
            } catch (e: Exception) {
                streamsError.value = "فشل تحميل المسلسلات: ${e.localizedMessage}"
                seriesList.value = emptyList()
            } finally {
                streamsLoading.value = false
            }
        }
    }

    fun fetchSeriesInfo(seriesId: Int) {
        val account = currentAccount.value ?: return
        viewModelScope.launch {
            seriesInfoLoading.value = true
            activeSeriesInfo.value = null
            try {
                val response = repository.getSeriesInfo(account, seriesId)
                activeSeriesInfo.value = response
            } catch (e: Exception) {
                // Handle series episodes error
            } finally {
                seriesInfoLoading.value = false
            }
        }
    }

    // --- Favorites & History ---
    fun toggleFavorite(streamId: Int, name: String, streamType: String, logoUrl: String?, categoryId: String?) {
        val account = currentAccount.value ?: return
        viewModelScope.launch {
            repository.toggleFavorite(account.id, streamId, name, streamType, logoUrl, categoryId)
        }
    }

    fun isItemFavorite(streamId: Int, streamType: String): Flow<Boolean> {
        val account = currentAccount.value ?: return flowOf(false)
        return repository.isFavorite(account.id, streamId, streamType)
    }

    fun saveHistory(streamId: Int, name: String, streamType: String, logoUrl: String?, categoryId: String?, position: Long, duration: Long) {
        val account = currentAccount.value ?: return
        viewModelScope.launch {
            repository.saveHistory(account.id, streamId, name, streamType, logoUrl, categoryId, position, duration)
        }
    }

    fun deleteHistoryItem(streamId: Int, streamType: String) {
        val account = currentAccount.value ?: return
        viewModelScope.launch {
            repository.deleteHistoryItem(account.id, streamId, streamType)
        }
    }

    fun clearHistory() {
        val account = currentAccount.value ?: return
        viewModelScope.launch {
            repository.clearHistory(account.id)
        }
    }


    // --- Stream Play URL Generators ---
    fun getLiveStreamUrl(streamId: Int): String {
        val account = currentAccount.value ?: return ""
        return "${account.serverUrl}live/${account.username}/${account.password}/${streamId}.ts"
    }

    fun getMovieStreamUrl(streamId: Int, extension: String?): String {
        val account = currentAccount.value ?: return ""
        val ext = extension?.trim()?.removePrefix(".") ?: "mp4"
        return "${account.serverUrl}movie/${account.username}/${account.password}/${streamId}.${ext}"
    }

    fun getSeriesEpisodeStreamUrl(streamId: Int, extension: String?): String {
        val account = currentAccount.value ?: return ""
        val ext = extension?.trim()?.removePrefix(".") ?: "mp4"
        return "${account.serverUrl}series/${account.username}/${account.password}/${streamId}.${ext}"
    }

    // --- Navigation Helpers to bypass url parsing limits in routes ---
    var activePlayItem by androidx.compose.runtime.mutableStateOf<PlayItem?>(null)
    var activeSeries by androidx.compose.runtime.mutableStateOf<SeriesItem?>(null)
}

data class PlayItem(
    val streamId: Int,
    val streamType: String,
    val name: String,
    val logoUrl: String? = null,
    val categoryId: String? = null,
    val containerExtension: String? = "mp4"
)

data class SeriesItem(
    val seriesId: Int,
    val name: String,
    val coverUrl: String? = null
)

