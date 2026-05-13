package com.ssafy.anvi.feature.entry.util

import java.net.URI

object AccessUrlParser {

    //  전체 시험 url 문자열에서 로그인 api path variable로 사용할 accessurl 을 추출한다.
    fun parse(rawValue: String): Result<String> {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("URL을 입력해 주세요."))
        }

        // url 형식 자체가 깨져 있으면 바로 실패 처리 한다.
        val uri = runCatching { URI(trimmed) }.getOrElse {
            return Result.failure(IllegalArgumentException("올바른 URL 형식이 아닙니다."))
        }

        // 현재 앱 로그인은 로컬/웹에서 전달 받은 http, http 링크만 허용한다.
        val scheme = uri.scheme.orEmpty()
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("URL은 http:// 또는 https:// 로 시작해야 합니다."))
        }

        // 시험 링크는 /exam/{accessUrl} 형식만 허용한다.
        val pathSegments = uri.path
            ?.split("/")
            ?.filter { it.isNotBlank() }
            .orEmpty()

        if (pathSegments.size != 2 || pathSegments[0] != "exam") {
            return Result.failure(IllegalArgumentException("시험 URL 형식이 올바르지 않습니다. (/exam/{accessUrl})"))
        }

        val accessUrl = pathSegments[1].trim()
        if (accessUrl.isEmpty()) {
            return Result.failure(IllegalArgumentException("시험 URL에서 accessUrl을 찾을 수 없습니다."))
        }

        return Result.success(accessUrl)
    }
}
