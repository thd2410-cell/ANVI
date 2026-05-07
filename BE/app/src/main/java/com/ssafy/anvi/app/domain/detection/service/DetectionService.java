package com.ssafy.anvi.app.domain.detection.service;

import com.ssafy.anvi.app.domain.detection.dto.DetectionRequestDto;
import com.ssafy.anvi.app.domain.detection.dto.DetectionResponseDto;
import org.springframework.web.multipart.MultipartFile;

public interface DetectionService {
    DetectionResponseDto.Save save(Integer examineeId, DetectionRequestDto.Save request, MultipartFile image);
}
