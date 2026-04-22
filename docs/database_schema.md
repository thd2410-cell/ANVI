# ANVI 프로젝트 데이터베이스 스키마

> **온디바이스 AI 기반 시험 감독 솔루션 — ANVI**
> DBMS: PostgreSQL (App Server :8081 / Web Server :8082 공유)
> 이 문서는 AI agent가 ANVI 프로젝트의 DB 구조를 빠르게 파악할 수 있도록 작성되었습니다.

---

## 1. 설계 원칙

- **단일 DB 공유**: App Server와 Web Server가 동일한 PostgreSQL 인스턴스를 공유합니다.
- **소프트 삭제(Soft Delete)**: 모든 핵심 테이블은 `deleted` (BOOLEAN), `deleted_at` (TIMESTAMPTZ) 컬럼으로 논리 삭제를 관리합니다. 조회 시 `deleted = FALSE` 조건이 필수입니다.
- **BaseEntity 패턴**: 핵심 테이블은 `created_at`, `updated_at`, `deleted`, `deleted_at` 4개 감사(Audit) 컬럼을 공통으로 가집니다.
- **상태 이력 분리**: 상태값을 메인 엔티티에 저장하지 않고 **별도 이력 테이블**로 분리하여 모든 전이를 추적합니다. 이력 테이블은 `PK`, `FK`, `changed_at`, `code` 4개 컬럼만 가지며 `BaseEntity`를 상속하지 않습니다.
- **공통 코드 테이블**: 상태 코드는 `code_group` + `code_detail`로 정규화합니다. DB에는 `{GROUP}_{STATE}` 형식(예: `EXM_SCH`)의 전역 고유 VARCHAR로 저장됩니다.
- **프라이버시 보호**: 얼굴·신분증·환경 이미지는 DB에 저장하지 않습니다. 사전 점검 결과는 Boolean 값만, 감지 이미지는 비식별(블러) 처리된 S3 URL만 저장합니다.
- **시각 자료형**: 모든 시각 컬럼은 `TIMESTAMPTZ`(Timezone 포함 ISO 8601)를 사용합니다.
- **PK 전략**: 모든 서버 생성 PK는 `SERIAL`(Integer auto-increment)을 사용합니다. 코드 테이블은 예외적으로 VARCHAR PK를 사용합니다.

---

## 2. 테이블 목록 (총 12개)

### 핵심 테이블 (8개)

| # | 테이블 | 설명 | BaseEntity 적용 |
|---|--------|------|:---:|
| 1 | `code_group` | 코드 그룹 (상태 코드 분류) | ✗ |
| 2 | `code_detail` | 코드 상세 (상태 코드 값) | ✗ |
| 3 | `proctor` | 감독관 | ✓ |
| 4 | `exam` | 시험 | ✓ |
| 5 | `examinee` | 응시자 | ✓ |
| 6 | `examinee_device` | 응시자 기기 | ✓ |
| 7 | `precheck_result` | 사전 점검 결과 (기기 1:1) | ✓ |
| 8 | `detection_log` | AI 감지 로그 | ✓ |

### 상태 이력 테이블 (4개)

| # | 테이블 | 대상 엔티티 | 코드 그룹 |
|---|--------|-------------|-----------|
| 9 | `exam_status` | 시험 | `EXM` |
| 10 | `examinee_status` | 응시자 | `TKR` |
| 11 | `examinee_device_status` | 응시자 기기 | `DEV` |
| 12 | `detection_log_status` | 감지 로그 리뷰 | `DET` |

> **참고**: 기획안에는 `exam_reports` 테이블이 언급되어 있으나 현재 스키마에는 정의되어 있지 않습니다. 리포트 기능 구현 시 추가 예정입니다.

---

## 3. ERD 개요

