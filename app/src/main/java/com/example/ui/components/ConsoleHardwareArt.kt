package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OutfitDisplayFamily
import com.example.ui.theme.TextPrimary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class ConsoleHardwareSilhouette {
    GB,
    GBC,
    GBA,
    NDS,
    N3DS,
    NES,
    SNES,
    N64,
    GC,
    WII,
    WIIU,
    SWITCH,
    PSX,
    PS2,
    PS3,
    PS4,
    PSP,
    PSVITA,
    XBOX,
    XBOX360,
    MD,
    SATURN,
    DC,
    ARCADE,
    PICO8,
    SCUMMVM,
    FLASH,
    KIRIKIRI,
    ANDROID,
    GENERIC
}

fun silhouetteForConsoleSlug(slug: String): ConsoleHardwareSilhouette =
    when (slug.trim().lowercase(Locale.US)) {
        "gb" -> ConsoleHardwareSilhouette.GB
        "gbc" -> ConsoleHardwareSilhouette.GBC
        "gba" -> ConsoleHardwareSilhouette.GBA
        "nds", "ds" -> ConsoleHardwareSilhouette.NDS
        "3ds", "n3ds" -> ConsoleHardwareSilhouette.N3DS
        "nes", "famicom" -> ConsoleHardwareSilhouette.NES
        "snes", "sfc" -> ConsoleHardwareSilhouette.SNES
        "n64" -> ConsoleHardwareSilhouette.N64
        "gc", "gamecube" -> ConsoleHardwareSilhouette.GC
        "wii" -> ConsoleHardwareSilhouette.WII
        "wiiu" -> ConsoleHardwareSilhouette.WIIU
        "switch", "nx" -> ConsoleHardwareSilhouette.SWITCH
        "psx", "ps1" -> ConsoleHardwareSilhouette.PSX
        "ps2" -> ConsoleHardwareSilhouette.PS2
        "ps3" -> ConsoleHardwareSilhouette.PS3
        "ps4" -> ConsoleHardwareSilhouette.PS4
        "psp" -> ConsoleHardwareSilhouette.PSP
        "psvita", "vita" -> ConsoleHardwareSilhouette.PSVITA
        "xbox" -> ConsoleHardwareSilhouette.XBOX
        "xbox360", "x360" -> ConsoleHardwareSilhouette.XBOX360
        "md", "genesis", "megadrive" -> ConsoleHardwareSilhouette.MD
        "saturn" -> ConsoleHardwareSilhouette.SATURN
        "dc", "dreamcast" -> ConsoleHardwareSilhouette.DC
        "arcade", "mame", "fbneo" -> ConsoleHardwareSilhouette.ARCADE
        "pico8", "pico-8" -> ConsoleHardwareSilhouette.PICO8
        "scummvm" -> ConsoleHardwareSilhouette.SCUMMVM
        "flash" -> ConsoleHardwareSilhouette.FLASH
        "kirikiri" -> ConsoleHardwareSilhouette.KIRIKIRI
        "android" -> ConsoleHardwareSilhouette.ANDROID
        else -> ConsoleHardwareSilhouette.GENERIC
    }

private data class HardwarePalette(
    val accent: Color,
    val alpha: Float,
    val shellHi: Color,
    val shellMid: Color,
    val shellLo: Color,
    val satinHi: Color,
    val satinLo: Color,
    val chromeHi: Color,
    val chromeMid: Color,
    val chromeLo: Color,
    val bezel: Color,
    val well: Color,
    val capHi: Color,
    val capLo: Color,
    val screenTop: Color,
    val screenBot: Color,
    val rimLight: Color,
    val rimAccent: Color,
    val rimShadow: Color,
    val seam: Color,
    val sheenTop: Color,
    val sheenMid: Color,
    val ambientGlow: Color,
    val dropShadow: Color,
    val specWhite: Color
) {
    val chassisBrush: Brush
        get() = Brush.linearGradient(listOf(shellHi, shellMid, shellLo))

    val satinBrush: Brush
        get() = Brush.verticalGradient(listOf(satinHi, satinLo))

    val chromeBrush: Brush
        get() = Brush.linearGradient(listOf(chromeHi, chromeMid, chromeLo))

    val rimBrush: Brush
        get() = Brush.linearGradient(listOf(rimLight, rimAccent, rimShadow))

    val screenBrush: Brush
        get() = Brush.linearGradient(listOf(screenTop, screenBot))
}

private fun buildHardwarePalette(accentColor: Color, alpha: Float): HardwarePalette {
    val a = alpha.coerceIn(0f, 1f)
    return HardwarePalette(
        accent = accentColor,
        alpha = a,
        shellHi = lerp(Color(0xFF394258), accentColor, 0.16f).copy(alpha = 0.98f * a),
        shellMid = lerp(Color(0xFF1D2434), accentColor, 0.08f).copy(alpha = 0.98f * a),
        shellLo = Color(0xFF0C1018).copy(alpha = 0.98f * a),
        satinHi = lerp(Color(0xFF525D76), accentColor, 0.12f).copy(alpha = 0.96f * a),
        satinLo = Color(0xFF212838).copy(alpha = 0.98f * a),
        chromeHi = Color(0xFFE4ECF7).copy(alpha = 0.92f * a),
        chromeMid = Color(0xFF8390A8).copy(alpha = 0.88f * a),
        chromeLo = Color(0xFF3A4356).copy(alpha = 0.94f * a),
        bezel = Color(0xFF05070C).copy(alpha = 0.98f * a),
        well = Color(0xFF080B11).copy(alpha = 0.94f * a),
        capHi = Color(0xFF56627D).copy(alpha = 0.98f * a),
        capLo = Color(0xFF252D3F).copy(alpha = 0.98f * a),
        screenTop = lerp(Color(0xFF101829), accentColor, 0.42f).copy(alpha = 0.96f * a),
        screenBot = lerp(Color(0xFF070C16), accentColor, 0.12f).copy(alpha = 0.98f * a),
        rimLight = Color.White.copy(alpha = 0.56f * a),
        rimAccent = accentColor.copy(alpha = 0.58f * a),
        rimShadow = Color.White.copy(alpha = 0.14f * a),
        seam = Color.Black.copy(alpha = 0.68f * a),
        sheenTop = Color.White.copy(alpha = 0.24f * a),
        sheenMid = Color.White.copy(alpha = 0.05f * a),
        ambientGlow = accentColor.copy(alpha = 0.26f * a),
        dropShadow = Color.Black.copy(alpha = 0.52f * a),
        specWhite = Color.White.copy(alpha = 0.72f * a)
    )
}

/**
 * Studio-lit metallic vector hardware illustration drawn on pure Compose [Canvas] for every
 * supported console system in KoreDS — zero bitmap bloat, razor-sharp at any DPI on both displays.
 */
