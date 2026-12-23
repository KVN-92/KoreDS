package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.ConsoleBackdropStyle
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KoreHardwareShapes
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.LocalNavDirectionImpulse
import com.example.ui.theme.NavDirection
import com.example.ui.theme.SpaceGroteskDisplayFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared Matte Anodized Carbon tokens unifying Primary Shell screens, Floating Modals,
 * Quick Settings Blade, and Companion Deck into one cohesive tactile Console OS language.
 */
object KoreConsoleTokens {
    val CanvasTop = Color(0xFF0B0D12)
    val CanvasBottom = Color(0xFF050608)
    val DeepScrim = Color(0xFF030406)
    val GlassTop = Color(0xFF14171F)
    val GlassBottom = Color(0xFF0C0E13)
    val ModalTop = Color(0xFF151821)
    val ModalBottom = Color(0xFF0B0D12)
    val TrackBg = Color(0xFF0A0C10)
    val SegmentedTrack = Color(0xFF07080B)
}

/**
 * Next-gen Console OS optical focus halo:
 * - Reads [LocalNavDirectionImpulse] on focus arrival for a crisp directional micro-tilt
 *   that springs smoothly into a poised floating lift.
 * - Draws a purely outside-only feathered luminous accent aura via `ClipOp.Difference` so zero
 *   shadow umbra ever bleeds into Matte Anodized Carbon surfaces.
 * - Tight luminous rim + delicate inner hairline + 4 precision optical reticle corner brackets.
 * - Infinite animation states are strictly read in the draw phase and skipped when [reduceMotion] is true.
 */
