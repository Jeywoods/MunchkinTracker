package com.munchkin.tracker.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE game_players ADD COLUMN race1 TEXT")
        database.execSQL("ALTER TABLE game_players ADD COLUMN race2 TEXT")
        database.execSQL("ALTER TABLE game_players ADD COLUMN class1 TEXT")
        database.execSQL("ALTER TABLE game_players ADD COLUMN class2 TEXT")
        database.execSQL("ALTER TABLE game_players ADD COLUMN power INTEGER")
        database.execSQL("ALTER TABLE game_players ADD COLUMN gender TEXT")
        database.execSQL(
            """
            UPDATE game_players SET
                race1 = (SELECT race1 FROM players WHERE players.id = game_players.player_id),
                race2 = (SELECT race2 FROM players WHERE players.id = game_players.player_id),
                class1 = (SELECT class1 FROM players WHERE players.id = game_players.player_id),
                class2 = (SELECT class2 FROM players WHERE players.id = game_players.player_id),
                power = (SELECT power FROM players WHERE players.id = game_players.player_id),
                gender = (SELECT gender FROM players WHERE players.id = game_players.player_id)
            """.trimIndent()
        )
    }
}
