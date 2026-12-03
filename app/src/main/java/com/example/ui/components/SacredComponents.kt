package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.SacredDirection
import com.example.ui.theme.CenterTurquoise
import com.example.ui.theme.EastDawnGold
import com.example.ui.theme.NorthSnowSage
import com.example.ui.theme.SouthWarmClay
import com.example.ui.theme.WestTwilightIndigo

fun directionAccentColor(direction: SacredDirection): Color = when (direction) {
    SacredDirection.EAST -> EastDawnGold
    SacredDirection.SOUTH -> SouthWarmClay
    SacredDirection.WEST -> WestTwilightIndigo
    SacredDirection.NORTH -> NorthSnowSage
    SacredDirection.CENTER -> CenterTurquoise
}

@Composable
fun DirectionPill(
    direction: SacredDirection,
    modifier: Modifier = Modifier,
) {
    val accent = directionAccentColor(direction)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.16f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = "${direction.displayName} • ${direction.element}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun MedicineWheelBreathingCanvas(
    activeDirection: SacredDirection,
    isPlaying: Boolean,
    beatPulse: Long,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "breath_ring")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath_scale",
    )

    val effectiveScale = if (isPlaying) breathScale else 0.84f
    val ringColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val accentColor = directionAccentColor(activeDirection)
    val pulseHighlight = if (isPlaying && beatPulse % 2L == 0L) 0.28f else 0.14f

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Sacred Medicine Wheel breathing circle aligned to ${activeDirection.displayName}"
        }
    ) {
        val radius = size.minDimension * 0.44f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = pulseHighlight),
                    Color.Transparent,
                ),
                center = center,
                radius = radius * 1.25f,
            ),
            radius = radius * 1.25f,
            center = center,
        )

        // Breathing concentric circle
        drawCircle(
            color = accentColor.copy(alpha = 0.22f),
            radius = radius * effectiveScale,
            center = center,
        )

        // Outer wheel ring
        drawCircle(
            color = ringColor.copy(alpha = 0.75f),
            radius = radius,
            center = center,
            style = Stroke(width = 5.dp.toPx()),
        )

        // Inner wheel ring
        drawCircle(
            color = secondaryColor.copy(alpha = 0.45f),
            radius = radius * 0.62f,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )

        // Four directional spokes
        drawLine(
            color = ringColor.copy(alpha = 0.6f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = ringColor.copy(alpha = 0.6f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Cardinal stones: North, East, South, West
        val dotRadius = 7.dp.toPx()
        val activeDotRadius = 10.dp.toPx()
        drawCircle(
            color = NorthSnowSage,
            radius = if (activeDirection == SacredDirection.NORTH) activeDotRadius else dotRadius,
            center = Offset(center.x, center.y - radius),
        )
        drawCircle(
            color = EastDawnGold,
            radius = if (activeDirection == SacredDirection.EAST) activeDotRadius else dotRadius,
            center = Offset(center.x + radius, center.y),
        )
        drawCircle(
            color = SouthWarmClay,
            radius = if (activeDirection == SacredDirection.SOUTH) activeDotRadius else dotRadius,
            center = Offset(center.x, center.y + radius),
        )
        drawCircle(
            color = WestTwilightIndigo,
            radius = if (activeDirection == SacredDirection.WEST) activeDotRadius else dotRadius,
            center = Offset(center.x - radius, center.y),
        )

        // Center heart stone
        drawCircle(
            color = tertiaryColor,
            radius = 12.dp.toPx() * (0.9f + 0.15f * effectiveScale),
            center = center,
        )
    }
}
