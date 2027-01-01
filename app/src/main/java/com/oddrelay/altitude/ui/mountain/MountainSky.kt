package com.oddrelay.altitude.ui.mountain

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Aurores boréales et neige 3D, portées de la version web. */
class MountainSky {
    private var auroraProgram = 0
    private var snowProgram = 0
    private var rainProgram = 0
    private var meteorProgram = 0

    // Emplacements des uniforms gardés en mémoire (évite un appel au pilote à chaque image)
    private val uniforms = HashMap<Int, HashMap<String, Int>>()
    private fun uniformLoc(program: Int, name: String): Int =
        uniforms.getOrPut(program) { HashMap() }.getOrPut(name) { GLES30.glGetUniformLocation(program, name) }

    // Deux sommets par goutte : (x, y, z, bout)
    private val drops: FloatBuffer = buffer(FloatArray(RAIN * 8) { i ->
        val n = (i / 8).toFloat()
        when (i % 4) {
            0 -> (Mountain3DEngine.hsF(n, 41f) - 0.5f) * 180f
            1 -> Mountain3DEngine.hsF(n, 42f) * 90f
            2 -> (Mountain3DEngine.hsF(n, 43f) - 0.5f) * 180f
            else -> ((i / 4) % 2).toFloat()
        }
    })

    private val meteor: FloatBuffer = buffer(FloatArray(12))

    private val ribbon: FloatBuffer = buffer(FloatArray(97 * 10).also { a ->
        for (i in 0..96) {
            val u = i / 96f
            val x = sin(u * 2f * PI.toFloat()) * 435f
            val z = cos(u * 2f * PI.toFloat()) * 435f
            floatArrayOf(x, 45f, z, u, 0f, x, 291f, z, u, 1f).copyInto(a, i * 10)
        }
    })

    private val flakes: FloatBuffer = buffer(FloatArray(SNOW * 3) { i ->
        val n = (i / 3).toFloat()
        when (i % 3) {
            0 -> (Mountain3DEngine.hsF(n, 31f) - 0.5f) * 180f
            1 -> Mountain3DEngine.hsF(n, 32f) * 90f
            else -> (Mountain3DEngine.hsF(n, 33f) - 0.5f) * 180f
        }
    })

    /** À appeler quand la surface OpenGL est recréée. */
    fun reset() {
        auroraProgram = 0
        snowProgram = 0
        rainProgram = 0
        meteorProgram = 0
        uniforms.clear()
    }