@Composable
fun ConsoleHardwareSilhouetteArt(
    slug: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 0.92f
) {
    val silhouette = remember(slug) { silhouetteForConsoleSlug(slug) }
    val palette = remember(accentColor, alpha) { buildHardwarePalette(accentColor, alpha) }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val s = minOf(w, h)
        val stroke = (s * 0.018f).coerceIn(0.9f, 2.2f)
        val cx = w * 0.5f
        val cy = h * 0.5f

        when (silhouette) {
            ConsoleHardwareSilhouette.NDS -> drawNds(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.N3DS -> drawN3ds(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.GB -> drawGameBoy(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.GBC -> drawGameBoyColor(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.GBA -> drawGba(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.SWITCH -> drawSwitch(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.WIIU -> drawWiiU(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.NES -> drawNes(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.SNES -> drawSnes(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.N64 -> drawN64(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.GC -> drawGameCube(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.WII -> drawWii(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.PSX -> drawPsx(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.PS2 -> drawPs2(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.PS3 -> drawPs3(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.PS4 -> drawPs4(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.PSP -> drawPsp(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.PSVITA -> drawPsVita(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.XBOX -> drawXbox(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.XBOX360 -> drawXbox360(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.MD -> drawMegaDrive(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.SATURN -> drawSaturn(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.DC -> drawDreamcast(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.ARCADE -> drawArcade(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.PICO8 -> drawPico8(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.SCUMMVM -> drawScummVm(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.FLASH -> drawFlash(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.KIRIKIRI -> drawKiriKiri(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.ANDROID -> drawAndroid(cx, cy, s, palette, stroke)
            ConsoleHardwareSilhouette.GENERIC -> drawGenericPad(cx, cy, s, palette, stroke)
        }
    }
}

// ── Studio Lighting & Machined Industrial Primitives ────────────────────────

private fun DrawScope.drawStudioStage(
    cx: Float,
    cy: Float,
    s: Float,
    palette: HardwarePalette,
    shadowWidthRatio: Float = 0.72f,
    shadowYOffsetRatio: Float = 0.42f
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.ambientGlow, palette.ambientGlow.copy(alpha = 0f)),
            center = Offset(cx, cy - s * 0.04f),
            radius = s * 0.56f
        ),
        radius = s * 0.56f,
        center = Offset(cx, cy - s * 0.04f)
    )
    val sw = s * shadowWidthRatio
    val sh = s * 0.11f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.dropShadow, Color.Transparent),
            center = Offset(cx, cy + s * shadowYOffsetRatio),
            radius = sw * 0.52f
        ),
        topLeft = Offset(cx - sw * 0.5f, cy + s * shadowYOffsetRatio - sh * 0.5f),
        size = Size(sw, sh)
    )
}

private fun DrawScope.drawMachinedRoundRect(
    topLeft: Offset,
    size: Size,
    cornerRadius: CornerRadius,
    fillBrush: Brush,
    palette: HardwarePalette,
    stroke: Float,
    topSheen: Boolean = true
) {
    drawRoundRect(fillBrush, topLeft, size, cornerRadius)
    if (topSheen) {
        val inset = stroke * 1.15f
        val innerR = CornerRadius((cornerRadius.x - inset).coerceAtLeast(1f), (cornerRadius.y - inset).coerceAtLeast(1f))
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.14f * palette.alpha), Color.Transparent),
                startY = topLeft.y + inset,
                endY = topLeft.y + size.height * 0.42f
            ),
            topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
            size = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height * 0.40f).coerceAtLeast(1f)),
            cornerRadius = innerR
        )
    }
    drawRoundRect(
        brush = palette.rimBrush,
        topLeft = topLeft,
        size = size,
        cornerRadius = cornerRadius,
        style = Stroke(width = stroke)
    )
}

private fun DrawScope.drawMachinedPath(
    path: Path,
    fillBrush: Brush,
    palette: HardwarePalette,
    stroke: Float,
    topHighlightBrush: Brush? = null
) {
    drawPath(path, fillBrush)
    if (topHighlightBrush != null) {
        drawPath(path, topHighlightBrush)
    }
    drawPath(
        path = path,
        brush = palette.rimBrush,
        style = Stroke(width = stroke, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawRecessedScreen(
    topLeft: Offset,
    size: Size,
    bezelPad: Float,
    cornerR: Float,
    palette: HardwarePalette,
    stroke: Float,
    glowTop: Color = palette.screenTop,
    glowBot: Color = palette.screenBot,
    scanlines: Boolean = false
) {
    drawRoundRect(palette.bezel, topLeft, size, CornerRadius(cornerR))
    drawRoundRect(
        color = Color.White.copy(alpha = 0.08f * palette.alpha),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(cornerR),
        style = Stroke(stroke * 0.65f)
    )
    val lcdTL = Offset(topLeft.x + bezelPad, topLeft.y + bezelPad)
    val lcdSize = Size(
        (size.width - bezelPad * 2f).coerceAtLeast(2f),
        (size.height - bezelPad * 2f).coerceAtLeast(2f)
    )
    val lcdR = (cornerR - bezelPad * 0.45f).coerceAtLeast(1.5f)
    val lcdClip = Path().apply {
        addRoundRect(RoundRect(Rect(lcdTL, lcdSize), CornerRadius(lcdR)))
    }
    clipPath(lcdClip) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(glowTop, glowBot),
                start = lcdTL,
                end = Offset(lcdTL.x + lcdSize.width, lcdTL.y + lcdSize.height)
            ),
            topLeft = lcdTL,
            size = lcdSize
        )
        if (scanlines) {
            var y = lcdTL.y + 3f
            val step = (lcdSize.height / 7f).coerceAtLeast(2.5f)
            while (y < lcdTL.y + lcdSize.height) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.16f * palette.alpha),
                    start = Offset(lcdTL.x, y),
                    end = Offset(lcdTL.x + lcdSize.width, y),
                    strokeWidth = (stroke * 0.35f).coerceAtLeast(0.6f)
                )
                y += step
            }
        }
        // Tempered glass 45-degree reflection slash
        val sheen = Path().apply {
            moveTo(lcdTL.x + lcdSize.width * 0.10f, lcdTL.y)
            lineTo(lcdTL.x + lcdSize.width * 0.46f, lcdTL.y)
            lineTo(lcdTL.x + lcdSize.width * 0.18f, lcdTL.y + lcdSize.height)
            lineTo(lcdTL.x - lcdSize.width * 0.04f, lcdTL.y + lcdSize.height)
            close()
        }
        drawPath(
            sheen,
            Brush.verticalGradient(
                colors = listOf(palette.sheenTop, palette.sheenMid, Color.Transparent),
                startY = lcdTL.y,
                endY = lcdTL.y + lcdSize.height
            )
        )
        val thinSheen = Path().apply {
            moveTo(lcdTL.x + lcdSize.width * 0.56f, lcdTL.y)
            lineTo(lcdTL.x + lcdSize.width * 0.65f, lcdTL.y)
            lineTo(lcdTL.x + lcdSize.width * 0.37f, lcdTL.y + lcdSize.height)
            lineTo(lcdTL.x + lcdSize.width * 0.28f, lcdTL.y + lcdSize.height)
            close()
        }
        drawPath(thinSheen, Color.White.copy(alpha = 0.09f * palette.alpha))
    }
    drawRoundRect(
        color = palette.accent.copy(alpha = 0.28f * palette.alpha),
        topLeft = lcdTL,
        size = lcdSize,
        cornerRadius = CornerRadius(lcdR),
        style = Stroke(stroke * 0.5f)
    )
}

private fun DrawScope.drawSculptedDpad(
    center: Offset,
    arm: Float,
    palette: HardwarePalette
) {
    drawCircle(palette.well, radius = arm * 1.16f, center = center)
    val thick = arm * 0.62f
    val capBrush = Brush.linearGradient(
        colors = listOf(palette.capHi, palette.capLo),
        start = Offset(center.x - arm, center.y - arm),
        end = Offset(center.x + arm, center.y + arm)
    )
    drawRoundRect(
        brush = capBrush,
        topLeft = Offset(center.x - arm, center.y - thick * 0.5f),
        size = Size(arm * 2f, thick),
        cornerRadius = CornerRadius(thick * 0.24f)
    )
    drawRoundRect(
        brush = capBrush,
        topLeft = Offset(center.x - thick * 0.5f, center.y - arm),
        size = Size(thick, arm * 2f),
        cornerRadius = CornerRadius(thick * 0.24f)
    )
    // Top catch-light ticks
    drawLine(
        color = palette.specWhite.copy(alpha = 0.36f * palette.alpha),
        start = Offset(center.x - arm * 0.72f, center.y - thick * 0.36f),
        end = Offset(center.x + arm * 0.72f, center.y - thick * 0.36f),
        strokeWidth = (arm * 0.08f).coerceAtLeast(0.6f),
        cap = StrokeCap.Round
    )
    // Concave center pivot dimple
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.45f * palette.alpha), Color.Transparent),
            center = center,
            radius = thick * 0.40f
        ),
        radius = thick * 0.36f,
        center = center
    )
}

private fun DrawScope.drawDomedStick(
    center: Offset,
    radius: Float,
    palette: HardwarePalette
) {
    drawCircle(palette.well, radius = radius * 1.24f, center = center)
    drawCircle(
        color = Color.White.copy(alpha = 0.14f * palette.alpha),
        radius = radius * 1.20f,
        center = center,
        style = Stroke((radius * 0.12f).coerceAtLeast(0.6f))
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.capHi, palette.capLo, Color(0xFF141925).copy(alpha = palette.alpha)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.28f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = palette.specWhite.copy(alpha = 0.34f * palette.alpha),
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f)
    )
}

private fun DrawScope.drawTactileButton(
    center: Offset,
    radius: Float,
    fillColor: Color,
    palette: HardwarePalette
) {
    drawCircle(palette.well, radius = radius * 1.22f, center = center)
    val hi = lerp(fillColor, Color.White, 0.32f).copy(alpha = 0.96f * palette.alpha)
    val lo = lerp(fillColor, Color.Black, 0.42f).copy(alpha = 0.96f * palette.alpha)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(hi, fillColor.copy(alpha = 0.95f * palette.alpha), lo),
            center = Offset(center.x - radius * 0.26f, center.y - radius * 0.28f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = palette.specWhite.copy(alpha = 0.46f * palette.alpha),
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
    )
}

private fun DrawScope.drawFaceButtonCluster(
    center: Offset,
    spread: Float,
    palette: HardwarePalette,
    tintTop: Color = palette.capHi,
    tintRight: Color = palette.capHi,
    tintBottom: Color = palette.capHi,
    tintLeft: Color = palette.capHi
) {
    val r = spread * 0.33f
    drawTactileButton(Offset(center.x, center.y - spread), r, tintTop, palette)
    drawTactileButton(Offset(center.x + spread, center.y), r, tintRight, palette)
    drawTactileButton(Offset(center.x, center.y + spread), r, tintBottom, palette)
    drawTactileButton(Offset(center.x - spread, center.y), r, tintLeft, palette)
}

private fun DrawScope.drawStatusLed(
    center: Offset,
    radius: Float,
    ledColor: Color,
    alpha: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(ledColor.copy(alpha = 0.72f * alpha), Color.Transparent),
            center = center,
            radius = radius * 3.2f
        ),
        radius = radius * 3.2f,
        center = center
    )
    drawCircle(ledColor.copy(alpha = 0.98f * alpha), radius = radius, center = center)
    drawCircle(Color.White.copy(alpha = 0.75f * alpha), radius = radius * 0.42f, center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f))
}

private fun DrawScope.drawMicroVents(
    start: Offset,
    end: Offset,
    count: Int,
    stepOffset: Offset,
    color: Color,
    strokeWidth: Float
) {
    for (i in 0 until count) {
        val dx = stepOffset.x * i
        val dy = stepOffset.y * i
        drawLine(
            color = color,
            start = Offset(start.x + dx, start.y + dy),
            end = Offset(end.x + dx, end.y + dy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSpeakerDots(
    center: Offset,
    cols: Int,
    rows: Int,
    spacing: Float,
    dotRadius: Float,
    color: Color
) {
    val startX = center.x - (cols - 1) * spacing * 0.5f
    val startY = center.y - (rows - 1) * spacing * 0.5f
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            drawCircle(color, dotRadius, Offset(startX + c * spacing, startY + r * spacing))
        }
    }
}

// ── Nintendo Handhelds ──────────────────────────────────────────────────────

private fun DrawScope.drawNds(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.78f, shadowYOffsetRatio = 0.41f)
    val bw = s * 0.76f
    val halfH = s * 0.34f
    val hingeH = s * 0.068f
    val r = CornerRadius(s * 0.075f)
    val left = cx - bw * 0.5f
    val topY = cy - halfH - hingeH * 0.48f
    val botY = cy + hingeH * 0.48f

    // Upper DS Lite clamshell
    drawMachinedRoundRect(Offset(left, topY), Size(bw, halfH), r, p.chassisBrush, p, stroke)
    val usW = bw * 0.62f
    val usH = halfH * 0.74f
    drawRecessedScreen(
        topLeft = Offset(cx - usW * 0.5f, topY + (halfH - usH) * 0.5f),
        size = Size(usW, usH),
        bezelPad = s * 0.018f,
        cornerR = s * 0.024f,
        palette = p,
        stroke = stroke
    )
    // Dual 3x2 speaker clusters
    val spkColor = p.well.copy(alpha = 0.90f * p.alpha)
    drawSpeakerDots(Offset(left + bw * 0.105f, topY + halfH * 0.52f), 2, 3, s * 0.026f, s * 0.0085f, spkColor)
    drawSpeakerDots(Offset(left + bw * 0.895f, topY + halfH * 0.52f), 2, 3, s * 0.026f, s * 0.0085f, spkColor)

    // Metallic cylinder hinge bar
    val hingeY = cy - hingeH * 0.42f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.chromeLo, p.chromeHi, p.chromeMid, p.seam)),
        topLeft = Offset(left + s * 0.012f, hingeY),
        size = Size(bw - s * 0.024f, hingeH * 0.84f),
        cornerRadius = CornerRadius(hingeH * 0.45f)
    )
    drawRoundRect(p.seam, Offset(left + bw * 0.12f, hingeY), Size(stroke * 0.9f, hingeH * 0.84f))
    drawRoundRect(p.seam, Offset(left + bw * 0.88f, hingeY), Size(stroke * 0.9f, hingeH * 0.84f))
    drawStatusLed(Offset(left + bw * 0.92f, cy), s * 0.012f, Color(0xFF34D399), p.alpha)

    // Lower deck
    drawMachinedRoundRect(Offset(left, botY), Size(bw, halfH), r, p.chassisBrush, p, stroke)
    val bsW = bw * 0.46f
    val bsH = halfH * 0.76f
    drawRecessedScreen(
        topLeft = Offset(cx - bsW * 0.5f, botY + (halfH - bsH) * 0.5f),
        size = Size(bsW, bsH),
        bezelPad = s * 0.015f,
        cornerR = s * 0.02f,
        palette = p,
        stroke = stroke
    )
    drawSculptedDpad(Offset(left + bw * 0.145f, botY + halfH * 0.48f), s * 0.056f, p)
    drawFaceButtonCluster(
        center = Offset(left + bw * 0.855f, botY + halfH * 0.43f),
        spread = s * 0.048f,
        palette = p
    )
    // Start / Select slanted micro buttons
    drawRoundRect(p.capHi, Offset(left + bw * 0.77f, botY + halfH * 0.74f), Size(s * 0.045f, s * 0.014f), CornerRadius(s * 0.007f))
    drawRoundRect(p.capHi, Offset(left + bw * 0.84f, botY + halfH * 0.74f), Size(s * 0.045f, s * 0.014f), CornerRadius(s * 0.007f))
}

private fun DrawScope.drawN3ds(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.86f, shadowYOffsetRatio = 0.42f)
    val bw = s * 0.86f
    val halfH = s * 0.35f
    val hingeH = s * 0.058f
    val r = CornerRadius(s * 0.08f)
    val left = cx - bw * 0.5f
    val topY = cy - halfH - hingeH * 0.45f
    val botY = cy + hingeH * 0.45f

    // Upper stereoscopic XL lid
    drawMachinedRoundRect(Offset(left, topY), Size(bw, halfH), r, p.chassisBrush, p, stroke)
    val usW = bw * 0.72f
    val usH = halfH * 0.74f
    drawRecessedScreen(
        topLeft = Offset(cx - usW * 0.5f, topY + (halfH - usH) * 0.52f),
        size = Size(usW, usH),
        bezelPad = s * 0.018f,
        cornerR = s * 0.022f,
        palette = p,
        stroke = stroke
    )
    // Inner camera dot & 3D slider
    drawCircle(p.well, s * 0.014f, Offset(cx, topY + s * 0.024f))
    drawCircle(p.accent.copy(alpha = 0.65f * p.alpha), s * 0.006f, Offset(cx, topY + s * 0.024f))
    drawRoundRect(p.capHi, Offset(left + bw * 0.90f, topY + halfH * 0.32f), Size(s * 0.022f, s * 0.068f), CornerRadius(s * 0.011f))
    drawSpeakerDots(Offset(left + bw * 0.078f, topY + halfH * 0.52f), 2, 3, s * 0.024f, s * 0.008f, p.well)

    // Seamless satin hinge
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(p.chromeLo, p.chromeHi, p.seam)),
        topLeft = Offset(left + s * 0.015f, cy - hingeH * 0.38f),
        size = Size(bw - s * 0.03f, hingeH * 0.76f),
        cornerRadius = CornerRadius(hingeH * 0.4f)
    )
    drawStatusLed(Offset(left + bw * 0.90f, cy), s * 0.011f, Color(0xFF38BDF8), p.alpha)

    // Lower deck (slightly tapered visual cue)
    drawMachinedRoundRect(Offset(left + bw * 0.02f, botY), Size(bw * 0.96f, halfH), r, p.chassisBrush, p, stroke)
    val bsW = bw * 0.46f
    val bsH = halfH * 0.72f
    drawRecessedScreen(
        topLeft = Offset(cx - bsW * 0.5f, botY + halfH * 0.11f),
        size = Size(bsW, bsH),
        bezelPad = s * 0.015f,
        cornerR = s * 0.02f,
        palette = p,
        stroke = stroke
    )
    // Prominent Circle Pad above D-Pad
    drawDomedStick(Offset(left + bw * 0.135f, botY + halfH * 0.31f), s * 0.044f, p)
    drawSculptedDpad(Offset(left + bw * 0.135f, botY + halfH * 0.69f), s * 0.046f, p)
    // C-Stick nub + Super Famicom colored ABXY
    drawDomedStick(Offset(left + bw * 0.80f, botY + halfH * 0.25f), s * 0.022f, p)
    drawFaceButtonCluster(
        center = Offset(left + bw * 0.86f, botY + halfH * 0.56f),
        spread = s * 0.046f,
        palette = p,
        tintTop = Color(0xFF3B82F6),
        tintRight = Color(0xFFEF4444),
        tintBottom = Color(0xFFF59E0B),
        tintLeft = Color(0xFF22C55E)
    )
    // Bottom Home bar
    drawRoundRect(p.capHi, Offset(cx - s * 0.06f, botY + halfH * 0.89f), Size(s * 0.12f, s * 0.018f), CornerRadius(s * 0.009f))
}

