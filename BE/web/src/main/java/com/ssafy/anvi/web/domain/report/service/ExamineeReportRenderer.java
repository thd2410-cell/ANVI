package com.ssafy.anvi.web.domain.report.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.format.DateTimeFormatter;

/**
 * 응시자 1명의 부정 행위 리포트를 PDF byte[]로 렌더링한다.
 * OpenPDF 직접 의존을 본 클래스에 격리 — ReportService는 PDF 라이브러리 모름.
 */
@Slf4j
@Component
public class ExamineeReportRenderer {

    private static final String FONT_PATH = "fonts/Pretendard-Regular.ttf";
    private static final String PLACEHOLDER_IMAGE_PATH = "images/no-image.png";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final VlmResultDisplayParser vlmResultDisplayParser = new VlmResultDisplayParser();

    /**
     * placeholder 이미지 byte[] 캐시.
     * - null: 아직 init 안 됨 (테스트에서 new로 생성 시)
     * - empty array: 파일 미존재/로드 실패 sentinel
     * - non-empty: 정상 로드된 바이트
     *
     * 운영 환경에선 @PostConstruct가 기동 시 채움. 단위 테스트는 new로 생성하므로 null 유지.
     */
    private volatile byte[] placeholderBytesCache;

    /**
     * Spring 기동 시 placeholder와 폰트 존재 여부를 즉시 체크 — startup log만 보고도 운영 상태 확인 가능.
     * 폰트 미존재 시 PDF 렌더가 통째로 실패하므로 가장 가시적인 WARN 로그를 남긴다.
     */
    @PostConstruct
    public void initRendererResources() {
        // 1. placeholder 이미지 — 정상 로드는 침묵, 미존재만 WARN
        ClassPathResource placeholderResource = new ClassPathResource(PLACEHOLDER_IMAGE_PATH);
        if (!placeholderResource.exists()) {
            log.warn("[report] placeholder image not found in classpath: {}", PLACEHOLDER_IMAGE_PATH);
            placeholderBytesCache = new byte[0];
        } else {
            try (InputStream is = placeholderResource.getInputStream()) {
                placeholderBytesCache = is.readAllBytes();
            } catch (IOException e) {
                log.warn("[report] failed to load placeholder image: {}", e.getMessage());
                placeholderBytesCache = new byte[0];
            }
        }

        // 2. 한글 폰트 — 미존재 시 PDF 렌더가 통째로 실패하므로 fail-fast.
        // Spring context 로드를 막아 배포 시점에 즉시 가시화한다.
        if (!new ClassPathResource(FONT_PATH).exists()) {
            throw new IllegalStateException(
                    "[report] korean font not found in classpath: " + FONT_PATH
                            + " — application startup aborted");
        }
    }

    // ANVI 브랜드 컬러 (메일 스타일 동기화)
    private static final Color BRAND_BLUE = new Color(0x1F, 0x5F, 0x97);   // #1F5F97
    private static final Color SECTION_BG = new Color(0xF7, 0xF9, 0xFC);   // #F7F9FC
    private static final Color BORDER_GRAY = new Color(0xDD, 0xDD, 0xDD);  // #DDDDDD
    private static final Color TEXT_DARK = new Color(0x33, 0x33, 0x33);    // #333333
    private static final Color TEXT_BODY = new Color(0x55, 0x55, 0x55);    // #555555
    private static final Color TEXT_MUTED = new Color(0x88, 0x88, 0x88);   // #888888

    public byte[] render(ExamineeReportContext ctx) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            // 좌우 마진은 헤더 바를 페이지 폭 끝까지 확장하고자 0 으로 두고, 카드 안쪽에서 인덴트.
            Document doc = new Document(PageSize.A4, 0, 0, 0, 50);
            PdfWriter.getInstance(doc, baos);
            doc.open();

            BaseFont base = loadKoreanBaseFont();
            Font logoFont = new Font(base, 22, Font.BOLD, Color.WHITE);
            Font titleFont = new Font(base, 18, Font.BOLD, TEXT_DARK);
            Font subtitleFont = new Font(base, 12, Font.NORMAL, TEXT_BODY);
            Font sectionFont = new Font(base, 13, Font.BOLD, BRAND_BLUE);
            Font bodyFont = new Font(base, 11, Font.NORMAL, TEXT_DARK);
            Font bodyMutedFont = new Font(base, 11, Font.NORMAL, TEXT_BODY);
            Font tableHeaderFont = new Font(base, 11, Font.BOLD, BRAND_BLUE);
            Font tableBodyFont = new Font(base, 10, Font.NORMAL, TEXT_DARK);
            Font detectionTitleFont = new Font(base, 10, Font.BOLD, BRAND_BLUE);
            Font footerFont = new Font(base, 9, Font.NORMAL, TEXT_MUTED);

