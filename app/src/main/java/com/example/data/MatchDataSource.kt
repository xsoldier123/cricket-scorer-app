package com.example.data

import kotlinx.coroutines.flow.Flow

interface MatchDataSource {
    fun observeMatches(): Flow<MatchesSnapshot>
    suspend fun createMatch(match: CricketMatch): Result<String>
    suspend fun updateMatch(match: CricketMatch): Result<Unit>
    suspend fun upsertRestoredMatch(match: CricketMatch): Result<Unit>
    suspend fun deleteMatch(matchId: String): Result<Unit>
}

class FirestoreMatchDataSource(
    private val repository: MatchRepository,
    private val userId: String
) : MatchDataSource {
    override fun observeMatches(): Flow<MatchesSnapshot> = repository.observeMatches(userId)

    override suspend fun createMatch(match: CricketMatch): Result<String> =
        repository.createMatch(userId, match)

    override suspend fun updateMatch(match: CricketMatch): Result<Unit> =
        repository.updateMatch(userId, match)

    override suspend fun upsertRestoredMatch(match: CricketMatch): Result<Unit> =
        repository.upsertRestoredMatch(userId, match)

    override suspend fun deleteMatch(matchId: String): Result<Unit> =
        repository.deleteMatch(userId, matchId)
}

class GuestMatchDataSource(
    private val guestStore: LocalGuestStore
) : MatchDataSource {
    override fun observeMatches(): Flow<MatchesSnapshot> = guestStore.observeMatches()

    override suspend fun createMatch(match: CricketMatch): Result<String> =
        guestStore.createMatch(match)

    override suspend fun updateMatch(match: CricketMatch): Result<Unit> =
        guestStore.updateMatch(match)

    override suspend fun upsertRestoredMatch(match: CricketMatch): Result<Unit> =
        guestStore.upsertMatch(match)

    override suspend fun deleteMatch(matchId: String): Result<Unit> =
        guestStore.deleteMatch(matchId)
}
