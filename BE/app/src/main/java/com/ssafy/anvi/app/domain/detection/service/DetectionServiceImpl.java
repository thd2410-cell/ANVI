package com.ssafy.anvi.app.domain.detection.service;

import com.ssafy.anvi.app.domain.detection.dto.DetectionRequestDto;
import com.ssafy.anvi.app.domain.detection.dto.DetectionResponseDto;
import com.ssafy.anvi.app.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.app.domain.detection.entity.DetectionLogStatus;
import com.ssafy.anvi.app.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.app.domain.detection.repository.DetectionLogStatusRepository;
import com.ssafy.anvi.app.domain.detection.type.DetectionStatusCode;
import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DetectionServiceImpl implements DetectionService {
    private final ExamineeRepository examineeRepository;
    private final DetectionLogRepository detectionLogRepository;
    private final DetectionLogStatusRepository detectionLogStatusRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final S3Client s3Client;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    private static final String CHANNEL_DETECTION = "DETECTION_ALERT";
    private static final long MAX_IMAGE_SIZE = 10L * 1024 * 1024; // 10MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png");

    @Override
    @Transactional
    public DetectionResponseDto.Save save(Integer examineeId, DetectionRequestDto.Save request, MultipartFile image) {
        // 로그인 정보와 body에 있는 id 검증 => app 의 실수 방지
        if(!examineeId.equals(request.examineeId()))
            throw new BusinessException(ErrorCode.AUTH_FORBIDDEN);

        Examinee examinee = examineeRepository.findByIdAndDeletedFalse(examineeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXAMINEE_NOT_FOUND));

        DetectionLog detectionLog = detectionLogRepository.save(DetectionLog.create(
                examineeId,
                request.detectedAt(),
                request.detectionType(),
                request.vlmResult(),
                request.vlmScenario(),
                request.confidence(),
                request.rawInference()
        ));

        detectionLogStatusRepository.save(DetectionLogStatus.of(detectionLog.getId(), DetectionStatusCode.PENDING.dbCode()));

        if(image != null && !image.isEmpty())
            uploadImageToS3(detectionLog, image);

        publishDetectionAlertAfterCommit(Map.of(
                "type", "DETECTION_ALERT",
                "examId", examinee.getExamId(),
                "examineeId", examineeId,
                "logId", detectionLog.getId(),
                "detectionType", request.detectionType(),
                "confidence", request.confidence() != null ? request.confidence() : 0.0
        ));

        return DetectionResponseDto.Save.from(detectionLog);
    }

    // =========== private helper method
    private void publishDetectionAlertAfterCommit(Map<String, Object> payload) {
        if(!TransactionSynchronizationManager.isSynchronizationActive()) {
            redisTemplate.convertAndSend(CHANNEL_DETECTION, payload);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                redisTemplate.convertAndSend(CHANNEL_DETECTION, payload);
            }
        });
    }

    private void uploadImageToS3(DetectionLog detectionLog, MultipartFile image) {
        String contentType = image.getContentType();

        if(contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            log.warn("[S3] 지원하지 않는 이미지 형식 logId={} contentType={}", detectionLog.getId(), contentType);
            return;
        }

        if(image.getSize() > MAX_IMAGE_SIZE) {
            log.warn("[S3] 이미지 크기 초과 logId={} size={}", detectionLog.getId(), image.getSize());
            return;
        }

        String ext = contentType.equals("image/png") ? "png" : "jpg";
        String s3Key = String.format("logs/%d/%d.%s", detectionLog.getId(), System.currentTimeMillis(), ext);

        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucketName)
                        .key(s3Key)
                        .contentType(contentType)
                        .contentLength(image.getSize())
                        .build(),
                    RequestBody.fromInputStream(image.getInputStream(), image.getSize())
            );

            detectionLog.updateImageUrl(s3Key);
        } catch(Exception e) {
            log.error("[S3] 업로드 실패 logId={} key={}", detectionLog.getId(), s3Key, e);
        }
    }
}