```
                      ┌──────────────┐
                      │  code_group  │
                      └──────┬───────┘
                             │ 1:N
                             ▼
                      ┌──────────────┐
                      │ code_detail  │  (상태 코드 마스터)
                      └──────────────┘
                        ▲ 코드 참조
                        │ (FK 없음, 값 매칭)
   ┌────────────┐       │
   │  proctor   │───────┘
   └─────┬──────┘
         │ 1:N
         ▼
   ┌────────────┐         ┌──────────────┐
   │    exam    │────────▶│  exam_status │  (상태 이력 1:N)
   └─────┬──────┘   1:N   └──────────────┘
         │ 1:N
         ▼
   ┌────────────┐         ┌────────────────┐
   │  examinee  │────────▶│examinee_status │  (상태 이력 1:N)
   └─────┬──────┘   1:N   └────────────────┘
         │
         ├─────────── 1:N ──────────────────────────┐
         │                                          │
         ▼                                          ▼
   ┌────────────────┐                       ┌────────────────┐
   │examinee_device │                       │ detection_log  │
   └───┬────────┬───┘                       └────────┬───────┘
       │ 1:N    │ 1:1 (식별)                        │ 1:N
       ▼        ▼                                    ▼
  ┌─────────────┐  ┌──────────────┐         ┌──────────────────────┐
  │examinee_    │  │precheck_     │         │detection_log_status  │
  │device_status│  │result        │         └──────────────────────┘
  └─────────────┘  └──────────────┘
```

### 주요 관계 핵심

- `precheck_result.device_id`는 PK인 동시에 `examinee_device.device_id`를 참조하는 **식별 관계(1:1)**. 기기 변경 시 자동으로 재점검이 강제됩니다.
- `detection_log.examinee_id`는 `examinee`를 직접 참조합니다. 재접속으로 device 레코드가 새로 생성되어도 응시자 단위로 감지 로그를 연속 조회할 수 있습니다.
- 상태 이력 테이블의 `code` 컬럼은 `code_detail.status_value_id`와 값으로 매칭되나 **DB 레벨 FK 제약은 걸려 있지 않습니다** (운영/확장성 고려).

---

## 4. 코드 관리 테이블

### 4.1 `code_group` — 코드 그룹

상태 코드의 최상위 분류입니다.

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `group_id` | CHAR(3) | NOT NULL | 그룹 ID (**PK**). 예: `EXM`, `TKR`, `DEV`, `DET` |
| `group_name` | VARCHAR(20) | NOT NULL | 그룹명 (예: "시험 상태") |
| `used` | BOOLEAN | NOT NULL | 활성 여부 |

**PK**: `group_id`

### 4.2 `code_detail` — 코드 상세

각 그룹에 속한 상태 코드 값을 관리합니다.

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `status_value_id` | VARCHAR(15) | NOT NULL | 상태 ID (**PK**, 전역 고유). 예: `EXM_SCH` |
| `group_id` | CHAR(3) | NOT NULL | 그룹 ID (**FK** → `code_group`) |
| `value` | VARCHAR(20) | NOT NULL | 상태명 (예: `SCHEDULED`) |
| `used` | BOOLEAN | NOT NULL | 활성 여부 |

**PK**: `status_value_id` · **FK**: `group_id` → `code_group(group_id)` · **Index**: `idx_code_detail_group_id`

### 4.3 코드 값 전체 목록

| 그룹 | status_value_id | value | 의미 |
|------|-----------------|-------|------|
| `EXM` | `EXM_SCH` | `SCHEDULED` | 시험 예정 |
| `EXM` | `EXM_PRG` | `IN_PROGRESS` | 시험 진행중 |
| `EXM` | `EXM_CMP` | `COMPLETED` | 시험 종료 |
| `EXM` | `EXM_CAN` | `CANCELLED` | 시험 취소 |
| `TKR` | `TKR_REG` | `REGISTERED` | 응시자 등록됨 |
| `TKR` | `TKR_CON` | `CONNECTED` | 응시자 접속됨 |
| `TKR` | `TKR_CMP` | `COMPLETED` | 응시자 완료 |
| `TKR` | `TKR_ABS` | `ABSENT` | 응시자 결석 |
| `DEV` | `DEV_CON` | `CONNECTED` | 기기 연결됨 |
| `DEV` | `DEV_PAU` | `PAUSED` | 기기 일시정지 |
| `DEV` | `DEV_DIS` | `DISCONNECTED` | 기기 연결 끊김 |
| `DEV` | `DEV_CMP` | `COMPLETED` | 기기 완료 |
| `DET` | `DET_PND` | `PENDING` | 감지 리뷰 대기 |
| `DET` | `DET_CFM` | `CONFIRMED` | 부정행위 확정 |
| `DET` | `DET_FPS` | `FALSE_POSITIVE` | 오탐 처리 |

