package com.ssafy.anvi.app.domain.detection.service;

import com.ssafy.anvi.app.domain.detection.dto.DetectionRequestDto;
import com.ssafy.anvi.app.domain.detection.dto.DetectionResponseDto;
import com.ssafy.anvi.app.domain.detection.entity.DetectionLog;
import com.ssafy.anvi.app.domain.detection.entity.DetectionLogStatus;
import com.ssafy.anvi.app.domain.detection.repository.DetectionLogRepository;
import com.ssafy.anvi.app.domain.detection.repository.DetectionLogStatusRepository;
import com.ssafy.anvi.app.domain.exam.entity.Examinee;
import com.ssafy.anvi.app.domain.exam.repository.ExamineeRepository;
import com.ssafy.anvi.app.global.exception.BusinessException;
import com.ssafy.anvi.app.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DetectionServiceImplTest {

    @Mock ExamineeRepository examineeRepository;
    @Mock DetectionLogRepository detectionLogRepository;
    @Mock DetectionLogStatusRepository detectionLogStatusRepository;
    @SuppressWarnings("unchecked")
    @Mock RedisTemplate<String, Object> redisTemplate;
    @Mock S3Client s3Client;

    @InjectMocks DetectionServiceImpl detectionService;

    private static final Integer EXAMINEE_ID = 1;
    private static final Integer EXAM_ID = 7;
    private static final Integer LOG_ID = 101;

    private Examinee mockExaminee;
    private DetectionLog mockDetectionLog;

    @BeforeEach
    void setUp() {
        mockExaminee = mock(Examinee.class);
        mockDetectionLog = mock(DetectionLog.class);
        // @Value 필드는 Spring 컨텍스트 없이 직접 주입
        ReflectionTestUtils.setField(detectionService, "bucketName", "test-bucket");
    }

    // 공통 요청 생성 헬퍼
    private DetectionRequestDto.Save validRequest(Integer examineeId) {
        return new DetectionRequestDto.Save(
                examineeId,
                LocalDateTime.now(),
                "CHEATING",
                "VLM 판단: 휴대폰 사용 의심",
                "PHN_001",
                new BigDecimal("0.9345"),
                Map.of("class", "phone", "bbox", "[100,200,300,400]")
        );
    }

    // 공통 stub: 응시자 조회 + 로그/상태 저장
    private void stubSaveSuccess() {
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.of(mockExaminee));
        given(mockExaminee.getExamId()).willReturn(EXAM_ID);
        given(detectionLogRepository.save(any())).willReturn(mockDetectionLog);
        given(detectionLogStatusRepository.save(any())).willReturn(mock(DetectionLogStatus.class));
        given(mockDetectionLog.getId()).willReturn(LOG_ID);
        given(mockDetectionLog.getCreatedAt()).willReturn(LocalDateTime.now());
    }

    // ====== 정상 경로 ======

    @Test
    void save_이미지_없이_감지로그_저장_성공() {
        stubSaveSuccess();
        given(mockDetectionLog.getImageUrl()).willReturn(null);

        DetectionResponseDto.Save response = detectionService.save(EXAMINEE_ID, validRequest(EXAMINEE_ID), null);

        assertThat(response.logId()).isEqualTo(LOG_ID);
        assertThat(response.imageS3Key()).isNull();
        verify(redisTemplate).convertAndSend(eq("DETECTION_ALERT"), any());
        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void save_트랜잭션_동기화_활성시_Redis_afterCommit_발행() {
        stubSaveSuccess();
        given(mockDetectionLog.getImageUrl()).willReturn(null);
        TransactionSynchronizationManager.initSynchronization();

        try {
            DetectionResponseDto.Save response = detectionService.save(EXAMINEE_ID, validRequest(EXAMINEE_ID), null);

            assertThat(response.logId()).isEqualTo(LOG_ID);
            verify(redisTemplate, never()).convertAndSend(eq("DETECTION_ALERT"), any());

            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(TransactionSynchronization::afterCommit);

            verify(redisTemplate).convertAndSend(eq("DETECTION_ALERT"), any());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void save_유효한_이미지_포함_S3_업로드_성공() throws Exception {
        MultipartFile mockImage = mock(MultipartFile.class);
        given(mockImage.isEmpty()).willReturn(false);
        given(mockImage.getContentType()).willReturn("image/jpeg");
        given(mockImage.getSize()).willReturn(1024L);
        given(mockImage.getInputStream()).willReturn(new ByteArrayInputStream(new byte[]{1, 2, 3}));
        given(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .willReturn(PutObjectResponse.builder().build());

        stubSaveSuccess();
        given(mockDetectionLog.getImageUrl()).willReturn("logs/101/12345.jpg");

        DetectionResponseDto.Save response = detectionService.save(EXAMINEE_ID, validRequest(EXAMINEE_ID), mockImage);

        verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        verify(mockDetectionLog).updateImageUrl(any());
        assertThat(response.logId()).isEqualTo(LOG_ID);
        assertThat(response.imageS3Key()).isNotNull();
    }

    // ====== 예외 경로 ======

    @Test
    void save_JWT_examineeId_불일치_AUTH_FORBIDDEN() {
        DetectionRequestDto.Save request = validRequest(999); // body에 다른 examineeId

        assertThatThrownBy(() -> detectionService.save(EXAMINEE_ID, request, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.AUTH_FORBIDDEN));
    }

    @Test
    void save_응시자_없음_EXAMINEE_NOT_FOUND() {
        given(examineeRepository.findByIdAndDeletedFalse(EXAMINEE_ID)).willReturn(Optional.empty());

        assertThatThrownBy(() -> detectionService.save(EXAMINEE_ID, validRequest(EXAMINEE_ID), null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.EXAMINEE_NOT_FOUND));
    }

    // ====== S3 실패 시 로그 저장 유지 ======

    @Test
    void save_이미지_허용되지않는_형식_S3_스킵_로그_저장_유지() {
        MultipartFile mockImage = mock(MultipartFile.class);
        given(mockImage.isEmpty()).willReturn(false);
        given(mockImage.getContentType()).willReturn("image/gif"); // 허용되지 않는 형식

        stubSaveSuccess();
        given(mockDetectionLog.getImageUrl()).willReturn(null);

        DetectionResponseDto.Save response = detectionService.save(EXAMINEE_ID, validRequest(EXAMINEE_ID), mockImage);

        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        verify(mockDetectionLog, never()).updateImageUrl(any());
        assertThat(response.imageS3Key()).isNull();
        verify(redisTemplate).convertAndSend(eq("DETECTION_ALERT"), any()); // Redis는 정상 발행
    }

    @Test
    void save_이미지_크기_초과_S3_스킵_로그_저장_유지() {
        MultipartFile mockImage = mock(MultipartFile.class);
        given(mockImage.isEmpty()).willReturn(false);
        given(mockImage.getContentType()).willReturn("image/jpeg");
        given(mockImage.getSize()).willReturn(11L * 1024 * 1024); // 11MB — 10MB 초과

        stubSaveSuccess();
        given(mockDetectionLog.getImageUrl()).willReturn(null);

        DetectionResponseDto.Save response = detectionService.save(EXAMINEE_ID, validRequest(EXAMINEE_ID), mockImage);

        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        verify(mockDetectionLog, never()).updateImageUrl(any());
        assertThat(response.imageS3Key()).isNull();
    }

    @Test
    void save_S3_업로드_실패_예외_전파없이_로그_저장_유지() throws Exception {
        MultipartFile mockImage = mock(MultipartFile.class);
        given(mockImage.isEmpty()).willReturn(false);
        given(mockImage.getContentType()).willReturn("image/jpeg");
        given(mockImage.getSize()).willReturn(1024L);
        given(mockImage.getInputStream()).willReturn(new ByteArrayInputStream(new byte[]{1, 2, 3}));
        given(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .willThrow(new RuntimeException("S3 connection failed"));

        stubSaveSuccess();
        given(mockDetectionLog.getImageUrl()).willReturn(null);

        DetectionResponseDto.Save response = detectionService.save(EXAMINEE_ID, validRequest(EXAMINEE_ID), mockImage);

        verify(mockDetectionLog, never()).updateImageUrl(any());
        verify(redisTemplate).convertAndSend(eq("DETECTION_ALERT"), any()); // Redis는 정상 발행
        assertThat(response.logId()).isEqualTo(LOG_ID);
        assertThat(response.imageS3Key()).isNull();
    }
}
