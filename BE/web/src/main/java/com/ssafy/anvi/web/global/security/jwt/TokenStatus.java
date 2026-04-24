package com.ssafy.anvi.web.global.security.jwt;

/**
 * JWT 파싱/검증 결과 상태.
 *
 * validateToken(String)이 boolean 하나만 반환하던 시절에는 만료/위조/형식 오류를 구분할 수 없었다.
 * 본 enum으로 결과를 분기해 EntryPoint가 적절한 ErrorCode로 응답하게 한다.
 */
public enum TokenStatus {
    /** 서명/만료/형식 모두 정상. */
    VALID,
    /** 만료됨 (exp 초과). 클라이언트가 refresh를 시도해야 함. */
    EXPIRED,
    /** 서명 불일치, 형식 오류, null/빈 토큰 등. */
    INVALID
}