    fun drawAurora(vp: FloatArray, time: Float, force: Float) {
        if (force <= 0.02f) return
        if (auroraProgram == 0) auroraProgram = program(AURORA_VS, AURORA_FS)
        begin(auroraProgram, vp, time, GLES30.GL_ONE)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glUniform1f(uniformLoc(auroraProgram, "uForce"), force)
        attribute(0, 3, ribbon, 0, 20)
        attribute(1, 2, ribbon, 3, 20)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 97 * 2)
        GLES30.glDisableVertexAttribArray(1)
        end()
    }

    fun drawSnow(vp: FloatArray, time: Float, amount: Float, viewportHeight: Int) {
        if (amount <= 0f) return
        if (snowProgram == 0) snowProgram = program(SNOW_VS, SNOW_FS)
        begin(snowProgram, vp, time, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUniform1f(uniformLoc(snowProgram, "uSize"), viewportHeight * 0.85f)
        attribute(0, 3, flakes, 0, 12)
        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, (SNOW * amount).toInt().coerceAtMost(SNOW))
        end()
    }

    fun drawRain(vp: FloatArray, time: Float, amount: Float) {
        if (amount <= 0.01f) return
        if (rainProgram == 0) rainProgram = program(RAIN_VS, RAIN_FS)
        begin(rainProgram, vp, time, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        attribute(0, 4, drops, 0, 16)
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, (RAIN * amount).toInt().coerceIn(0, RAIN) * 2)
        end()
    }

    /** Dessinés en coordonnées écran avant le terrain : la montagne les cache. */
    fun drawMeteors(time: Float, force: Float) {
        if (force <= 0.02f) return
        if (meteorProgram == 0) meteorProgram = program(METEOR_VS, METEOR_FS)
        begin(meteorProgram, IDENTITY, time, GLES30.GL_ONE)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        val periods = floatArrayOf(2f, 2.5f, 4f, 3f, 1.7f, 2.2f)
        periods.forEachIndexed { i, period ->
            val shifted = time + i * 0.73f
            val life = (shifted % period) / 0.9f
            if (life < 1f) {
                val seed = i * 31 + (shifted / period).toInt() * 17
                val x = -0.95f + (seed * 37 % 100) / 70f + 0.7f * life
                val y = 0.95f - (seed * 53 % 100) / 250f - 0.44f * life
                val grow = (life * 2f).coerceAtMost(1f)
                val alpha = sin(life * PI.toFloat()).coerceIn(0f, 1f) * force
                val tx = x - 0.32f * grow
                val ty = y + 0.20f * grow
                meteor.position(0)
                meteor.put(floatArrayOf(tx, ty, 0f, x - 0.003f, y - 0.005f, alpha, x + 0.003f, y + 0.005f, alpha, 0f, 0f, 0f))
                meteor.position(0)
                attribute(0, 3, meteor, 0, 12)
                GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
            }
        }
        end()
    }

    private fun begin(program: Int, vp: FloatArray, time: Float, blend: Int) {
        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(uniformLoc(program, "uVP"), 1, false, vp, 0)
        GLES30.glUniform1f(uniformLoc(program, "uTime"), time)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, blend)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(false)
    }

    private fun end() {
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun attribute(index: Int, size: Int, data: FloatBuffer, offset: Int, stride: Int) {
        data.position(offset)
        GLES30.glEnableVertexAttribArray(index)
        GLES30.glVertexAttribPointer(index, size, GLES30.GL_FLOAT, false, stride, data)
        data.position(0)
    }

    private fun buffer(values: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().apply { put(values); position(0) }

    private fun program(vs: String, fs: String): Int {
        fun shader(type: Int, source: String): Int {
            val id = GLES30.glCreateShader(type)
            GLES30.glShaderSource(id, source)
            GLES30.glCompileShader(id)
            return id
        }
        val id = GLES30.glCreateProgram()
        GLES30.glAttachShader(id, shader(GLES30.GL_VERTEX_SHADER, vs))
        GLES30.glAttachShader(id, shader(GLES30.GL_FRAGMENT_SHADER, fs))
        GLES30.glLinkProgram(id)
        val status = IntArray(1)
        GLES30.glGetProgramiv(id, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) android.util.Log.e("MountainSky", GLES30.glGetProgramInfoLog(id))
        return id
    }

    private companion object {
        const val SNOW = 2200
        const val RAIN = 3000
        val IDENTITY = floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)

        val RAIN_VS = """#version 300 es
            layout(location = 0) in vec4 aPos;
            uniform mat4 uVP;
            uniform float uTime;
            void main() {
                vec3 p = aPos.xyz;
                p.y = mod(p.y - uTime * 55.0, 90.0) + aPos.w * 2.2;
                gl_Position = uVP * vec4(p, 1.0);
            }
        """.trimIndent()

        val RAIN_FS = """#version 300 es
            precision mediump float;
            out vec4 color;
            void main() { color = vec4(0.7, 0.82, 1.0, 0.45); }
        """.trimIndent()

        val METEOR_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            uniform mat4 uVP;
            out float a;
            void main() { a = aPos.z; gl_Position = uVP * vec4(aPos.xy, 0.0, 1.0); }
        """.trimIndent()

        val METEOR_FS = """#version 300 es
            precision mediump float;
            in float a;
            out vec4 color;
            void main() { color = vec4(0.85, 0.92, 1.0, a); }
        """.trimIndent()

        val AURORA_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec2 aUv;
            uniform mat4 uVP;
            out vec2 v;
            void main() { v = aUv; gl_Position = uVP * vec4(aPos, 1.0); }
        """.trimIndent()

        val AURORA_FS = """#version 300 es
            precision highp float;
            uniform float uTime, uForce;
            in vec2 v;
            out vec4 color;
            void main() {
                float x = v.x * 6.2832;
                float base = 0.3 + 0.1 * sin(x * 3.0 + uTime * 0.2) + 0.05 * sin(x * 7.0 - uTime * 0.3);
                float h = v.y - base;
                float veil = smoothstep(0.0, 0.04, h) * exp(-h * 6.5);
                float folds = 0.55 + 0.45 * sin(x * 40.0 + sin(x * 9.0 + uTime * 0.5) * 3.0);
                vec3 c = mix(vec3(0.2, 1.0, 0.6), vec3(0.6, 0.3, 1.0), clamp(h * 3.0, 0.0, 1.0));
                color = vec4(c, veil * folds * uForce);
            }
        """.trimIndent()

        val SNOW_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            uniform mat4 uVP;
            uniform float uTime, uSize;
            void main() {
                vec3 p = aPos;
                p.y = mod(p.y - uTime * 6.0, 90.0);
                p.x += sin(uTime * 0.8 + aPos.y) * 1.2;
                gl_Position = uVP * vec4(p, 1.0);
                gl_PointSize = clamp(uSize / gl_Position.w, 2.0, 16.0);
            }
        """.trimIndent()

        val SNOW_FS = """#version 300 es
            precision mediump float;
            out vec4 color;
            void main() {
                float d = length(gl_PointCoord - 0.5);
                if (d > 0.5) discard;
                color = vec4(1.0, 1.0, 1.0, 0.9 * smoothstep(0.5, 0.15, d));
            }
        """.trimIndent()
    }
}

