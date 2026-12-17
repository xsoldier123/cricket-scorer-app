package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date

class LocalGuestStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "guest_matches.json")
    private val mutex = Mutex()
    private val matchesFlow = MutableStateFlow(readFromDiskSync())

    fun observeMatches(): Flow<MatchesSnapshot> =
        matchesFlow.map { list ->
            MatchesSnapshot(
                matches = list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
                hasPendingWrites = false
            )
        }

    suspend fun getMatches(): List<CricketMatch> = mutex.withLock {
        val current = readFromDiskSync()
        matchesFlow.value = current
        current
    }

    suspend fun createMatch(match: CricketMatch): Result<String> = mutex.withLock {
        runCatching {
            val id = match.id
                .takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
                ?: "g_${System.currentTimeMillis().toString(36)}_${(1000..9999).random()}"
            val now = Timestamp(Date())
            val saved = match.copy(
                id = id,
                createdAt = match.createdAt ?: now,
                updatedAt = now
            )
            val updated = listOf(saved) + readFromDiskSync().filterNot { it.id == id }
            writeToDisk(updated)
            matchesFlow.value = updated
            id
        }
    }

    suspend fun updateMatch(match: CricketMatch): Result<Unit> = mutex.withLock {
        runCatching {
            require(match.id.isNotBlank()) { "Match ID must not be blank" }
            val current = readFromDiskSync()
            val now = Timestamp(Date())
            val existing = current.find { it.id == match.id }
            val updatedMatch = match.copy(
                createdAt = existing?.createdAt ?: match.createdAt ?: now,
                updatedAt = now
            )
            val updated = current.map { if (it.id == match.id) updatedMatch else it }
                .let { list -> if (existing == null) listOf(updatedMatch) + list else list }
            writeToDisk(updated)
            matchesFlow.value = updated
        }
    }

    suspend fun upsertMatch(match: CricketMatch): Result<Unit> = mutex.withLock {
        runCatching {
            val id = match.id
                .takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
                ?: "g_${System.currentTimeMillis().toString(36)}_${(1000..9999).random()}"
            val current = readFromDiskSync()
            val now = Timestamp(Date())
            val existing = current.find { it.id == id }
            val saved = match.copy(
                id = id,
                createdAt = existing?.createdAt ?: match.createdAt ?: now,
                updatedAt = now
            )
            val updated = if (existing != null) {
                current.map { if (it.id == id) saved else it }
            } else {
                listOf(saved) + current
            }
            writeToDisk(updated)
            matchesFlow.value = updated
        }
    }

    suspend fun deleteMatch(matchId: String): Result<Unit> = mutex.withLock {
        runCatching {
            val updated = readFromDiskSync().filterNot { it.id == matchId }
            writeToDisk(updated)
            matchesFlow.value = updated
        }
    }

    suspend fun removeMatchesByIds(ids: Set<String>) = mutex.withLock {
        if (ids.isEmpty()) return@withLock
        val updated = readFromDiskSync().filterNot { it.id in ids }
        writeToDisk(updated)
        matchesFlow.value = updated
    }

    private fun readFromDiskSync(): List<CricketMatch> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val teamsArr = obj.optJSONArray("teams") ?: continue
                    if (id.isEmpty() || teamsArr.length() < 2) continue
                    val createdMs = obj.optLong("createdAtMs", System.currentTimeMillis())
                    val updatedMs = obj.optLong("updatedAtMs", createdMs)
                    add(
                        CricketMatch(
                            id = id,
                            userId = "",
                            teams = listOf(
                                teamsArr.optString(0, "Team A").ifBlank { "Team A" }.take(60),
                                teamsArr.optString(1, "Team B").ifBlank { "Team B" }.take(60)
                            ),
                            overs = obj.optLong("overs", 6L).coerceIn(1L, 100L),
                            players = obj.optLong("players", 11L).coerceIn(2L, 30L),
                            cur = obj.optLong("cur", 0L).coerceIn(0L, 1L),
                            s = obj.optString("s", "").take(60),
                            ns = obj.optString("ns", "").take(60),
                            bw = obj.optString("bw", "").take(60),
                            innings0 = parseBalls(obj.optJSONArray("innings0") ?: JSONArray()),
                            innings1 = parseBalls(obj.optJSONArray("innings1") ?: JSONArray()),
                            createdAt = Timestamp(Date(createdMs)),
                            updatedAt = Timestamp(Date(updatedMs))
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun writeToDisk(matches: List<CricketMatch>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        for (m in matches) {
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("teams", JSONArray(m.teams))
                    put("overs", m.overs)
                    put("players", m.players)
                    put("cur", m.cur)
                    put("s", m.s)
                    put("ns", m.ns)
                    put("bw", m.bw)
                    put("innings0", ballsToJsonArray(m.innings0))
                    put("innings1", ballsToJsonArray(m.innings1))
                    put("createdAtMs", m.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                    put("updatedAtMs", m.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
                }
            )
        }
        file.writeText(arr.toString(), Charsets.UTF_8)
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
}
