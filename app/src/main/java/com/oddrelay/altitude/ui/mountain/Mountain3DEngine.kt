package com.oddrelay.altitude.ui.mountain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Point ou direction en 3D (x : est-ouest, y : hauteur, z : nord-sud). */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val l = length()
        return if (l > 1e-5f) Vec3(x / l, y / l, z / l) else Vec3(0f, 1f, 0f)
    }
}

/** Couleur en espace linéaire, chaque canal de 0 à 1. */
data class LinearRgb(val r: Float, val g: Float, val b: Float) {
    fun lerp(other: LinearRgb, t: Float): LinearRgb {
        val u = t.coerceIn(0f, 1f)
        return LinearRgb(
            r + (other.r - r) * u,
            g + (other.g - g) * u,
            b + (other.b - b) * u
        )
    }

    operator fun times(s: Float) = LinearRgb(r * s, g * s, b * s)
}

/** Point 3D projeté à l'écran, pour l'aperçu Compose. */
data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val depth: Float,
    val scale: Float
)

/** Triangle du maillage simplifié de l'aperçu. */
data class TerrainTriangle(
    val a: Vec3,
    val b: Vec3,
    val c: Vec3,
    val normal: Vec3,
    val avgHeight: Float,
    val center: Vec3,
    val color: LinearRgb
)

/** Sapin de l'aperçu : position du pied et taille. */
data class PineTree3D(val base: Vec3, val scale: Float)

/** Calculs du paysage : relief, sentier, couleurs, saisons et projection. */
object Mountain3DEngine {
    // Dimensions du monde. HALF_SPAN est la demi-largeur du terrain central.
    const val WORLD_SIZE = 260f
    const val HALF_SPAN = 130f
    // Tout terrain sous cette hauteur est recouvert d'eau (lacs)
    const val WATER_LEVEL = -0.4f
    const val LOOK_AT_Y = 18f

    // Couleurs de base du paysage
    val COLOR_FOREST = srgbHexToLinear(0x2F4A2C)
    val COLOR_MEADOW = srgbHexToLinear(0x66733F)
    val COLOR_ROCK = srgbHexToLinear(0x6E665E)
    val COLOR_SNOW = srgbHexToLinear(0xF2F6FA)
    val COLOR_LAKE = srgbHexToLinear(0x2D6680)

    // Résolution du maillage de l'aperçu (OpenGL utilise 200 x 200)
    const val PREVIEW_GRID_SIZE = 44

    val triangles: List<TerrainTriangle> by lazy { buildPreviewMesh() }
    val trailPoints: List<Vec3> by lazy { buildTrailPoints(200) }
    val trees: List<PineTree3D> by lazy { buildPreviewTrees() }
    val summitPoint: Vec3 by lazy { trailPointAt(1f) }
    val baseCampPoint: Vec3 by lazy { trailPointAt(0f) }

    /** Valeur pseudo-aléatoire de 0 à 1, toujours la même pour un même (x, z). */
    fun hs(x: Double, z: Double): Double {
        val s = sin(x * 127.1 + z * 311.7) * 43758.5453
        return s - floor(s)
    }

    fun hsF(x: Float, z: Float): Float = hs(x.toDouble(), z.toDouble()).toFloat()

    /** Bruit lissé : interpolation entre les valeurs aléatoires des coins. */
    fun nz(x: Double, z: Double): Double {
        val i = floor(x)
        val j = floor(z)
        val u = x - i
        val v = z - j
        val a = u * u * (3.0 - 2.0 * u)
        val b = v * v * (3.0 - 2.0 * v)
        val h00 = hs(i, j)
        val h10 = hs(i + 1.0, j)
        val h01 = hs(i, j + 1.0)
        val h11 = hs(i + 1.0, j + 1.0)
        val l0 = h00 + (h10 - h00) * a
        val l1 = h01 + (h11 - h01) * a
        return l0 + (l1 - l0) * b
    }

    /** Somme de 5 couches de bruit : de grandes formes, puis de fins détails. */
    fun fbm(x: Double, z: Double): Double {
        var s = 0.0
        var a = 0.5
        var cx = x
        var cz = z
        for (o in 0 until 5) {
            s += a * nz(cx, cz)
            cx *= 2.1
            cz *= 2.1
            a *= 0.5
        }
        return s
    }