---

## 5. 핵심 엔티티 테이블

### 5.1 `proctor` — 감독관

Web 서버 전용. JWT 기반으로 인증됩니다.

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `proctor_id` | SERIAL | NOT NULL | 감독관 ID (**PK**) |
| `email` | VARCHAR(30) | NOT NULL | 이메일 (**UNIQUE**, 로그인 ID) |
| `password` | CHAR(64) | NOT NULL | 비밀번호 (BCrypt 해시) |
| `name` | VARCHAR(10) | NOT NULL | 이름 |
| `phone` | CHAR(11) | NULL | 전화번호 (하이픈 제외) |
| `organization` | VARCHAR(20) | NULL | 소속 기관 |
| `admin` | BOOLEAN | NOT NULL | 관리자 권한 여부 (ANVI 팀원 식별용) |
| `active` | BOOLEAN | NOT NULL | 활성 여부 |
| `last_login_at` | TIMESTAMPTZ | NULL | 마지막 로그인 일시 |
| `created_at` | TIMESTAMPTZ | NOT NULL | 생성 일시 |
| `updated_at` | TIMESTAMPTZ | NOT NULL | 수정 일시 |
| `deleted` | BOOLEAN | NOT NULL | 삭제 여부 |
| `deleted_at` | TIMESTAMPTZ | NULL | 삭제 일시 |

**PK**: `proctor_id` · **Unique**: `email`
**상태 이력**: 없음 (감독관은 상태 관리 대상 아님)

### 5.2 `exam` — 시험

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `exam_id` | SERIAL | NOT NULL | 시험 ID (**PK**) |
| `proctor_id` | INTEGER | NOT NULL | 감독관 ID (**FK** → `proctor`) |
| `title` | VARCHAR(50) | NOT NULL | 시험 제목 |
| `description` | TEXT | NULL | 시험 설명 |
| `access_url` | VARCHAR(300) | NULL | 시험 접속 URL (UUID 기반 자동 생성) |
| `admission_start_at` | TIMESTAMPTZ | NULL | 입장 허용 시작 일시 |
| `scheduled_start` | TIMESTAMPTZ | NOT NULL | 예정 시작 일시 |
| `scheduled_end` | TIMESTAMPTZ | NOT NULL | 예정 종료 일시 |
| `duration_minutes` | SMALLINT | NULL | 시험 시간 (분) |
| `max_examinees` | SMALLINT | NOT NULL | 최대 응시자 수 |
| `created_at` | TIMESTAMPTZ | NOT NULL | 생성 일시 |
| `updated_at` | TIMESTAMPTZ | NOT NULL | 수정 일시 |
| `deleted` | BOOLEAN | NOT NULL | 삭제 여부 |
| `deleted_at` | TIMESTAMPTZ | NULL | 삭제 일시 |

**PK**: `exam_id` · **FK**: `proctor_id` → `proctor(proctor_id)` · **Index**: `idx_exam_proctor_id`

### 5.3 `examinee` — 응시자

PIN 6자리로 인증하며 회원가입이 없습니다.

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `examinee_id` | SERIAL | NOT NULL | 응시자 ID (**PK**) |
| `exam_id` | INTEGER | NOT NULL | 시험 ID (**FK** → `exam`) |
| `name` | VARCHAR(10) | NOT NULL | 이름 |
| `email` | VARCHAR(30) | NOT NULL | 이메일 (시험 안내 발송 필수) |
| `pin_code` | CHAR(6) | NOT NULL | 6자리 PIN 코드 (자동 생성) |
| `created_at` | TIMESTAMPTZ | NOT NULL | 생성 일시 |
| `updated_at` | TIMESTAMPTZ | NOT NULL | 수정 일시 |
| `deleted` | BOOLEAN | NOT NULL | 삭제 여부 |
| `deleted_at` | TIMESTAMPTZ | NULL | 삭제 일시 |

**PK**: `examinee_id` · **FK**: `exam_id` → `exam(exam_id)` · **Index**: `idx_examinee_exam_id`

