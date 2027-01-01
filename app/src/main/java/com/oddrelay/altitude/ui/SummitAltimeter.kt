package com.oddrelay.altitude.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oddrelay.altitude.ui.theme.CampGold
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SUMMIT_METERS = 4810

private val NeonAccent = Color(0xFF5CF2B8)
private val GoldAccent = Color(0xFFFFC15E)
private val TextMuted = Color(0xFF8BA2B5)

/**
 * Altimètre minimaliste "Glassmorphism HUD".
 * Badge capsule élégant en verre dépoli avec anneau de progression néon.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummitAltimeter(state: AltitudeUiState, onOpenBackup: () -> Unit) {
    var showSummary by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val formattedAltitude = formatAltitude(state.altitudeMeters)

    // Badge HUD Minimaliste
    GlassmorphismHudAltimeterBadge(
        altitudeMeters = state.altitudeMeters,
        progress = state.overallProgress,
        onClick = { showSummary = true }
    )

    if (showSummary) {
        val remaining = (SUMMIT_METERS - state.altitudeMeters).coerceAtLeast(0)
        ModalBottomSheet(onDismissRequest = { showSummary = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terrain,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = "$formattedAltitude m",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (remaining > 0) "Reste ${formatAltitude(remaining)} m avant le sommet (4 810 m)"
                            else "Sommet 4 810 m d'altitude conquis !",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { state.overallProgress.coerceIn(0f, 1f) },
                    color = CampGold,
                    trackColor = Color(0xFF1E2D3D),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Progression globale : ${(state.overallProgress * 100).roundToInt()}%",
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "• Objectifs : ${state.projects.size} total (${state.completedProjectsCount} camps créés)",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• Étapes : ${state.completedStepsCount}/${state.totalStepsCount} validées",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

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
                    Icon(Icons.Rounded.Share, contentDescription = null)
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
                    Icon(Icons.Rounded.Archive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sauvegarde & Restauration JSON")
                }
            }
        }
    }
}

/**
 * Badge capsule minimaliste en verre dépoli avec mini-anneau néon.
 */
@Composable
private fun GlassmorphismHudAltimeterBadge(
    altitudeMeters: Int,
    progress: Float,
    onClick: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "hudProgress"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xE6081426),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    NeonAccent.copy(alpha = 0.6f),
                    GoldAccent.copy(alpha = 0.8f),
                    NeonAccent.copy(alpha = 0.3f)
                )
            )
        ),
        shadowElevation = 8.dp,
        modifier = Modifier.semantics {
            contentDescription = "Badge Altimètre HUD : ${formatAltitude(altitudeMeters)} mètres. Toucher pour ouvrir le bilan."
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Mini anneau circulaire de progression avec l'icône alpine ▲
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(36.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 3.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    // Anneau de fond
                    drawArc(
                        color = Color(0xFF16293A),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    // Anneau néon actif
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(NeonAccent, GoldAccent, NeonAccent)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    )
                }

                Text(
                    text = "▲",
                    color = GoldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Textes d'altitude
            Column(
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "ALTITUDE",
                        color = TextMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "• ${(progress * 100).roundToInt()}%",
                        color = NeonAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${formatAltitude(altitudeMeters)} m",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.3).sp
                )
            }
        }
    }
}

private fun formatAltitude(meters: Int): String {
    return NumberFormat.getIntegerInstance(Locale.FRANCE).format(meters)
}