fun Modifier.koreConsoleFocusHalo(
    focused: Boolean,
    shape: Shape = RoundedCornerShape(14.dp),
    accentColor: Color? = null,
    borderWidth: Dp = 2.2.dp,
    focusedScale: Float = 1.032f,
    restingBorderColor: Color = Color.White.copy(alpha = 0.11f),
    restingBorderWidth: Dp = 1.dp,
    enableShimmer: Boolean = true,
    enable3dTilt: Boolean = true,
    enableUnderGlow: Boolean = true,
    enableReticleCorners: Boolean = true
): Modifier = composed {
    val osTheme = LocalKoreOsTheme.current
    val resolvedAccent = accentColor ?: osTheme.accent
    val reduceMotion = osTheme.reduceMotion
    val navImpulse = LocalNavDirectionImpulse.current

    val targetScale = if (focused && !reduceMotion) focusedScale else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "kore_focus_scale"
    )

    val tiltXAnim = remember { Animatable(0f) }
    val tiltYAnim = remember { Animatable(0f) }
    val arrivalSheenAnim = remember { Animatable(0f) }
    val focusClipPath = remember { Path() }

    LaunchedEffect(focused, reduceMotion, enable3dTilt) {
        if (focused && !reduceMotion) {
            if (enable3dTilt) {
                val (impX, impY) = when (navImpulse.direction) {
                    NavDirection.RIGHT -> 0.8f to 5.0f
                    NavDirection.LEFT -> 0.8f to -5.0f
                    NavDirection.UP -> 4.6f to 0f
                    NavDirection.DOWN -> -4.6f to 0f
                    NavDirection.NONE -> 3.6f to 0f
                }
                tiltXAnim.snapTo(impX)
                tiltYAnim.snapTo(impY)
                launch {
                    tiltXAnim.animateTo(
                        targetValue = 1.8f,
                        animationSpec = spring(dampingRatio = 0.60f, stiffness = 420f)
                    )
                }
                launch {
                    tiltYAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.60f, stiffness = 420f)
                    )
                }
            } else {
                tiltXAnim.snapTo(0f)
                tiltYAnim.snapTo(0f)
            }
            if (enableShimmer) {
                arrivalSheenAnim.snapTo(0f)
                launch {
                    arrivalSheenAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                    )
                }
            }
        } else {
            if (reduceMotion) {
                tiltXAnim.snapTo(0f)
                tiltYAnim.snapTo(0f)
                arrivalSheenAnim.snapTo(0f)
            } else {
                launch { tiltXAnim.animateTo(0f, tween(160)) }
                launch { tiltYAnim.animateTo(0f, tween(160)) }
                arrivalSheenAnim.snapTo(0f)
            }
        }
    }

    val breathingAlphaState: State<Float>? = if (focused && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "kore_focus_breath")
        transition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "kore_focus_alpha"
        )
    } else {
        null
    }

    this
        .zIndex(if (focused) 2f else 0f)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            if (enable3dTilt && !reduceMotion) {
                rotationX = tiltXAnim.value
                rotationY = tiltYAnim.value
                cameraDistance = 14f * density
            }
        }
        .then(
            if (!focused) {
                Modifier.border(
                    width = restingBorderWidth,
                    color = restingBorderColor,
                    shape = shape
                )
            } else {
                Modifier.drawWithContent {
                    val strokeAlpha = breathingAlphaState?.value ?: 1f
                    val outline = shape.createOutline(size, layoutDirection, this)
                    focusClipPath.reset()
                    focusClipPath.addOutline(outline)
                    val clipPath = focusClipPath
                    val rimWidth = borderWidth.coerceAtMost(1.8.dp)

                    // Purely outside-only 3-layer feathered luminous aura (0% bleed into surfaces)
                    if (enableUnderGlow) {
                        clipPath(path = clipPath, clipOp = ClipOp.Difference) {
                            drawOutline(
                                outline = outline,
                                color = resolvedAccent.copy(alpha = 0.12f * strokeAlpha),
                                style = Stroke(width = (rimWidth + 11.dp).toPx())
                            )
                            drawOutline(
                                outline = outline,
                                color = resolvedAccent.copy(alpha = 0.24f * strokeAlpha),
                                style = Stroke(width = (rimWidth + 5.5.dp).toPx())
                            )
                            drawOutline(
                                outline = outline,
                                color = resolvedAccent.copy(alpha = 0.38f * strokeAlpha),
                                style = Stroke(width = (rimWidth + 2.dp).toPx())
                            )
                        }
                    }

                    drawContent()

                    // Subtle top-edge overhead specular catch-light + arrival sheen sweep
                    clipPath(clipPath) {
                        val catchLightHeight = (size.height * 0.14f).coerceAtMost(16.dp.toPx())
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.12f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = catchLightHeight
                            ),
                            size = Size(size.width, catchLightHeight)
                        )
                        val sheen = arrivalSheenAnim.value
                        if (enableShimmer && sheen in 0.01f..0.99f) {
                            val bandW = size.width * 0.34f
                            val startX = (sheen * 1.7f - 0.35f) * size.width
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        resolvedAccent.copy(alpha = 0.13f),
                                        Color.White.copy(alpha = 0.22f),
                                        resolvedAccent.copy(alpha = 0.09f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX - bandW, 0f),
                                    end = Offset(startX + bandW, size.height)
                                )
                            )
                        }
                    }

                    // Dual-layer focus bezel: refined luminous rim + delicate inner hairline
                    val strokeWidthPx = rimWidth.toPx()
                    val halfStroke = strokeWidthPx / 2f
                    inset(halfStroke, halfStroke, halfStroke, halfStroke) {
                        drawOutline(
                            outline = shape.createOutline(size, layoutDirection, this),
                            color = resolvedAccent.copy(alpha = 0.90f * strokeAlpha),
                            style = Stroke(width = strokeWidthPx)
                        )
                    }
                    val innerInset = strokeWidthPx + 0.5.dp.toPx()
                    if (size.width > innerInset * 2 && size.height > innerInset * 2) {
                        inset(innerInset, innerInset, innerInset, innerInset) {
                            drawOutline(
                                outline = shape.createOutline(size, layoutDirection, this),
                                color = Color.White.copy(alpha = 0.22f),
                                style = Stroke(width = 0.65.dp.toPx())
                            )
                        }
                    }

                    // 4-corner optical reticle brackets (┌ ┐ └ ┘) hugging the outer silhouette
                    if (enableReticleCorners &&
                        size.width >= 36.dp.toPx() &&
                        size.height >= 28.dp.toPx()
                    ) {
                        val bLen = (minOf(size.width, size.height) * 0.16f)
                            .coerceIn(7.dp.toPx(), 15.dp.toPx())
                        val bStroke = 2.dp.toPx()
                        val pad = -1.2.dp.toPx()
                        val bColor = lerp(resolvedAccent, Color.White, 0.35f).copy(alpha = strokeAlpha)
                        val l = pad
                        val t = pad
                        val r = size.width - pad
                        val b = size.height - pad
                        // Top-left ┌
                        drawLine(bColor, Offset(l, t), Offset(l + bLen, t), bStroke, StrokeCap.Square)
                        drawLine(bColor, Offset(l, t), Offset(l, t + bLen), bStroke, StrokeCap.Square)
                        // Top-right ┐
                        drawLine(bColor, Offset(r - bLen, t), Offset(r, t), bStroke, StrokeCap.Square)
                        drawLine(bColor, Offset(r, t), Offset(r, t + bLen), bStroke, StrokeCap.Square)
                        // Bottom-left └
                        drawLine(bColor, Offset(l, b - bLen), Offset(l, b), bStroke, StrokeCap.Square)
                        drawLine(bColor, Offset(l, b), Offset(l + bLen, b), bStroke, StrokeCap.Square)
                        // Bottom-right ┘
                        drawLine(bColor, Offset(r, b - bLen), Offset(r, b), bStroke, StrokeCap.Square)
                        drawLine(bColor, Offset(r - bLen, b), Offset(r, b), bStroke, StrokeCap.Square)
                    }
                }
            }
        )
}

/**
 * Shared living console backdrop canvas rendered identically across Screen 1 and Screen 2
 * so dual-screen handhelds share one seamless atmosphere. Infinite animation phases are
 * created strictly when [reduceMotion] is false and read solely in the draw phase.
 */
