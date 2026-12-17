package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class BallEvent(
    val r: Long = 0L,
    val x: String = "",
    val w: String = "",
    val p: Long = 0L,
    val s: String = "",
    val ns: String = "",
    val bw: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "r" to r,
        "x" to x,
        "w" to w,
        "p" to p,
        "s" to s,
        "ns" to ns,
        "bw" to bw
    )
}

@Keep
@IgnoreExtraProperties
data class CricketMatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val teams: List<String> = listOf("Team A", "Team B"),
    val overs: Long = 6L,
    val players: Long = 11L,
    val cur: Long = 0L,
    val s: String = "",
    val ns: String = "",
    val bw: String = "",
    val innings0: List<BallEvent> = emptyList(),
    val innings1: List<BallEvent> = emptyList(),
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun innings(index: Int): List<BallEvent> = if (index == 0) innings0 else innings1

    fun withInnings(index: Int, balls: List<BallEvent>): CricketMatch =
        if (index == 0) copy(innings0 = balls) else copy(innings1 = balls)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "teams" to teams.take(2).let { if (it.size == 2) it else listOf("Team A", "Team B") },
        "overs" to overs.coerceIn(1L, 100L),
        "players" to players.coerceIn(2L, 30L),
        "cur" to cur.coerceIn(0L, 1L),
        "s" to s.take(60),
        "ns" to ns.take(60),
        "bw" to bw.take(60),
        "innings0" to innings0.map { it.toMap() },
        "innings1" to innings1.map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "cur" to cur.coerceIn(0L, 1L),
        "s" to s.take(60),
        "ns" to ns.take(60),
        "bw" to bw.take(60),
        "innings0" to innings0.map { it.toMap() },
        "innings1" to innings1.map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class ScoringRules(
    val wideRuns: Long = 1L,
    val nbRuns: Long = 1L,
    val showNb: Boolean = true,
    val showLb: Boolean = true,
    val showRo: Boolean = true,
    val swapRuns: Boolean = true,
    val swapByes: Boolean = true,
    val swapWide: Boolean = true,
    val swapNb: Boolean = true
)

data class AppSettings(
    val overs: Int = 6,
    val players: Int = 11,
    val theme: String = "dark",
    val mode: String = "default",
    val wideRuns: Int = 1,
    val nbRuns: Int = 1,
    val showNb: Boolean = true,
    val showLb: Boolean = true,
    val showRo: Boolean = true,
    val swapRuns: Boolean = true,
    val swapByes: Boolean = true,
    val swapWide: Boolean = true,
    val swapNb: Boolean = true
)

data class BatterStats(
    val name: String,
    val runs: Long = 0L,
    val balls: Long = 0L,
    val fours: Long = 0L,
    val sixes: Long = 0L,
    val out: Boolean = false
)

data class BowlerStats(
    val name: String,
    val balls: Long = 0L,
    val runs: Long = 0L,
    val wickets: Long = 0L,
    val wides: Long = 0L,
    val noBalls: Long = 0L
)

data class InningsStats(
    val runs: Long = 0L,
    val wickets: Long = 0L,
    val balls: Long = 0L,
    val extras: Long = 0L,
    val batters: List<BatterStats> = emptyList(),
    val bowlers: List<BowlerStats> = emptyList()
)
