package com.ssafy.anvi.web.domain.auth.dto;

import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

public class AuthResponseDto {

    @Schema(name = "AuthSignUpResponse")
    @Getter
    @Builder
    public static class SignUp {

        @Schema(description = "감독관 ID", example = "1")
        private Integer proctorId;

        @Schema(description = "이메일", example = "admin@anvi.com")
        private String email;

        @Schema(description = "이름", example = "홍길동")
        private String name;

        public static SignUp from(Proctor proctor) {
            return SignUp.builder()
                    .proctorId(proctor.getId())
                    .email(proctor.getEmail())
                    .name(proctor.getName())
                    .build();
        }
    }

    @Schema(name = "AuthLoginResponse")
    @Getter
    @Builder
    public static class Login {

        @Schema(description = "Access Token")
        private String accessToken;

        @Schema(description = "감독관 ID", example = "1")
        private Integer proctorId;

        @Schema(description = "이름", example = "홍길동")
        private String name;

        @Schema(description = "관리자 여부", example = "false")
        private Boolean admin;

        public static Login of(Proctor proctor, String accessToken) {
            return Login.builder()
                    .accessToken(accessToken)
                    .proctorId(proctor.getId())
                    .name(proctor.getName())
                    .admin(proctor.getAdmin())
                    .build();
        }
    }

    @Schema(name = "AuthTokenResponse")
    @Getter
    @Builder
    public static class Token {

        @Schema(description = "Access Token")
        private String accessToken;

        public static Token of(String accessToken) {
            return Token.builder()
                    .accessToken(accessToken)
                    .build();
        }
    }

    @Schema(name = "AuthMessageResponse")
    @Getter
    @Builder
    public static class Message {

        @Schema(description = "처리 결과 메시지", example = "로그아웃되었습니다.")
        private String message;

        public static Message of(String message) {
            return Message.builder().message(message).build();
        }
    }
}
