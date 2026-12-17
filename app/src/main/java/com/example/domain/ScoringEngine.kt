package com.example.domain

import com.example.data.AppSettings
import com.example.data.BallEvent
import com.example.data.BatterStats
import com.example.data.BowlerStats
import com.example.data.CricketMatch
import com.example.data.InningsStats
import com.example.data.ScoringRules
import java.util.Locale

object ScoringEngine {
    val STANDARD_RULES = ScoringRules()

    fun rulesFor(settings: AppSettings): ScoringRules =
        if (settings.mode == "custom") {
            ScoringRules(
                wideRuns = if (settings.wideRuns > 0) 1L else 0L,
                nbRuns = if (settings.nbRuns > 0) 1L else 0L,
                showNb = settings.showNb,
                showLb = settings.showLb,
                showRo = settings.showRo,
                swapRuns = settings.swapRuns,
                swapByes = settings.swapByes,
                swapWide = settings.swapWide,
                swapNb = settings.swapNb
            )
        } else {
            STANDARD_RULES
        }

    fun isLegal(ball: BallEvent): Boolean = ball.x != "wd" && ball.x != "nb"

    fun formatOvers(balls: Long): String = "${balls / 6L}.${balls % 6L}"

    fun stats(match: CricketMatch, inningsIndex: Int): InningsStats {
        var runs = 0L
        var wkts = 0L
        var balls = 0L
        var extras = 0L

        val batOrder = linkedMapOf<String, MutableBatter>()
        val bowlOrder = linkedMapOf<String, MutableBowler>()

        fun batter(name: String): MutableBatter =
            batOrder.getOrPut(name) { MutableBatter(name) }

        for (b in match.innings(inningsIndex)) {
            val total = b.r + b.p
            val offBat = if (b.x.isEmpty() || b.x == "nb") b.r else 0L
            val p = batter(b.s)
            batter(b.ns)
            val q = bowlOrder.getOrPut(b.bw) { MutableBowler(b.bw) }

            runs += total
            extras += total - offBat
            p.runs += offBat
            if (b.x != "wd") p.balls++
            if (offBat == 4L) p.fours++
            if (offBat == 6L) p.sixes++
            if (b.x != "b" && b.x != "lb") q.runs += total
            if (isLegal(b)) {
                balls++
                q.balls++
            }
            if (b.x == "wd") q.wides++
            if (b.x == "nb") q.noBalls++
            if (b.w.isNotEmpty()) {
                wkts++
                p.out = true
                if (b.w == "W") q.wickets++
            }
        }

        return InningsStats(
            runs = runs,
            wickets = wkts,
            balls = balls,
            extras = extras,
            batters = batOrder.values.map {
                BatterStats(
                    name = it.name,
                    runs = it.runs,
                    balls = it.balls,
                    fours = it.fours,
                    sixes = it.sixes,
                    out = it.out
                )
            },
            bowlers = bowlOrder.values.map {
                BowlerStats(
                    name = it.name,
                    balls = it.balls,
                    runs = it.runs,
                    wickets = it.wickets,
                    wides = it.wides,
                    noBalls = it.noBalls
                )
            }
        )
    }

    fun line(match: CricketMatch, inningsIndex: Int): String {
        val s = stats(match, inningsIndex)
        val teamName = match.teams.getOrElse(inningsIndex) {
            if (inningsIndex == 0) "Team A" else "Team B"
        }
        return "$teamName ${s.runs}/${s.wickets} (${formatOvers(s.balls)})"
    }

    fun inningsOver(match: CricketMatch, inningsIndex: Int): Boolean {
        val s = stats(match, inningsIndex)
        return s.wickets >= match.players - 1L ||
            s.balls >= match.overs * 6L ||
            (inningsIndex == 1 && s.runs > stats(match, 0).runs)
    }

