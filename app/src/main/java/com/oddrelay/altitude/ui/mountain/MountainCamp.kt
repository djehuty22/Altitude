package com.oddrelay.altitude.ui.mountain

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Camp de base (tente, sac, bois, feu, chat) et camps des projets terminés, en low poly. */
class MountainCamp {
    private var program = 0
    private val data = FloatArray(MAX_VERTICES * STRIDE) // position, normale, couleur, éclat
    private val buffer = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var size = 0

    fun reset() {
        program = 0
    }

    /** Repère local : origine au sol, orientation et taille. */
    private class Frame(val origin: Vec3, yaw: Float, val scale: Float = 1f) {
        private val s = sin(yaw)
        private val c = cos(yaw)
        fun at(x: Float, y: Float, z: Float) = Vec3(
            origin.x + (x * c + z * s) * scale,
            origin.y + y * scale,
            origin.z + (z * c - x * s) * scale
        )
    }

    private fun ground(x: Float, z: Float) = Vec3(x, Mountain3DEngine.heightAt(x, z) + 0.05f, z)

    fun draw(
        vp: FloatArray, time: Float, daylight: Float, sun: Vec3, fog: LinearRgb,
        fogNear: Float, fogFar: Float, cameraPos: Vec3, camps: List<Pair<Vec3, Int>>, hiker: Vec3, hikerYaw: Float
    ) {
        if (program == 0) program = createProgram()
        size = 0
        val base = Mountain3DEngine.baseCampPoint
        fun spot(dx: Float, dz: Float) = ground(base.x + dx, base.z + dz)
        val night = 1f - daylight
        val fire = spot(1.5f, 2f)

        tent(Frame(spot(-3.8f, -0.6f), atan2(5.3f, 2.6f)), 0xE8962A, night)
        // Le sac est porté par le randonneur
        val hikerScale = 1.25f
        val behind = Vec3(sin(hikerYaw), 0f, cos(hikerYaw)) * (-0.7f * hikerScale)
        backpack(Frame(hiker + behind + Vec3(0f, 0.75f * hikerScale, 0f), hikerYaw + PI.toFloat(), 0.85f * hikerScale))
        woodPile(Frame(spot(1f, -2.6f), 0f))
        seat(spot(-0.6f, 3.6f), 0.45f, 2.4f)
        seat(spot(4.2f, 3.8f), -0.9f, 2f)
        campfire(Frame(fire, 0f), time, 1f)
        cat(Frame(spot(3.9f, 0.6f), atan2(-2.4f, 1.4f), 1.15f), time, daylight < 0.35f)

        for ((point, hex) in camps) {
            val pileFrame = Frame(ground(point.x + 1.6f, point.z), 0f)
            cairn(pileFrame)
            // Fanion planté au sommet du cairn, à la couleur du projet
            val foot = pileFrame.at(0f, 2.4f, 0f)
            val top = foot + Vec3(0f, 2.2f, 0f)
            cylinder(foot, top, 0.06f, 0.05f, 5, 0xDDDDDD)
            val wave = sin(time * 4f + point.x) * 0.3f
            flat(top, top + Vec3(0f, -0.75f, 0f), top + Vec3(1.3f, -0.38f, wave), hex, 0.15f)
        }
        render(vp, sun, daylight, fog, fogNear, fogFar, cameraPos, fire + Vec3(0f, 1.8f, 0f), time)
    }

