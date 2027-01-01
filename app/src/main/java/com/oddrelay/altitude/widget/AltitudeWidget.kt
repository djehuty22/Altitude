package com.oddrelay.altitude.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.oddrelay.altitude.MainActivity
import com.oddrelay.altitude.data.AltitudeDatabase
import com.oddrelay.altitude.data.PhotoStorage
import com.oddrelay.altitude.data.model.ProjectWithSteps
import kotlinx.coroutines.flow.first
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val WidgetBackground = Color(0xFF07111D)
private val WidgetSurface = Color(0xFF102131)
private val WidgetAccent = Color(0xFF5CF2B8)
private val WidgetMuted = Color(0xFF9BB0C2)
private val WidgetTrack = Color(0xFF263B4C)
private val WidgetGold = Color(0xFFFFC15E)

private data class WidgetSnapshot(
    val altitudeMeters: Int,
    val progressPercent: Int,
    val completedSteps: Int,
    val totalSteps: Int,
    val habitCheckIns: Int,
    val habitCount: Int,
    val nextProjectTitle: String?,
    val nextStepTitle: String?
)

class AltitudeWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = AltitudeDatabase.getInstance(context).altitudeDao()
        val projects = dao.observeProjectsWithSteps().first()
        val habits = dao.observeHabits().first()
        val totalSteps = projects.sumOf(ProjectWithSteps::totalCount)
        val completedSteps = projects.sumOf(ProjectWithSteps::completedCount)
        val totalWeight = projects.sumOf(ProjectWithSteps::totalWeight)
        val completedWeight = projects.sumOf(ProjectWithSteps::completedWeight)
        val progress = if (totalWeight == 0) 0f else completedWeight.toFloat() / totalWeight
        val today = PhotoStorage.todayIsoDate()
        val nextProject = projects.firstNotNullOfOrNull { project ->
            val nextStep = project.sortedSteps.firstOrNull { !it.isCompleted }
            nextStep?.let { project to it }
        }
        val snapshot = WidgetSnapshot(
            altitudeMeters = (BASE_ALTITUDE_METERS +
                (progress * (SUMMIT_ALTITUDE_METERS - BASE_ALTITUDE_METERS))).roundToInt(),
            progressPercent = (progress * 100).roundToInt(),
            completedSteps = completedSteps,
            totalSteps = totalSteps,
            habitCheckIns = habits.count { today in it.getCompletedDates() },
            habitCount = habits.size,
            nextProjectTitle = nextProject?.first?.project?.title,
            nextStepTitle = nextProject?.second?.title
        )

        provideContent {
            AltitudeWidgetContent(snapshot)
        }
    }

    private companion object {
        const val BASE_ALTITUDE_METERS = 0
        const val SUMMIT_ALTITUDE_METERS = 4810
    }
}

@Composable
private fun AltitudeWidgetContent(snapshot: WidgetSnapshot) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colorProvider(WidgetBackground))
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "▲",
                modifier = GlanceModifier
                    .background(colorProvider(Color(0xFF12392F)))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                style = TextStyle(
                    color = colorProvider(WidgetAccent),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column {
                Text(
                    text = "ALTITUDE",
                    style = TextStyle(
                        color = colorProvider(Color.White),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                )
                Text(
                    text = "TON ASCENSION 2027",
                    style = TextStyle(color = colorProvider(WidgetMuted), fontSize = 9.sp)
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "${snapshot.habitCheckIns}/${snapshot.habitCount} HABITUDES",
                modifier = GlanceModifier
                    .background(colorProvider(WidgetSurface))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                style = TextStyle(
                    color = colorProvider(WidgetGold),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(5.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column {
                Text(
                    text = if (snapshot.altitudeMeters == 0) "Pied de la Montagne 0m" else "${formatAltitude(snapshot.altitudeMeters)} m",
                    style = TextStyle(
                        color = colorProvider(Color.White),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = if (snapshot.altitudeMeters == 0) "Prêt pour l'ascension (4 810 m)" else "Reste ${formatAltitude((4810 - snapshot.altitudeMeters).coerceAtLeast(0))} m avant le sommet",
                    style = TextStyle(color = colorProvider(WidgetMuted), fontSize = 10.sp)
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Column(horizontalAlignment = Alignment.Horizontal.End) {
                Text(
                    text = "${snapshot.progressPercent}%",
                    style = TextStyle(
                        color = colorProvider(WidgetAccent),
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "${snapshot.completedSteps}/${snapshot.totalSteps} ETAPES",
                    style = TextStyle(color = colorProvider(WidgetMuted), fontSize = 9.sp)
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(5.dp))
        ProgressSegments(progressPercent = snapshot.progressPercent)
        Spacer(modifier = GlanceModifier.height(4.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = snapshot.nextProjectTitle?.let {
                        "PROCHAINE ETAPE · ${shorten(it, 23)}"
                    } ?: if (snapshot.totalSteps == 0) {
                        "PRET A DEMARRER ?"
                    } else {
                        "SOMMET ATTEINT"
                    },
                    style = TextStyle(
                        color = colorProvider(WidgetGold),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = snapshot.nextStepTitle?.let { shorten(it, 24) }
                        ?: if (snapshot.totalSteps == 0) "Ajoute ton premier objectif"
                        else "Bravo, tous tes objectifs sont completes !",
                    style = TextStyle(
                        color = colorProvider(Color.White),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = "OUVRIR  ↗",
                modifier = GlanceModifier
                    .background(colorProvider(Color(0xFF12392F)))
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                style = TextStyle(
                    color = colorProvider(WidgetAccent),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            )
        }
    }
}

@Composable
private fun ProgressSegments(progressPercent: Int) {
    Row(modifier = GlanceModifier.fillMaxWidth().height(4.dp)) {
        repeat(8) { index ->
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxSize()
                    .background(
                        colorProvider(
                            if (index < ((progressPercent * 8 + 99) / 100)) {
                                WidgetAccent
                            } else {
                                WidgetTrack
                            }
                        )
                    )
            ) {}
            if (index < 7) {
                Spacer(modifier = GlanceModifier.width(3.dp))
            }
        }
    }
}

private fun colorProvider(color: Color) = ColorProvider(color, color)

private fun formatAltitude(meters: Int): String =
    NumberFormat.getIntegerInstance(Locale.FRANCE).format(meters)

private fun shorten(text: String, maxLength: Int): String =
    if (text.length > maxLength) "${text.take(maxLength - 3).trimEnd()}..." else text

