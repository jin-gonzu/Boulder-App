package com.boulderapp.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class BoulderRepository(private val db: AppDatabase, private val context: Context) {

    // Hallen
    fun hallen(): Flow<List<Halle>> = db.halleDao().getAll()
    suspend fun addHalle(name: String): Halle {
        val trimmed = name.trim()
        db.halleDao().byName(trimmed)?.let { return it }
        val id = db.halleDao().insert(Halle(name = trimmed))
        return Halle(id = id, name = trimmed)
    }

    fun hallenMitCount(): Flow<List<HalleMitCount>> = db.halleDao().getAllMitCount()
    fun halleByName(name: String): Flow<Halle?> = db.halleDao().byNameFlow(name)

    suspend fun addHalleMitSystem(name: String, system: GradSystem, stufen: List<GradStufe>): Halle {
        val h = addHalle(name)
        val aktualisiert = h.copy(system = system, stufenJson = stufenZuJson(stufen))
        if (aktualisiert != h) db.halleDao().update(aktualisiert)
        return aktualisiert
    }

    // Name und/oder System ändern; Boulder werden bei Namensänderung mit umbenannt.
    // false wenn der neue Name schon vergeben ist.
    suspend fun updateHalle(h: Halle, neuerName: String, system: GradSystem, stufen: List<GradStufe>): Boolean {
        val neu = neuerName.trim()
        if (neu.isBlank()) return false
        val kollission = db.halleDao().byName(neu)
        if (kollission != null && kollission.id != h.id) return false
        val alt = db.halleDao().byId(h.id) ?: return false
        val geaendert = h.copy(name = neu, system = system, stufenJson = stufenZuJson(stufen))
        db.withTransaction {
            db.halleDao().update(geaendert)
            if (alt.name != neu) db.boulderDao().updateHalleName(alt.name, neu)
        }
        return true
    }

    // Löschen nur möglich, wenn keine Boulder mehr in dieser Halle liegen
    suspend fun deleteHalleIfEmpty(h: Halle): Boolean {
        if (db.halleDao().boulderCount(h.name) > 0) return false
        db.halleDao().delete(h)
        return true
    }

    // Boulder
    fun allBoulder(nurAktive: Boolean = true): Flow<List<Boulder>> = db.boulderDao().getAll(nurAktive)
    fun searchBoulder(q: String, nurAktive: Boolean = true): Flow<List<Boulder>> = db.boulderDao().search(q, nurAktive)
    fun boulderById(id: Long): Flow<Boulder?> = db.boulderDao().getById(id)
    suspend fun insertBoulder(b: Boulder) = db.boulderDao().insert(b)

    // Inaktive Boulder sind schreibgeschützt — Updates werden ignoriert
    suspend fun updateBoulder(b: Boulder) {
        if (b.aktiv) db.boulderDao().update(b)
    }

    // Auch archivierte (inaktive) Boulder sind löschbar
    suspend fun deleteBoulder(b: Boulder) {
        b.fotoPfad?.let { File(it).delete() }
        db.boulderDao().delete(b)
    }

    // Endgültig archivieren (z. B. Wand neu geschraubt) — danach nicht mehr änderbar
    suspend fun deaktivieren(b: Boulder) {
        if (b.aktiv) db.boulderDao().update(b.copy(aktiv = false))
    }

    // Begehungen
    fun begehungenWithBoulder() = db.begehungDao().getAllWithBoulder()
    fun begehungenForBoulder(id: Long) = db.begehungDao().getForBoulder(id)
    suspend fun insertBegehung(b: Begehung) = db.begehungDao().insert(b)
    suspend fun updateBegehung(b: Begehung) = db.begehungDao().update(b)
    suspend fun deleteBegehung(b: Begehung) = db.begehungDao().delete(b)

    // Statistik
    fun countPerGrad() = db.begehungDao().countPerGrad()
    fun totals() = db.begehungDao().totals()
    fun perMonth() = db.begehungDao().countPerMonth()
    fun topByVersuche() = db.begehungDao().topByVersuche()

    // Fotos lokal speichern (auf max. 1600px skaliert, damit Galerie-Fotos nicht riesig werden)
    private val maxFotoKante = 1600

    suspend fun saveBitmap(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val seiten = maxOf(bitmap.width, bitmap.height)
        val bmp = if (seiten > maxFotoKante) {
            Bitmap.createScaledBitmap(
                bitmap,
                maxFotoKante * bitmap.width / seiten,
                maxFotoKante * bitmap.height / seiten,
                true
            )
        } else bitmap
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        file.absolutePath
    }

    suspend fun saveUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        val bitmap = decodeDownscaled(uri) ?: return@withContext null
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        file.absolutePath
    }

    private suspend fun decodeDownscaled(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxFotoKante &&
            bounds.outHeight / (sample * 2) >= maxFotoKante
        ) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }

    // Foto-Datei endgültig entfernen (beim Entfernen/Ersetzen im Formular)
    suspend fun deleteFoto(pfad: String) = withContext(Dispatchers.IO) {
        runCatching { File(pfad).delete() }
    }

    // Export als JSON (Backup / später Import)
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val boulder = db.boulderDao().getAllSync()
        val begehungen = db.begehungDao().getAllSync()
        val hallen = db.halleDao().getAllSync()
        val hArr = JSONArray()
        hallen.forEach { h ->
            hArr.put(JSONObject().put("id", h.id).put("name", h.name))
        }
        val bArr = JSONArray()
        boulder.forEach { b ->
            bArr.put(
                JSONObject()
                    .put("id", b.id).put("name", b.name).put("halle", b.halle)
                    .put("sektor", b.sektor).put("farbe", b.farbe).put("grad", b.grad)
                    .put("gradBewertung", b.gradBewertung?.name ?: JSONObject.NULL)
                    .put("tags", b.tags).put("fotoPfad", b.fotoPfad ?: JSONObject.NULL)
                    .put("kommentar", b.kommentar).put("aktiv", b.aktiv).put("erstelltAm", b.erstelltAm)
            )
        }
        val gArr = JSONArray()
        begehungen.forEach { g ->
            gArr.put(
                JSONObject()
                    .put("id", g.id).put("boulderId", g.boulderId).put("datum", g.datum)
                    .put("typ", g.typ.name).put("versuche", g.versuche).put("notiz", g.notiz)
            )
        }
        JSONObject().put("hallen", hArr).put("boulder", bArr).put("begehungen", gArr).toString(2)
    }
}