> **주의**: `(exam_id, pin_code)` 조합의 UNIQUE 제약은 현재 스키마에 **없습니다**. 구현 시 애플리케이션 레벨에서 중복 방지를 보장하거나 제약을 추가해야 합니다.

### 5.4 `examinee_device` — 응시자 기기

응시자가 사용하는 Android 기기. **재접속 시마다 새 레코드가 생성**됩니다.

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `device_id` | SERIAL | NOT NULL | 기기 ID (**PK**) |
| `examinee_id` | INTEGER | NOT NULL | 응시자 ID (**FK** → `examinee`) |
| `device_model` | VARCHAR(60) | NULL | 기기 모델 (예: Galaxy S24) |
| `os_version` | VARCHAR(30) | NULL | Android 버전 |
| `app_version` | VARCHAR(15) | NULL | ANVI 앱 버전 |
| `device_info` | JSONB | NULL | 추가 기기 정보 (자유 구조) |
| `ai_delegate` | CHAR(3) | NULL | AI 추론 자원 (`NPU` / `GPU` / `CPU`) |
| `last_heartbeat` | TIMESTAMPTZ | NULL | 마지막 하트비트 수신 일시 (30초 주기, 60초 초과 시 DISCONNECTED 판정) |
| `created_at` | TIMESTAMPTZ | NOT NULL | 생성 일시 |
| `updated_at` | TIMESTAMPTZ | NOT NULL | 수정 일시 |
| `deleted` | BOOLEAN | NOT NULL | 삭제 여부 |
| `deleted_at` | TIMESTAMPTZ | NULL | 삭제 일시 |

**PK**: `device_id` · **FK**: `examinee_id` → `examinee(examinee_id)` · **Index**: `idx_examinee_device_examinee_id`

### 5.5 `precheck_result` — 사전 점검 결과

**응시자 기기와 1:1 식별 관계**. `device_id`가 PK이자 FK입니다. 기기가 바뀌면 반드시 재점검을 거쳐야 합니다.

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `device_id` | INTEGER | NOT NULL | 기기 ID (**PK** + **FK** → `examinee_device`, 식별 관계) |
| `device_status` | JSONB | NULL | 기기 상태 정보 (배터리, 저장 공간 등) |
| `battery_optimization_off` | BOOLEAN | NOT NULL | 배터리 최적화 해제 여부 |
| `identity_verified` | BOOLEAN | NOT NULL | 본인 확인 통과 여부 (온디바이스 OCR+얼굴 매칭 결과) |
| `environment_verified` | BOOLEAN | NOT NULL | 환경 촬영 검증 통과 여부 (온디바이스 금지 물품 판단 결과) |
| `camera_position_verified` | BOOLEAN | NOT NULL | 카메라 위치 확인 완료 여부 |
| `created_at` | TIMESTAMPTZ | NOT NULL | 생성 일시 |
| `updated_at` | TIMESTAMPTZ | NOT NULL | 수정 일시 |
| `deleted` | BOOLEAN | NOT NULL | 삭제 여부 |
| `deleted_at` | TIMESTAMPTZ | NULL | 삭제 일시 |

**PK**: `device_id` · **FK**: `device_id` → `examinee_device(device_id)`

> **프라이버시 핵심**: 얼굴/신분증/환경 이미지는 **서버로 전송되지 않습니다**. 검증은 온디바이스에서 완결되며 서버에는 Boolean 결과만 저장합니다. 별도 상태 이력 테이블도 없습니다.

### 5.6 `detection_log` — AI 감지 로그

