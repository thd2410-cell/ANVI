package com.ssafy.anvi.feature.surroundings.ui.component

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.feature.surroundings.sensor.RotationTracker.Companion.MAX_SNAPSHOTS
import com.ssafy.anvi.feature.surroundings.sensor.RotationTracker.Companion.SNAPSHOT_INTERVAL_DEG
import com.ssafy.anvi.feature.surroundings.ui.EnvironmentSnapshot
import kotlin.math.max

private val ThumbWidth = 96.dp
private val ThumbHeight = 108.dp
private val CellGap = 10.dp
private val PanelBg = Color(0xCC1D1F24)
private val ThumbBg = Color(0x28000000)
private val ArrowColor = Color(0xFFF8F8F8)

@Composable
fun SnapshotStrip(
    snapshots: List<EnvironmentSnapshot>,
    modifier: Modifier = Modifier,
) {
    val byDegree = remember(snapshots) {
        snapshots.associateBy { it.degree }
    }
    val scrollState = rememberScrollState()
    val activeIndex = snapshots.size.coerceIn(0, MAX_SNAPSHOTS - 1)

    LaunchedEffect(snapshots.size) {
        if (snapshots.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Box(
        modifier = modifier
            .background(PanelBg, RoundedCornerShape(AppRadius.md))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .horizontalScroll(scrollState),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
            ) {
                ProgressArrow(
                    activeIndex = activeIndex,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(
                            x = (ThumbWidth + CellGap) * activeIndex + 14.dp,
                            y = 0.dp,
                        ),
                )
            }

            Row {
                repeat(MAX_SNAPSHOTS) { idx ->
                    val degree = (idx + 1) * SNAPSHOT_INTERVAL_DEG.toInt()
                    SnapshotCard(
                        degree = degree,
                        snapshot = byDegree[degree],
                        isActive = idx == activeIndex,
                    )
                    if (idx != MAX_SNAPSHOTS - 1) {
                        Box(modifier = Modifier.width(CellGap))
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotCard(
    degree: Int,
    snapshot: EnvironmentSnapshot?,
    isActive: Boolean,
) {
    val borderColor = if (snapshot != null) {
        AppColors.successText
    } else {
        AppColors.errorText
    }

    Box(
        modifier = Modifier
            .width(ThumbWidth)
            .height(ThumbHeight)
            .clip(RoundedCornerShape(AppRadius.md))
            .background(ThumbBg)
            .border(2.dp, borderColor, RoundedCornerShape(AppRadius.md)),
        contentAlignment = Alignment.Center,
    ) {
        if (snapshot != null) {
            val bitmap = remember(snapshot) {
                BitmapFactory.decodeByteArray(snapshot.jpegBytes, 0, snapshot.jpegBytes.size)
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "snapshot at $degree degrees",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            Text(
                text = "$degree°",
                color = AppColors.textInverse.copy(alpha = 0.55f),
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun ProgressArrow(
    activeIndex: Int,
    modifier: Modifier = Modifier,
) {
    val arrowWidth = max(60, 92 - (activeIndex % 3) * 8).dp
    Canvas(
        modifier = modifier
            .width(arrowWidth)
            .height(40.dp),
    ) {
        val centerY = size.height / 2f
        val startX = 4.dp.toPx()
        val endX = size.width - 18.dp.toPx()
        drawLine(
            color = ArrowColor,
            start = Offset(startX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = 3.dp.toPx(),
        )
        drawLine(
            color = ArrowColor,
            start = Offset(endX - 16.dp.toPx(), centerY - 12.dp.toPx()),
            end = Offset(endX, centerY),
            strokeWidth = 3.dp.toPx(),
        )
        drawLine(
            color = ArrowColor,
            start = Offset(endX - 16.dp.toPx(), centerY + 12.dp.toPx()),
            end = Offset(endX, centerY),
            strokeWidth = 3.dp.toPx(),
        )
    }
}