private fun DrawScope.drawGameBoy(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.56f, shadowYOffsetRatio = 0.44f)
    val bw = s * 0.54f
    val bh = s * 0.86f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f
    val ch = s * 0.13f
    val r = s * 0.055f

    // DMG-01 silhouette with iconic chamfered/curved bottom-right corner
    val body = Path().apply {
        moveTo(left + r, top)
        lineTo(left + bw - r, top)
        quadraticTo(left + bw, top, left + bw, top + r)
        lineTo(left + bw, top + bh - ch)
        quadraticTo(left + bw, top + bh, left + bw - ch, top + bh)
        lineTo(left + r, top + bh)
        quadraticTo(left, top + bh, left, top + bh - r)
        lineTo(left, top + r)
        quadraticTo(left, top, left + r, top)
        close()
    }
    drawMachinedPath(body, p.chassisBrush, p, stroke)

    // Upper bezel seam lines
    drawLine(p.seam, Offset(left, top + bh * 0.07f), Offset(left + bw, top + bh * 0.07f), stroke * 0.7f)
    drawLine(p.seam, Offset(left + bw * 0.14f, top), Offset(left + bw * 0.14f, top + bh * 0.07f), stroke * 0.6f)
    drawLine(p.seam, Offset(left + bw * 0.86f, top), Offset(left + bw * 0.86f, top + bh * 0.07f), stroke * 0.6f)

    // Iconic inset slate screen lens
    val lensTL = Offset(left + bw * 0.10f, top + bh * 0.115f)
    val lensW = bw * 0.80f
    val lensH = bh * 0.36f
    drawRoundRect(Color(0xFF1F2633).copy(alpha = p.alpha), lensTL, Size(lensW, lensH), CornerRadius(s * 0.03f))
    // Dual classic stripe accent above LCD
    drawLine(Color(0xFFEF4444).copy(alpha = 0.75f * p.alpha), Offset(lensTL.x + s * 0.025f, lensTL.y + s * 0.024f), Offset(lensTL.x + lensW - s * 0.025f, lensTL.y + s * 0.024f), stroke * 0.7f)
    drawLine(Color(0xFF3B82F6).copy(alpha = 0.75f * p.alpha), Offset(lensTL.x + s * 0.025f, lensTL.y + s * 0.038f), Offset(lensTL.x + lensW - s * 0.025f, lensTL.y + s * 0.038f), stroke * 0.7f)
    drawStatusLed(Offset(lensTL.x + s * 0.032f, lensTL.y + lensH * 0.45f), s * 0.013f, Color(0xFFEF4444), p.alpha)

    // Classic dot-matrix LCD with olive-emerald tint
    drawRecessedScreen(
        topLeft = Offset(lensTL.x + lensW * 0.16f, lensTL.y + lensH * 0.19f),
        size = Size(lensW * 0.68f, lensH * 0.68f),
        bezelPad = s * 0.008f,
        cornerR = s * 0.014f,
        palette = p,
        stroke = stroke,
        glowTop = lerp(Color(0xFF84CC16), p.accent, 0.35f).copy(alpha = 0.62f * p.alpha),
        glowBot = lerp(Color(0xFF1E3A1E), p.screenBot, 0.45f).copy(alpha = 0.92f * p.alpha)
    )

    // Controls
    drawSculptedDpad(Offset(left + bw * 0.27f, top + bh * 0.65f), s * 0.064f, p)
    val mag = Color(0xFFBE185D)
    drawTactileButton(Offset(left + bw * 0.80f, top + bh * 0.61f), s * 0.036f, mag, p)
    drawTactileButton(Offset(left + bw * 0.64f, top + bh * 0.69f), s * 0.036f, mag, p)

    // Slanted rubber Select / Start pills
    rotate(-22f, Offset(cx - s * 0.065f, top + bh * 0.82f)) {
        drawRoundRect(p.capLo, Offset(cx - s * 0.095f, top + bh * 0.81f), Size(s * 0.06f, s * 0.02f), CornerRadius(s * 0.01f))
    }
    rotate(-22f, Offset(cx + s * 0.035f, top + bh * 0.82f)) {
        drawRoundRect(p.capLo, Offset(cx + s * 0.005f, top + bh * 0.81f), Size(s * 0.06f, s * 0.02f), CornerRadius(s * 0.01f))
    }
    // 5 diagonal speaker grilles
    drawMicroVents(
        start = Offset(left + bw * 0.60f, top + bh * 0.855f),
        end = Offset(left + bw * 0.66f, top + bh * 0.925f),
        count = 5,
        stepOffset = Offset(s * 0.028f, 0f),
        color = p.seam,
        strokeWidth = (s * 0.013f).coerceAtLeast(1f)
    )
}

private fun DrawScope.drawGameBoyColor(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.54f, shadowYOffsetRatio = 0.44f)
    val bw = s * 0.52f
    val bh = s * 0.84f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f
    val r = s * 0.075f

    // Curved ergonomic GBC lower chin
    val body = Path().apply {
        moveTo(left + r, top)
        lineTo(left + bw - r, top)
        quadraticTo(left + bw, top, left + bw, top + r)
        lineTo(left + bw, top + bh * 0.82f)
        quadraticTo(left + bw, top + bh * 0.98f, cx, top + bh)
        quadraticTo(left, top + bh * 0.98f, left, top + bh * 0.82f)
        lineTo(left, top + r)
        quadraticTo(left, top, left + r, top)
        close()
    }
    val gbcBrush = Brush.linearGradient(
        listOf(lerp(p.shellHi, p.accent, 0.24f), lerp(p.shellMid, p.accent, 0.14f), p.shellLo)
    )
    drawMachinedPath(body, gbcBrush, p, stroke)

    // Bezel with curved lower lip
    val lensTL = Offset(left + bw * 0.10f, top + bh * 0.085f)
    val lensW = bw * 0.80f
    val lensH = bh * 0.39f
    drawRecessedScreen(
        topLeft = lensTL,
        size = Size(lensW, lensH),
        bezelPad = s * 0.042f,
        cornerR = s * 0.045f,
        palette = p,
        stroke = stroke,
        glowTop = lerp(p.accent, Color(0xFF38BDF8), 0.35f).copy(alpha = 0.72f * p.alpha),
        glowBot = p.screenBot
    )
    drawStatusLed(Offset(lensTL.x + s * 0.022f, lensTL.y + lensH * 0.42f), s * 0.012f, Color(0xFFEF4444), p.alpha)

    drawSculptedDpad(Offset(left + bw * 0.26f, top + bh * 0.64f), s * 0.062f, p)
    drawTactileButton(Offset(left + bw * 0.79f, top + bh * 0.595f), s * 0.036f, p.capHi, p)
    drawTactileButton(Offset(left + bw * 0.62f, top + bh * 0.665f), s * 0.036f, p.capHi, p)

    drawRoundRect(p.capLo, Offset(cx - s * 0.085f, top + bh * 0.80f), Size(s * 0.065f, s * 0.02f), CornerRadius(s * 0.01f))
    drawRoundRect(p.capLo, Offset(cx + s * 0.02f, top + bh * 0.80f), Size(s * 0.065f, s * 0.02f), CornerRadius(s * 0.01f))
    drawSpeakerDots(Offset(left + bw * 0.74f, top + bh * 0.86f), 4, 3, s * 0.022f, s * 0.007f, p.seam)
}

private fun DrawScope.drawGba(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.88f, shadowYOffsetRatio = 0.31f)
    val bw = s * 0.94f
    val bh = s * 0.49f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    // Sculpted L/R shoulder bumpers protruding slightly above
    val lBumper = Path().apply {
        moveTo(left + bw * 0.08f, top + bh * 0.14f)
        quadraticTo(left + bw * 0.18f, top - s * 0.028f, left + bw * 0.29f, top + bh * 0.06f)
        lineTo(left + bw * 0.28f, top + bh * 0.22f)
        lineTo(left + bw * 0.08f, top + bh * 0.22f)
        close()
    }
    val rBumper = Path().apply {
        moveTo(left + bw * 0.92f, top + bh * 0.14f)
        quadraticTo(left + bw * 0.82f, top - s * 0.028f, left + bw * 0.71f, top + bh * 0.06f)
        lineTo(left + bw * 0.72f, top + bh * 0.22f)
        lineTo(left + bw * 0.92f, top + bh * 0.22f)
        close()
    }
    drawMachinedPath(lBumper, p.satinBrush, p, stroke * 0.85f)
    drawMachinedPath(rBumper, p.satinBrush, p, stroke * 0.85f)

    // AGB-001 ergonomic Bezier curved body
    val body = Path().apply {
        moveTo(cx - bw * 0.26f, top + bh * 0.04f)
        lineTo(cx + bw * 0.26f, top + bh * 0.04f)
        cubicTo(left + bw * 0.94f, top + bh * 0.02f, left + bw * 1.03f, cy - bh * 0.05f, left + bw * 0.98f, cy + bh * 0.24f)
        cubicTo(left + bw * 0.95f, top + bh * 0.98f, left + bw * 0.78f, top + bh * 1.02f, cx + bw * 0.18f, top + bh * 0.96f)
        lineTo(cx - bw * 0.18f, top + bh * 0.96f)
        cubicTo(left + bw * 0.22f, top + bh * 1.02f, left + bw * 0.05f, top + bh * 0.98f, left + bw * 0.02f, cy + bh * 0.24f)
        cubicTo(left - bw * 0.03f, cy - bh * 0.05f, left + bw * 0.06f, top + bh * 0.02f, cx - bw * 0.26f, top + bh * 0.04f)
        close()
    }
    drawMachinedPath(body, p.chassisBrush, p, stroke)

    // Center curved-side LCD screen
    val scrW = bw * 0.50f
    val scrH = bh * 0.72f
    drawRecessedScreen(
        topLeft = Offset(cx - scrW * 0.5f, top + bh * 0.14f),
        size = Size(scrW, scrH),
        bezelPad = s * 0.030f,
        cornerR = s * 0.036f,
        palette = p,
        stroke = stroke
    )
    drawSculptedDpad(Offset(left + bw * 0.145f, cy - bh * 0.04f), s * 0.062f, p)
    drawStatusLed(Offset(left + bw * 0.76f, top + bh * 0.24f), s * 0.011f, Color(0xFF34D399), p.alpha)
    drawTactileButton(Offset(left + bw * 0.895f, cy - bh * 0.08f), s * 0.034f, p.capHi, p)
    drawTactileButton(Offset(left + bw * 0.805f, cy + bh * 0.04f), s * 0.034f, p.capHi, p)
    drawSpeakerDots(Offset(left + bw * 0.82f, top + bh * 0.76f), 4, 2, s * 0.020f, s * 0.006f, p.seam)
}

private fun DrawScope.drawSwitch(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.90f, shadowYOffsetRatio = 0.29f)
    val bw = s * 0.96f
    val bh = s * 0.43f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f
    val joyW = bw * 0.165f
    val railGap = s * 0.010f
    val joyR = s * 0.088f

    // Left Joy-Con (cool cyan-tinted obsidian)
    val lJoyPath = Path().apply {
        moveTo(left + joyR, top)
        lineTo(left + joyW, top)
        lineTo(left + joyW, top + bh)
        lineTo(left + joyR, top + bh)
        quadraticTo(left, top + bh, left, top + bh - joyR)
        lineTo(left, top + joyR)
        quadraticTo(left, top, left + joyR, top)
        close()
    }
    val lBrush = Brush.verticalGradient(
        listOf(lerp(Color(0xFF0EA5E9), p.shellHi, 0.45f).copy(alpha = 0.96f * p.alpha), lerp(Color(0xFF0369A1), p.shellLo, 0.42f).copy(alpha = 0.98f * p.alpha))
    )
    drawMachinedPath(lJoyPath, lBrush, p, stroke)
    drawDomedStick(Offset(left + joyW * 0.52f, top + bh * 0.30f), s * 0.036f, p)
    drawFaceButtonCluster(Offset(left + joyW * 0.52f, top + bh * 0.65f), s * 0.034f, p)
    drawRoundRect(p.capLo, Offset(left + joyW * 0.62f, top + bh * 0.85f), Size(s * 0.022f, s * 0.022f), CornerRadius(s * 0.004f))

    // Right Joy-Con (warm crimson-tinted obsidian)
    val rLeft = left + bw - joyW
    val rJoyPath = Path().apply {
        moveTo(rLeft, top)
        lineTo(rLeft + joyW - joyR, top)
        quadraticTo(rLeft + joyW, top, rLeft + joyW, top + joyR)
        lineTo(rLeft + joyW, top + bh - joyR)
        quadraticTo(rLeft + joyW, top + bh, rLeft + joyW - joyR, top + bh)
        lineTo(rLeft, top + bh)
        close()
    }
    val rBrush = Brush.verticalGradient(
        listOf(lerp(Color(0xFFEF4444), p.shellHi, 0.45f).copy(alpha = 0.96f * p.alpha), lerp(Color(0xFF991B1B), p.shellLo, 0.42f).copy(alpha = 0.98f * p.alpha))
    )
    drawMachinedPath(rJoyPath, rBrush, p, stroke)
    drawFaceButtonCluster(Offset(rLeft + joyW * 0.48f, top + bh * 0.33f), s * 0.034f, p)
    drawDomedStick(Offset(rLeft + joyW * 0.48f, top + bh * 0.68f), s * 0.036f, p)
    drawCircle(p.capLo, s * 0.014f, Offset(rLeft + joyW * 0.36f, top + bh * 0.86f))

    // Dark mechanical rails + OLED tablet
    val tabLeft = left + joyW + railGap
    val tabW = bw - joyW * 2f - railGap * 2f
    drawMachinedRoundRect(Offset(tabLeft, top), Size(tabW, bh), CornerRadius(s * 0.022f), p.chassisBrush, p, stroke)
    drawRecessedScreen(
        topLeft = Offset(tabLeft + s * 0.018f, top + s * 0.018f),
        size = Size(tabW - s * 0.036f, bh - s * 0.036f),
        bezelPad = s * 0.016f,
        cornerR = s * 0.016f,
        palette = p,
        stroke = stroke
    )
}

