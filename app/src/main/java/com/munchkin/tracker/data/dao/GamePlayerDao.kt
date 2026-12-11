package com.munchkin.tracker.data.dao

import androidx.room.*
import com.munchkin.tracker.data.entity.GamePlayerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GamePlayerDao {
    @Query("SELECT * FROM game_players WHERE game_id = :gameId")
    fun getGamePlayers(gameId: Long): Flow<List<GamePlayerEntity>>

    @Query("SELECT * FROM game_players WHERE game_id = :gameId")
    suspend fun getGamePlayersOnce(gameId: Long): List<GamePlayerEntity>

    @Query("SELECT * FROM game_players WHERE id = :id")
    suspend fun getById(id: Long): GamePlayerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGamePlayer(gp: GamePlayerEntity): Long

    @Query("UPDATE game_players SET current_level = :level WHERE id = :id")
    suspend fun updateLevel(id: Long, level: Int)

    @Query("UPDATE game_players SET is_winner = 1 WHERE id = :id")
    suspend fun setWinner(id: Long)

    @Query("""SELECT gp.* FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE gp.player_id = :playerId AND g.is_active = 0 ORDER BY gp.id DESC""")
    suspend fun getGamesByPlayer(playerId: Long): List<GamePlayerEntity>

    @Query(
        """
        UPDATE game_players SET
            race1 = (SELECT race1 FROM players WHERE players.id = game_players.player_id),
            race2 = (SELECT race2 FROM players WHERE players.id = game_players.player_id),
            class1 = (SELECT class1 FROM players WHERE players.id = game_players.player_id),
            class2 = (SELECT class2 FROM players WHERE players.id = game_players.player_id),
            power = MAX((SELECT power FROM players WHERE players.id = game_players.player_id), current_level),
            gender = (SELECT gender FROM players WHERE players.id = game_players.player_id)
        WHERE game_id = :gameId
        """
    )
    suspend fun snapshotFromPlayers(gameId: Long)
}