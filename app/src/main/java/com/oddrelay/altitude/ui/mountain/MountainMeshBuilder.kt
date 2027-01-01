package com.oddrelay.altitude.ui.mountain

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class MeshBuffer(
    val vertexBuffer: FloatBuffer,
    val indexBuffer: ShortBuffer? = null,
    val vertexCount: Int,
    val indexCount: Int = 0,
    val floatsPerVertex: Int
)

class CloudData(
    val x: Float,
    val y: Float,
    val z: Float,
    val scaleX: Float,
    val scaleY: Float
)

class MountainSceneData(
    val terrain: MeshBuffer,
    val range: MeshBuffer,
    val leafMesh: MeshBuffer,
    val leafInstances: FloatBuffer,
    val leafCount: Int,
    val water: MeshBuffer,
    val treeMesh: MeshBuffer,
    val treeInstances: FloatBuffer,
    val treeCount: Int,
    val rockMesh: MeshBuffer,
    val rockInstances: FloatBuffer,
    val rockCount: Int,
    val trailRibbon: MeshBuffer,
    val skyDome: MeshBuffer,
    val stars: FloatBuffer,
    val starCount: Int,
    val clouds: List<CloudData>,
    val unitSphere: MeshBuffer,
    val unitCone4: MeshBuffer,
    val unitCone7: MeshBuffer,
    val unitCylinder6: MeshBuffer,
    val unitCylinder8: MeshBuffer,
    val unitBox: MeshBuffer,
    val unitQuad: MeshBuffer,
    val flagBasePositions: FloatArray,
    val flagIndexBuffer: ShortBuffer,
    val flagIndexCount: Int,
    val flagVertexCount: Int,
    val grainBitmap: Bitmap,
    val cloudBitmap: Bitmap
)

object MountainMeshBuilder {
    private const val TERRAIN_GRID = 180 // 32,761 vertices (<65,535 ushort limit), 64,800 triangles

    @Volatile
    private var cachedData: MountainSceneData? = null

    fun getOrBuild(): MountainSceneData {
        cachedData?.let { return it }
        synchronized(this) {
            cachedData?.let { return it }
            val built = buildAll()
            cachedData = built
            return built
        }
    }

    private fun buildAll(): MountainSceneData {
        val terrain = buildTerrain()
        val water = buildWaterPlane()
        val treeMesh = buildCombinedPineTree()
        val (treeInstances, treeCount) = buildTreeInstances(leafy = false)
        val leafMesh = buildLeafTree()
        val (leafInstances, leafCount) = buildTreeInstances(leafy = true)
        val rockMesh = buildDodecahedron()
        val (rockInstances, rockCount) = buildRockInstances()
        val trailRibbon = buildTrailRibbon(200)
        val skyDome = buildSphere(radius = 500f, widthSegments = 24, heightSegments = 16, insideOut = true)
        val (stars, starCount) = buildStars(900)
        val clouds = buildClouds(90)
        val (flagPos, flagIdx, flagVertCount) = buildFlagPlane(width = 4f, height = 2.2f, segX = 8)

        return MountainSceneData(
            terrain = terrain,
            range = buildRange(),
            leafMesh = leafMesh,
            leafInstances = leafInstances,
            leafCount = leafCount,
            water = water,
            treeMesh = treeMesh,
            treeInstances = treeInstances,
            treeCount = treeCount,
            rockMesh = rockMesh,
            rockInstances = rockInstances,
            rockCount = rockCount,
            trailRibbon = trailRibbon,
            skyDome = skyDome,
            stars = stars,
            starCount = starCount,
            clouds = clouds,
            unitSphere = buildSphere(radius = 1f, widthSegments = 14, heightSegments = 10, insideOut = false),
            unitCone4 = buildCone(radius = 1f, height = 1f, radialSegments = 4, flatShaded = true),
            unitCone7 = buildCone(radius = 1f, height = 1f, radialSegments = 7, flatShaded = true),
            unitCylinder6 = buildCylinder(topR = 1f, bottomR = 1f, height = 1f, radialSegments = 6),
            unitCylinder8 = buildCylinder(topR = 0.75f, bottomR = 1f, height = 1f, radialSegments = 8),
            unitBox = buildBox(),
            unitQuad = buildQuad(),
            flagBasePositions = flagPos,
            flagIndexBuffer = flagIdx,
            flagIndexCount = flagIdx.capacity(),
            flagVertexCount = flagVertCount,
            grainBitmap = buildGrainBitmap(256),
            cloudBitmap = buildCloudBitmap(128)
        )
    }

