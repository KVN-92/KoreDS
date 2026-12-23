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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.OutfitDisplayFamily
import com.example.ui.theme.TextPrimary
import java.util.Locale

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

/**
 * Crisp bespoke vector hardware silhouette drawn on a pure Compose [Canvas] for every supported
 * console system in KoreDS — zero bitmap bloat, razor-sharp at any DPI on both displays.
 */
@Composable
fun ConsoleHardwareSilhouetteArt(
    slug: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 0.90f
) {
    val silhouette = remember(slug) { silhouetteForConsoleSlug(slug) }
    val shellTop = Color.White.copy(alpha = 0.24f * alpha)
    val shellBot = Color.White.copy(alpha = 0.08f * alpha)
    val outline = accentColor.copy(alpha = 0.72f * alpha)
    val highlight = Color.White.copy(alpha = 0.56f * alpha)
    val screenGlow = accentColor.copy(alpha = 0.28f * alpha)
    val recess = Color.Black.copy(alpha = 0.45f * alpha)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)
        val stroke = (s * 0.026f).coerceIn(1.2f, 3.2f)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val shellBrush = Brush.verticalGradient(listOf(shellTop, shellBot))

        when (silhouette) {
            ConsoleHardwareSilhouette.NDS, ConsoleHardwareSilhouette.N3DS -> {
                val is3ds = silhouette == ConsoleHardwareSilhouette.N3DS
                val topW = s * (if (is3ds) 0.78f else 0.72f)
                val halfH = s * 0.34f
                val hingeGap = s * 0.055f
                val r = CornerRadius(s * 0.07f, s * 0.07f)
                // Upper clamshell lid
                val topY = cy - halfH - hingeGap * 0.5f
                drawRoundRect(shellBrush, Offset(cx - topW * 0.5f, topY), Size(topW, halfH), r)
                drawRoundRect(outline, Offset(cx - topW * 0.5f, topY), Size(topW, halfH), r, style = Stroke(stroke))
                // Upper screen
                val usW = topW * 0.74f
                val usH = halfH * 0.70f
                drawRoundRect(screenGlow, Offset(cx - usW * 0.5f, topY + halfH * 0.16f), Size(usW, usH), CornerRadius(s * 0.025f))
                drawRoundRect(highlight.copy(alpha = highlight.alpha * 0.45f), Offset(cx - usW * 0.5f, topY + halfH * 0.16f), Size(usW, usH), CornerRadius(s * 0.025f), style = Stroke(stroke * 0.65f))
                // Hinge bar
                drawRoundRect(outline.copy(alpha = outline.alpha * 0.8f), Offset(cx - topW * 0.48f, cy - hingeGap * 0.35f), Size(topW * 0.96f, hingeGap * 0.7f), CornerRadius(s * 0.03f))
                // Lower deck
                val botY = cy + hingeGap * 0.5f
                drawRoundRect(shellBrush, Offset(cx - topW * 0.5f, botY), Size(topW, halfH), r)
                drawRoundRect(outline, Offset(cx - topW * 0.5f, botY), Size(topW, halfH), r, style = Stroke(stroke))
                // Bottom touchscreen
                val bsW = topW * 0.46f
                val bsH = halfH * 0.70f
                drawRoundRect(screenGlow, Offset(cx - bsW * 0.5f, botY + halfH * 0.15f), Size(bsW, bsH), CornerRadius(s * 0.02f))
                // D-pad / circle pad
                drawDpad(Offset(cx - topW * 0.36f, botY + halfH * (if (is3ds) 0.58f else 0.46f)), s * 0.055f, highlight)
                if (is3ds) {
                    drawCircle(highlight, radius = s * 0.042f, center = Offset(cx - topW * 0.36f, botY + halfH * 0.30f))
                }
                // Face buttons
                drawAbxyDiamond(Offset(cx + topW * 0.36f, botY + halfH * 0.48f), s * 0.048f, highlight)
            }

            ConsoleHardwareSilhouette.GB, ConsoleHardwareSilhouette.GBC -> {
                val bw = s * 0.54f
                val bh = s * 0.84f
                val left = cx - bw * 0.5f
                val top = cy - bh * 0.5f
                drawRoundRect(shellBrush, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.07f))
                drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.07f), style = Stroke(stroke))
                // Screen bezel & LCD
                drawRoundRect(recess, Offset(left + bw * 0.13f, top + bh * 0.10f), Size(bw * 0.74f, bh * 0.36f), CornerRadius(s * 0.04f))
                drawRoundRect(screenGlow, Offset(left + bw * 0.22f, top + bh * 0.15f), Size(bw * 0.56f, bh * 0.26f), CornerRadius(s * 0.02f))
                if (silhouette == ConsoleHardwareSilhouette.GBC) {
                    drawLine(outline, Offset(left + bw * 0.22f, top + bh * 0.12f), Offset(left + bw * 0.78f, top + bh * 0.12f), strokeWidth = stroke * 0.9f)
                }
                drawDpad(Offset(left + bw * 0.27f, top + bh * 0.66f), s * 0.065f, highlight)
                drawCircle(outline, radius = s * 0.036f, center = Offset(left + bw * 0.76f, top + bh * 0.63f))
                drawCircle(outline, radius = s * 0.036f, center = Offset(left + bw * 0.62f, top + bh * 0.71f))
                // Speaker grille lines
                for (i in 0..3) {
                    val sx = left + bw * (0.62f + i * 0.065f)
                    drawLine(highlight.copy(alpha = highlight.alpha * 0.4f), Offset(sx, top + bh * 0.84f), Offset(sx + s * 0.03f, top + bh * 0.92f), strokeWidth = stroke * 0.6f, cap = StrokeCap.Round)
                }
            }

            ConsoleHardwareSilhouette.GBA -> {
                val bw = s * 0.92f
                val bh = s * 0.48f
                val left = cx - bw * 0.5f
                val top = cy - bh * 0.5f
                drawRoundRect(shellBrush, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.14f))
                drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.14f), style = Stroke(stroke))
                drawRoundRect(recess, Offset(cx - bw * 0.28f, top + bh * 0.14f), Size(bw * 0.56f, bh * 0.64f), CornerRadius(s * 0.04f))
                drawRoundRect(screenGlow, Offset(cx - bw * 0.22f, top + bh * 0.22f), Size(bw * 0.44f, bh * 0.48f), CornerRadius(s * 0.02f))
                drawDpad(Offset(left + bw * 0.12f, cy - bh * 0.02f), s * 0.065f, highlight)
                drawCircle(highlight, radius = s * 0.032f, center = Offset(left + bw * 0.88f, cy - bh * 0.09f))
                drawCircle(highlight, radius = s * 0.032f, center = Offset(left + bw * 0.81f, cy + bh * 0.06f))
            }

            ConsoleHardwareSilhouette.SWITCH -> {
                val bw = s * 0.94f
                val bh = s * 0.42f
                val left = cx - bw * 0.5f
                val top = cy - bh * 0.5f
                val joyW = bw * 0.17f
                // Left Joy-Con
                drawRoundRect(outline.copy(alpha = outline.alpha * 0.45f), Offset(left, top), Size(joyW, bh), CornerRadius(s * 0.09f))
                drawRoundRect(outline, Offset(left, top), Size(joyW, bh), CornerRadius(s * 0.09f), style = Stroke(stroke))
                drawCircle(highlight, s * 0.028f, Offset(left + joyW * 0.5f, top + bh * 0.30f))
                drawDpad(Offset(left + joyW * 0.5f, top + bh * 0.66f), s * 0.036f, highlight)
                // Right Joy-Con
                drawRoundRect(outline.copy(alpha = outline.alpha * 0.45f), Offset(left + bw - joyW, top), Size(joyW, bh), CornerRadius(s * 0.09f))
                drawRoundRect(outline, Offset(left + bw - joyW, top), Size(joyW, bh), CornerRadius(s * 0.09f), style = Stroke(stroke))
                drawAbxyDiamond(Offset(left + bw - joyW * 0.5f, top + bh * 0.30f), s * 0.034f, highlight)
                drawCircle(highlight, s * 0.028f, Offset(left + bw - joyW * 0.5f, top + bh * 0.66f))
                // Center tablet
                drawRoundRect(shellBrush, Offset(left + joyW + 2f, top), Size(bw - joyW * 2f - 4f, bh), CornerRadius(s * 0.02f))
                drawRoundRect(screenGlow, Offset(left + joyW + s * 0.045f, top + s * 0.035f), Size(bw - joyW * 2f - s * 0.09f, bh - s * 0.07f), CornerRadius(s * 0.015f))
                drawRoundRect(outline, Offset(left + joyW + 2f, top), Size(bw - joyW * 2f - 4f, bh), CornerRadius(s * 0.02f), style = Stroke(stroke))
            }

            ConsoleHardwareSilhouette.WIIU -> {
                val bw = s * 0.94f
                val bh = s * 0.48f
                val left = cx - bw * 0.5f
                val top = cy - bh * 0.5f
                drawRoundRect(shellBrush, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.11f))
                drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.11f), style = Stroke(stroke))
                drawRoundRect(screenGlow, Offset(cx - bw * 0.25f, top + bh * 0.16f), Size(bw * 0.50f, bh * 0.64f), CornerRadius(s * 0.025f))
                drawRoundRect(highlight.copy(alpha = highlight.alpha * 0.5f), Offset(cx - bw * 0.25f, top + bh * 0.16f), Size(bw * 0.50f, bh * 0.64f), CornerRadius(s * 0.025f), style = Stroke(stroke * 0.7f))
                drawCircle(highlight, s * 0.034f, Offset(left + bw * 0.13f, top + bh * 0.30f))
                drawDpad(Offset(left + bw * 0.13f, top + bh * 0.64f), s * 0.042f, highlight)
                drawCircle(highlight, s * 0.034f, Offset(left + bw * 0.87f, top + bh * 0.30f))
                drawAbxyDiamond(Offset(left + bw * 0.87f, top + bh * 0.64f), s * 0.038f, highlight)
            }

            ConsoleHardwareSilhouette.NES -> {
                val bw = s * 0.88f
                val bh = s * 0.40f
                val left = cx - bw * 0.5f
                val top = cy - bh * 0.5f
                drawRoundRect(shellBrush, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.04f))
                drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.04f), style = Stroke(stroke))
                drawRect(recess, Offset(left + bw * 0.33f, top + bh * 0.18f), Size(bw * 0.24f, bh * 0.64f))
                drawDpad(Offset(left + bw * 0.16f, cy), s * 0.075f, highlight)
                drawCircle(outline, s * 0.045f, Offset(left + bw * 0.72f, cy + bh * 0.08f))
                drawCircle(outline, s * 0.045f, Offset(left + bw * 0.85f, cy + bh * 0.08f))
            }

            ConsoleHardwareSilhouette.SNES -> {
                val bw = s * 0.90f
                val bh = s * 0.42f
                val left = cx - bw * 0.5f
                val top = cy - bh * 0.5f
                drawRoundRect(shellBrush, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.21f))
                drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.21f), style = Stroke(stroke))
                drawDpad(Offset(left + bw * 0.20f, cy), s * 0.072f, highlight)
                drawAbxyDiamond(Offset(left + bw * 0.78f, cy), s * 0.068f, highlight)
                // Center Select / Start slanted bars
                drawLine(highlight.copy(alpha = highlight.alpha * 0.7f), Offset(cx - s * 0.07f, cy + s * 0.04f), Offset(cx - s * 0.02f, cy - s * 0.02f), stroke * 1.4f, StrokeCap.Round)
                drawLine(highlight.copy(alpha = highlight.alpha * 0.7f), Offset(cx + s * 0.03f, cy + s * 0.04f), Offset(cx + s * 0.08f, cy - s * 0.02f), stroke * 1.4f, StrokeCap.Round)
            }

            ConsoleHardwareSilhouette.N64 -> {
                val path = Path().apply {
                    moveTo(cx - s * 0.36f, cy - s * 0.20f)
                    quadraticTo(cx, cy - s * 0.28f, cx + s * 0.36f, cy - s * 0.20f)
                    lineTo(cx + s * 0.42f, cy + s * 0.16f)
                    quadraticTo(cx + s * 0.34f, cy + s * 0.30f, cx + s * 0.24f, cy + s * 0.12f)
                    lineTo(cx + s * 0.12f, cy + s * 0.06f)
                    lineTo(cx + s * 0.08f, cy + s * 0.34f)
                    quadraticTo(cx, cy + s * 0.40f, cx - s * 0.08f, cy + s * 0.34f)
                    lineTo(cx - s * 0.12f, cy + s * 0.06f)
                    lineTo(cx - s * 0.24f, cy + s * 0.12f)
                    quadraticTo(cx - s * 0.34f, cy + s * 0.30f, cx - s * 0.42f, cy + s * 0.16f)
                    close()
                }
                drawPath(path, shellBrush)
                drawPath(path, outline, style = Stroke(stroke))
                drawDpad(Offset(cx - s * 0.24f, cy - s * 0.06f), s * 0.055f, highlight)
                drawCircle(highlight, s * 0.042f, Offset(cx, cy + s * 0.10f))
                drawAbxyDiamond(Offset(cx + s * 0.24f, cy - s * 0.08f), s * 0.048f, outline)
            }

            ConsoleHardwareSilhouette.GC -> {
                val cw = s * 0.62f
                val ch = s * 0.56f
                val left = cx - cw * 0.5f
                val top = cy - ch * 0.45f
                // Top bevel face
                val topFace = Path().apply {
                    moveTo(left + cw * 0.12f, top - s * 0.10f)
                    lineTo(left + cw * 0.88f, top - s * 0.10f)
                    lineTo(left + cw, top + s * 0.02f)
                    lineTo(left, top + s * 0.02f)
                    close()
                }
                drawPath(topFace, outline.copy(alpha = outline.alpha * 0.28f))
                drawPath(topFace, outline, style = Stroke(stroke))
                // Main cube body
                drawRoundRect(shellBrush, Offset(left, top), Size(cw, ch), CornerRadius(s * 0.05f))
                drawRoundRect(outline, Offset(left, top), Size(cw, ch), CornerRadius(s * 0.05f), style = Stroke(stroke))
                // Disc lid circle on front/top cue + 4 controller ports
                drawCircle(highlight.copy(alpha = highlight.alpha * 0.45f), s * 0.12f, Offset(cx, top + ch * 0.34f), style = Stroke(stroke * 0.8f))
                for (i in 0..3) {
                    val px = left + cw * (0.20f + i * 0.20f)
                    drawCircle(recess, s * 0.036f, Offset(px, top + ch * 0.72f))
                    drawCircle(outline, s * 0.036f, Offset(px, top + ch * 0.72f), style = Stroke(stroke * 0.55f))
                }
            }

            ConsoleHardwareSilhouette.WII -> {
                val bw = s * 0.26f
                val bh = s * 0.84f
                rotate(degrees = -7f, pivot = Offset(cx, cy)) {
                    drawRoundRect(shellBrush, Offset(cx - bw * 0.5f, cy - bh * 0.5f), Size(bw, bh), CornerRadius(s * 0.03f))
                    drawRoundRect(outline, Offset(cx - bw * 0.5f, cy - bh * 0.5f), Size(bw, bh), CornerRadius(s * 0.03f), style = Stroke(stroke))
                    // Glowing disc slot
                    drawLine(outline, Offset(cx + bw * 0.18f, cy - bh * 0.34f), Offset(cx + bw * 0.18f, cy + bh * 0.28f), stroke * 1.4f, StrokeCap.Round)
                    drawCircle(highlight, s * 0.022f, Offset(cx - bw * 0.20f, cy - bh * 0.36f))
                }
            }

            ConsoleHardwareSilhouette.PSX -> {
                drawDiscConsole(cx, cy, s, shellBrush, outline, highlight, screenGlow, stroke, lidRatio = 0.30f)
            }

            ConsoleHardwareSilhouette.PS2 -> {
                val bw = s * 0.34f
                val bh = s * 0.82f
                drawRoundRect(shellBrush, Offset(cx - bw * 0.5f, cy - bh * 0.5f), Size(bw, bh), CornerRadius(s * 0.025f))
                drawRoundRect(outline, Offset(cx - bw * 0.5f, cy - bh * 0.5f), Size(bw, bh), CornerRadius(s * 0.025f), style = Stroke(stroke))
                for (i in 0..5) {
                    val ly = cy - bh * 0.38f + i * s * 0.042f
                    drawLine(outline.copy(alpha = outline.alpha * 0.5f), Offset(cx - bw * 0.36f, ly), Offset(cx + bw * 0.10f, ly), stroke * 0.7f)
                }
                drawRect(screenGlow, Offset(cx + bw * 0.16f, cy - bh * 0.36f), Size(s * 0.045f, bh * 0.50f))
                drawRect(outline, Offset(cx - bw * 0.34f, cy + bh * 0.36f), Size(bw * 0.28f, s * 0.022f))
            }

            ConsoleHardwareSilhouette.PS3, ConsoleHardwareSilhouette.PS4 -> {
                val isPs4 = silhouette == ConsoleHardwareSilhouette.PS4
                val path = if (isPs4) {
                    Path().apply {
                        moveTo(cx - s * 0.38f, cy - s * 0.22f)
                        lineTo(cx + s * 0.44f, cy - s * 0.22f)
                        lineTo(cx + s * 0.34f, cy + s * 0.22f)
                        lineTo(cx - s * 0.46f, cy + s * 0.22f)
                        close()
                    }
                } else {
                    Path().apply {
                        moveTo(cx - s * 0.42f, cy + s * 0.20f)
                        quadraticTo(cx, cy - s * 0.34f, cx + s * 0.42f, cy + s * 0.20f)
                        close()
                    }
                }
                drawPath(path, shellBrush)
                drawPath(path, outline, style = Stroke(stroke))
                if (isPs4) {
                    drawLine(outline, Offset(cx - s * 0.40f, cy), Offset(cx + s * 0.38f, cy), stroke * 1.3f, StrokeCap.Round)
                } else {
                    drawLine(highlight.copy(alpha = highlight.alpha * 0.65f), Offset(cx - s * 0.30f, cy + s * 0.08f), Offset(cx + s * 0.30f, cy + s * 0.08f), stroke * 0.9f, StrokeCap.Round)
                }
            }

            ConsoleHardwareSilhouette.PSP, ConsoleHardwareSilhouette.PSVITA -> {
                val isVita = silhouette == ConsoleHardwareSilhouette.PSVITA
                val bw = s * 0.92f
                val bh = s * 0.44f
                val left = cx - bw * 0.5f
                val top = cy - bh * 0.5f
                drawRoundRect(shellBrush, Offset(left, top), Size(bw, bh), CornerRadius(bh * 0.5f))
                drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(bh * 0.5f), style = Stroke(stroke))
                drawRoundRect(screenGlow, Offset(cx - bw * 0.26f, top + bh * 0.14f), Size(bw * 0.52f, bh * 0.72f), CornerRadius(s * 0.025f))
                drawDpad(Offset(left + bw * 0.13f, cy - bh * (if (isVita) 0.12f else 0.02f)), s * 0.048f, highlight)
                drawAbxyDiamond(Offset(left + bw * 0.87f, cy - bh * (if (isVita) 0.12f else 0.02f)), s * 0.044f, highlight)
                if (isVita) {
                    drawCircle(highlight, s * 0.028f, Offset(left + bw * 0.15f, cy + bh * 0.20f))
                    drawCircle(highlight, s * 0.028f, Offset(left + bw * 0.85f, cy + bh * 0.20f))
                }
            }

            ConsoleHardwareSilhouette.XBOX, ConsoleHardwareSilhouette.XBOX360 -> {
                val is360 = silhouette == ConsoleHardwareSilhouette.XBOX360
                val bw = s * 0.86f
                val bh = s * 0.42f
                val left = cx - bw * 0.5f
                val top = cy - bh * 0.5f
                drawRoundRect(shellBrush, Offset(left, top), Size(bw, bh), CornerRadius(s * (if (is360) 0.10f else 0.04f)))
                drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(s * (if (is360) 0.10f else 0.04f)), style = Stroke(stroke))
                if (is360) {
                    // Iconic glowing ring of light
                    drawCircle(screenGlow, s * 0.11f, Offset(cx, cy))
                    drawCircle(outline, s * 0.10f, Offset(cx, cy), style = Stroke(stroke * 1.4f))
                    drawCircle(highlight, s * 0.045f, Offset(cx, cy))
                } else {
                    // Bold X-crest
                    drawLine(outline, Offset(left + bw * 0.14f, top + bh * 0.16f), Offset(left + bw * 0.86f, top + bh * 0.84f), stroke * 1.5f, StrokeCap.Round)
                    drawLine(outline, Offset(left + bw * 0.86f, top + bh * 0.16f), Offset(left + bw * 0.14f, top + bh * 0.84f), stroke * 1.5f, StrokeCap.Round)
                    drawCircle(outline, s * 0.09f, Offset(cx, cy))
                    drawCircle(highlight, s * 0.045f, Offset(cx, cy))
                }
            }

            ConsoleHardwareSilhouette.MD, ConsoleHardwareSilhouette.SATURN -> {
                drawDiscConsole(cx, cy, s, shellBrush, outline, highlight, screenGlow, stroke, lidRatio = if (silhouette == ConsoleHardwareSilhouette.MD) 0.25f else 0.34f)
            }

            ConsoleHardwareSilhouette.DC -> {
                drawDiscConsole(cx, cy, s, shellBrush, outline, highlight, screenGlow, stroke, lidRatio = 0.28f)
                // Signature Dreamcast spiral swirl cue
                drawCircle(outline, s * 0.10f, Offset(cx, cy), style = Stroke(stroke * 1.1f))
                drawCircle(outline, s * 0.055f, Offset(cx, cy), style = Stroke(stroke * 0.9f))
                drawCircle(highlight, s * 0.022f, Offset(cx, cy))
            }

            ConsoleHardwareSilhouette.ARCADE -> {
                val cab = Path().apply {
                    moveTo(cx - s * 0.28f, cy - s * 0.42f)
                    lineTo(cx + s * 0.28f, cy - s * 0.42f)
                    lineTo(cx + s * 0.28f, cy - s * 0.24f)
                    lineTo(cx + s * 0.34f, cy + s * 0.06f)
                    lineTo(cx + s * 0.28f, cy + s * 0.42f)
                    lineTo(cx - s * 0.28f, cy + s * 0.42f)
                    lineTo(cx - s * 0.34f, cy + s * 0.06f)
                    lineTo(cx - s * 0.28f, cy - s * 0.24f)
                    close()
                }
                drawPath(cab, shellBrush)
                drawPath(cab, outline, style = Stroke(stroke))
                // Marquee header
                drawRect(screenGlow, Offset(cx - s * 0.23f, cy - s * 0.37f), Size(s * 0.46f, s * 0.10f))
                // CRT screen
                drawRoundRect(recess, Offset(cx - s * 0.21f, cy - s * 0.20f), Size(s * 0.42f, s * 0.22f), CornerRadius(s * 0.03f))
                drawRoundRect(screenGlow, Offset(cx - s * 0.17f, cy - s * 0.17f), Size(s * 0.34f, s * 0.16f), CornerRadius(s * 0.02f))
                // Joystick + buttons
                drawLine(highlight, Offset(cx - s * 0.12f, cy + s * 0.12f), Offset(cx - s * 0.12f, cy + s * 0.05f), stroke)
                drawCircle(outline, s * 0.036f, Offset(cx - s * 0.12f, cy + s * 0.04f))
                drawCircle(highlight, s * 0.024f, Offset(cx + s * 0.07f, cy + s * 0.10f))
                drawCircle(outline, s * 0.024f, Offset(cx + s * 0.15f, cy + s * 0.08f))
            }

            ConsoleHardwareSilhouette.PICO8 -> {
                val cw = s * 0.62f
                val ch = s * 0.70f
                drawRoundRect(shellBrush, Offset(cx - cw * 0.5f, cy - ch * 0.5f), Size(cw, ch), CornerRadius(s * 0.06f))
                drawRoundRect(outline, Offset(cx - cw * 0.5f, cy - ch * 0.5f), Size(cw, ch), CornerRadius(s * 0.06f), style = Stroke(stroke))
                // Pixel 2x2 diamond logo
                val dot = s * 0.08f
                drawRect(outline, Offset(cx - dot * 0.5f, cy - dot * 1.45f), Size(dot, dot))
                drawRect(highlight, Offset(cx - dot * 1.45f, cy - dot * 0.5f), Size(dot, dot))
                drawRect(screenGlow, Offset(cx + dot * 0.45f, cy - dot * 0.5f), Size(dot, dot))
                drawRect(outline, Offset(cx - dot * 0.5f, cy + dot * 0.45f), Size(dot, dot))
            }

            ConsoleHardwareSilhouette.SCUMMVM -> {
                val mw = s * 0.78f
                val mh = s * 0.56f
                drawRoundRect(shellBrush, Offset(cx - mw * 0.5f, cy - mh * 0.55f), Size(mw, mh), CornerRadius(s * 0.06f))
                drawRoundRect(outline, Offset(cx - mw * 0.5f, cy - mh * 0.55f), Size(mw, mh), CornerRadius(s * 0.06f), style = Stroke(stroke))
                drawRoundRect(screenGlow, Offset(cx - mw * 0.38f, cy - mh * 0.42f), Size(mw * 0.76f, mh * 0.68f), CornerRadius(s * 0.03f))
                // Retro terminal base
                drawRoundRect(shellBrush, Offset(cx - mw * 0.56f, cy + mh * 0.14f), Size(mw * 1.12f, s * 0.14f), CornerRadius(s * 0.04f))
                drawRoundRect(outline, Offset(cx - mw * 0.56f, cy + mh * 0.14f), Size(mw * 1.12f, s * 0.14f), CornerRadius(s * 0.04f), style = Stroke(stroke))
            }

            ConsoleHardwareSilhouette.FLASH -> {
                val bolt = Path().apply {
                    moveTo(cx + s * 0.08f, cy - s * 0.40f)
                    lineTo(cx - s * 0.24f, cy + s * 0.04f)
                    lineTo(cx + s * 0.02f, cy + s * 0.04f)
                    lineTo(cx - s * 0.10f, cy + s * 0.40f)
                    lineTo(cx + s * 0.26f, cy - s * 0.06f)
                    lineTo(cx - s * 0.01f, cy - s * 0.06f)
                    close()
                }
                drawCircle(screenGlow, s * 0.40f, Offset(cx, cy))
                drawCircle(outline, s * 0.40f, Offset(cx, cy), style = Stroke(stroke))
                drawPath(bolt, highlight)
            }

            ConsoleHardwareSilhouette.KIRIKIRI -> {
                val bw = s * 0.68f
                val bh = s * 0.76f
                drawRoundRect(shellBrush, Offset(cx - bw * 0.5f, cy - bh * 0.5f), Size(bw, bh), CornerRadius(s * 0.05f))
                drawRoundRect(outline, Offset(cx - bw * 0.5f, cy - bh * 0.5f), Size(bw, bh), CornerRadius(s * 0.05f), style = Stroke(stroke))
                drawLine(outline, Offset(cx, cy - bh * 0.48f), Offset(cx, cy + bh * 0.48f), stroke * 0.9f)
                drawRoundRect(screenGlow, Offset(cx - bw * 0.36f, cy - bh * 0.34f), Size(bw * 0.72f, bh * 0.38f), CornerRadius(s * 0.025f))
                drawLine(highlight, Offset(cx - bw * 0.34f, cy + bh * 0.20f), Offset(cx + bw * 0.34f, cy + bh * 0.20f), stroke * 0.8f, StrokeCap.Round)
                drawLine(highlight.copy(alpha = highlight.alpha * 0.65f), Offset(cx - bw * 0.34f, cy + bh * 0.32f), Offset(cx + bw * 0.20f, cy + bh * 0.32f), stroke * 0.8f, StrokeCap.Round)
            }

            ConsoleHardwareSilhouette.ANDROID -> {
                drawRoundRect(shellBrush, Offset(cx - s * 0.28f, cy - s * 0.14f), Size(s * 0.56f, s * 0.46f), CornerRadius(s * 0.08f))
                drawRoundRect(outline, Offset(cx - s * 0.28f, cy - s * 0.14f), Size(s * 0.56f, s * 0.46f), CornerRadius(s * 0.08f), style = Stroke(stroke))
                drawArc(outline, startAngle = 180f, sweepAngle = 180f, useCenter = false, topLeft = Offset(cx - s * 0.24f, cy - s * 0.42f), size = Size(s * 0.48f, s * 0.44f), style = Stroke(stroke))
                drawCircle(highlight, s * 0.03f, Offset(cx - s * 0.10f, cy - s * 0.28f))
                drawCircle(highlight, s * 0.03f, Offset(cx + s * 0.10f, cy - s * 0.28f))
            }

            ConsoleHardwareSilhouette.GENERIC -> {
                val bw = s * 0.82f
                val bh = s * 0.48f
                drawRoundRect(shellBrush, Offset(cx - bw * 0.5f, cy - bh * 0.5f), Size(bw, bh), CornerRadius(s * 0.20f))
                drawRoundRect(outline, Offset(cx - bw * 0.5f, cy - bh * 0.5f), Size(bw, bh), CornerRadius(s * 0.20f), style = Stroke(stroke))
                drawDpad(Offset(cx - bw * 0.24f, cy), s * 0.068f, highlight)
                drawAbxyDiamond(Offset(cx + bw * 0.24f, cy), s * 0.064f, highlight)
            }
        }
    }
}