@Composable
fun ConsoleLiveCanvasLayer(
    backdropStyle: ConsoleBackdropStyle,
    tintColor: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val phaseState: State<Float>? = if (!reduceMotion && backdropStyle != ConsoleBackdropStyle.PURE_OLED) {
        val transition = rememberInfiniteTransition(label = "kore_live_canvas_phase")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (backdropStyle) {
                        ConsoleBackdropStyle.SILK_WAVES -> 14_000
                        ConsoleBackdropStyle.AMBIENT_GLOW -> 18_000
                        ConsoleBackdropStyle.DOT_MATRIX -> 16_000
                        ConsoleBackdropStyle.PURE_OLED -> 14_000
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "kore_canvas_rad"
        )
    } else {
        null
    }

    val ribbonPaths = remember { List(3) { Path() } }
    val crestPath = remember { Path() }
    val dotCache = remember {
        object {
            var width: Float = -1f
            var height: Float = -1f
            var spacing: Float = -1f
            var points: List<Offset> = emptyList()
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val phase = phaseState?.value ?: 0.85f

        when (backdropStyle) {
            ConsoleBackdropStyle.SILK_WAVES -> {
                // 3 layered flowing translucent XMB/PS5-inspired light ribbons (reused Paths)
                for (layer in 0..2) {
                    val baseY = h * (0.42f + layer * 0.16f)
                    val amp = h * (0.06f + layer * 0.015f)
                    val shift = phase + layer * 1.35f
                    val path = ribbonPaths[layer]
                    path.reset()
                    path.moveTo(0f, h)
                    path.lineTo(0f, baseY + sin(shift.toDouble()).toFloat() * amp)
                    val steps = 4
                    for (i in 1..steps) {
                        val t0 = (i - 0.5f) / steps
                        val t1 = i.toFloat() / steps
                        val ctrlX = w * t0
                        val endX = w * t1
                        val ctrlY = baseY + sin((shift + t0 * 3.8f).toDouble()).toFloat() * amp
                        val endY = baseY + cos((shift + t1 * 3.2f).toDouble()).toFloat() * (amp * 0.85f)
                        path.quadraticTo(ctrlX, ctrlY, endX, endY)
                    }
                    path.lineTo(w, h)
                    path.close()
                    val ribbonAlpha = 0.065f - layer * 0.012f
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                tintColor.copy(alpha = ribbonAlpha * 1.8f),
                                tintColor.copy(alpha = ribbonAlpha * 0.55f),
                                Color.Transparent
                            ),
                            startY = baseY - amp,
                            endY = h
                        )
                    )
                    // Specular crest highlight on the top ribbon
                    if (layer == 0) {
                        crestPath.reset()
                        crestPath.moveTo(0f, baseY + sin(shift.toDouble()).toFloat() * amp)
                        for (i in 1..steps) {
                            val t0 = (i - 0.5f) / steps
                            val t1 = i.toFloat() / steps
                            val ctrlX = w * t0
                            val endX = w * t1
                            val ctrlY = baseY + sin((shift + t0 * 3.8f).toDouble()).toFloat() * amp
                            val endY = baseY + cos((shift + t1 * 3.2f).toDouble()).toFloat() * (amp * 0.85f)
                            crestPath.quadraticTo(ctrlX, ctrlY, endX, endY)
                        }
                        drawPath(
                            path = crestPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.16f),
                                    tintColor.copy(alpha = 0.30f),
                                    Color.Transparent
                                )
                            ),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
                drawWarmAmbientDustMotes(
                    w = w,
                    h = h,
                    phase = phase,
                    tintColor = tintColor
                )
            }

            ConsoleBackdropStyle.AMBIENT_GLOW -> {
                val orb1X = w * (0.24f + 0.16f * sin(phase.toDouble()).toFloat())
                val orb1Y = h * (0.28f + 0.12f * cos(phase.toDouble()).toFloat())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tintColor.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(orb1X, orb1Y),
                        radius = maxOf(w, h) * 0.48f
                    ),
                    radius = maxOf(w, h) * 0.48f,
                    center = Offset(orb1X, orb1Y)
                )
                val orb2X = w * (0.76f + 0.12f * cos((phase + 1.8f).toDouble()).toFloat())
                val orb2Y = h * (0.72f + 0.14f * sin((phase + 1.8f).toDouble()).toFloat())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF6366F1).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(orb2X, orb2Y),
                        radius = maxOf(w, h) * 0.44f
                    ),
                    radius = maxOf(w, h) * 0.44f,
                    center = Offset(orb2X, orb2Y)
                )
                drawWarmAmbientDustMotes(
                    w = w,
                    h = h,
                    phase = phase,
                    tintColor = tintColor
                )
            }

            ConsoleBackdropStyle.DOT_MATRIX -> {
                val spacing = 26.dp.toPx()
                val dotRadius = 1.1.dp.toPx()
                if (dotCache.width != w || dotCache.height != h || dotCache.spacing != spacing) {
                    val pts = ArrayList<Offset>()
                    var y = spacing * 0.5f
                    while (y < h) {
                        var x = spacing * 0.5f
                        while (x < w) {
                            pts.add(Offset(x, y))
                            x += spacing
                        }
                        y += spacing
                    }
                    dotCache.width = w
                    dotCache.height = h
                    dotCache.spacing = spacing
                    dotCache.points = pts
                }
                val basePoints = dotCache.points
                if (basePoints.isNotEmpty()) {
                    drawPoints(
                        points = basePoints,
                        pointMode = PointMode.Points,
                        color = Color.White.copy(alpha = 0.055f),
                        strokeWidth = dotRadius * 2f,
                        cap = StrokeCap.Round
                    )
                    val sweepCenter = (sin(phase.toDouble()).toFloat() * 0.5f + 0.5f) * (w + h)
                    val band = w * 0.45f
                    for (pt in basePoints) {
                        val dist = kotlin.math.abs((pt.x + pt.y) - sweepCenter)
                        if (dist < band * 0.8f) {
                            val waveBoost = 1f - (dist / band).coerceIn(0f, 1f)
                            if (waveBoost > 0.2f) {
                                drawCircle(
                                    color = tintColor.copy(alpha = 0.08f + waveBoost * 0.16f),
                                    radius = dotRadius,
                                    center = pt
                                )
                            }
                        }
                    }
                }
            }

            ConsoleBackdropStyle.PURE_OLED -> {
                // Crisp subtle top-edge OLED ambient rim
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(tintColor.copy(alpha = 0.09f), Color.Transparent),
                        startY = 0f,
                        endY = 36.dp.toPx()
                    ),
                    size = Size(w, 36.dp.toPx())
                )
            }
        }
    }
}

