package com.oddrelay.altitude.ui.mountain

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Étoiles scintillantes, Grande Ourse, volée d'oies et fumée du feu de camp. */
class MountainDetails {
    private var program = 0
    private val data = FloatArray(MAX_VERTICES * 5) // x, y, z, taille, opacité
    private val buffer = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var count = 0

    private var flightStart = -100f
    private var nextFlight = 8f
    private var lastToken = 0
    private var heading = 0f

    fun reset() {
        program = 0
        flightStart = -100f
        nextFlight = 8f
    }

    fun drawStars(vp: FloatArray, time: Float, strength: Float) {
        if (strength <= 0.02f) return

        // Étoiles qui scintillent faiblement
        count = 0
        for (i in 0 until 70) {
            val n = i.toFloat()
            val a = Mountain3DEngine.hsF(n, 61f) * 2f * PI.toFloat()
            val e = 0.35f + Mountain3DEngine.hsF(n, 62f) * 0.95f
            val twinkle = 0.45f + 0.35f * sin(time * (1.2f + i % 3 * 0.7f) + n)
            addSky(a, e, 3f + Mountain3DEngine.hsF(n, 63f) * 3f, twinkle * strength)
        }
        render(vp, GLES30.GL_POINTS, 0.95f, 0.97f, 1f, round = true, depth = false)

        // Grande Ourse : sept étoiles et de fines lignes
        val stars = arrayOf(
            0f to 0f, 2f to 0.5f, 3.3f to 0.3f, 4.8f to -0.2f,
            5.2f to -1.6f, 7.4f to -1.5f, 7.5f to 0.3f
        )
        fun azimuth(x: Float) = -1.9f + x * 0.035f
        fun elevation(y: Float) = 0.45f + y * 0.028f

        count = 0
        for (i in intArrayOf(0, 1, 2, 3, 4, 5, 6, 3)) {
            addSky(azimuth(stars[i].first), elevation(stars[i].second), 1f, 0.25f * strength)
        }
        render(vp, GLES30.GL_LINE_STRIP, 0.74f, 0.82f, 1f, round = false, depth = false)

        count = 0
        for ((x, y) in stars) addSky(azimuth(x), elevation(y), 9f, strength)
        render(vp, GLES30.GL_POINTS, 1f, 1f, 1f, round = true, depth = false)
    }

    /** Volée en V au printemps et à l'automne, ou sur demande depuis le menu. */
    fun drawGeese(vp: FloatArray, time: Float, token: Int, camX: Float, camZ: Float, daylight: Float) {
        val month = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
        val season = month in 2..4 || month in 8..10
        val asked = token != lastToken
        if (asked || (season && daylight > 0.35f && time > nextFlight)) {
            lastToken = token
            flightStart = time
            nextFlight = time + 75f
            heading = kotlin.math.atan2(camX, camZ) + PI.toFloat() / 2f
        }
        val progress = (time - flightStart) / 30f
        if (progress < 0f || progress >= 1f) return

        val forward = Vec3(sin(heading), 0f, cos(heading))
        val side = Vec3(cos(heading), 0f, -sin(heading))
        val leader = forward * ((progress - 0.5f) * 230f) + Vec3(0f, 62f, 0f)

        count = 0
        for (i in 0 until 9) {
            val rank = (i + 1) / 2
            val direction = if (i % 2 == 1) 1f else -1f
            val body = leader + side * (rank * direction * 3.6f) - forward * (rank * 3.4f)
            val flap = sin(time * 6f - i * 0.5f) * 0.9f
            val nose = body + forward * 1.3f
            val tail = body - forward * 1.2f
            triangle(nose, body + side * 0.35f, tail)
            triangle(nose, tail, body - side * 0.35f)
            for (s in floatArrayOf(1f, -1f)) {
                triangle(
                    body + forward * 0.4f,
                    body + side * (2f * s) - forward * 0.5f + Vec3(0f, flap, 0f),
                    body - forward * 0.4f
                )
            }
        }
        val light = 0.35f + 0.65f * daylight
        render(vp, GLES30.GL_TRIANGLES, 0.23f * light, 0.19f * light, 0.16f * light, round = false, depth = true)
    }

    /** Fumée qui monte du feu et dérive avec un vent changeant. */
    fun drawSmoke(vp: FloatArray, time: Float, x: Float, y: Float, z: Float, viewportHeight: Int, daylight: Float) {
        val wind = 0.9f + sin(time * 0.13f) * 0.8f
        count = 0
        for (i in 0 until 16) {
            val life = (time * 0.16f + i / 16f) % 1f
            val drift = life * life * 9f
            add(
                x + cos(wind) * drift + sin(life * 9f + i) * 0.4f,
                y + life * 11f,
                z + sin(wind) * drift,
                (1f + life * 3.5f) * viewportHeight * 0.85f,
                minOf(1f, life * 8f) * (1f - life) * 0.55f
            )
        }
        val grey = 0.3f + 0.35f * daylight
        render(vp, GLES30.GL_POINTS, grey, grey, grey, round = true, depth = true, perspective = true)
    }

    private fun addSky(azimuth: Float, elevation: Float, size: Float, alpha: Float) {
        add(
            380f * cos(elevation) * cos(azimuth),
            380f * sin(elevation),
            380f * cos(elevation) * sin(azimuth),
            size,
            alpha
        )
    }

    private fun triangle(a: Vec3, b: Vec3, c: Vec3) {
        for (v in arrayOf(a, b, c)) add(v.x, v.y, v.z, 1f, 1f)
    }

    private fun add(x: Float, y: Float, z: Float, size: Float, alpha: Float) {
        val o = count * 5
        data[o] = x
        data[o + 1] = y
        data[o + 2] = z
        data[o + 3] = size
        data[o + 4] = alpha
        count++
    }

    private fun render(
        vp: FloatArray, mode: Int, r: Float, g: Float, b: Float,
        round: Boolean, depth: Boolean, perspective: Boolean = false
    ) {
        if (program == 0) program = createProgram()
        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(program, "uVP"), 1, false, vp, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(program, "uColor"), r, g, b)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uRound"), if (round) 1f else 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(program, "uPerspective"), if (perspective) 1f else 0f)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        if (!depth) GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthMask(false)

        buffer.position(0)
        buffer.put(data, 0, count * 5)
        buffer.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 20, buffer)
        buffer.position(3)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 20, buffer)
        GLES30.glDrawArrays(mode, 0, count)

        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDisable(GLES30.GL_BLEND)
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
            layout(location = 1) in vec2 aParams;
            uniform mat4 uVP;
            uniform float uPerspective;
            out float alpha;
            void main() {
                gl_Position = uVP * vec4(aPos, 1.0);
                gl_PointSize = uPerspective > 0.5 ? clamp(aParams.x / gl_Position.w, 1.0, 96.0) : aParams.x;
                alpha = aParams.y;
            }
        """.trimIndent()
        val fragment = """#version 300 es
            precision mediump float;
            uniform vec3 uColor;
            uniform float uRound;
            in float alpha;
            out vec4 color;
            void main() {
                float a = alpha;
                if (uRound > 0.5) a *= smoothstep(0.5, 0.15, length(gl_PointCoord - 0.5));
                color = vec4(uColor, a);
            }
        """.trimIndent()
        val id = GLES30.glCreateProgram()
        GLES30.glAttachShader(id, shader(GLES30.GL_VERTEX_SHADER, vertex))
        GLES30.glAttachShader(id, shader(GLES30.GL_FRAGMENT_SHADER, fragment))
        GLES30.glLinkProgram(id)
        return id
    }

    private companion object {
        const val MAX_VERTICES = 128
    }
}

