package com.ssafy.anvi.web.global.s3;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.io.IOException;
import java.util.Optional;

/**
 * S3의 이미지 객체를 byte[]로 다운로드한다.
 * ReportService.toDetectionEntry가 호출 — 감지 로그의 image_url(S3 key)를 PDF 임베드용 byte[]로 변환.
 * 다운로드 실패(key 미존재/권한/네트워크)는 모두 Optional.empty() + log.warn — 호출자가 fallback 처리.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class S3ImageDownloader {

    private final S3Client s3Client;

    @Value("${anvi.s3.bucket}")
    private String bucket;

    /**
     * S3 key로 객체를 다운로드해 byte[] 반환.
     * key가 null/blank이거나 다운로드 실패 시 Optional.empty() — 호출자가 fallback 처리.
     *
     * 입력은 항상 S3 object key(예: "detections/exam5_101_1002.jpg")만 허용.
     * 전체 URL/스킴 prefix는 미지원 — 운영 정책상 image_url 컬럼엔 key만 저장.
     */
    public Optional<byte[]> download(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        try (ResponseInputStream<GetObjectResponse> stream = s3Client.getObject(request)) {
            return Optional.of(stream.readAllBytes());
        } catch (NoSuchKeyException e) {
            log.warn("[s3] image not found bucket={} key={}", bucket, key);
            return Optional.empty();
        } catch (IOException | RuntimeException e) {
            log.warn("[s3] image download failed bucket={} key={} reason={}", bucket, key, e.getMessage());
            return Optional.empty();
        }
    }
}