    private fun tent(f: Frame, color: Int, night: Float) {
        val leftFront = f.at(-1.9f, 0f, 2f)
        val rightFront = f.at(1.9f, 0f, 2f)
        val topFront = f.at(0f, 2.7f, 2f)
        val leftBack = f.at(-1.9f, 0f, -2f)
        val rightBack = f.at(1.9f, 0f, -2f)
        val topBack = f.at(0f, 2.7f, -2f)
        val center = f.at(0f, 0.9f, 0f)
        val dark = shade(color, 0.8f)
        val darker = shade(color, 0.65f)

        tri(leftFront, topFront, topBack, color, center)
        tri(leftFront, topBack, leftBack, color, center)
        tri(rightFront, topBack, topFront, dark, center)
        tri(rightFront, rightBack, topBack, dark, center)
        tri(leftBack, topBack, rightBack, darker, center)
        tri(leftFront, rightFront, topFront, shade(color, 0.9f), center)
        // Porte entrouverte, éclairée de l'intérieur la nuit
        val door = f.at(0f, 1.9f, 2.04f)
        tri(f.at(-0.85f, 0.03f, 2.04f), f.at(0.85f, 0.03f, 2.04f), door, 0x2A1A10, center, night * 0.1f)
        if (night > 0.2f) {
            tri(f.at(-0.55f, 0.04f, 2.06f), f.at(0.55f, 0.04f, 2.06f), f.at(0f, 1.3f, 2.06f), 0xFFA844, center, night * 0.8f)
        }
        flat(f.at(-0.85f, 0.03f, 2.07f), f.at(-1.35f, 0.03f, 2.6f), f.at(0f, 1.9f, 2.07f), 0xF0A93C)
        // Cordes
        val ropes = listOf(
            topFront to f.at(0f, 0f, 3.8f), topBack to f.at(0f, 0f, -3.8f),
            leftFront to f.at(-2.8f, 0f, 2.6f), rightFront to f.at(2.8f, 0f, 2.6f)
        )
        for ((from, to) in ropes) cylinder(from, to, 0.025f, 0.025f, 3, 0xE8E0CC)
    }

    /** Cairn : cinq pierres aplaties, de plus en plus petites. */
    private fun cairn(f: Frame) {
        val stones = listOf(0.95f to 0.4f, 0.75f to 1.05f, 0.56f to 1.6f, 0.4f to 2.02f, 0.27f to 2.33f)
        stones.forEachIndexed { i, (r, y) ->
            val shift = if (i % 2 == 0) -0.07f else 0.07f
            blob(f.at(shift, y, 0f), r, r * 0.65f, r, if (i % 2 == 0) 0x6F6963 else 0x8A837B, 1)
        }
    }

    private fun stoneRing(f: Frame) {
        for (i in 0 until 10) {
            val a = i * 0.628f
            val r = (0.3f + (i % 3) * 0.05f) * f.scale
            blob(f.at(cos(a) * 1.15f, 0.15f, sin(a) * 1.15f), r, r, r, 0x77706A, 0)
        }
    }

    private fun backpack(f: Frame) {
        box(f, 0f, 0.65f, 0f, 0.9f, 1.25f, 0.6f, 0x2F6F5E)
        box(f, 0f, 1.38f, 0f, 0.96f, 0.35f, 0.68f, 0x24574A)
        box(f, 0f, 0.45f, 0.4f, 0.6f, 0.5f, 0.2f, 0x24574A)
        cylinder(f.at(-0.55f, 1.72f, 0f), f.at(0.55f, 1.72f, 0f), 0.24f * f.scale, 0.24f * f.scale, 9, 0xD9481F, 0xB83A15)
    }

    private fun woodPile(f: Frame) {
        val logs = listOf(-0.55f to 0.25f, 0f to 0.25f, 0.55f to 0.25f, -0.28f to 0.7f, 0.28f to 0.7f, 0f to 1.13f)
        for ((x, y) in logs) cylinder(f.at(x, y, -0.75f), f.at(x, y, 0.75f), 0.25f, 0.25f, 7, 0x6B4428, 0xC9A06A)
    }

    private fun seat(p: Vec3, angle: Float, length: Float) {
        val half = Vec3(cos(angle) * length / 2f, 0f, -sin(angle) * length / 2f)
        val lift = Vec3(0f, 0.35f, 0f)
        cylinder(p + lift - half, p + lift + half, 0.38f, 0.38f, 7, 0x6B4428, 0xC9A06A)
    }

