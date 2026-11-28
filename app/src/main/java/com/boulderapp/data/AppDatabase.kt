package com.boulderapp.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Halle::class, Boulder::class, Begehung::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun halleDao(): HalleDao
    abstract fun boulderDao(): BoulderDao
    abstract fun begehungDao(): BegehungDao
}
