package com.munchkin.tracker.data.dao

import androidx.room.*

@Dao
interface StatsDao {
    @Query("SELECT gp.gender, COUNT(*) as wins FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE gp.is_winner = 1 AND g.is_active = 0 GROUP BY gp.gender")
    suspend fun getWinsByGender(): List<GenderWinCount>

    @Query("SELECT p.id, p.name, p.gender, COUNT(*) as wins FROM game_players gp INNER JOIN players p ON p.id = gp.player_id INNER JOIN games g ON g.id = gp.game_id WHERE gp.is_winner = 1 AND g.is_active = 0 GROUP BY p.id ORDER BY wins DESC LIMIT 10")
    suspend fun getTopPlayers(): List<PlayerWinCount>

    @Query("SELECT gp.class1, gp.class2, COUNT(*) as wins FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE gp.is_winner = 1 AND g.is_active = 0 GROUP BY gp.class1, gp.class2")
    suspend fun getWinsByClass(): List<ClassWinCount>

    @Query("SELECT gp.race1, gp.race2, COUNT(*) as wins FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE gp.is_winner = 1 AND g.is_active = 0 GROUP BY gp.race1, gp.race2")
    suspend fun getWinsByRace(): List<RaceWinCount>

    @Query("SELECT gp.class1, gp.class2, COUNT(*) as games_count FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE g.is_active = 0 GROUP BY gp.class1, gp.class2")
    suspend fun getClassPopularity(): List<ClassPopularityCount>

    @Query("SELECT gp.race1, gp.race2, COUNT(*) as games_count FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE g.is_active = 0 GROUP BY gp.race1, gp.race2")
    suspend fun getRacePopularity(): List<RacePopularityCount>

    @Query("SELECT gp.class1, gp.class2, COUNT(*) as total_games, SUM(CASE WHEN gp.is_winner = 1 THEN 1 ELSE 0 END) as wins FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE g.is_active = 0 GROUP BY gp.class1, gp.class2")
    suspend fun getClassEfficiency(): List<ClassEfficiencyCount>

    @Query("SELECT gp.race1, gp.race2, COUNT(*) as total_games, SUM(CASE WHEN gp.is_winner = 1 THEN 1 ELSE 0 END) as wins FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE g.is_active = 0 GROUP BY gp.race1, gp.race2")
    suspend fun getRaceEfficiency(): List<RaceEfficiencyCount>

    @Query("SELECT gp.class1, gp.class2, gp.race1, gp.race2, COUNT(*) as wins FROM game_players gp INNER JOIN games g ON g.id = gp.game_id WHERE gp.is_winner = 1 AND g.is_active = 0 GROUP BY gp.class1, gp.class2, gp.race1, gp.race2 ORDER BY wins DESC LIMIT 10")
    suspend fun getTopClassRaceCombos(): List<ClassRaceComboCount>
}