    private fun campfire(f: Frame, time: Float, force: Float) {
        stoneRing(f)
        for (i in 0 until 4) {
            val a = i * 0.8f
            val x = cos(a) * 0.8f
            val z = sin(a) * 0.8f
            cylinder(f.at(x, 0.2f + i * 0.03f, z), f.at(-x, 0.4f, -z), 0.13f * f.scale, 0.13f * f.scale, 6, 0x6B4428, 0x3A2416)
        }
        blob(f.at(0f, 0.1f, 0f), 0.7f * f.scale, 0.12f * f.scale, 0.7f * f.scale, 0xFF5A14, 1, 1f)

        // Flammes : x, z, rayon, hauteur
        val flames = arrayOf(
            floatArrayOf(0f, 0f, 0.5f, 1.9f), floatArrayOf(0.3f, 0.18f, 0.3f, 1.2f),
            floatArrayOf(-0.32f, 0.1f, 0.28f, 1.35f), floatArrayOf(0.05f, -0.3f, 0.26f, 1.1f),
            floatArrayOf(0f, 0.05f, 0.27f, 1.15f)
        )
        val colors = intArrayOf(0xFF6A10, 0xFF8C1A, 0xFF4D0A, 0xFFA21F, 0xFFD84A)
        flames.forEachIndexed { i, v ->
            val height = v[3] * force * (1f + sin(time * (8f + i * 1.7f) + i) * 0.28f)
            val lean = Vec3(sin(time * 9f + i * 2f) * 0.12f, 0f, cos(time * 7f + i) * 0.12f) * f.scale
            cone(f.at(v[0], 0.25f, v[1]), f.at(v[0], 0.25f + height, v[1]) + lean, v[2] * f.scale, 6, colors[i], 1f)
        }
        // Étincelles
        for (i in 0 until 14) {
            val life = (time * (0.35f + (i % 5) * 0.05f) + i / 14f) % 1f
            val spread = 0.2f + life * 0.8f
            val p = f.at(sin(i * 7f + life * 6f) * spread, 0.5f + life * 4.5f * force, cos(i * 5f + life * 5f) * spread)
            val r = 0.07f * (1f - life) * f.scale
            flat(p + Vec3(-r, 0f, 0f), p + Vec3(r, 0f, 0f), p + Vec3(0f, r * 2f, 0f), 0xFFB347, 1f)
        }
    }

