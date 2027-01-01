package com.oddrelay.altitude.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class TimeMode(val label: String, val fixedHour: Float?) {
    AUTO("Auto", null),
    DAWN("Aube", 6.2f),
    DAY("Jour", 13.0f),
    DUSK("Crépuscule", 19.2f),
    NIGHT("Nuit", 23.0f)
}

data class AtmosphereState(
    val hour: Float,
    val phaseLabel: String,
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val sunColor: Color,
    val sunAlpha: Float,
    val sunX: Float, // 0..1
    val sunY: Float, // 0..1
    val moonAlpha: Float,
    val moonX: Float,
    val moonY: Float,
    val starAlpha: Float,
    val auroraIntensity: Float,
    val mountainLightColor: Color,
    val mountainShadowColor: Color,
    val snowLitColor: Color,
    val snowShadowColor: Color,
    val fogColor: Color,
    val headlampStrength: Float,
    val isNight: Boolean
)

/** Lever et coucher du soleil, en heures locales décimales. */
data class SunTimes(val sunrise: Float, val sunset: Float)

object DayNightCycle {
    /** État Compose : l'écran se redessine quand les heures du soleil arrivent. */
    var sunTimes by mutableStateOf<SunTimes?>(null)

    /**
     * Convertit l'heure réelle vers l'échelle des ambiances, où le lever est à 6 h 30
     * et le coucher à 18 h 48.
     */
    fun toSkyHour(realHour: Float, sun: SunTimes?): Float {
        if (sun == null) return realHour
        val points = listOf(
            0f to 0f,
            sun.sunrise - 2f to 4.5f,
            sun.sunrise to 6.5f,
            sun.sunrise + 2f to 8.5f,
            sun.sunset - 2.3f to 16.5f,
            sun.sunset to 18.8f,
            sun.sunset + 1.8f to 20.6f,
            24f to 24f
        )
        // Jours trop courts ou trop longs pour ces repères : on garde les heures fixes
        if (points.zipWithNext().any { (a, b) -> b.first <= a.first }) return realHour
        val (from, to) = points.zipWithNext().firstOrNull { realHour <= it.second.first } ?: return realHour
        val t = (realHour - from.first) / (to.first - from.first)
        return from.second + t * (to.second - from.second)
    }

    fun currentFractionalHour(): Float {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        return hour + minute / 60f
    }

