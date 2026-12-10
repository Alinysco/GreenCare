package com.greencare.data.local.sqlite

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

data class LegacyObservationRecord(
    val id: Long,
    val legacyPlantName: String,
    val speciesHint: String,
    val obsDateIso: String,
    val obsTimestamp: Long,
    val heightCm: Float?,
    val healthLabel: String,
    val notes: String,
    val photoUri: String?,
    val importedToRoom: Boolean
)

/**
 * Assistant SQLiteOpenHelper dédié à l'importation et à l'archivage d'observations
 * historiques (contrainte technique #3 : usage complémentaire à Room).
 */
class LegacyObservationDbHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_IMPORTED_OBSERVATIONS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_PLANT_NAME TEXT NOT NULL,
                $COL_SPECIES_HINT TEXT NOT NULL,
                $COL_DATE_ISO TEXT NOT NULL,
                $COL_TIMESTAMP INTEGER NOT NULL,
                $COL_HEIGHT_CM REAL,
                $COL_HEALTH_LABEL TEXT NOT NULL,
                $COL_NOTES TEXT NOT NULL,
                $COL_PHOTO_URI TEXT,
                $COL_IMPORTED_TO_ROOM INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_IMPORTED_OBSERVATIONS")
        onCreate(db)
    }

    fun insertLegacyObservation(
        legacyPlantName: String,
        speciesHint: String,
        obsDateIso: String,
        obsTimestamp: Long,
        heightCm: Float?,
        healthLabel: String,
        notes: String,
        photoUri: String?,
        importedToRoom: Boolean = false
    ): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_PLANT_NAME, legacyPlantName)
            put(COL_SPECIES_HINT, speciesHint)
            put(COL_DATE_ISO, obsDateIso)
            put(COL_TIMESTAMP, obsTimestamp)
            if (heightCm != null) put(COL_HEIGHT_CM, heightCm) else putNull(COL_HEIGHT_CM)
            put(COL_HEALTH_LABEL, healthLabel)
            put(COL_NOTES, notes)
            if (photoUri != null) put(COL_PHOTO_URI, photoUri) else putNull(COL_PHOTO_URI)
            put(COL_IMPORTED_TO_ROOM, if (importedToRoom) 1 else 0)
        }
        return db.insert(TABLE_IMPORTED_OBSERVATIONS, null, values)
    }

    fun getAllLegacyObservations(): List<LegacyObservationRecord> {
        val result = mutableListOf<LegacyObservationRecord>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_IMPORTED_OBSERVATIONS,
            null,
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP DESC"
        )
        cursor.use { c ->
            val idxId = c.getColumnIndexOrThrow(COL_ID)
            val idxPlantName = c.getColumnIndexOrThrow(COL_PLANT_NAME)
            val idxSpecies = c.getColumnIndexOrThrow(COL_SPECIES_HINT)
            val idxDateIso = c.getColumnIndexOrThrow(COL_DATE_ISO)
            val idxTs = c.getColumnIndexOrThrow(COL_TIMESTAMP)
            val idxHeight = c.getColumnIndexOrThrow(COL_HEIGHT_CM)
            val idxHealth = c.getColumnIndexOrThrow(COL_HEALTH_LABEL)
            val idxNotes = c.getColumnIndexOrThrow(COL_NOTES)
            val idxPhoto = c.getColumnIndexOrThrow(COL_PHOTO_URI)
            val idxImported = c.getColumnIndexOrThrow(COL_IMPORTED_TO_ROOM)

            while (c.moveToNext()) {
                result.add(
                    LegacyObservationRecord(
                        id = c.getLong(idxId),
                        legacyPlantName = c.getString(idxPlantName),
                        speciesHint = c.getString(idxSpecies),
                        obsDateIso = c.getString(idxDateIso),
                        obsTimestamp = c.getLong(idxTs),
                        heightCm = if (c.isNull(idxHeight)) null else c.getFloat(idxHeight),
                        healthLabel = c.getString(idxHealth),
                        notes = c.getString(idxNotes),
                        photoUri = if (c.isNull(idxPhoto)) null else c.getString(idxPhoto),
                        importedToRoom = c.getInt(idxImported) == 1
                    )
                )
            }
        }
        return result
    }

    fun markAsImported(id: Long): Int {
        val values = ContentValues().apply {
            put(COL_IMPORTED_TO_ROOM, 1)
        }
        return writableDatabase.update(
            TABLE_IMPORTED_OBSERVATIONS,
            values,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteLegacyObservation(id: Long): Int {
        return writableDatabase.delete(
            TABLE_IMPORTED_OBSERVATIONS,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
    }

    fun getCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_IMPORTED_OBSERVATIONS", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    /**
     * Analyse et importe des lignes CSV au format :
     * plante;espece;YYYY-MM-DD;hauteurCm;etat;notes
     */
    fun importCsvLines(csvText: String): Int {
        val parsed = LegacyCsvParser.parseLines(csvText)
        var inserted = 0
        for (row in parsed) {
            val id = insertLegacyObservation(
                legacyPlantName = row.plantName,
                speciesHint = row.speciesHint,
                obsDateIso = row.dateIso,
                obsTimestamp = row.timestamp,
                heightCm = row.heightCm,
                healthLabel = row.healthLabel,
                notes = row.notes,
                photoUri = null,
                importedToRoom = false
            )
            if (id > 0) inserted++
        }
        return inserted
    }

    fun seedInitialLegacyRecordsIfEmpty(demoPhotosDir: File) {
        if (getCount() > 0) return

        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE)
        val legacyFicusPhoto = File(demoPhotosDir, "monstera_v2.png")

        val seeds = listOf(
            LegacyObservationRecord(
                id = 0,
                legacyPlantName = "Monstera du Salon",
                speciesHint = "Monstera deliciosa",
                obsDateIso = fmt.format(now - 75L * dayMs),
                obsTimestamp = now - 75L * dayMs,
                heightCm = 27.5f,
                healthLabel = "BON",
                notes = "Relevé importé depuis ancien carnet : 2 nouvelles feuilles non fenestrées.",
                photoUri = null,
                importedToRoom = false
            ),
            LegacyObservationRecord(
                id = 0,
                legacyPlantName = "Ficus Lyrata Bureau",
                speciesHint = "Ficus lyrata",
                obsDateIso = fmt.format(now - 52L * dayMs),
                obsTimestamp = now - 52L * dayMs,
                heightCm = 54.0f,
                healthLabel = "MOYEN",
                notes = "Relevé précédent : légère poussière sur le feuillage, nettoyage humide effectué.",
                photoUri = if (legacyFicusPhoto.exists()) legacyFicusPhoto.toURI().toString() else null,
                importedToRoom = false
            ),
            LegacyObservationRecord(
                id = 0,
                legacyPlantName = "Basilic Cuisine",
                speciesHint = "Ocimum basilicum",
                obsDateIso = fmt.format(now - 20L * dayMs),
                obsTimestamp = now - 20L * dayMs,
                heightCm = 19.0f,
                healthLabel = "EXCELLENT",
                notes = "Pincement des sommités avant floraison pour densifier les tiges.",
                photoUri = null,
                importedToRoom = false
            )
        )

        seeds.forEach {
            insertLegacyObservation(
                legacyPlantName = it.legacyPlantName,
                speciesHint = it.speciesHint,
                obsDateIso = it.obsDateIso,
                obsTimestamp = it.obsTimestamp,
                heightCm = it.heightCm,
                healthLabel = it.healthLabel,
                notes = it.notes,
                photoUri = it.photoUri,
                importedToRoom = it.importedToRoom
            )
        }
    }

    companion object {
        const val DATABASE_NAME = "greencare_legacy.db"
        const val DATABASE_VERSION = 2
        const val TABLE_IMPORTED_OBSERVATIONS = "imported_observations"

        const val COL_ID = "id"
        const val COL_PLANT_NAME = "legacy_plant_name"
        const val COL_SPECIES_HINT = "species_hint"
        const val COL_DATE_ISO = "obs_date_iso"
        const val COL_TIMESTAMP = "obs_timestamp"
        const val COL_HEIGHT_CM = "height_cm"
        const val COL_HEALTH_LABEL = "health_label"
        const val COL_NOTES = "notes"
        const val COL_PHOTO_URI = "photo_uri"
        const val COL_IMPORTED_TO_ROOM = "imported_to_room"
    }
}

data class ParsedLegacyCsvRow(
    val plantName: String,
    val speciesHint: String,
    val dateIso: String,
    val timestamp: Long,
    val heightCm: Float?,
    val healthLabel: String,
    val notes: String
)

object LegacyCsvParser {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }

    fun parseLines(csvText: String): List<ParsedLegacyCsvRow> {
        val rows = mutableListOf<ParsedLegacyCsvRow>()
        val now = System.currentTimeMillis()
        csvText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .forEach { line ->
                val sep = if (line.contains(';')) ';' else ','
                val parts = line.split(sep).map { it.trim() }
                if (parts.isEmpty() || parts[0].equals("plante", ignoreCase = true)) return@forEach

                val plantName = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@forEach
                val speciesHint = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "Espèce inconnue"
                val dateStr = parts.getOrNull(2)?.takeIf { it.isNotBlank() }
                    ?: isoFormat.format(now)
                val ts = runCatching { isoFormat.parse(dateStr)?.time }.getOrNull() ?: now
                val heightCm = parts.getOrNull(3)?.replace(',', '.')?.toFloatOrNull()
                val health = normalizeHealthLabel(parts.getOrNull(4).orEmpty())
                val notes = parts.getOrNull(5)?.takeIf { it.isNotBlank() }
                    ?: "Observation importée depuis archive CSV."

                rows.add(
                    ParsedLegacyCsvRow(
                        plantName = plantName,
                        speciesHint = speciesHint,
                        dateIso = dateStr,
                        timestamp = ts,
                        heightCm = heightCm,
                        healthLabel = health,
                        notes = notes
                    )
                )
            }
        return rows
    }

    fun normalizeHealthLabel(raw: String): String {
        val upper = raw.trim().uppercase(Locale.ROOT)
        return when {
            upper.contains("EXC") -> "EXCELLENT"
            upper.contains("BON") || upper.contains("GOOD") -> "BON"
            upper.contains("FRAG") || upper.contains("FAIB") || upper.contains("MAL") -> "FRAGILE"
            upper.contains("MOY") -> "MOYEN"
            else -> "BON"
        }
    }
}
