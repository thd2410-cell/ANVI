package com.ssafy.anvi.web.global.s3;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;
import java.util.Optional;

/**
 * Converts stored S3 object keys into one-hour presigned GET URLs for browser display.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class S3ImageUrlSigner {

    private static final Duration SIGNATURE_DURATION = Duration.ofHours(1);

    private final S3Presigner s3Presigner;

    @Value("${anvi.s3.bucket}")
    private String bucket;

    public Optional<String> presignGetUrl(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(SIGNATURE_DURATION)
                .getObjectRequest(getObjectRequest)
                .build();

        try {
            return Optional.of(s3Presigner.presignGetObject(presignRequest).url().toString());
        } catch (RuntimeException e) {
            log.warn("[s3] image url presign failed bucket={} key={} reason={}", bucket, key, e.getMessage());
            return Optional.empty();
        }
    }
}
