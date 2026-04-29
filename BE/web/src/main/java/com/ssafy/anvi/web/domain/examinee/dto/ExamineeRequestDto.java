package com.ssafy.anvi.web.domain.examinee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class ExamineeRequestDto {

    @Schema(name = "ExamineeRegisterRequest")
    @Getter
    @NoArgsConstructor
    public static class Register {

        @Schema(description = "이름", example = "홍길동")
        @NotBlank(message = "이름은 필수입니다.")
        @Size(max = 10, message = "이름은 10자 이하여야 합니다.")
        private String name;

        @Schema(description = "이메일 (PIN 코드 발송 대상)", example = "hong@ssafy.com")
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 30, message = "이메일은 30자 이하여야 합니다.")
        private String email;
    }

    @Schema(name = "ExamineeUpdateRequest")
    @Getter
    @NoArgsConstructor
    public static class Update {

        /**
         * Optional 필드 — null 이면 "수정 안 함" 의도이므로 통과시킨다.
         * 단 빈 문자열("")이나 공백만 있는 입력("   ")은 데이터 무결성을 해치므로 거절.
         * @Pattern 은 null 에 대해서는 검증을 수행하지 않으므로 optional 의미를 깨지 않는다.
         */
        @Schema(description = "이름 (Optional, 공백/빈 문자열 불가)", example = "홍길동")
        @Pattern(regexp = ".*\\S.*", message = "이름은 공백만 입력할 수 없습니다.")
        @Size(max = 10, message = "이름은 10자 이하여야 합니다.")
        private String name;

        @Schema(description = "이메일 (Optional, 공백/빈 문자열 불가)", example = "hong@ssafy.com")
        @Pattern(regexp = ".*\\S.*", message = "이메일은 공백만 입력할 수 없습니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 30, message = "이메일은 30자 이하여야 합니다.")
        private String email;
    }
}
