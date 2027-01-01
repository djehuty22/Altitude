package com.oddrelay.altitude.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.oddrelay.altitude.data.PhotoStorage
import java.io.File
import kotlin.random.Random

/** Affiche 1080 x 1350 du sommet, à partager. */
object SummitShare {
    private const val W = 1080
    private const val H = 1350
    private const val GOLD = 0xFFFFC15E.toInt()
    private const val MINT = 0xFF5CF2B8.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    fun createImage(context: Context, state: AltitudeUiState): Uri {
        val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Ciel
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(),
            intArrayOf(0xFF030912.toInt(), 0xFF0D2B45.toInt(), 0xFF3B4A6B.toInt()), null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = null

        // Étoiles
        val random = Random(2027)
        repeat(160) {
            p.color = WHITE
            p.alpha = random.nextInt(60, 220)
            c.drawCircle(random.nextFloat() * W, random.nextFloat() * 700f, random.nextFloat() * 2.4f + 0.6f, p)
        }

        // Aurore
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        listOf(MINT to 330f, 0xFF64D8FF.toInt() to 400f, 0xFFC29BFF.toInt() to 460f).forEach { (color, y) ->
            val wave = Path().apply {
                moveTo(-60f, y)
                cubicTo(250f, y - 170f, 650f, y + 120f, 1140f, y - 130f)
            }
            p.color = color
            listOf(110f to 14, 60f to 24, 18f to 45).forEach { (width, alpha) ->
                p.strokeWidth = width
                p.alpha = alpha
                c.drawPath(wave, p)
            }
        }
        p.style = Paint.Style.FILL
        p.alpha = 255

        // Halo derrière le sommet
        p.shader = RadialGradient(560f, 520f, 300f, 0x66FFC15E, 0x00FFC15E, Shader.TileMode.CLAMP)
        c.drawCircle(560f, 520f, 300f, p)
        p.shader = null

        // Montagnes
        fun polygon(color: Int, vararg points: Float) {
            p.color = color
            val path = Path()
            path.moveTo(points[0], points[1])
            for (i in 2 until points.size step 2) path.lineTo(points[i], points[i + 1])
            path.close()
            c.drawPath(path, p)
        }
        polygon(0xFF1B3550.toInt(), 0f, 900f, 230f, 690f, 420f, 880f, 830f, 640f, 1080f, 850f, 1080f, 1350f, 0f, 1350f)
        polygon(0xFF102338.toInt(), 0f, 1110f, 560f, 510f, 1080f, 1090f, 1080f, 1350f, 0f, 1350f)
        polygon(0xFFE8F1FA.toInt(), 560f, 510f, 660f, 622f, 608f, 604f, 570f, 650f, 525f, 600f, 462f, 615f)

        // Sentier
        val trail = Path().apply {
            moveTo(150f, 1090f)
            lineTo(760f, 990f)
            lineTo(360f, 870f)
            lineTo(690f, 760f)
            lineTo(480f, 660f)
            lineTo(560f, 515f)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = WHITE
        p.alpha = 90
        c.drawPath(trail, p)

        val measure = PathMeasure(trail, false)
        val progress = state.overallProgress.coerceIn(0f, 1f)
        val climbed = Path()
        measure.getSegment(0f, measure.length * progress, climbed, true)
        p.color = GOLD
        p.strokeWidth = 9f
        c.drawPath(climbed, p)
        p.style = Paint.Style.FILL

        // Un fanion par camp complété
        val camps = state.projects.filter { it.isComplete }.take(12)
        val pos = FloatArray(2)
        camps.forEachIndexed { index, camp ->
            measure.getPosTan(measure.length * progress * (index + 1) / (camps.size + 1), pos, null)
            p.color = WHITE
            c.drawRect(pos[0] - 2f, pos[1] - 48f, pos[0] + 2f, pos[1], p)
            polygon(camp.project.colorHex.toInt(), pos[0] + 2f, pos[1] - 48f, pos[0] + 38f, pos[1] - 37f, pos[0] + 2f, pos[1] - 26f)
        }

        // Le randonneur
        measure.getPosTan(measure.length * progress, pos, null)
        p.color = GOLD
        p.alpha = 70
        c.drawCircle(pos[0], pos[1], 34f, p)
        p.color = WHITE
        c.drawCircle(pos[0], pos[1], 15f, p)

        fun text(value: String, y: Float, size: Float, color: Int, bold: Boolean = false) {
            p.color = color
            p.textSize = size
            p.textAlign = Paint.Align.CENTER
            p.typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            val width = p.measureText(value)
            if (width > W - 100f) p.textSize = size * (W - 100f) / width
            c.drawText(value, W / 2f, y, p)
        }
        text((state.activeSeason?.name ?: "Mon ascension").uppercase(), 100f, 42f, MINT, true)
        text("${state.altitudeMeters} m", 245f, 150f, WHITE, true)
        text(
            if (progress >= 0.999f) "SOMMET CONQUIS !" else "${(progress * 100).toInt()} % de mon sommet",
            310f, 44f, GOLD, true
        )

        val today = PhotoStorage.todayIsoDate()
        val streak = state.habits.maxOfOrNull { it.calculateStreak(today) } ?: 0
        text("${state.completedStepsCount} étapes  •  ${camps.size} camps  •  série de $streak j", 1200f, 42f, WHITE, true)
        text("${state.unlockedEquipmentCount}/${state.equipmentList.size} succès débloqués", 1258f, 34f, GOLD)
        text("ALTITUDE  •  ${PhotoStorage.formatFrenchDate(today)}", 1315f, 26f, 0xFF9BB0C2.toInt())

        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "mon_sommet.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun share(context: Context, uri: Uri) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Mon sommet", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Partager mon sommet"))
    }
}