private fun DrawScope.drawDiscConsole(
    cx: Float,
    cy: Float,
    s: Float,
    shellBrush: Brush,
    outline: Color,
    highlight: Color,
    screenGlow: Color,
    stroke: Float,
    lidRatio: Float
) {
    val bw = s * 0.88f
    val bh = s * 0.56f
    val left = cx - bw * 0.5f
    val top = cy - bh * 0.5f
    drawRoundRect(shellBrush, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.08f))
    drawRoundRect(outline, Offset(left, top), Size(bw, bh), CornerRadius(s * 0.08f), style = Stroke(stroke))
    drawCircle(screenGlow, s * lidRatio, Offset(cx, cy))
    drawCircle(outline, s * lidRatio, Offset(cx, cy), style = Stroke(stroke * 0.9f))
    drawCircle(highlight.copy(alpha = highlight.alpha * 0.65f), s * 0.032f, Offset(left + bw * 0.14f, top + bh * 0.80f))
    drawCircle(highlight.copy(alpha = highlight.alpha * 0.65f), s * 0.032f, Offset(left + bw * 0.86f, top + bh * 0.80f))
}

private fun DrawScope.drawDpad(center: Offset, arm: Float, color: Color) {
    val thickness = arm * 0.56f
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - arm, center.y - thickness * 0.5f),
        size = Size(arm * 2f, thickness),
        cornerRadius = CornerRadius(thickness * 0.28f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(center.x - thickness * 0.5f, center.y - arm),
        size = Size(thickness, arm * 2f),
        cornerRadius = CornerRadius(thickness * 0.28f)
    )
}

private fun DrawScope.drawAbxyDiamond(center: Offset, spread: Float, color: Color) {
    val r = spread * 0.34f
    drawCircle(color, r, Offset(center.x, center.y - spread))
    drawCircle(color, r, Offset(center.x, center.y + spread))
    drawCircle(color, r, Offset(center.x - spread, center.y))
    drawCircle(color, r, Offset(center.x + spread, center.y))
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

        // Translucent hardware silhouette watermark in the upper-center
        ConsoleHardwareSilhouetteArt(
            slug = consoleSlug,
            accentColor = accentColor,
            alpha = 0.62f,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = if (compact) 16.dp else 28.dp)
                .size(if (compact) 58.dp else 88.dp)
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
