package com.greencare.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.greencare.data.local.room.GreenCareDatabase
import com.greencare.data.local.room.entity.CareScheduleEntity
import com.greencare.data.local.room.entity.ObservationEntity
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.data.local.room.entity.PlantProblemEntity
import com.greencare.data.local.sqlite.LegacyObservationDbHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * Génère des photographies botaniques nettes et pré-remplit le jardin initial.
 */
object DemoDataSeeder {

    suspend fun seedIfEmpty(
        context: Context,
        roomDb: GreenCareDatabase,
        legacyDbHelper: LegacyObservationDbHelper
    ) = withContext(Dispatchers.IO) {
        val photosDir = File(context.filesDir, "photos").apply { mkdirs() }
        ensureSamplePhotos(photosDir)
        legacyDbHelper.seedInitialLegacyRecordsIfEmpty(photosDir)

        val plantDao = roomDb.plantDao()
        if (plantDao.getPlantCount() > 0) return@withContext

        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        val aloeHealthyImg = File(photosDir, "aloe_healthy_v2.png").toURI().toString()
        val aloeYellowImg = File(photosDir, "aloe_yellowing_v2.png").toURI().toString()
        val basilicImg = File(photosDir, "basilic_bush_v2.png").toURI().toString()
        val monsteraImg = File(photosDir, "monstera_v2.png").toURI().toString()
        val lavandeImg = File(photosDir, "lavande_v2.png").toURI().toString()

        val aloeId = plantDao.insertPlant(
            PlantEntity(
                name = "Mon aloe",
                species = "Aloe vera",
                scientificName = "Aloe vera",
                acquisitionDate = now - 15L * dayMs,
                photoUri = aloeHealthyImg,
                location = "Salon lumineux",
                lightNeed = "Lumineuse, sans soleil direct",
                waterNeed = "Modérée, espacée — laisser sécher le terreau",
                wateringFrequencyDays = 14,
                healthStatus = "Bonne santé",
                notes = "Substrat bien drainé avec billes d'argile au fond du pot."
            )
        )

        val basilicId = plantDao.insertPlant(
            PlantEntity(
                name = "Mon basilic",
                species = "Ocimum basilicum",
                scientificName = "Ocimum basilicum L.",
                acquisitionDate = now - 30L * dayMs,
                photoUri = basilicImg,
                location = "Rebord fenêtre Cuisine",
                lightNeed = "Plein soleil doux (5-6h/jour)",
                waterNeed = "Sol légèrement humide en continu",
                wateringFrequencyDays = 2,
                healthStatus = "Excellente santé",
                notes = "Pincement hebdomadaire des tiges pour stimuler le feuillage."
            )
        )

        val monsteraId = plantDao.insertPlant(
            PlantEntity(
                name = "Mon monstera",
                species = "Monstera deliciosa",
                scientificName = "Monstera deliciosa Liebm.",
                acquisitionDate = now - 70L * dayMs,
                photoUri = monsteraImg,
                location = "Séjour fenêtre Est",
                lightNeed = "Lumière indirecte vive",
                waterNeed = "Arrosage modéré (laisser sécher 3 cm)",
                wateringFrequencyDays = 7,
                healthStatus = "Bonne santé",
                notes = "Tuteur en fibre de coco installé, nouvelles feuilles découpées."
            )
        )

        val lavandeId = plantDao.insertPlant(
            PlantEntity(
                name = "Ma lavande",
                species = "Lavande vraie",
                scientificName = "Lavandula angustifolia Mill.",
                acquisitionDate = now - 95L * dayMs,
                photoUri = lavandeImg,
                location = "Balcon Sud",
                lightNeed = "Plein soleil",
                waterNeed = "Arrosage léger, tolère la sécheresse",
                wateringFrequencyDays = 10,
                healthStatus = "Bonne santé",
                notes = "Taillée après floraison estivale."
            )
        )

        val scheduleDao = roomDb.careScheduleDao()
        scheduleDao.insertSchedule(
            CareScheduleEntity(
                plantId = aloeId,
                taskType = "ARROSAGE",
                title = "Arroser Mon aloe",
                scheduledDate = now + dayMs,
                frequencyDays = 14,
                notes = "Laisser sécher complètement le terreau avant d'arroser.",
                reminderEnabled = true,
                isCompleted = false
            )
        )
        scheduleDao.insertSchedule(
            CareScheduleEntity(
                plantId = basilicId,
                taskType = "FERTILISATION",
                title = "Fertilisation – Mon basilic",
                scheduledDate = now + 2L * dayMs,
                frequencyDays = 14,
                notes = "Apport nutritif doux pour aromatiques après arrosage.",
                reminderEnabled = true,
                isCompleted = false
            )
        )
        scheduleDao.insertSchedule(
            CareScheduleEntity(
                plantId = monsteraId,
                taskType = "ARROSAGE",
                title = "Arrosage – Mon monstera",
                scheduledDate = now,
                frequencyDays = 7,
                notes = "Arroser à l'eau tempérée si le dessus est sec.",
                reminderEnabled = true,
                isCompleted = false
            )
        )
        scheduleDao.insertSchedule(
            CareScheduleEntity(
                plantId = lavandeId,
                taskType = "TAILLE",
                title = "Taille légère – Ma lavande",
                scheduledDate = now + 5L * dayMs,
                frequencyDays = 0,
                notes = "Nettoyer les tiges sèches au-dessus des jeunes pousses.",
                reminderEnabled = false,
                isCompleted = false
            )
        )

        val obsDao = roomDb.observationDao()
        obsDao.insertObservation(
            ObservationEntity(
                plantId = aloeId,
                observationDate = now - 2L * dayMs,
                note = "Feuilles en bon état, verte et ferme.",
                heightCm = 28.5f,
                healthState = "EXCELLENT",
                photoUri = aloeHealthyImg,
                source = "MANUEL"
            )
        )
        obsDao.insertObservation(
            ObservationEntity(
                plantId = aloeId,
                observationDate = now - 15L * dayMs,
                note = "Deux feuilles commencent à jaunir.",
                heightCm = 26.0f,
                healthState = "MOYEN",
                photoUri = aloeYellowImg,
                source = "MANUEL"
            )
        )
        obsDao.insertObservation(
            ObservationEntity(
                plantId = basilicId,
                observationDate = now - 4L * dayMs,
                note = "Feuillage très dense et aromatique après pincement.",
                heightCm = 24.0f,
                healthState = "EXCELLENT",
                photoUri = basilicImg,
                source = "MANUEL"
            )
        )
        obsDao.insertObservation(
            ObservationEntity(
                plantId = monsteraId,
                observationDate = now - 6L * dayMs,
                note = "Nouvelle feuille ouverte avec belles découpures.",
                heightCm = 46.0f,
                healthState = "BON",
                photoUri = monsteraImg,
                source = "MANUEL"
            )
        )

        val problemDao = roomDb.plantProblemDao()
        problemDao.insertProblem(
            PlantProblemEntity(
                plantId = aloeId,
                category = "Feuilles jaunes",
                title = "Feuilles jaunes",
                symptoms = "Deux feuilles jaunissent.",
                severity = "MODERE",
                recommendedAdvice = "Vérifier l'humidité du terreau.",
                correctiveActions = "Vérification du drainage.",
                status = "EN_TRAITEMENT",
                reportedDate = now - 7L * dayMs
            )
        )
        problemDao.insertProblem(
            PlantProblemEntity(
                plantId = lavandeId,
                category = "Parasites",
                title = "Pucerons sur jeunes tiges",
                symptoms = "Petits amas collants sous les boutons floraux.",
                severity = "FAIBLE",
                recommendedAdvice = "Pulvériser de l'eau avec savon noir doux le soir.",
                correctiveActions = "Pulvérisation réalisée à deux reprises ; plante rétablie.",
                status = "RESOLU",
                reportedDate = now - 20L * dayMs,
                resolvedDate = now - 12L * dayMs
            )
        )
    }

