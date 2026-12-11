package com.munchkin.tracker.data.repository

import androidx.room.withTransaction
import com.munchkin.tracker.data.MunchkinDatabase
import com.munchkin.tracker.data.dao.*
import com.munchkin.tracker.data.entity.*
import com.munchkin.tracker.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MunchkinRepository @Inject constructor(
    private val db: MunchkinDatabase,
    private val playerDao: PlayerDao,
    private val gameDao: GameDao,
    private val gamePlayerDao: GamePlayerDao,
    private val levelChangeDao: LevelChangeDao,
    private val statsDao: StatsDao
) {
    fun getAllPlayers(): Flow<List<Player>> =
        playerDao.getAllPlayers().map { list -> list.map { it.toDomain() } }

    suspend fun insertPlayer(name: String, gender: Gender): Long {
        val existing = playerDao.getPlayerByName(name.trim())
        if (existing != null) return existing.id
        return playerDao.insertPlayer(PlayerEntity(name = name.trim(), gender = gender.name.lowercase(), power = 1))
    }

    suspend fun updatePlayer(player: Player) = playerDao.updatePlayer(player.toEntity())

    suspend fun updatePlayerPower(playerId: Long, power: Int) = playerDao.updatePower(playerId, power)


    suspend fun deletePlayer(player: Player) = playerDao.deletePlayer(player.toEntity())

    fun getActiveGame(): Flow<Game?> = gameDao.getActiveGame().map { it?.toDomain() }
    fun getAllGames(): Flow<List<Game>> = gameDao.getAllGames().map { list -> list.map { it.toDomain() } }

    suspend fun startNewGame(winLevel: Int = 10, playerIds: List<Long> = emptyList()): Long =
        db.withTransaction {
            val gameId = gameDao.insertGame(GameEntity(winLevel = winLevel))
            playerIds.forEach { addPlayerToGame(gameId, it) }
            gameId
        }

    suspend fun finishGame(gameId: Long, winnerIds: List<Long>, durationMs: Long) =
        db.withTransaction {
            gamePlayerDao.snapshotFromPlayers(gameId)
            gameDao.finishGame(gameId, durationMs)
            winnerIds.forEach { gamePlayerDao.setWinner(it) }
        }


    fun getGamePlayers(gameId: Long): Flow<List<GamePlayer>> =
        gamePlayerDao.getGamePlayers(gameId).map { list ->
            val isActive = gameDao.isGameActive(gameId) ?: false
            list.map { gp ->
                val player = playerDao.getPlayerById(gp.playerId)?.toDomain() ?: return@map null
                gp.toDomain(player, useSnapshot = !isActive)
            }.filterNotNull()
        }


    suspend fun addPlayerToGame(gameId: Long, playerId: Long): Long {
        val player = playerDao.getPlayerById(playerId)
        player?.let {
            playerDao.updatePlayer(it.copy(race1 = "Человек", race2 = null, class1 = null, class2 = null, power = 1))
        }
        return gamePlayerDao.insertGamePlayer(GamePlayerEntity(gameId = gameId, playerId = playerId))
    }

    suspend fun updateLevel(gamePlayerId: Long, oldLevel: Int, newLevel: Int, source: String) {
        gamePlayerDao.updateLevel(gamePlayerId, newLevel)
        levelChangeDao.insertChange(LevelChangeEntity(gamePlayerId = gamePlayerId, oldLevel = oldLevel, newLevel = newLevel, source = source))
    }

    fun getLevelChanges(gameId: Long): Flow<List<LevelChange>> =
        levelChangeDao.getChangesForGame(gameId).map { list ->
            list.map { lc ->
                val gp = gamePlayerDao.getById(lc.gamePlayerId)
                val player = gp?.let { playerDao.getPlayerById(it.playerId) }
                LevelChange(id = lc.id, gamePlayerId = lc.gamePlayerId, playerName = player?.name ?: "Неизвестный",
                    oldLevel = lc.oldLevel, newLevel = lc.newLevel, timestamp = lc.timestamp,
                    source = when (lc.source) { "voice" -> LevelChangeSource.VOICE; "undo" -> LevelChangeSource.UNDO; else -> LevelChangeSource.MANUAL })
            }
        }


    suspend fun getStatsSummary(): StatsSummary {
        val genderWins = statsDao.getWinsByGender()
        val topRaw = statsDao.getTopPlayers()
        val genderDist = playerDao.getGenderDistribution()
        return StatsSummary(
            maleWins = genderWins.find { it.gender == "male" }?.wins ?: 0,
            femaleWins = genderWins.find { it.gender == "female" }?.wins ?: 0,
            maleCount = genderDist.find { it.gender == "male" }?.count ?: 0,
            femaleCount = genderDist.find { it.gender == "female" }?.count ?: 0,
            topPlayers = topRaw.map { TopPlayer(it.id, it.name, genderFromString(it.gender), it.wins) }
        )
    }

    suspend fun getWinsByClass(): Map<String, Int> {
        val raw = statsDao.getWinsByClass()
        val result = mutableMapOf<String, Int>()
        raw.forEach { entry -> listOfNotNull(entry.class1, entry.class2).forEach { cls -> result[cls] = (result[cls] ?: 0) + entry.wins } }
        return result
    }

    suspend fun getWinsByRace(): Map<String, Int> {
        val raw = statsDao.getWinsByRace()
        val result = mutableMapOf<String, Int>()
        raw.forEach { entry -> listOfNotNull(entry.race1, entry.race2).forEach { race -> result[race] = (result[race] ?: 0) + entry.wins } }
        return result
    }

    suspend fun getGenderDistribution(): Map<String, Int> = playerDao.getGenderDistribution().associate { it.gender to it.count }

    suspend fun getClassPopularity(): Map<String, Int> {
        val raw = statsDao.getClassPopularity()
        val result = mutableMapOf<String, Int>()
        raw.forEach { entry -> listOfNotNull(entry.class1, entry.class2).forEach { cls -> result[cls] = (result[cls] ?: 0) + entry.games_count } }
        return result
    }

    suspend fun getRacePopularity(): Map<String, Int> {
        val raw = statsDao.getRacePopularity()
        val result = mutableMapOf<String, Int>()
        raw.forEach { entry -> listOfNotNull(entry.race1, entry.race2).forEach { race -> result[race] = (result[race] ?: 0) + entry.games_count } }
        return result
    }

    suspend fun getClassEfficiency(): Map<String, Float> {
        val raw = statsDao.getClassEfficiency()
        val totalGames = mutableMapOf<String, Int>(); val totalWins = mutableMapOf<String, Int>()
        raw.forEach { entry -> listOfNotNull(entry.class1, entry.class2).forEach { cls -> totalGames[cls] = (totalGames[cls] ?: 0) + entry.total_games; totalWins[cls] = (totalWins[cls] ?: 0) + entry.wins } }
        val result = mutableMapOf<String, Float>()
        totalGames.forEach { (cls, games) -> val wins = totalWins[cls] ?: 0; result[cls] = if (games > 0) wins.toFloat() / games * 100f else 0f }
        return result
    }

    suspend fun getRaceEfficiency(): Map<String, Float> {
        val raw = statsDao.getRaceEfficiency()
        val totalGames = mutableMapOf<String, Int>(); val totalWins = mutableMapOf<String, Int>()
        raw.forEach { entry -> listOfNotNull(entry.race1, entry.race2).forEach { race -> totalGames[race] = (totalGames[race] ?: 0) + entry.total_games; totalWins[race] = (totalWins[race] ?: 0) + entry.wins } }
        val result = mutableMapOf<String, Float>()
        totalGames.forEach { (race, games) -> val wins = totalWins[race] ?: 0; result[race] = if (games > 0) wins.toFloat() / games * 100f else 0f }
        return result
    }

    suspend fun getTopClassRaceCombos(): List<ClassRaceCombo> {
        return statsDao.getTopClassRaceCombos().map { entry ->
            val classes = listOfNotNull(entry.class1, entry.class2).joinToString("/")
            val races = listOfNotNull(entry.race1, entry.race2).joinToString("/")
            ClassRaceCombo(classCombo = classes.ifEmpty { "Без класса" }, raceCombo = races.ifEmpty { "Без расы" }, wins = entry.wins)
        }
    }

    suspend fun getGameDurationStats(): GameDurationStats {
        val stats = gameDao.getGameDurationStats()
        return GameDurationStats(avgDurationMin = (stats.avg_duration ?: 0.0) / 60000.0, totalGames = stats.total_games,
            minDurationMin = (stats.min_duration ?: 0L) / 60000.0, maxDurationMin = (stats.max_duration ?: 0L) / 60000.0)
    }

    suspend fun getPlayerStats(playerId: Long): PlayerStats? {
        val player = playerDao.getPlayerById(playerId)?.toDomain() ?: return null
        val gamesForPlayer = gamePlayerDao.getGamesByPlayer(playerId)
        return PlayerStats(player, gamesForPlayer.size, gamesForPlayer.count { it.isWinner },
            gamesForPlayer.maxOfOrNull { it.currentLevel } ?: 1,
            if (gamesForPlayer.isEmpty()) 1.0 else gamesForPlayer.sumOf { it.currentLevel }.toDouble() / gamesForPlayer.size)
    }


    suspend fun exportGamesCsv(): String {
        val sb = StringBuilder().appendLine("id,date,duration_min,win_level,winner")
        gameDao.getAllGames().first().forEach { game ->
            val players = gamePlayerDao.getGamePlayersOnce(game.id)
            val winner = players.find { it.isWinner }
            val winnerPlayer = winner?.let { playerDao.getPlayerById(it.playerId) }
            sb.appendLine("${game.id},${game.date},${game.duration / 60000},${game.winLevel},${winnerPlayer?.name ?: ""}")
        }
        return sb.toString()
    }

    suspend fun exportStatsCsv(): String {
        val sb = StringBuilder().appendLine("player_id,name,gender,wins,total_games,max_level")
        playerDao.getAllPlayers().first().forEach { p ->
            val stats = getPlayerStats(p.id)
            if (stats != null) sb.appendLine("${p.id},${p.name},${p.gender},${stats.wins},${stats.totalGames},${stats.maxLevel}")
        }
        return sb.toString()
    }

    suspend fun deleteGame(gameId: Long) = gameDao.deleteGame(gameId)

    private fun PlayerEntity.toDomain() = Player(id, name, genderFromString(gender), power, race1, race2, class1, class2, createdAt)
    private fun Player.toEntity() = PlayerEntity(id, name, gender.name.lowercase(), power, race1, race2, class1, class2, createdAt)
    private fun GameEntity.toDomain() = Game(id, date, duration, isActive, winLevel)
    private fun GamePlayerEntity.toDomain(player: Player, useSnapshot: Boolean): GamePlayer {
        val effective = if (useSnapshot) player.copy(
            race1 = race1,
            race2 = race2,
            class1 = class1,
            class2 = class2,
            power = power ?: player.power,
            gender = gender?.let { genderFromString(it) } ?: player.gender
        ) else player
        return GamePlayer(
            id = id,
            gameId = gameId,
            player = effective.copy(power = effective.power.coerceAtLeast(currentLevel)),
            currentLevel = currentLevel,
            isWinner = isWinner
        )
    }
    private fun genderFromString(s: String) = when (s.lowercase()) { "male" -> Gender.MALE; "female" -> Gender.FEMALE; else -> Gender.MALE }
}