private fun DrawScope.drawWiiU(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.90f, shadowYOffsetRatio = 0.32f)
    val bw = s * 0.96f
    val bh = s * 0.49f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    drawMachinedRoundRect(Offset(left, top), Size(bw, bh), CornerRadius(s * 0.115f), p.chassisBrush, p, stroke)
    val scrW = bw * 0.50f
    val scrH = bh * 0.66f
    drawRecessedScreen(
        topLeft = Offset(cx - scrW * 0.5f, top + bh * 0.15f),
        size = Size(scrW, scrH),
        bezelPad = s * 0.02f,
        cornerR = s * 0.026f,
        palette = p,
        stroke = stroke
    )
    // Sensor bar dot above screen
    drawCircle(p.well, s * 0.013f, Offset(cx, top + bh * 0.075f))
    // Dual elevated sticks + lower D-pad & ABXY
    drawDomedStick(Offset(left + bw * 0.125f, top + bh * 0.29f), s * 0.038f, p)
    drawSculptedDpad(Offset(left + bw * 0.135f, top + bh * 0.63f), s * 0.044f, p)
    drawDomedStick(Offset(left + bw * 0.875f, top + bh * 0.29f), s * 0.038f, p)
    drawFaceButtonCluster(Offset(left + bw * 0.865f, top + bh * 0.61f), s * 0.039f, p)
    // Iconic glowing Home ring
    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.72f * p.alpha), s * 0.026f, Offset(cx, top + bh * 0.89f), style = Stroke(stroke * 1.1f))
    drawCircle(p.capLo, s * 0.019f, Offset(cx, top + bh * 0.89f))
    drawSpeakerDots(Offset(left + bw * 0.21f, top + bh * 0.85f), 3, 1, s * 0.016f, s * 0.005f, p.seam)
    drawSpeakerDots(Offset(left + bw * 0.79f, top + bh * 0.85f), 3, 1, s * 0.016f, s * 0.005f, p.seam)
}

// ── Nintendo Home Consoles ──────────────────────────────────────────────────

private fun DrawScope.drawNes(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.86f, shadowYOffsetRatio = 0.29f)
    val bw = s * 0.90f
    val bh = s * 0.42f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    // Cord stub cue top center
    drawRoundRect(p.well, Offset(cx - s * 0.03f, top - s * 0.035f), Size(s * 0.06f, s * 0.04f), CornerRadius(s * 0.01f))
    // Outer shell
    drawMachinedRoundRect(Offset(left, top), Size(bw, bh), CornerRadius(s * 0.035f), p.satinBrush, p, stroke)
    // Dark recessed NES-001 faceplate
    val fpTL = Offset(left + s * 0.028f, top + s * 0.046f)
    val fpSize = Size(bw - s * 0.056f, bh - s * 0.074f)
    drawRoundRect(Color(0xFF151923).copy(alpha = 0.98f * p.alpha), fpTL, fpSize, CornerRadius(s * 0.018f))

    // Iconic horizontal stripe bars above Select/Start pod
    val midX = left + bw * 0.34f
    val midW = bw * 0.24f
    for (i in 0..3) {
        val barY = fpTL.y + fpSize.height * (0.06f + i * 0.10f)
        val col = if (i == 3) Color(0xFFDC2626).copy(alpha = 0.72f * p.alpha) else p.satinHi.copy(alpha = 0.55f * p.alpha)
        drawRoundRect(col, Offset(midX, barY), Size(midW, fpSize.height * 0.075f), CornerRadius(s * 0.008f))
    }
    // Select / Start rubber pills inside light recess
    drawRoundRect(Color(0xFF475569).copy(alpha = 0.85f * p.alpha), Offset(midX, fpTL.y + fpSize.height * 0.52f), Size(midW, fpSize.height * 0.28f), CornerRadius(s * 0.014f))
    drawRoundRect(p.well, Offset(midX + midW * 0.12f, fpTL.y + fpSize.height * 0.61f), Size(midW * 0.32f, fpSize.height * 0.10f), CornerRadius(s * 0.01f))
    drawRoundRect(p.well, Offset(midX + midW * 0.56f, fpTL.y + fpSize.height * 0.61f), Size(midW * 0.32f, fpSize.height * 0.10f), CornerRadius(s * 0.01f))

    drawSculptedDpad(Offset(left + bw * 0.17f, cy + s * 0.01f), s * 0.076f, p)

    // Twin iconic square-framed crimson B / A buttons
    val sqSize = s * 0.118f
    val bX = left + bw * 0.635f
    val aX = left + bw * 0.79f
    val sqY = cy - sqSize * 0.38f
    val crimson = Color(0xFFDC2626)
    drawRoundRect(p.satinHi.copy(alpha = 0.6f * p.alpha), Offset(bX, sqY), Size(sqSize, sqSize), CornerRadius(s * 0.018f))
    drawRoundRect(p.satinHi.copy(alpha = 0.6f * p.alpha), Offset(aX, sqY), Size(sqSize, sqSize), CornerRadius(s * 0.018f))
    drawTactileButton(Offset(bX + sqSize * 0.5f, sqY + sqSize * 0.5f), s * 0.044f, crimson, p)
    drawTactileButton(Offset(aX + sqSize * 0.5f, sqY + sqSize * 0.5f), s * 0.044f, crimson, p)
}

private fun DrawScope.drawSnes(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.88f, shadowYOffsetRatio = 0.30f)
    val bw = s * 0.92f
    val bh = s * 0.44f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    // L / R shoulder bumpers
    drawRoundRect(p.capLo, Offset(left + bw * 0.12f, top - s * 0.018f), Size(bw * 0.22f, s * 0.05f), CornerRadius(s * 0.025f))
    drawRoundRect(p.capLo, Offset(left + bw * 0.66f, top - s * 0.018f), Size(bw * 0.22f, s * 0.05f), CornerRadius(s * 0.025f))

    // Classic dual-lobe dogbone Bezier outline
    val body = Path().apply {
        moveTo(cx - bw * 0.22f, top + bh * 0.04f)
        lineTo(cx + bw * 0.22f, top + bh * 0.04f)
        cubicTo(left + bw * 1.03f, top, left + bw * 1.04f, top + bh, cx + bw * 0.22f, top + bh * 0.96f)
        quadraticTo(cx, top + bh * 0.82f, cx - bw * 0.22f, top + bh * 0.96f)
        cubicTo(left - bw * 0.04f, top + bh, left - bw * 0.03f, top, cx - bw * 0.22f, top + bh * 0.04f)
        close()
    }
    drawMachinedPath(body, p.chassisBrush, p, stroke)

    // Left D-pad circular recess
    drawCircle(p.satinLo, s * 0.155f, Offset(left + bw * 0.22f, cy + s * 0.01f))
    drawSculptedDpad(Offset(left + bw * 0.22f, cy + s * 0.01f), s * 0.072f, p)

    // Right circular button pod with angled Super Famicom colors
    val podC = Offset(left + bw * 0.775f, cy + s * 0.01f)
    drawCircle(p.satinLo, s * 0.165f, podC)
    drawCircle(p.rimShadow, s * 0.165f, podC, style = Stroke(stroke * 0.6f))
    drawFaceButtonCluster(
        center = podC,
        spread = s * 0.072f,
        palette = p,
        tintTop = Color(0xFF3B82F6),
        tintRight = Color(0xFFEF4444),
        tintBottom = Color(0xFFF59E0B),
        tintLeft = Color(0xFF22C55E)
    )

    // Slanted Select / Start pills
    rotate(-28f, Offset(cx - s * 0.055f, cy + s * 0.02f)) {
        drawRoundRect(p.capLo, Offset(cx - s * 0.095f, cy + s * 0.008f), Size(s * 0.078f, s * 0.026f), CornerRadius(s * 0.013f))
    }
    rotate(-28f, Offset(cx + s * 0.055f, cy + s * 0.02f)) {
        drawRoundRect(p.capLo, Offset(cx + s * 0.017f, cy + s * 0.008f), Size(s * 0.078f, s * 0.026f), CornerRadius(s * 0.013f))
    }
}

private fun DrawScope.drawN64(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.74f, shadowYOffsetRatio = 0.41f)

    // Iconic 3-prong trident silhouette
    val trident = Path().apply {
        moveTo(cx - s * 0.34f, cy - s * 0.24f)
        quadraticTo(cx, cy - s * 0.32f, cx + s * 0.34f, cy - s * 0.24f)
        cubicTo(cx + s * 0.46f, cy - s * 0.04f, cx + s * 0.48f, cy + s * 0.28f, cx + s * 0.36f, cy + s * 0.30f)
        cubicTo(cx + s * 0.28f, cy + s * 0.32f, cx + s * 0.25f, cy + s * 0.08f, cx + s * 0.14f, cy + s * 0.04f)
        cubicTo(cx + s * 0.10f, cy + s * 0.26f, cx + s * 0.09f, cy + s * 0.38f, cx, cy + s * 0.40f)
        cubicTo(cx - s * 0.09f, cy + s * 0.38f, cx - s * 0.10f, cy + s * 0.26f, cx - s * 0.14f, cy + s * 0.04f)
        cubicTo(cx - s * 0.25f, cy + s * 0.08f, cx - s * 0.28f, cy + s * 0.32f, cx - s * 0.36f, cy + s * 0.30f)
        cubicTo(cx - s * 0.48f, cy + s * 0.28f, cx - s * 0.46f, cy - s * 0.04f, cx - s * 0.34f, cy - s * 0.24f)
        close()
    }
    drawMachinedPath(trident, p.chassisBrush, p, stroke)

    // Octagonal analog gate & center stick
    val stickC = Offset(cx, cy + s * 0.11f)
    val gateR = s * 0.072f
    val gate = Path().apply {
        for (i in 0 until 8) {
            val ang = i * (PI / 4.0) + PI / 8.0
            val px = stickC.x + (cos(ang) * gateR).toFloat()
            val py = stickC.y + (sin(ang) * gateR).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(gate, p.well)
    drawPath(gate, p.rimShadow, style = Stroke(stroke * 0.6f))
    drawDomedStick(stickC, s * 0.042f, p)

    drawSculptedDpad(Offset(cx - s * 0.27f, cy - s * 0.07f), s * 0.056f, p)
    drawTactileButton(Offset(cx, cy - s * 0.10f), s * 0.032f, Color(0xFFEF4444), p)
    // Right cluster: yellow C-buttons + blue A + green B
    drawFaceButtonCluster(
        center = Offset(cx + s * 0.29f, cy - s * 0.11f),
        spread = s * 0.044f,
        palette = p,
        tintTop = Color(0xFFF59E0B),
        tintRight = Color(0xFFF59E0B),
        tintBottom = Color(0xFFF59E0B),
        tintLeft = Color(0xFFF59E0B)
    )
    drawTactileButton(Offset(cx + s * 0.22f, cy + s * 0.03f), s * 0.028f, Color(0xFF2563EB), p)
    drawTactileButton(Offset(cx + s * 0.15f, cy - s * 0.01f), s * 0.028f, Color(0xFF16A34A), p)
}

private fun DrawScope.drawGameCube(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.78f, shadowYOffsetRatio = 0.42f)
    val left = cx - s * 0.36f
    val right = cx + s * 0.36f
    val frontLeft = cx - s * 0.36f
    val frontRight = cx + s * 0.16f
    val topY = cy - s * 0.36f
    val midY = cy - s * 0.14f
    val botY = cy + s * 0.34f
    val sideTopY = cy - s * 0.26f
    val sideBotY = cy + s * 0.24f

    // 3/4 isometric cube faces
    val topFace = Path().apply {
        moveTo(cx - s * 0.16f, topY)
        lineTo(right, topY)
        lineTo(frontRight, midY)
        lineTo(frontLeft, midY)
        close()
    }
    val frontFace = Path().apply {
        moveTo(frontLeft, midY)
        lineTo(frontRight, midY)
        lineTo(frontRight, botY)
        lineTo(frontLeft, botY)
        close()
    }
    val rightFace = Path().apply {
        moveTo(frontRight, midY)
        lineTo(right, sideTopY - s * 0.10f)
        lineTo(right, sideBotY)
        lineTo(frontRight, botY)
        close()
    }

    val indigoHi = lerp(Color(0xFF6366F1), p.shellHi, 0.55f).copy(alpha = 0.98f * p.alpha)
    val indigoMid = lerp(Color(0xFF4338CA), p.shellMid, 0.58f).copy(alpha = 0.98f * p.alpha)
    val indigoLo = lerp(Color(0xFF1E1B4B), p.shellLo, 0.65f).copy(alpha = 0.98f * p.alpha)

    drawMachinedPath(topFace, Brush.linearGradient(listOf(indigoHi, indigoMid)), p, stroke)
    drawMachinedPath(frontFace, Brush.verticalGradient(listOf(indigoMid, indigoLo)), p, stroke)
    drawMachinedPath(rightFace, Brush.verticalGradient(listOf(indigoLo, p.bezel)), p, stroke)

    // Circular top disc lid & metallic jewel
    val lidC = Offset(cx - s * 0.01f, (topY + midY) * 0.5f)
    drawOval(p.well, Offset(lidC.x - s * 0.16f, lidC.y - s * 0.07f), Size(s * 0.32f, s * 0.14f))
    drawOval(p.chromeBrush, Offset(lidC.x - s * 0.14f, lidC.y - s * 0.06f), Size(s * 0.28f, s * 0.12f), style = Stroke(stroke * 0.9f))
    drawOval(p.bezel, Offset(lidC.x - s * 0.06f, lidC.y - s * 0.028f), Size(s * 0.12f, s * 0.056f))

    // Recessed front control panel with 4 circular ports + 2 memory slots
    val panelW = (frontRight - frontLeft) * 0.88f
    val panelX = frontLeft + (frontRight - frontLeft) * 0.06f
    val panelY = midY + (botY - midY) * 0.12f
    val panelH = (botY - midY) * 0.78f
    drawRoundRect(p.satinBrush, Offset(panelX, panelY), Size(panelW, panelH), CornerRadius(s * 0.025f))
    for (i in 0..3) {
        val px = panelX + panelW * (0.16f + i * 0.225f)
        drawCircle(p.well, s * 0.036f, Offset(px, panelY + panelH * 0.36f))
        drawCircle(p.rimShadow, s * 0.036f, Offset(px, panelY + panelH * 0.36f), style = Stroke(stroke * 0.55f))
        drawCircle(p.capHi, s * 0.010f, Offset(px, panelY + panelH * 0.36f))
    }
    drawRoundRect(p.well, Offset(panelX + panelW * 0.12f, panelY + panelH * 0.68f), Size(panelW * 0.30f, panelH * 0.16f), CornerRadius(s * 0.01f))
    drawRoundRect(p.well, Offset(panelX + panelW * 0.58f, panelY + panelH * 0.68f), Size(panelW * 0.30f, panelH * 0.16f), CornerRadius(s * 0.01f))
    drawStatusLed(Offset(frontRight - s * 0.07f, midY + s * 0.04f), s * 0.013f, Color(0xFFF59E0B), p.alpha)

    // Side cooling vent louvers
    drawMicroVents(
        start = Offset(frontRight + s * 0.05f, midY + s * 0.08f),
        end = Offset(right - s * 0.04f, sideTopY + s * 0.04f),
        count = 4,
        stepOffset = Offset(0f, s * 0.065f),
        color = p.seam,
        strokeWidth = stroke * 1.1f
    )
    // Suppress unused warning on left if needed by drawing tiny left corner accent dot
    drawLine(p.rimLight.copy(alpha = 0.28f * p.alpha), Offset(left, midY), Offset(frontRight, midY), stroke * 0.7f)
}