    fun fbmF(x: Float, z: Float): Float = fbm(x.toDouble(), z.toDouble()).toFloat()

    /** Hauteur du sol en (x, z) : montagne centrale, vallée à lacs, puis chaînes au loin. */
    fun heightAt(x: Float, z: Float): Float {
        val dx = x.toDouble()
        val dz = z.toDouble()
        val d = hypot(dx, dz)
        val p = (1.0 - d / 75.0).coerceAtLeast(0.0)
        val ridge = 1.0 - abs(2.0 * fbm(dx * 0.06 + 3.0, dz * 0.06) - 1.0)
        val h = p.pow(1.7) * 52.0 +
            (fbm(dx * 0.07, dz * 0.07) - 0.5) * 14.0 * (0.35 + p) +
            (fbm(dx * 0.02 + 9.0, dz * 0.02) - 0.5) * 10.0 +
            ridge.pow(3.0) * 11.0 * p +
            (fbm(dx * 0.5, dz * 0.5) - 0.5) * 1.6 * p
        // Île : le terrain plonge sous le lac avant les bords, avec une côte irrégulière
        val coast = d + (fbm(dx * 0.04 + 7.0, dz * 0.04) - 0.5) * 20.0
        val edge = smoothstep(coast.toFloat(), 88f, 120f)
        // Vallée parsemée de lacs autour de la montagne
        val pond = (fbm(dx * 0.075, dz * 0.075) * 14.0 - 5.1).toFloat()
        val core = maxOf(h.toFloat() * (1f - edge) + pond * edge, minOf(1.2f, pond))
        return if (d > 100.0) maxOf(core, rangeHeight(x, z)) else core
    }

    /** Sentier en spirale : t = 0 au camp de base, t = 1 au sommet. */
    fun trailPointAt(t: Float): Vec3 {
        val u = t.coerceIn(0f, 1f)
        val a = 0.9f + u * 5.2f
        val r = 60f * (1f - u) // camp de base plus bas
        val x = sin(a) * r
        val z = cos(a) * r
        return Vec3(x, heightAt(x, z) + 0.5f, z)
    }

    /** Direction du sentier en t, pour orienter le randonneur. */
    fun trailTangentAt(t: Float): Vec3 {
        val e = 0.008f
        val p0 = trailPointAt((t - e).coerceIn(0f, 1f))
        val p1 = trailPointAt((t + e).coerceIn(0f, 1f))
        return (p1 - p0).normalized()
    }

    /** Transition douce de 0 à 1 lorsque x passe de minVal à maxVal. */
    fun smoothstep(x: Float, minVal: Float, maxVal: Float): Float {
        if (x <= minVal) return 0f
        if (x >= maxVal) return 1f
        val t = (x - minVal) / (maxVal - minVal)
        return t * t * (3f - 2f * t)
    }

    /** Vallée, collines et deux rangées de montagnes, selon la distance r au centre. */
    fun rangeHeight(x: Float, z: Float): Float {
        val r = hypot(x.toDouble(), z.toDouble()).toFloat()
        val a = kotlin.math.atan2(-z, x)
        // Fond de vallée : les creux deviennent des lacs
        val valley = Mountain3DEngine.fbmF(x * 0.075f, z * 0.075f) * 14f - 5.3f
        // Montée de la deuxième rangée entre r = 125 et 200, puis redescente
        val rise = Mountain3DEngine.smoothstep(r, 125f, 200f) * (1f - 0.6f * Mountain3DEngine.smoothstep(r, 250f, 295f))
        val irregular = 0.3f + 1.15f * Mountain3DEngine.smoothstep(
            Mountain3DEngine.fbmF(kotlin.math.cos(a) * 2.4f + 5f, kotlin.math.sin(a) * 2.4f), 0.3f, 0.66f)
        // Bruit plus large et plus lisse : pentes moins abruptes
        val ridgeNoise = (nz(x * 0.015 + 31.0, z * 0.015) * 0.8 + nz(x * 0.035, z * 0.035 + 9.0) * 0.2).toFloat()
        val crest = 1f - kotlin.math.abs(2f * ridgeNoise - 1f)
        // Collines qui comblent l'espace entre la montagne et les crêtes
        val foothills = Mountain3DEngine.smoothstep(r, 100f, 135f) * (1f - Mountain3DEngine.smoothstep(r, 185f, 230f)) *
            (3f + Mountain3DEngine.fbmF(x * 0.045f + 17f, z * 0.045f) * 16f)
        var h = valley + foothills + rise * irregular * (5f + crest.pow(1.7f) * 39f)
        // Dernière rangée : augmenter 125f pour des sommets plus hauts
        if (r > 310f) {
            val v = (r - 310f) / 85f
            val peak = Mountain3DEngine.fbmF(kotlin.math.cos(a) * 7f + 11f, kotlin.math.sin(a) * 7f)
            h += kotlin.math.sin(v * PI.toFloat()) * (14f + 125f * peak * peak)
        }
        return h
    }