private val WarmSanctuaryIvory = Color(0xFFFFF6E5)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWarmAmbientDustMotes(
    w: Float,
    h: Float,
    phase: Float,
    tintColor: Color
) {
    if (w <= 0f || h <= 0f) return
    val moteCount = 14
    for (i in 0 until moteCount) {
        val seedX = ((i * 73 + 19) % 100) / 100f
        val seedY = ((i * 41 + 11) % 100) / 100f
        val driftFreq = 1f + (i % 2)
        val xNorm = (seedX + 0.032f * sin((phase * driftFreq + i * 0.9f).toDouble()).toFloat())
            .coerceIn(0.02f, 0.98f)
        val yNorm = (seedY + 0.045f * cos((phase + i * 1.15f).toDouble()).toFloat())
            .coerceIn(0.03f, 0.96f)
        val twinkle = (0.5f + 0.5f * sin((phase * 2f + i * 1.7f).toDouble()).toFloat())
        val alpha = 0.06f + twinkle * 0.18f
        val radiusDp = (1.2f + (i % 4) * 0.45f).dp.toPx()
        val color = if (i % 3 == 0) WarmSanctuaryIvory else lerp(WarmSanctuaryIvory, tintColor, 0.55f)
        val center = Offset(xNorm * w, yNorm * h)
        drawCircle(
            color = color.copy(alpha = alpha * 0.35f),
            radius = radiusDp * 2.5f,
            center = center
        )
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = radiusDp,
            center = center
        )
    }
}

/**
 * Full-bleed live atmospheric backdrop for the handheld OS shell. Cross-fades smoothly between
 * vivid blurred box art, selectable [ConsoleBackdropStyle] living canvas layers, and deep OLED black.
 */
@Composable
fun KoreAtmosphericBackdrop(
    artModel: String?,
    modifier: Modifier = Modifier,
    tintColor: Color? = null,
    enabled: Boolean = LocalKoreOsTheme.current.atmosphericBackdrop,
    reduceMotion: Boolean = LocalKoreOsTheme.current.reduceMotion,
    backdropStyle: ConsoleBackdropStyle = LocalKoreOsTheme.current.backdropStyle
) {
    val resolvedTint = tintColor ?: LocalKoreOsTheme.current.accent
    val effectiveArt = if (enabled) artModel?.takeIf { it.isNotBlank() } else null
    val baseBg = if (backdropStyle == ConsoleBackdropStyle.PURE_OLED) {
        Brush.verticalGradient(listOf(Color(0xFF030408), Color.Black))
    } else {
        Brush.verticalGradient(listOf(KoreConsoleTokens.CanvasTop, KoreConsoleTokens.CanvasBottom))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        if (reduceMotion) {
            AtmosphericBackdropLayer(
                artModel = effectiveArt,
                tintColor = resolvedTint,
                backdropStyle = backdropStyle
            )
        } else {
            AnimatedContent(
                targetState = effectiveArt to resolvedTint,
                transitionSpec = {
                    fadeIn(tween(420)) togetherWith fadeOut(tween(300))
                },
                label = "kore_atmospheric_backdrop"
            ) { (art, tint) ->
                AtmosphericBackdropLayer(
                    artModel = art,
                    tintColor = tint,
                    backdropStyle = backdropStyle
                )
            }
        }

        ConsoleLiveCanvasLayer(
            backdropStyle = backdropStyle,
            tintColor = resolvedTint,
            reduceMotion = reduceMotion,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun AtmosphericBackdropLayer(
    artModel: String?,
    tintColor: Color,
    backdropStyle: ConsoleBackdropStyle
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (!artModel.isNullOrBlank()) {
            val context = LocalContext.current
            val backdropRequest = remember(artModel) {
                ImageRequest.Builder(context)
                    .data(artModel)
                    .size(240, 240)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = backdropRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(22.dp)
                    .alpha(if (backdropStyle == ConsoleBackdropStyle.PURE_OLED) 0.44f else 0.68f)
            )
            // Vivid radial console/box-art tint bloom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tintColor.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            center = Offset(180f, 60f),
                            radius = 1040f
                        )
                    )
            )
            // Lighter scrim so focused box art genuinely illuminates the shell while preserving contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = if (backdropStyle == ConsoleBackdropStyle.PURE_OLED) {
                                arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.46f),
                                    0.55f to Color.Black.copy(alpha = 0.78f),
                                    1.0f to Color.Black.copy(alpha = 0.96f)
                                )
                            } else {
                                arrayOf(
                                    0.0f to KoreConsoleTokens.CanvasBottom.copy(alpha = 0.28f),
                                    0.52f to KoreConsoleTokens.CanvasBottom.copy(alpha = 0.58f),
                                    1.0f to KoreConsoleTokens.DeepScrim.copy(alpha = 0.86f)
                                )
                            }
                        )
                    )
            )
        } else if (backdropStyle != ConsoleBackdropStyle.PURE_OLED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tintColor.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(140f, 40f),
                            radius = 900f
                        )
                    )
            )
        }
    }
}