private fun DrawScope.drawWii(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.60f, shadowYOffsetRatio = 0.43f)
    // Dark angled pedestal stand
    val stand = Path().apply {
        moveTo(cx - s * 0.24f, cy + s * 0.42f)
        lineTo(cx + s * 0.26f, cy + s * 0.42f)
        lineTo(cx + s * 0.20f, cy + s * 0.32f)
        lineTo(cx - s * 0.20f, cy + s * 0.35f)
        close()
    }
    drawMachinedPath(stand, p.satinBrush, p, stroke * 0.85f)

    rotate(degrees = -7f, pivot = Offset(cx, cy - s * 0.02f)) {
        val bw = s * 0.27f
        val bh = s * 0.82f
        val left = cx - bw * 0.5f
        val top = cy - bh * 0.52f
        val wiiBrush = Brush.linearGradient(
            listOf(Color(0xFFDDE5F2).copy(alpha = 0.36f * p.alpha), p.shellHi, p.shellMid, p.shellLo)
        )
        drawMachinedRoundRect(Offset(left, top), Size(bw, bh), CornerRadius(s * 0.028f), wiiBrush, p, stroke)

        // Recessed glossy black front bezel strip
        drawRoundRect(p.bezel, Offset(left + bw * 0.14f, top + bh * 0.05f), Size(bw * 0.72f, bh * 0.90f), CornerRadius(s * 0.015f))

        // Glowing electric-blue slot-loading optical drive slit
        val slotX = left + bw * 0.64f
        val slotTop = top + bh * 0.12f
        val slotBot = top + bh * 0.70f
        drawLine(Color(0xFF0EA5E9).copy(alpha = 0.42f * p.alpha), Offset(slotX, slotTop), Offset(slotX, slotBot), s * 0.055f, StrokeCap.Round)
        drawLine(Color(0xFF38BDF8).copy(alpha = 0.95f * p.alpha), Offset(slotX, slotTop), Offset(slotX, slotBot), s * 0.018f, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.70f * p.alpha), Offset(slotX, slotTop + s * 0.02f), Offset(slotX, slotBot - s * 0.02f), stroke * 0.5f, StrokeCap.Round)

        // Power / Reset / Eject micro buttons + SD card flap line
        drawStatusLed(Offset(left + bw * 0.34f, top + bh * 0.14f), s * 0.012f, Color(0xFF34D399), p.alpha)
        drawCircle(p.capHi, s * 0.016f, Offset(left + bw * 0.34f, top + bh * 0.24f))
        drawCircle(p.capHi, s * 0.016f, Offset(left + bw * 0.34f, top + bh * 0.68f))
        drawRoundRect(p.seam, Offset(left + bw * 0.26f, top + bh * 0.34f), Size(bw * 0.18f, bh * 0.26f), CornerRadius(s * 0.008f))
    }
}

// ── PlayStation Family ──────────────────────────────────────────────────────

private fun DrawScope.drawPsx(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.88f, shadowYOffsetRatio = 0.33f)
    val bw = s * 0.90f
    val bh = s * 0.52f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    // Authentic PS1 terraced chassis
    val psxBrush = Brush.linearGradient(
        listOf(lerp(Color(0xFFCBD5E1), p.shellHi, 0.65f), p.shellMid, p.shellLo)
    )
    drawMachinedRoundRect(Offset(left, top), Size(bw, bh), CornerRadius(s * 0.045f), psxBrush, p, stroke)

    // Left/right stepped deck dividers
    drawLine(p.seam, Offset(left + bw * 0.21f, top + s * 0.01f), Offset(left + bw * 0.21f, top + bh - s * 0.01f), stroke * 0.9f)
    drawLine(p.seam, Offset(left + bw * 0.79f, top + s * 0.01f), Offset(left + bw * 0.79f, top + bh - s * 0.01f), stroke * 0.9f)

    // Large raised circular CD lid with concentric machined ring
    val lidR = s * 0.215f
    drawCircle(p.well, lidR + s * 0.012f, Offset(cx, cy))
    drawCircle(p.satinBrush, lidR, Offset(cx, cy))
    drawCircle(p.rimBrush, lidR, Offset(cx, cy), style = Stroke(stroke * 0.9f))
    drawCircle(p.seam, lidR * 0.82f, Offset(cx, cy), style = Stroke(stroke * 0.6f))
    drawCircle(p.chromeMid.copy(alpha = 0.35f * p.alpha), lidR * 0.28f, Offset(cx, cy))

    // Left Power + Reset buttons & emerald LED; right Open button
    drawTactileButton(Offset(left + bw * 0.11f, top + bh * 0.66f), s * 0.052f, p.capHi, p)
    drawTactileButton(Offset(left + bw * 0.11f, top + bh * 0.34f), s * 0.024f, p.capLo, p)
    drawStatusLed(Offset(left + bw * 0.11f, top + bh * 0.16f), s * 0.012f, Color(0xFF34D399), p.alpha)
    drawTactileButton(Offset(left + bw * 0.89f, top + bh * 0.66f), s * 0.052f, p.capHi, p)

    // Side rear vents
    drawMicroVents(
        start = Offset(left + bw * 0.83f, top + bh * 0.14f),
        end = Offset(left + bw * 0.95f, top + bh * 0.14f),
        count = 4,
        stepOffset = Offset(0f, s * 0.026f),
        color = p.seam,
        strokeWidth = stroke * 0.8f
    )
}

private fun DrawScope.drawPs2(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.56f, shadowYOffsetRatio = 0.44f)
    val mainW = s * 0.30f
    val mainH = s * 0.84f
    val finW = s * 0.11f
    val finH = s * 0.72f
    val totalLeft = cx - (mainW + finW * 0.55f) * 0.5f
    val top = cy - mainH * 0.5f

    // Asymmetric lower stepped left expansion slab
    drawMachinedRoundRect(
        topLeft = Offset(totalLeft, top + mainH - finH),
        size = Size(finW + s * 0.04f, finH),
        cornerRadius = CornerRadius(s * 0.018f),
        fillBrush = p.satinBrush,
        palette = p,
        stroke = stroke * 0.9f
    )
    // Primary ribbed vertical monolith
    val slabX = totalLeft + finW * 0.55f
    drawMachinedRoundRect(
        topLeft = Offset(slabX, top),
        size = Size(mainW, mainH),
        cornerRadius = CornerRadius(s * 0.02f),
        fillBrush = p.chassisBrush,
        palette = p,
        stroke = stroke
    )

    // Fine vertical front cooling ribs
    drawMicroVents(
        start = Offset(slabX + mainW * 0.16f, top + mainH * 0.08f),
        end = Offset(slabX + mainW * 0.46f, top + mainH * 0.08f),
        count = 11,
        stepOffset = Offset(0f, mainH * 0.046f),
        color = p.seam,
        strokeWidth = stroke * 0.85f
    )

    // Vertical optical drive tray & luminous PS2 blue accent bar
    val blueX = slabX + mainW * 0.70f
    drawRoundRect(p.well, Offset(blueX - s * 0.032f, top + mainH * 0.08f), Size(s * 0.064f, mainH * 0.56f), CornerRadius(s * 0.008f))
    drawLine(Color(0xFF3B82F6).copy(alpha = 0.46f * p.alpha), Offset(blueX + s * 0.01f, top + mainH * 0.10f), Offset(blueX + s * 0.01f, top + mainH * 0.58f), s * 0.044f, StrokeCap.Round)
    drawLine(Color(0xFF60A5FA).copy(alpha = 0.98f * p.alpha), Offset(blueX + s * 0.01f, top + mainH * 0.10f), Offset(blueX + s * 0.01f, top + mainH * 0.58f), s * 0.014f, StrokeCap.Round)

    // Dual USB + Eject/Reset status LEDs
    drawRoundRect(p.well, Offset(slabX + mainW * 0.14f, top + mainH * 0.72f), Size(mainW * 0.24f, s * 0.022f), CornerRadius(s * 0.005f))
    drawRoundRect(p.well, Offset(slabX + mainW * 0.14f, top + mainH * 0.78f), Size(mainW * 0.24f, s * 0.022f), CornerRadius(s * 0.005f))
    drawStatusLed(Offset(slabX + mainW * 0.72f, top + mainH * 0.74f), s * 0.011f, Color(0xFF38BDF8), p.alpha)
    drawStatusLed(Offset(slabX + mainW * 0.72f, top + mainH * 0.82f), s * 0.011f, Color(0xFF34D399), p.alpha)
}

private fun DrawScope.drawPs3(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.88f, shadowYOffsetRatio = 0.28f)
    val left = cx - s * 0.44f
    val right = cx + s * 0.44f
    val baseY = cy + s * 0.22f

    // Sculpted convex George Foreman dome silhouette
    val dome = Path().apply {
        moveTo(left, baseY)
        cubicTo(left + s * 0.02f, cy - s * 0.26f, right - s * 0.02f, cy - s * 0.26f, right, baseY)
        close()
    }
    val pianoGloss = Brush.verticalGradient(
        listOf(Color(0xFF475569).copy(alpha = 0.92f * p.alpha), Color(0xFF0F172A).copy(alpha = 0.98f * p.alpha), Color(0xFF020617).copy(alpha = p.alpha))
    )
    drawMachinedPath(dome, pianoGloss, p, stroke)

    // Sweeping glossy hood sheen
    val hoodSheen = Path().apply {
        moveTo(left + s * 0.14f, cy - s * 0.03f)
        quadraticTo(cx, cy - s * 0.21f, right - s * 0.14f, cy - s * 0.03f)
        quadraticTo(cx, cy - s * 0.12f, left + s * 0.14f, cy - s * 0.03f)
        close()
    }
    drawPath(hoodSheen, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.20f * p.alpha), Color.Transparent)))

    // Iconic brushed-chrome sweeping trim band
    val chromeBand = Path().apply {
        moveTo(left + s * 0.03f, cy + s * 0.08f)
        quadraticTo(cx, cy + s * 0.03f, right - s * 0.03f, cy + s * 0.08f)
    }
    drawPath(chromeBand, p.chromeBrush, style = Stroke(width = s * 0.026f, cap = StrokeCap.Round))

    // Recessed slot-loading disc slit + glowing LEDs
    drawLine(p.bezel, Offset(cx - s * 0.28f, baseY - s * 0.048f), Offset(cx + s * 0.28f, baseY - s * 0.048f), s * 0.020f, StrokeCap.Round)
    drawStatusLed(Offset(cx + s * 0.28f, baseY - s * 0.088f), s * 0.011f, Color(0xFF34D399), p.alpha)
    drawStatusLed(Offset(cx + s * 0.21f, baseY - s * 0.088f), s * 0.011f, Color(0xFF38BDF8), p.alpha)
}