    // Saison selon le mois de l'appareil
    private val month = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
    val isWinter = month == java.util.Calendar.DECEMBER || month <= java.util.Calendar.MARCH
    val isAutumn = month == java.util.Calendar.SEPTEMBER || month == java.util.Calendar.OCTOBER

    /** Couleur du sol selon la hauteur, la pente, la saison et les rivages. */
    fun terrainColor(x: Float, y: Float, z: Float, normalY: Float): LinearRgb {
        val n = fbmF(x * 0.25f, z * 0.25f)
        var c = COLOR_FOREST.lerp(COLOR_MEADOW, n)
        c = c.lerp(COLOR_ROCK, smoothstep(y + n * 8f, 16f, 26f))
        if (normalY < 0.72f) {
            c = c.lerp(COLOR_ROCK, 0.7f)
        }
        if (normalY > 0.55f) {
            c = c.lerp(COLOR_SNOW, smoothstep(y + n * 12f, 35f, 41f))
        }
        if (isWinter) {
            c = c.lerp(COLOR_SNOW, if (normalY > 0.6f) 0.8f else 0.3f)
        } else if (isAutumn) {
            val leaf = srgbHexToLinear(if (n > 0.5f) 0xB4521F else 0xC9962C)
            c = c.lerp(leaf, 0.35f * (1f - smoothstep(y, 14f, 24f)))
        }
        // Rivages de sable et de roche
        if (y < 1.1f) {
            val shore = srgbHexToLinear(if (fbmF(x * 0.7f, z * 0.7f) > 0.5f) 0x7D766C else 0xBFA77A)
            c = c.lerp(shore, 1f - smoothstep(y, 0f, 1.1f))
        }
        val detail = 0.8f + fbmF(x * 0.9f, z * 0.9f) * 0.4f
        return c * detail
    }

    /** Convertit une couleur hexadécimale (0xRRGGBB) en espace linéaire. */
    fun srgbHexToLinear(hex: Int): LinearRgb {
        fun ch(v: Int): Float {
            val s = v / 255f
            return if (s <= 0.04045f) s / 12.92f else ((s + 0.055f) / 1.055f).pow(2.4f)
        }
        return LinearRgb(
            ch((hex ushr 16) and 0xFF),
            ch((hex ushr 8) and 0xFF),
            ch(hex and 0xFF)
        )
    }

    /** Conversion inverse : canal linéaire vers une valeur d'écran de 0 à 255. */
    fun linearToSrgbByte(v: Float): Int {
        val c = v.coerceIn(0f, 1f)
        val s = if (c <= 0.0031308f) c * 12.92f else 1.055f * c.pow(1f / 2.4f) - 0.055f
        return (s * 255f).toInt().coerceIn(0, 255)
    }

