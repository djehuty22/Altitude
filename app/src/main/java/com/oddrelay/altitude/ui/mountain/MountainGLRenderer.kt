package com.oddrelay.altitude.ui.mountain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class CampRenderInfo(
    val projectId: Long,
    val ratio: Float,
    val colorHex: Long,
    val photoUri: String?
)

data class MountainRenderState(
    val progress: Float = 0f,
    val hour: Float = 23f,
    val resetToken: Int = 0,
    val camps: List<CampRenderInfo> = emptyList(),
    val weather: Weather = Weather.CLEAR,
    val meteorToken: Int = 0,
    val gooseToken: Int = 0,
    val zoom: Float = 1.0f
)

class MountainGLRenderer(
    private val context: Context
) : GLSurfaceView.Renderer {

    // Emplacements des uniforms gardés en mémoire (évite un appel au pilote à chaque image)
    private val uniforms = HashMap<Int, HashMap<String, Int>>()
    private fun uniformLoc(program: Int, name: String): Int =
        uniforms.getOrPut(program) { HashMap() }.getOrPut(name) { GLES30.glGetUniformLocation(program, name) }

    private var frameCount = 0
    private val sky = MountainSky()
    private val eagle = MountainEagle()
    private val animals = MountainAnimals()
    private val details = MountainDetails()
    private val camp = MountainCamp()

    // Valeurs de météo lissées pour les fondus
    private var cover = -1f
    private var clearness = 1f
    private var snowAmount = 0f
    private var rainAmount = 0f
    private var fogNear = 120f
    private var fogFar = 330f

    // Pluie de météores : première après 30 s, puis toutes les 5 à 10 minutes
    private var nextShower = 30f
    private var showerStart = -100f
    private var lastMeteorToken = 0

    @Volatile
    var state: MountainRenderState = MountainRenderState()

    @Volatile
    private var isInteracting = false

    @Volatile
    private var cameraDistance = 128f

    @Volatile
    private var pitchDeg = 16f

    @Volatile
    private var pendingYawDeltaRad = 0f

    @Volatile
    private var lastResetToken = 0

    fun onUserDrag(deltaX: Float, deltaY: Float) {
        // Horizontal drag orbits camera azimuth; gentle vertical tilt clamped
        pendingYawDeltaRad -= deltaX * 0.008f
        pitchDeg = (pitchDeg + deltaY * 0.08f).coerceIn(8f, 36f)
    }

    fun onUserPinch(zoomFactor: Float) {
        if (zoomFactor > 0f && !zoomFactor.isNaN()) {
            cameraDistance = (cameraDistance / zoomFactor).coerceIn(35f, 160f)
        }
    }

    fun setInteracting(active: Boolean) {
        isInteracting = active
    }

    fun resetCamera() {
        cameraDistance = 128f
        pitchDeg = 16f
        pendingYawDeltaRad = 0f
        currentYawRad = 0.9f
    }

    private lateinit var sceneData: MountainSceneData

    // Shader programs
    private var standardProgram = 0
    private var waterProgram = 0
    private var skyProgram = 0
    private var starProgram = 0
    private var spriteProgram = 0
    private var trailProgram = 0
    private var shadowProgram = 0

    // Textures
    private var grainTexId = 0
    private var cloudTexId = 0
    private var shadowFbo = 0
    private var shadowTexId = 0
    private var shadowsAvailable = false
    private val shadowSize = 1024

    // Photo textures for completed camps
    @Volatile
    private var photoExecutor = Executors.newSingleThreadExecutor()
    private val pendingBitmaps = ConcurrentHashMap<String, Bitmap>()
    private val requestedPhotos = ConcurrentHashMap.newKeySet<String>()
    private val photoTextures = mutableMapOf<String, Int>()

    // VAOs
    private var terrainVao = 0
    private var waterVao = 0
    private var treeVao = 0
    private var rangeVao = 0
    private var leafVao = 0
    private var rockVao = 0
    private var trailVao = 0
    private var skyVao = 0
    private var starVao = 0
    private var sphereVao = 0
    private var cone4Vao = 0
    private var cone7Vao = 0
    private var cyl6Vao = 0
    private var cyl8Vao = 0
    private var boxVao = 0
    private var quadVao = 0
    private var flagVao = 0
    private var flagVbo = 0
    private lateinit var flagDynamicPos: FloatArray
    private lateinit var flagDynamicBuf: FloatBuffer

    // Matrices & scratch buffers
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val lightViewMatrix = FloatArray(16)
    private val lightProjMatrix = FloatArray(16)
    private val lightVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val tmpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val invViewMatrix = FloatArray(16)

    // Animation state
    private var viewportW = 1
    private var viewportH = 1
    private var lastTimeNs = 0L
    private var elapsedSec = 0f
    private var smoothedProgress = -1f
    private var cloudRotation = 0f
    @Volatile
    private var currentYawRad = 0.9f

    // Reusable palette
    private val nightColor = Mountain3DEngine.srgbHexToLinear(0x07101F)
    private val dayColor = Mountain3DEngine.srgbHexToLinear(0x8FC0E0)
    private val roseColor = Mountain3DEngine.srgbHexToLinear(0xE58A62)
    private val whiteColor = LinearRgb(1f, 1f, 1f)
    private val campPalette = intArrayOf(0xE0662A, 0x2F8F9D, 0xC9A227, 0x8A4FBF)

    // Reusable color vectors
    private var bgR = 0f; private var bgG = 0f; private var bgB = 0f
    private var sunColR = 1f; private var sunColG = 1f; private var sunColB = 1f
    private var sunDirX = 0f; private var sunDirY = 1f; private var sunDirZ = 0f
    private var sunIntensity = 1f
    private var hemiIntensity = 0.5f
    private var firePosX = 0f; private var firePosY = 0f; private var firePosZ = 0f
    private var fireIntensity = 0f
    private var spotPosX = 0f; private var spotPosY = 0f; private var spotPosZ = 0f
    private var spotDirX = 0f; private var spotDirY = 0f; private var spotDirZ = 1f
    private var spotIntensity = 0f
    private var haloPosX = 0f; private var haloPosY = 0f; private var haloPosZ = 0f
    private var haloIntensity = 0f
    private var camX = 0f; private var camY = 40f; private var camZ = 100f

    // Uniform locations cache (standardProgram)
    private var stMVP = -1; private var stModel = -1; private var stLightVP = -1
    private var stUseInstancing = -1; private var stUseVertexColor = -1
    private var stBaseColor = -1; private var stEmissive = -1; private var stRoughness = -1
    private var stUseBump = -1; private var stBumpScale = -1; private var stBumpRepeat = -1
    private var stShadowEnabled = -1; private var stShadowMap = -1; private var stGrainMap = -1
    private var stFogColor = -1; private var stFogNear = -1; private var stFogFar = -1
    private var stCamPos = -1; private var stHemiIntensity = -1
    private var stSunDir = -1; private var stSunColor = -1; private var stSunIntensity = -1
    private var stFirePos = -1; private var stFireIntensity = -1
    private var stSpotPos = -1; private var stSpotDir = -1; private var stSpotIntensity = -1
    private var stHaloPos = -1; private var stHaloIntensity = -1

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        sky.reset()
        eagle.reset()
        animals.reset()
        details.reset()
        camp.reset()
        uniforms.clear()
        frameCount = 0
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        sceneData = MountainMeshBuilder.getOrBuild()
        flagDynamicPos = sceneData.flagBasePositions.copyOf()
        flagDynamicBuf = ByteBuffer.allocateDirect(flagDynamicPos.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()

        compilePrograms()
        cacheStandardUniforms()
        uploadGeometry()
        uploadProceduralTextures()
        setupShadowMap()

        lastTimeNs = System.nanoTime()
        currentYawRad = 0.9f
        lastResetToken = state.resetToken
        smoothedProgress = state.progress.coerceIn(0f, 1f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportW, viewportH)
    }

    override fun onDrawFrame(gl: GL10?) {
        // 30 images par seconde au repos, pleine vitesse quand on touche la montagne
        if (!isInteracting) {
            val waitMs = 33L - (System.nanoTime() - lastTimeNs) / 1_000_000L
            if (waitMs > 0L) Thread.sleep(waitMs.coerceAtMost(33L))
        }
        val now = System.nanoTime()
        val dt = ((now - lastTimeNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastTimeNs = now
        elapsedSec += dt

        val st = state
        uploadPendingPhotoTextures()

        // Handle camera reset trigger
        if (st.resetToken != lastResetToken) {
            lastResetToken = st.resetToken
            resetCamera()
        }

        // Smooth camera distance interpolation towards target render state zoom
        val targetDist = (128f / st.zoom.coerceIn(0.6f, 2.5f)).coerceIn(35f, 160f)
        if (!isInteracting) {
            cameraDistance += (targetDist - cameraDistance) * (dt * 3.5f).coerceAtMost(1f)
        }

        // Apply user drag or gentle idle orbit matching monde()
        val delta = pendingYawDeltaRad
        if (delta != 0f) {
            currentYawRad += delta
            pendingYawDeltaRad = 0f
        } else if (!isInteracting) {
            currentYawRad += dt * 0.04f
        }

        // Smooth hiker progress toward target
        if (smoothedProgress < 0f) smoothedProgress = st.progress.coerceIn(0f, 1f)
        val targetProgress = st.progress.coerceIn(0f, 1f)
        smoothedProgress += (targetProgress - smoothedProgress) * (dt * 1.5f).coerceAtMost(1f)
        val isMoving = abs(targetProgress - smoothedProgress) > 0.003f

        // Compute day/night angle matching monde() & DayNightCycle
        val hour = st.hour
        val sunArc = if (hour in 5.5f..19.5f) {
            ((hour - 5.5f) / 14f) * PI.toFloat()
        } else {
            val nightH = if (hour > 19.5f) hour - 19.5f else hour + 4.5f
            PI.toFloat() + (nightH / 10f) * PI.toFloat()
        }
        val s = sin(sunArc)
        val d = Mountain3DEngine.smoothstep(s, -0.15f, 0.35f)
        val roseAmt = (1f - abs(s) * 3f).coerceAtLeast(0f) * 0.7f

        val clearSky = nightColor.lerp(dayColor, d).lerp(roseColor, roseAmt)
        val grey = Mountain3DEngine.srgbHexToLinear(0x8D99A6) * (0.2f + d * 0.8f)
        val targetCover = when (st.weather) {
            Weather.CLEAR -> 0f
            Weather.FOG -> 0.75f
            else -> 0.4f
        }
        val targetClear = if (st.weather == Weather.CLEAR) 1f else 0f
        val targetSnow = when {
            st.weather == Weather.SNOW -> 1f
            Mountain3DEngine.isWinter && st.weather == Weather.CLEAR -> 0.2f
            else -> 0f
        }
        val targetRain = if (st.weather == Weather.RAIN) 1f else 0f
        val targetNear = when (st.weather) { Weather.CLEAR -> 170f; Weather.FOG -> 70f; else -> 100f }
        val targetFar = when (st.weather) { Weather.CLEAR -> 600f; Weather.FOG -> 235f; else -> 290f }
        // Première image : aucun fondu. Ensuite, environ 4 secondes.
        val blend = if (cover < 0f) 1f else (dt * 0.7f).coerceAtMost(1f)
        if (cover < 0f) cover = 0f
        cover += (targetCover - cover) * blend
        clearness += (targetClear - clearness) * blend
        snowAmount += (targetSnow - snowAmount) * blend
        rainAmount += (targetRain - rainAmount) * blend
        fogNear += (targetNear - fogNear) * blend
        fogFar += (targetFar - fogFar) * blend
        val bg = clearSky.lerp(grey, cover)
        bgR = bg.r; bgG = bg.g; bgB = bg.b

        // Sun/Moon direction (mirrors below horizon to act as moon at night)
        val rawVx = cos(sunArc)
        val rawVy = s
        val rawVz = -0.35f
        val sunVec = if (s < 0f) {
            Vec3(-rawVx, -rawVy, rawVz).normalized()
        } else {
            Vec3(rawVx, rawVy, rawVz).normalized()
        }
        sunDirX = sunVec.x; sunDirY = sunVec.y; sunDirZ = sunVec.z

        val sunCol = when {
            s < 0f -> Mountain3DEngine.srgbHexToLinear(0x8FA8FF)
            s < 0.3f -> Mountain3DEngine.srgbHexToLinear(0xFFB070)
            else -> Mountain3DEngine.srgbHexToLinear(0xFFF4E0)
        }
        sunColR = sunCol.r; sunColG = sunCol.g; sunColB = sunCol.b
        sunIntensity = (if (s < 0f) 0.32f else 0.35f + d * 0.85f) * (0.65f + 0.35f * clearness)
        hemiIntensity = 0.22f + d * 0.50f

        // Base camp campfire
        val campBase = Mountain3DEngine.baseCampPoint
        firePosX = campBase.x + 1.5f
        firePosY = campBase.y + 2.0f
        firePosZ = campBase.z + 2.0f
        val flicker = sin(elapsedSec * 13f) * 0.21f + sin(elapsedSec * 7f) * 0.21f
        fireIntensity = (1f - d) * (1.54f + flicker)

        // Hiker transform & orientation
        val hikerBase = Mountain3DEngine.trailPointAt(smoothedProgress)
        val bounce = if (isMoving) abs(sin(elapsedSec * 9f)) * 0.6f else 0f
        val hikerPos = Vec3(hikerBase.x, hikerBase.y + bounce, hikerBase.z)
        val ahead = Mountain3DEngine.trailPointAt((smoothedProgress + 0.02f).coerceAtMost(1f))
        val hikerYawRad = if (smoothedProgress < 0.98f) {
            atan2(ahead.x - hikerPos.x, ahead.z - hikerPos.z)
        } else {
            0f
        }
        val hSin = sin(hikerYawRad)
        val hCos = cos(hikerYawRad)
        val hScale = 1.25f

        // Hiker headlamp SpotLight & halo PointLight in world space
        spotPosX = hikerPos.x + hSin * 0.5f * hScale
        spotPosY = hikerPos.y + 2.8f * hScale
        spotPosZ = hikerPos.z + hCos * 0.5f * hScale
        val targetWorldX = hikerPos.x + hSin * 9f * hScale
        val targetWorldY = hikerPos.y
        val targetWorldZ = hikerPos.z + hCos * 9f * hScale
        val sd = Vec3(targetWorldX - spotPosX, targetWorldY - spotPosY, targetWorldZ - spotPosZ).normalized()
        spotDirX = sd.x; spotDirY = sd.y; spotDirZ = sd.z
        spotIntensity = (1f - d) * 1.1f

        haloPosX = hikerPos.x + hSin * 1.0f * hScale
        haloPosY = hikerPos.y + 3.2f * hScale
        haloPosZ = hikerPos.z + hCos * 1.0f * hScale
        haloIntensity = (1f - d) * 0.4f

        // Camera matching monde() with dynamic focus on hiker position when zoomed in
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        val fov = if (viewportW < viewportH) 58f else 42f
        val dist = cameraDistance.coerceIn(35f, 160f)
        val pitchRad = pitchDeg.coerceIn(8f, 36f) * (PI.toFloat() / 180f)

        // Smooth camera target blending toward hiker position during climb zoom
        val zoomFocusFactor = ((128f - dist) / (128f - 65f)).coerceIn(0f, 1f)
        val defaultLookX = 0f
        val defaultLookY = Mountain3DEngine.LOOK_AT_Y + 4f
        val defaultLookZ = 0f

        val targetLookX = defaultLookX + (hikerPos.x - defaultLookX) * zoomFocusFactor
        val targetLookY = defaultLookY + ((hikerPos.y + 1.8f) - defaultLookY) * zoomFocusFactor
        val targetLookZ = defaultLookZ + (hikerPos.z - defaultLookZ) * zoomFocusFactor

        // Smoothly rotate camera azimuth to face the hiker's side when zoomed in (even if behind mountain)
        if (zoomFocusFactor > 0.05f && !isInteracting) {
            val hikerAzimuth = atan2(hikerPos.x, hikerPos.z)
            var angleDiff = (hikerAzimuth - currentYawRad) % (2f * PI.toFloat())
            if (angleDiff > PI.toFloat()) angleDiff -= 2f * PI.toFloat()
            if (angleDiff < -PI.toFloat()) angleDiff += 2f * PI.toFloat()

            currentYawRad += angleDiff * (dt * 3.5f * zoomFocusFactor).coerceAtMost(1f)
        }

        camY = targetLookY + dist * sin(pitchRad)
        val horizDist = dist * cos(pitchRad)
        camX = targetLookX + sin(currentYawRad) * horizDist
        camZ = targetLookZ + cos(currentYawRad) * horizDist

        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 1f, 900f)
        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            targetLookX, targetLookY, targetLookZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.invertM(invViewMatrix, 0, viewMatrix, 0)

        // Update animated summit flag vertices
        updateWavingFlag(elapsedSec)

        // Cloud drift
        cloudRotation += dt * 0.012f

        // Shadow pass
        Matrix.setLookAtM(
            lightViewMatrix, 0,
            sunDirX * 120f, sunDirY * 120f + 16f, sunDirZ * 120f,
            0f, 14f, 0f,
            0f, 1f, 0f
        )
        Matrix.orthoM(lightProjMatrix, 0, -90f, 90f, -90f, 90f, 10f, 280f)
        Matrix.multiplyMM(lightVpMatrix, 0, lightProjMatrix, 0, lightViewMatrix, 0)

        // Le soleil bouge lentement : ombres recalculées 1 image sur 4
        if (shadowsAvailable && frameCount++ % 4 == 0) {
            renderShadowPass(hikerPos, hikerYawRad, campBase, st.camps)
        }

        // Main pass
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        GLES30.glClearColor(bgR, bgG, bgB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        drawSkyDome(bg)
        drawStars((1f - d) * clearness)
        sky.drawAurora(vpMatrix, elapsedSec, (1f - d) * (0.2f + 0.65f * clearness))
        details.drawStars(vpMatrix, elapsedSec, (1f - d) * clearness)
        if (st.meteorToken != lastMeteorToken) {
            lastMeteorToken = st.meteorToken
            nextShower = elapsedSec
        }
        if (elapsedSec >= nextShower) {
            showerStart = elapsedSec
            nextShower = elapsedSec + 8f + (300..600).random()
        }
        if (elapsedSec - showerStart < 8f) {
            sky.drawMeteors(elapsedSec - showerStart, (1f - d) * clearness)
        }
        drawAstre(sunVec, sunCol, s < 0f)
        drawStandardSceneObjects(
            d = d,
            campBase = campBase,
            hikerPos = hikerPos,
            hikerYawRad = hikerYawRad,
            camps = st.camps
        )
        camp.draw(
            vp = vpMatrix,
            time = elapsedSec,
            daylight = d,
            sun = Vec3(sunDirX, sunDirY, sunDirZ),
            fog = bg,
            fogNear = fogNear,
            fogFar = fogFar,
            cameraPos = Vec3(camX, camY, camZ),
            hiker = hikerPos,
            hikerYaw = hikerYawRad,
            camps = st.camps.mapIndexed { idx, item ->
                val hex = if (item.colorHex != 0L) (item.colorHex and 0xFFFFFF).toInt() else campPalette[idx % campPalette.size]
                Mountain3DEngine.trailPointAt((item.ratio - idx * 0.015f).coerceIn(0.1f, 0.92f)) to hex
            }
        )
        drawTrailRibbon(smoothedProgress, d)
        drawWaterPlane(bg, d)
        drawClouds(bg, d)
        drawCampPhotoSprites(st.camps)
        details.drawSmoke(vpMatrix, elapsedSec, firePosX, firePosY, firePosZ, viewportH, d)
        details.drawGeese(vpMatrix, elapsedSec, st.gooseToken, camX, camZ, d)
        animals.draw(vpMatrix, elapsedSec, d, smoothedProgress)
        // L'aigle ne vole que le jour
        if (d > 0.35f) eagle.draw(vpMatrix, elapsedSec, d)
        sky.drawSnow(vpMatrix, elapsedSec, snowAmount, viewportH)
        sky.drawRain(vpMatrix, elapsedSec, rainAmount)
    }

    private fun renderShadowPass(
        hikerPos: Vec3,
        hikerYawRad: Float,
        campBase: Vec3,
        camps: List<CampRenderInfo>
    ) {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glViewport(0, 0, shadowSize, shadowSize)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        GLES30.glUseProgram(shadowProgram)
        val uVP = uniformLoc(shadowProgram, "uLightVP")
        val uModel = uniformLoc(shadowProgram, "uModel")
        val uInst = uniformLoc(shadowProgram, "uUseInstancing")
        GLES30.glUniformMatrix4fv(uVP, 1, false, lightVpMatrix, 0)

        // Terrain
        GLES30.glUniform1f(uInst, 0f)
        GLES30.glUniformMatrix4fv(uModel, 1, false, identityMatrix, 0)
        GLES30.glBindVertexArray(terrainVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.terrain.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)

        // Instanced trees
        GLES30.glUniform1f(uInst, 1f)
        GLES30.glBindVertexArray(treeVao)
        GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, sceneData.treeMesh.vertexCount, sceneData.treeCount)
        GLES30.glBindVertexArray(leafVao)
        GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, sceneData.leafMesh.vertexCount, sceneData.leafCount)

        // Instanced rocks
        GLES30.glBindVertexArray(rockVao)
        GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, sceneData.rockMesh.vertexCount, sceneData.rockCount)

        // Hiker torso
        setModelTRS(hikerPos.x, hikerPos.y + 1.3f * 1.25f, hikerPos.z, 0f, hikerYawRad, 0f, 0.75f, 2.25f, 0.75f)
        GLES30.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES30.glBindVertexArray(cyl8Vao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, sceneData.unitCylinder8.vertexCount)

        GLES30.glBindVertexArray(0)
    }

    private fun drawSkyDome(bg: LinearRgb) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthMask(false)
        GLES30.glUseProgram(skyProgram)
        GLES30.glUniformMatrix4fv(uniformLoc(skyProgram, "uMVP"), 1, false, vpMatrix, 0)
        GLES30.glUniform3f(uniformLoc(skyProgram, "uBas"), bg.r, bg.g, bg.b)
        GLES30.glUniform3f(uniformLoc(skyProgram, "uHaut"), bg.r * 0.55f, bg.g * 0.55f, bg.b * 0.55f)
        GLES30.glBindVertexArray(skyVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.skyDome.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun drawStars(opacity: Float) {
        if (opacity <= 0.02f) return
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)
        GLES30.glUseProgram(starProgram)
        GLES30.glUniformMatrix4fv(uniformLoc(starProgram, "uMVP"), 1, false, vpMatrix, 0)
        GLES30.glUniform1f(uniformLoc(starProgram, "uOpacity"), opacity.coerceIn(0f, 1f))
        GLES30.glUniform1f(uniformLoc(starProgram, "uPointSize"), (context.resources.displayMetrics.density * 1.8f).coerceIn(1.5f, 4.5f))
        GLES30.glBindVertexArray(starVao)
        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, sceneData.starCount)
        GLES30.glBindVertexArray(0)
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun calculateMoonPhase(date: java.util.Calendar = java.util.Calendar.getInstance()): Float {
        val year = date.get(java.util.Calendar.YEAR)
        val month = date.get(java.util.Calendar.MONTH) + 1
        val day = date.get(java.util.Calendar.DAY_OF_MONTH)
        val c = (365.25 * (year + 4716)).toLong()
        val e = (30.6001 * (if (month <= 2) month + 12 else month)).toLong()
        val jd = c + e + day - 1524.5
        val daysSinceNew = (jd - 2451549.5) % 29.53058770576
        val phaseFraction = (daysSinceNew / 29.53058770576).toFloat()
        return if (phaseFraction < 0) phaseFraction + 1f else phaseFraction
    }

    private fun drawAstre(dir: Vec3, color: LinearRgb, isMoon: Boolean) {
        GLES30.glUseProgram(spriteProgram)
        val scale = if (isMoon) 5.4f else 9.0f
        setModelTRS(dir.x * 330f, dir.y * 330f, dir.z * 330f, 0f, 0f, 0f, scale, scale, scale)
        Matrix.multiplyMM(tmpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uniformLoc(spriteProgram, "uMVP"), 1, false, tmpMatrix, 0)
        GLES30.glUniform1f(uniformLoc(spriteProgram, "uUseTexture"), 0f)
        GLES30.glUniform1f(uniformLoc(spriteProgram, "uApplyGamma"), 1f)
        GLES30.glUniform4f(uniformLoc(spriteProgram, "uColor"), color.r, color.g, color.b, 1f)
        GLES30.glBindVertexArray(sphereVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.unitSphere.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)

        // Real Astronomical Moon Phase Shading (Croissant / Quartier / Pleine Lune)
        if (isMoon) {
            val phaseFraction = calculateMoonPhase()
            val shadowOffsetFactor = cos(phaseFraction * 2f * PI.toFloat()) * 0.85f
            if (abs(shadowOffsetFactor) > 0.05f) {
                val shadowX = dir.x * 330f + shadowOffsetFactor * scale * 0.7f
                val shadowY = dir.y * 330f
                val shadowZ = dir.z * 330f
                setModelTRS(shadowX, shadowY, shadowZ, 0f, 0f, 0f, scale * 0.98f, scale * 0.98f, scale * 0.98f)
                Matrix.multiplyMM(tmpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES30.glUniformMatrix4fv(uniformLoc(spriteProgram, "uMVP"), 1, false, tmpMatrix, 0)
                GLES30.glUniform4f(uniformLoc(spriteProgram, "uColor"), bgR * 0.92f, bgG * 0.92f, bgB * 0.92f, 0.98f)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.unitSphere.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
            }
        }
        GLES30.glBindVertexArray(0)
    }

    private fun drawStandardSceneObjects(
        d: Float,
        campBase: Vec3,
        hikerPos: Vec3,
        hikerYawRad: Float,
        camps: List<CampRenderInfo>
    ) {
        GLES30.glUseProgram(standardProgram)
        GLES30.glUniformMatrix4fv(stLightVP, 1, false, lightVpMatrix, 0)
        GLES30.glUniform1f(stShadowEnabled, if (shadowsAvailable) 1f else 0f)
        GLES30.glUniform3f(stFogColor, bgR, bgG, bgB)
        GLES30.glUniform1f(stFogNear, fogNear)
        GLES30.glUniform1f(stFogFar, fogFar)
        GLES30.glUniform3f(stCamPos, camX, camY, camZ)
        GLES30.glUniform3f(uniformLoc(standardProgram, "uBlobPos"), hikerPos.x, hikerPos.y, hikerPos.z)
        GLES30.glUniform1f(stHemiIntensity, hemiIntensity)
        GLES30.glUniform3f(stSunDir, sunDirX, sunDirY, sunDirZ)
        GLES30.glUniform3f(stSunColor, sunColR, sunColG, sunColB)
        GLES30.glUniform1f(stSunIntensity, sunIntensity)
        GLES30.glUniform3f(stFirePos, firePosX, firePosY, firePosZ)
        GLES30.glUniform1f(stFireIntensity, fireIntensity)
        GLES30.glUniform3f(stSpotPos, spotPosX, spotPosY, spotPosZ)
        GLES30.glUniform3f(stSpotDir, spotDirX, spotDirY, spotDirZ)
        GLES30.glUniform1f(stSpotIntensity, spotIntensity)
        GLES30.glUniform3f(stHaloPos, haloPosX, haloPosY, haloPosZ)
        GLES30.glUniform1f(stHaloIntensity, haloIntensity)
        GLES30.glUniform1f(stRoughness, 0.95f)
        GLES30.glUniform3f(stEmissive, 0f, 0f, 0f)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTexId)
        GLES30.glUniform1i(stShadowMap, 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, grainTexId)
        GLES30.glUniform1i(stGrainMap, 1)

        // 1. Terrain mesh (vertex color + grain bump)
        GLES30.glUniform1f(stUseInstancing, 0f)
        GLES30.glUniform1f(stUseVertexColor, 1f)
        GLES30.glUniform1f(stUseBump, 1f)
        GLES30.glUniform1f(stBumpScale, 0.7f)
        GLES30.glUniform1f(stBumpRepeat, 22f)
        GLES30.glUniformMatrix4fv(stModel, 1, false, identityMatrix, 0)
        GLES30.glUniformMatrix4fv(stMVP, 1, false, vpMatrix, 0)
        GLES30.glBindVertexArray(terrainVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.terrain.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(rangeVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.range.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)

        // 2. Instanced pine trees (4,200 trees in 1 draw call!)
        GLES30.glUniform1f(stUseBump, 0f)
        GLES30.glUniform1f(stUseInstancing, 1f)
        GLES30.glUniform1f(stUseVertexColor, 1f)
        GLES30.glBindVertexArray(treeVao)
        GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, sceneData.treeMesh.vertexCount, sceneData.treeCount)
        GLES30.glBindVertexArray(leafVao)
        GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, sceneData.leafMesh.vertexCount, sceneData.leafCount)

        // 3. Instanced rocks (700 dodecahedrons in 1 draw call!)
        GLES30.glBindVertexArray(rockVao)
        GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, sceneData.rockMesh.vertexCount, sceneData.rockCount)

        // Non-instanced props
        GLES30.glUniform1f(stUseInstancing, 0f)
        GLES30.glUniform1f(stUseVertexColor, 0f)

        // 4. Summit Pole & Waving Flag
        val haut = Mountain3DEngine.summitPoint
        drawSolid(cyl6Vao, sceneData.unitCylinder6, 0xDDDDDD, haut.x, haut.y + 2.8f, haut.z, 0f, 0f, 0f, 0.12f, 7f, 0.12f)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        val flagColor = Mountain3DEngine.srgbHexToLinear(0xD9481F)
        setModelTRS(haut.x + 2f, haut.y + 5f, haut.z, 0f, 0f, 0f, 1f, 1f, 1f)
        Matrix.multiplyMM(tmpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(stModel, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(stMVP, 1, false, tmpMatrix, 0)
        GLES30.glUniform3f(stBaseColor, flagColor.r, flagColor.g, flagColor.b)
        GLES30.glBindVertexArray(flagVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.flagIndexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glEnable(GLES30.GL_CULL_FACE)

        // 6. Hiker (moi)
        val hScale = 1.25f
        val sH = sin(hikerYawRad)
        val cH = cos(hikerYawRad)
        // Orange jacket torso
        drawSolid(cyl8Vao, sceneData.unitCylinder8, 0xD9481F, hikerPos.x, hikerPos.y + 1.3f * hScale, hikerPos.z, 0f, hikerYawRad, 0f, 0.6f * hScale, 1.8f * hScale, 0.6f * hScale)
        // Head
        drawSolidIndexed(sphereVao, sceneData.unitSphere, 0xE8B995, hikerPos.x, hikerPos.y + 2.6f * hScale, hikerPos.z, 0f, hikerYawRad, 0f, 0.5f * hScale, 0.5f * hScale, 0.5f * hScale)
        // Headlamp glowing bulb (visible when d < 0.6)
        if (d < 0.6f) {
            GLES30.glUseProgram(spriteProgram)
            val bulbColor = Mountain3DEngine.srgbHexToLinear(0xFFF6D8)
            setModelTRS(hikerPos.x + sH * 0.5f * hScale, hikerPos.y + 2.75f * hScale, hikerPos.z + cH * 0.5f * hScale, 0f, 0f, 0f, 0.22f, 0.22f, 0.22f)
            Matrix.multiplyMM(tmpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(uniformLoc(spriteProgram, "uMVP"), 1, false, tmpMatrix, 0)
            GLES30.glUniform1f(uniformLoc(spriteProgram, "uUseTexture"), 0f)
            GLES30.glUniform1f(uniformLoc(spriteProgram, "uApplyGamma"), 1f)
            GLES30.glUniform4f(uniformLoc(spriteProgram, "uColor"), bulbColor.r, bulbColor.g, bulbColor.b, 1f)
            GLES30.glBindVertexArray(sphereVao)
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.unitSphere.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
            GLES30.glUseProgram(standardProgram)
        }

        GLES30.glBindVertexArray(0)
    }

    private fun drawTrailRibbon(progress: Float, d: Float) {
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUseProgram(trailProgram)
        GLES30.glUniformMatrix4fv(uniformLoc(trailProgram, "uMVP"), 1, false, vpMatrix, 0)
        GLES30.glUniform1f(uniformLoc(trailProgram, "uProgress"), progress)
        GLES30.glUniform3f(uniformLoc(trailProgram, "uFogColor"), bgR, bgG, bgB)
        GLES30.glUniform1f(uniformLoc(trailProgram, "uDayFactor"), d)
        GLES30.glBindVertexArray(trailVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, sceneData.trailRibbon.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawWaterPlane(bg: LinearRgb, d: Float) {
        GLES30.glUseProgram(waterProgram)
        GLES30.glUniformMatrix4fv(uniformLoc(waterProgram, "uVP"), 1, false, vpMatrix, 0)
        GLES30.glUniformMatrix4fv(uniformLoc(waterProgram, "uLightVP"), 1, false, lightVpMatrix, 0)
        GLES30.glUniform1f(uniformLoc(waterProgram, "uShadowEnabled"), if (shadowsAvailable) 1f else 0f)
        GLES30.glUniform3f(uniformLoc(waterProgram, "uCamPos"), camX, camY, camZ)
        GLES30.glUniform3f(uniformLoc(waterProgram, "uSunDir"), sunDirX, sunDirY, sunDirZ)
        GLES30.glUniform3f(uniformLoc(waterProgram, "uSunColor"), sunColR, sunColG, sunColB)
        GLES30.glUniform1f(uniformLoc(waterProgram, "uSunIntensity"), sunIntensity)
        GLES30.glUniform1f(uniformLoc(waterProgram, "uHemiIntensity"), hemiIntensity)
        GLES30.glUniform3f(uniformLoc(waterProgram, "uFogColor"), bg.r, bg.g, bg.b)
        GLES30.glUniform2f(uniformLoc(waterProgram, "uWaveOffset"), if (Mountain3DEngine.isWinter) 0f else elapsedSec * 0.01f, if (Mountain3DEngine.isWinter) 0f else elapsedSec * 0.006f)
        // Lacs gelés en hiver
        GLES30.glUniform1f(uniformLoc(waterProgram, "uFrozen"), if (Mountain3DEngine.isWinter) 1f else 0f)
        GLES30.glUniform1f(uniformLoc(waterProgram, "uDayFactor"), d)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTexId)
        GLES30.glUniform1i(uniformLoc(waterProgram, "uShadowMap"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, grainTexId)
        GLES30.glUniform1i(uniformLoc(waterProgram, "uWaveMap"), 1)

        GLES30.glBindVertexArray(waterVao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, sceneData.water.vertexCount)
        GLES30.glBindVertexArray(0)
    }

    private fun drawClouds(bg: LinearRgb, d: Float) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        GLES30.glUseProgram(spriteProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, cloudTexId)
        GLES30.glUniform1i(uniformLoc(spriteProgram, "uTexture"), 0)
        GLES30.glUniform1f(uniformLoc(spriteProgram, "uUseTexture"), 1f)
        GLES30.glUniform1f(uniformLoc(spriteProgram, "uApplyGamma"), 1f)
        val cloudCol = bg.lerp(whiteColor, 0.25f + d * 0.65f)
        GLES30.glUniform4f(uniformLoc(spriteProgram, "uColor"), cloudCol.r, cloudCol.g, cloudCol.b, 0.85f)

        val uMVP = uniformLoc(spriteProgram, "uMVP")
        val cosR = cos(cloudRotation)
        val sinR = sin(cloudRotation)

        GLES30.glBindVertexArray(quadVao)
        sceneData.clouds.forEach { c ->
            val rx = c.x * cosR + c.z * sinR
            val rz = -c.x * sinR + c.z * cosR
            buildBillboardMatrix(rx, c.y, rz, c.scaleX, c.scaleY)
            Matrix.multiplyMM(tmpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glUniformMatrix4fv(uMVP, 1, false, tmpMatrix, 0)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        }

        GLES30.glBindVertexArray(0)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun drawCampPhotoSprites(camps: List<CampRenderInfo>) {
        if (camps.isEmpty()) return
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glUseProgram(spriteProgram)
        val uMVP = uniformLoc(spriteProgram, "uMVP")
        val uTex = uniformLoc(spriteProgram, "uTexture")
        val uUseTex = uniformLoc(spriteProgram, "uUseTexture")
        val uColor = uniformLoc(spriteProgram, "uColor")

        GLES30.glBindVertexArray(quadVao)
        camps.forEachIndexed { idx, camp ->
            val uriStr = camp.photoUri ?: return@forEachIndexed
            val texId = photoTextures[uriStr]
            if (texId == null) {
                requestPhotoLoad(uriStr)
                return@forEachIndexed
            }
            val p = Mountain3DEngine.trailPointAt((camp.ratio - idx * 0.015f).coerceIn(0.1f, 0.92f))
            buildBillboardMatrix(p.x, p.y + 8f, p.z, 7f, 5.2f)
            Matrix.multiplyMM(tmpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glUniform1i(uTex, 0)
            GLES30.glUniform1f(uUseTex, 1f)
            GLES30.glUniform1f(uniformLoc(spriteProgram, "uApplyGamma"), 0f)
            GLES30.glUniform4f(uColor, 1f, 1f, 1f, 1f)
            GLES30.glUniformMatrix4fv(uMVP, 1, false, tmpMatrix, 0)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        }
        GLES30.glBindVertexArray(0)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun requestPhotoLoad(uriStr: String) {
        if (!requestedPhotos.add(uriStr)) return
        synchronized(this) {
            if (photoExecutor.isShutdown) {
                photoExecutor = Executors.newSingleThreadExecutor()
            }
        }
        try {
            photoExecutor.execute {
                val bmp = try {
                    val parsed = Uri.parse(uriStr)
                    val inputStream = when (parsed.scheme) {
                        "content", "file" -> context.contentResolver.openInputStream(parsed)
                        else -> File(uriStr).takeIf { it.exists() }?.inputStream()
                    }
                    inputStream?.use { stream ->
                        val raw = BitmapFactory.decodeStream(stream)
                        raw?.let {
                            val maxDim = 256
                            val scale = minOf(maxDim.toFloat() / it.width, maxDim.toFloat() / it.height, 1f)
                            if (scale < 1f) {
                                Bitmap.createScaledBitmap(it, (it.width * scale).toInt().coerceAtLeast(1), (it.height * scale).toInt().coerceAtLeast(1), true)
                            } else it
                        }
                    }
                } catch (_: Exception) {
                    null
                }
                if (bmp != null) {
                    pendingBitmaps[uriStr] = bmp
                }
            }
        } catch (_: Exception) {
            // Ignorer si l'exécuteur refuse la tâche
        }
    }

    private fun uploadPendingPhotoTextures() {
        val it = pendingBitmaps.entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            val bmp = entry.value
            val texIds = IntArray(1)
            GLES30.glGenTextures(1, texIds, 0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texIds[0])
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
            photoTextures[entry.key] = texIds[0]
            bmp.recycle()
            it.remove()
        }
    }

    private fun updateWavingFlag(t: Float) {
        val base = sceneData.flagBasePositions
        var i = 0
        while (i < base.size) {
            val x = base[i]
            val y = base[i + 1]
            val dist = ((x + 0.1f) / 4.2f).coerceAtLeast(0f)
            val distSq = dist * dist

            val mainWave = sin(x * 2.4f + t * 7.5f) * 0.65f
            val rippleWave = sin(x * 5.8f - t * 13.0f) * 0.22f
            val verticalWave = cos(x * 3.1f + t * 8.0f) * 0.18f * dist

            flagDynamicPos[i] = x
            flagDynamicPos[i + 1] = y + verticalWave
            flagDynamicPos[i + 2] = (mainWave + rippleWave) * distSq * (1.15f + 0.4f * sin(t * 1.7f))
            i += 3
        }
        flagDynamicBuf.position(0)
        flagDynamicBuf.put(flagDynamicPos)
        flagDynamicBuf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, flagVbo)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, flagDynamicPos.size * 4, flagDynamicBuf)
    }

    private fun drawSolid(
        vao: Int,
        mesh: MeshBuffer,
        hex: Int,
        x: Float, y: Float, z: Float,
        rxRad: Float, ryRad: Float, rzRad: Float,
        sx: Float, sy: Float, sz: Float
    ) {
        val c = Mountain3DEngine.srgbHexToLinear(hex)
        setModelTRS(x, y, z, rxRad, ryRad, rzRad, sx, sy, sz)
        Matrix.multiplyMM(tmpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(stModel, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(stMVP, 1, false, tmpMatrix, 0)
        GLES30.glUniform3f(stBaseColor, c.r, c.g, c.b)
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun drawSolidIndexed(
        vao: Int,
        mesh: MeshBuffer,
        hex: Int,
        x: Float, y: Float, z: Float,
        rxRad: Float, ryRad: Float, rzRad: Float,
        sx: Float, sy: Float, sz: Float
    ) {
        val c = Mountain3DEngine.srgbHexToLinear(hex)
        setModelTRS(x, y, z, rxRad, ryRad, rzRad, sx, sy, sz)
        Matrix.multiplyMM(tmpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(stModel, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(stMVP, 1, false, tmpMatrix, 0)
        GLES30.glUniform3f(stBaseColor, c.r, c.g, c.b)
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, mesh.indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
    }

    private fun setModelTRS(
        x: Float, y: Float, z: Float,
        rxRad: Float, ryRad: Float, rzRad: Float,
        sx: Float, sy: Float, sz: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (ryRad != 0f) Matrix.rotateM(modelMatrix, 0, ryRad * (180f / PI.toFloat()), 0f, 1f, 0f)
        if (rxRad != 0f) Matrix.rotateM(modelMatrix, 0, rxRad * (180f / PI.toFloat()), 1f, 0f, 0f)
        if (rzRad != 0f) Matrix.rotateM(modelMatrix, 0, rzRad * (180f / PI.toFloat()), 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    }

    private fun buildBillboardMatrix(x: Float, y: Float, z: Float, sx: Float, sy: Float) {
        // Use inverse camera rotation columns so quad always faces the viewer
        modelMatrix[0] = invViewMatrix[0] * sx
        modelMatrix[1] = invViewMatrix[1] * sx
        modelMatrix[2] = invViewMatrix[2] * sx
        modelMatrix[3] = 0f

        modelMatrix[4] = invViewMatrix[4] * sy
        modelMatrix[5] = invViewMatrix[5] * sy
        modelMatrix[6] = invViewMatrix[6] * sy
        modelMatrix[7] = 0f

        modelMatrix[8] = invViewMatrix[8]
        modelMatrix[9] = invViewMatrix[9]
        modelMatrix[10] = invViewMatrix[10]
        modelMatrix[11] = 0f

        modelMatrix[12] = x
        modelMatrix[13] = y
        modelMatrix[14] = z
        modelMatrix[15] = 1f
    }

    private fun uploadGeometry() {
        terrainVao = createMeshVao(sceneData.terrain, hasColor = true, hasUv = true)
        waterVao = createMeshVao(sceneData.water, hasColor = false, hasUv = true)
        treeVao = createInstancedMeshVao(sceneData.treeMesh, sceneData.treeInstances, sceneData.treeCount)
        rangeVao = createMeshVao(sceneData.range, hasColor = true, hasUv = true)
        leafVao = createInstancedMeshVao(sceneData.leafMesh, sceneData.leafInstances, sceneData.leafCount)
        rockVao = createInstancedMeshVao(sceneData.rockMesh, sceneData.rockInstances, sceneData.rockCount)
        trailVao = createTrailVao(sceneData.trailRibbon)
        skyVao = createMeshVao(sceneData.skyDome, hasColor = false, hasUv = false)
        starVao = createStarsVao(sceneData.stars, sceneData.starCount)
        sphereVao = createMeshVao(sceneData.unitSphere, hasColor = false, hasUv = false)
        cone4Vao = createMeshVao(sceneData.unitCone4, hasColor = false, hasUv = false)
        cone7Vao = createMeshVao(sceneData.unitCone7, hasColor = false, hasUv = false)
        cyl6Vao = createMeshVao(sceneData.unitCylinder6, hasColor = false, hasUv = false)
        cyl8Vao = createMeshVao(sceneData.unitCylinder8, hasColor = false, hasUv = false)
        boxVao = createMeshVao(sceneData.unitBox, hasColor = false, hasUv = false)
        quadVao = createQuadVao(sceneData.unitQuad)
        createFlagVao()
    }

    private fun createMeshVao(mesh: MeshBuffer, hasColor: Boolean, hasUv: Boolean): Int {
        val vao = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glBindVertexArray(vao[0])

        val vbo = IntArray(1)
        GLES30.glGenBuffers(1, vbo, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        mesh.vertexBuffer.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, mesh.vertexBuffer.capacity() * 4, mesh.vertexBuffer, GLES30.GL_STATIC_DRAW)

        val stride = mesh.floatsPerVertex * 4
        // loc 0: pos(3)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        // loc 1: normal(3)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        var offset = 24
        if (hasColor) {
            // loc 2: color(3)
            GLES30.glEnableVertexAttribArray(2)
            GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, offset)
            offset += 12
        }
        if (hasUv) {
            // loc 7: uv(2)
            GLES30.glEnableVertexAttribArray(7)
            GLES30.glVertexAttribPointer(7, 2, GLES30.GL_FLOAT, false, stride, offset)
        }

        mesh.indexBuffer?.let { idx ->
            val ebo = IntArray(1)
            GLES30.glGenBuffers(1, ebo, 0)
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ebo[0])
            idx.position(0)
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, idx.capacity() * 2, idx, GLES30.GL_STATIC_DRAW)
        }

        GLES30.glBindVertexArray(0)
        return vao[0]
    }

    private fun createInstancedMeshVao(mesh: MeshBuffer, instances: FloatBuffer, count: Int): Int {
        val vao = createMeshVao(mesh, hasColor = true, hasUv = false)
        GLES30.glBindVertexArray(vao)
        val ibo = IntArray(1)
        GLES30.glGenBuffers(1, ibo, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, ibo[0])
        instances.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, count * 16 * 4, instances, GLES30.GL_STATIC_DRAW)

        val stride = 64
        for (col in 0 until 4) {
            val loc = 3 + col
            GLES30.glEnableVertexAttribArray(loc)
            GLES30.glVertexAttribPointer(loc, 4, GLES30.GL_FLOAT, false, stride, col * 16)
            GLES30.glVertexAttribDivisor(loc, 1)
        }
        GLES30.glBindVertexArray(0)
        return vao
    }

    private fun createTrailVao(mesh: MeshBuffer): Int {
        val vao = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glBindVertexArray(vao[0])

        val vbo = IntArray(1)
        GLES30.glGenBuffers(1, vbo, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        mesh.vertexBuffer.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, mesh.vertexBuffer.capacity() * 4, mesh.vertexBuffer, GLES30.GL_STATIC_DRAW)

        val stride = 5 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 1, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 1, GLES30.GL_FLOAT, false, stride, 16)

        mesh.indexBuffer?.let { idx ->
            val ebo = IntArray(1)
            GLES30.glGenBuffers(1, ebo, 0)
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ebo[0])
            idx.position(0)
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, idx.capacity() * 2, idx, GLES30.GL_STATIC_DRAW)
        }
        GLES30.glBindVertexArray(0)
        return vao[0]
    }

    private fun createStarsVao(buf: FloatBuffer, count: Int): Int {
        val vao = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glBindVertexArray(vao[0])
        val vbo = IntArray(1)
        GLES30.glGenBuffers(1, vbo, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        buf.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, count * 3 * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
        GLES30.glBindVertexArray(0)
        return vao[0]
    }

    private fun createQuadVao(mesh: MeshBuffer): Int {
        val vao = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glBindVertexArray(vao[0])
        val vbo = IntArray(1)
        GLES30.glGenBuffers(1, vbo, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        mesh.vertexBuffer.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, mesh.vertexBuffer.capacity() * 4, mesh.vertexBuffer, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 20, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 20, 12)
        GLES30.glBindVertexArray(0)
        return vao[0]
    }

    private fun createFlagVao() {
        val vao = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glBindVertexArray(vao[0])
        flagVao = vao[0]

        val vbo = IntArray(1)
        GLES30.glGenBuffers(1, vbo, 0)
        flagVbo = vbo[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, flagVbo)
        flagDynamicBuf.position(0)
        flagDynamicBuf.put(sceneData.flagBasePositions)
        flagDynamicBuf.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, sceneData.flagBasePositions.size * 4, flagDynamicBuf, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
        // Constant default normal pointing +Z
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glVertexAttrib3f(1, 0f, 0f, 1f)

        val ebo = IntArray(1)
        GLES30.glGenBuffers(1, ebo, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ebo[0])
        sceneData.flagIndexBuffer.position(0)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, sceneData.flagIndexCount * 2, sceneData.flagIndexBuffer, GLES30.GL_STATIC_DRAW)
        GLES30.glBindVertexArray(0)
    }

    private fun uploadProceduralTextures() {
        grainTexId = uploadBitmap(sceneData.grainBitmap, mirroredRepeat = true)
        cloudTexId = uploadBitmap(sceneData.cloudBitmap, mirroredRepeat = false)
    }

    private fun uploadBitmap(bmp: Bitmap, mirroredRepeat: Boolean): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        val wrap = if (mirroredRepeat) GLES30.GL_MIRRORED_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        return tex[0]
    }

    private fun setupShadowMap() {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        GLES30.glGenTextures(1, texs, 0)
        shadowFbo = fbos[0]
        shadowTexId = texs[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTexId)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24,
            shadowSize, shadowSize, 0,
            GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, shadowTexId, 0)
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)
        val status = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER)
        shadowsAvailable = (status == GLES30.GL_FRAMEBUFFER_COMPLETE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun compilePrograms() {
        shadowProgram = buildProgram(SHADOW_VS, SHADOW_FS)
        standardProgram = buildProgram(STANDARD_VS, STANDARD_FS)
        waterProgram = buildProgram(WATER_VS, WATER_FS)
        skyProgram = buildProgram(SKY_VS, SKY_FS)
        starProgram = buildProgram(STAR_VS, STAR_FS)
        spriteProgram = buildProgram(SPRITE_VS, SPRITE_FS)
        trailProgram = buildProgram(TRAIL_VS, TRAIL_FS)
    }

    private fun cacheStandardUniforms() {
        val p = standardProgram
        stMVP = uniformLoc(p, "uMVP")
        stModel = uniformLoc(p, "uModel")
        stLightVP = uniformLoc(p, "uLightVP")
        stUseInstancing = uniformLoc(p, "uUseInstancing")
        stUseVertexColor = uniformLoc(p, "uUseVertexColor")
        stBaseColor = uniformLoc(p, "uBaseColor")
        stEmissive = uniformLoc(p, "uEmissive")
        stRoughness = uniformLoc(p, "uRoughness")
        stUseBump = uniformLoc(p, "uUseBump")
        stBumpScale = uniformLoc(p, "uBumpScale")
        stBumpRepeat = uniformLoc(p, "uBumpRepeat")
        stShadowEnabled = uniformLoc(p, "uShadowEnabled")
        stShadowMap = uniformLoc(p, "uShadowMap")
        stGrainMap = uniformLoc(p, "uGrainMap")
        stFogColor = uniformLoc(p, "uFogColor")
        stFogNear = uniformLoc(p, "uFogNear")
        stFogFar = uniformLoc(p, "uFogFar")
        stCamPos = uniformLoc(p, "uCamPos")
        stHemiIntensity = uniformLoc(p, "uHemiIntensity")
        stSunDir = uniformLoc(p, "uSunDir")
        stSunColor = uniformLoc(p, "uSunColor")
        stSunIntensity = uniformLoc(p, "uSunIntensity")
        stFirePos = uniformLoc(p, "uFirePos")
        stFireIntensity = uniformLoc(p, "uFireIntensity")
        stSpotPos = uniformLoc(p, "uSpotPos")
        stSpotDir = uniformLoc(p, "uSpotDir")
        stSpotIntensity = uniformLoc(p, "uSpotIntensity")
        stHaloPos = uniformLoc(p, "uHaloPos")
        stHaloIntensity = uniformLoc(p, "uHaloIntensity")
    }

    private fun buildProgram(vs: String, fs: String): Int {
        val v = compileShader(GLES30.GL_VERTEX_SHADER, vs)
        val f = compileShader(GLES30.GL_FRAGMENT_SHADER, fs)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, v)
        GLES30.glAttachShader(prog, f)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(v)
        GLES30.glDeleteShader(f)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        return s
    }

    fun release() {
        photoExecutor.shutdownNow()
    }

    companion object {
        private const val SHADOW_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 3) in mat4 aInstModel;
            uniform mat4 uLightVP;
            uniform mat4 uModel;
            uniform float uUseInstancing;
            void main() {
                mat4 m = uUseInstancing > 0.5 ? aInstModel : uModel;
                gl_Position = uLightVP * m * vec4(aPos, 1.0);
            }
        """

        private const val SHADOW_FS = """#version 300 es
            precision mediump float;
            void main() {}
        """

        private const val STANDARD_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec3 aColor;
            layout(location = 3) in mat4 aInstModel;
            layout(location = 7) in vec2 aUv;

            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform mat4 uLightVP;
            uniform float uUseInstancing;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec3 vColor;
            out vec2 vUv;
            out vec4 vLightPos;

            void main() {
                vec4 worldPos;
                vec3 worldN;
                if (uUseInstancing > 0.5) {
                    worldPos = aInstModel * vec4(aPos, 1.0);
                    worldN = mat3(aInstModel) * aNormal;
                    gl_Position = uMVP * worldPos;
                } else {
                    worldPos = uModel * vec4(aPos, 1.0);
                    worldN = mat3(uModel) * aNormal;
                    gl_Position = uMVP * vec4(aPos, 1.0);
                }
                vWorldPos = worldPos.xyz;
                vNormal = normalize(worldN);
                vColor = aColor;
                vUv = aUv;
                vLightPos = uLightVP * worldPos;
            }
        """

        private const val STANDARD_FS = """#version 300 es
            precision highp float;

            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec3 vColor;
            in vec2 vUv;
            in vec4 vLightPos;

            uniform float uUseVertexColor;
            uniform vec3 uBaseColor;
            uniform vec3 uEmissive;
            uniform float uRoughness;
            uniform float uUseBump;
            uniform float uBumpScale;
            uniform float uBumpRepeat;

            uniform float uShadowEnabled;
            uniform sampler2D uShadowMap;
            uniform sampler2D uGrainMap;

            uniform vec3 uFogColor;
            uniform float uFogNear;
            uniform float uFogFar;
            uniform vec3 uCamPos;

            uniform float uHemiIntensity;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uSunIntensity;

            uniform vec3 uFirePos;
            uniform float uFireIntensity;

            uniform vec3 uSpotPos;
            uniform vec3 uSpotDir;
            uniform float uSpotIntensity;

            uniform vec3 uHaloPos;
            uniform vec3 uBlobPos;
            uniform float uHaloIntensity;

            out vec4 fragColor;

            float calcShadow(vec4 lightPos, vec3 n, vec3 l) {
                if (uShadowEnabled < 0.5) return 1.0;
                vec3 proj = lightPos.xyz / lightPos.w;
                proj = proj * 0.5 + 0.5;
                if (proj.z > 1.0 || proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0) return 1.0;
                float bias = max(0.0025 * (1.0 - dot(n, l)), 0.0012);
                vec2 texel = vec2(1.0 / 1024.0);
                float lit = 0.0;
                for (int x = -1; x <= 1; x++) {
                    for (int y = -1; y <= 1; y++) {
                        float d = texture(uShadowMap, proj.xy + vec2(x, y) * texel).r;
                        lit += (proj.z - bias <= d) ? 1.0 : 0.0;
                    }
                }
                return lit / 9.0;
            }

            vec3 perturbNormal(vec3 p, vec3 n, vec2 uv) {
                float h = texture(uGrainMap, uv * uBumpRepeat).r;
                vec3 dpdx = dFdx(p);
                vec3 dpdy = dFdy(p);
                float dhdx = dFdx(h) * uBumpScale * 1.4;
                float dhdy = dFdy(h) * uBumpScale * 1.4;
                vec3 r1 = cross(dpdy, n);
                vec3 r2 = cross(n, dpdx);
                float det = dot(dpdx, r1);
                if (abs(det) < 1e-6) return n;
                vec3 surfGrad = sign(det) * (dhdx * r1 + dhdy * r2);
                return normalize(abs(det) * n - surfGrad);
            }

            vec3 acesToneMap(vec3 x) {
                x *= 1.15;
                return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
            }

            void main() {
                vec3 n = normalize(vNormal);
                if (uUseBump > 0.5) {
                    n = perturbNormal(vWorldPos, n, vUv);
                }

                vec3 albedo = uUseVertexColor > 0.5 ? vColor : uBaseColor;
                vec3 viewDir = normalize(uCamPos - vWorldPos);

                // Hemisphere ambient light (sky #bfdcff, ground #3a3326)
                vec3 skyCol = vec3(0.52, 0.72, 1.0);
                vec3 gndCol = vec3(0.04, 0.033, 0.02);
                vec3 hemi = mix(gndCol, skyCol, n.y * 0.5 + 0.5) * uHemiIntensity;
                vec3 color = albedo * hemi;

                // Directional sun/moon with PCF soft shadow
                float ndl = max(dot(n, uSunDir), 0.0);
                float shadow = calcShadow(vLightPos, n, uSunDir);
                vec3 halfVec = normalize(uSunDir + viewDir);
                float shininess = mix(4.0, 64.0, 1.0 - uRoughness);
                float spec = pow(max(dot(n, halfVec), 0.0), shininess) * (1.0 - uRoughness) * 0.25;
                color += (albedo * ndl + vec3(spec)) * uSunColor * uSunIntensity * shadow;

                // Campfire point light
                if (uFireIntensity > 0.01) {
                    vec3 fd = uFirePos - vWorldPos;
                    float dist = length(fd);
                    if (dist < 30.0) {
                        float att = 1.0 - dist / 30.0;
                        att *= att;
                        float fndl = max(dot(n, fd / max(dist, 0.001)), 0.0);
                        color += albedo * vec3(1.0, 0.25, 0.03) * (fndl * 0.9 + 0.1) * uFireIntensity * att * 1.54;
                    }
                }

                // Hiker headlamp SpotLight
                if (uSpotIntensity > 0.01) {
                    vec3 ld = uSpotPos - vWorldPos;
                    float dist = length(ld);
                    if (dist < 45.0) {
                        vec3 lDir = ld / max(dist, 0.001);
                        float theta = dot(-lDir, uSpotDir);
                        float outerCos = cos(0.55);
                        float innerCos = cos(0.55 * 0.5);
                        float cone = smoothstep(outerCos, innerCos, theta);
                        if (cone > 0.0) {
                            float att = 1.0 - dist / 45.0;
                            att *= att;
                            float sndl = max(dot(n, lDir), 0.0);
                            color += albedo * vec3(1.0, 0.89, 0.61) * (sndl * 0.85 + 0.15) * uSpotIntensity * att * cone * 1.1;
                        }
                    }
                }

                // Hiker halo PointLight
                if (uHaloIntensity > 0.01) {
                    vec3 hd = uHaloPos - vWorldPos;
                    float dist = length(hd);
                    if (dist < 9.0) {
                        float att = 1.0 - dist / 9.0;
                        att *= att;
                        color += albedo * vec3(1.0, 0.89, 0.61) * uHaloIntensity * att * 0.6;
                    }
                }

                color += uEmissive;

                // Ombre douce sous le randonneur
                float blob = 1.0 - smoothstep(0.3, 2.4, length(vWorldPos.xz - uBlobPos.xz));
                blob *= 1.0 - smoothstep(0.1, 1.0, abs(vWorldPos.y - uBlobPos.y));
                color *= 1.0 - 0.45 * blob;

                // Brume dans les vallées, loin de la montagne
                float mist = (1.0 - smoothstep(0.0, 11.0, vWorldPos.y))
                    * smoothstep(45.0, 90.0, length(vWorldPos.xz));
                color = mix(color, uFogColor, 0.65 * mist);

                // Distance linear fog
                float camDist = length(uCamPos - vWorldPos);
                float fogT = clamp((camDist - uFogNear) / (uFogFar - uFogNear), 0.0, 1.0);
                color = mix(color, uFogColor, fogT);

                color = acesToneMap(color);
                color = pow(clamp(color, 0.0, 1.0), vec3(1.0 / 2.2));
                fragColor = vec4(color, 1.0);
            }
        """

        private const val WATER_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 7) in vec2 aUv;
            uniform mat4 uVP;
            uniform mat4 uLightVP;
            out vec3 vWorldPos;
            out vec2 vUv;
            out vec4 vLightPos;
            void main() {
                vWorldPos = aPos;
                vUv = aUv;
                vLightPos = uLightVP * vec4(aPos, 1.0);
                gl_Position = uVP * vec4(aPos, 1.0);
            }
        """

        private const val WATER_FS = """#version 300 es
            precision highp float;
            in vec3 vWorldPos;
            in vec2 vUv;
            in vec4 vLightPos;

            uniform float uShadowEnabled;
            uniform sampler2D uShadowMap;
            uniform sampler2D uWaveMap;
            uniform vec3 uCamPos;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform float uSunIntensity;
            uniform float uHemiIntensity;
            uniform vec3 uFogColor;
            uniform vec2 uWaveOffset;
            uniform float uDayFactor;
            uniform float uFrozen;

            out vec4 fragColor;

            vec3 acesToneMap(vec3 x) {
                x *= 1.15;
                return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
            }

            void main() {
                vec2 uv1 = vUv * 14.0 + uWaveOffset;
                vec2 uv2 = vUv * 9.0 - uWaveOffset * 0.7;
                float hL = texture(uWaveMap, uv1 - vec2(0.015, 0.0)).r + texture(uWaveMap, uv2 - vec2(0.015, 0.0)).r * 0.5;
                float hR = texture(uWaveMap, uv1 + vec2(0.015, 0.0)).r + texture(uWaveMap, uv2 + vec2(0.015, 0.0)).r * 0.5;
                float hD = texture(uWaveMap, uv1 - vec2(0.0, 0.015)).r + texture(uWaveMap, uv2 - vec2(0.0, 0.015)).r * 0.5;
                float hU = texture(uWaveMap, uv1 + vec2(0.0, 0.015)).r + texture(uWaveMap, uv2 + vec2(0.0, 0.015)).r * 0.5;
                vec3 n = normalize(vec3((hL - hR) * 0.45, 1.0, (hD - hU) * 0.45));

                n = normalize(mix(n, vec3(0.0, 1.0, 0.0), uFrozen * 0.85));
                vec3 viewDir = normalize(uCamPos - vWorldPos);
                float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.0);

                // Base lake color #2d6680 in linear space
                vec3 lakeCol = mix(vec3(0.026, 0.133, 0.216), vec3(0.42, 0.62, 0.72), uFrozen);
                vec3 lit = lakeCol * (0.25 + uHemiIntensity * 0.9);

                float shadow = 1.0;
                if (uShadowEnabled > 0.5) {
                    vec3 proj = vLightPos.xyz / vLightPos.w * 0.5 + 0.5;
                    if (proj.z <= 1.0 && proj.x >= 0.0 && proj.x <= 1.0 && proj.y >= 0.0 && proj.y <= 1.0) {
                        shadow = (proj.z - 0.002 <= texture(uShadowMap, proj.xy).r) ? 1.0 : 0.45;
                    }
                }

                float ndl = max(dot(n, uSunDir), 0.0);
                vec3 halfVec = normalize(uSunDir + viewDir);
                float spec = pow(max(dot(n, halfVec), 0.0), 80.0) * 1.4;
                vec3 color = lit + (lakeCol * ndl + uSunColor * spec) * uSunIntensity * shadow;
                color = mix(color, uFogColor * (0.65 + uDayFactor * 0.35), clamp(fresnel * 0.68, 0.0, 0.72));

                float camDist = length(uCamPos - vWorldPos);
                float fogT = clamp((camDist - 170.0) / (600.0 - 170.0), 0.0, 1.0);
                color = mix(color, uFogColor, fogT);

                color = acesToneMap(color);
                color = pow(clamp(color, 0.0, 1.0), vec3(1.0 / 2.2));
                fragColor = vec4(color, 1.0);
            }
        """

        private const val SKY_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            uniform mat4 uMVP;
            out float vY;
            void main() {
                vY = normalize(aPos).y;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val SKY_FS = """#version 300 es
            precision mediump float;
            in float vY;
            uniform vec3 uHaut;
            uniform vec3 uBas;
            out vec4 fragColor;
            void main() {
                vec3 c = mix(uBas, uHaut, pow(max(vY, 0.0), 0.6));
                c = clamp((c * 1.15 * (2.51 * c * 1.15 + 0.03)) / (c * 1.15 * (2.43 * c * 1.15 + 0.59) + 0.14), 0.0, 1.0);
                fragColor = vec4(pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2)), 1.0);
            }
        """

        private const val STAR_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            uniform mat4 uMVP;
            uniform float uPointSize;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
                gl_PointSize = uPointSize;
            }
        """

        private const val STAR_FS = """#version 300 es
            precision mediump float;
            uniform float uOpacity;
            out vec4 fragColor;
            void main() {
                vec2 p = gl_PointCoord - vec2(0.5);
                if (dot(p, p) > 0.25) discard;
                fragColor = vec4(1.0, 1.0, 1.0, uOpacity);
            }
        """

        private const val SPRITE_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec2 aUv;
            uniform mat4 uMVP;
            out vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val SPRITE_FS = """#version 300 es
            precision mediump float;
            in vec2 vUv;
            uniform sampler2D uTexture;
            uniform float uUseTexture;
            uniform float uApplyGamma;
            uniform vec4 uColor;
            out vec4 fragColor;
            void main() {
                vec4 c = uColor;
                if (uUseTexture > 0.5) {
                    vec4 t = texture(uTexture, vUv);
                    c = vec4(c.rgb * t.rgb, c.a * t.a);
                }
                if (c.a < 0.01) discard;
                vec3 rgb = uApplyGamma > 0.5 ? pow(clamp(c.rgb, 0.0, 1.0), vec3(1.0 / 2.2)) : c.rgb;
                fragColor = vec4(rgb, c.a);
            }
        """

        private const val TRAIL_VS = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in float aT;
            layout(location = 2) in float aSide;
            uniform mat4 uMVP;
            out float vT;
            out float vSide;
            void main() {
                vT = aT;
                vSide = aSide;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val TRAIL_FS = """#version 300 es
            precision mediump float;
            in float vT;
            in float vSide;
            uniform float uProgress;
            uniform float uDayFactor;
            out vec4 fragColor;
            void main() {
                float edge = 1.0 - abs(vSide);
                float alpha = smoothstep(0.0, 0.35, edge);
                // Warm golden trail #ffe2a8 for unclimbed, brighter glow for climbed
                vec3 unclimbed = vec3(1.0, 0.886, 0.659);
                vec3 climbed = mix(vec3(0.36, 0.95, 0.72), vec3(1.0, 0.92, 0.65), uDayFactor * 0.5);
                bool isDone = vT <= uProgress;
                vec3 c = isDone ? climbed : unclimbed;
                float a = isDone ? alpha * 0.95 : alpha * 0.55;
                fragColor = vec4(c, a);
            }
        """
    }
}

