package com.boulderapp

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.boulderapp.data.AppDatabase
import com.boulderapp.data.BoulderRepository

class BoulderApplication : Application() {

    companion object {
        // Legt die halle-Tabelle an und übernimmt die bisher als Freitext
        // gespeicherten Hallennamen aus bestehenden Bouldern.
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS halle " +
                        "(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_halle_name ON halle(name)")
                db.execSQL(
                    "INSERT OR IGNORE INTO halle(name) " +
                        "SELECT DISTINCT TRIM(halle) FROM boulder " +
                        "WHERE halle IS NOT NULL AND TRIM(halle) != ''"
                )
            }
        }

        // Fügt das Schwierigkeitssystem pro Halle hinzu; bestehende Hallen
        // bekommen das europäische Standard-System (Font-Skala).
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE halle ADD COLUMN system TEXT NOT NULL DEFAULT 'EUROPAEISCH'"
                )
                db.execSQL(
                    "ALTER TABLE halle ADD COLUMN stufenJson TEXT NOT NULL DEFAULT '[]'"
                )
            }
        }

        // Fügt die subjektive Grad-Bewertung hinzu; bestehende Boulder
        // bleiben unbewertet (NULL).
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE boulder ADD COLUMN gradBewertung TEXT")
            }
        }

        // "Nicht aktiv" für Boulder, die es nach dem Neu-Schrauben der Wand nicht
        // mehr gibt; bestehende Boulder bleiben aktiv (DEFAULT 1).
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE boulder ADD COLUMN aktiv INTEGER NOT NULL DEFAULT 1")
            }
        }
    }

    val database by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "boulder.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
            .build()
    }
    val repository by lazy { BoulderRepository(database, applicationContext) }
}
