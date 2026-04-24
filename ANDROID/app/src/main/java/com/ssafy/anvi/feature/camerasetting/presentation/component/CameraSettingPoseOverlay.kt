package com.ssafy.anvi.feature.camerasetting.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun CameraSettingPoseOverlay(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val stroke = Stroke(
            width = size.minDimension * 0.009f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        val lineColor = Color.White.copy(alpha = 0.72f)

        val deskOuter = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.24f)
            lineTo(size.width * 0.55f, size.height * 0.12f)
            lineTo(size.width * 0.70f, size.height * 0.20f)
            lineTo(size.width * 0.27f, size.height * 0.29f)
            close()
        }
        drawPath(deskOuter, color = lineColor, style = stroke)

        val deskInner = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.23f)
            lineTo(size.width * 0.53f, size.height * 0.15f)
            lineTo(size.width * 0.63f, size.height * 0.20f)
            lineTo(size.width * 0.30f, size.height * 0.27f)
            close()
        }
        drawPath(deskInner, color = lineColor.copy(alpha = 0.58f), style = stroke)

        val body = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.30f)
            quadraticTo(size.width * 0.03f, size.height * 0.54f, size.width * 0.10f, size.height * 0.77f)
            quadraticTo(size.width * 0.18f, size.height * 0.91f, size.width * 0.43f, size.height * 0.93f)
            quadraticTo(size.width * 0.62f, size.height * 0.94f, size.width * 0.77f, size.height * 0.80f)
            quadraticTo(size.width * 0.86f, size.height * 0.72f, size.width * 0.96f, size.height * 0.76f)
        }
        drawPath(body, color = lineColor, style = stroke)

        val neckToHead = Path().apply {
            moveTo(size.width * 0.84f, size.height * 0.76f)
            quadraticTo(size.width * 0.90f, size.height * 0.66f, size.width * 1.00f, size.height * 0.68f)
        }
        drawPath(neckToHead, color = lineColor, style = stroke)

        drawCircle(
            color = lineColor,
            radius = size.minDimension * 0.12f,
            center = Offset(size.width * 1.07f, size.height * 0.66f),
            style = stroke,
        )

        val shoulder = Path().apply {
            moveTo(size.width * 0.58f, size.height * 0.80f)
            quadraticTo(size.width * 0.73f, size.height * 0.70f, size.width * 0.88f, size.height * 0.72f)
        }
        drawPath(shoulder, color = lineColor.copy(alpha = 0.84f), style = stroke)

        val arm = Path().apply {
            moveTo(size.width * 0.32f, size.height * 0.34f)
            quadraticTo(size.width * 0.34f, size.height * 0.49f, size.width * 0.33f, size.height * 0.69f)
        }
        drawPath(arm, color = lineColor.copy(alpha = 0.66f), style = stroke)

        val torsoGuide = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.38f)
            lineTo(size.width * 0.18f, size.height * 0.72f)
        }
        drawPath(torsoGuide, color = lineColor.copy(alpha = 0.55f), style = stroke)

        val backGuide = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.47f)
            quadraticTo(size.width * 0.12f, size.height * 0.53f, size.width * 0.11f, size.height * 0.62f)
        }
        drawPath(backGuide, color = lineColor.copy(alpha = 0.55f), style = stroke)

        val hand = Path().apply {
            moveTo(size.width * 0.39f, size.height * 0.28f)
            quadraticTo(size.width * 0.46f, size.height * 0.35f, size.width * 0.42f, size.height * 0.46f)
            moveTo(size.width * 0.42f, size.height * 0.46f)
            lineTo(size.width * 0.36f, size.height * 0.52f)
        }
        drawPath(hand, color = lineColor, style = stroke)
    }
}