/**
 * Machined Matte Anodized Carbon card with optional chamfered shape and top-edge specular rim.
 */
@Composable
fun KoreConsoleGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    frosted: Boolean = true,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 1.dp,
    borderAccentAlpha: Float = 0.28f,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    shape: Shape = KoreHardwareShapes.Panel,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val bgBrush = if (frosted) {
        Brush.verticalGradient(
            colors = listOf(
                KoreConsoleTokens.GlassTop.copy(alpha = 0.88f),
                KoreConsoleTokens.GlassBottom.copy(alpha = 0.94f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                KoreConsoleTokens.ModalTop,
                KoreConsoleTokens.ModalBottom
            )
        )
    }
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = borderWidth,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.18f),
                    resolvedAccent.copy(alpha = borderAccentAlpha),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        ),
        modifier = modifier
            .clip(shape)
            .background(bgBrush, shape)
            .drawWithContent {
                drawContent()
                // Crisp overhead metallic catch-light along top lip
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.20f),
                            resolvedAccent.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(cornerRadius.toPx() * 0.4f, 1f),
                    end = Offset(size.width - cornerRadius.toPx() * 0.8f, 1f),
                    strokeWidth = 1.dp.toPx()
                )
            }
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content
        )
    }
}

/**
 * Compact 30–32.dp chamfered hardware key control built on non-interactive Surface + .clip().clickable()
 * so Material 3 does not inject hidden 48.dp touch-target margins into tight handheld chrome.
 */
@Composable
fun KoreConsolePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    countBadge: Int? = null,
    accentColor: Color? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
    height: Dp = 30.dp,
    role: Role = Role.Button
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val shape = KoreHardwareShapes.Button
    val bgColor by animateColorAsState(
        targetValue = when {
            containerColor != null -> containerColor
            selected -> resolvedAccent.copy(alpha = 0.22f)
            else -> KoreConsoleTokens.GlassTop.copy(alpha = 0.84f)
        },
        animationSpec = tween(140),
        label = "kore_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.06f)
            selected -> resolvedAccent.copy(alpha = 0.88f)
            else -> Color.White.copy(alpha = 0.14f)
        },
        animationSpec = tween(140),
        label = "kore_pill_border"
    )
    val fgColor = when {
        !enabled -> TextMuted
        contentColor != null -> contentColor
        selected -> resolvedAccent
        else -> TextPrimary
    }
    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (selected) 1.25.dp else 1.dp, borderColor),
        modifier = modifier
            .height(height)
            .clip(shape)
            .drawWithContent {
                drawContent()
                if (enabled) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (selected) 0.16f else 0.06f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.45f
                        ),
                        size = Size(size.width, size.height * 0.45f)
                    )
                }
            }
            .then(if (role == Role.Tab) Modifier.semantics { this.selected = selected } else Modifier)
            .clickable(enabled = enabled, role = role, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 11.sp
                ),
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (countBadge != null && countBadge > 0) {
                Box(
                    modifier = Modifier
                        .clip(KoreHardwareShapes.Tag)
                        .background(
                            if (selected) resolvedAccent.copy(alpha = 0.25f)
                            else Color.White.copy(alpha = 0.10f)
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (selected) resolvedAccent else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Compact chamfered hardware icon key (28–34.dp) without Material 3's 48.dp IconButton bloat.
 */
@Composable
fun KoreConsoleIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 16.dp,
    tint: Color = TextSecondary,
    accentColor: Color? = null,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val keyShape = KoreHardwareShapes.Keycap
    val bgColor = if (selected) {
        resolvedAccent.copy(alpha = 0.24f)
    } else {
        KoreConsoleTokens.GlassTop.copy(alpha = 0.84f)
    }
    val borderColor = if (selected) {
        resolvedAccent.copy(alpha = 0.88f)
    } else {
        Color.White.copy(alpha = 0.14f)
    }
    Surface(
        shape = keyShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(size)
            .clip(keyShape)
            .drawWithContent {
                drawContent()
                if (enabled) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = if (selected) 0.18f else 0.07f), Color.Transparent),
                            startY = 0f,
                            endY = this.size.height * 0.45f
                        ),
                        size = Size(this.size.width, this.size.height * 0.45f)
                    )
                }
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) (if (selected) resolvedAccent else tint) else TextMuted,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Unified 32.dp recessed chamfered hardware segmented bar for filter tabs and mode switchers.
 */
