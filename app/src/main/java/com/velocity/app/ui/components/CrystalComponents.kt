package com.velocity.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velocity.app.data.model.ChunkProgress
import com.velocity.app.data.model.ChunkState
import com.velocity.app.ui.AppDestination
import com.velocity.app.ui.theme.CrystalColors
import com.velocity.app.util.Formatters

/**
 * Full-screen deep obsidian-abyss canvas with gently breathing crystal aurora orbs.
 */
@Composable
fun CrystalBackground(
    modifier: Modifier = Modifier,
    isIncognito: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "aurora")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auroraDrift"
    )

    val primaryOrbColor by animateColorAsState(
        targetValue = if (isIncognito) CrystalColors.MagentaSpark else CrystalColors.CyanGlow,
        animationSpec = tween(500),
        label = "orbPrimary"
    )
    val secondaryOrbColor by animateColorAsState(
        targetValue = if (isIncognito) CrystalColors.VioletPrism else CrystalColors.VioletPrism,
        animationSpec = tween(500),
        label = "orbSecondary"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CrystalColors.AbyssTop, CrystalColors.AbyssBottom)
                )
            )
            .drawBehind {
                val cyanCenter = Offset(
                    x = size.width * (0.18f + 0.14f * drift),
                    y = size.height * (0.12f + 0.04f * drift)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryOrbColor.copy(alpha = 0.16f),
                            primaryOrbColor.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = cyanCenter,
                        radius = size.width * 0.72f
                    ),
                    center = cyanCenter,
                    radius = size.width * 0.72f
                )

                val violetCenter = Offset(
                    x = size.width * (0.86f - 0.12f * drift),
                    y = size.height * (0.58f - 0.08f * drift)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryOrbColor.copy(alpha = 0.14f),
                            secondaryOrbColor.copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        center = violetCenter,
                        radius = size.width * 0.75f
                    ),
                    center = violetCenter,
                    radius = size.width * 0.75f
                )
            }
    ) {
        content()
    }
}

/**
 * Faceted crystal-glass surface with prismatic diagonal border, specular top sheen,
 * and optional active aurora bloom & shimmer sweep.
 */
@Composable
fun CrystalGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    glowActive: Boolean = false,
    glowColor: Color = CrystalColors.CyanGlow,
    containerColor: Color = CrystalColors.GlassSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val glowAlpha by animateFloatAsState(
        targetValue = if (glowActive) 1f else 0f,
        animationSpec = tween(450),
        label = "glowAlpha"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "crystalShimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            if (glowActive) glowColor.copy(alpha = 0.72f) else CrystalColors.BorderCyan,
            CrystalColors.BorderSpecular,
            if (glowActive) CrystalColors.VioletPrism.copy(alpha = 0.65f) else CrystalColors.BorderViolet
        )
    )

    Box(
        modifier = modifier
            .drawBehind {
                if (glowAlpha > 0.01f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = 0.20f * glowAlpha),
                                glowColor.copy(alpha = 0.05f * glowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.maxDimension * 0.72f
                        ),
                        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                    )
                }
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        containerColor.copy(alpha = 0.92f),
                        containerColor.copy(alpha = 0.74f)
                    )
                )
            )
            .drawBehind {
                // Specular top-edge crystal sheen
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (glowActive) 0.34f else 0.16f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.08f, 1.5f),
                    end = Offset(size.width * 0.92f, 1.5f),
                    strokeWidth = 2f
                )
                if (glowActive) {
                    val startX = size.width * shimmerOffset
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                glowColor.copy(alpha = 0.07f),
                                Color.White.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            start = Offset(startX - 180f, 0f),
                            end = Offset(startX + 180f, size.height)
                        )
                    )
                }
            }
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

/**
 * Glowing cubic-Bezier speed sparkline graph inspired by IDM/Prism.
 */
@Composable
fun CrystalSpeedGraph(
    samples: List<Long>,
    currentSpeedBytesPerSec: Long,
    activeCount: Int,
    modifier: Modifier = Modifier
) {
    val peak = (samples.maxOrNull() ?: 0L).coerceAtLeast(1024L * 128L)

    CrystalGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        glowActive = currentSpeedBytesPerSec > 0L,
        glowColor = CrystalColors.CyanGlow
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        CrystalColors.CyanGlow.copy(alpha = 0.25f),
                                        CrystalColors.VioletPrism.copy(alpha = 0.25f)
                                    )
                                )
                            )
                            .border(1.dp, CrystalColors.BorderCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = CrystalColors.CyanGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (activeCount > 0) "$activeCount Active Stream${if (activeCount > 1) "s" else ""}" else "Crystal Engine Ready",
                            color = CrystalColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = Formatters.formatSpeed(currentSpeedBytesPerSec),
                            color = CrystalColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrystalColors.CyanGlow.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CrystalColors.CyanGlow.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "PEAK ${Formatters.formatSpeed(samples.maxOrNull() ?: 0L)}",
                        color = CrystalColors.CyanGlow,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val w = size.width
                val h = size.height
                if (samples.size < 2) return@Canvas

                // Subtle crystal grid lines
                val gridColor = Color.White.copy(alpha = 0.06f)
                drawLine(gridColor, Offset(0f, h * 0.33f), Offset(w, h * 0.33f), 1f)
                drawLine(gridColor, Offset(0f, h * 0.66f), Offset(w, h * 0.66f), 1f)

                val stepX = w / (samples.size - 1).toFloat()
                val points = samples.mapIndexed { idx, v ->
                    val ratio = (v.toFloat() / peak.toFloat()).coerceIn(0f, 1f)
                    Offset(
                        x = idx * stepX,
                        y = h - (ratio * (h * 0.86f)) - 4f
                    )
                }

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.size - 1) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            CrystalColors.CyanGlow.copy(alpha = 0.32f),
                            CrystalColors.VioletPrism.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )

                // Soft outer glow stroke
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(
                        listOf(CrystalColors.VioletPrism, CrystalColors.CyanGlow)
                    ),
                    style = Stroke(width = 7f, cap = StrokeCap.Round),
                    alpha = 0.25f
                )

                // Sharp luminous core stroke
                drawPath(
                    path = linePath,
                    brush = Brush.horizontalGradient(
                        listOf(CrystalColors.VioletPrism, CrystalColors.CyanGlow, Color.White)
                    ),
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )

                // Glowing terminal beacon
                val last = points.last()
                drawCircle(
                    color = CrystalColors.CyanGlow.copy(alpha = 0.35f),
                    radius = 10f,
                    center = last
                )
                drawCircle(
                    color = Color.White,
                    radius = 4f,
                    center = last
                )
            }
        }
    }
}

