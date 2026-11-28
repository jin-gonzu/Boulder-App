package com.boulderapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HalleDao {
    @Query("SELECT * FROM halle ORDER BY name ASC")
    fun getAll(): Flow<List<Halle>>

    @Query(
        "SELECT halle.*, " +
            "(SELECT COUNT(*) FROM boulder WHERE boulder.halle = halle.name) AS boulderCount " +
            "FROM halle ORDER BY name ASC"
    )
    fun getAllMitCount(): Flow<List<HalleMitCount>>

    @Query("SELECT * FROM halle")
    suspend fun getAllSync(): List<Halle>

    @Query("SELECT * FROM halle WHERE name = :name LIMIT 1")
    suspend fun byName(name: String): Halle?

    @Query("SELECT * FROM halle WHERE name = :name LIMIT 1")
    fun byNameFlow(name: String): Flow<Halle?>

    @Query("SELECT * FROM halle WHERE id = :id LIMIT 1")
    suspend fun byId(id: Long): Halle?

    @Query("SELECT COUNT(*) FROM boulder WHERE halle = :name")
    suspend fun boulderCount(name: String): Int

    @Insert
    suspend fun insert(h: Halle): Long

    @Query("UPDATE halle SET name = :neu WHERE id = :id")
    suspend fun updateName(id: Long, neu: String)

    @Update
    suspend fun update(h: Halle)

    @Delete
    suspend fun delete(h: Halle)
}

@Dao
interface BoulderDao {
    @Query("SELECT * FROM boulder WHERE (:nurAktive = 0 OR aktiv = 1) ORDER BY erstelltAm DESC")
    fun getAll(nurAktive: Boolean): Flow<List<Boulder>>

    @Query("SELECT * FROM boulder")
    suspend fun getAllSync(): List<Boulder>

    @Query("SELECT * FROM boulder WHERE id = :id")
    fun getById(id: Long): Flow<Boulder?>

    @Query(
        "SELECT * FROM boulder WHERE (:nurAktive = 0 OR aktiv = 1) AND (" +
            "name LIKE '%' || :q || '%' OR halle LIKE '%' || :q || '%' " +
            "OR sektor LIKE '%' || :q || '%' OR grad LIKE '%' || :q || '%' OR farbe LIKE '%' || :q || '%' " +
            "OR tags LIKE '%' || :q || '%') " +
            "ORDER BY erstelltAm DESC"
    )
    fun search(q: String, nurAktive: Boolean): Flow<List<Boulder>>

    @Insert
    suspend fun insert(b: Boulder): Long

    @Update
    suspend fun update(b: Boulder)

    @Query("UPDATE boulder SET halle = :neu WHERE halle = :alt")
    suspend fun updateHalleName(alt: String, neu: String)

    @Delete
    suspend fun delete(b: Boulder)
}

@Dao
interface BegehungDao {
    @Query(
        "SELECT begehung.*, boulder.id AS b_id, boulder.name AS b_name, boulder.halle AS b_halle, " +
            "boulder.sektor AS b_sektor, boulder.farbe AS b_farbe, boulder.grad AS b_grad, " +
            "boulder.gradBewertung AS b_gradBewertung, " +
            "boulder.tags AS b_tags, boulder.fotoPfad AS b_fotoPfad, boulder.kommentar AS b_kommentar, " +
            "boulder.aktiv AS b_aktiv, boulder.erstelltAm AS b_erstelltAm FROM begehung " +
            "INNER JOIN boulder ON begehung.boulderId = boulder.id ORDER BY begehung.datum DESC"
    )
    fun getAllWithBoulder(): Flow<List<BegehungMitBoulder>>

    @Query("SELECT * FROM begehung WHERE boulderId = :boulderId ORDER BY datum DESC")
    fun getForBoulder(boulderId: Long): Flow<List<Begehung>>

    @Query("SELECT * FROM begehung")
    suspend fun getAllSync(): List<Begehung>

    @Insert
    suspend fun insert(b: Begehung): Long

    @Update
    suspend fun update(b: Begehung)

    @Delete
    suspend fun delete(b: Begehung)

    @Query(
        "SELECT boulder.grad AS grad, COUNT(*) AS count FROM begehung " +
            "INNER JOIN boulder ON begehung.boulderId = boulder.id GROUP BY boulder.grad ORDER BY count DESC"
    )
    fun countPerGrad(): Flow<List<GradCount>>

    @Query("SELECT COUNT(*) AS total, SUM(CASE WHEN typ = 'FLASH' THEN 1 ELSE 0 END) AS flash FROM begehung")
    fun totals(): Flow<Totals>

    @Query(
        "SELECT strftime('%Y-%m', datum / 1000, 'unixepoch', 'localtime') AS monat, COUNT(*) AS count " +
            "FROM begehung GROUP BY monat ORDER BY monat ASC"
    )
    fun countPerMonth(): Flow<List<MonatCount>>

    @Query(
        "SELECT boulder.id AS boulderId, boulder.name AS name, boulder.grad AS grad, COUNT(*) AS anzahl, " +
            "SUM(begehung.versuche) AS versucheSum FROM begehung " +
            "INNER JOIN boulder ON begehung.boulderId = boulder.id GROUP BY boulder.id " +
            "ORDER BY versucheSum DESC LIMIT 5"
    )
    fun topByVersuche(): Flow<List<TopBoulder>>
}
