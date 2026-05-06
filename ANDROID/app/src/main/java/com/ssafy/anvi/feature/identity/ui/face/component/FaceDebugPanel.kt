package com.ssafy.anvi.feature.identity.ui.face.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.ai.face.FaceVerificationConfig
import com.ssafy.anvi.feature.identity.model.FaceVerificationUiState
import kotlin.math.roundToInt

private val PanelBg = Color(0xCC000000)
private val ChipBg = Color(0xB3000000)
private val LabelColor = Color(0xFFB0B0B0)
private val ValueColor = Color.White
private val PassColor = Color(0xFF4CD964)
private val FailColor = Color(0xFFFF6B6B)
private val NeutralColor = Color(0xFFFFD166)

@Composable
fun FaceDebugPanel(
    uiState: FaceVerificationUiState,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val frameThreshold = FaceVerificationConfig.SEQ_COUNT_TH

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
    ) {
        // 항상 보이는 1줄 요약 칩 (작아서 카메라 가리지 않음)
        Row(
            modifier = Modifier
                .background(ChipBg, RoundedCornerShape(14.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${pct(uiState.similarityScore)}",
                color = scoreColor(uiState.similarityScore, frameThreshold),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${uiState.acceptedFrames}/${uiState.targetFrames}",
                color = ValueColor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (expanded) "▲" else "▼",
                color = LabelColor,
                fontSize = 10.sp,
            )
        }

        if (expanded) {
            Spacer(Modifier.height(6.dp))
            FullDebugBlock(uiState)
        }
    }
}

@Composable
private fun FullDebugBlock(uiState: FaceVerificationUiState) {
    val frameThreshold = FaceVerificationConfig.SEQ_COUNT_TH
    val medianTh = FaceVerificationConfig.SEQ_MEDIAN_TH
    val minTh = FaceVerificationConfig.SEQ_MIN_TH
    val countRatio = FaceVerificationConfig.SEQ_COUNT_RATIO
    val stdMax = FaceVerificationConfig.SEQ_STD_MAX
    val target = FaceVerificationConfig.SEQ_TARGET
    val passingNeeded = (target * countRatio).toInt()
    val areaMin = FaceVerificationConfig.LIVE_FACE_AREA_MIN
    val areaMax = FaceVerificationConfig.LIVE_FACE_AREA_MAX
    val sampleHz = 1_000_000_000f / FaceVerificationConfig.SAMPLE_INTERVAL_NS

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PanelBg, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SectionLabel("판정 알고리즘")
        DebugLine("검출", "BlazeFace")
        DebugLine("임베딩", "MobileFaceNet 192-d")
        DebugLine("매칭", "cosine 시퀀스")
        DebugLine("샘플링", "${"%.1f".format(sampleHz)} fps · 최대 ${target}장")

        DividerThin()
        SectionLabel("현재 프레임")
        DebugLine(
            label = "유사도",
            value = pct(uiState.similarityScore),
            valueColor = scoreColor(uiState.similarityScore, frameThreshold),
            hint = "PASS ≥ ${pct(frameThreshold)}",
        )
        DebugLine(
            label = "얼굴 크기",
            value = pct(uiState.faceAreaRatio),
            valueColor = areaColor(uiState.faceAreaRatio, areaMin, areaMax),
            hint = "권장 ${pct(areaMin)}~${pct(areaMax)}",
        )
        if (uiState.rejectReason != null) {
            DebugLine(
                label = "거부",
                value = uiState.rejectReason,
                valueColor = FailColor,
            )
        }

        DividerThin()
        SectionLabel("시퀀스 (${uiState.acceptedFrames}/${uiState.targetFrames})")
        DebugLine(
            label = "통과",
            value = "${uiState.passingFrames}/${uiState.targetFrames}",
            valueColor = if (uiState.passingFrames >= passingNeeded) PassColor else NeutralColor,
            hint = "필요 ≥ $passingNeeded",
        )
        DebugLine(
            label = "median",
            value = score(uiState.medianScore),
            valueColor = scoreColor(uiState.medianScore, medianTh),
            hint = "≥ ${score(medianTh)}",
        )
        DebugLine(
            label = "min",
            value = score(uiState.minScore),
            valueColor = scoreColor(uiState.minScore, minTh),
            hint = "≥ ${score(minTh)}",
        )
        DebugLine(
            label = "std",
            value = score(uiState.stdScore),
            valueColor = stdColor(uiState.stdScore, stdMax),
            hint = "≤ ${score(stdMax)}",
        )

        DividerThin()
        DebugLine(
            label = "라이브니스",
            value = "${uiState.blinkCount} / ${uiState.blinkRequired}",
            valueColor = if (uiState.blinkSatisfied) PassColor else NeutralColor,
            hint = "눈 깜빡임 ${uiState.blinkRequired}회",
        )

        DividerThin()
        DebugLine(
            label = "신분증 임베딩",
            value = if (uiState.isReferenceReady) "준비됨" else "미준비",
            valueColor = if (uiState.isReferenceReady) PassColor else FailColor,
        )
        if (!uiState.isReferenceReady && uiState.referenceFailureReason != null) {
            DebugLine(
                label = "추출 실패",
                value = uiState.referenceFailureReason,
                valueColor = FailColor,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = LabelColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun DebugLine(
    label: String,
    value: String,
    valueColor: Color = ValueColor,
    hint: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = LabelColor,
            fontSize = 10.sp,
            modifier = Modifier.padding(end = 6.dp),
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = value,
                color = valueColor,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
            )
            if (hint != null) {
                Text(
                    text = hint,
                    color = LabelColor,
                    fontSize = 8.sp,
                )
            }
        }
    }
}

