package com.boulderapp.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "halle",
    indices = [Index(value = ["name"], unique = true)]
)
data class Halle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

data class HalleMitCount(
    @Embedded val halle: Halle,
    @ColumnInfo(name = "boulderCount") val boulderCount: Int
)

@Entity(tableName = "boulder")
data class Boulder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val halle: String,
    val sektor: String,
    val farbe: String,
    val grad: String,
    val tags: String = "",
    val fotoPfad: String? = null,
    val kommentar: String = "",
    val erstelltAm: Long = System.currentTimeMillis()
)

enum class BegehungsTyp { FLASH, TOP, PROJEKT }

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
