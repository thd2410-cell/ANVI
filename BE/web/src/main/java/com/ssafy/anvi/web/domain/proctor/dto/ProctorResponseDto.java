package com.ssafy.anvi.web.domain.proctor.dto;

import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

public class ProctorResponseDto {

    @Schema(name = "ProctorProfileResponse")
    @Getter
    @Builder
    public static class Profile {

        @Schema(description = "감독관 ID", example = "1")
        private Integer proctorId;

        @Schema(description = "이메일", example = "admin@anvi.com")
        private String email;

        @Schema(description = "이름", example = "홍길동")
        private String name;

        @Schema(description = "전화번호", example = "01012345678")
        private String phone;

        @Schema(description = "소속 기관", example = "SSAFY")
        private String organization;

        @Schema(description = "관리자 여부", example = "false")
        private Boolean admin;

        @Schema(description = "마지막 로그인 일시", example = "2026-04-20T10:00:00")
        private LocalDateTime lastLoginAt;

        public static Profile from(Proctor proctor) {
            return Profile.builder()
                    .proctorId(proctor.getId())
                    .email(proctor.getEmail())
                    .name(proctor.getName())
                    .phone(proctor.getPhone())
                    .organization(proctor.getOrganization())
                    .admin(proctor.getAdmin())
                    .lastLoginAt(proctor.getLastLoginAt())
                    .build();
        }
    }

    @Schema(name = "ProctorUpdatedResponse")
    @Getter
    @Builder
    public static class Updated {

        @Schema(description = "감독관 ID", example = "1")
        private Integer proctorId;

        @Schema(description = "수정 일시", example = "2026-04-20T10:00:00")
        private LocalDateTime modifiedAt;

        public static Updated from(Proctor proctor) {
            return Updated.builder()
                    .proctorId(proctor.getId())
                    .modifiedAt(proctor.getUpdatedAt())
                    .build();
        }
    }

    @Schema(name = "ProctorMessageResponse")
    @Getter
    @Builder
    public static class Message {

        @Schema(description = "처리 결과 메시지", example = "비밀번호가 변경되었습니다.")
        private String message;

        public static Message of(String message) {
            return Message.builder().message(message).build();
        }
    }
}