private fun DrawScope.drawPs4(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.90f, shadowYOffsetRatio = 0.30f)

    // Upper slanted deck (matte + glossy dual zone)
    val upper = Path().apply {
        moveTo(cx - s * 0.32f, cy - s * 0.24f)
        lineTo(cx + s * 0.45f, cy - s * 0.24f)
        lineTo(cx + s * 0.35f, cy - s * 0.018f)
        lineTo(cx - s * 0.42f, cy - s * 0.018f)
        close()
    }
    // Lower floating slanted deck
    val lower = Path().apply {
        moveTo(cx - s * 0.41f, cy + s * 0.036f)
        lineTo(cx + s * 0.36f, cy + s * 0.036f)
        lineTo(cx + s * 0.28f, cy + s * 0.23f)
        lineTo(cx - s * 0.48f, cy + s * 0.23f)
        close()
    }

    drawMachinedPath(lower, p.satinBrush, p, stroke * 0.9f)
    drawMachinedPath(upper, p.chassisBrush, p, stroke)

    // Iconic glossy left panel division on top slab
    val glossyPanel = Path().apply {
        moveTo(cx - s * 0.32f, cy - s * 0.24f)
        lineTo(cx - s * 0.04f, cy - s * 0.24f)
        lineTo(cx - s * 0.14f, cy - s * 0.018f)
        lineTo(cx - s * 0.42f, cy - s * 0.018f)
        close()
    }
    drawPath(glossyPanel, Color.White.copy(alpha = 0.08f * p.alpha))

    // Deep central shadow gap & glowing cyan-blue LED light bar
    drawLine(Color(0xFF0EA5E9).copy(alpha = 0.48f * p.alpha), Offset(cx - s * 0.38f, cy + s * 0.01f), Offset(cx + s * 0.12f, cy + s * 0.01f), s * 0.048f, StrokeCap.Round)
    drawLine(Color(0xFF38BDF8).copy(alpha = 0.98f * p.alpha), Offset(cx - s * 0.38f, cy + s * 0.01f), Offset(cx + s * 0.12f, cy + s * 0.01f), s * 0.015f, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.72f * p.alpha), Offset(cx - s * 0.34f, cy + s * 0.01f), Offset(cx + s * 0.06f, cy + s * 0.01f), stroke * 0.5f, StrokeCap.Round)
}

private fun DrawScope.drawPsp(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.90f, shadowYOffsetRatio = 0.30f)
    val bw = s * 0.94f
    val bh = s * 0.44f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f
    val r = CornerRadius(bh * 0.49f)

    // Iconic chrome perimeter bezel ring
    drawRoundRect(p.chromeBrush, Offset(left, top), Size(bw, bh), r)
    val inset = s * 0.018f
    drawRoundRect(p.chassisBrush, Offset(left + inset, top + inset), Size(bw - inset * 2f, bh - inset * 2f), CornerRadius((bh - inset * 2f) * 0.49f))

    // Wide 16:9 glossy screen
    drawRecessedScreen(
        topLeft = Offset(cx - bw * 0.255f, top + bh * 0.13f),
        size = Size(bw * 0.51f, bh * 0.66f),
        bezelPad = s * 0.014f,
        cornerR = s * 0.020f,
        palette = p,
        stroke = stroke
    )
    drawSculptedDpad(Offset(left + bw * 0.125f, cy - bh * 0.08f), s * 0.048f, p)
    drawDomedStick(Offset(left + bw * 0.13f, cy + bh * 0.24f), s * 0.026f, p)
    drawFaceButtonCluster(Offset(left + bw * 0.875f, cy - bh * 0.08f), s * 0.044f, p)
    // Bottom chrome control strip (Home / Vol / Select / Start)
    drawRoundRect(p.chromeMid.copy(alpha = 0.52f * p.alpha), Offset(cx - bw * 0.22f, top + bh * 0.84f), Size(bw * 0.44f, bh * 0.09f), CornerRadius(s * 0.02f))
    drawStatusLed(Offset(left + bw * 0.91f, top + bh * 0.72f), s * 0.010f, Color(0xFF34D399), p.alpha)
}

private fun DrawScope.drawPsVita(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.90f, shadowYOffsetRatio = 0.30f)
    val bw = s * 0.96f
    val bh = s * 0.45f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f
    val r = CornerRadius(bh * 0.5f)

    // Sleek edge-to-edge OLED glass body
    drawRoundRect(p.chromeBrush, Offset(left, top), Size(bw, bh), r)
    val inset = s * 0.016f
    drawRoundRect(p.bezel, Offset(left + inset, top + inset), Size(bw - inset * 2f, bh - inset * 2f), CornerRadius((bh - inset * 2f) * 0.5f))

    // Large vivid OLED screen
    drawRecessedScreen(
        topLeft = Offset(cx - bw * 0.27f, top + bh * 0.12f),
        size = Size(bw * 0.54f, bh * 0.74f),
        bezelPad = s * 0.012f,
        cornerR = s * 0.022f,
        palette = p,
        stroke = stroke,
        glowTop = lerp(Color(0xFF0EA5E9), p.accent, 0.45f).copy(alpha = 0.88f * p.alpha),
        glowBot = p.screenBot
    )

    // Twin metallic oval control rings framing symmetrical sticks
    val ovalW = bw * 0.18f
    val ovalH = bh * 0.76f
    drawRoundRect(p.chromeMid.copy(alpha = 0.25f * p.alpha), Offset(left + bw * 0.04f, cy - ovalH * 0.5f), Size(ovalW, ovalH), CornerRadius(ovalW * 0.5f), style = Stroke(stroke * 0.8f))
    drawRoundRect(p.chromeMid.copy(alpha = 0.25f * p.alpha), Offset(left + bw * 0.78f, cy - ovalH * 0.5f), Size(ovalW, ovalH), CornerRadius(ovalW * 0.5f), style = Stroke(stroke * 0.8f))

    drawSculptedDpad(Offset(left + bw * 0.125f, cy - bh * 0.16f), s * 0.042f, p)
    drawDomedStick(Offset(left + bw * 0.145f, cy + bh * 0.19f), s * 0.028f, p)
    drawFaceButtonCluster(Offset(left + bw * 0.875f, cy - bh * 0.16f), s * 0.038f, p)
    drawDomedStick(Offset(left + bw * 0.855f, cy + bh * 0.19f), s * 0.028f, p)
    drawStatusLed(Offset(left + bw * 0.20f, top + bh * 0.84f), s * 0.011f, Color(0xFF38BDF8), p.alpha)
}

// ── Xbox Family ─────────────────────────────────────────────────────────────

private fun DrawScope.drawXbox(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.86f, shadowYOffsetRatio = 0.30f)
    val bw = s * 0.86f
    val bh = s * 0.44f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f
    val ch = s * 0.06f

    // Heavy chamfered octagonal Original Xbox deck
    val deck = Path().apply {
        moveTo(left + ch, top)
        lineTo(left + bw - ch, top)
        lineTo(left + bw, top + ch)
        lineTo(left + bw, top + bh - ch)
        lineTo(left + bw - ch, top + bh)
        lineTo(left + ch, top + bh)
        lineTo(left, top + bh - ch)
        lineTo(left, top + ch)
        close()
    }
    drawMachinedPath(deck, p.chassisBrush, p, stroke)

    // Matte recessed side vents in left/right quadrants
    drawMicroVents(Offset(left + s * 0.04f, cy - s * 0.055f), Offset(left + s * 0.16f, cy - s * 0.055f), 5, Offset(0f, s * 0.028f), p.seam, stroke * 0.9f)
    drawMicroVents(Offset(left + bw - s * 0.16f, cy - s * 0.055f), Offset(left + bw - s * 0.04f, cy - s * 0.055f), 5, Offset(0f, s * 0.028f), p.seam, stroke * 0.9f)

    // Bold raised beveled X-ribs crossing corner-to-corner
    val ribWidth = s * 0.095f
    drawLine(p.seam, Offset(left + ch * 1.1f, top + ch * 0.9f), Offset(left + bw - ch * 1.1f, top + bh - ch * 0.9f), ribWidth + stroke * 1.8f, StrokeCap.Round)
    drawLine(p.seam, Offset(left + bw - ch * 1.1f, top + ch * 0.9f), Offset(left + ch * 1.1f, top + bh - ch * 0.9f), ribWidth + stroke * 1.8f, StrokeCap.Round)
    drawLine(p.satinBrush, Offset(left + ch * 1.1f, top + ch * 0.9f), Offset(left + bw - ch * 1.1f, top + bh - ch * 0.9f), ribWidth, StrokeCap.Round)
    drawLine(p.satinBrush, Offset(left + bw - ch * 1.1f, top + ch * 0.9f), Offset(left + ch * 1.1f, top + bh - ch * 0.9f), ribWidth, StrokeCap.Round)

    // Iconic glowing emerald glass center jewel
    val jewelR = s * 0.096f
    drawCircle(p.well, jewelR + s * 0.015f, Offset(cx, cy))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFF34D399).copy(alpha = 0.95f * p.alpha), Color(0xFF059669).copy(alpha = 0.92f * p.alpha), Color(0xFF022C22).copy(alpha = p.alpha)),
            center = Offset(cx - jewelR * 0.25f, cy - jewelR * 0.25f),
            radius = jewelR * 1.3f
        ),
        radius = jewelR,
        center = Offset(cx, cy)
    )
    drawCircle(p.specWhite.copy(alpha = 0.45f * p.alpha), jewelR * 0.28f, Offset(cx - jewelR * 0.28f, cy - jewelR * 0.28f))
}

private fun DrawScope.drawXbox360(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.56f, shadowYOffsetRatio = 0.44f)
    val halfW = s * 0.20f
    val waistW = s * 0.145f
    val top = cy - s * 0.42f
    val bot = cy + s * 0.42f

    // Unmistakable inward-curved concave hourglass tower
    val tower = Path().apply {
        moveTo(cx - halfW, top)
        quadraticTo(cx, top - s * 0.03f, cx + halfW, top)
        cubicTo(cx + waistW, cy - s * 0.12f, cx + waistW, cy + s * 0.12f, cx + halfW, bot)
        quadraticTo(cx, bot + s * 0.03f, cx - halfW, bot)
        cubicTo(cx - waistW, cy + s * 0.12f, cx - waistW, cy - s * 0.12f, cx - halfW, top)
        close()
    }
    val whiteSlate = Brush.linearGradient(
        listOf(Color(0xFFDDE5F2).copy(alpha = 0.34f * p.alpha), p.shellHi, p.shellMid, p.shellLo)
    )
    drawMachinedPath(tower, whiteSlate, p, stroke)

    // Brushed chrome optical disc tray bezel
    drawRoundRect(p.chromeBrush, Offset(cx + s * 0.045f, top + s * 0.06f), Size(s * 0.055f, s * 0.34f), CornerRadius(s * 0.015f))
    // Side micro vent lines
    drawMicroVents(Offset(cx - s * 0.11f, top + s * 0.08f), Offset(cx - s * 0.11f, top + s * 0.19f), 3, Offset(s * 0.03f, 0f), p.seam, stroke * 0.8f)

    // Signature glowing Ring of Light (4 arc segments around luminous power button)
    val ringC = Offset(cx, cy + s * 0.16f)
    val ringR = s * 0.082f
    drawCircle(p.well, ringR * 1.24f, ringC)
    val green = Color(0xFF4ADE80).copy(alpha = 0.96f * p.alpha)
    val ringRect = Offset(ringC.x - ringR, ringC.y - ringR)
    val ringSize = Size(ringR * 2f, ringR * 2f)
    drawArc(green.copy(alpha = 0.32f * p.alpha), 0f, 360f, false, ringRect, ringSize, style = Stroke(s * 0.046f))
    for (q in 0 until 4) {
        drawArc(
            color = green,
            startAngle = q * 90f + 12f,
            sweepAngle = 66f,
            useCenter = false,
            topLeft = ringRect,
            size = ringSize,
            style = Stroke(width = s * 0.018f, cap = StrokeCap.Round)
        )
    }
    drawCircle(p.chromeBrush, ringR * 0.56f, ringC)
    drawCircle(p.specWhite.copy(alpha = 0.55f * p.alpha), ringR * 0.22f, Offset(ringC.x - ringR * 0.14f, ringC.y - ringR * 0.14f))
}

// ── Sega Family ─────────────────────────────────────────────────────────────

private fun DrawScope.drawMegaDrive(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.90f, shadowYOffsetRatio = 0.32f)
    val bw = s * 0.92f
    val bh = s * 0.52f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    // Sculpted Genesis Model 1 body with rounded upper shoulder
    drawMachinedRoundRect(Offset(left, top), Size(bw, bh), CornerRadius(s * 0.055f), p.chassisBrush, p, stroke)

    // Left angled louver cooling vents
    drawMicroVents(
        start = Offset(left + bw * 0.07f, top + bh * 0.18f),
        end = Offset(left + bw * 0.22f, top + bh * 0.44f),
        count = 5,
        stepOffset = Offset(0f, s * 0.036f),
        color = p.seam,
        strokeWidth = stroke * 1.1f
    )

    // Signature large offset circular 16-BIT ring housing cartridge slot
    val ringC = Offset(cx + bw * 0.09f, cy - bh * 0.02f)
    val ringR = s * 0.225f
    drawCircle(p.well, ringR, ringC)
    drawCircle(p.rimBrush, ringR, ringC, style = Stroke(stroke * 1.0f))
    drawCircle(Color(0xFFD97706).copy(alpha = 0.65f * p.alpha), ringR * 0.86f, ringC, style = Stroke(stroke * 0.65f))
    // Cartridge flap slot
    drawRoundRect(p.satinBrush, Offset(ringC.x - s * 0.135f, ringC.y - s * 0.038f), Size(s * 0.27f, s * 0.076f), CornerRadius(s * 0.012f))
    drawLine(p.seam, Offset(ringC.x - s * 0.12f, ringC.y), Offset(ringC.x + s * 0.12f, ringC.y), stroke * 1.0f)

    // Volume slider + power switch + red power LED
    drawRoundRect(p.well, Offset(left + bw * 0.08f, top + bh * 0.72f), Size(s * 0.13f, s * 0.028f), CornerRadius(s * 0.01f))
    drawRoundRect(p.chromeHi, Offset(left + bw * 0.14f, top + bh * 0.705f), Size(s * 0.032f, s * 0.058f), CornerRadius(s * 0.008f))
    drawRoundRect(p.capHi, Offset(left + bw * 0.26f, top + bh * 0.70f), Size(s * 0.07f, s * 0.055f), CornerRadius(s * 0.01f))
    drawStatusLed(Offset(ringC.x, top + bh * 0.88f), s * 0.013f, Color(0xFFEF4444), p.alpha)
}

