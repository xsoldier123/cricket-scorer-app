package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CricketMatch
import com.example.domain.ScoringEngine
import com.example.ui.components.CricketCard
import com.example.ui.components.CricketSecondaryButton
import com.example.ui.theme.LocalCricketColors
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(
    matches: List<CricketMatch>,
    onOpenMatch: (String) -> Unit,
    onDeleteMatch: (String) -> Unit
) {
    val colors = LocalCricketColors.current
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    if (matches.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.empty_history),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.muted,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val dateFormatter = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(matches, key = { it.id }) { match ->
            val team0 = match.teams.getOrElse(0) { "Team A" }
            val team1 = match.teams.getOrElse(1) { "Team B" }
            val matchResult = ScoringEngine.result(match).ifEmpty { "In progress" }
            val dateText = dateFormatter.format(match.createdAt?.toDate() ?: Date())

            CricketCard {
                Text(
                    text = "$team0 v $team1",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ScoringEngine.line(match, 0),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.text
                    )
                    Text(
                        text = ScoringEngine.line(match, 1),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.text
                    )
                }
                Text(
                    text = "$matchResult, $dateText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CricketSecondaryButton(
                        text = stringResource(R.string.open_match),
                        onClick = { onOpenMatch(match.id) },
                        testTag = "open_match_${match.id}",
                        modifier = Modifier.weight(1f)
                    )
                    CricketSecondaryButton(
                        text = stringResource(R.string.delete_match),
                        onClick = { pendingDeleteId = match.id },
                        isDanger = true,
                        testTag = "delete_match_${match.id}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    pendingDeleteId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = colors.card,
            titleContentColor = colors.text,
            textContentColor = colors.muted,
            title = { Text(text = stringResource(R.string.delete_match)) },
            text = { Text(text = stringResource(R.string.delete_match_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMatch(targetId)
                        pendingDeleteId = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete_match),
                        color = colors.danger
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(text = "Cancel", color = colors.text)
                }
            }
        )
    }
}
