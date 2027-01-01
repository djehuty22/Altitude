package com.oddrelay.altitude.ui.mountain

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.sin

/** Aigle low poly qui plane en cercle autour du sommet. */
class MountainEagle {
    private var program = 0
    private val data = FloatArray(MAX_VERTICES * 6)
    private val buffer = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var size = 0

    fun reset() {
        program = 0
    }

    fun draw(vp: FloatArray, time: Float, daylight: Float) {
        if (program == 0) program = createProgram()
        build(time, 0.35f + 0.65f * daylight)

        GLES30.glBindVertexArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(program, "uVP"), 1, false, vp, 0)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        buffer.position(0)
        buffer.put(data, 0, size)
        buffer.position(0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 24, buffer)
        buffer.position(3)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 24, buffer)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, size / 6)
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun build(time: Float, light: Float) {
        size = 0
        val angle = time * 0.22f
        val center = Vec3(cos(angle) * 36f, 63f + sin(time * 0.35f) * 3f, sin(angle) * 36f)
        val forward = Vec3(-sin(angle), 0f, cos(angle))
        // Légère inclinaison vers l'intérieur du virage
        val inward = Vec3(-cos(angle), 0f, -sin(angle))
        val up = Vec3(0f, 1f, 0f)

        // Quelques battements d'ailes, puis un long vol plané
        val flapping = (time % 9f) < 2.4f
        val flap = if (flapping) sin(time * 7f) * 1.4f else 0.45f

        fun p(front: Float, side: Float, height: Float) =
            center + forward * front + inward * side + up * (height + side * -0.12f)

        val body = LinearRgb(0.23f, 0.13f, 0.06f)
        val wing = LinearRgb(0.17f, 0.10f, 0.05f)
        val tip = LinearRgb(0.07f, 0.05f, 0.04f)
        val white = LinearRgb(0.93f, 0.91f, 0.86f)
        val beak = LinearRgb(0.95f, 0.66f, 0.08f)

        val nose = p(1.5f, 0f, 0f)
        val rear = p(-1.5f, 0f, 0f)
        val back = p(0f, 0f, 0.55f)
        val belly = p(0f, 0f, -0.4f)
        val left = p(0f, 0.55f, 0f)
        val right = p(0f, -0.55f, 0f)

        // Corps
        triangle(nose, left, back, body, light)
        triangle(nose, back, right, body, light * 0.85f)
        triangle(rear, back, left, body, light * 0.9f)
        triangle(rear, right, back, body, light * 0.75f)
        triangle(nose, belly, left, body, light * 0.6f)
        triangle(nose, right, belly, body, light * 0.55f)
        triangle(rear, left, belly, body, light * 0.6f)
        triangle(rear, belly, right, body, light * 0.55f)

        // Tête blanche et bec
        val head = p(2.3f, 0f, 0.2f)
        triangle(nose, p(1.6f, 0.4f, 0.25f), head, white, light)
        triangle(nose, head, p(1.6f, -0.4f, 0.25f), white, light * 0.9f)
        triangle(p(1.6f, 0.4f, 0.25f), p(1.6f, -0.4f, 0.25f), head, white, light)
        triangle(head, p(2.2f, 0.14f, 0.15f), p(2.8f, 0f, -0.05f), beak, light)
        triangle(head, p(2.8f, 0f, -0.05f), p(2.2f, -0.14f, 0.15f), beak, light * 0.85f)

        // Queue blanche en éventail
        triangle(rear, p(-2.6f, 0.75f, 0f), p(-2.8f, 0f, 0f), white, light)
        triangle(rear, p(-2.8f, 0f, 0f), p(-2.6f, -0.75f, 0f), white, light * 0.9f)

        // Ailes en deux sections avec plumes au bout
        for (s in floatArrayOf(1f, -1f)) {
            val shade = if (s > 0f) light else light * 0.85f
            val rootFront = p(0.8f, 0.45f * s, 0.1f)
            val rootBack = p(-0.8f, 0.45f * s, 0.1f)
            val midFront = p(0.9f, 2.7f * s, flap * 0.55f)
            val midBack = p(-0.9f, 2.7f * s, flap * 0.55f)
            val end = p(0.1f, 4.9f * s, flap)
            triangle(rootFront, midFront, rootBack, wing, shade)
            triangle(rootBack, midFront, midBack, wing, shade * 0.9f)
            triangle(midFront, end, midBack, wing, shade)
            for (feather in 0..2) {
                val x = 0.45f - feather * 0.5f
                triangle(midBack, p(x, 4.6f * s, flap), p(x - 0.7f, 5.6f * s, flap * 1.1f), tip, shade)
            }
        }
    }

    private fun triangle(a: Vec3, b: Vec3, c: Vec3, color: LinearRgb, shade: Float) {
        for (v in arrayOf(a, b, c)) {
            data[size++] = v.x
            data[size++] = v.y
            data[size++] = v.z
            data[size++] = color.r * shade
            data[size++] = color.g * shade
            data[size++] = color.b * shade
        }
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
            layout(location = 1) in vec3 aColor;
            uniform mat4 uVP;
            out vec3 c;
            void main() { c = aColor; gl_Position = uVP * vec4(aPos, 1.0); }
        """.trimIndent()
        // Les couleurs sont linéaires : conversion approximative vers l'écran
        val fragment = """#version 300 es
            precision mediump float;
            in vec3 c;
            out vec4 color;
            void main() { color = vec4(pow(c, vec3(0.4545)), 1.0); }
        """.trimIndent()
        val id = GLES30.glCreateProgram()
        GLES30.glAttachShader(id, shader(GLES30.GL_VERTEX_SHADER, vertex))
        GLES30.glAttachShader(id, shader(GLES30.GL_FRAGMENT_SHADER, fragment))
        GLES30.glLinkProgram(id)
        return id
    }

    private companion object {
        const val MAX_VERTICES = 120
    }
}