            doc.add(buildHeaderBar(logoFont));
            doc.add(buildTitleBlock(ctx, titleFont, subtitleFont));
            doc.add(buildExamineeBlock(ctx, sectionFont, bodyFont, bodyMutedFont));
            doc.add(buildDetectionsBlock(ctx, sectionFont, tableHeaderFont, detectionTitleFont, tableBodyFont));
            doc.add(buildAppealBlock(ctx, sectionFont, bodyFont, bodyMutedFont, footerFont));

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            // ReportService가 응시자 1건 단위로 swallow + log → 별도 ErrorCode 미정의
            throw new IllegalStateException(
                    "PDF render failed for examinee=" + ctx.examineeId(), e);
        }
    }

    // ============================================================ blocks

    private PdfPTable buildHeaderBar(Font logoFont) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingAfter(0f);

        PdfPCell cell = new PdfPCell(new Phrase("ANVI", logoFont));
        cell.setBackgroundColor(BRAND_BLUE);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(20f);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setFixedHeight(64f);
        table.addCell(cell);
        return table;
    }

    private PdfPTable buildTitleBlock(ExamineeReportContext ctx, Font titleFont, Font subtitleFont) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(86);
        table.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.setSpacingBefore(28f);
        table.setSpacingAfter(20f);

        Paragraph title = new Paragraph(nullSafe(ctx.examTitle()) + " 부정행위 리포트", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(6f);

        String schedule = formatDate(ctx.scheduledStart()) + " ~ " + formatDate(ctx.scheduledEnd());
        Paragraph subtitle = new Paragraph(schedule, subtitleFont);
        subtitle.setAlignment(Element.ALIGN_CENTER);

        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.addElement(title);
        cell.addElement(subtitle);
        table.addCell(cell);
        return table;
    }

    private PdfPTable buildExamineeBlock(ExamineeReportContext ctx, Font sectionFont,
                                         Font bodyFont, Font bodyMutedFont) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(86);
        table.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.setSpacingAfter(16f);

        Paragraph section = new Paragraph("응시자 정보", sectionFont);
        section.setSpacingAfter(8f);

        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(SECTION_BG);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(16f);
        cell.addElement(section);
        cell.addElement(infoLine("이름", nullSafe(ctx.examineeName()), bodyFont, bodyMutedFont));
        cell.addElement(infoLine("이메일", nullSafe(ctx.examineeEmail()), bodyFont, bodyMutedFont));
        table.addCell(cell);
        return table;
    }

    private PdfPTable buildDetectionsBlock(ExamineeReportContext ctx, Font sectionFont,
                                           Font headerFont, Font detectionTitleFont, Font bodyFont) {
        PdfPTable wrapper = new PdfPTable(1);
        wrapper.setWidthPercentage(86);
        wrapper.setHorizontalAlignment(Element.ALIGN_CENTER);
        wrapper.setSpacingAfter(20f);

        Paragraph section = new Paragraph("부정행위 감지 로그", sectionFont);
        section.setSpacingAfter(10f);

        PdfPTable detection = new PdfPTable(new float[]{0.7f, 1.6f, 3.0f, 1.5f});
        detection.setWidthPercentage(100);
        detection.getDefaultCell().setBorder(Rectangle.NO_BORDER);

        addHeaderCell(detection, "로그 ID", headerFont);
        addHeaderCell(detection, "이미지", headerFont);
        addHeaderCell(detection, "감지 내용", headerFont);
        addHeaderCell(detection, "감지 시각", headerFont);

        for (ExamineeReportContext.DetectionEntry e : ctx.detections()) {
            addBodyCell(detection, e.logId() == null ? "" : e.logId().toString(), bodyFont);
            addImageCell(detection, e.imageBytes(), e.logId());
            addDetectionContentCell(detection, vlmResultDisplayParser.parse(e.vlmResult()), detectionTitleFont, bodyFont);
            addBodyCell(detection, formatDate(e.detectedAt()), bodyFont);
        }

        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.addElement(section);
        cell.addElement(detection);
        wrapper.addCell(cell);
        return wrapper;
    }

    private PdfPTable buildAppealBlock(ExamineeReportContext ctx, Font sectionFont,
                                       Font bodyFont, Font bodyMutedFont, Font footerFont) {
        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(86);
        table.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.setSpacingAfter(20f);

        Paragraph section = new Paragraph("이의 제기 안내", sectionFont);
        section.setSpacingAfter(8f);

        Paragraph note = new Paragraph(
                "본 리포트 결과에 대한 이의 제기는 아래 감독관 이메일로 직접 회신해 주세요.",
                bodyMutedFont);
        note.setSpacingAfter(10f);

        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(SECTION_BG);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(16f);
        cell.addElement(section);
        cell.addElement(note);
        cell.addElement(infoLine("감독관", nullSafe(ctx.proctorName()), bodyFont, bodyMutedFont));
        cell.addElement(infoLine("이메일", nullSafe(ctx.proctorEmail()), bodyFont, bodyMutedFont));
        if (ctx.proctorOrganization() != null && !ctx.proctorOrganization().isBlank()) {
            cell.addElement(infoLine("소속", ctx.proctorOrganization(), bodyFont, bodyMutedFont));
        }

        Paragraph footer = new Paragraph(
                "본 메일은 발신 전용입니다. 이의 제기는 위 감독관 이메일로 회신해 주세요.",
                footerFont);
        footer.setSpacingBefore(14f);
        footer.setAlignment(Element.ALIGN_LEFT);
        cell.addElement(footer);
        table.addCell(cell);
        return table;
    }

    // ============================================================ helpers

    private BaseFont loadKoreanBaseFont() {
        ClassPathResource resource = new ClassPathResource(FONT_PATH);
        if (!resource.exists()) {
            throw new IllegalStateException("Korean font not found in classpath: " + FONT_PATH);
        }
        try (InputStream is = resource.getInputStream()) {
            byte[] fontBytes = is.readAllBytes();
            return BaseFont.createFont(FONT_PATH, BaseFont.IDENTITY_H,
                    BaseFont.EMBEDDED, BaseFont.CACHED, fontBytes, null);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load Korean font: " + FONT_PATH, e);
        }
    }

    private Paragraph infoLine(String label, String value, Font bodyFont, Font labelFont) {
        Paragraph p = new Paragraph();
        p.add(new Phrase(label + " : ", labelFont));
        p.add(new Phrase(value, bodyFont));
        p.setSpacingAfter(3f);
        return p;
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
        cell.setPadding(8f);
        cell.setBorderWidthBottom(1.2f);
        cell.setBorderColorBottom(BRAND_BLUE);
        cell.setBorder(Rectangle.BOTTOM);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(7f);
        cell.setBorderWidthBottom(0.5f);
        cell.setBorderColorBottom(BORDER_GRAY);
        cell.setBorder(Rectangle.BOTTOM);
        table.addCell(cell);
    }

    private void addDetectionContentCell(PdfPTable table, VlmResultDisplayParser.DisplayContent content,
                                         Font titleFont, Font descriptionFont) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(7f);
        cell.setBorderWidthBottom(0.5f);
        cell.setBorderColorBottom(BORDER_GRAY);
        cell.setBorder(Rectangle.BOTTOM);

        Paragraph title = new Paragraph(nullSafe(content.title()), titleFont);
        title.setSpacingAfter(4f);
        cell.addElement(title);

        Paragraph description = new Paragraph(nullSafe(content.description()), descriptionFont);
        description.setLeading(0f, 1.25f);
        cell.addElement(description);

        table.addCell(cell);
    }

    /**
     * 감지 이미지 셀.
     * 우선순위: imageBytes 임베드 시도 → 실패하면 placeholder 임베드 → 그것도 실패하면 빈 셀.
     * PDF 생성 자체는 어떤 경우에도 멈추지 않는다.
     */
    private void addImageCell(PdfPTable table, byte[] imageBytes, Integer logId) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(5f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorderWidthBottom(0.5f);
        cell.setBorderColorBottom(BORDER_GRAY);
        cell.setBorder(Rectangle.BOTTOM);

        boolean embedded = false;
        if (imageBytes != null && imageBytes.length > 0) {
            embedded = tryEmbed(cell, imageBytes, logId, false);
        }
        if (!embedded) {
            byte[] placeholder = resolvePlaceholderBytes();
            if (placeholder.length > 0) {
                tryEmbed(cell, placeholder, logId, true);
            }
            // placeholder도 비어있거나 실패 → 빈 셀 그대로
        }
        table.addCell(cell);
    }

    /**
     * 이미지 byte[]를 PdfPCell에 임베드 시도. 실패 시 false 반환 + log warn.
     */
    private boolean tryEmbed(PdfPCell cell, byte[] bytes, Integer logId, boolean isPlaceholder) {
        try {
            Image image = Image.getInstance(bytes);
            image.scaleToFit(80f, 80f); // 셀 폭에 맞춰 최대 80x80 으로 축소
            cell.addElement(image);
            return true;
        } catch (Exception ex) {
            log.warn("[report] {} embed failed for logId={} reason={}",
                    isPlaceholder ? "placeholder" : "image",
                    logId, ex.getMessage());
            return false;
        }
    }

    /**
     * placeholder 캐시 read-only 접근. 운영에선 @PostConstruct가 채움 — 단위 테스트는 null 채로 빈 배열 반환.
     */
    private byte[] resolvePlaceholderBytes() {
        byte[] cached = placeholderBytesCache;
        return cached != null ? cached : new byte[0];
    }

    private String formatDate(java.time.LocalDateTime dt) {
        return dt == null ? "" : dt.format(DATE_FMT);
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