    private fun buildTerrain(): MeshBuffer {
        val grid = TERRAIN_GRID
        val side = grid + 1
        val span = Mountain3DEngine.HALF_SPAN
        val step = Mountain3DEngine.WORLD_SIZE / grid

        val heights = FloatArray(side * side)
        for (j in 0..grid) {
            val z = -span + j * step
            val rowOff = j * side
            for (i in 0..grid) {
                val x = -span + i * step
                heights[rowOff + i] = Mountain3DEngine.heightAt(x, z)
            }
        }

        // Interleaved: pos(3) + normal(3) + color(3) + uv(2) = 11 floats
        val floatsPerVertex = 11
        val vBuf = allocFloat(side * side * floatsPerVertex)

        for (j in 0..grid) {
            val z = -span + j * step
            val v = j.toFloat() / grid.toFloat()
            val jPrev = (j - 1).coerceAtLeast(0)
            val jNext = (j + 1).coerceAtMost(grid)
            val dzSpan = (jNext - jPrev) * step
            for (i in 0..grid) {
                val x = -span + i * step
                val u = i.toFloat() / grid.toFloat()
                val y = heights[j * side + i]

                val iPrev = (i - 1).coerceAtLeast(0)
                val iNext = (i + 1).coerceAtMost(grid)
                val dxSpan = (iNext - iPrev) * step

                val hL = heights[j * side + iPrev]
                val hR = heights[j * side + iNext]
                val hD = heights[jPrev * side + i]
                val hU = heights[jNext * side + i]

                val dhdX = (hR - hL) / dxSpan
                val dhdZ = (hU - hD) / dzSpan
                val n = Vec3(-dhdX, 1f, -dhdZ).normalized()

                val c = Mountain3DEngine.terrainColor(x, y, z, n.y)

                vBuf.put(x); vBuf.put(y); vBuf.put(z)
                vBuf.put(n.x); vBuf.put(n.y); vBuf.put(n.z)
                vBuf.put(c.r); vBuf.put(c.g); vBuf.put(c.b)
                vBuf.put(u); vBuf.put(v)
            }
        }
        vBuf.position(0)

        val indexCount = grid * grid * 6
        val iBuf = allocShort(indexCount)
        for (j in 0 until grid) {
            val row0 = j * side
            val row1 = (j + 1) * side
            for (i in 0 until grid) {
                val v00 = (row0 + i).toShort()
                val v10 = (row0 + i + 1).toShort()
                val v01 = (row1 + i).toShort()
                val v11 = (row1 + i + 1).toShort()
                // CCW facing +Y
                iBuf.put(v00); iBuf.put(v01); iBuf.put(v10)
                iBuf.put(v10); iBuf.put(v01); iBuf.put(v11)
            }
        }
        iBuf.position(0)

        return MeshBuffer(vBuf, iBuf, side * side, indexCount, floatsPerVertex)
    }

