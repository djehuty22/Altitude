package com.oddrelay.altitude.ui.mountain

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin
import kotlin.math.sqrt

/** Animaux low poly qu'on découvre en montant : renard, caribou (10 %), harfang (25 %). */
class MountainAnimals {
    private var program = 0
    private val data = FloatArray(36 * 40 * 6)
    private val buffer = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private var size = 0
    private var light = 1f
    private var ox = 0f
    private var oy = 0f
    private var oz = 0f
    private var scale = 1f

    fun reset() {
        program = 0
    }

    fun draw(vp: FloatArray, time: Float, daylight: Float, progress: Float) {
        if (program == 0) program = createProgram()
        size = 0
        light = 0.3f + 0.7f * daylight

        fox(time)
        if (progress >= 0.10f) caribou(time)
        if (progress >= 0.25f) owl(time)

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

    /** Place l'animal à côté du sentier, les pattes au sol. */
    private fun place(ratio: Float, away: Float, size: Float) {
        val t = Mountain3DEngine.trailPointAt(ratio)
        val length = sqrt(t.x * t.x + t.z * t.z).coerceAtLeast(1f)
        ox = t.x + t.x / length * away
        oz = t.z + t.z / length * away
        oy = Mountain3DEngine.heightAt(ox, oz)
        scale = size
    }

    private fun fox(time: Float) {
        place(0.06f, 4f, 1.4f)
        val tail = sin(time * 3f) * 0.15f
        box(0f, 0.7f, 0f, 1.4f, 0.6f, 0.55f, 0xD9641E)
        box(0.85f, 1.05f, 0f, 0.55f, 0.5f, 0.5f, 0xD9641E)
        box(1.2f, 0.95f, 0f, 0.3f, 0.2f, 0.22f, 0xF2EDE4)
        for (z in listOf(-0.17f, 0.17f)) box(0.78f, 1.42f, z, 0.14f, 0.28f, 0.14f, 0x3A2418)
        box(-0.95f, 0.85f + tail, 0f, 0.7f, 0.3f, 0.3f, 0xD9641E)
        box(-1.4f, 0.9f + tail, 0f, 0.28f, 0.24f, 0.24f, 0xF2EDE4)
        legs(0.5f, 0.2f, 0.45f, 0.16f, 0x3A2418)
    }

    private fun caribou(time: Float) {
        place(0.16f, 5f, 1.6f)
        val graze = sin(time * 0.6f) * 0.25f
        box(0f, 1.5f, 0f, 2f, 0.95f, 0.85f, 0x6B4A33)
        box(1.05f, 1.95f + graze * 0.5f, 0f, 0.45f, 0.9f, 0.45f, 0xD8CFC0)
        box(1.4f, 2.4f + graze, 0f, 0.75f, 0.45f, 0.45f, 0x6B4A33)
        for (z in listOf(-0.35f, 0.35f)) {
            box(1.2f, 2.95f + graze, z, 0.12f, 0.8f, 0.12f, 0x4A3A28)
            box(1.45f, 3.3f + graze, z * 1.3f, 0.55f, 0.12f, 0.12f, 0x4A3A28)
        }
        legs(0.75f, 0.28f, 1.05f, 0.2f, 0x3D2A1D)
    }

    private fun owl(time: Float) {
        place(0.30f, 3.5f, 1.5f)
        val turn = sin(time * 0.8f) * 0.2f
        box(0f, 0.6f, 0f, 0.4f, 1.2f, 0.4f, 0x4A3626) // souche
        box(0f, 1.65f, 0f, 0.65f, 0.9f, 0.6f, 0xF7F7F2)
        box(0f, 2.3f, turn * 0.3f, 0.6f, 0.45f, 0.6f, 0xF7F7F2)
        for (z in listOf(-0.15f, 0.15f)) box(0.32f, 2.35f, z + turn * 0.3f, 0.06f, 0.14f, 0.14f, 0xF5B81E)
        for (y in listOf(1.4f, 1.75f)) box(0.34f, y, 0f, 0.04f, 0.08f, 0.45f, 0x555050)
    }

    private fun legs(x: Float, z: Float, height: Float, width: Float, color: Int) {
        for (lx in listOf(-x, x)) for (lz in listOf(-z, z)) box(lx, height / 2f, lz, width, height, width, color)
    }

    private fun box(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, hex: Int) {
        val c = Mountain3DEngine.srgbHexToLinear(hex)
        val p = Array(8) { i ->
            floatArrayOf(
                ox + (x + if (i and 1 == 0) -w / 2 else w / 2) * scale,
                oy + (y + if (i and 2 == 0) -h / 2 else h / 2) * scale,
                oz + (z + if (i and 4 == 0) -d / 2 else d / 2) * scale
            )
        }
        fun face(a: Int, b: Int, cc: Int, dd: Int, shade: Float) {
            for (i in intArrayOf(a, b, cc, a, cc, dd)) {
                p[i].copyInto(data, size)
                size += 3
                data[size++] = c.r * shade * light
                data[size++] = c.g * shade * light
                data[size++] = c.b * shade * light
            }
        }
        face(2, 3, 7, 6, 1f)
        face(0, 1, 5, 4, 0.4f)
        face(1, 3, 7, 5, 0.85f)
        face(0, 2, 6, 4, 0.6f)
        face(4, 5, 7, 6, 0.75f)
        face(0, 1, 3, 2, 0.65f)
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
}