    private fun cat(f: Frame, time: Float, lying: Boolean) {
        val fur = 0x5B5B66
        val light = 0xD9D6D0
        val pink = 0xD9788A
        val s = f.scale
        val bodyHeight = if (lying) 0.42f else 0.65f + sin(time * 2.2f) * 0.012f
        val squash = if (lying) 0.65f else 1f

        blob(f.at(0f, bodyHeight, -0.15f), 0.6f * s, 0.57f * squash * s, 0.8f * s, fur, 1)
        blob(f.at(0f, bodyHeight, 0.4f), 0.32f * s, 0.4f * squash * s, 0.29f * s, light, 1)
        for (x in floatArrayOf(-0.26f, 0.26f)) {
            cylinder(f.at(x, 0.05f, 0.5f), f.at(x, bodyHeight, 0.45f), 0.13f * s, 0.11f * s, 6, fur)
            blob(f.at(x, 0.09f, 0.62f), 0.15f * s, 0.09f * s, 0.2f * s, light, 1)
            blob(f.at(x * 1.5f, 0.32f, -0.5f), 0.24f * s, 0.3f * s, 0.39f * s, fur, 1)
        }

        // Tête, tournée légèrement de gauche à droite
        val head = Frame(
            f.at(0f, if (lying) 0.8f else 1.3f, if (lying) 0.55f else 0.48f),
            atan2(-2.4f, 1.4f) + sin(time * 0.37f) * 0.35f,
            s
        )
        blob(head.at(0f, 0f, 0f), 0.46f * s, 0.4f * s, 0.4f * s, fur, 1)
        blob(head.at(0f, -0.14f, 0.3f), 0.24f * s, 0.16f * s, 0.16f * s, light, 1)
        blob(head.at(0f, -0.06f, 0.46f), 0.055f * s, 0.045f * s, 0.035f * s, pink, 0)
        val blink = time % 4.3f < 0.14f
        for (x in floatArrayOf(-0.25f, 0.25f)) {
            cone(head.at(x, 0.24f, 0f), head.at(x * 1.35f, 0.62f, 0f), 0.17f * s, 4, fur, 0f)
            cone(head.at(x, 0.3f, 0.09f), head.at(x * 1.25f, 0.52f, 0.09f), 0.08f * s, 4, pink, 0f)
        }
        for (x in floatArrayOf(-0.16f, 0.16f)) {
            blob(head.at(x, 0.07f, 0.39f), 0.08f * s, (if (blink) 0.01f else 0.08f) * s, 0.04f * s, 0xB7E34A, 1, 0.75f)
            if (!blink) box(head, x, 0.07f, 0.435f, 0.028f, 0.11f, 0.02f, 0x111111)
        }
        for (side in floatArrayOf(-1f, 1f)) for (dy in floatArrayOf(-0.06f, 0.04f)) {
            cylinder(head.at(side * 0.12f, -0.12f, 0.43f), head.at(side * 0.62f, -0.12f + dy, 0.34f), 0.008f * s, 0.006f * s, 3, 0xF2F2F2)
        }

        // Queue qui ondule, ou enroulée quand le chat est couché
        var previous = f.at(0f, 0.3f, -0.85f)
        var x = 0f
        var y = 0.3f
        var z = -0.85f
        var angle = 0f
        for (i in 0 until 6) {
            angle += (if (lying) 0.45f else 0f) + sin(time * 2f - i * 0.6f) * (if (lying) 0.06f else 0.22f)
            x += sin(angle) * 0.25f
            z -= cos(angle) * 0.25f
            if (!lying) y += 0.06f
            val next = f.at(x, y, z)
            cylinder(previous, next, (0.13f - i * 0.01f) * s, (0.12f - i * 0.01f) * s, 6, if (i > 4) light else fur)
            previous = next
        }
    }

    private fun shade(hex: Int, k: Float): Int {
        val r = (((hex shr 16) and 0xFF) * k).toInt()
        val g = (((hex shr 8) and 0xFF) * k).toInt()
        val b = ((hex and 0xFF) * k).toInt()
        return (r shl 16) or (g shl 8) or b
    }

    /** Triangle d'un volume : la normale pointe à l'opposé du centre. */
    private fun tri(a: Vec3, b: Vec3, c: Vec3, hex: Int, center: Vec3, glow: Float = 0f) {
        var n = (b - a).cross(c - a).normalized()
        if (n.dot((a + b + c) * (1f / 3f) - center) < 0f) n = n * -1f
        push(a, b, c, n, hex, glow)
    }

    /** Triangle mince (toile, fanion) : la normale pointe vers le haut. */
    private fun flat(a: Vec3, b: Vec3, c: Vec3, hex: Int, glow: Float = 0f) {
        var n = (b - a).cross(c - a).normalized()
        if (n.y < 0f) n = n * -1f
        push(a, b, c, n, hex, glow)
    }

    private fun push(a: Vec3, b: Vec3, c: Vec3, n: Vec3, hex: Int, glow: Float) {
        if (size + 3 * STRIDE > data.size) return
        val color = Mountain3DEngine.srgbHexToLinear(hex)
        for (v in arrayOf(a, b, c)) {
            data[size++] = v.x
            data[size++] = v.y
            data[size++] = v.z
            data[size++] = n.x
            data[size++] = n.y
            data[size++] = n.z
            data[size++] = color.r
            data[size++] = color.g
            data[size++] = color.b
            data[size++] = glow
        }
    }

