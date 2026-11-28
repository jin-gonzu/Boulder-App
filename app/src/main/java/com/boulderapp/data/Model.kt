package com.boulderapp.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class GradSystem { EUROPAEISCH, EIGENES }

data class GradStufe(
    val name: String,
    val beschreibung: String = ""
)

fun stufenZuJson(stufen: List<GradStufe>): String {
    val arr = JSONArray()
    stufen.forEach { s ->
        arr.put(JSONObject().put("name", s.name).put("beschreibung", s.beschreibung))
    }
    return arr.toString()
}

fun stufenAusJson(json: String?): List<GradStufe> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            GradStufe(name = o.optString("name"), beschreibung = o.optString("beschreibung"))
        }
    } catch (e: Exception) {
        emptyList()
    }
}

@Entity(
    tableName = "halle",
    indices = [Index(value = ["name"], unique = true)]
)
data class Halle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val system: GradSystem = GradSystem.EUROPAEISCH,
    val stufenJson: String = "[]"
)

data class HalleMitCount(
    @Embedded val halle: Halle,
    @ColumnInfo(name = "boulderCount") val boulderCount: Int
)

// Subjektive Einschätzung, ob der Setter-Grad passt
enum class GradBewertung(val label: String) {
    PASST("Passt"),
    ZU_LEICHT("Zu leicht"),
    ZU_SCHWER("Zu schwer")
}

@Entity(tableName = "boulder")
data class Boulder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val halle: String,
    val sektor: String,
    val farbe: String,
    val grad: String,
    val gradBewertung: GradBewertung? = null,
    val tags: String = "",
    val fotoPfad: String? = null,
    val kommentar: String = "",
    val aktiv: Boolean = true,
    val erstelltAm: Long = System.currentTimeMillis()
)

enum class BegehungsTyp(val label: String) {
    FLASH("Flash"),
    TOP("Top"),
    PROJEKT("Projekt")
}

@Entity(
    tableName = "begehung",
    foreignKeys = [
        ForeignKey(
            entity = Boulder::class,
            parentColumns = ["id"],
            childColumns = ["boulderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("boulderId")]
)
data class Begehung(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val boulderId: Long,
    val datum: Long = System.currentTimeMillis(),
    val typ: BegehungsTyp,
    val versuche: Int,
    val notiz: String = ""
)

data class BegehungMitBoulder(
    @Embedded val begehung: Begehung,
    @Embedded(prefix = "b_") val boulder: Boulder
)

data class GradCount(
    @ColumnInfo(name = "grad") val grad: String,
    @ColumnInfo(name = "count") val count: Int
)

data class Totals(
    @ColumnInfo(name = "total") val total: Int,
    @ColumnInfo(name = "flash") val flash: Int?
)

data class MonatCount(
    @ColumnInfo(name = "monat") val monat: String,
    @ColumnInfo(name = "count") val count: Int
)

data class TopBoulder(
    @ColumnInfo(name = "boulderId") val boulderId: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "grad") val grad: String,
    @ColumnInfo(name = "anzahl") val anzahl: Int,
    @ColumnInfo(name = "versucheSum") val versucheSum: Int
)