    fun ensureSamplePhotos(photosDir: File) {
        drawAloeRosette(
            targetFile = File(photosDir, "aloe_healthy_v2.png"),
            yellowLowerLeaves = false,
            ceramicPot = false
        )
        drawAloeRosette(
            targetFile = File(photosDir, "aloe_yellowing_v2.png"),
            yellowLowerLeaves = true,
            ceramicPot = false
        )
        drawAloeRosette(
            targetFile = File(photosDir, "sample_aloe_succulent.png"),
            yellowLowerLeaves = false,
            ceramicPot = true
        )
        drawBasilPlant(File(photosDir, "basilic_bush_v2.png"))
        drawMonsteraPlant(File(photosDir, "monstera_v2.png"))
        drawMonsteraPlant(File(photosDir, "sample_monstera_leaf.png"))
        drawLavenderPlant(File(photosDir, "lavande_v2.png"))
        drawLavenderPlant(File(photosDir, "sample_lavender_flower.png"))
        drawAloeFerox(File(photosDir, "aloe_ferox_v2.png"))
    }

    private fun drawSunlitBackdrop(canvas: Canvas, width: Int, height: Int, topHex: String, bottomHex: String) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor(topHex), Color.parseColor(bottomHex), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Halo lumineux fenêtre
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.78f, height * 0.2f, width * 0.65f,
                Color.argb(120, 255, 253, 240),
                Color.argb(0, 255, 253, 240),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glow)

        // Table en bois/pierre floutée
        val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 92, 82, 68)
        }
        canvas.drawRect(0f, height * 0.76f, width.toFloat(), height.toFloat(), surfacePaint)
    }

    private fun drawPot(canvas: Canvas, cx: Float, topY: Float, ceramicPot: Boolean) {
        val bodyColor = if (ceramicPot) Color.parseColor("#E3DED2") else Color.parseColor("#B6633E")
        val shadeColor = if (ceramicPot) Color.parseColor("#C9C2B3") else Color.parseColor("#944C2D")
        val rimColor = if (ceramicPot) Color.parseColor("#ECE8DD") else Color.parseColor("#C9754D")

        val potPath = Path().apply {
            moveTo(cx - 105f, topY)
            lineTo(cx + 105f, topY)
            lineTo(cx + 76f, topY + 130f)
            lineTo(cx - 76f, topY + 130f)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - 105f, topY, cx + 105f, topY,
                rimColor, shadeColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(potPath, paint)

        if (!ceramicPot) {
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bodyColor }
            canvas.drawRoundRect(RectF(cx - 115f, topY - 18f, cx + 115f, topY + 14f), 8f, 8f, rimPaint)
        }

        val soilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4E3929") }
        canvas.drawOval(RectF(cx - 98f, topY - 22f, cx + 98f, topY + 4f), soilPaint)
    }

    private fun drawAloeRosette(targetFile: File, yellowLowerLeaves: Boolean, ceramicPot: Boolean) {
        if (targetFile.exists() && targetFile.length() > 0) return
        val w = 640
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawSunlitBackdrop(canvas, w, h, "#EFECE3", "#D2DAC9")

        val cx = w / 2f
        val baseY = 335f
        drawPot(canvas, cx, baseY, ceramicPot)

        // Feuilles d'aloe charnues en éventail
        val blades = listOf(
            Triple(-52f, 235f, true),
            Triple(50f, 225f, true),
            Triple(-32f, 265f, false),
            Triple(31f, 260f, false),
            Triple(-14f, 285f, false),
            Triple(13f, 280f, false),
            Triple(0f, 250f, false)
        )

        val specklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(115, 235, 248, 220) }

        blades.forEach { (angle, len, isOuter) ->
            canvas.save()
            canvas.translate(cx, baseY - 10f)
            canvas.rotate(angle)
            val leafPath = Path().apply {
                moveTo(-26f, 0f)
                quadTo(-20f, -len * 0.55f, 0f, -len)
                quadTo(20f, -len * 0.55f, 26f, 0f)
                close()
            }
            val bladePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = if (yellowLowerLeaves && isOuter) {
                    LinearGradient(
                        0f, 0f, 0f, -len,
                        intArrayOf(Color.parseColor("#3B7A43"), Color.parseColor("#9EB538"), Color.parseColor("#DFC12E")),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    LinearGradient(
                        0f, 0f, 0f, -len,
                        Color.parseColor("#2B6B36"),
                        Color.parseColor("#4F9351"),
                        Shader.TileMode.CLAMP
                    )
                }
            }
            canvas.drawPath(leafPath, bladePaint)
            for (s in 1..4) {
                canvas.drawOval(RectF(-7f + (s % 2) * 8f, -len * (0.2f * s), -1f + (s % 2) * 8f, -len * (0.2f * s) + 6f), specklePaint)
            }
            canvas.restore()
        }

        saveBitmap(targetFile, bmp)
    }

    private fun drawAloeFerox(targetFile: File) {
        if (targetFile.exists() && targetFile.length() > 0) return
        val w = 640
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawSunlitBackdrop(canvas, w, h, "#CFE4F5", "#B6CFAD")

        val cx = w / 2f
        val baseY = 395f
        val stalkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B6E38")
            strokeWidth = 14f
        }
        canvas.drawLine(cx, baseY - 20f, cx, 95f, stalkPaint)

        // Épis orange vif
        val spikePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(cx, 70f, cx, 210f, Color.parseColor("#FF5722"), Color.parseColor("#E64A19"), Shader.TileMode.CLAMP)
        }
        canvas.drawOval(RectF(cx - 28f, 60f, cx + 28f, 205f), spikePaint)
        canvas.drawOval(RectF(cx - 56f, 105f, cx - 20f, 215f), spikePaint)
        canvas.drawOval(RectF(cx + 20f, 110f, cx + 56f, 220f), spikePaint)

        // Rosette vert glauque
        listOf(-58f, -34f, -12f, 14f, 36f, 58f).forEach { deg ->
            canvas.save()
            canvas.translate(cx, baseY)
            canvas.rotate(deg)
            val p = Path().apply {
                moveTo(-24f, 0f)
                quadTo(-16f, -95f, 0f, -185f)
                quadTo(16f, -95f, 24f, 0f)
                close()
            }
            val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3D6E48") }
            canvas.drawPath(p, leafPaint)
            canvas.restore()
        }
        saveBitmap(targetFile, bmp)
    }

    private fun drawBasilPlant(targetFile: File) {
        if (targetFile.exists() && targetFile.length() > 0) return
        val w = 640
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawSunlitBackdrop(canvas, w, h, "#F0EFE6", "#D9E2CF")

        val cx = w / 2f
        val baseY = 335f
        drawPot(canvas, cx, baseY, ceramicPot = false)

        val leafOffsets = listOf(
            Triple(-95f, -55f, -35f),
            Triple(95f, -55f, 35f),
            Triple(-55f, -110f, -20f),
            Triple(55f, -110f, 20f),
            Triple(0f, -135f, 0f),
            Triple(-85f, -145f, -28f),
            Triple(85f, -145f, 28f),
            Triple(-35f, -185f, -10f),
            Triple(35f, -185f, 10f),
            Triple(0f, -215f, 0f)
        )
        val veinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 210, 242, 185)
            strokeWidth = 3f
        }
        leafOffsets.forEachIndexed { idx, (dx, dy, rot) ->
            canvas.save()
            canvas.translate(cx + dx, baseY + dy)
            canvas.rotate(rot)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (idx % 2 == 0) Color.parseColor("#2E7D32") else Color.parseColor("#43A047")
            }
            canvas.drawOval(RectF(-44f, -58f, 44f, 58f), paint)
            canvas.drawLine(0f, -45f, 0f, 45f, veinPaint)
            canvas.restore()
        }
        saveBitmap(targetFile, bmp)
    }

    private fun drawMonsteraPlant(targetFile: File) {
        if (targetFile.exists() && targetFile.length() > 0) return
        val w = 640
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawSunlitBackdrop(canvas, w, h, "#ECECE4", "#D0DCCB")

        val cx = w / 2f
        val baseY = 340f
        drawPot(canvas, cx, baseY, ceramicPot = true)

        val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#25522B")
            strokeWidth = 9f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val leafCoords = listOf(
            Triple(-115f, 175f, -25f),
            Triple(115f, 185f, 25f),
            Triple(-40f, 120f, -10f),
            Triple(55f, 135f, 15f)
        )
        val slitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE2D5")
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
        }
        leafCoords.forEachIndexed { i, (dx, topY, rot) ->
            val p = Path().apply {
                moveTo(cx, baseY - 10f)
                quadTo(cx + dx * 0.45f, (baseY + topY) / 2f, cx + dx, topY)
            }
            canvas.drawPath(p, stemPaint)
            canvas.save()
            canvas.translate(cx + dx, topY)
            canvas.rotate(rot)
            val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (i % 2 == 0) Color.parseColor("#1B5E20") else Color.parseColor("#2E7D32")
            }
            canvas.drawOval(RectF(-68f, -84f, 68f, 84f), lp)
            canvas.drawLine(-64f, -22f, -20f, -8f, slitPaint)
            canvas.drawLine(64f, -22f, 20f, -8f, slitPaint)
            canvas.drawLine(-62f, 22f, -20f, 14f, slitPaint)
            canvas.drawLine(62f, 22f, 20f, 14f, slitPaint)
            canvas.restore()
        }
        saveBitmap(targetFile, bmp)
    }

    private fun drawLavenderPlant(targetFile: File) {
        if (targetFile.exists() && targetFile.length() > 0) return
        val w = 640
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawSunlitBackdrop(canvas, w, h, "#EFEBF5", "#D7D2E4")

        val cx = w / 2f
        val baseY = 345f
        drawPot(canvas, cx, baseY, ceramicPot = false)

        val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C7F5E")
            strokeWidth = 5f
        }
        val flowerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6A3FA0") }
        val flowerLight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8F67C2") }

        for (i in -4..4) {
            val topX = cx + i * 28f
            val topY = 105f + abs(i) * 14f
            canvas.drawLine(cx + i * 10f, baseY - 12f, topX, topY, stemPaint)
            canvas.drawOval(RectF(topX - 10f, topY - 40f, topX + 10f, topY + 28f), flowerPaint)
            canvas.drawCircle(topX, topY - 26f, 7f, flowerLight)
        }
        saveBitmap(targetFile, bmp)
    }

    private fun saveBitmap(targetFile: File, bmp: Bitmap) {
        FileOutputStream(targetFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()
    }
}
