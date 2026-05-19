package com.ssafy.anvi.web.domain.report.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VlmResultDisplayParserTest {

    private final VlmResultDisplayParser parser = new VlmResultDisplayParser();

    @Test
    @DisplayName("JSON의 title과 description을 감지 내용 표시값으로 추출한다.")
    void parse_Json_ExtractsTitleAndDescription() {
        String vlmResult = """
                {"category":"부정 행위","title":"휴대폰 소지","description":"응시자 우측 책상 위에 휴대폰이 보입니다.","confidence":92}
                """;

        var result = parser.parse(vlmResult);

        assertThat(result.title()).isEqualTo("휴대폰 소지");
        assertThat(result.description()).isEqualTo("응시자 우측 책상 위에 휴대폰이 보입니다.");
    }

    @Test
    @DisplayName("코드펜스로 감싸진 JSON도 title과 description을 추출한다.")
    void parse_JsonFence_ExtractsTitleAndDescription() {
        String vlmResult = """
                ```json
                {"title":"응시자 부재","description":"의자가 비어 있고 화면 안에 사람이 없습니다."}
                ```
                """;

        var result = parser.parse(vlmResult);

        assertThat(result.title()).isEqualTo("응시자 부재");
        assertThat(result.description()).isEqualTo("의자가 비어 있고 화면 안에 사람이 없습니다.");
    }

    @Test
    @DisplayName("중첩 JSON의 judgement 안 title과 description을 재귀적으로 추출한다.")
    void parse_NestedJson_ExtractsNestedTitleAndDescription() {
        String vlmResult = """
                {
                  "timestamp": 1710000000000,
                  "judgement": {
                    "title": "다른 사람 출현",
                    "description": "응시자 뒤쪽에 두 번째 사람이 보입니다."
                  }
                }
                """;

        var result = parser.parse(vlmResult);

        assertThat(result.title()).isEqualTo("다른 사람 출현");
        assertThat(result.description()).isEqualTo("응시자 뒤쪽에 두 번째 사람이 보입니다.");
    }

    @Test
    @DisplayName("일반 텍스트는 기본 제목과 원문 description으로 표시한다.")
    void parse_PlainText_UsesDefaultTitleAndPlainDescription() {
        var result = parser.parse("응시자가 화면 밖을 보고 있습니다.");

        assertThat(result.title()).isEqualTo("감지 이벤트");
        assertThat(result.description()).isEqualTo("응시자가 화면 밖을 보고 있습니다.");
    }

    @Test
    @DisplayName("title이 없으면 기본 제목을 사용한다.")
    void parse_MissingTitle_UsesDefaultTitle() {
        var result = parser.parse("{\"description\":\"응시자가 자리에서 이탈했습니다.\"}");

        assertThat(result.title()).isEqualTo("감지 이벤트");
        assertThat(result.description()).isEqualTo("응시자가 자리에서 이탈했습니다.");
    }

    @Test
    @DisplayName("description이 없으면 기본 상세 설명을 사용한다.")
    void parse_MissingDescription_UsesDefaultDescription() {
        var result = parser.parse("{\"title\":\"시선 이탈\"}");

        assertThat(result.title()).isEqualTo("시선 이탈");
        assertThat(result.description()).isEqualTo("상세 설명이 없습니다.");
    }
}
