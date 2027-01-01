package com.oddrelay.altitude.ui.mountain

import com.oddrelay.altitude.ui.DayNightCycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Context
import android.Manifest
import androidx.activity.compose.BackHandler

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oddrelay.altitude.data.VerifiedQuote
import com.oddrelay.altitude.data.model.ProjectWithSteps
import com.oddrelay.altitude.ui.AtmosphereState
import com.oddrelay.altitude.ui.TimeMode
import com.oddrelay.altitude.ui.theme.AuroraPrimary
import com.oddrelay.altitude.ui.theme.CampGold
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class Star(val x: Float, val y: Float, val radius: Float, val phase: Float)

private val StarField: List<Star> = List(90) { i ->
    val fi = i.toFloat()
    Star(
        x = Mountain3DEngine.hsF(fi, 7f),
        y = Mountain3DEngine.hsF(fi, 8f) * 0.56f,
        radius = 0.8f + Mountain3DEngine.hsF(fi, 9f) * 1.6f,
        phase = Mountain3DEngine.hsF(fi, 10f) * PI.toFloat() * 2f
    )
}

// Fonds assez opaques pour rester lisibles sur la neige
private val HudBackground = Color(0xFF071022).copy(alpha = 0.88f)
private val HudActiveBackground = AuroraPrimary.copy(alpha = 0.22f).compositeOver(HudBackground)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MountainScene(
    projects: List<ProjectWithSteps>,
    overallProgress: Float,
    altitudeMeters: Int,
    atmosphere: AtmosphereState,
    timeMode: TimeMode,
    quote: VerifiedQuote,
    showQuotes: Boolean,
    applyTopStatusInset: Boolean,
    onTimeModeChange: (TimeMode) -> Unit,
    onNextQuote: () -> Unit,
    onToggleQuotes: () -> Unit,
    zoom: Float = 1.0f,
    isExpanded: Boolean = false,
    isUiHidden: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    onToggleHideUi: (() -> Unit)? = null,
    altimeter: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isPreview = LocalInspectionMode.current

    // Météo et soleil réels, à la position de l'appareil
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var liveWeather by remember { mutableStateOf<Weather?>(null) }
    var locationGranted by remember { mutableStateOf(hasLocationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> locationGranted = granted }

    // La permission n'est demandée qu'une fois
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("altitude_prefs", Context.MODE_PRIVATE)
        if (!isPreview && !locationGranted && !prefs.getBoolean("location_asked", false)) {
            prefs.edit().putBoolean("location_asked", true).apply()
            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    // Relu à chaque retour dans l'app, puis aux 15 minutes ; arrêté en arrière-plan
    LaunchedEffect(lifecycleOwner, locationGranted) {
        if (isPreview) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                locationGranted = hasLocationPermission(context)
                val (latitude, longitude) = currentCoordinates(context) ?: DEFAULT_COORDINATES
                val conditions = fetchConditions(latitude, longitude)
                if (conditions != null) {
                    liveWeather = conditions.weather
                    conditions.sun?.let { DayNightCycle.sunTimes = it }
                }
                // En cas d'échec, on garde les dernières valeurs et on réessaie bientôt
                delay(if (conditions != null) 15 * 60_000L else 90_000L)
            }
        }
    }
    // Menu caché (appui long sur le bouton jour/nuit) pour tester le ciel
    var forcedWeather by remember { mutableStateOf<Weather?>(null) }
    var weatherMenuExpanded by remember { mutableStateOf(false) }
    var meteorToken by remember { mutableStateOf(0) }
    var gooseToken by remember { mutableStateOf(0) }
    val weather = forcedWeather ?: liveWeather ?: defaultWeather(atmosphere.hour)
    var timeMenuExpanded by remember { mutableStateOf(false) }
    var zenMenuExpanded by remember { mutableStateOf(false) }
    var zenAmbienceMode by remember { mutableStateOf(ZenAmbienceMode.OFF) }
    val zenAudioEngine = remember { if (isPreview) null else ZenAmbientAudioEngine() }

    LaunchedEffect(zenAmbienceMode) {
        zenAudioEngine?.setMode(zenAmbienceMode)
    }

    DisposableEffect(Unit) {
        onDispose {
            zenAudioEngine?.stop()
        }
    }

    val completedProjects by remember(projects) {
        derivedStateOf {
            projects.mapIndexedNotNull { idx, item ->
                if (item.isComplete) {
                    val frac = if (projects.size <= 1) 0.5f
                    else (0.14f + 0.78f * (idx.toFloat() / (projects.size - 1).toFloat())).coerceIn(0.10f, 0.92f)
                    item to frac
                } else null
            }
        }
    }

    val renderState by remember(overallProgress, atmosphere.hour, completedProjects, weather, meteorToken, gooseToken, zoom) {
        derivedStateOf {
            MountainRenderState(
                progress = overallProgress.coerceIn(0f, 1f),
                weather = weather,
                meteorToken = meteorToken,
                gooseToken = gooseToken,
                hour = atmosphere.hour,
                zoom = zoom,
                camps = completedProjects.map { (item, frac) ->
                    CampRenderInfo(
                        projectId = item.project.id,
                        ratio = frac,
                        colorHex = item.project.colorHex,
                        photoUri = item.project.photoUri
                    )
                }
            )
        }
    }

    // En plein écran, l'écran ne se met pas en veille
    val view = LocalView.current
    DisposableEffect(isExpanded) {
        view.keepScreenOn = isExpanded
        onDispose { view.keepScreenOn = false }
    }

    if (isExpanded && onToggleExpand != null) {
        BackHandler {
            onToggleExpand()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(0.dp))
            .background(Color(0xFF07101F))
    ) {
        if (isPreview) {
            // Faithful software-rendered preview matching monde()'s H(x,z) & biome palette
            PreviewMountainFallback(
                atmosphere = atmosphere,
                overallProgress = overallProgress,
                completedCamps = completedProjects,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Real-time OpenGL ES 3.0 3D mountain with pinch-to-zoom & drag orbit
            MountainGLView(
                renderState = renderState,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Ultra-soft, minimal Alpine Mist Veil for a seamless 3D to UI transition
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF07101F).copy(alpha = 0.10f),
                            Color(0xFF07101F).copy(alpha = 0.45f)
                        )
                    )
                )
        )

        // Top HUD Overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .then(if (applyTopStatusInset) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            // Right HUD Controls: Day/Night selector, Quote toggle, Camera Reset
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUiHidden) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = HudBackground,
                            modifier = Modifier
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { timeMenuExpanded = true },
                                    onLongClick = { weatherMenuExpanded = true }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = when (timeMode) {
                                        TimeMode.AUTO -> Icons.Rounded.Schedule
                                        TimeMode.DAWN -> Icons.Rounded.WbTwilight
                                        TimeMode.DAY -> Icons.Rounded.WbSunny
                                        TimeMode.DUSK -> Icons.Rounded.WbTwilight
                                        TimeMode.NIGHT -> Icons.Rounded.NightsStay
                                    },
                                    contentDescription = "Cycle jour/nuit",
                                    tint = if (atmosphere.isNight) AuroraPrimary else CampGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = timeMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = weatherMenuExpanded,
                            onDismissRequest = { weatherMenuExpanded = false }
                        ) {
                            listOf(
                                null to "Météo auto",
                                Weather.CLEAR to "Ciel clair",
                                Weather.SNOW to "Neige",
                                Weather.RAIN to "Pluie",
                                Weather.FOG to "Brouillard"
                            ).forEach { (value, label) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            fontWeight = if (value == forcedWeather) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        forcedWeather = value
                                        weatherMenuExpanded = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Voir les oies") },
                                onClick = {
                                    gooseToken++
                                    weatherMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Lancer des météores") },
                                onClick = {
                                    meteorToken++
                                    weatherMenuExpanded = false
                                }
                            )
                        }

                        DropdownMenu(
                            expanded = timeMenuExpanded,
                            onDismissRequest = { timeMenuExpanded = false }
                        ) {
                            TimeMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (mode == TimeMode.AUTO) "Auto (${atmosphere.phaseLabel})" else mode.label,
                                            fontWeight = if (mode == timeMode) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onTimeModeChange(mode)
                                        timeMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Quote visibility toggle
                    Surface(
                        shape = CircleShape,
                        color = if (showQuotes) HudActiveBackground else HudBackground,
                        modifier = Modifier
                            .size(34.dp)
                            .border(
                                1.dp,
                                if (showQuotes) AuroraPrimary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                                CircleShape
                            )
                            .clickable { onToggleQuotes() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FormatQuote,
                                contentDescription = "Afficher ou masquer les citations",
                                tint = if (showQuotes) AuroraPrimary else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Zen Ascension ambient sound selector
                    Box {
                        val audioActive = zenAmbienceMode != ZenAmbienceMode.OFF
                        Surface(
                            shape = CircleShape,
                            color = if (audioActive) HudActiveBackground else HudBackground,
                            modifier = Modifier
                                .size(34.dp)
                                .border(
                                    1.dp,
                                    if (audioActive) AuroraPrimary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                                    CircleShape
                                )
                                .clickable { zenMenuExpanded = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (audioActive) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = "Ambiance sonore Ascension zen",
                                    tint = if (audioActive) AuroraPrimary else Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = zenMenuExpanded,
                            onDismissRequest = { zenMenuExpanded = false }
                        ) {
                            ZenAmbienceMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.label,
                                            fontWeight = if (mode == zenAmbienceMode) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        zenAmbienceMode = mode
                                        zenMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Hide UI / Zen Mode button (Always visible)
                if (onToggleHideUi != null) {
                    Surface(
                        shape = CircleShape,
                        color = HudBackground,
                        modifier = Modifier
                            .size(34.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable { onToggleHideUi() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isUiHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (isUiHidden) "Afficher l'interface" else "Cacher l'interface",
                                tint = if (isUiHidden) AuroraPrimary else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Expand / collapse mountain
                if (!isUiHidden && onToggleExpand != null) {
                    Surface(
                        shape = CircleShape,
                        color = if (isExpanded) HudActiveBackground else HudBackground,
                        modifier = Modifier
                            .size(34.dp)
                            .border(
                                1.dp,
                                if (isExpanded) AuroraPrimary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                                CircleShape
                            )
                            .clickable { onToggleExpand() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                contentDescription = if (isExpanded) "Réduire la montagne" else "Plein écran montagne",
                                tint = if (isExpanded) AuroraPrimary else Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .then(if (applyTopStatusInset) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
                .padding(start = 12.dp, top = 10.dp)
        ) {
            altimeter()
        }

        // Rotating verified quote placed cleanly at the bottom (tap to switch quote)
        AnimatedVisibility(
            visible = showQuotes,
            enter = fadeIn(tween(500)),
            exit = fadeOut(tween(350)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(if (isExpanded) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            AnimatedContent(
                targetState = quote,
                transitionSpec = {
                    (fadeIn(tween(450)) + slideInVertically { it / 6 })
                        .togetherWith(fadeOut(tween(300)) + slideOutVertically { -it / 6 })
                },
                label = "quoteTransition"
            ) { current ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF050C1B).copy(alpha = 0.62f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onNextQuote() }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "« ${current.text} »",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 17.sp
                            ),
                            color = Color.White.copy(alpha = 0.95f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "— ${current.author}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraPrimary,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

private fun formatAltitude(meters: Int): String {
    val s = meters.toString()
    return if (s.length > 3) "${s.dropLast(3)} ${s.takeLast(3)}" else s
}

@Composable
private fun PreviewMountainFallback(
    atmosphere: AtmosphereState,
    overallProgress: Float,
    completedCamps: List<Pair<ProjectWithSteps, Float>>,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = overallProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "previewProgress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "previewAnim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(10_000, easing = LinearEasing), RepeatMode.Restart),
        label = "previewPhase"
    )

    Canvas(modifier = modifier) {
        drawPreviewScene(atmosphere, animatedProgress, phase, completedCamps)
    }
}

private fun DrawScope.drawPreviewScene(
    atmosphere: AtmosphereState,
    progress: Float,
    phase: Float,
    completedCamps: List<Pair<ProjectWithSteps, Float>>
) {
    val w = size.width
    val h = size.height

    val hour = atmosphere.hour
    val sunArc = if (hour in 5.5f..19.5f) ((hour - 5.5f) / 14f) * PI.toFloat()
    else PI.toFloat() + (((if (hour > 19.5f) hour - 19.5f else hour + 4.5f) / 10f) * PI.toFloat())
    val s = sin(sunArc)
    val d = Mountain3DEngine.smoothstep(s, -0.15f, 0.35f)
    val roseAmt = (1f - abs(s) * 3f).coerceAtLeast(0f) * 0.7f

    val bgColor = lerp(
        lerp(Color(0xFF07101F), Color(0xFF8FC0E0), d),
        Color(0xFFE58A62),
        roseAmt
    )
    val skyTop = Color(bgColor.red * 0.55f, bgColor.green * 0.55f, bgColor.blue * 0.55f)
    drawRect(Brush.verticalGradient(listOf(skyTop, bgColor)))

    // Stars
    if (d < 0.9f) {
        val starA = 1f - d
        StarField.forEach { star ->
            drawCircle(
                Color.White.copy(alpha = starA * 0.85f),
                radius = star.radius,
                center = Offset(star.x * w, star.y * h)
            )
        }
    }

    // Lake plane
    drawRect(
        color = lerp(Color(0xFF132D3F), Color(0xFF2D6680), d),
        topLeft = Offset(0f, h * 0.62f),
        size = androidx.compose.ui.geometry.Size(w, h * 0.38f)
    )

    val yawDeg = 51.57f
    val pitchDeg = 16f
    val zoom = 1.0f
    val sunDir = if (s < 0f) Vec3(-cos(sunArc), -s, -0.35f).normalized() else Vec3(cos(sunArc), s, -0.35f).normalized()

    // Terrain triangles sorted back to front
    val sorted = Mountain3DEngine.triangles
        .map { it to Mountain3DEngine.project(it.center, yawDeg, pitchDeg, zoom, w, h).depth }
        .sortedByDescending { it.second }

    val path = Path()
    sorted.forEach { (tri, depth) ->
        val pa = Mountain3DEngine.project(tri.a, yawDeg, pitchDeg, zoom, w, h)
        val pb = Mountain3DEngine.project(tri.b, yawDeg, pitchDeg, zoom, w, h)
        val pc = Mountain3DEngine.project(tri.c, yawDeg, pitchDeg, zoom, w, h)

        val ndl = tri.normal.dot(sunDir).coerceIn(0f, 1f)
        val light = (0.28f + d * 0.40f) + ndl * (0.35f + d * 0.65f)
        val r = Mountain3DEngine.linearToSrgbByte(tri.color.r * light)
        val g = Mountain3DEngine.linearToSrgbByte(tri.color.g * light)
        val b = Mountain3DEngine.linearToSrgbByte(tri.color.b * light)
        val fogT = ((depth - 120f) / 210f).coerceIn(0f, 0.85f)
        val face = lerp(Color(r, g, b), bgColor, fogT)

        path.reset()
        path.moveTo(pa.x, pa.y)
        path.lineTo(pb.x, pb.y)
        path.lineTo(pc.x, pc.y)
        path.close()
        drawPath(path, face)
    }

    // Preview pine trees
    Mountain3DEngine.trees.forEach { tree ->
        val pBase = Mountain3DEngine.project(tree.base, yawDeg, pitchDeg, zoom, w, h)
        val pTop = Mountain3DEngine.project(tree.base + Vec3(0f, 4.1f * tree.scale, 0f), yawDeg, pitchDeg, zoom, w, h)
        val halfW = (1.15f * tree.scale * pBase.scale).coerceAtLeast(1.8f)
        val treePath = Path().apply {
            moveTo(pTop.x, pTop.y)
            lineTo(pBase.x - halfW, pBase.y)
            lineTo(pBase.x + halfW, pBase.y)
            close()
        }
        drawPath(treePath, lerp(Color(0xFF102016), Color(0xFF224029), 0.35f + d * 0.65f))
    }

    // Spiral trail
    val trailPath = Path()
    val donePath = Path()
    val pts = Mountain3DEngine.trailPoints
    val split = (progress * (pts.size - 1)).toInt().coerceIn(0, pts.size - 1)
    pts.forEachIndexed { idx, pt ->
        val p = Mountain3DEngine.project(pt, yawDeg, pitchDeg, zoom, w, h)
        if (idx == 0) {
            trailPath.moveTo(p.x, p.y)
            donePath.moveTo(p.x, p.y)
        } else {
            trailPath.lineTo(p.x, p.y)
            if (idx <= split) donePath.lineTo(p.x, p.y)
        }
    }
    drawPath(trailPath, Color(0xFFFFE2A8).copy(alpha = 0.55f), style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(donePath, AuroraPrimary, style = Stroke(3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Summit pole & flag
    val sBase = Mountain3DEngine.project(Mountain3DEngine.summitPoint, yawDeg, pitchDeg, zoom, w, h)
    val sTop = Mountain3DEngine.project(Mountain3DEngine.summitPoint + Vec3(0f, 6.2f, 0f), yawDeg, pitchDeg, zoom, w, h)
    drawLine(Color(0xFFDDDDDD), Offset(sBase.x, sBase.y), Offset(sTop.x, sTop.y), strokeWidth = 2.6f)
    val flutter1 = sin(phase * 6f) * 4.5f
    val flutter2 = cos(phase * 12f) * 2.2f
    val flutter = flutter1 + flutter2
    val flag = Path().apply {
        moveTo(sTop.x, sTop.y)
        lineTo(sTop.x + 20f, sTop.y + 3f + flutter)
        lineTo(sTop.x + 10f, sTop.y + 8f - flutter * 0.4f)
        lineTo(sTop.x, sTop.y + 12f)
        close()
    }
    drawPath(flag, Color(0xFFD9481F))

    // Completed camps
    completedCamps.forEachIndexed { idx, (item, frac) ->
        val cp = Mountain3DEngine.trailPointAt((frac - idx * 0.015f).coerceIn(0.1f, 0.92f))
        val pc = Mountain3DEngine.project(cp, yawDeg, pitchDeg, zoom, w, h)
        val tent = Path().apply {
            moveTo(pc.x, pc.y - 12f)
            lineTo(pc.x - 8f, pc.y)
            lineTo(pc.x + 8f, pc.y)
            close()
        }
        drawPath(tent, Color(item.project.colorHex))
    }

    // Hiker
    val hiker = Mountain3DEngine.trailPointAt(progress)
    val ph = Mountain3DEngine.project(hiker, yawDeg, pitchDeg, zoom, w, h)
    if (d < 0.6f) {
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFF1CC).copy(alpha = 0.30f * (1f - d)), Color.Transparent), Offset(ph.x, ph.y - 8f), 20f),
            radius = 20f,
            center = Offset(ph.x, ph.y - 8f)
        )
    }
    drawCircle(Color(0xFFD9481F), radius = 6f, center = Offset(ph.x, ph.y - 6f))
    drawCircle(Color(0xFFE8B995), radius = 4f, center = Offset(ph.x, ph.y - 13f))
}