    /** Projection 3D vers 2D, utilisée seulement par l'aperçu Compose. */
    fun project(
        point: Vec3,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
        width: Float,
        height: Float
    ): ProjectedPoint {
        val ang = yawDeg * (PI.toFloat() / 180f)
        val camDist = (128f / zoom.coerceIn(0.6f, 2.8f)).coerceIn(35f, 160f)
        val pitchRad = pitchDeg.coerceIn(5f, 40f) * (PI.toFloat() / 180f)
        val camY = (LOOK_AT_Y + 4f) + camDist * sin(pitchRad)
        val horizDist = camDist * cos(pitchRad)
        val camX = sin(ang) * horizDist
        val camZ = cos(ang) * horizDist

        // Axes de la caméra, visée un peu haute pour dégager le drapeau
        val lookY = LOOK_AT_Y + 4f
        val forward = Vec3(-camX, lookY - camY, -camZ).normalized()
        val right = forward.cross(Vec3(0f, 1f, 0f)).normalized()
        val up = right.cross(forward).normalized()

        val rel = Vec3(point.x - camX, point.y - camY, point.z - camZ)
        val xCam = rel.dot(right)
        val yCam = rel.dot(up)
        val zCam = rel.dot(forward).coerceAtLeast(1f)

        val fovDeg = if (width < height) 58f else 42f
        val focal = (height * 0.5f) / kotlin.math.tan(fovDeg * 0.5f * PI.toFloat() / 180f)
        val scale = focal / zCam

        return ProjectedPoint(
            x = width * 0.5f + xCam * scale,
            y = height * 0.5f - yCam * scale,
            depth = zCam,
            scale = scale
        )
    }

    /** Maillage allégé pour l'aperçu dans Android Studio. */
    private fun buildPreviewMesh(): List<TerrainTriangle> {
        val span = 82f
        val grid = PREVIEW_GRID_SIZE
        val step = (span * 2f) / grid
        val list = ArrayList<TerrainTriangle>(grid * grid * 2)

        val heights = Array(grid + 1) { i ->
            FloatArray(grid + 1) { j ->
                heightAt(-span + i * step, -span + j * step)
            }
        }

        for (i in 0 until grid) {
            for (j in 0 until grid) {
                val x0 = -span + i * step
                val x1 = x0 + step
                val z0 = -span + j * step
                val z1 = z0 + step

                val v00 = Vec3(x0, heights[i][j], z0)
                val v10 = Vec3(x1, heights[i + 1][j], z0)
                val v01 = Vec3(x0, heights[i][j + 1], z1)
                val v11 = Vec3(x1, heights[i + 1][j + 1], z1)

                if ((i + j) % 2 == 0) {
                    list.add(createPreviewTriangle(v00, v01, v10))
                    list.add(createPreviewTriangle(v10, v01, v11))
                } else {
                    list.add(createPreviewTriangle(v00, v01, v11))
                    list.add(createPreviewTriangle(v00, v11, v10))
                }
            }
        }
        return list
    }

    /** Calcule la normale et la couleur d'un triangle. */
    private fun createPreviewTriangle(a: Vec3, b: Vec3, c: Vec3): TerrainTriangle {
        var n = (b - a).cross(c - a).normalized()
        if (n.y < 0f) n = n * -1f
        val avgH = (a.y + b.y + c.y) / 3f
        val center = Vec3((a.x + b.x + c.x) / 3f, avgH, (a.z + b.z + c.z) / 3f)
        val color = terrainColor(center.x, center.y, center.z, n.y)
        return TerrainTriangle(a, b, c, n, avgH, center, color)
    }

    /** Points le long du sentier, pour le tracer. */
    private fun buildTrailPoints(segments: Int): List<Vec3> =
        (0..segments).map { i -> trailPointAt(i.toFloat() / segments.toFloat()) }

    /** Place les sapins de l'aperçu, hors de l'eau et loin du camp. */
    private fun buildPreviewTrees(): List<PineTree3D> {
        val result = ArrayList<PineTree3D>(220)
        var i = 0
        while (result.size < 220 && i < 6000) {
            val x = (hsF(i.toFloat(), 1f) - 0.5f) * 140f
            val z = (hsF(i.toFloat(), 2f) - 0.5f) * 140f
            val y = heightAt(x, z)
            i++
            if (y < 0f || y > 17f + hsF((i - 1).toFloat(), 3f) * 7f) continue
            if (hypot((x - 47f).toDouble(), (z - 37.3f).toDouble()) < 8.0) continue
            if (fbmF(x * 0.08f + 5f, z * 0.08f) < 0.4f) continue
            result.add(PineTree3D(Vec3(x, y, z), 0.7f + hsF((i - 1).toFloat(), 4f) * 0.75f))
        }
        return result
    }
}