    private fun box(f: Frame, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, hex: Int) {
        val p = Array(8) { i ->
            f.at(
                x + if (i and 1 == 0) -w / 2f else w / 2f,
                y + if (i and 2 == 0) -h / 2f else h / 2f,
                z + if (i and 4 == 0) -d / 2f else d / 2f
            )
        }
        val center = f.at(x, y, z)
        val faces = arrayOf(
            intArrayOf(0, 1, 3, 2), intArrayOf(4, 5, 7, 6), intArrayOf(0, 1, 5, 4),
            intArrayOf(2, 3, 7, 6), intArrayOf(0, 2, 6, 4), intArrayOf(1, 3, 7, 5)
        )
        for (q in faces) {
            tri(p[q[0]], p[q[1]], p[q[2]], hex, center)
            tri(p[q[0]], p[q[2]], p[q[3]], hex, center)
        }
    }

    private fun ring(center: Vec3, axis: Vec3, radius: Float, segments: Int): Array<Vec3> {
        val helper = if (kotlin.math.abs(axis.y) > 0.9f) Vec3(1f, 0f, 0f) else Vec3(0f, 1f, 0f)
        val u = axis.cross(helper).normalized()
        val v = axis.cross(u)
        return Array(segments) { i ->
            val a = i * 2f * PI.toFloat() / segments
            center + u * (cos(a) * radius) + v * (sin(a) * radius)
        }
    }

    private fun cylinder(from: Vec3, to: Vec3, r0: Float, r1: Float, segments: Int, hex: Int, cap: Int = -1) {
        val axis = (to - from).normalized()
        val a = ring(from, axis, r0, segments)
        val b = ring(to, axis, r1, segments)
        val middle = (from + to) * 0.5f
        for (i in 0 until segments) {
            val j = (i + 1) % segments
            tri(a[i], a[j], b[i], hex, middle)
            tri(a[j], b[j], b[i], hex, middle)
            if (cap >= 0) {
                tri(from, a[i], a[j], cap, middle)
                tri(to, b[i], b[j], cap, middle)
            }
        }
    }

    private fun cone(base: Vec3, tip: Vec3, radius: Float, segments: Int, hex: Int, glow: Float) {
        val a = ring(base, (tip - base).normalized(), radius, segments)
        val middle = (base + tip) * 0.5f
        for (i in 0 until segments) tri(a[i], a[(i + 1) % segments], tip, hex, middle, glow)
    }

    /** Boule à facettes : octaèdre, subdivisé une fois si detail = 1. */
    private fun blob(center: Vec3, rx: Float, ry: Float, rz: Float, hex: Int, detail: Int, glow: Float = 0f) {
        fun put(d: Vec3) = center + Vec3(d.x * rx, d.y * ry, d.z * rz)
        for (sx in floatArrayOf(-1f, 1f)) for (sy in floatArrayOf(-1f, 1f)) for (sz in floatArrayOf(-1f, 1f)) {
            val a = Vec3(sx, 0f, 0f)
            val b = Vec3(0f, sy, 0f)
            val c = Vec3(0f, 0f, sz)
            if (detail == 0) {
                tri(put(a), put(b), put(c), hex, center, glow)
            } else {
                val ab = (a + b).normalized()
                val bc = (b + c).normalized()
                val ca = (c + a).normalized()
                tri(put(a), put(ab), put(ca), hex, center, glow)
                tri(put(ab), put(b), put(bc), hex, center, glow)
                tri(put(ca), put(bc), put(c), hex, center, glow)
                tri(put(ab), put(bc), put(ca), hex, center, glow)
            }
        }
    }

