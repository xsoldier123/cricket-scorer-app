package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.BallEvent
import com.example.data.CricketMatch
import com.example.data.LocalGuestStore
import com.example.data.MatchDataSource
import com.example.data.MatchesSnapshot
import com.example.data.NetworkMonitor
import com.example.data.SettingsRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppTab {
    NEW,
    SCORE,
    HISTORY,
    SETTINGS
}

class CricketViewModel(
    private val matchDataSource: MatchDataSource,
    private val settingsRepository: SettingsRepository,
    networkMonitor: NetworkMonitor,
    private val guestStore: LocalGuestStore,
    private val currentUserId: String?,
    initialOpenMatchId: String? = null
) : ViewModel() {

    val isGuest: Boolean = currentUserId == null

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = true
        )

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppSettings()
        )

    val matchesState: StateFlow<UiState<MatchesSnapshot>> =
        matchDataSource.observeMatches()
            .map<MatchesSnapshot, UiState<MatchesSnapshot>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing matches", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load matches"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _selectedTab = MutableStateFlow(
        if (initialOpenMatchId != null) AppTab.SCORE else AppTab.NEW
    )
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _openMatchId = MutableStateFlow(initialOpenMatchId)
    val openMatchId: StateFlow<String?> = _openMatchId.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        if (currentUserId != null) {
            migratePendingGuestMatches(currentUserId)
        }
    }

    private fun migratePendingGuestMatches(uid: String) {
        viewModelScope.launch {
            val guestMatches = guestStore.getMatches()
            if (guestMatches.isEmpty()) return@launch
            val migratedIds = mutableSetOf<String>()
            for (match in guestMatches) {
                val result = matchDataSource.upsertRestoredMatch(match.copy(userId = uid))
                if (result.isSuccess) {
                    migratedIds.add(match.id)
                }
            }
            if (migratedIds.isNotEmpty()) {
                guestStore.removeMatchesByIds(migratedIds)
                _messages.tryEmit("Saved ${migratedIds.size} guest match(es) to Firebase.")
            } else {
                _messages.tryEmit("Could not sync guest matches yet. Check connection and try again.")
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun openMatch(matchId: String) {
        _openMatchId.value = matchId
        _selectedTab.value = AppTab.SCORE
    }

    fun createMatch(
        battingFirst: String,
        bowlingFirst: String,
        oversInput: String,
        playersInput: String
    ) {
        val safeTeamA = battingFirst.trim().ifEmpty { "Team A" }.take(60)
        val safeTeamB = bowlingFirst.trim().ifEmpty { "Team B" }.take(60)
        val overs = (oversInput.toIntOrNull() ?: settings.value.overs).coerceIn(1, 100).toLong()
        val players = (playersInput.toIntOrNull() ?: settings.value.players).coerceIn(2, 30).toLong()

        val match = CricketMatch(
            userId = currentUserId ?: "",
            teams = listOf(safeTeamA, safeTeamB),
            overs = overs,
            players = players,
            cur = 0L,
            s = "",
            ns = "",
            bw = "",
            innings0 = emptyList(),
            innings1 = emptyList()
        )

        viewModelScope.launch {
            matchDataSource.createMatch(match)
                .onSuccess { createdId ->
                    _openMatchId.value = createdId
                    _selectedTab.value = AppTab.SCORE
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to create match")
                }
        }
    }

    fun saveMatch(match: CricketMatch) {
        viewModelScope.launch {
            matchDataSource.updateMatch(match)
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to save match")
                }
        }
    }

    fun deleteMatch(matchId: String) {
        viewModelScope.launch {
            matchDataSource.deleteMatch(matchId)
                .onSuccess {
                    if (_openMatchId.value == matchId) {
                        _openMatchId.value = null
                    }
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Failed to delete match")
                }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
        }
    }

    fun buildBackupJson(matches: List<CricketMatch>): String {
        val matchesArray = JSONArray()
        for (m in matches) {
            val obj = JSONObject().apply {
                put("id", m.id)
                put("createdAt", m.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                put("teams", JSONArray(m.teams))
                put("overs", m.overs)
                put("players", m.players)
                put("cur", m.cur)
                put("s", m.s)
                put("ns", m.ns)
                put("bw", m.bw)
                put("inns", JSONObject().apply {
                    put("0", ballsToJsonArray(m.innings0))
                    put("1", ballsToJsonArray(m.innings1))
                })
            }
            matchesArray.put(obj)
        }
        return JSONObject().apply {
            put("app", "cricket-scorer")
            put("matches", matchesArray)
        }.toString(2)
    }

    fun restoreBackupJson(jsonText: String) {
        viewModelScope.launch {
            try {
                val root = JSONObject(jsonText)
                val matchesArr = root.getJSONArray("matches")
                val validMatches = mutableListOf<CricketMatch>()
                for (i in 0 until matchesArr.length()) {
                    val obj = matchesArr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val teamsArr = obj.optJSONArray("teams") ?: continue
                    if (id.isEmpty() || teamsArr.length() < 2) continue
                    val team0 = teamsArr.optString(0).trim().ifEmpty { "Team A" }.take(60)
                    val team1 = teamsArr.optString(1).trim().ifEmpty { "Team B" }.take(60)

                    val innsObj = obj.optJSONObject("inns")
                    val inn0Arr = innsObj?.optJSONArray("0") ?: obj.optJSONArray("innings0") ?: JSONArray()
                    val inn1Arr = innsObj?.optJSONArray("1") ?: obj.optJSONArray("innings1") ?: JSONArray()

                    validMatches.add(
                        CricketMatch(
                            id = id,
                            userId = currentUserId ?: "",
                            teams = listOf(team0, team1),
                            overs = obj.optLong("overs", 6L).coerceIn(1L, 100L),
                            players = obj.optLong("players", 11L).coerceIn(2L, 30L),
                            cur = obj.optLong("cur", 0L).coerceIn(0L, 1L),
                            s = obj.optString("s", "").take(60),
                            ns = obj.optString("ns", "").take(60),
                            bw = obj.optString("bw", "").take(60),
                            innings0 = parseBalls(inn0Arr),
                            innings1 = parseBalls(inn1Arr)
                        )
                    )
                }

                if (validMatches.isEmpty()) {
                    _messages.tryEmit("No valid matches found in backup file.")
                    return@launch
                }

                var restored = 0
                for (match in validMatches) {
                    val result = matchDataSource.upsertRestoredMatch(match)
                    if (result.isSuccess) restored++
                }
                _messages.tryEmit("Restored $restored matches")
            } catch (_: Exception) {
                _messages.tryEmit("That file is not a Cricket Scorer backup.")
            }
        }
    }

    private fun ballsToJsonArray(balls: List<BallEvent>): JSONArray {
        val arr = JSONArray()
        for (b in balls) {
            arr.put(
                JSONObject().apply {
                    put("r", b.r)
                    put("x", b.x)
                    put("w", b.w)
                    put("p", b.p)
                    put("s", b.s)
                    put("ns", b.ns)
                    put("bw", b.bw)
                }
            )
        }
        return arr
    }

    private fun parseBalls(arr: JSONArray): List<BallEvent> {
        val list = mutableListOf<BallEvent>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                BallEvent(
                    r = obj.optLong("r", 0L),
                    x = obj.optString("x", ""),
                    w = obj.optString("w", ""),
                    p = obj.optLong("p", 0L),
                    s = obj.optString("s", ""),
                    ns = obj.optString("ns", ""),
                    bw = obj.optString("bw", "")
                )
            )
        }
        return list
    }

    private companion object {
        const val TAG = "CricketVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
