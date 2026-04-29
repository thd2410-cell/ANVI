package com.ssafy.anvi.web.domain.examinee.service;

import com.ssafy.anvi.web.domain.examinee.entity.Examinee;
import com.ssafy.anvi.web.global.exception.ErrorCode;

import java.util.ArrayList;
import java.util.List;

/**
 * 응시자 일괄 등록 결과 — partial success 정책.
 * 시험 commit 후 각 응시자를 별도 트랜잭션으로 등록한 결과 누적값.
 * successes 와 failures 의 순서는 원본 요청 순서를 유지하지 않을 수 있으나,
 * failures 의 index 필드로 원본 요청 위치를 식별할 수 있다.
 */
public record ExamineeBulkResult(
        List<Examinee> successes,
        List<FailureItem> failures
) {

    /**
     * 실패한 응시자 항목. errorCode 와 message 는 ErrorCode 에서 추출하여 응답으로 그대로 노출된다.
     */
    public record FailureItem(
            int index,
            String name,
            String email,
            String errorCode,
            String message
    ) {
        public static FailureItem of(int index, String name, String email, ErrorCode code) {
            return new FailureItem(index, name, email, code.getCode(), code.getMessage());
        }
    }

    public static ExamineeBulkResult empty() {
        return new ExamineeBulkResult(List.of(), List.of());
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final List<Examinee> successes = new ArrayList<>();
        private final List<FailureItem> failures = new ArrayList<>();

        public Builder addSuccess(Examinee examinee) {
            successes.add(examinee);
            return this;
        }

        public Builder addFailure(FailureItem item) {
            failures.add(item);
            return this;
        }

        public ExamineeBulkResult build() {
            return new ExamineeBulkResult(List.copyOf(successes), List.copyOf(failures));
        }
    }
}
