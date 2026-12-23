package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.unit.dp

/**
 * Custom geometric architectural vector icon set for KoreDS Console OS.
 * Designed on a precision 24x24 hardware grid with crisp 1.65dp technical strokes and
 * chamfered cuts so navigation chrome never resembles stock Android Material icons.
 */
object KoreOsIcons {
    private val ink = SolidColor(Color.White)

    private fun strokedIcon(
        name: String,
        strokeWidth: Float = 1.65f,
        block: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = "KoreOs.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = PathBuilder().apply(block).nodes,
            fill = null,
            stroke = ink,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Square,
            strokeLineJoin = StrokeJoin.Miter
        )
    }.build()

    private fun mixedIcon(
        name: String,
        fillPath: PathBuilder.() -> Unit,
        strokePath: (PathBuilder.() -> Unit)? = null,
        strokeWidth: Float = 1.6f
    ): ImageVector = ImageVector.Builder(
        name = "KoreOs.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = PathBuilder().apply(fillPath).nodes,
            fill = ink,
            pathFillType = PathFillType.EvenOdd
        )
        if (strokePath != null) {
            addPath(
                pathData = PathBuilder().apply(strokePath).nodes,
                fill = null,
                stroke = ink,
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Square,
                strokeLineJoin = StrokeJoin.Miter
            )
        }
    }.build()

    // ── Primary OS Navigation ───────────────────────────────────────────────

    val Home: ImageVector by lazy {
        strokedIcon("Home") {
            moveTo(4f, 10.5f)
            lineTo(12f, 4f)
            lineTo(20f, 10.5f)
            lineTo(20f, 19.5f)
            lineTo(14.5f, 19.5f)
            lineTo(14.5f, 14.5f)
            lineTo(9.5f, 14.5f)
            lineTo(9.5f, 19.5f)
            lineTo(4f, 19.5f)
            close()
        }
    }

    val HomeFilled: ImageVector by lazy {
        mixedIcon(
            name = "HomeFilled",
            fillPath = {
                moveTo(3.5f, 10.5f)
                lineTo(12f, 3.5f)
                lineTo(20.5f, 10.5f)
                lineTo(20.5f, 20f)
                lineTo(14.2f, 20f)
                lineTo(14.2f, 14.2f)
                lineTo(9.8f, 14.2f)
                lineTo(9.8f, 20f)
                lineTo(3.5f, 20f)
                close()
            }
        )
    }

    val Library: ImageVector by lazy {
        strokedIcon("Library") {
            // Precision handheld deck silhouette
            moveTo(4f, 7.5f)
            lineTo(17.5f, 7.5f)
            lineTo(20f, 10f)
            lineTo(20f, 16.5f)
            lineTo(6.5f, 16.5f)
            lineTo(4f, 14f)
            close()
            // D-pad crosshair
            moveTo(8.5f, 10.5f)
            lineTo(8.5f, 14f)
            moveTo(6.75f, 12.25f)
            lineTo(10.25f, 12.25f)
            // Twin action points
            moveTo(15.2f, 11.4f)
            lineTo(15.2f, 11.6f)
            moveTo(17.1f, 13.0f)
            lineTo(17.1f, 13.2f)
        }
    }

    val LibraryFilled: ImageVector by lazy {
        mixedIcon(
            name = "LibraryFilled",
            fillPath = {
                moveTo(3.5f, 7f)
                lineTo(17.8f, 7f)
                lineTo(20.5f, 9.7f)
                lineTo(20.5f, 17f)
                lineTo(6.2f, 17f)
                lineTo(3.5f, 14.3f)
                close()
                // Cut out D-pad & action dots
                moveTo(7.9f, 9.8f)
                lineTo(9.1f, 9.8f)
                lineTo(9.1f, 11.4f)
                lineTo(10.7f, 11.4f)
                lineTo(10.7f, 12.6f)
                lineTo(9.1f, 12.6f)
                lineTo(9.1f, 14.2f)
                lineTo(7.9f, 14.2f)
                lineTo(7.9f, 12.6f)
                lineTo(6.3f, 12.6f)
                lineTo(6.3f, 11.4f)
                lineTo(7.9f, 11.4f)
                close()
                moveTo(14.5f, 10.6f)
                lineTo(15.9f, 10.6f)
                lineTo(15.9f, 12f)
                lineTo(14.5f, 12f)
                close()
                moveTo(16.4f, 12.4f)
                lineTo(17.8f, 12.4f)
                lineTo(17.8f, 13.8f)
                lineTo(16.4f, 13.8f)
                close()
            }
        )
    }

    val Apps: ImageVector by lazy {
        strokedIcon("Apps") {
            // 2x2 architectural module matrix with chamfered top-right tile
            moveTo(4f, 4f); lineTo(10.5f, 4f); lineTo(10.5f, 10.5f); lineTo(4f, 10.5f); close()
            moveTo(13.5f, 4f); lineTo(18f, 4f); lineTo(20f, 6f); lineTo(20f, 10.5f); lineTo(13.5f, 10.5f); close()
            moveTo(4f, 13.5f); lineTo(10.5f, 13.5f); lineTo(10.5f, 20f); lineTo(4f, 20f); close()
            moveTo(13.5f, 13.5f); lineTo(20f, 13.5f); lineTo(20f, 20f); lineTo(13.5f, 20f); close()
        }
    }

    val AppsFilled: ImageVector by lazy {
        mixedIcon(
            name = "AppsFilled",
            fillPath = {
                moveTo(3.8f, 3.8f); lineTo(10.8f, 3.8f); lineTo(10.8f, 10.8f); lineTo(3.8f, 10.8f); close()
                moveTo(13.2f, 3.8f); lineTo(18.2f, 3.8f); lineTo(20.2f, 5.8f); lineTo(20.2f, 10.8f); lineTo(13.2f, 10.8f); close()
                moveTo(3.8f, 13.2f); lineTo(10.8f, 13.2f); lineTo(10.8f, 20.2f); lineTo(3.8f, 20.2f); close()
                moveTo(13.2f, 13.2f); lineTo(20.2f, 13.2f); lineTo(20.2f, 20.2f); lineTo(13.2f, 20.2f); close()
            }
        )
    }

    val Cloud: ImageVector by lazy {
        strokedIcon("Cloud") {
            // Chamfered uplink server vault glyph
            moveTo(4.5f, 6f); lineTo(17.5f, 6f); lineTo(19.5f, 8f); lineTo(19.5f, 11f); lineTo(4.5f, 11f); close()
            moveTo(4.5f, 13.5f); lineTo(19.5f, 13.5f); lineTo(19.5f, 18f); lineTo(6.5f, 18f); lineTo(4.5f, 16f); close()
            moveTo(7.5f, 8.5f); lineTo(9f, 8.5f)
            moveTo(7.5f, 15.8f); lineTo(9f, 15.8f)
            moveTo(15.5f, 8.5f); lineTo(16.5f, 8.5f)
        }
    }

    val CloudFilled: ImageVector by lazy {
        mixedIcon(
            name = "CloudFilled",
            fillPath = {
                moveTo(4f, 5.5f); lineTo(17.8f, 5.5f); lineTo(20f, 7.7f); lineTo(20f, 11.2f); lineTo(4f, 11.2f); close()
                moveTo(7f, 7.6f); lineTo(9.4f, 7.6f); lineTo(9.4f, 9f); lineTo(7f, 9f); close()
                moveTo(4f, 13f); lineTo(20f, 13f); lineTo(20f, 18.5f); lineTo(6.2f, 18.5f); lineTo(4f, 16.3f); close()
                moveTo(7f, 15f); lineTo(9.4f, 15f); lineTo(9.4f, 16.4f); lineTo(7f, 16.4f); close()
            }
        )
    }

    val Trophies: ImageVector by lazy {
        strokedIcon("Trophies") {
            // Precision octagonal medal / star emblem
            moveTo(8f, 4f); lineTo(16f, 4f); lineTo(18f, 6f); lineTo(18f, 11.5f)
            lineTo(12f, 15.5f); lineTo(6f, 11.5f); lineTo(6f, 6f); close()
            moveTo(12f, 15.5f); lineTo(12f, 19.5f)
            moveTo(8f, 19.5f); lineTo(16f, 19.5f)
            moveTo(6f, 7f); lineTo(3.5f, 7f); lineTo(3.5f, 10f); lineTo(6f, 11f)
            moveTo(18f, 7f); lineTo(20.5f, 7f); lineTo(20.5f, 10f); lineTo(18f, 11f)
        }
    }

    val TrophiesFilled: ImageVector by lazy {
        mixedIcon(
            name = "TrophiesFilled",
            fillPath = {
                moveTo(7.5f, 3.8f); lineTo(16.5f, 3.8f); lineTo(18.5f, 5.8f); lineTo(18.5f, 11.8f)
                lineTo(12f, 16f); lineTo(5.5f, 11.8f); lineTo(5.5f, 5.8f); close()
                moveTo(11f, 7.2f); lineTo(13f, 7.2f); lineTo(13f, 11.2f); lineTo(11f, 11.2f); close()
            },
            strokePath = {
                moveTo(12f, 15.5f); lineTo(12f, 19.5f)
                moveTo(8f, 19.5f); lineTo(16f, 19.5f)
                moveTo(5.5f, 7f); lineTo(3.2f, 7f); lineTo(3.2f, 10f); lineTo(5.5f, 10.8f)
                moveTo(18.5f, 7f); lineTo(20.8f, 7f); lineTo(20.8f, 10f); lineTo(18.5f, 10.8f)
            }
        )
    }

    val Downloads: ImageVector by lazy {
        strokedIcon("Downloads") {
            moveTo(12f, 4f); lineTo(12f, 14.5f)
            moveTo(7.8f, 10.8f); lineTo(12f, 15f); lineTo(16.2f, 10.8f)
            moveTo(4.5f, 16.5f); lineTo(4.5f, 19.5f); lineTo(19.5f, 19.5f); lineTo(19.5f, 16.5f)
        }
    }

    val DownloadsFilled: ImageVector by lazy {
        mixedIcon(
            name = "DownloadsFilled",
            fillPath = {
                moveTo(10.8f, 3.8f); lineTo(13.2f, 3.8f); lineTo(13.2f, 11.5f)
                lineTo(16.6f, 11.5f); lineTo(12f, 16.1f); lineTo(7.4f, 11.5f)
                lineTo(10.8f, 11.5f); close()
                moveTo(4f, 17.5f); lineTo(20f, 17.5f); lineTo(20f, 20f); lineTo(4f, 20f); close()
            }
        )
    }

    val Settings: ImageVector by lazy {
        strokedIcon("Settings") {
            // Precision industrial 3-slider rack glyph
            moveTo(4f, 6.5f); lineTo(20f, 6.5f)
            moveTo(4f, 12f); lineTo(20f, 12f)
            moveTo(4f, 17.5f); lineTo(20f, 17.5f)
            moveTo(8f, 4.7f); lineTo(10.5f, 4.7f); lineTo(10.5f, 8.3f); lineTo(8f, 8.3f); close()
            moveTo(14f, 10.2f); lineTo(16.5f, 10.2f); lineTo(16.5f, 13.8f); lineTo(14f, 13.8f); close()
            moveTo(6.5f, 15.7f); lineTo(9f, 15.7f); lineTo(9f, 19.3f); lineTo(6.5f, 19.3f); close()
        }
    }

    val SettingsFilled: ImageVector by lazy {
        mixedIcon(
            name = "SettingsFilled",
            fillPath = {
                moveTo(7.2f, 4.2f); lineTo(11.2f, 4.2f); lineTo(11.2f, 8.8f); lineTo(7.2f, 8.8f); close()
                moveTo(13.2f, 9.7f); lineTo(17.2f, 9.7f); lineTo(17.2f, 14.3f); lineTo(13.2f, 14.3f); close()
                moveTo(5.8f, 15.2f); lineTo(9.8f, 15.2f); lineTo(9.8f, 19.8f); lineTo(5.8f, 19.8f); close()
            },
            strokePath = {
                moveTo(3.8f, 6.5f); lineTo(20.2f, 6.5f)
                moveTo(3.8f, 12f); lineTo(20.2f, 12f)
                moveTo(3.8f, 17.5f); lineTo(20.2f, 17.5f)
            }
        )
    }

    // ── HUD, Home & Quick Settings Glyphs ───────────────────────────────────

    val Search: ImageVector by lazy {
        strokedIcon("Search") {
            moveTo(6.5f, 4.5f); lineTo(13f, 4.5f); lineTo(15.5f, 7f)
            lineTo(15.5f, 13f); lineTo(13f, 15.5f); lineTo(7f, 15.5f)
            lineTo(4.5f, 13f); lineTo(4.5f, 6.5f); close()
            moveTo(15f, 15f); lineTo(20f, 20f)
        }
    }

    val Widgets: ImageVector by lazy {
        strokedIcon("Widgets") {
            moveTo(4f, 4f); lineTo(11f, 4f); lineTo(11f, 9.5f); lineTo(4f, 9.5f); close()
            moveTo(13.5f, 4f); lineTo(20f, 4f); lineTo(20f, 13f); lineTo(13.5f, 13f); close()
            moveTo(4f, 12f); lineTo(11f, 12f); lineTo(11f, 20f); lineTo(4f, 20f); close()
            moveTo(13.5f, 15.5f); lineTo(20f, 15.5f); lineTo(20f, 20f); lineTo(13.5f, 20f); close()
        }
    }

    val Back: ImageVector by lazy {
        strokedIcon("Back") {
            moveTo(19f, 12f); lineTo(5.5f, 12f)
            moveTo(11f, 6.5f); lineTo(5.5f, 12f); lineTo(11f, 17.5f)
        }
    }

    val Close: ImageVector by lazy {
        strokedIcon("Close") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val Play: ImageVector by lazy {
        mixedIcon(
            name = "Play",
            fillPath = {
                moveTo(6.5f, 4.5f)
                lineTo(19.5f, 12f)
                lineTo(6.5f, 19.5f)
                close()
            }
        )
    }

    val Check: ImageVector by lazy {
        strokedIcon("Check", strokeWidth = 1.9f) {
            moveTo(4.5f, 12.5f)
            lineTo(9.5f, 17.5f)
            lineTo(19.5f, 6.5f)
        }
    }

    val Add: ImageVector by lazy {
        strokedIcon("Add", strokeWidth = 1.85f) {
            moveTo(12f, 4.5f); lineTo(12f, 19.5f)
            moveTo(4.5f, 12f); lineTo(19.5f, 12f)
        }
    }

    val Sparkle: ImageVector by lazy {
        strokedIcon("Sparkle") {
            moveTo(12f, 3.5f); lineTo(14.3f, 9.7f); lineTo(20.5f, 12f)
            lineTo(14.3f, 14.3f); lineTo(12f, 20.5f); lineTo(9.7f, 14.3f)
            lineTo(3.5f, 12f); lineTo(9.7f, 9.7f); close()
        }
    }

    val Star: ImageVector by lazy {
        mixedIcon(
            name = "Star",
            fillPath = {
                moveTo(12f, 3.5f); lineTo(14.6f, 8.8f); lineTo(20.5f, 9.6f)
                lineTo(16.2f, 13.8f); lineTo(17.2f, 19.6f); lineTo(12f, 16.8f)
                lineTo(6.8f, 19.6f); lineTo(7.8f, 13.8f); lineTo(3.5f, 9.6f)
                lineTo(9.4f, 8.8f); close()
            }
        )
    }

    val Wifi: ImageVector by lazy {
        strokedIcon("Wifi", strokeWidth = 1.75f) {
            moveTo(3.5f, 9f); lineTo(7.5f, 5.5f); lineTo(16.5f, 5.5f); lineTo(20.5f, 9f)
            moveTo(6.8f, 13f); lineTo(9.5f, 10.5f); lineTo(14.5f, 10.5f); lineTo(17.2f, 13f)
            moveTo(10.8f, 17f); lineTo(13.2f, 17f); lineTo(12f, 18.8f); close()
        }
    }

    val Bluetooth: ImageVector by lazy {
        strokedIcon("Bluetooth", strokeWidth = 1.7f) {
            moveTo(7f, 7.5f); lineTo(17f, 16.5f); lineTo(12f, 20.5f)
            lineTo(12f, 3.5f); lineTo(17f, 7.5f); lineTo(7f, 16.5f)
        }
    }

    val Brightness: ImageVector by lazy {
        strokedIcon("Brightness") {
            moveTo(9f, 9f); lineTo(15f, 9f); lineTo(15f, 15f); lineTo(9f, 15f); close()
            moveTo(12f, 3.5f); lineTo(12f, 6f)
            moveTo(12f, 18f); lineTo(12f, 20.5f)
            moveTo(3.5f, 12f); lineTo(6f, 12f)
            moveTo(18f, 12f); lineTo(20.5f, 12f)
            moveTo(6f, 6f); lineTo(7.6f, 7.6f)
            moveTo(16.4f, 16.4f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(16.4f, 7.6f)
            moveTo(7.6f, 16.4f); lineTo(6f, 18f)
        }
    }

    val Volume: ImageVector by lazy {
        strokedIcon("Volume") {
            moveTo(4f, 9.5f); lineTo(8.5f, 9.5f); lineTo(13.5f, 5f)
            lineTo(13.5f, 19f); lineTo(8.5f, 14.5f); lineTo(4f, 14.5f); close()
            moveTo(16.8f, 8.8f); lineTo(18.5f, 10.5f); lineTo(18.5f, 13.5f); lineTo(16.8f, 15.2f)
            moveTo(19.2f, 6.2f); lineTo(21f, 8.5f); lineTo(21f, 15.5f); lineTo(19.2f, 17.8f)
        }
    }

    val VolumeMuted: ImageVector by lazy {
        strokedIcon("VolumeMuted") {
            moveTo(4f, 9.5f); lineTo(8.5f, 9.5f); lineTo(13.5f, 5f)
            lineTo(13.5f, 19f); lineTo(8.5f, 14.5f); lineTo(4f, 14.5f); close()
            moveTo(16.5f, 9.5f); lineTo(21f, 14.5f)
            moveTo(21f, 9.5f); lineTo(16.5f, 14.5f)
        }
    }

    val SwapScreens: ImageVector by lazy {
        strokedIcon("SwapScreens") {
            moveTo(4.5f, 8.5f); lineTo(19.5f, 8.5f)
            moveTo(15.5f, 4.8f); lineTo(19.5f, 8.5f); lineTo(15.5f, 12.2f)
            moveTo(19.5f, 15.5f); lineTo(4.5f, 15.5f)
            moveTo(8.5f, 11.8f); lineTo(4.5f, 15.5f); lineTo(8.5f, 19.2f)
        }
    }

    val SleepScreen: ImageVector by lazy {
        strokedIcon("SleepScreen") {
            moveTo(15.5f, 4.5f)
            lineTo(9.5f, 4.5f)
            lineTo(5.5f, 9f)
            lineTo(5.5f, 15f)
            lineTo(9.5f, 19.5f)
            lineTo(18f, 19.5f)
            lineTo(13.5f, 15f)
            lineTo(13.5f, 9f)
            close()
        }
    }

    val WakeScreen: ImageVector by lazy {
        strokedIcon("WakeScreen") {
            moveTo(3.5f, 12f); lineTo(8.5f, 7f); lineTo(15.5f, 7f); lineTo(20.5f, 12f)
            lineTo(15.5f, 17f); lineTo(8.5f, 17f); close()
            moveTo(10f, 10f); lineTo(14f, 10f); lineTo(14f, 14f); lineTo(10f, 14f); close()
        }
    }

    val GamingDnd: ImageVector by lazy {
        strokedIcon("GamingDnd") {
            moveTo(6f, 4.5f); lineTo(18f, 4.5f); lineTo(20f, 6.5f)
            lineTo(20f, 17.5f); lineTo(18f, 19.5f); lineTo(6f, 19.5f)
            lineTo(4f, 17.5f); lineTo(4f, 6.5f); close()
            moveTo(8f, 12f); lineTo(16f, 12f)
        }
    }

    val Tune: ImageVector by lazy {
        strokedIcon("Tune") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(4f, 17f); lineTo(20f, 17f)
            moveTo(14f, 4.5f); lineTo(17.5f, 4.5f); lineTo(17.5f, 9.5f); lineTo(14f, 9.5f); close()
            moveTo(6.5f, 14.5f); lineTo(10f, 14.5f); lineTo(10f, 19.5f); lineTo(6.5f, 19.5f); close()
        }
    }

    // ── Settings Category Glyphs ────────────────────────────────────────────

    val Display: ImageVector by lazy {
        strokedIcon("Display") {
            moveTo(3.5f, 5f); lineTo(18.5f, 5f); lineTo(20.5f, 7f); lineTo(20.5f, 16f); lineTo(3.5f, 16f); close()
            moveTo(9f, 16f); lineTo(9f, 19.5f)
            moveTo(15f, 16f); lineTo(15f, 19.5f)
            moveTo(7f, 19.5f); lineTo(17f, 19.5f)
        }
    }

    val Appearance: ImageVector by lazy {
        strokedIcon("Appearance") {
            moveTo(12f, 3.5f); lineTo(20.5f, 12f); lineTo(12f, 20.5f); lineTo(3.5f, 12f); close()
            moveTo(12f, 7.5f); lineTo(16.5f, 12f); lineTo(12f, 16.5f); lineTo(7.5f, 12f); close()
        }
    }

    val Controller: ImageVector by lazy {
        strokedIcon("Controller") {
            moveTo(3.5f, 8f); lineTo(20.5f, 8f); lineTo(21f, 16.5f); lineTo(17f, 18.5f)
            lineTo(14.5f, 15.5f); lineTo(9.5f, 15.5f); lineTo(7f, 18.5f); lineTo(3f, 16.5f); close()
            moveTo(7.5f, 10.5f); lineTo(7.5f, 13.5f)
            moveTo(6f, 12f); lineTo(9f, 12f)
            moveTo(15.5f, 11.2f); lineTo(16.5f, 11.2f)
            moveTo(17f, 12.8f); lineTo(18f, 12.8f)
        }
    }

    val Storage: ImageVector by lazy {
        strokedIcon("Storage") {
            moveTo(3.5f, 6f); lineTo(10f, 6f); lineTo(12f, 8.5f); lineTo(20.5f, 8.5f)
            lineTo(20.5f, 18.5f); lineTo(3.5f, 18.5f); close()
            moveTo(3.5f, 11.5f); lineTo(20.5f, 11.5f)
        }
    }

    val Permissions: ImageVector by lazy {
        strokedIcon("Permissions") {
            moveTo(12f, 3.5f); lineTo(19.5f, 6.5f); lineTo(19.5f, 12.5f)
            lineTo(12f, 20.5f); lineTo(4.5f, 12.5f); lineTo(4.5f, 6.5f); close()
            moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15.5f, 9.5f)
        }
    }

    val Companion: ImageVector by lazy {
        strokedIcon("Companion") {
            moveTo(4.5f, 3.5f); lineTo(19.5f, 3.5f); lineTo(19.5f, 10.5f); lineTo(4.5f, 10.5f); close()
            moveTo(4.5f, 13.5f); lineTo(19.5f, 13.5f); lineTo(19.5f, 20.5f); lineTo(4.5f, 20.5f); close()
            moveTo(9f, 12f); lineTo(15f, 12f)
        }
    }

    val Emulator: ImageVector by lazy {
        strokedIcon("Emulator") {
            moveTo(6.5f, 6.5f); lineTo(17.5f, 6.5f); lineTo(17.5f, 17.5f); lineTo(6.5f, 17.5f); close()
            moveTo(10f, 10f); lineTo(14f, 10f); lineTo(14f, 14f); lineTo(10f, 14f); close()
            moveTo(9.5f, 3.5f); lineTo(9.5f, 6.5f)
            moveTo(14.5f, 3.5f); lineTo(14.5f, 6.5f)
            moveTo(9.5f, 17.5f); lineTo(9.5f, 20.5f)
            moveTo(14.5f, 17.5f); lineTo(14.5f, 20.5f)
            moveTo(3.5f, 9.5f); lineTo(6.5f, 9.5f)
            moveTo(3.5f, 14.5f); lineTo(6.5f, 14.5f)
            moveTo(17.5f, 9.5f); lineTo(20.5f, 9.5f)
            moveTo(17.5f, 14.5f); lineTo(20.5f, 14.5f)
        }
    }

    val Updates: ImageVector by lazy {
        strokedIcon("Updates") {
            moveTo(12f, 3.5f); lineTo(19.5f, 7.8f); lineTo(19.5f, 16.2f)
            lineTo(12f, 20.5f); lineTo(4.5f, 16.2f); lineTo(4.5f, 7.8f); close()
            moveTo(12f, 8f); lineTo(12f, 15f)
            moveTo(8.8f, 12f); lineTo(12f, 15.2f); lineTo(15.2f, 12f)
        }
    }
}