    private fun render(
        vp: FloatArray, sun: Vec3, daylight: Float, fog: LinearRgb, fogNear: Float, fogFar: Float,
        cameraPos: Vec3, fire: Vec3, time: Float
    ) {
        fun loc(name: String) = GLES30.glGetUniformLocation(program, name)
        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(loc("uVP"), 1, false, vp, 0)
        GLES30.glUniform3f(loc("uSun"), sun.x, sun.y, sun.z)
        GLES30.glUniform1f(loc("uDay"), daylight)
        GLES30.glUniform3f(loc("uFog"), fog.r, fog.g, fog.b)
        GLES30.glUniform2f(loc("uFogRange"), fogNear, fogFar)
        GLES30.glUniform3f(loc("uCam"), cameraPos.x, cameraPos.y, cameraPos.z)
        GLES30.glUniform3f(loc("uFire"), fire.x, fire.y, fire.z)
        val flicker = 1f + sin(time * 13f) * 0.12f + sin(time * 7f) * 0.12f
        GLES30.glUniform1f(loc("uFireForce"), (1f - daylight) * flicker)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        buffer.position(0)
        buffer.put(data, 0, size)
        val sizes = intArrayOf(3, 3, 3, 1)
        var offset = 0
        for (i in sizes.indices) {
            buffer.position(offset)
            GLES30.glEnableVertexAttribArray(i)
            GLES30.glVertexAttribPointer(i, sizes[i], GLES30.GL_FLOAT, false, STRIDE * 4, buffer)
            offset += sizes[i]
        }
        buffer.position(0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, size / STRIDE)
        for (i in sizes.indices) GLES30.glDisableVertexAttribArray(i)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun createProgram(): Int {
        fun shader(type: Int, source: String): Int {
            val id = GLES30.glCreateShader(type)
            GLES30.glShaderSource(id, source)
            GLES30.glCompileShader(id)
            return id
        }
        val vertex = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec3 aColor;
            layout(location = 3) in float aGlow;
            uniform mat4 uVP;
            out vec3 p, n, c;
            out float glow;
            void main() {
                p = aPos; n = aNormal; c = aColor; glow = aGlow;
                gl_Position = uVP * vec4(aPos, 1.0);
            }
        """.trimIndent()
        val fragment = """#version 300 es
            precision highp float;
            in vec3 p, n, c;
            in float glow;
            uniform vec3 uSun, uFog, uCam, uFire;
            uniform float uDay, uFireForce;
            uniform vec2 uFogRange;
            out vec4 color;
            void main() {
                float sun = max(dot(normalize(n), uSun), 0.0);
                vec3 lit = c * (0.22 + 0.45 * uDay + sun * (0.25 + 0.75 * uDay));
                vec3 toFire = uFire - p;
                float dist = length(toFire);
                float warm = uFireForce * max(dot(normalize(n), toFire / dist), 0.15) / (1.0 + dist * dist * 0.07);
                lit += c * vec3(2.6, 1.3, 0.4) * warm;
                lit = mix(lit, c * 1.3, glow);
                float f = clamp((length(uCam - p) - uFogRange.x) / (uFogRange.y - uFogRange.x), 0.0, 1.0);
                lit = mix(lit, uFog, f);
                color = vec4(pow(clamp(lit, 0.0, 1.0), vec3(0.4545)), 1.0);
            }
        """.trimIndent()
        val id = GLES30.glCreateProgram()
        GLES30.glAttachShader(id, shader(GLES30.GL_VERTEX_SHADER, vertex))
        GLES30.glAttachShader(id, shader(GLES30.GL_FRAGMENT_SHADER, fragment))
        GLES30.glLinkProgram(id)
        val status = IntArray(1)
        GLES30.glGetProgramiv(id, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) android.util.Log.e("MountainCamp", GLES30.glGetProgramInfoLog(id))
        return id
    }

    private companion object {
        const val STRIDE = 10
        const val MAX_VERTICES = 30000
    }
}