private fun DrawScope.drawSaturn(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.90f, shadowYOffsetRatio = 0.31f)
    val bw = s * 0.92f
    val bh = s * 0.48f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    // Flared twin-wing Saturn body
    val body = Path().apply {
        moveTo(left + bw * 0.10f, top)
        lineTo(left + bw * 0.90f, top)
        quadraticTo(left + bw, top + bh * 0.14f, left + bw, top + bh * 0.46f)
        lineTo(left + bw * 0.96f, top + bh)
        lineTo(left + bw * 0.04f, top + bh)
        lineTo(left, top + bh * 0.46f)
        quadraticTo(left, top + bh * 0.14f, left + bw * 0.10f, top)
        close()
    }
    drawMachinedPath(body, p.chassisBrush, p, stroke)

    // Raised stepped center deck divider lines
    drawLine(p.seam, Offset(left + bw * 0.22f, top + s * 0.01f), Offset(left + bw * 0.17f, top + bh - s * 0.01f), stroke * 0.9f)
    drawLine(p.seam, Offset(left + bw * 0.78f, top + s * 0.01f), Offset(left + bw * 0.83f, top + bh - s * 0.01f), stroke * 0.9f)

    // Elevated oval-framed circular CD lid
    drawOval(p.satinBrush, Offset(cx - s * 0.26f, cy - s * 0.19f), Size(s * 0.52f, s * 0.36f))
    drawOval(p.rimBrush, Offset(cx - s * 0.26f, cy - s * 0.19f), Size(s * 0.52f, s * 0.36f), style = Stroke(stroke * 0.95f))
    drawCircle(p.well, s * 0.155f, Offset(cx, cy - s * 0.01f))
    drawCircle(p.rimAccent, s * 0.155f, Offset(cx, cy - s * 0.01f), style = Stroke(stroke * 0.75f))

    // Left oval Power / Reset + right Open + cooling vents
    drawRoundRect(p.capHi, Offset(left + bw * 0.07f, top + bh * 0.62f), Size(s * 0.068f, s * 0.036f), CornerRadius(s * 0.018f))
    drawRoundRect(p.capLo, Offset(left + bw * 0.07f, top + bh * 0.44f), Size(s * 0.056f, s * 0.030f), CornerRadius(s * 0.015f))
    drawStatusLed(Offset(left + bw * 0.105f, top + bh * 0.80f), s * 0.011f, Color(0xFF34D399), p.alpha)
    drawRoundRect(p.capHi, Offset(left + bw * 0.86f, top + bh * 0.62f), Size(s * 0.068f, s * 0.036f), CornerRadius(s * 0.018f))
    drawMicroVents(Offset(left + bw * 0.84f, top + bh * 0.20f), Offset(left + bw * 0.93f, top + bh * 0.20f), 4, Offset(0f, s * 0.025f), p.seam, stroke * 0.8f)
}

private fun DrawScope.drawDreamcast(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.80f, shadowYOffsetRatio = 0.36f)
    val bw = s * 0.76f
    val bh = s * 0.66f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    val dcShell = Brush.linearGradient(
        listOf(Color(0xFFE5ECF6).copy(alpha = 0.28f * p.alpha), p.shellHi, p.shellMid, p.shellLo)
    )
    drawMachinedRoundRect(Offset(left, top), Size(bw, bh), CornerRadius(s * 0.085f), dcShell, p, stroke)

    // Arched front recessed controller bay holding 4 ports
    val bayY = top + bh * 0.74f
    val bayH = bh * 0.26f
    drawRoundRect(p.satinBrush, Offset(left + bw * 0.06f, bayY), Size(bw * 0.88f, bayH - s * 0.01f), CornerRadius(s * 0.04f))
    for (i in 0..3) {
        val px = left + bw * (0.20f + i * 0.20f)
        drawCircle(p.well, s * 0.036f, Offset(px, bayY + bayH * 0.48f))
        drawCircle(p.rimShadow, s * 0.036f, Offset(px, bayY + bayH * 0.48f), style = Stroke(stroke * 0.6f))
    }

    // Center GD-ROM circular lid with smooth Archimedean spiral swirl
    val lidC = Offset(cx, top + bh * 0.40f)
    val lidR = s * 0.21f
    drawCircle(p.satinBrush, lidR, lidC)
    drawCircle(p.rimBrush, lidR, lidC, style = Stroke(stroke * 0.9f))

    val orange = Color(0xFFF97316)
    val swirl = Path().apply {
        val maxTheta = (2.25 * 2.0 * PI)
        val steps = 36
        for (i in 0..steps) {
            val t = i.toDouble() / steps
            val theta = t * maxTheta
            val radius = lidR * 0.60f * t.toFloat()
            val px = lidC.x + (cos(theta) * radius).toFloat()
            val py = lidC.y + (sin(theta) * radius).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
    }
    drawPath(swirl, orange.copy(alpha = 0.95f * p.alpha), style = Stroke(width = s * 0.022f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Corner Power (left) + Open (right) buttons + glowing orange triangle LED
    drawTactileButton(Offset(left + bw * 0.14f, top + bh * 0.57f), s * 0.044f, p.capHi, p)
    drawTactileButton(Offset(left + bw * 0.86f, top + bh * 0.57f), s * 0.044f, p.capHi, p)
    val tri = Path().apply {
        moveTo(cx, top + bh * 0.64f)
        lineTo(cx - s * 0.028f, top + bh * 0.70f)
        lineTo(cx + s * 0.028f, top + bh * 0.70f)
        close()
    }
    drawPath(tri, orange.copy(alpha = 0.96f * p.alpha))
}

// ── Arcade, Indie & Virtual Platforms ───────────────────────────────────────

private fun DrawScope.drawArcade(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.66f, shadowYOffsetRatio = 0.44f)
    val cab = Path().apply {
        moveTo(cx - s * 0.28f, cy - s * 0.43f)
        lineTo(cx + s * 0.28f, cy - s * 0.43f)
        lineTo(cx + s * 0.28f, cy - s * 0.26f)
        lineTo(cx + s * 0.35f, cy + s * 0.04f)
        lineTo(cx + s * 0.35f, cy + s * 0.12f)
        lineTo(cx + s * 0.27f, cy + s * 0.16f)
        lineTo(cx + s * 0.27f, cy + s * 0.42f)
        lineTo(cx - s * 0.27f, cy + s * 0.42f)
        lineTo(cx - s * 0.27f, cy + s * 0.16f)
        lineTo(cx - s * 0.35f, cy + s * 0.12f)
        lineTo(cx - s * 0.35f, cy + s * 0.04f)
        lineTo(cx - s * 0.28f, cy - s * 0.26f)
        close()
    }
    drawMachinedPath(cab, p.chassisBrush, p, stroke)

    // Luminous glowing marquee header
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(p.accent.copy(alpha = 0.35f * p.alpha), Color(0xFFF472B6).copy(alpha = 0.85f * p.alpha), p.accent.copy(alpha = 0.35f * p.alpha))),
        topLeft = Offset(cx - s * 0.23f, cy - s * 0.38f),
        size = Size(s * 0.46f, s * 0.095f),
        cornerRadius = CornerRadius(s * 0.015f)
    )
    // Recessed curved CRT monitor w/ scanlines
    drawRecessedScreen(
        topLeft = Offset(cx - s * 0.22f, cy - s * 0.235f),
        size = Size(s * 0.44f, s * 0.255f),
        bezelPad = s * 0.022f,
        cornerR = s * 0.032f,
        palette = p,
        stroke = stroke,
        scanlines = true
    )

    // Control deck with glossy ball-top stick & 6 arcade buttons
    drawRoundRect(p.satinBrush, Offset(cx - s * 0.32f, cy + s * 0.035f), Size(s * 0.64f, s * 0.09f), CornerRadius(s * 0.018f))
    val stickX = cx - s * 0.15f
    drawLine(p.chromeHi, Offset(stickX, cy + s * 0.095f), Offset(stickX, cy + s * 0.03f), stroke * 1.4f, StrokeCap.Round)
    drawTactileButton(Offset(stickX, cy + s * 0.015f), s * 0.036f, Color(0xFFEC4899), p)
    val btnCols = listOf(Color(0xFF3B82F6), Color(0xFF22C55E), Color(0xFFF59E0B))
    for (i in 0..2) {
        drawTactileButton(Offset(cx + s * (0.04f + i * 0.078f), cy + s * 0.062f), s * 0.024f, btnCols[i], p)
        drawTactileButton(Offset(cx + s * (0.02f + i * 0.078f), cy + s * 0.102f), s * 0.024f, btnCols[i], p)
    }

    // Lower coin door with amber coin-return slots
    drawRoundRect(p.well, Offset(cx - s * 0.16f, cy + s * 0.20f), Size(s * 0.32f, s * 0.18f), CornerRadius(s * 0.015f))
    drawRoundRect(p.rimShadow, Offset(cx - s * 0.16f, cy + s * 0.20f), Size(s * 0.32f, s * 0.18f), CornerRadius(s * 0.015f), style = Stroke(stroke * 0.65f))
    drawStatusLed(Offset(cx - s * 0.06f, cy + s * 0.26f), s * 0.016f, Color(0xFFF59E0B), p.alpha)
    drawStatusLed(Offset(cx + s * 0.06f, cy + s * 0.26f), s * 0.016f, Color(0xFFF59E0B), p.alpha)
}

private fun DrawScope.drawPico8(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.66f, shadowYOffsetRatio = 0.42f)
    val cw = s * 0.64f
    val ch = s * 0.72f
    val left = cx - cw * 0.5f
    val top = cy - ch * 0.5f
    val n = s * 0.075f

    // Notched retro fantasy cartridge silhouette
    val cart = Path().apply {
        moveTo(left + s * 0.04f, top)
        lineTo(left + cw - n, top)
        lineTo(left + cw, top + n)
        lineTo(left + cw, top + ch - s * 0.04f)
        quadraticTo(left + cw, top + ch, left + cw - s * 0.04f, top + ch)
        lineTo(left + s * 0.04f, top + ch)
        quadraticTo(left, top + ch, left, top + ch - s * 0.04f)
        lineTo(left, top + s * 0.04f)
        quadraticTo(left, top, left + s * 0.04f, top)
        close()
    }
    drawMachinedPath(cart, p.chassisBrush, p, stroke)

    // Upper grip ridges
    drawMicroVents(Offset(left + cw * 0.14f, top + s * 0.05f), Offset(left + cw * 0.72f, top + s * 0.05f), 2, Offset(0f, s * 0.032f), p.seam, stroke * 1.1f)

    // Label recess + vivid 4-color PICO-8 pixel diamond crest
    val lblTL = Offset(left + cw * 0.12f, top + ch * 0.21f)
    val lblSize = Size(cw * 0.76f, ch * 0.58f)
    drawRoundRect(p.bezel, lblTL, lblSize, CornerRadius(s * 0.03f))
    drawRoundRect(p.rimShadow, lblTL, lblSize, CornerRadius(s * 0.03f), style = Stroke(stroke * 0.65f))

    val dot = s * 0.088f
    val dCy = lblTL.y + lblSize.height * 0.5f
    drawRoundRect(Color(0xFFFF004D).copy(alpha = 0.96f * p.alpha), Offset(cx - dot * 0.5f, dCy - dot * 1.48f), Size(dot, dot), CornerRadius(s * 0.012f))
    drawRoundRect(Color(0xFF29ADFF).copy(alpha = 0.96f * p.alpha), Offset(cx - dot * 1.48f, dCy - dot * 0.5f), Size(dot, dot), CornerRadius(s * 0.012f))
    drawRoundRect(Color(0xFFFFA300).copy(alpha = 0.96f * p.alpha), Offset(cx + dot * 0.48f, dCy - dot * 0.5f), Size(dot, dot), CornerRadius(s * 0.012f))
    drawRoundRect(Color(0xFF00E436).copy(alpha = 0.96f * p.alpha), Offset(cx - dot * 0.5f, dCy + dot * 0.48f), Size(dot, dot), CornerRadius(s * 0.012f))

    // Gold edge-connector pins along bottom
    val gold = Color(0xFFF59E0B).copy(alpha = 0.85f * p.alpha)
    val pinCount = 7
    val pinArea = cw * 0.68f
    val pinStep = pinArea / pinCount
    for (i in 0 until pinCount) {
        drawRoundRect(gold, Offset(left + cw * 0.16f + i * pinStep + s * 0.008f, top + ch - s * 0.07f), Size(pinStep - s * 0.020f, s * 0.056f), CornerRadius(s * 0.006f))
    }
}

