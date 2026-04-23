package com.ssafy.anvi.feature.home.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.feature.home.presentation.ShortcutItem

private val HeroBlue = Color(0xFF1F5F97)
private val HeroText = Color(0xFF111317)
private val HeroBody = Color(0xFF6D7480)

@Composable
fun HomeHeroSection(
    shortcuts: List<ShortcutItem>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(34.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F7FF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFF6FAFF), Color(0xFFE8F1FB))
                    )
                )
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                BoxWithConstraints {
                    if (maxWidth < 360.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            HeroCopy()
                            HeroIllustration(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.42f)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroCopy(modifier = Modifier.weight(1f))
                            HeroIllustration(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .aspectRatio(1.18f)
                            )
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(shortcuts) { item ->
                        ShortcutChip(item = item)
                    }
                }

                ProgressAccentBar()
            }
        }
    }
}

@Composable
private fun HeroCopy(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "ANVI",
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            color = HeroText
        )

        Text(
            text = "빈틈없는 감독,\n간편한 시험 관리",
            fontSize = 21.sp,
            lineHeight = 29.sp,
            fontWeight = FontWeight.ExtraBold,
            color = HeroText
        )

        Text(
            text = "AI 기반 실시간 감독으로 더 공정하고 안전한 시험 환경을 제공합니다.",
            fontSize = 12.sp,
            lineHeight = 19.sp,
            color = HeroBody
        )
    }
}

@Composable
private fun ShortcutChip(item: ShortcutItem) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFE3EEFF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.badge,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = HeroBlue
                )
            }
            Text(
                text = item.label,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = HeroBody
            )
        }
    }
}

@Composable
private fun ProgressAccentBar() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.34f)
                .height(8.dp)
                .clip(CircleShape)
                .background(Color(0xFFD7DCE1))
        )
    }
}

@Composable
private fun HeroIllustration(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.82f)
                .height(102.dp)
                .rotate(6f)
        ) {
            DashboardCard()
        }

        FeatureTile(
            label = "AI 부정행위 감지",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp)
        )

        FeatureTile(
            label = "얼굴 인증",
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
        )

        FeatureTile(
            label = "시험 환경 분석",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 24.dp)
        )

        DeviceGroup(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        )

        PlantAccent(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 2.dp, bottom = 6.dp)
        )
    }
}

@Composable
private fun DashboardCard() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "실시간 시험 현황",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF667085)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBadge("대기", "48", Color(0xFFE5F1FF), HeroBlue)
                StatBadge("정상", "35", Color(0xFFE8F8EC), Color(0xFF23A259))
                StatBadge("이탈", "07", Color(0xFFFFE8E6), Color(0xFFE15B47))
                StatBadge("경고", "12", Color(0xFFFFF0D9), Color(0xFFCD8E26))
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailBar("입실 확인", 0.72f, Color(0xFFFFD6D1))
                DetailBar("신원 확인", 0.56f, Color(0xFFE8F8EC))
                DetailBar("환경 촬영", 0.44f, Color(0xFFFFF0D9))
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, background: Color, content: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, fontSize = 8.sp, color = Color(0xFF667085))
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = content)
    }
}

@Composable
private fun DetailBar(label: String, progress: Float, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 8.sp, color = Color(0xFF68707D))
            Text(text = "${(progress * 100).toInt()}%", fontSize = 8.sp, color = Color(0xFF98A2B3))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color(0xFFF3F5F7))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}

@Composable
private fun FeatureTile(label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.width(78.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE3EEFF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "A",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = HeroBlue
                )
            }
            Text(
                text = label,
                fontSize = 9.sp,
                lineHeight = 12.sp,
                color = Color(0xFF667085)
            )
        }
    }
}

@Composable
private fun DeviceGroup(modifier: Modifier = Modifier) {
    Box(modifier = modifier.height(130.dp)) {
        LaptopMockup(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp)
                .width(150.dp)
        )

        PhoneMockup(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 78.dp, bottom = 6.dp)
                .width(54.dp)
        )
    }
}

@Composable
private fun LaptopMockup(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.65f)
                .rotate(5f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FBFF)),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFF8FBFF), Color(0xFFE7EFFA))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                ShieldBadge(label = "ANVI")
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 8.dp)
                .width(124.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFD6DDE6))
        )
    }
}

@Composable
private fun PhoneMockup(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.aspectRatio(0.6f),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FCFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(Color.White, Color(0xFFE8F1FB))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            ShieldBadge(label = "AI")
        }
    }
}

@Composable
private fun ShieldBadge(label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = HeroBlue,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(modifier = Modifier.size(width = 40.dp, height = 46.dp)) {
            drawRoundRect(
                color = Color(0xFFDDEBFF),
                topLeft = Offset(4f, 4f),
                size = Size(size.width - 8f, size.height - 8f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawPath(
                path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * 0.5f, size.height * 0.18f)
                    lineTo(size.width * 0.78f, size.height * 0.28f)
                    lineTo(size.width * 0.7f, size.height * 0.7f)
                    lineTo(size.width * 0.5f, size.height * 0.86f)
                    lineTo(size.width * 0.3f, size.height * 0.7f)
                    lineTo(size.width * 0.22f, size.height * 0.28f)
                    close()
                },
                color = HeroBlue
            )
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.38f, size.height * 0.5f),
                end = Offset(size.width * 0.48f, size.height * 0.62f),
                strokeWidth = 4.5f
            )
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.48f, size.height * 0.62f),
                end = Offset(size.width * 0.66f, size.height * 0.38f),
                strokeWidth = 4.5f
            )
        }
    }
}

@Composable
private fun PlantAccent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(36.dp)
            .height(56.dp)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = Color(0xFFE6E8EB),
                topLeft = Offset(size.width * 0.18f, size.height * 0.68f),
                size = Size(size.width * 0.64f, size.height * 0.22f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawLine(
                color = Color(0xFF8D6E63),
                start = Offset(size.width * 0.5f, size.height * 0.72f),
                end = Offset(size.width * 0.5f, size.height * 0.28f),
                strokeWidth = 2.4f
            )
            drawOval(
                color = Color(0xFF69B66B),
                topLeft = Offset(size.width * 0.52f, size.height * 0.1f),
                size = Size(size.width * 0.3f, size.height * 0.24f)
            )
            drawOval(
                color = Color(0xFF84C76E),
                topLeft = Offset(size.width * 0.2f, size.height * 0.16f),
                size = Size(size.width * 0.32f, size.height * 0.22f)
            )
            drawOval(
                color = Color(0xFF5FAE62),
                topLeft = Offset(size.width * 0.12f, size.height * 0.32f),
                size = Size(size.width * 0.28f, size.height * 0.2f)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE6F1FB, widthDp = 412)
@Composable
private fun HomeHeroSectionPreview() {
    ANVITheme(dynamicColor = false) {
        HomeHeroSection(
            shortcuts = listOf(
                ShortcutItem("AI", "AI 부정행위 감지"),
                ShortcutItem("ON", "실시간 감독"),
                ShortcutItem("RT", "통계 리포트"),
                ShortcutItem("LK", "데이터 보안"),
                ShortcutItem("CL", "클라우드 기록")
            )
        )
    }
}