@Composable
fun <T> KoreConsoleSegmentedBar(
    items: List<T>,
    selectedItem: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    countFor: ((T) -> Int?)? = null,
    testTagFor: ((T) -> String)? = null,
    accentColor: Color? = null,
    height: Dp = 32.dp,
    scrollable: Boolean = false
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val shape = KoreHardwareShapes.Button
    val rowModifier = if (scrollable) {
        Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 3.dp, vertical = 3.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp, vertical = 3.dp)
    }
    Surface(
        shape = shape,
        color = KoreConsoleTokens.SegmentedTrack.copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.55f), Color.White.copy(alpha = 0.12f))
            )
        ),
        modifier = modifier.height(height)
    ) {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items.forEach { item ->
                val isSelected = item == selectedItem
                val bg by animateColorAsState(
                    targetValue = if (isSelected) resolvedAccent.copy(alpha = 0.22f) else Color.Transparent,
                    animationSpec = tween(140),
                    label = "kore_seg_bg"
                )
                val border by animateColorAsState(
                    targetValue = if (isSelected) resolvedAccent.copy(alpha = 0.78f) else Color.Transparent,
                    animationSpec = tween(140),
                    label = "kore_seg_border"
                )
                val itemTag = testTagFor?.invoke(item)
                val count = countFor?.invoke(item)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .then(if (scrollable) Modifier else Modifier.weight(1f))
                        .fillMaxHeight()
                        .clip(shape)
                        .background(bg, shape)
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Tab) { onSelect(item) }
                        .then(if (itemTag != null) Modifier.testTag(itemTag) else Modifier)
                ) {
                    Surface(
                        shape = shape,
                        color = Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, border) else null,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (scrollable) 10.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = labelFor(item),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = if (isSelected) resolvedAccent else TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (count != null && count > 0) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isSelected) resolvedAccent else TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sharp chamfered glowing progress laser meter shared across Downloads, Cloud, Trophies, and Updates.
 */
@Composable
fun KoreConsoleProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    trackColor: Color = KoreConsoleTokens.TrackBg,
    height: Dp = 7.dp
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val barShape = KoreHardwareShapes.Tag
    val clamped by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "kore_console_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(barShape)
            .background(trackColor)
            .border(0.6.dp, Color.White.copy(alpha = 0.08f), barShape)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(barShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                resolvedAccent.copy(alpha = 0.68f),
                                resolvedAccent
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(2.5.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.90f))
                )
            }
        }
    }
}

/**
 * Upgraded (~860ms) cold-launch dual-screen hardware emblem reveal with locking optical reticle
 * brackets, Space Grotesk wordmark, monospace OS eyebrow, and chamfered laser progress bar.
 * Always touch-pass-through and immediately skipped when [reduceMotion] is enabled.
 */
