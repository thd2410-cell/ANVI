package com.ssafy.anvi.app.domain.auth.controller.docs;

import com.ssafy.anvi.app.domain.auth.dto.AuthRequestDto;
import com.ssafy.anvi.app.domain.auth.dto.AuthResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;

@Tag(name = "Auth", description = "응시자 인증 API")
public interface AuthControllerDocs {

    @Operation(
            summary = "응시자 PIN 로그인",
            description = "시험 링크 코드 + PIN 6자리로 인증 후 JWT를 발급합니다."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그인 성공"),
            @ApiResponse(
                    responseCode = "400",
                    description = "입력값 검증 실패 (COMMON-002)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": false,
                                      "code": "COMMON-002",
                                      "message": "입력값이 올바르지 않습니다.",
                                      "data": null,
                                      "errors": [
                                        {
                                          "field": "pinCode",
                                          "rejectedValue": "12",
                                          "reason": "PIN 코드는 숫자 6자리여야 합니다."
                                        }
                                      ]
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "시험 없음 (EXAM-001)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": false,
                                      "code": "EXAM-001",
                                      "message": "해당 시험을 찾을 수 없습니다.",
                                      "data": null,
                                      "errors": null
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "시험 접근 불가 (EXAM-002~004)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = {
                                    @ExampleObject(name = "EXAM-002 취소된 시험", value = """
                                            {
                                              "success": false,
                                              "code": "EXAM-002",
                                              "message": "취소된 시험입니다.",
                                              "data": null,
                                              "errors": null
                                            }
                                            """),
                                    @ExampleObject(name = "EXAM-003 입장 허용 시각 전", value = """
                                            {
                                              "success": false,
                                              "code": "EXAM-003",
                                              "message": "아직 입장 허용 시간이 되지 않았습니다.",
                                              "data": null,
                                              "errors": null
                                            }
                                            """),
                                    @ExampleObject(name = "EXAM-004 종료된 시험", value = """
                                            {
                                              "success": false,
                                              "code": "EXAM-004",
                                              "message": "이미 종료된 시험입니다.",
                                              "data": null,
                                              "errors": null
                                            }
                                            """)
                            }
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "PIN 불일치 (EXAMINEE-001)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": false,
                                      "code": "EXAMINEE-001",
                                      "message": "PIN이 올바르지 않습니다.",
                                      "data": null,
                                      "errors": null
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "최대 응시자 수 초과 (EXAM-005)",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": false,
                                      "code": "EXAM-005",
                                      "message": "최대 응시자 수를 초과하였습니다, 관리자에게 문의해주세요.",
                                      "data": null,
                                      "errors": null
                                    }
                                    """)
                    )
            )
    })
    AuthResponseDto.Login login(
            @Parameter(description = "시험 링크의 고유 코드 (exam.access_url)", example = "test-uuid-0001")
            @PathVariable String accessUrl,
            @Valid @RequestBody AuthRequestDto.Login request);
}
