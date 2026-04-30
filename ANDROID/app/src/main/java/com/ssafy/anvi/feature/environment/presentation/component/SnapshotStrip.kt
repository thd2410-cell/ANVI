package com.ssafy.anvi.feature.environment.presentation.component

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.feature.environment.presentation.EnvironmentSnapshot
import com.ssafy.anvi.feature.environment.sensor.RotationTracker.Companion.MAX_SNAPSHOTS
import com.ssafy.anvi.feature.environment.sensor.RotationTracker.Companion.SNAPSHOT_INTERVAL_DEG

private val CellWidth = 64.dp
private val CellHeight = 48.dp
private val CellGap = 4.dp
private val PanelBg = Color(0xCC1D1F24)

/**
 * 캡처 화면 하단의 12칸 가로 스트립. 각 칸은 30°/60°/.../360° 슬롯에 대응.
 *
 * **자동 스크롤**: snapshots.size 가 늘어날 때마다 끝까지 자동 스크롤.
 * 12칸은 화면 가로 길이보다 길어 마지막 칸이 잘리는 문제를 해결한다.
 *
 * **칸 상태**
 * - 비어있음: 회색 박스 + "30°" 같은 각도 라벨
 * - 캡처됨: 썸네일 + 우하단 초록 각도 칩 + 초록 테두리
 */
@Composable
fun SnapshotStrip(
    snapshots: List<EnvironmentSnapshot>,
    modifier: Modifier = Modifier,
) {
    val total = MAX_SNAPSHOTS
    val byDegree = remember(snapshots) {
        snapshots.associateBy { it.degree }
    }
    val scrollState = rememberScrollState()

    // 새 스냅샷이 들어올 때마다 끝까지 자동 스크롤 (사용자가 마지막 칸을 항상 볼 수 있게)
    LaunchedEffect(snapshots.size) {
        if (snapshots.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Row(
        modifier = modifier
            .background(PanelBg, RoundedCornerShape(AppRadius.smMd))
            .padding(vertical = 6.dp)
            .horizontalScroll(scrollState)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(CellGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { idx ->
            val degree = (idx + 1) * SNAPSHOT_INTERVAL_DEG.toInt()
            SnapshotCell(
                degree = degree,
                snapshot = byDegree[degree],
            )
        }
    }
}

@Composable
private fun SnapshotCell(
    degree: Int,
    snapshot: EnvironmentSnapshot?,
) {
    val captured = snapshot != null
    val borderColor = if (captured) AppColors.successText else Color(0x55FFFFFF)

    Box(
        modifier = Modifier
            .size(width = CellWidth, height = CellHeight)
            .clip(RoundedCornerShape(AppRadius.xs))
            .background(Color(0x33000000))
            .border(1.5.dp, borderColor, RoundedCornerShape(AppRadius.xs)),
        contentAlignment = Alignment.Center,
    ) {
        if (snapshot != null) {
            val bitmap = remember(snapshot) {
                BitmapFactory.decodeByteArray(snapshot.jpegBytes, 0, snapshot.jpegBytes.size)
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "snapshot at ${degree}°",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .background(AppColors.successText, RoundedCornerShape(AppRadius.xs))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "${degree}°",
                    color = AppColors.textInverse,
                    fontSize = 9.sp,
                )
            }
        } else {
            Text(
                text = "${degree}°",
                color = AppColors.textInverse,
                fontSize = 11.sp,
            )
        }
    }
}