@Composable
fun KoreConsoleBootOverlay(
    visible: Boolean,
    accent: Color = LocalKoreOsTheme.current.accent,
    reduceMotion: Boolean = LocalKoreOsTheme.current.reduceMotion,
    uiSoundsEnabled: Boolean = true,
    onFinished: () -> Unit
) {
    val lineProgress = remember { Animatable(0f) }

    LaunchedEffect(visible, reduceMotion) {
        if (!visible) return@LaunchedEffect
        if (reduceMotion) {
            onFinished()
            return@LaunchedEffect
        }
        UiSoundEngine.play(UiSoundEffect.BOOT_CHIME, uiSoundsEnabled)
        lineProgress.snapTo(0f)
        lineProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
        )
        delay(280L)
        onFinished()
    }

    if (reduceMotion) return

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(220))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            KoreConsoleTokens.DeepScrim.copy(alpha = 0.96f),
                            KoreConsoleTokens.CanvasBottom
                        ),
                        radius = 860f
                    )
                )
                .testTag("kore_console_boot_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Chamfered dual-screen clamshell KoreDS emblem framed by locking reticle corners
                Canvas(modifier = Modifier.size(width = 86.dp, height = 70.dp)) {
                    val p = lineProgress.value.coerceIn(0f, 1f)
                    val strokePx = 1.9.dp.toPx()

                    // Outer optical reticle brackets locking inward
                    val drift = (1f - p) * 14.dp.toPx()
                    val rLen = 10.dp.toPx()
                    val rStroke = 2.dp.toPx()
                    val rColor = lerp(accent, Color.White, 0.35f).copy(alpha = 0.35f + 0.65f * p)
                    val rl = -drift
                    val rt = -drift
                    val rr = size.width + drift
                    val rb = size.height + drift
                    drawLine(rColor, Offset(rl, rt), Offset(rl + rLen, rt), rStroke, StrokeCap.Square)
                    drawLine(rColor, Offset(rl, rt), Offset(rl, rt + rLen), rStroke, StrokeCap.Square)
                    drawLine(rColor, Offset(rr - rLen, rt), Offset(rr, rt), rStroke, StrokeCap.Square)
                    drawLine(rColor, Offset(rr, rt), Offset(rr, rt + rLen), rStroke, StrokeCap.Square)
                    drawLine(rColor, Offset(rl, rb - rLen), Offset(rl, rb), rStroke, StrokeCap.Square)
                    drawLine(rColor, Offset(rl, rb), Offset(rl + rLen, rb), rStroke, StrokeCap.Square)
                    drawLine(rColor, Offset(rr, rb - rLen), Offset(rr, rb), rStroke, StrokeCap.Square)
                    drawLine(rColor, Offset(rr - rLen, rb), Offset(rr, rb), rStroke, StrokeCap.Square)

                    val upperW = size.width * 0.72f
                    val upperH = size.height * 0.34f
                    val upperLeft = (size.width - upperW) * 0.5f
                    val upperTop = size.height * 0.10f
                    val lowerW = size.width * 0.64f
                    val lowerH = size.height * 0.30f
                    val lowerLeft = (size.width - lowerW) * 0.5f
                    val lowerTop = size.height * 0.60f
                    val cut = 5.dp.toPx()

                    val upperPath = Path().apply {
                        moveTo(upperLeft, upperTop)
                        lineTo(upperLeft + upperW - cut, upperTop)
                        lineTo(upperLeft + upperW, upperTop + cut)
                        lineTo(upperLeft + upperW, upperTop + upperH)
                        lineTo(upperLeft + cut, upperTop + upperH)
                        lineTo(upperLeft, upperTop + upperH - cut)
                        close()
                    }
                    drawPath(upperPath, color = accent.copy(alpha = 0.12f + 0.16f * p))
                    drawPath(
                        upperPath,
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), accent)),
                        style = Stroke(strokePx)
                    )
                    // Hinge laser seam
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.White.copy(alpha = 0.9f), accent, Color.Transparent)),
                        start = Offset(size.width * 0.16f, size.height * 0.51f),
                        end = Offset(size.width * 0.84f, size.height * 0.51f),
                        strokeWidth = 1.6.dp.toPx()
                    )
                    val lowerPath = Path().apply {
                        moveTo(lowerLeft, lowerTop)
                        lineTo(lowerLeft + lowerW - cut, lowerTop)
                        lineTo(lowerLeft + lowerW, lowerTop + cut)
                        lineTo(lowerLeft + lowerW, lowerTop + lowerH)
                        lineTo(lowerLeft + cut, lowerTop + lowerH)
                        lineTo(lowerLeft, lowerTop + lowerH - cut)
                        close()
                    }
                    drawPath(lowerPath, color = accent.copy(alpha = 0.08f + 0.14f * p))
                    drawPath(
                        lowerPath,
                        color = accent.copy(alpha = 0.84f),
                        style = Stroke(strokePx * 0.9f)
                    )
                }

                Text(
                    text = "KoreDS",
                    fontFamily = SpaceGroteskDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    letterSpacing = 1.2.sp,
                    color = TextPrimary
                )

                Text(
                    text = "DUAL-SCREEN CONSOLE OS",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    letterSpacing = 2.2.sp,
                    color = accent.copy(alpha = 0.82f)
                )

                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(168.dp)
                        .height(3.dp)
                        .clip(KoreHardwareShapes.Tag)
                        .background(Color.White.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(lineProgress.value.coerceIn(0f, 1f))
                            .clip(KoreHardwareShapes.Tag)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.40f),
                                        accent,
                                        Color.White.copy(alpha = 0.95f)
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Brief (~260ms) cinematic Game Launch Surge overlay scaling the launching box art forward
 * into a luminous accent flash right before handing off to the emulator.
 */
