package com.ssafy.anvi.web.domain.exam.event;

import com.ssafy.anvi.web.domain.exam.type.ExamStatusCode;

/**
 * 시험 상태 전이 직후 publish 되는 도메인 이벤트.
 * ExamStatusRedisPublishListener가 AFTER_COMMIT으로 수신해 Redis 채널에 발행한다.
 *
 * publish 위치를 changeStatus 트랜잭션 안에서 listener(AFTER_COMMIT)로 분리한 이유:
 * 트랜잭션 롤백 시 false alert(DB는 롤백, Redis는 이미 발행)를 방지하기 위함.
 *
 * EXM_CMP 전이는 별도로 ExamCompletedEvent가 함께 발행되어 Report dispatch를 trigger한다 — 목적 분리.
 */
public record ExamStatusChangedEvent(Integer examId, ExamStatusCode targetStatus) {
}