YOLO + Gemma VLM의 온디바이스 추론 결과입니다. `examinee_id`를 직접 참조하므로 재접속 시에도 연속 조회가 가능합니다.

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `log_id` | SERIAL | NOT NULL | 로그 ID (**PK**) |
| `examinee_id` | INTEGER | NOT NULL | 응시자 ID (**FK** → `examinee`) |
| `detected_at` | TIMESTAMPTZ | NOT NULL | 감지 시각 (앱 기준, 오프라인 복구 시에도 원래 시각 유지) |
| `detection_type` | VARCHAR(10) | NOT NULL | 감지 유형: `SUSPICIOUS` / `CHEATING` |
| `vlm_result` | TEXT | NULL | VLM 판단 결과 텍스트 |
| `vlm_scenario` | CHAR(10) | NULL | VLM 시나리오 코드 (예: `PHN_001`) |
| `confidence` | DECIMAL(5,4) | NULL | AI 신뢰도 (0.0000 ~ 1.0000) |
| `image_url` | VARCHAR(300) | NULL | S3 비식별(블러) 이미지 URL |
| `raw_inference` | JSONB | NULL | 원본 추론 JSON (detected_objects, bbox 등) |
| `verdict` | BOOLEAN | NULL | 최종 판정 (`NULL`=미판정, `TRUE`=부정행위 확정, `FALSE`=오탐) |
| `created_at` | TIMESTAMPTZ | NOT NULL | 생성 일시 |
| `updated_at` | TIMESTAMPTZ | NOT NULL | 수정 일시 |
| `deleted` | BOOLEAN | NOT NULL | 삭제 여부 |
| `deleted_at` | TIMESTAMPTZ | NULL | 삭제 일시 |

**PK**: `log_id` · **FK**: `examinee_id` → `examinee(examinee_id)` · **Index**: `idx_detection_log_examinee_id`

> **VLM 시나리오 참고값** (컨벤션 §7.3): `PHONE_USAGE`, `UNAUTHORIZED_MATERIAL`, `PERSON_PRESENCE`, `GAZE_AWAY`, `ABSENCE`, `OTHER`
> **위험 등급** (Enum): `LOW` / `MEDIUM` / `HIGH` — 스키마에는 직접 컬럼이 없으며 `raw_inference` JSONB나 별도 처리 영역에서 관리됩니다.

---

## 6. 상태 이력 테이블

모두 동일한 4컬럼 패턴을 따릅니다: `PK`, `FK`, `changed_at`, `code`. `BaseEntity`를 상속하지 않습니다.

### 6.1 `exam_status` — 시험 상태 이력

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `exam_status_id` | SERIAL | NOT NULL | 이력 ID (**PK**) |
| `exam_id` | INTEGER | NOT NULL | 시험 ID (**FK** → `exam`) |
| `changed_at` | TIMESTAMPTZ | NOT NULL | 상태 변경 일시 |
| `code` | VARCHAR(15) | NOT NULL | 상태 코드 (예: `EXM_SCH`) |

**Index**: `idx_exam_status_exam_id`, `idx_exam_status_code`

**전이 규칙**:
```
EXM_SCH (예정) ──┬──▶ EXM_PRG (진행중) ──▶ EXM_CMP (종료)
                 └──▶ EXM_CAN (취소)
```

### 6.2 `examinee_status` — 응시자 상태 이력

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `examinee_status_id` | SERIAL | NOT NULL | 이력 ID (**PK**) |
| `examinee_id` | INTEGER | NOT NULL | 응시자 ID (**FK** → `examinee`) |
| `changed_at` | TIMESTAMPTZ | NOT NULL | 상태 변경 일시 |
| `code` | VARCHAR(15) | NOT NULL | 상태 코드 (예: `TKR_CON`) |

**Index**: `idx_examinee_status_examinee_id`, `idx_examinee_status_code`

**전이 규칙**:
```
TKR_REG (등록) ──▶ TKR_CON (접속) ──┬──▶ TKR_CMP (완료)
                                   └──▶ TKR_ABS (결석)  ← 시험 종료 시 미접속자
```

### 6.3 `examinee_device_status` — 기기 상태 이력

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `device_status_id` | SERIAL | NOT NULL | 이력 ID (**PK**) |
| `device_id` | INTEGER | NOT NULL | 기기 ID (**FK** → `examinee_device`) |
| `changed_at` | TIMESTAMPTZ | NOT NULL | 상태 변경 일시 |
| `code` | VARCHAR(15) | NOT NULL | 상태 코드 (예: `DEV_CON`) |

**Index**: `idx_examinee_device_status_device_id`, `idx_examinee_device_status_code`

**전이 규칙**:
```
DEV_CON (연결) ──┬──▶ DEV_PAU (일시정지) ──▶ DEV_CON (재개)
                 ├──▶ DEV_DIS (연결 끊김)  ← 60초 하트비트 미수신
                 └──▶ DEV_CMP (완료)
```

