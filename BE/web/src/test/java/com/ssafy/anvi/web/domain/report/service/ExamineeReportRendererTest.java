package com.ssafy.anvi.web.domain.report.service;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ExamineeReportRenderer 의 PDF 출력 검증.
 *
 * 폰트 파일 (src/main/resources/fonts/Pretendard-Regular.ttf) 이 없으면 모든 테스트는 자동 skip.
 * 폰트 추가 방법은 src/main/resources/fonts/README.md 참조.
 */
class ExamineeReportRendererTest {

    private ExamineeReportRenderer renderer;

    @BeforeEach
    void setUp() {
        renderer = new ExamineeReportRenderer();
        // 폰트 파일이 없으면 모든 테스트 skip — 운영/CI 환경에 따라 폰트 미배치 가능
        Assumptions.assumeTrue(
                new ClassPathResource("fonts/Pretendard-Regular.ttf").exists(),
                "Korean font ttf not found in classpath — skipping renderer tests");
    }

    @Test
    @DisplayName("정상 ctx → byte[] 반환 + PDF 매직 바이트 ('%PDF-') 시작.")
    void render_Success_StartsWithPdfMagic() {
        ExamineeReportContext ctx = sampleContext(
                List.of(detectionEntry(1, "응시자가 스마트폰을 보고 있음")));

        byte[] pdf = renderer.render(ctx);

        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
    }

    @Test
    @DisplayName("한글 텍스트 포함 ctx → IllegalStateException 없이 정상 렌더.")
    void render_KoreanText_NoThrow() {
        ExamineeReportContext ctx = sampleContext(
                List.of(detectionEntry(1, "시선이 화면 밖으로 이탈했음")));

        byte[] pdf = renderer.render(ctx);

        assertThat(pdf).isNotEmpty();
        // 한글 폰트 임베드는 PDF 내부 검증이 어려워 byte[] 비공백 + 매직 바이트로 대체
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
    }

    @Test
    @DisplayName("JSON vlmResult 포함 ctx → title/description 표시 포맷으로 정상 렌더.")
    void render_JsonVlmResult_NoThrow() {
        ExamineeReportContext ctx = sampleContext(
                List.of(detectionEntry(1, """
                        {"title":"휴대폰 소지","description":"응시자 우측 책상 위에 휴대폰이 보입니다.","confidence":92}
                        """)));

        byte[] pdf = renderer.render(ctx);

        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
    }

    @Test
    @DisplayName("detections 빈 list → 정상 렌더 (헤더만 있는 테이블).")
    void render_EmptyDetections_NoThrow() {
        ExamineeReportContext ctx = sampleContext(List.of());

        byte[] pdf = renderer.render(ctx);

        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
    }

    // ============================================================ fixtures

    private static ExamineeReportContext sampleContext(
            List<ExamineeReportContext.DetectionEntry> detections) {
        return new ExamineeReportContext(
                "중간고사",
                LocalDateTime.of(2026, 5, 1, 9, 0),
                LocalDateTime.of(2026, 5, 1, 11, 0),
                101, "홍길동", "hong@s.com",
                "감독관 A", "proc@s.com", "SSAFY",
                detections
        );
    }

    private static ExamineeReportContext.DetectionEntry detectionEntry(
            Integer logId, String vlmResult) {
        // imageBytes = null — 렌더러의 빈 셀 fallback 경로 검증.
        // 실제 이미지 임베드 경로는 통합 테스트에서 다룸.
        return new ExamineeReportContext.DetectionEntry(
                logId, vlmResult, null,
                LocalDateTime.of(2026, 5, 1, 10, 30));
    }
}