@Composable
fun KoreGameLaunchSurgeOverlay(
    game: GameEntity?,
    accentColor: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (game == null || reduceMotion) return

    val context = LocalContext.current
    val surgeProgress = remember(game.id) { Animatable(0f) }
    val consoleSystem = remember(game.consoleSlug) { ConsoleCatalog.getBySlug(game.consoleSlug) }
    val coverModel = game.boxartUrl ?: game.titleScreenUrl
    val artRequest = remember(coverModel) {
        coverModel?.takeIf { it.isNotBlank() }?.let { uri ->
            ImageRequest.Builder(context)
                .data(uri)
                .size(560, 740)
                .crossfade(false)
                .build()
        }
    }

    LaunchedEffect(game.id) {
        surgeProgress.snapTo(0f)
        surgeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
    }

    val p = surgeProgress.value
    val tileScale = 0.90f + 0.22f * p
    val flashAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.42f
    val backdropAlpha = (0.35f + 0.55f * p).coerceIn(0f, 0.92f)
    val posterShape = KoreHardwareShapes.Poster
    val surgeClipPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.26f * backdropAlpha),
                        KoreConsoleTokens.DeepScrim.copy(alpha = backdropAlpha)
                    ),
                    radius = 900f
                )
            )
            .testTag("kore_game_launch_surge"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(204.dp)
                .aspectRatio((consoleSystem?.posterAspectRatio ?: 0.74f).coerceIn(0.68f, 1.0f))
                .graphicsLayer {
                    scaleX = tileScale
                    scaleY = tileScale
                }
                .drawWithContent {
                    val outline = posterShape.createOutline(size, layoutDirection, this)
                    surgeClipPath.reset()
                    surgeClipPath.addOutline(outline)
                    clipPath(path = surgeClipPath, clipOp = ClipOp.Difference) {
                        drawOutline(
                            outline = outline,
                            color = accentColor.copy(alpha = 0.16f),
                            style = Stroke(width = 16.dp.toPx())
                        )
                        drawOutline(
                            outline = outline,
                            color = accentColor.copy(alpha = 0.34f),
                            style = Stroke(width = 7.dp.toPx())
                        )
                    }
                    drawContent()
                    // Optical reticle brackets framing the surging game cover
                    val bLen = 16.dp.toPx()
                    val bStroke = 2.4.dp.toPx()
                    val bColor = lerp(accentColor, Color.White, 0.38f)
                    val pad = -2.dp.toPx()
                    drawLine(bColor, Offset(pad, pad), Offset(pad + bLen, pad), bStroke, StrokeCap.Square)
                    drawLine(bColor, Offset(pad, pad), Offset(pad, pad + bLen), bStroke, StrokeCap.Square)
                    drawLine(bColor, Offset(size.width - pad - bLen, pad), Offset(size.width - pad, pad), bStroke, StrokeCap.Square)
                    drawLine(bColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + bLen), bStroke, StrokeCap.Square)
                    drawLine(bColor, Offset(pad, size.height - pad - bLen), Offset(pad, size.height - pad), bStroke, StrokeCap.Square)
                    drawLine(bColor, Offset(pad, size.height - pad), Offset(pad + bLen, size.height - pad), bStroke, StrokeCap.Square)
                    drawLine(bColor, Offset(size.width - pad, size.height - pad - bLen), Offset(size.width - pad, size.height - pad), bStroke, StrokeCap.Square)
                    drawLine(bColor, Offset(size.width - pad - bLen, size.height - pad), Offset(size.width - pad, size.height - pad), bStroke, StrokeCap.Square)
                }
                .clip(posterShape)
                .border(
                    BorderStroke(
                        width = 1.8.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.90f), accentColor)
                        )
                    ),
                    posterShape
                )
        ) {
            if (artRequest != null) {
                AsyncImage(
                    model = artRequest,
                    contentDescription = game.displayTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                BespokeConsoleCoverPlaceholder(
                    title = game.displayTitle,
                    consoleSlug = game.consoleSlug,
                    shortBadge = consoleSystem?.shortBadge ?: game.consoleSlug.uppercase(),
                    accentColor = consoleSystem?.accentColorHex?.let(::consoleAccentColor) ?: accentColor
                )
            }
            // Luminous surge flash
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha))
            )
        }
    }
}

/**
 * Bare horizontal percentage-fill battery icon with terminal nub and hollow empty portion
 * matching the exact battery percentage (zero surrounding pill wrapper).
 */
@Composable
fun KorePercentageBatteryIcon(
    percent: Int,
    isCharging: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    width: Dp = 24.dp,
    height: Dp = 13.dp
) {
    val fraction = (percent.coerceIn(0, 100) / 100f)
    Canvas(modifier = modifier.size(width = width, height = height)) {
        val strokePx = 1.4.dp.toPx()
        val nubWidth = 2.dp.toPx()
        val nubGap = 1.dp.toPx()
        val bodyWidth = (size.width - nubWidth - nubGap).coerceAtLeast(6f)
        val bodyHeight = size.height
        val corner = 2.8.dp.toPx()

        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
            size = Size(
                (bodyWidth - strokePx).coerceAtLeast(2f),
                (bodyHeight - strokePx).coerceAtLeast(2f)
            ),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = strokePx)
        )

        val nubHeight = bodyHeight * 0.44f
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(bodyWidth + nubGap, (bodyHeight - nubHeight) * 0.5f),
            size = Size(nubWidth, nubHeight),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )

        val inset = strokePx + 1.4.dp.toPx()
        val maxFillW = (bodyWidth - inset * 2f).coerceAtLeast(0f)
        val fillH = (bodyHeight - inset * 2f).coerceAtLeast(0f)
        val fillW = maxFillW * fraction
        if (fillW > 0.6f && fillH > 0.6f) {
            val fillCorner = (corner - inset * 0.5f).coerceAtLeast(1.dp.toPx())
            drawRoundRect(
                color = tint,
                topLeft = Offset(inset, inset),
                size = Size(fillW, fillH),
                cornerRadius = CornerRadius(fillCorner, fillCorner)
            )
        }

        if (isCharging) {
            val cx = bodyWidth * 0.5f
            val cy = bodyHeight * 0.5f
            val bolt = Path().apply {
                moveTo(cx + 0.8.dp.toPx(), cy - 4.0.dp.toPx())
                lineTo(cx - 2.2.dp.toPx(), cy + 0.4.dp.toPx())
                lineTo(cx + 0.1.dp.toPx(), cy + 0.4.dp.toPx())
                lineTo(cx - 0.8.dp.toPx(), cy + 4.0.dp.toPx())
                lineTo(cx + 2.2.dp.toPx(), cy - 0.4.dp.toPx())
                lineTo(cx - 0.1.dp.toPx(), cy - 0.4.dp.toPx())
                close()
            }
            drawPath(bolt, color = Color(0xFF06080D))
            drawPath(
                bolt,
                color = Color.White,
                style = Stroke(width = 0.6.dp.toPx())
            )
        }
    }
}