### 6.4 `detection_log_status` — 감지 리뷰 상태 이력

감독관의 판정 이력을 기록합니다. `detection_log.verdict`(BOOLEAN)와 별개로 리뷰 프로세스 자체를 추적합니다.

| 컬럼 | 타입 | NULL | 설명 |
|------|------|:---:|------|
| `detection_status_id` | SERIAL | NOT NULL | 이력 ID (**PK**) |
| `log_id` | INTEGER | NOT NULL | 감지 로그 ID (**FK** → `detection_log`) |
| `changed_at` | TIMESTAMPTZ | NOT NULL | 상태 변경 일시 |
| `code` | VARCHAR(15) | NOT NULL | 상태 코드 (예: `DET_PND`) |

**Index**: `idx_detection_log_status_log_id`, `idx_detection_log_status_code`

**전이 규칙**:
```
DET_PND (대기) ──┬──▶ DET_CFM (부정행위 확정)
                 └──▶ DET_FPS (오탐 처리)
```

---

## 7. 인덱스 목록

스키마에 명시적으로 생성된 인덱스 전체입니다.

| 인덱스명 | 대상 테이블 | 컬럼 | 용도 |
|----------|-------------|------|------|
| `idx_exam_proctor_id` | `exam` | `proctor_id` | 감독관별 시험 조회 |
| `idx_examinee_exam_id` | `examinee` | `exam_id` | 시험별 응시자 조회 |
| `idx_examinee_device_examinee_id` | `examinee_device` | `examinee_id` | 응시자별 기기 조회 |
| `idx_detection_log_examinee_id` | `detection_log` | `examinee_id` | 응시자별 감지 로그 조회 |
| `idx_code_detail_group_id` | `code_detail` | `group_id` | 그룹별 코드 조회 |
| `idx_exam_status_exam_id` | `exam_status` | `exam_id` | 시험별 상태 이력 조회 |
| `idx_examinee_status_examinee_id` | `examinee_status` | `examinee_id` | 응시자별 상태 이력 조회 |
| `idx_examinee_device_status_device_id` | `examinee_device_status` | `device_id` | 기기별 상태 이력 조회 |
| `idx_detection_log_status_log_id` | `detection_log_status` | `log_id` | 로그별 리뷰 상태 이력 조회 |
| `idx_exam_status_code` | `exam_status` | `code` | 상태 코드별 필터링 |
| `idx_examinee_status_code` | `examinee_status` | `code` | 상태 코드별 필터링 |
| `idx_examinee_device_status_code` | `examinee_device_status` | `code` | 상태 코드별 필터링 |
| `idx_detection_log_status_code` | `detection_log_status` | `code` | 상태 코드별 필터링 |

> **소프트 삭제 인덱스**: 기획안에서는 `WHERE deleted = FALSE` 부분 인덱스를 권장하고 있으나 현재 스키마에는 포함되어 있지 않습니다. 성능 이슈 발생 시 추가 검토가 필요합니다.

---

## 8. 외래 키 제약 요약

| 자식 테이블 | 자식 컬럼 | 부모 테이블 | 부모 컬럼 | 관계 |
|-------------|-----------|-------------|-----------|------|
| `code_detail` | `group_id` | `code_group` | `group_id` | N:1 |
| `exam` | `proctor_id` | `proctor` | `proctor_id` | N:1 |
| `exam_status` | `exam_id` | `exam` | `exam_id` | N:1 (이력) |
| `examinee` | `exam_id` | `exam` | `exam_id` | N:1 |
| `examinee_status` | `examinee_id` | `examinee` | `examinee_id` | N:1 (이력) |
| `examinee_device` | `examinee_id` | `examinee` | `examinee_id` | N:1 (재접속마다 신규) |
| `examinee_device_status` | `device_id` | `examinee_device` | `device_id` | N:1 (이력) |
| `precheck_result` | `device_id` | `examinee_device` | `device_id` | **1:1 식별 관계** |
| `detection_log` | `examinee_id` | `examinee` | `examinee_id` | N:1 |
| `detection_log_status` | `log_id` | `detection_log` | `log_id` | N:1 (이력) |