    fun resolve(mode: TimeMode, realHour: Float = currentFractionalHour()): AtmosphereState {
        val hour = (mode.fixedHour ?: toSkyHour(realHour, sunTimes)).coerceIn(0f, 24f)

        val night = Keyframe(
            skyTop = Color(0xFF020612),
            skyMid = Color(0xFF08142B),
            skyBottom = Color(0xFF102442),
            mountainLight = Color(0xFF1B3352),
            mountainShadow = Color(0xFF091224),
            snowLit = Color(0xFF6B8FB8),
            snowShadow = Color(0xFF1B2E4D),
            fog = Color(0xFF0D203A),
            aurora = 1.0f,
            stars = 1.0f,
            headlamp = 1.0f
        )
        val dawn = Keyframe(
            skyTop = Color(0xFF14214A),
            skyMid = Color(0xFF5D467C),
            skyBottom = Color(0xFFFF9E74),
            mountainLight = Color(0xFF7D6B8E),
            mountainShadow = Color(0xFF282A4E),
            snowLit = Color(0xFFFFD9C4),
            snowShadow = Color(0xFF5C608A),
            fog = Color(0xFF7A6388),
            aurora = 0.25f,
            stars = 0.2f,
            headlamp = 0.35f
        )
        val day = Keyframe(
            skyTop = Color(0xFF154B8A),
            skyMid = Color(0xFF3E84C2),
            skyBottom = Color(0xFF9ED4F5),
            mountainLight = Color(0xFF6F89A6),
            mountainShadow = Color(0xFF2D4361),
            snowLit = Color(0xFFF6FAFF),
            snowShadow = Color(0xFF8AA8C7),
            fog = Color(0xFF8CC0E3),
            aurora = 0.0f,
            stars = 0.0f,
            headlamp = 0.0f
        )
        val dusk = Keyframe(
            skyTop = Color(0xFF10193F),
            skyMid = Color(0xFF633A6E),
            skyBottom = Color(0xFFEC7C5E),
            mountainLight = Color(0xFF755678),
            mountainShadow = Color(0xFF222244),
            snowLit = Color(0xFFFFC7AA),
            snowShadow = Color(0xFF4F4774),
            fog = Color(0xFF5F486E),
            aurora = 0.45f,
            stars = 0.4f,
            headlamp = 0.55f
        )

        val (kf, phaseLabel) = when {
            hour < 4.5f -> night to "Nuit boréale"
            hour < 6.5f -> {
                val t = (hour - 4.5f) / 2.0f
                lerpKeyframe(night, dawn, t) to "Aube alpine"
            }
            hour < 8.5f -> {
                val t = (hour - 6.5f) / 2.0f
                lerpKeyframe(dawn, day, t) to "Matin clair"
            }
            hour < 16.5f -> day to "Plein jour"
            hour < 18.8f -> {
                val t = (hour - 16.5f) / 2.3f
                lerpKeyframe(day, dusk, t) to "Heure dorée"
            }
            hour < 20.6f -> {
                val t = (hour - 18.8f) / 1.8f
                lerpKeyframe(dusk, night, t) to "Crépuscule"
            }
            else -> night to "Nuit boréale"
        }

        // Solar arc from 5:30 to 19:30
        val dayT = ((hour - 5.5f) / 14f)
        val sunAlpha = when {
            hour < 5.0f || hour > 20.0f -> 0f
            hour < 6.2f -> (hour - 5.0f) / 1.2f
            hour > 18.8f -> (20.0f - hour) / 1.2f
            else -> 1f
        }.coerceIn(0f, 1f)
        val sunAngle = PI * dayT.coerceIn(0f, 1f)
        val sunX = 0.14f + 0.72f * (1f - cos(sunAngle).toFloat()) * 0.5f
        val sunY = 0.52f - 0.36f * sin(sunAngle).toFloat()
        val sunColor = if (hour < 7.8f || hour > 17.2f) Color(0xFFFFB270) else Color(0xFFFFF3C4)

        // Lunar arc during night (19:30 -> 5:30)
        val moonHour = if (hour >= 19.5f) hour - 19.5f else hour + 4.5f
        val moonT = (moonHour / 10f).coerceIn(0f, 1f)
        val moonAngle = PI * moonT
        val moonX = 0.18f + 0.64f * moonT
        val moonY = 0.44f - 0.28f * sin(moonAngle).toFloat()
        val moonAlpha = kf.stars

        val isNight = kf.headlamp >= 0.45f

        return AtmosphereState(
            hour = hour,
            phaseLabel = phaseLabel,
            skyTop = kf.skyTop,
            skyMid = kf.skyMid,
            skyBottom = kf.skyBottom,
            sunColor = sunColor,
            sunAlpha = sunAlpha,
            sunX = sunX,
            sunY = sunY,
            moonAlpha = moonAlpha,
            moonX = moonX,
            moonY = moonY,
            starAlpha = kf.stars,
            auroraIntensity = kf.aurora,
            mountainLightColor = kf.mountainLight,
            mountainShadowColor = kf.mountainShadow,
            snowLitColor = kf.snowLit,
            snowShadowColor = kf.snowShadow,
            fogColor = kf.fog,
            headlampStrength = kf.headlamp,
            isNight = isNight
        )
    }

    private data class Keyframe(
        val skyTop: Color,
        val skyMid: Color,
        val skyBottom: Color,
        val mountainLight: Color,
        val mountainShadow: Color,
        val snowLit: Color,
        val snowShadow: Color,
        val fog: Color,
        val aurora: Float,
        val stars: Float,
        val headlamp: Float
    )

    private fun lerpKeyframe(a: Keyframe, b: Keyframe, fraction: Float): Keyframe {
        val t = fraction.coerceIn(0f, 1f)
        return Keyframe(
            skyTop = lerp(a.skyTop, b.skyTop, t),
            skyMid = lerp(a.skyMid, b.skyMid, t),
            skyBottom = lerp(a.skyBottom, b.skyBottom, t),
            mountainLight = lerp(a.mountainLight, b.mountainLight, t),
            mountainShadow = lerp(a.mountainShadow, b.mountainShadow, t),
            snowLit = lerp(a.snowLit, b.snowLit, t),
            snowShadow = lerp(a.snowShadow, b.snowShadow, t),
            fog = lerp(a.fog, b.fog, t),
            aurora = a.aurora + (b.aurora - a.aurora) * t,
            stars = a.stars + (b.stars - a.stars) * t,
            headlamp = a.headlamp + (b.headlamp - a.headlamp) * t
        )
    }
}

