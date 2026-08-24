package app.oro.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Icon geometry lifted 1:1 from the design prototype's inline SVGs
 * (Material-Symbols style, stroke 1.8, 24dp viewBox; check uses 16dp).
 * All shapes are single-color so Icon tint applies cleanly.
 */
object OroIcons {

    private const val STROKE = 1.8f

    val Mic: ImageVector by lazy {
        ImageVector.Builder(
            name = "OroMic", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f,
        ).apply {
            // Filled capsule: rect x9 y2.5 w6 h11 r3
            path(fill = SolidColor(Color.White)) {
                moveTo(9f, 5.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15f, 5.5f)
                lineTo(15f, 10.5f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9f, 10.5f)
                close()
            }
            // Bow + stem: M5.5 11.5a6.5 6.5 0 0 0 13 0  M12 18v3.2
            path(
                stroke = SolidColor(Color.White), strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5.5f, 11.5f)
                arcToRelative(6.5f, 6.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 13f, 0f)
                moveTo(12f, 18f)
                lineTo(12f, 21.2f)
            }
        }.build()
    }

    val Copy: ImageVector by lazy {
        ImageVector.Builder(
            name = "OroCopy", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.White), strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            ) {
                // rect x9 y9 w11 h12 r2.5
                moveTo(11.5f, 9f)
                lineTo(17.5f, 9f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20f, 11.5f)
                lineTo(20f, 18.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.5f, 21f)
                lineTo(11.5f, 21f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9f, 18.5f)
                lineTo(9f, 11.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 11.5f, 9f)
                close()
                // M6 15V5.5A2.5 2.5 0 0 1 8.5 3H15
                moveTo(6f, 15f)
                lineTo(6f, 5.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.5f, 3f)
                lineTo(15f, 3f)
            }
        }.build()
    }

    val Share: ImageVector by lazy {
        ImageVector.Builder(
            name = "OroShare", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.White), strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            ) {
                circle(cx = 6f, cy = 12f, r = 2.4f)
                circle(cx = 17f, cy = 5.5f, r = 2.4f)
                circle(cx = 17f, cy = 18.5f, r = 2.4f)
                moveTo(8.2f, 10.9f)
                lineToRelative(6.6f, -4f)
                moveTo(8.2f, 13.1f)
                lineToRelative(6.6f, 4f)
            }
        }.build()
    }

    val Clear: ImageVector by lazy {
        ImageVector.Builder(
            name = "OroClear", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.White), strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }.build()
    }

    val Tune: ImageVector by lazy {
        ImageVector.Builder(
            name = "OroTune", defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.White), strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(4f, 6.5f)
                lineTo(20f, 6.5f)
                moveTo(4f, 12f)
                lineTo(20f, 12f)
                moveTo(4f, 17.5f)
                lineTo(20f, 17.5f)
                circle(cx = 9.5f, cy = 6.5f, r = 2.2f)
                circle(cx = 15f, cy = 12f, r = 2.2f)
                circle(cx = 8f, cy = 17.5f, r = 2.2f)
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder(
            name = "OroCheck", defaultWidth = 16.dp, defaultHeight = 16.dp,
            viewportWidth = 16f, viewportHeight = 16f,
        ).apply {
            path(
                stroke = SolidColor(Color.White), strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(2.5f, 8.5f)
                lineToRelative(3.8f, 3.6f)
                lineTo(13.5f, 4f)
            }
        }.build()
    }

    private fun androidx.compose.ui.graphics.vector.PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - r, cy)
        close()
    }
}