    fun result(match: CricketMatch): String {
        if (match.cur != 1L || !inningsOver(match, 1)) return ""
        val first = stats(match, 0).runs
        val second = stats(match, 1)
        val team0 = match.teams.getOrElse(0) { "Team A" }
        val team1 = match.teams.getOrElse(1) { "Team B" }
        if (second.runs > first) {
            return "$team1 won by ${match.players - 1L - second.wickets} wickets"
        }
        if (second.runs == first) {
            return "Match tied"
        }
        return "$team0 won by ${first - second.runs} runs"
    }

    fun addBall(
        match: CricketMatch,
        runs: Long,
        extra: String,
        wicket: String,
        rules: ScoringRules
    ): CricketMatch {
        val effWicket = if (extra == "nb" && wicket == "W") "RO" else wicket
        val penalty = when (extra) {
            "wd" -> rules.wideRuns
            "nb" -> rules.nbRuns
            else -> 0L
        }
        val ball = BallEvent(
            r = runs,
            x = extra,
            w = effWicket,
            p = penalty,
            s = match.s,
            ns = match.ns,
            bw = match.bw
        )
        var s = match.s
        var ns = match.ns
        var bw = match.bw
        val swap = when (extra) {
            "wd" -> rules.swapWide
            "nb" -> rules.swapNb
            "" -> rules.swapRuns
            else -> rules.swapByes
        }
        if (swap && runs % 2L == 1L) {
            val tmp = s
            s = ns
            ns = tmp
        }
        if (effWicket.isNotEmpty()) {
            if (s == match.s) s = "" else ns = ""
        }
        val curIndex = match.cur.toInt()
        val updatedInnings = match.innings(curIndex) + ball
        val next = match.withInnings(curIndex, updatedInnings)
        if (isLegal(ball) && stats(next, curIndex).balls % 6L == 0L) {
            val tmp = s
            s = ns
            ns = tmp
            bw = ""
        }
        return next.copy(s = s, ns = ns, bw = bw)
    }

    fun undo(match: CricketMatch): CricketMatch {
        val curIndex = match.cur.toInt()
        val list = match.innings(curIndex)
        val last = list.lastOrNull() ?: return match
        return match.withInnings(curIndex, list.dropLast(1))
            .copy(s = last.s, ns = last.ns, bw = last.bw)
    }

    fun thisOver(list: List<BallEvent>): List<BallEvent> {
        var over = mutableListOf<BallEvent>()
        var legalCount = 0
        for (b in list) {
            if (legalCount == 6) {
                over = mutableListOf()
                legalCount = 0
            }
            over.add(b)
            if (isLegal(b)) legalCount++
        }
        return over
    }

    fun ballText(ball: BallEvent): String {
        val extraLabel = when (ball.x) {
            "wd" -> "Wd"
            "nb" -> "Nb"
            "b" -> "B"
            "lb" -> "Lb"
            else -> null
        }
        if (extraLabel == null) {
            return if (ball.w.isNotEmpty()) {
                if (ball.r != 0L) "W${ball.r}" else "W"
            } else {
                ball.r.toString()
            }
        }
        val wicketPrefix = if (ball.w.isNotEmpty()) "W " else ""
        val runSuffix = if (ball.r != 0L) "+${ball.r}" else ""
        return "$wicketPrefix$extraLabel$runSuffix"
    }

    fun formatEconomy(runs: Long, balls: Long): String =
        if (balls > 0L) String.format(Locale.US, "%.1f", runs * 6.0 / balls) else "-"

    fun formatShareText(match: CricketMatch): String {
        val team0 = match.teams.getOrElse(0) { "Team A" }
        val team1 = match.teams.getOrElse(1) { "Team B" }
        return listOf(
            "$team0 v $team1",
            line(match, 0),
            line(match, 1),
            result(match)
        ).filter { it.isNotBlank() }.joinToString("\n")
    }

    private class MutableBatter(val name: String) {
        var runs = 0L
        var balls = 0L
        var fours = 0L
        var sixes = 0L
        var out = false
    }

    private class MutableBowler(val name: String) {
        var balls = 0L
        var runs = 0L
        var wickets = 0L
        var wides = 0L
        var noBalls = 0L
    }
}
