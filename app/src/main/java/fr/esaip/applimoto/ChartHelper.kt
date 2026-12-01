package fr.esaip.applimoto

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Modèle simple pour un pilote et ses points course après course
data class RiderProgression(
    val name: String,
    val color: Color,
    val points: List<Int>
)

object ChartHelper {

    // @JvmStatic permet d'appeler cette méthode directement depuis Java
    @JvmStatic
    fun afficherGraphique(composeView: ComposeView, favoriteRider: String) {
        val topRiders = listOf(
            RiderProgression("Marc Márquez", Color(0xFFEF4444), listOf(25, 62, 105, 152, 205, 260, 318, 375, 431)),
            RiderProgression("Jorge Martín", Color(0xFF38BDF8), listOf(20, 54, 96, 138, 180, 224, 270, 320, 371)),
            RiderProgression("Marco Bezzecchi", Color(0xFF4ADE80), listOf(16, 48, 88, 130, 172, 215, 262, 310, 357)),
            RiderProgression("Pedro Acosta", Color(0xFFFB923C), listOf(13, 40, 76, 114, 154, 196, 236, 272, 309))
        )

        composeView.setContent {
            GraphiqueEvolution(riders = topRiders, favoriteRider = favoriteRider)
        }
    }
}

@Composable
private fun GraphiqueEvolution(riders: List<RiderProgression>, favoriteRider: String) {
    // Mémorise le pilote sélectionné au clic (null = tous visibles)
    var selectedRider by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {

        // 1. Légende cliquable (affichée en 2 lignes de 2 pilotes)
        val rows = riders.chunked(2)
        for (pair in rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (rider in pair) {
                    val isFav = rider.name.equals(favoriteRider, ignoreCase = true)
                    val isSelected = selectedRider == rider.name
                    val cardColor = if (isSelected) Color(0xFF22252A) else Color(0xFF191B1F)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .background(cardColor, RoundedCornerShape(8.dp))
                            .clickable {
                                selectedRider = if (isSelected) null else rider.name
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(rider.color, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isFav) "★ ${rider.name}" else rider.name,
                            color = if (isFav || isSelected) Color(0xFFFBBF24) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = if (isFav || isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Zone de dessin des courbes
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF191B1F), RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            val maxPoints = 450f
            val totalCourses = 9

            Canvas(modifier = Modifier.fillMaxSize()) {
                val largeur = size.width
                val hauteur = size.height

                // Lignes horizontales de repère
                val lignes = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)
                for (ratio in lignes) {
                    val y = hauteur * (1f - ratio)
                    drawLine(
                        color = Color(0xFF22252A),
                        start = Offset(0f, y),
                        end = Offset(largeur, y),
                        strokeWidth = 2f
                    )
                }

                // Tracé de la courbe de chaque pilote
                for (rider in riders) {
                    val isHighlighted = (selectedRider == null || selectedRider == rider.name)
                    val transparence = if (isHighlighted) 1f else 0.2f
                    val epaisseur = if (selectedRider == rider.name) 9f else 5f

                    val chemin = Path()
                    val pointsPositions = mutableListOf<Offset>()

                    for (i in rider.points.indices) {
                        val pts = rider.points[i]
                        val x = (i.toFloat() / (totalCourses - 1)) * largeur
                        val y = hauteur * (1f - (pts.toFloat() / maxPoints))
                        val position = Offset(x, y)

                        pointsPositions.add(position)
                        if (i == 0) {
                            chemin.moveTo(position.x, position.y)
                        } else {
                            chemin.lineTo(position.x, position.y)
                        }
                    }

                    // Dessine la ligne
                    drawPath(
                        path = chemin,
                        color = rider.color.copy(alpha = transparence),
                        style = Stroke(width = epaisseur, cap = StrokeCap.Round)
                    )

                    // Dessine un rond sur chaque course
                    for (position in pointsPositions) {
                        drawCircle(
                            color = rider.color.copy(alpha = transparence),
                            radius = if (selectedRider == rider.name) 8f else 5f,
                            center = position
                        )
                    }
                }
            }
        }

        // 3. Repères en bas du graphique
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "GP #1", color = Color(0xFFA1A1AA), fontSize = 11.sp)
            Text(text = "Mi-saison", color = Color(0xFFA1A1AA), fontSize = 11.sp)
            Text(text = "Dernier GP", color = Color(0xFFA1A1AA), fontSize = 11.sp)
        }
    }
}