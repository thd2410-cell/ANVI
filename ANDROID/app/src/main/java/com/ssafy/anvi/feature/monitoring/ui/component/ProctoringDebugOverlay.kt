package com.ssafy.anvi.feature.monitoring.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.feature.monitoring.data.ProctoringPipelineState
import com.ssafy.anvi.feature.monitoring.data.Stage
import com.ssafy.anvi.feature.monitoring.data.StepStatus

/**
 * MonitoringScreen 위에 얹는 개발자용 파이프라인 상태 패널.
 * 응시자에게 보여줄 것이 아니라 개발 빌드에서만 표시.
 *
 * 표시 항목:
 * - 현재 stage (IDLE / PROCESSING / SENDING)
 * - 마지막 감지된 객체 + 시선
 * - VLM / Blur 단계별 상태와 latency
 * - 누적 전송 / busy-skip / 부정-아님-skip 카운터
 * - 마지막 evidence 의 VLM judgement (category·title·confidence)
 */
@Composable
fun ProctoringDebugOverlay(
    state: ProctoringPipelineState,
    modifier: Modifier = Modifier,
) {
    val stageColor = when (state.stage) {
        Stage.IDLE -> Color(0xFF7EE6BA)
        Stage.PROCESSING -> Color(0xFFFFB74D)
        Stage.SENDING -> Color(0xFF64B5F6)
    }
    Column(
        modifier = modifier
            .background(Color(0xCC0D0D0D), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("PIPE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(state.stage.name, color = stageColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "sent=${state.sentCount}  busy=${state.skippedDueToBusy}  notCheat=${state.skippedNotCheating}",
                color = Color(0xFFB0B0B0),
                fontSize = 11.sp,
            )
        }
        state.latestDetection?.let { d ->
            Text(
                "감지: ${d.className} (${(d.score * 100).toInt()}%) · 시선: ${state.latestGaze}",
                color = Color.White,
                fontSize = 11.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("VLM ${stepLabel(state.vlmStatus, state.vlmLatencyMs)}", color = stepColor(state.vlmStatus), fontSize = 11.sp)
            Text("BLUR ${stepLabel(state.blurStatus, state.blurLatencyMs)}", color = stepColor(state.blurStatus), fontSize = 11.sp)
        }
        state.lastEvidence?.let { ev ->
            val j = ev.judgement
            if (j != null) {
                Text(
                    "${j.category} · ${j.title} (${j.confidence}% ${j.confidenceLabel})",
                    color = Color(0xFFFFD180),
                    fontSize = 11.sp,
                )
                Text(
                    j.description.take(80) + if (j.description.length > 80) "…" else "",
                    color = Color(0xFFCFCFCF),
                    fontSize = 10.sp,
                )
            } else {
                val firstLine = ev.vlmRawResponse.lineSequence().firstOrNull().orEmpty().take(60)
                Text(
                    "JSON 파싱 실패 — 원문: $firstLine${if (firstLine.length >= 60) "…" else ""}",
                    color = Color(0xFFFF8A80),
                    fontSize = 10.sp,
                )
            }
        }
    }
}

private fun stepLabel(status: StepStatus, latencyMs: Long): String = when (status) {
    StepStatus.IDLE -> "—"
    StepStatus.RUNNING -> "running"
    StepStatus.DONE -> "${latencyMs}ms"
}

private fun stepColor(status: StepStatus): Color = when (status) {
    StepStatus.IDLE -> Color(0xFF888888)
    StepStatus.RUNNING -> Color(0xFFFFB74D)
    StepStatus.DONE -> Color(0xFF7EE6BA)
}
