package com.ssafy.anvi.web.domain.proctor.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class ProctorRequestDto {

    @Schema(name = "ProctorUpdateRequest")
    @Getter
    @NoArgsConstructor
    public static class Update {

        @Schema(description = "이름", example = "홍길동")
        @Size(max = 10, message = "이름은 10자 이하여야 합니다.")
        private String name;

        @Schema(description = "전화번호 (하이픈 제외 11자리)", example = "01012345678")
        @Pattern(regexp = "^$|^\\d{11}$", message = "전화번호는 11자리 숫자여야 합니다.")
        private String phone;

        @Schema(description = "소속 기관", example = "SSAFY")
        @Size(max = 20, message = "소속 기관은 20자 이하여야 합니다.")
        private String organization;
    }

    @Schema(name = "ProctorChangePasswordRequest")
    @Getter
    @NoArgsConstructor
    public static class ChangePassword {

        @Schema(description = "현재 비밀번호", example = "Admin1234!")
        @NotBlank(message = "현재 비밀번호는 필수입니다.")
        private String currentPassword;

        @Schema(description = "새 비밀번호 (영문+숫자+특수문자 8~30자)", example = "NewPass5678!")
        @NotBlank(message = "새 비밀번호는 필수입니다.")
        @Pattern(
                regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,30}$",
                message = "비밀번호는 영문, 숫자, 특수문자를 포함한 8~30자여야 합니다."
        )
        private String newPassword;
    }

    @Schema(name = "ProctorWithdrawRequest")
    @Getter
    @NoArgsConstructor
    public static class Withdraw {

        @Schema(description = "이메일로 받은 6자리 인증 코드", example = "123456")
        @NotBlank(message = "인증 코드는 필수입니다.")
        @Pattern(regexp = "^\\d{6}$", message = "인증 코드는 6자리 숫자입니다.")
        private String code;

        @Schema(description = "현재 비밀번호", example = "Admin1234!")
        @NotBlank(message = "현재 비밀번호는 필수입니다.")
        private String currentPassword;
    }
}