> 현재 스키마에서 모든 FK는 `ON DELETE` 동작이 기본값(RESTRICT/NO ACTION)입니다. 소프트 삭제를 사용하므로 실제 물리 삭제가 거의 발생하지 않는다는 가정하에 별도 CASCADE 지정은 하지 않았습니다.

---

## 9. AI agent를 위한 주요 조회 패턴

### 9.1 현재 상태 조회 (상태 이력 최신값)

상태는 이력 테이블에만 저장되므로, 현재 상태를 얻으려면 `changed_at DESC` 최신 1건을 조회해야 합니다.

```sql
-- 특정 시험의 현재 상태
SELECT code
FROM exam_status
WHERE exam_id = :examId
ORDER BY changed_at DESC
LIMIT 1;
```

### 9.2 응시자 최신 기기 조회

재접속으로 기기 레코드가 늘어나므로 `created_at DESC` 최신값을 사용합니다.

```sql
SELECT *
FROM examinee_device
WHERE examinee_id = :examineeId
  AND deleted = FALSE
ORDER BY created_at DESC
LIMIT 1;
```

### 9.3 응시자별 전체 감지 로그 조회

`detection_log.examinee_id`를 직접 조회하면 재접속 이전의 로그까지 한 번에 나옵니다.

```sql
SELECT *
FROM detection_log
WHERE examinee_id = :examineeId
  AND deleted = FALSE
ORDER BY detected_at DESC;
```

### 9.4 미판정(PENDING) 감지 로그

```sql
SELECT *
FROM detection_log
WHERE verdict IS NULL
  AND deleted = FALSE;
```

### 9.5 조회 시 필수 조건

- 모든 핵심 테이블 조회에는 **`WHERE deleted = FALSE`** 조건을 반드시 포함하세요.
- Spring Data JPA를 사용하는 경우 `AndDeletedFalse` 쿼리 메서드 네이밍을 컨벤션으로 사용합니다 (예: `findByIdAndDeletedFalse`).

---

## 10. 도메인별 서버 매핑

| 도메인 | 테이블 | App Server | Web Server |
|--------|--------|:---:|:---:|
| 감독관 | `proctor` | — | ✓ |
| 시험 | `exam`, `exam_status` | ✓ (조회) | ✓ (CRUD) |
| 응시자 | `examinee`, `examinee_status` | ✓ (인증, 상태 갱신) | ✓ (CRUD) |
| 기기 | `examinee_device`, `examinee_device_status` | ✓ (등록, 하트비트) | ✓ (조회) |
| 사전 점검 | `precheck_result` | ✓ (저장) | ✓ (조회) |
| 감지 로그 | `detection_log`, `detection_log_status` | ✓ (저장) | ✓ (조회, 판정) |
| 공통 코드 | `code_group`, `code_detail` | ✓ (조회) | ✓ (조회) |

---

## 부록. 스키마 관련 주요 결정 사항

| 결정 | 내용 | 근거 |
|------|------|------|
| 단일 DB 공유 | App/Web 서버가 PostgreSQL 하나를 공유 | 소규모 프로젝트, 조인 단순화 |
| PK 타입 | `SERIAL` (Integer auto-increment) | JPA `Integer id` 매핑 기준 |
| 상태 관리 | 메인 엔티티에 저장하지 않고 별도 이력 테이블 | 변경 이력 추적, 단일 책임 원칙 |
| 상태 코드 타입 | DB 코드 테이블 + `{GROUP}_{STATE}` VARCHAR | 확장성, 중앙 관리, 다국어 대응 |
| 소프트 삭제 | 모든 핵심 테이블에 `deleted` + `deleted_at` | 실수 복구, 감사 추적 |
| 시간 타입 | `TIMESTAMPTZ` 통일 | 타임존 안전성, ISO 8601 호환 |
| `precheck_result` FK | `device_id` 1:1 식별 관계 | 기기 변경 시 재점검 강제 |
| `detection_log` FK | `examinee_id` 직접 참조 | 재접속 시에도 연속 로그 조회 |
| 이미지 저장 | DB에는 S3 URL만, 이미지는 비식별 처리 후 S3 | Privacy by Design |
| `verdict` 3상태 | `BOOLEAN NULL` 허용 (NULL=미판정) | Tri-state 표현 |