/**
 * Multi-thread visual crystal segment matrix showing each parallel connection's live progress.
 */
@Composable
fun CrystalChunkMatrix(
    chunks: List<ChunkProgress>,
    fallbackFraction: Float,
    isCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    if (chunks.isEmpty()) {
        val animated by animateFloatAsState(
            targetValue = if (isCompleted) 1f else fallbackFraction,
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "singleBar"
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceIn(0f, 1f))
                    .height(8.dp)
                    .background(
                        Brush.horizontalGradient(
                            if (isCompleted) listOf(CrystalColors.EmeraldDone, CrystalColors.CyanGlow)
                            else listOf(CrystalColors.VioletPrism, CrystalColors.CyanGlow)
                        )
                    )
            )
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        chunks.forEach { chunk ->
            val target = if (isCompleted || chunk.state == ChunkState.DONE) 1f else chunk.fraction
            val animated by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(220),
                label = "chunk_${chunk.index}"
            )
            val fillBrush = when {
                isCompleted || chunk.state == ChunkState.DONE -> Brush.horizontalGradient(
                    listOf(CrystalColors.EmeraldDone, CrystalColors.CyanGlow)
                )
                chunk.state == ChunkState.RETRYING -> Brush.horizontalGradient(
                    listOf(CrystalColors.AmberRetry, Color(0xFFFDE047))
                )
                chunk.state == ChunkState.ERROR -> Brush.horizontalGradient(
                    listOf(CrystalColors.RoseError, CrystalColors.RoseError)
                )
                else -> Brush.horizontalGradient(
                    listOf(CrystalColors.VioletPrism, CrystalColors.CyanGlow)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated.coerceIn(0f, 1f))
                        .height(8.dp)
                        .background(fillBrush)
                )
            }
        }
    }
}

/**
 * Floating translucent crystal bottom navigation pill.
 */
@Composable
fun CrystalFloatingNavBar(
    current: AppDestination,
    activeDownloadsCount: Int,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    CrystalGlassCard(
        modifier = modifier
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .fillMaxWidth(),
        cornerRadius = 28.dp,
        glowActive = activeDownloadsCount > 0,
        glowColor = CrystalColors.CyanGlow,
        containerColor = CrystalColors.GlassSurfaceElevated
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavCrystalItem(
                icon = Icons.Rounded.Download,
                label = "Downloads",
                badgeCount = activeDownloadsCount,
                selected = current == AppDestination.DOWNLOADS,
                onClick = { onSelect(AppDestination.DOWNLOADS) },
                modifier = Modifier.weight(1f)
            )
            NavCrystalItem(
                icon = Icons.Rounded.Public,
                label = "Browser",
                badgeCount = 0,
                selected = current == AppDestination.BROWSER,
                onClick = { onSelect(AppDestination.BROWSER) },
                modifier = Modifier.weight(1f)
            )
            NavCrystalItem(
                icon = Icons.Rounded.Tune,
                label = "Settings",
                badgeCount = 0,
                selected = current == AppDestination.SETTINGS,
                onClick = { onSelect(AppDestination.SETTINGS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavCrystalItem(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "navPill"
    )
    val tint by animateColorAsState(
        targetValue = if (selected) CrystalColors.CyanGlow else CrystalColors.TextSecondary,
        animationSpec = tween(220),
        label = "navTint"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        CrystalColors.CyanGlow.copy(alpha = 0.18f * bgAlpha),
                        CrystalColors.VioletPrism.copy(alpha = 0.16f * bgAlpha)
                    )
                )
            )
            .then(
                if (selected) Modifier.border(
                    1.dp,
                    CrystalColors.CyanGlow.copy(alpha = 0.45f * bgAlpha),
                    RoundedCornerShape(22.dp)
                ) else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
            if (badgeCount > 0) {
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CrystalColors.CyanGlow)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = CrystalColors.AbyssTop,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
