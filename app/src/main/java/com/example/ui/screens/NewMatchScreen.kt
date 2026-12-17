package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.ui.components.CricketCard
import com.example.ui.components.CricketPrimaryButton
import com.example.ui.components.CricketTextField

@Composable
fun NewMatchScreen(
    settings: AppSettings,
    onCreateMatch: (battingFirst: String, bowlingFirst: String, overs: String, players: String) -> Unit
) {
    var teamA by rememberSaveable { mutableStateOf("") }
    var teamB by rememberSaveable { mutableStateOf("") }
    var overs by rememberSaveable { mutableStateOf(settings.overs.toString()) }
    var players by rememberSaveable { mutableStateOf(settings.players.toString()) }
    var lastSettingsOvers by rememberSaveable { mutableStateOf(settings.overs) }
    var lastSettingsPlayers by rememberSaveable { mutableStateOf(settings.players) }

    LaunchedEffect(settings.overs, settings.players) {
        if (settings.overs != lastSettingsOvers) {
            overs = settings.overs.toString()
            lastSettingsOvers = settings.overs
        }
        if (settings.players != lastSettingsPlayers) {
            players = settings.players.toString()
            lastSettingsPlayers = settings.players
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CricketCard {
            CricketTextField(
                value = teamA,
                onValueChange = { teamA = it },
                label = stringResource(R.string.batting_first),
                placeholder = "Team A",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                testTag = "team_a_input"
            )
            CricketTextField(
                value = teamB,
                onValueChange = { teamB = it },
                label = stringResource(R.string.bowling_first),
                placeholder = "Team B",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                testTag = "team_b_input"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CricketTextField(
                    value = overs,
                    onValueChange = { overs = it.filter { ch -> ch.isDigit() } },
                    label = stringResource(R.string.overs_label),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    testTag = "overs_input",
                    modifier = Modifier.weight(1f)
                )
                CricketTextField(
                    value = players,
                    onValueChange = { players = it.filter { ch -> ch.isDigit() } },
                    label = stringResource(R.string.players_per_team),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    testTag = "players_input",
                    modifier = Modifier.weight(1f)
                )
            }
            CricketPrimaryButton(
                text = stringResource(R.string.start_match),
                onClick = {
                    onCreateMatch(teamA, teamB, overs, players)
                    teamA = ""
                    teamB = ""
                },
                testTag = "start_match_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