@Composable
private fun DividerThin() {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0x33FFFFFF)),
    )
}

private fun pct(v: Float): String = "${(v * 100).coerceAtLeast(0f).coerceAtMost(100f).roundToInt()}%"
private fun score(v: Float): String = "%.2f".format(v)

private fun scoreColor(v: Float, threshold: Float): Color = when {
    v <= 0f -> NeutralColor
    v >= threshold -> PassColor
    else -> FailColor
}

private fun stdColor(v: Float, threshold: Float): Color = when {
    v <= 0f -> NeutralColor
    v <= threshold -> PassColor
    else -> FailColor
}

private fun areaColor(v: Float, min: Float, max: Float): Color = when {
    v <= 0f -> NeutralColor
    v in min..max -> PassColor
    else -> FailColor
}

@Composable
fun FaceGuidanceText(
    uiState: FaceVerificationUiState,
    modifier: Modifier = Modifier,
) {
    val isInconsistent = uiState.acceptedFrames >= 2 &&
        (uiState.minScore < FaceVerificationConfig.SEQ_MIN_TH ||
            (uiState.medianScore - uiState.minScore) > 0.10f)
    val message = when {
        !uiState.isReferenceReady -> {
            val why = uiState.referenceFailureReason
            if (why != null) "신분증 임베딩 실패 — $why" else "신분증을 먼저 촬영해 주세요"
        }
        uiState.rejectReason != null -> uiState.rejectReason
        uiState.acceptedFrames == 0 -> "얼굴을 가이드선 안에 비춰 주세요"
        !uiState.blinkSatisfied -> "눈을 한 번 깜빡여 주세요 (${uiState.blinkCount}/${uiState.blinkRequired})"
        isInconsistent -> "정면을 일관되게 비춰 주세요 — ${uiState.acceptedFrames}/${uiState.targetFrames}"
        uiState.acceptedFrames < uiState.targetFrames ->
            "촬영 간격을 유지해 주세요 — ${uiState.acceptedFrames}/${uiState.targetFrames} 누적"
        else -> "분석 마무리 중..."
    }
    Box(
        modifier = modifier
            .background(Color(0xCC000000), RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = message,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
