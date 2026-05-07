package com.ssafy.anvi.app.domain.detection.controller;

import com.ssafy.anvi.app.domain.detection.controller.docs.DetectionControllerDocs;
import com.ssafy.anvi.app.domain.detection.dto.DetectionRequestDto;
import com.ssafy.anvi.app.domain.detection.dto.DetectionResponseDto;
import com.ssafy.anvi.app.domain.detection.service.DetectionService;
import com.ssafy.anvi.app.global.security.jwt.CurrentUser;
import com.ssafy.anvi.app.global.security.jwt.CustomUserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/app/detection-logs")
@RequiredArgsConstructor
public class DetectionController implements DetectionControllerDocs {
    private final DetectionService detectionService;

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DetectionResponseDto.Save save(
            @CurrentUser CustomUserPrincipal principal,
            @RequestPart("data") @Valid DetectionRequestDto.Save request,
            @RequestPart(value="image", required=false) MultipartFile image) {

        DetectionResponseDto.Save response = detectionService.save(principal.getExamineeId(), request, image);
        return response;
    }
}