    // Feuillus : mêmes couleurs selon la saison que sur le web
    private fun buildLeafTree(): MeshBuffer {
        if (Mountain3DEngine.isWinter) return buildBareTree()
        val month = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
        val low = if (Mountain3DEngine.isWinter) 0x8D8A86 else if (Mountain3DEngine.isAutumn) 0xC8701F else 0x4F7A35
        val high = if (Mountain3DEngine.isWinter) 0xAAA8A5 else if (Mountain3DEngine.isAutumn) 0xD9A62C else 0x638C3C
        val out = ArrayList<Float>(1024)
        appendCylinderFlat(out, 0.18f, 0.25f, 1.2f, 5, 0.5f, Mountain3DEngine.srgbHexToLinear(0x4A3425))
        appendCylinderFlat(out, 1.25f, 0.55f, 0.9f, 7, 1.55f, Mountain3DEngine.srgbHexToLinear(low))
        appendConeFlat(out, 1.25f, 1.4f, 7, 2.7f, Mountain3DEngine.srgbHexToLinear(high))
        val arr = out.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), null, arr.size / 9, 0, 9)
    }

    // Feuillu d'hiver : tronc et branches nues, avec un peu de neige dessus
    private fun buildBareTree(): MeshBuffer {
        val out = ArrayList<Float>(2048)
        val bark = Mountain3DEngine.srgbHexToLinear(0x2E1D12)
        val snow = Mountain3DEngine.COLOR_SNOW
        appendBranch(out, Vec3(0f, -0.1f, 0f), Vec3(0f, 2.3f, 0f), 0.22f, 0.11f, bark)
        appendBranch(out, Vec3(0f, 2.3f, 0f), Vec3(0.1f, 3.5f, -0.05f), 0.11f, 0.03f, bark)
        // (hauteur de départ, bout de la branche)
        val branches = listOf(
            1.3f to Vec3(1.15f, 2.3f, 0.2f),
            1.6f to Vec3(-1.05f, 2.5f, -0.4f),
            1.9f to Vec3(0.2f, 2.8f, 1.0f),
            2.2f to Vec3(-0.3f, 3.2f, -0.9f),
            2.5f to Vec3(0.75f, 3.4f, -0.3f),
            2.7f to Vec3(-0.7f, 3.5f, 0.35f)
        )
        for ((startY, end) in branches) {
            val start = Vec3(0f, startY, 0f)
            appendBranch(out, start, end, 0.13f, 0.05f, bark)
            // Brindille à mi-chemin
            val middle = start + (end - start) * 0.55f
            appendBranch(out, middle, middle + Vec3(end.z * 0.3f, 0.55f, -end.x * 0.3f), 0.07f, 0.03f, bark)
            // Juste une touche de neige près du bout
            val lift = Vec3(0f, 0.09f, 0f)
            val snowStart = start + (end - start) * 0.78f
            appendBranch(out, snowStart + lift, end + lift * 0.7f, 0.04f, 0.015f, snow)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), null, arr.size / 9, 0, 9)
    }

    // Tube à trois faces entre deux points
    private fun appendBranch(out: MutableList<Float>, from: Vec3, to: Vec3, r0: Float, r1: Float, color: LinearRgb) {
        val axis = (to - from).normalized()
        val helper = if (kotlin.math.abs(axis.y) > 0.9f) Vec3(1f, 0f, 0f) else Vec3(0f, 1f, 0f)
        val u = axis.cross(helper).normalized()
        val v = axis.cross(u)
        fun ring(i: Int): Vec3 {
            val angle = i / 3f * 2f * PI.toFloat()
            return u * cos(angle) + v * sin(angle)
        }
        for (i in 0 until 3) {
            val a = ring(i)
            val b = ring(i + 1)
            val normal = (a + b).normalized()
            val p0 = from + a * r0
            val p1 = from + b * r0
            val p2 = to + a * r1
            val p3 = to + b * r1
            pushVertexPNC(out, p0, normal, color)
            pushVertexPNC(out, p1, normal, color)
            pushVertexPNC(out, p2, normal, color)
            pushVertexPNC(out, p1, normal, color)
            pushVertexPNC(out, p3, normal, color)
            pushVertexPNC(out, p2, normal, color)
        }
    }

    // Chaîne de montagnes : anneau irrégulier et deuxième rangée plus pâle
    private fun buildRange(): MeshBuffer {
        val around = 300
        val rings = 48
        val side = around + 1
        val points = Array((rings + 1) * side) { n ->
            val a = (n % side).toFloat() / around * 2f * PI.toFloat()
            val r = 100f + (n / side).toFloat() / rings * 295f
            val x = kotlin.math.cos(a) * r
            val z = -kotlin.math.sin(a) * r
            val h = Mountain3DEngine.rangeHeight(x, z) - 0.25f // juste sous le terrain central
            Vec3(x, h, z)
        }

        val vBuf = allocFloat((rings + 1) * side * 11)
        for (j in 0..rings) {
            for (i in 0..around) {
                val p = points[j * side + i]
                val east = points[j * side + (i + 1) % around] - points[j * side + (i - 1 + around) % around]
                val out = points[(j + 1).coerceAtMost(rings) * side + i] - points[(j - 1).coerceAtLeast(0) * side + i]
                var normal = out.cross(east).normalized()
                if (normal.y < 0f) normal = normal * -1f

                val snowStart = if (Mountain3DEngine.isWinter) 4f else 18f
                var c = Mountain3DEngine.srgbHexToLinear(0x2C4636)
                    .lerp(Mountain3DEngine.srgbHexToLinear(0x5D6470), Mountain3DEngine.smoothstep(p.y, 10f, 24f))
                    .lerp(Mountain3DEngine.COLOR_SNOW, Mountain3DEngine.smoothstep(p.y, snowStart, snowStart + 12f))
                if (p.y < 1.1f) {
                    c = c.lerp(Mountain3DEngine.srgbHexToLinear(0xBFA77A), 1f - Mountain3DEngine.smoothstep(p.y, 0f, 1.1f))
                }
                val distance = 100f + j * 295f / rings
                val near = Mountain3DEngine.terrainColor(p.x, p.y, p.z, normal.y)
                c = near.lerp(c, Mountain3DEngine.smoothstep(distance, 185f, 240f))
                if (j * 295f / rings > 210f) c = c.lerp(Mountain3DEngine.srgbHexToLinear(0x6F86AD), 0.5f)

                vBuf.put(p.x); vBuf.put(p.y); vBuf.put(p.z)
                vBuf.put(normal.x); vBuf.put(normal.y); vBuf.put(normal.z)
                vBuf.put(c.r); vBuf.put(c.g); vBuf.put(c.b)
                vBuf.put(i.toFloat() / around * 8f); vBuf.put(j.toFloat() / rings * 2f)
            }
        }
        vBuf.position(0)

        val indexCount = around * rings * 6
        val iBuf = allocShort(indexCount)
        for (j in 0 until rings) {
            for (i in 0 until around) {
                val v00 = (j * side + i).toShort()
                val v10 = (j * side + i + 1).toShort()
                val v01 = ((j + 1) * side + i).toShort()
                val v11 = ((j + 1) * side + i + 1).toShort()
                iBuf.put(v00); iBuf.put(v01); iBuf.put(v10)
                iBuf.put(v10); iBuf.put(v01); iBuf.put(v11)
            }
        }
        iBuf.position(0)
        return MeshBuffer(vBuf, iBuf, (rings + 1) * side, indexCount, 11)
    }

    private fun buildWaterPlane(): MeshBuffer {
        val s = 260f // les lacs s'arrêtent sous la chaîne de montagnes
        val k = s / Mountain3DEngine.HALF_SPAN // garde la même taille de vagues
        val y = Mountain3DEngine.WATER_LEVEL
        // pos(3) + normal(3) + uv(2) = 8 floats
        val verts = floatArrayOf(
            -s, y, -s,  0f, 1f, 0f,  0f, 0f,
            -s, y,  s,  0f, 1f, 0f,  0f, k,
             s, y, -s,  0f, 1f, 0f,  k, 0f,
             s, y, -s,  0f, 1f, 0f,  k, 0f,
            -s, y,  s,  0f, 1f, 0f,  0f, k,
             s, y,  s,  0f, 1f, 0f,  k, k
        )
        return MeshBuffer(toFloatBuffer(verts), null, 6, 0, 8)
    }

    // Sapins givrés en hiver
    private fun treeColor(hex: Int): LinearRgb {
        val c = Mountain3DEngine.srgbHexToLinear(hex)
        return if (Mountain3DEngine.isWinter) c.lerp(Mountain3DEngine.COLOR_SNOW, 0.35f) else c
    }

    private fun buildCombinedPineTree(): MeshBuffer {
        // Trunk + 3 cone tiers from monde(), non-indexed flat shaded: pos(3)+normal(3)+color(3)=9 floats
        val out = ArrayList<Float>(1024)
        appendCylinderFlat(out, 0.18f, 0.25f, 1.2f, 5, 0.5f, Mountain3DEngine.srgbHexToLinear(0x4A3425))
        appendConeFlat(out, 1.15f, 1.8f, 7, 1.6f, treeColor(0x1B3522))
        appendConeFlat(out, 0.90f, 1.6f, 7, 2.5f, treeColor(0x224029))
        appendConeFlat(out, 0.60f, 1.5f, 7, 3.35f, treeColor(0x2B4D30))
        val arr = out.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), null, arr.size / 9, 0, 9)
    }

    private fun buildTreeInstances(leafy: Boolean): Pair<FloatBuffer, Int> {
        val list = ArrayList<FloatArray>(4200)
        var i = 0
        while (list.size < 4200 && i < 40000) {
            val fi = i.toFloat()
            val x = (Mountain3DEngine.hsF(fi, 1f) - 0.5f) * 200f
            val z = (Mountain3DEngine.hsF(fi, 2f) - 0.5f) * 200f
            val y = Mountain3DEngine.heightAt(x, z)
            val maxY = 17f + Mountain3DEngine.hsF(fi, 3f) * 7f
            val distCamp = hypot((x - 47f).toDouble(), (z - 37.3f).toDouble())
            if (y >= 0f && y <= maxY && distCamp >= 8.0 && Mountain3DEngine.fbmF(x * 0.07f + 5f, z * 0.07f) >= 0.46f &&
                (Mountain3DEngine.hsF(fi, 6f) < 0.18f) == leafy) {
                val spruce = !leafy && Mountain3DEngine.hsF(fi, 6f) < 0.45f // épinette effilée
                val scale = 0.35f + Mountain3DEngine.hsF(fi, 4f) * 0.95f
                val m = FloatArray(16)
                Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, x, y, z)
                Matrix.rotateM(m, 0, (list.size * 2.4f) * (180f / PI.toFloat()), 0f, 1f, 0f)
                Matrix.scaleM(m, 0, scale * (if (spruce) 0.6f else 1f), scale * (if (spruce) 1.35f else 1f), scale * (if (spruce) 0.6f else 1f))
                list.add(m)
            }
            i++
        }
        // Forêt sur les collines, au-delà du terrain central
        if (!leafy) {
            var k = 0
            var added = 0
            while (added < 1600 && k < 12000) {
                val fk = k.toFloat()
                val angle = Mountain3DEngine.hsF(fk, 51f) * 2f * PI.toFloat()
                val r = 102f + Mountain3DEngine.hsF(fk, 52f) * 80f
                val x = cos(angle) * r
                val z = sin(angle) * r
                val insideTerrain = kotlin.math.abs(x) < 130f && kotlin.math.abs(z) < 130f
                val y = if (insideTerrain) Mountain3DEngine.heightAt(x, z) else Mountain3DEngine.rangeHeight(x, z)
                if (y >= 0f && y <= 26f) {
                    val scale = 0.8f + Mountain3DEngine.hsF(fk, 53f) * 0.9f
                    val m = FloatArray(16)
                    Matrix.setIdentityM(m, 0)
                    Matrix.translateM(m, 0, x, y - 0.3f, z)
                    Matrix.scaleM(m, 0, scale, scale, scale)
                    list.add(m)
                    added++
                }
                k++
            }
        }
        val buf = allocFloat(list.size * 16)
        list.forEach { buf.put(it) }
        buf.position(0)
        return buf to list.size
    }

    private fun buildRockInstances(): Pair<FloatBuffer, Int> {
        val list = ArrayList<FloatArray>(700)
        var i = 0
        while (list.size < 400 && i < 9000) {
            val fi = i.toFloat()
            val x = (Mountain3DEngine.hsF(fi, 11f) - 0.5f) * 120f
            val z = (Mountain3DEngine.hsF(fi, 12f) - 0.5f) * 120f
            val y = Mountain3DEngine.heightAt(x, z)
            if (y > 8f && y < 40f) {
                val scale = 0.4f + Mountain3DEngine.hsF(fi, 13f).pow(3f) * 1.6f
                val idx = list.size.toFloat()
                val m = FloatArray(16)
                Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, x, y - 0.35f * scale, z) // enfoncée dans la neige
                Matrix.rotateM(m, 0, idx * (180f / PI.toFloat()), 1f, 0f, 0f)
                Matrix.rotateM(m, 0, idx * 2.4f * (180f / PI.toFloat()), 0f, 1f, 0f)
                Matrix.rotateM(m, 0, idx * 0.7f * (180f / PI.toFloat()), 0f, 0f, 1f)
                Matrix.scaleM(m, 0, scale, scale, scale)
                list.add(m)
            }
            i++
        }
        val buf = allocFloat(list.size * 16)
        list.forEach { buf.put(it) }
        buf.position(0)
        return buf to list.size
    }

    private fun buildDodecahedron(): MeshBuffer {
        val t = (1f + sqrt(5f)) * 0.5f
        val r = 1f / t
        val raw = arrayOf(
            // Cube vertices
            Vec3(-1f, -1f, -1f), Vec3(-1f, -1f,  1f), Vec3(-1f,  1f, -1f), Vec3(-1f,  1f,  1f),
            Vec3( 1f, -1f, -1f), Vec3( 1f, -1f,  1f), Vec3( 1f,  1f, -1f), Vec3( 1f,  1f,  1f),
            // (0, +-r, +-t)
            Vec3(0f, -r, -t), Vec3(0f, -r, t), Vec3(0f, r, -t), Vec3(0f, r, t),
            // (+-r, +-t, 0)
            Vec3(-r, -t, 0f), Vec3(-r, t, 0f), Vec3(r, -t, 0f), Vec3(r, t, 0f),
            // (+-t, 0, +-r)
            Vec3(-t, 0f, -r), Vec3(t, 0f, -r), Vec3(-t, 0f, r), Vec3(t, 0f, r)
        ).map { it.normalized() }

        // 12 pentagonal faces -> 36 triangles
        val faces = arrayOf(
            intArrayOf(3, 11, 7, 15, 13),
            intArrayOf(7, 19, 17, 6, 15),
            intArrayOf(17, 4, 8, 10, 6),
            intArrayOf(8, 0, 16, 2, 10),
            intArrayOf(0, 12, 1, 18, 16),
            intArrayOf(6, 10, 2, 13, 15),
            intArrayOf(2, 16, 18, 3, 13),
            intArrayOf(18, 1, 9, 11, 3),
            intArrayOf(4, 14, 12, 0, 8),
            intArrayOf(11, 9, 5, 19, 7),
            intArrayOf(19, 5, 14, 4, 17),
            intArrayOf(1, 12, 14, 5, 9)
        )

        val rockColor = Mountain3DEngine.srgbHexToLinear(0x777069)
        val out = ArrayList<Float>(36 * 3 * 9)
        faces.forEach { f ->
            val v0 = raw[f[0]]
            for (k in 1 until f.size - 1) {
                var v1 = raw[f[k]]
                var v2 = raw[f[k + 1]]
                var n = (v1 - v0).cross(v2 - v0).normalized()
                val center = (v0 + v1 + v2) * (1f / 3f)
                if (n.dot(center) < 0f) {
                    val tmp = v1
                    v1 = v2
                    v2 = tmp
                    n = n * -1f
                }
                pushVertexPNC(out, v0, n, rockColor)
                pushVertexPNC(out, v1, n, rockColor)
                pushVertexPNC(out, v2, n, rockColor)
            }
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), null, arr.size / 9, 0, 9)
    }

    private fun buildTrailRibbon(segments: Int): MeshBuffer {
        // pos(3) + tProgress(1) + side(1) = 5 floats
        val halfWidth = 0.36f
        val verts = ArrayList<Float>((segments + 1) * 2 * 5)
        for (i in 0..segments) {
            val t = i.toFloat() / segments.toFloat()
            val p = Mountain3DEngine.trailPointAt(t)
            val tan = Mountain3DEngine.trailTangentAt(t)
            val sideVec = tan.cross(Vec3(0f, 1f, 0f)).normalized()
            val lift = Vec3(0f, 0.25f, 0f)
            val pL = p + lift - sideVec * halfWidth
            val pR = p + lift + sideVec * halfWidth
            verts.add(pL.x); verts.add(pL.y); verts.add(pL.z); verts.add(t); verts.add(-1f)
            verts.add(pR.x); verts.add(pR.y); verts.add(pR.z); verts.add(t); verts.add(1f)
        }
        val idx = allocShort(segments * 6)
        for (i in 0 until segments) {
            val a = (i * 2).toShort()
            val b = (i * 2 + 1).toShort()
            val c = (i * 2 + 2).toShort()
            val d = (i * 2 + 3).toShort()
            idx.put(a); idx.put(c); idx.put(b)
            idx.put(b); idx.put(c); idx.put(d)
        }
        idx.position(0)
        val arr = verts.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), idx, arr.size / 5, segments * 6, 5)
    }

    private fun buildStars(count: Int): Pair<FloatBuffer, Int> {
        val buf = allocFloat(count * 3)
        for (i in 0 until count) {
            val fi = i.toFloat()
            val a = Mountain3DEngine.hsF(fi, 7f) * 6.2831855f
            val e = Mountain3DEngine.hsF(fi, 8f) * 1.4f + 0.08f
            val ce = cos(e)
            buf.put(400f * ce * cos(a))
            buf.put(400f * sin(e))
            buf.put(400f * ce * sin(a))
        }
        buf.position(0)
        return buf to count
    }

    private fun buildClouds(count: Int): List<CloudData> {
        val list = ArrayList<CloudData>(count)
        for (i in 0 until count) {
            val fi = i.toFloat()
            val g2 = floor(i / 9f)
            val a = g2 * 0.63f
            val r = 85f + Mountain3DEngine.hsF(g2, 21f) * 60f
            val x = cos(a) * r + (Mountain3DEngine.hsF(fi, 22f) - 0.5f) * 24f
            val y = 42f + Mountain3DEngine.hsF(g2, 23f) * 20f + Mountain3DEngine.hsF(fi, 24f) * 5f
            val z = sin(a) * r + (Mountain3DEngine.hsF(fi, 25f) - 0.5f) * 24f
            val sx = 16f + Mountain3DEngine.hsF(fi, 26f) * 14f
            val sy = 9f + Mountain3DEngine.hsF(fi, 27f) * 5f
            list.add(CloudData(x, y, z, sx, sy))
        }
        return list
    }

    private fun buildSphere(
        radius: Float,
        widthSegments: Int,
        heightSegments: Int,
        insideOut: Boolean
    ): MeshBuffer {
        // pos(3) + normal(3) = 6 floats
        val verts = ArrayList<Float>((widthSegments + 1) * (heightSegments + 1) * 6)
        for (y in 0..heightSegments) {
            val v = y.toFloat() / heightSegments.toFloat()
            val phi = v * PI.toFloat()
            val sinPhi = sin(phi)
            val cosPhi = cos(phi)
            for (x in 0..widthSegments) {
                val u = x.toFloat() / widthSegments.toFloat()
                val theta = u * PI.toFloat() * 2f
                val nx = -cos(theta) * sinPhi
                val ny = cosPhi
                val nz = sin(theta) * sinPhi
                verts.add(nx * radius); verts.add(ny * radius); verts.add(nz * radius)
                if (insideOut) {
                    verts.add(-nx); verts.add(-ny); verts.add(-nz)
                } else {
                    verts.add(nx); verts.add(ny); verts.add(nz)
                }
            }
        }
        val stride = widthSegments + 1
        val idx = allocShort(widthSegments * heightSegments * 6)
        for (y in 0 until heightSegments) {
            for (x in 0 until widthSegments) {
                val a = (y * stride + x).toShort()
                val b = (y * stride + x + 1).toShort()
                val c = ((y + 1) * stride + x).toShort()
                val d = ((y + 1) * stride + x + 1).toShort()
                if (insideOut) {
                    idx.put(a); idx.put(b); idx.put(c)
                    idx.put(b); idx.put(d); idx.put(c)
                } else {
                    idx.put(a); idx.put(c); idx.put(b)
                    idx.put(b); idx.put(c); idx.put(d)
                }
            }
        }
        idx.position(0)
        val arr = verts.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), idx, arr.size / 6, idx.capacity(), 6)
    }

    private fun buildCone(radius: Float, height: Float, radialSegments: Int, flatShaded: Boolean): MeshBuffer {
        val out = ArrayList<Float>(radialSegments * 6 * 6)
        val halfH = height * 0.5f
        val apex = Vec3(0f, halfH, 0f)
        val baseCenter = Vec3(0f, -halfH, 0f)
        for (i in 0 until radialSegments) {
            val a0 = (i.toFloat() / radialSegments) * PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / radialSegments) * PI.toFloat() * 2f
            val p0 = Vec3(sin(a0) * radius, -halfH, cos(a0) * radius)
            val p1 = Vec3(sin(a1) * radius, -halfH, cos(a1) * radius)
            if (flatShaded) {
                val n = (p1 - apex).cross(p0 - apex).normalized()
                pushVertexPN(out, apex, n)
                pushVertexPN(out, p0, n)
                pushVertexPN(out, p1, n)
            } else {
                val n0 = Vec3(sin(a0), radius / height, cos(a0)).normalized()
                val n1 = Vec3(sin(a1), radius / height, cos(a1)).normalized()
                pushVertexPN(out, apex, ((n0 + n1) * 0.5f).normalized())
                pushVertexPN(out, p0, n0)
                pushVertexPN(out, p1, n1)
            }
            val down = Vec3(0f, -1f, 0f)
            pushVertexPN(out, baseCenter, down)
            pushVertexPN(out, p1, down)
            pushVertexPN(out, p0, down)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), null, arr.size / 6, 0, 6)
    }

    private fun buildCylinder(topR: Float, bottomR: Float, height: Float, radialSegments: Int): MeshBuffer {
        val out = ArrayList<Float>(radialSegments * 12 * 6)
        val halfH = height * 0.5f
        val topCenter = Vec3(0f, halfH, 0f)
        val botCenter = Vec3(0f, -halfH, 0f)
        for (i in 0 until radialSegments) {
            val a0 = (i.toFloat() / radialSegments) * PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / radialSegments) * PI.toFloat() * 2f
            val s0 = sin(a0); val c0 = cos(a0)
            val s1 = sin(a1); val c1 = cos(a1)
            val t0 = Vec3(s0 * topR, halfH, c0 * topR)
            val t1 = Vec3(s1 * topR, halfH, c1 * topR)
            val b0 = Vec3(s0 * bottomR, -halfH, c0 * bottomR)
            val b1 = Vec3(s1 * bottomR, -halfH, c1 * bottomR)

            val n0 = Vec3(s0, (bottomR - topR) / height, c0).normalized()
            val n1 = Vec3(s1, (bottomR - topR) / height, c1).normalized()
            pushVertexPN(out, t0, n0); pushVertexPN(out, b0, n0); pushVertexPN(out, b1, n1)
            pushVertexPN(out, t0, n0); pushVertexPN(out, b1, n1); pushVertexPN(out, t1, n1)

            val up = Vec3(0f, 1f, 0f)
            pushVertexPN(out, topCenter, up); pushVertexPN(out, t0, up); pushVertexPN(out, t1, up)
            val dn = Vec3(0f, -1f, 0f)
            pushVertexPN(out, botCenter, dn); pushVertexPN(out, b1, dn); pushVertexPN(out, b0, dn)
        }
        val arr = out.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), null, arr.size / 6, 0, 6)
    }

    private fun buildBox(): MeshBuffer {
        val h = 0.5f
        val out = ArrayList<Float>(36 * 6)
        fun face(a: Vec3, b: Vec3, c: Vec3, d: Vec3, n: Vec3) {
            pushVertexPN(out, a, n); pushVertexPN(out, b, n); pushVertexPN(out, c, n)
            pushVertexPN(out, a, n); pushVertexPN(out, c, n); pushVertexPN(out, d, n)
        }
        face(Vec3(-h, -h,  h), Vec3( h, -h,  h), Vec3( h,  h,  h), Vec3(-h,  h,  h), Vec3(0f, 0f, 1f))
        face(Vec3( h, -h, -h), Vec3(-h, -h, -h), Vec3(-h,  h, -h), Vec3( h,  h, -h), Vec3(0f, 0f, -1f))
        face(Vec3( h, -h,  h), Vec3( h, -h, -h), Vec3( h,  h, -h), Vec3( h,  h,  h), Vec3(1f, 0f, 0f))
        face(Vec3(-h, -h, -h), Vec3(-h, -h,  h), Vec3(-h,  h,  h), Vec3(-h,  h, -h), Vec3(-1f, 0f, 0f))
        face(Vec3(-h,  h,  h), Vec3( h,  h,  h), Vec3( h,  h, -h), Vec3(-h,  h, -h), Vec3(0f, 1f, 0f))
        face(Vec3(-h, -h, -h), Vec3( h, -h, -h), Vec3( h, -h,  h), Vec3(-h, -h,  h), Vec3(0f, -1f, 0f))
        val arr = out.toFloatArray()
        return MeshBuffer(toFloatBuffer(arr), null, arr.size / 6, 0, 6)
    }

    private fun buildQuad(): MeshBuffer {
        // Centered 1x1 quad facing +Z: pos(3) + uv(2) = 5 floats
        val verts = floatArrayOf(
            -0.5f, -0.5f, 0f,  0f, 1f,
             0.5f, -0.5f, 0f,  1f, 1f,
             0.5f,  0.5f, 0f,  1f, 0f,
            -0.5f, -0.5f, 0f,  0f, 1f,
             0.5f,  0.5f, 0f,  1f, 0f,
            -0.5f,  0.5f, 0f,  0f, 0f
        )
        return MeshBuffer(toFloatBuffer(verts), null, 6, 0, 5)
    }

    private fun buildFlagPlane(width: Float, height: Float, segX: Int): Triple<FloatArray, ShortBuffer, Int> {
        val verts = FloatArray((segX + 1) * 2 * 3)
        var k = 0
        for (i in 0..segX) {
            val u = i.toFloat() / segX.toFloat()
            val x = -width * 0.5f + u * width
            verts[k++] = x; verts[k++] = height * 0.5f; verts[k++] = 0f
            verts[k++] = x; verts[k++] = -height * 0.5f; verts[k++] = 0f
        }
        val idx = allocShort(segX * 6)
        for (i in 0 until segX) {
            val a = (i * 2).toShort()
            val b = (i * 2 + 1).toShort()
            val c = (i * 2 + 2).toShort()
            val d = (i * 2 + 3).toShort()
            idx.put(a); idx.put(b); idx.put(c)
            idx.put(b); idx.put(d); idx.put(c)
        }
        idx.position(0)
        return Triple(verts, idx, (segX + 1) * 2)
    }

    private fun appendConeFlat(
        out: MutableList<Float>,
        radius: Float,
        height: Float,
        radialSegments: Int,
        offsetY: Float,
        color: LinearRgb
    ) {
        val halfH = height * 0.5f
        val apex = Vec3(0f, offsetY + halfH, 0f)
        val baseCenter = Vec3(0f, offsetY - halfH, 0f)
        for (i in 0 until radialSegments) {
            val a0 = (i.toFloat() / radialSegments) * PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / radialSegments) * PI.toFloat() * 2f
            val p0 = Vec3(sin(a0) * radius, offsetY - halfH, cos(a0) * radius)
            val p1 = Vec3(sin(a1) * radius, offsetY - halfH, cos(a1) * radius)
            var n = (p0 - apex).cross(p1 - apex).normalized()
            if (n.y < 0f) n = n * -1f
            pushVertexPNC(out, apex, n, color)
            pushVertexPNC(out, p0, n, color)
            pushVertexPNC(out, p1, n, color)

            val dn = Vec3(0f, -1f, 0f)
            pushVertexPNC(out, baseCenter, dn, color)
            pushVertexPNC(out, p1, dn, color)
            pushVertexPNC(out, p0, dn, color)
        }
    }

    private fun appendCylinderFlat(
        out: MutableList<Float>,
        topR: Float,
        bottomR: Float,
        height: Float,
        radialSegments: Int,
        offsetY: Float,
        color: LinearRgb
    ) {
        val halfH = height * 0.5f
        for (i in 0 until radialSegments) {
            val a0 = (i.toFloat() / radialSegments) * PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / radialSegments) * PI.toFloat() * 2f
            val t0 = Vec3(sin(a0) * topR, offsetY + halfH, cos(a0) * topR)
            val t1 = Vec3(sin(a1) * topR, offsetY + halfH, cos(a1) * topR)
            val b0 = Vec3(sin(a0) * bottomR, offsetY - halfH, cos(a0) * bottomR)
            val b1 = Vec3(sin(a1) * bottomR, offsetY - halfH, cos(a1) * bottomR)
            var n = (b0 - t0).cross(b1 - t0).normalized()
            val mid = Vec3((t0.x + t1.x) * 0.5f, 0f, (t0.z + t1.z) * 0.5f)
            if (n.dot(mid) < 0f) n = n * -1f
            pushVertexPNC(out, t0, n, color)
            pushVertexPNC(out, b0, n, color)
            pushVertexPNC(out, b1, n, color)
            pushVertexPNC(out, t0, n, color)
            pushVertexPNC(out, b1, n, color)
            pushVertexPNC(out, t1, n, color)
        }
    }

    private fun buildGrainBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val fy = y / 9.0
            val rowOff = y * size
            for (x in 0 until size) {
                val i = rowOff + x
                val v = (Mountain3DEngine.fbm(x / 9.0, fy) * 190.0 + Mountain3DEngine.hs(i.toDouble(), 5.0) * 60.0)
                    .toInt()
                    .coerceIn(0, 255)
                pixels[i] = Color.rgb(v, v, v)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun buildCloudBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val half = size * 0.5f
        for (y in 0 until size) {
            for (x in 0 until size) {
                val dx = (x + 0.5f - half) / half
                val dy = (y + 0.5f - half) / half
                val d = sqrt(dx * dx + dy * dy).coerceIn(0f, 1f)
                val alpha = ((1f - d) * 0.8f * 255f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.argb(alpha, 255, 255, 255)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun pushVertexPN(out: MutableList<Float>, p: Vec3, n: Vec3) {
        out.add(p.x); out.add(p.y); out.add(p.z)
        out.add(n.x); out.add(n.y); out.add(n.z)
    }

    private fun pushVertexPNC(out: MutableList<Float>, p: Vec3, n: Vec3, c: LinearRgb) {
        out.add(p.x); out.add(p.y); out.add(p.z)
        out.add(n.x); out.add(n.y); out.add(n.z)
        out.add(c.r); out.add(c.g); out.add(c.b)
    }

    private fun allocFloat(count: Int): FloatBuffer =
        ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private fun allocShort(count: Int): ShortBuffer =
        ByteBuffer.allocateDirect(count * 2).order(ByteOrder.nativeOrder()).asShortBuffer()

    private fun toFloatBuffer(arr: FloatArray): FloatBuffer =
        allocFloat(arr.size).apply {
            put(arr)
            position(0)
        }
}