private fun DrawScope.drawScummVm(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.88f, shadowYOffsetRatio = 0.37f)
    val mw = s * 0.68f
    val mh = s * 0.50f
    val mTop = cy - s * 0.36f
    // Chamfered CRT monitor housing
    drawMachinedRoundRect(Offset(cx - mw * 0.5f, mTop), Size(mw, mh), CornerRadius(s * 0.06f), p.chassisBrush, p, stroke)
    drawRecessedScreen(
        topLeft = Offset(cx - mw * 0.40f, mTop + mh * 0.12f),
        size = Size(mw * 0.80f, mh * 0.72f),
        bezelPad = s * 0.022f,
        cornerR = s * 0.036f,
        palette = p,
        stroke = stroke,
        glowTop = lerp(Color(0xFFF59E0B), p.screenTop, 0.45f).copy(alpha = 0.78f * p.alpha),
        glowBot = Color(0xFF1F160A).copy(alpha = 0.96f * p.alpha),
        scanlines = true
    )
    // Tiny retro adventure prompt bar
    drawRoundRect(Color(0xFFFBBF24).copy(alpha = 0.78f * p.alpha), Offset(cx - mw * 0.28f, mTop + mh * 0.62f), Size(mw * 0.28f, s * 0.020f), CornerRadius(s * 0.006f))

    // Desktop floppy chassis base
    val bw = s * 0.86f
    val bh = s * 0.20f
    val bTop = mTop + mh + s * 0.03f
    drawMachinedRoundRect(Offset(cx - bw * 0.5f, bTop), Size(bw, bh), CornerRadius(s * 0.035f), p.satinBrush, p, stroke)
    // 3.5" floppy drive slot + eject button + amber HDD LED
    drawRoundRect(p.well, Offset(cx + bw * 0.08f, bTop + bh * 0.34f), Size(bw * 0.32f, bh * 0.24f), CornerRadius(s * 0.01f))
    drawRoundRect(p.capHi, Offset(cx + bw * 0.31f, bTop + bh * 0.66f), Size(bw * 0.08f, bh * 0.16f), CornerRadius(s * 0.006f))
    drawMicroVents(Offset(cx - bw * 0.40f, bTop + bh * 0.28f), Offset(cx - bw * 0.40f, bTop + bh * 0.74f), 4, Offset(s * 0.028f, 0f), p.seam, stroke * 0.8f)
    drawStatusLed(Offset(cx - bw * 0.16f, bTop + bh * 0.50f), s * 0.013f, Color(0xFFF59E0B), p.alpha)
}

private fun DrawScope.drawFlash(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.72f, shadowYOffsetRatio = 0.42f)
    val box = s * 0.74f
    val badgeBrush = Brush.linearGradient(
        listOf(lerp(Color(0xFFDC2626), p.shellHi, 0.36f), lerp(Color(0xFF7F1D1D), p.shellMid, 0.32f), p.shellLo)
    )
    drawMachinedRoundRect(Offset(cx - box * 0.5f, cy - box * 0.5f), Size(box, box), CornerRadius(s * 0.18f), badgeBrush, p, stroke)
    drawCircle(p.well.copy(alpha = 0.45f * p.alpha), s * 0.29f, Offset(cx, cy))
    drawCircle(p.rimBrush, s * 0.29f, Offset(cx, cy), style = Stroke(stroke * 0.9f))

    // Sculpted 3D lightning bolt with crisp catch-light
    val bolt = Path().apply {
        moveTo(cx + s * 0.08f, cy - s * 0.28f)
        lineTo(cx - s * 0.17f, cy + s * 0.03f)
        lineTo(cx + s * 0.015f, cy + s * 0.03f)
        lineTo(cx - s * 0.08f, cy + s * 0.28f)
        lineTo(cx + s * 0.18f, cy - s * 0.04f)
        lineTo(cx - s * 0.005f, cy - s * 0.04f)
        close()
    }
    drawPath(bolt, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.96f * p.alpha), Color(0xFFFDE68A).copy(alpha = 0.96f * p.alpha), Color(0xFFF59E0B).copy(alpha = 0.94f * p.alpha))))
    drawPath(bolt, Color.White.copy(alpha = 0.65f * p.alpha), style = Stroke(stroke * 0.5f, join = StrokeJoin.Round))
}

private fun DrawScope.drawKiriKiri(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.80f, shadowYOffsetRatio = 0.39f)
    val bw = s * 0.82f
    val bh = s * 0.64f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f

    // Open illustrated visual-novel grimoire with curved twin pages
    val book = Path().apply {
        moveTo(cx, top + s * 0.035f)
        quadraticTo(cx - bw * 0.26f, top - s * 0.025f, left, top + s * 0.045f)
        lineTo(left, top + bh - s * 0.02f)
        quadraticTo(cx - bw * 0.26f, top + bh - s * 0.065f, cx, top + bh)
        quadraticTo(cx + bw * 0.26f, top + bh - s * 0.065f, left + bw, top + bh - s * 0.02f)
        lineTo(left + bw, top + s * 0.045f)
        quadraticTo(cx + bw * 0.26f, top - s * 0.025f, cx, top + s * 0.035f)
        close()
    }
    drawMachinedPath(book, p.chassisBrush, p, stroke)

    // Center spine crease shadow
    drawLine(p.seam, Offset(cx, top + s * 0.035f), Offset(cx, top + bh), stroke * 1.4f)
    drawLine(p.rimLight.copy(alpha = 0.22f * p.alpha), Offset(cx + stroke, top + s * 0.04f), Offset(cx + stroke, top + bh - stroke), stroke * 0.6f)

    // Left illustrated art panel
    drawRecessedScreen(
        topLeft = Offset(left + bw * 0.08f, top + bh * 0.16f),
        size = Size(bw * 0.34f, bh * 0.64f),
        bezelPad = s * 0.012f,
        cornerR = s * 0.020f,
        palette = p,
        stroke = stroke,
        glowTop = lerp(Color(0xFFC084FC), p.accent, 0.5f).copy(alpha = 0.85f * p.alpha),
        glowBot = Color(0xFF3B0764).copy(alpha = 0.94f * p.alpha)
    )
    // Right dialogue typography bars
    val rx = cx + bw * 0.08f
    val rw = bw * 0.34f
    for (i in 0..4) {
        val barW = if (i == 4) rw * 0.58f else rw
        drawRoundRect(
            color = if (i == 0) p.accent.copy(alpha = 0.72f * p.alpha) else p.specWhite.copy(alpha = 0.36f * p.alpha),
            topLeft = Offset(rx, top + bh * (0.22f + i * 0.12f)),
            size = Size(barW, s * 0.020f),
            cornerRadius = CornerRadius(s * 0.01f)
        )
    }
    // Glowing ribbon bookmark
    val ribbon = Path().apply {
        moveTo(cx + s * 0.06f, top + bh - s * 0.04f)
        lineTo(cx + s * 0.13f, top + bh - s * 0.04f)
        lineTo(cx + s * 0.13f, top + bh + s * 0.11f)
        lineTo(cx + s * 0.095f, top + bh + s * 0.07f)
        lineTo(cx + s * 0.06f, top + bh + s * 0.11f)
        close()
    }
    drawPath(ribbon, p.accent.copy(alpha = 0.92f * p.alpha))
}

private fun DrawScope.drawAndroid(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.66f, shadowYOffsetRatio = 0.42f)
    val greenHi = lerp(Color(0xFF34D399), p.shellHi, 0.36f).copy(alpha = 0.98f * p.alpha)
    val greenMid = lerp(Color(0xFF10B981), p.shellMid, 0.42f).copy(alpha = 0.98f * p.alpha)
    val greenLo = lerp(Color(0xFF065F46), p.shellLo, 0.55f).copy(alpha = 0.98f * p.alpha)
    val bodyBrush = Brush.linearGradient(listOf(greenHi, greenMid, greenLo))

    // Twin angled pill antennae
    drawLine(bodyBrush, Offset(cx - s * 0.14f, cy - s * 0.24f), Offset(cx - s * 0.24f, cy - s * 0.40f), s * 0.036f, StrokeCap.Round)
    drawLine(bodyBrush, Offset(cx + s * 0.14f, cy - s * 0.24f), Offset(cx + s * 0.24f, cy - s * 0.40f), s * 0.036f, StrokeCap.Round)

    // Sculpted dome head
    val headW = s * 0.54f
    val headH = s * 0.44f
    val headPath = Path().apply {
        moveTo(cx - headW * 0.5f, cy - s * 0.08f)
        arcTo(Rect(Offset(cx - headW * 0.5f, cy - s * 0.08f - headH * 0.5f), Size(headW, headH)), 180f, 180f, false)
        close()
    }
    drawMachinedPath(headPath, bodyBrush, p, stroke)

    // Luminous eyes
    drawStatusLed(Offset(cx - s * 0.11f, cy - s * 0.18f), s * 0.022f, Color(0xFFE0F2FE), p.alpha)
    drawStatusLed(Offset(cx + s * 0.11f, cy - s * 0.18f), s * 0.022f, Color(0xFFE0F2FE), p.alpha)

    // Horizontal separation shadow & rounded torso + arms
    drawMachinedRoundRect(Offset(cx - s * 0.26f, cy - s * 0.025f), Size(s * 0.52f, s * 0.36f), CornerRadius(s * 0.065f), bodyBrush, p, stroke)
    drawMachinedRoundRect(Offset(cx - s * 0.39f, cy - s * 0.01f), Size(s * 0.09f, s * 0.26f), CornerRadius(s * 0.045f), bodyBrush, p, stroke * 0.85f)
    drawMachinedRoundRect(Offset(cx + s * 0.30f, cy - s * 0.01f), Size(s * 0.09f, s * 0.26f), CornerRadius(s * 0.045f), bodyBrush, p, stroke * 0.85f)
}

private fun DrawScope.drawGenericPad(cx: Float, cy: Float, s: Float, p: HardwarePalette, stroke: Float) {
    drawStudioStage(cx, cy, s, p, shadowWidthRatio = 0.84f, shadowYOffsetRatio = 0.36f)
    val pad = Path().apply {
        moveTo(cx - s * 0.26f, cy - s * 0.22f)
        lineTo(cx + s * 0.26f, cy - s * 0.22f)
        cubicTo(cx + s * 0.44f, cy - s * 0.22f, cx + s * 0.48f, cy + s * 0.16f, cx + s * 0.36f, cy + s * 0.32f)
        cubicTo(cx + s * 0.26f, cy + s * 0.38f, cx + s * 0.18f, cy + s * 0.16f, cx + s * 0.10f, cy + s * 0.12f)
        lineTo(cx - s * 0.10f, cy + s * 0.12f)
        cubicTo(cx - s * 0.18f, cy + s * 0.16f, cx - s * 0.26f, cy + s * 0.38f, cx - s * 0.36f, cy + s * 0.32f)
        cubicTo(cx - s * 0.48f, cy + s * 0.16f, cx - s * 0.44f, cy - s * 0.22f, cx - s * 0.26f, cy - s * 0.22f)
        close()
    }
    drawMachinedPath(pad, p.chassisBrush, p, stroke)
    drawDomedStick(Offset(cx - s * 0.22f, cy - s * 0.06f), s * 0.044f, p)
    drawSculptedDpad(Offset(cx - s * 0.10f, cy + s * 0.06f), s * 0.044f, p)
    drawFaceButtonCluster(Offset(cx + s * 0.22f, cy - s * 0.06f), s * 0.048f, p)
    drawDomedStick(Offset(cx + s * 0.10f, cy + s * 0.06f), s * 0.040f, p)
    drawStatusLed(Offset(cx, cy - s * 0.11f), s * 0.018f, p.accent, p.alpha)
}

/**
 * Era-accurate stylized cover placeholder for unscraped ROMs so the edge-to-edge box-art grid
 * still feels like a shelf of cohesive physical game cases instead of blank boxes.
 */
@Composable
fun BespokeConsoleCoverPlaceholder(
    title: String,
    consoleSlug: String,
    shortBadge: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.36f),
                        Color(0xFF101624),
                        Color(0xFF070A12)
                    ),
                    start = Offset.Zero,
                    end = Offset(420f, 640f)
                )
            )
    ) {
        // Metallic spine bar along the left edge simulating a physical game case
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(if (compact) 4.dp else 6.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.92f),
                            accentColor.copy(alpha = 0.40f),
                            accentColor.copy(alpha = 0.78f)
                        )
                    )
                )
        )

        // Subtle diagonal foil sheen
        val sheenPath = remember { Path() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            sheenPath.reset()
            sheenPath.moveTo(size.width * 0.18f, 0f)
            sheenPath.lineTo(size.width * 0.56f, 0f)
            sheenPath.lineTo(size.width * 0.08f, size.height)
            sheenPath.lineTo(0f, size.height)
            sheenPath.close()
            drawPath(
                path = sheenPath,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.11f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent
                    )
                )
            )
        }

        // Studio-lit hardware art centered on the cover placeholder
        ConsoleHardwareSilhouetteArt(
            slug = consoleSlug,
            accentColor = accentColor,
            alpha = 0.78f,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = if (compact) 16.dp else 28.dp)
                .size(if (compact) 62.dp else 94.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (compact) 9.dp else 12.dp,
                    end = if (compact) 7.dp else 10.dp,
                    top = if (compact) 7.dp else 10.dp,
                    bottom = if (compact) 7.dp else 10.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Embossed console header badge
            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(0.9.dp, accentColor.copy(alpha = 0.58f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = shortBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (compact) 8.5.sp else 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bold cover typography anchored in lower band
            Text(
                text = title,
                fontFamily = OutfitDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 11.sp else 13.5.sp,
                lineHeight = if (compact) 13.5.sp else 16.5.sp,
                color = TextPrimary,
                maxLines = if (compact) 2 else 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.78f))
            )
        }
    }
}
