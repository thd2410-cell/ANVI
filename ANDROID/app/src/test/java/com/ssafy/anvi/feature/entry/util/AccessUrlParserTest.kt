package com.ssafy.anvi.feature.entry.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessUrlParserTest {

    @Test
    fun `시험 URL에서 마지막 path segment를 accessUrl로 추출한다`() {
        val result = AccessUrlParser.parse("http://localhost:9090/exam/06e3b225-306b-4cfb-a94d-cd4596e3b67d")

        assertTrue(result.isSuccess)
        assertEquals("06e3b225-306b-4cfb-a94d-cd4596e3b67d", result.getOrNull())
    }

    @Test
    fun `앞뒤 공백이 있어도 accessUrl을 추출한다`() {
        val result = AccessUrlParser.parse("  https://example.com/exam/abc-123  ")

        assertTrue(result.isSuccess)
        assertEquals("abc-123", result.getOrNull())
    }

    @Test
    fun `http 또는 https가 아니면 실패한다`() {
        val result = AccessUrlParser.parse("ftp://example.com/exam/abc-123")

        assertTrue(result.isFailure)
        assertEquals("URL은 http:// 또는 https:// 로 시작해야 합니다.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `마지막 path segment가 없으면 실패한다`() {
        val result = AccessUrlParser.parse("http://localhost:9090/")

        assertTrue(result.isFailure)
        assertEquals("시험 URL에서 accessUrl을 찾을 수 없습니다.", result.exceptionOrNull()?.message)
    }
}
