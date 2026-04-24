package com.ssafy.anvi.web.global.mail;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "anvi.mail")
public record MailProperties(
        @NotBlank @Email String from,
        @NotBlank String fromName
) {
}
