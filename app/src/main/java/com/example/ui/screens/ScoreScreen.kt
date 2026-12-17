package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CricketMatch
import com.example.data.ScoringRules
import com.example.domain.ScoringEngine
import com.example.ui.components.BallChip
import com.example.ui.components.CricketCard
import com.example.ui.components.CricketPrimaryButton
import com.example.ui.components.CricketSecondaryButton
import com.example.ui.components.CricketTextField
import com.example.ui.theme.LocalCricketColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreScreen(
    match: CricketMatch?,
    rules: ScoringRules,
    onSaveMatch: (CricketMatch) -> Unit
) {
    val colors = LocalCricketColors.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    if (match == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.empty_score),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.muted,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    var extra by remember(match.id) { mutableStateOf("") }
    var wicket by remember(match.id) { mutableStateOf("") }
    var striker by remember(match.id) { mutableStateOf(match.s) }
    var nonStriker by remember(match.id) { mutableStateOf(match.ns) }
    var bowler by remember(match.id) { mutableStateOf(match.bw) }

    val ballCount = match.innings(match.cur.toInt()).size
    LaunchedEffect(match.id, match.cur, ballCount, match.s, match.ns, match.bw) {
        striker = match.s
        nonStriker = match.ns
        bowler = match.bw
    }

    val curIndex = match.cur.toInt()
    val currentStats = remember(match, curIndex) { ScoringEngine.stats(match, curIndex) }
    val over = remember(match, curIndex) { ScoringEngine.inningsOver(match, curIndex) }
    val matchResult = remember(match) { ScoringEngine.result(match) }
    val currentOverBalls = remember(match, curIndex) {
        ScoringEngine.thisOver(match.innings(curIndex))
    }

    val curMatch = match.copy(
        s = striker.trim().take(60),
        ns = nonStriker.trim().take(60),
        bw = bowler.trim().take(60)
    )
    val ready = !over &&
        curMatch.s.isNotEmpty() &&
        curMatch.ns.isNotEmpty() &&
        curMatch.bw.isNotEmpty() &&
        curMatch.s != curMatch.ns

    fun commitNamesIfChanged() {
        if (curMatch.s != match.s || curMatch.ns != match.ns || curMatch.bw != match.bw) {
            onSaveMatch(curMatch)
        }
    }

    fun tapRuns(runs: Long) {
        focusManager.clearFocus()
        onSaveMatch(ScoringEngine.addBall(curMatch, runs, extra, wicket, rules))
        extra = ""
        wicket = ""
    }

    fun shareScore() {
        val text = ScoringEngine.formatShareText(match)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.share_score)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Scoreboard Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(listOf(colors.boardTop, colors.boardBottom))
                )
                .border(2.5.dp, colors.boardText, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val battingTeam = match.teams.getOrElse(curIndex) {
                    if (curIndex == 0) "Team A" else "Team B"
                }
                Text(
                    text = "$battingTeam batting",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.boardText
                )
                Text(
                    text = "${currentStats.runs}/${currentStats.wickets}",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 72.sp,
                        lineHeight = 76.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = colors.boardScore,
                    modifier = Modifier.testTag("scoreboard_score")
                )
                Text(
                    text = "${ScoringEngine.formatOvers(currentStats.balls)} of ${match.overs} overs",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.boardText
                )
                if (curIndex == 1 && matchResult.isEmpty()) {
                    val firstInningsRuns = ScoringEngine.stats(match, 0).runs
                    val runsNeeded = (firstInningsRuns + 1L - currentStats.runs).coerceAtLeast(0L)
                    val ballsLeft = (match.overs * 6L - currentStats.balls).coerceAtLeast(0L)
                    Text(
                        text = "Need $runsNeeded from $ballsLeft balls",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.boardText
                    )
                }
                if (matchResult.isNotEmpty()) {
                    Text(
                        text = matchResult,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.boardText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // This over ball chips
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 38.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            currentOverBalls.forEach { b ->
                BallChip(ball = b)
            }
        }

        if (currentOverBalls.any { !ScoringEngine.isLegal(it) }) {
            Text(
                text = "Square Wd and Nb are extra deliveries, not counted in the 6 balls.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted
            )
        }

        if (over && curIndex == 0) {
            CricketPrimaryButton(
                text = stringResource(R.string.start_second_innings),
                onClick = {
                    onSaveMatch(match.copy(cur = 1L, s = "", ns = "", bw = ""))
                },
                testTag = "start_second_innings_button",
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!over) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CricketTextField(
                    value = striker,
                    onValueChange = { striker = it },
                    label = stringResource(R.string.striker_label),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    testTag = "striker_input",
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { if (!it.isFocused) commitNamesIfChanged() }
                )
                CricketTextField(
                    value = nonStriker,
                    onValueChange = { nonStriker = it },
                    label = stringResource(R.string.non_striker_label),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    testTag = "non_striker_input",
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { if (!it.isFocused) commitNamesIfChanged() }
                )
            }

            CricketTextField(
                value = bowler,
                onValueChange = { bowler = it },
                label = stringResource(R.string.bowler_label),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        commitNamesIfChanged()
                        focusManager.clearFocus()
                    }
                ),
                testTag = "bowler_input",
                modifier = Modifier.onFocusChanged { if (!it.isFocused) commitNamesIfChanged() }
            )

            val promptText = when {
                !ready -> "Enter two different batters and a bowler to score."
                extra == "wd" -> "Wide adds ${rules.wideRuns}, plus the runs you tap."
                extra == "nb" -> "No ball adds ${rules.nbRuns}, plus the runs you tap."
                else -> "For an extra or a wicket, pick it first, then tap the runs."
            }
            Text(
                text = promptText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted
            )

            // Extras & Wickets 3-column grid
            val toggleItems = buildList {
                add(Triple("wd", "Wide", true))
                if (rules.showNb) add(Triple("nb", "No ball", true))
                add(Triple("b", "Bye", true))
                if (rules.showLb) add(Triple("lb", "Leg bye", true))
                add(Triple("W", "Wicket", false))
                if (rules.showRo) add(Triple("RO", "Run out", false))
            }

            toggleItems.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { (key, label, isExtra) ->
                        val selected = if (isExtra) extra == key else wicket == key
                        CricketSecondaryButton(
                            text = label,
                            onClick = {
                                if (isExtra) {
                                    extra = if (extra == key) "" else key
                                } else {
                                    wicket = if (wicket == key) "" else key
                                }
                            },
                            isSelected = selected,
                            testTag = "toggle_$key",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Scoring Pad (0..6 + Swap)
            val padRows = listOf(listOf(0, 1, 2, 3), listOf(4, 5, 6, -1))
            padRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { value ->
                        if (value >= 0) {
                            val isBoundaryButton = value == 4 || value == 6
                            val accentColor = if (isBoundaryButton) colors.brassPadAccent else colors.text
                            val borderColor = if (isBoundaryButton) colors.brassPadAccent else colors.line

                            OutlinedButton(
                                onClick = { tapRuns(value.toLong()) },
                                enabled = ready,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, borderColor.copy(alpha = if (ready) 1f else 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.card,
                                    contentColor = accentColor,
                                    disabledContainerColor = colors.card.copy(alpha = 0.35f),
                                    disabledContentColor = accentColor.copy(alpha = 0.35f)
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .testTag("run_button_$value")
                            ) {
                                Text(
                                    text = value.toString(),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onSaveMatch(curMatch.copy(s = curMatch.ns, ns = curMatch.s))
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.line),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.card,
                                    contentColor = colors.text
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .testTag("swap_batters_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = stringResource(R.string.swap_batters)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Undo & Share actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CricketSecondaryButton(
                text = stringResource(R.string.undo_last_ball),
                onClick = { onSaveMatch(ScoringEngine.undo(match)) },
                enabled = match.innings(curIndex).isNotEmpty(),
                testTag = "undo_button",
                modifier = Modifier.weight(1f)
            )
            CricketSecondaryButton(
                text = stringResource(R.string.share_score),
                onClick = ::shareScore,
                testTag = "share_button",
                modifier = Modifier.weight(1f)
            )
        }

        // Innings Scorecards
        InningsScorecardCard(match = match, inningsIndex = 0)
        InningsScorecardCard(match = match, inningsIndex = 1)
    }
}

@Composable
private fun InningsScorecardCard(
    match: CricketMatch,
    inningsIndex: Int
) {
    val balls = match.innings(inningsIndex)
    if (balls.isEmpty()) return

    val colors = LocalCricketColors.current
    val s = remember(match, inningsIndex) { ScoringEngine.stats(match, inningsIndex) }

    CricketCard {
        Text(
            text = ScoringEngine.line(match, inningsIndex),
            style = MaterialTheme.typography.titleMedium,
            color = colors.text
        )

        // Batters table header
        ScoreTableRow(
            col1 = "Batter",
            cols = listOf("R", "B", "4s", "6s"),
            isHeader = true
        )
        s.batters.forEach { batter ->
            ScoreTableRow(
                col1 = if (batter.out) "${batter.name} (out)" else batter.name,
                cols = listOf(
                    batter.runs.toString(),
                    batter.balls.toString(),
                    batter.fours.toString(),
                    batter.sixes.toString()
                ),
                isHeader = false
            )
        }

        Text(
            text = "Extras: ${s.extras}",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted
        )

        // Bowlers table header
        ScoreTableRow(
            col1 = "Bowler",
            cols = listOf("O", "R", "W", "Wd", "Nb", "Econ"),
            isHeader = true
        )
        s.bowlers.forEach { bowler ->
            ScoreTableRow(
                col1 = bowler.name,
                cols = listOf(
                    ScoringEngine.formatOvers(bowler.balls),
                    bowler.runs.toString(),
                    bowler.wickets.toString(),
                    bowler.wides.toString(),
                    bowler.noBalls.toString(),
                    ScoringEngine.formatEconomy(bowler.runs, bowler.balls)
                ),
                isHeader = false
            )
        }
    }
}

@Composable
private fun ScoreTableRow(
    col1: String,
    cols: List<String>,
    isHeader: Boolean
) {
    val colors = LocalCricketColors.current
    val textColor = if (isHeader) colors.muted else colors.text
    val style = MaterialTheme.typography.bodyMedium.copy(
        fontFeatureSettings = "tnum",
        fontWeight = if (isHeader) FontWeight.Normal else FontWeight.Medium
    )

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = col1,
                style = style,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(2.4f)
            )
            cols.forEach { cell ->
                Text(
                    text = cell,
                    style = style,
                    color = textColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
        HorizontalDivider(color = colors.line, thickness = 1.dp)
    }
}
