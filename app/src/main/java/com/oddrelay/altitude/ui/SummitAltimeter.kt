package com.oddrelay.altitude.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oddrelay.altitude.ui.theme.CampGold
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SUMMIT = 4810

private val GoldLight = Color(0xFFFFF1B8)
private val Gold = Color(0xFFE8B83E)
private val GoldDark = Color(0xFF7A5310)

/** Altimètre posé sur la montagne ; un toucher ouvre le résumé, le partage et la sauvegarde. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummitAltimeter(state: AltitudeUiState, onOpenBackup: () -> Unit) {
    var showSummary by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val altitude = formatAltitude(state.altitudeMeters)

    Surface(
        onClick = { showSummary = true },
        shape = CircleShape,
        color = Color(0xFF071022),
        shadowElevation = 14.dp,
        modifier = Modifier
            .size(108.dp)
            .semantics { contentDescription = "Altimètre : $altitude mètres. Ouvrir le résumé" }
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Dial(state.altitudeMeters, Modifier.fillMaxSize())
            Text(
                text = "$altitude m",
                color = GoldLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(bottom = 19.dp)
            )
        }
    }

    if (showSummary) {
        val remaining = (SUMMIT - state.altitudeMeters).coerceAtLeast(0)
        ModalBottomSheet(onDismissRequest = { showSummary = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("$altitude m", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
                Text(
                    if (remaining > 0) "Reste ${formatAltitude(remaining)} m avant le sommet"
                    else "Sommet 4 810 m atteint !"
                )
                LinearProgressIndicator(
                    progress = { state.overallProgress.coerceIn(0f, 1f) },
                    color = CampGold,
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
                Text(
                    "${(state.overallProgress * 100).roundToInt()} % du parcours. " +
                            "Objectifs : ${state.projects.size}, étapes : ${state.completedStepsCount}/${state.totalStepsCount}, " +
                            "camps : ${state.completedProjectsCount}.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        scope.launch {
                            val uri = withContext(Dispatchers.IO) {
                                SummitShare.createImage(context.applicationContext, state)
                            }
                            SummitShare.share(context, uri)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Share, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Partager mon sommet")
                }
                OutlinedButton(
                    onClick = {
                        showSummary = false
                        onOpenBackup()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Archive, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sauvegarde et restauration")
                }
            }
        }
    }
}

@Composable
private fun Dial(altitudeMeters: Int, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val outer = size.minDimension / 2f
        // Boîtier en laiton, puis cadran bombé
        drawCircle(
            Brush.linearGradient(
                listOf(GoldLight, Gold, GoldDark, Gold, GoldLight),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            outer
        )
        drawCircle(GoldDark, outer - 6.dp.toPx())
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF22335A), Color(0xFF050B18)),
                center = center,
                radius = outer
            ),
            outer - 7.dp.toPx()
        )
        val radius = outer - 8.dp.toPx()
        fun point(meters: Int, r: Float): Offset {
            val a = Math.toRadians(135.0 + 270.0 * meters / SUMMIT)
            return Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
        }
        val arcRadius = radius - 3.dp.toPx()
        val topLeft = Offset(center.x - arcRadius, center.y - arcRadius)
        val arcSize = Size(arcRadius * 2, arcRadius * 2)
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        val progress = (altitudeMeters.toFloat() / SUMMIT).coerceIn(0f, 1f)
        drawArc(Gold.copy(alpha = 0.22f), 135f, 270f, false, topLeft, arcSize, style = stroke)
        drawArc(Gold, 135f, 270f * progress, false, topLeft, arcSize, style = stroke)
        for (m in 0..4800 step 200) {
            val major = m % 1000 == 0
            drawLine(
                (if (major) GoldLight else Gold.copy(alpha = 0.55f)),
                point(m, radius * if (major) 0.74f else 0.81f),
                point(m, radius * 0.87f),
                strokeWidth = (if (major) 2.dp else 1.dp).toPx()
            )
        }
        for (km in 0..4) {
            val label = measurer.measure("$km", TextStyle(color = GoldLight, fontSize = 8.sp))
            val p = point(km * 1000, radius * 0.6f)
            drawText(label, topLeft = Offset(p.x - label.size.width / 2f, p.y - label.size.height / 2f))
        }
        drawLine(
            GoldLight,
            center,
            point(altitudeMeters.coerceIn(0, SUMMIT), radius * 0.72f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(Gold, 4.dp.toPx(), center)
    }
}
