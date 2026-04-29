# 🎯 ANVI — 백엔드 컨벤션 가이드

> **Base Package:** `com.ssafy.anvi.app` (App Server) / `com.ssafy.anvi.web` (Web Server)
> **Framework:** Spring Boot 3.5 · Java 17 · Gradle
> **아키텍처:** 2-Server 분리 (App Server :8081 + Web Server :8082)

---

## 1. 프로젝트 구조

ANVI는 **응시자용 App Server**와 **감독관용 Web Server**를 분리한 2-서버 구조입니다.
각 서버는 동일한 내부 구조 규칙을 따릅니다.

```
anvi/BE/
├── app/                            ← 응시자 Android 앱 전용 (:8081)
│   └── src/main/java/com/ssafy/anvi/app/
│       ├── AppApplication.java
│       ├── domain/
│       │   ├── {도메인명}/
│       │   │   ├── controller/
│       │   │   │   ├── {Domain}Controller.java     ← REST 컨트롤러
│       │   │   │   └── docs/
│       │   │   │       └── {Domain}ControllerDocs.java  ← Swagger 문서 인터페이스
│       │   │   ├── dto/
│       │   │   │   ├── {Domain}RequestDto.java     ← 요청 DTO (내부 클래스)
│       │   │   │   └── {Domain}ResponseDto.java    ← 응답 DTO (내부 클래스)
│       │   │   ├── entity/
│       │   │   │   └── {Domain}.java              ← JPA 엔티티
│       │   │   ├── repository/
│       │   │   │   └── {Domain}Repository.java    ← JPA 리포지토리
│       │   │   ├── service/
│       │   │   │   └── {Domain}Service.java       ← 비즈니스 서비스
│       │   │   └── type/
│       │   │       └── {Domain}Type.java          ← Enum 타입 (제한적 사용)
│       │   └── ...
│       └── global/                                 ← 공통/인프라 모듈
│           ├── aop/            ← AOP (LoggingAspect)
│           ├── common/
│           │   └── entity/     ← 공통 엔티티 (BaseEntity)
│           ├── config/         ← 설정 클래스 (JpaAuditing, Redis, Security, Swagger)
│           ├── exception/      ← 예외 처리 (ErrorCode, BusinessException, GlobalExceptionHandler)
│           ├── filter/         ← 서블릿 필터 (RequestLoggingFilter)
│           ├── logging/        ← 로그 메시지 유틸 (LogMessageUtil)
│           ├── response/       ← 공통 응답 (ApiResponse, GlobalResponseHandler)
│           └── security/       ← 인증/인가
│               ├── jwt/        ← JwtProvider, JwtAuthenticationFilter, JwtProperties
│               ├── principal/  ← CustomUserPrincipal
│               └── handler/    ← CustomAuthenticationEntryPoint, CustomAccessDeniedHandler
│                   (추후) annotation/ · resolver/ · util/ 는 도메인 추가 시 필요에 따라 생성
│
└── web/                            ← 감독관 웹 전용 (:8082)
    └── src/main/java/com/ssafy/anvi/web/
        └── (App Server와 동일한 domain/ + global/ 구조)
```

### 규칙 요약

| 규칙 | 설명 |
|---|---|
| **서버 분리** | App/Web 서버는 각자 독립된 Spring Boot 프로젝트로 운영. DB는 PostgreSQL 1개를 공유 |
| **패키지 분리** | `domain/{도메인}` 하위에 `controller`, `dto`, `entity`, `repository`, `service`, `type` 세분화 |
| **global 패키지** | 도메인에 종속되지 않는 횡단 관심사(보안, AOP, 공통 응답 등)는 `global/`에 배치 |
| **docs 분리** | Swagger 어노테이션은 `controller/docs/{Domain}ControllerDocs.java` 인터페이스에 분리하고, Controller가 이를 `implements` |
| **공유 엔티티** | 양 서버가 같은 DB를 바라보므로 Entity 정의는 서버별로 중복 생성하되 스키마는 일치시킴 |

---

## 2. DTO 컨벤션

### 2.1 파일 명명 규칙

| 구분 | 파일명 패턴 | 예시 |
|---|---|---|
| 요청 DTO | `{Domain}RequestDto.java` | `ExamRequestDto.java`, `ExamineeRequestDto.java` |
| 응답 DTO | `{Domain}ResponseDto.java` | `ExamResponseDto.java`, `DetectionLogResponseDto.java` |

> [!IMPORTANT]
> DTO 파일명은 반드시 `RequestDto` / `ResponseDto` 접미사를 사용합니다.

### 2.2 내부 클래스 패턴

DTO는 **외부 클래스(셸) + `public static class` 내부 클래스** 구조를 사용합니다:

```java
// 외부 클래스 = DTO 그루핑 용도 (인스턴스화 X)
public class ExamRequestDto {

    @Getter
    public static class Create {
        private String title;
        private String description;
        private LocalDateTime scheduledStart;
        private LocalDateTime scheduledEnd;
    }

    @Getter
    public static class Update {
        private String title;
        private String description;
    }
}
```

**사용 시:**
```java
// Controller 파라미터, 서비스 인자 등에서 내부 클래스를 직접 참조
public ApiResponse<ExamResponseDto.ExamInfo> create(@RequestBody ExamRequestDto.Create request)
```

### 2.3 내부 클래스 명명 규칙

| 용도 | 명명 패턴 | 예시 |
|---|---|---|
| 생성 요청 | `Create` · `Register` | `ExamRequestDto.Create`, `ExamineeRequestDto.Register` |
| 수정 요청 | `Update` | `ExamRequestDto.Update` |
| 삭제/탈퇴 요청 | `Withdraw` · `Delete` | `ProctorRequestDto.Withdraw` |
| 상태 변경 | **행위 동사** | `ExamRequestDto.ChangeStatus`, `DetectionLogRequestDto.Review` |
| 목록/기본 응답 | **도메인 명사** | `ExamResponseDto.ExamInfo`, `ExamineeResponseDto.ExamineeInfo` |
| 상세 응답 | `Detail` | `ExamResponseDto.Detail` |
| 인증 응답 | **행위 명사** | `AuthResponseDto.Login`, `AuthResponseDto.Token` |
| 하위 데이터 | **구체적 명사** | `DetectionLogResponseDto.DetectedObject`, `ExamineeResponseDto.DeviceInfo` |

### 2.4 어노테이션 조합

| 구분 | 요청 DTO | 응답 DTO |
|---|---|---|
| **필수** | `@Getter` | `@Getter` · `@Builder` |
| **선택** | `@NoArgsConstructor` | - |
| **문서화** | `@Schema(description = "...")` | `@Schema(description = "...")` |
| **검증** | `@NotBlank` · `@Email` · `@Pattern` · `@Size` 등 | - |

### 2.5 Entity → DTO 변환: `from()` 정적 팩토리 메서드

응답 DTO에는 Entity를 DTO로 변환하는 **`from()` 정적 팩토리 메서드**를 선언합니다:

```java
@Getter
@Builder
public static class ExamInfo {
    private Integer examId;
    private String title;
    private LocalDateTime scheduledStart;
    // ...

    public static ExamInfo from(Exam exam) {
        return ExamInfo.builder()
                .examId(exam.getId())
                .title(exam.getTitle())
                .scheduledStart(exam.getScheduledStart())
                .build();
    }
}
```

> [!TIP]
> 추가 데이터가 필요한 경우 `from(Entity entity, List<Integer> extraParam)` 형태로 파라미터를 확장합니다.
> 예: `ExamResponseDto.Detail.from(Exam exam, List<Examinee> examinees)`

---

## 3. Entity 컨벤션

### 3.1 공통 패턴

```java
@Entity
@Table(name = "테이블명")              // 테이블명: 스네이크 + 단수형 (exam, examinee, examinee_device)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA 기본 생성자 (protected)
public class Exam extends BaseEntity {               // 공통 베이스 엔티티 상속

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_id")          // PK 컬럼명: {테이블명}_id
    private Integer id;                // 필드명은 항상 id

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proctor_id", nullable = false)
    private Proctor proctor;

    @Builder                           // 빌더는 생성자에 붙임 (전체 필드용)
    public Exam(Proctor proctor, String title, ...) { ... }

    // 비즈니스 메서드 (상태 변경)
    public void updateExamInfo(String title, String description) {
        if (title != null) this.title = title;
        if (description != null) this.description = description;
    }
    // 소프트 삭제/복원은 BaseEntity.delete() / BaseEntity.restore() 직접 호출
}
```

### 3.2 규칙 상세

| 규칙 | 설명 | 예시 |
|---|---|---|
| **테이블명** | 스네이크_케이스, **단수형** (ANVI ERD 결정사항) | `exam`, `examinee`, `examinee_device`, `detection_log` |
| **PK 필드** | 항상 `Integer id`, 컬럼명은 `{테이블명}_id` (ERD가 INTEGER 사용) | `@Column(name = "exam_id") private Integer id` |
| **Setter 금지** | `@Setter` 사용 금지, 비즈니스 메서드로 상태 변경. 소프트 삭제는 `BaseEntity.delete()` / `restore()` 직접 호출 | `updateExamInfo()`, `exam.delete()` |
| **연관관계** | 항상 `FetchType.LAZY` | `@ManyToOne(fetch = FetchType.LAZY)` |
| **Enum 매핑** | `@Enumerated(EnumType.STRING)` (제한적 사용) | 상태값은 코드 테이블 참조 (후술) |
| **공통 필드** | `BaseEntity` 상속 (소프트 삭제 포함) | `extends BaseEntity` |
| **`@Builder` 위치** | 클래스 레벨이 아닌 **생성자**에 부착 | `@Builder public Exam(...) { }` |
| **`columnDefinition` 동반 어노테이션** | `CHAR(N)`/`TEXT`/`JSONB` 등 비-기본 타입 지정 시 `@JdbcTypeCode` 짝으로 부착 (§3.5) | `@Column(columnDefinition = "CHAR(6)") @JdbcTypeCode(Types.CHAR)` |

### 3.3 `BaseEntity` (소프트 삭제 포함)

ANVI는 모든 핵심 테이블에 **소프트 삭제**를 적용합니다. `BaseEntity`는 생성/수정 시각뿐 아니라 삭제 관리 필드도 포함합니다.

```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
public abstract class BaseEntity {

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;                    // 생성 일시

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;                    // 수정 일시

    @Column(nullable = false)
    private Boolean deleted = false;                    // 삭제 여부

    private LocalDateTime deletedAt;                    // 삭제 일시 (nullable)

    public void delete() {
        this.deleted = true;
        this.deletedAt = LocalDateTime.now();
    }

    public void restore() {
        this.deleted = false;
        this.deletedAt = null;
    }
}
```

- 컬럼명은 `@Column(name=...)`을 명시하지 않고 Hibernate의 snake_case naming strategy에 위임합니다 (`created_at`, `updated_at`, `deleted`, `deleted_at`).
- 필드명은 `updatedAt` (❌ `modifiedAt` 아님).
- `deleted`는 **Boxed Boolean** (JPA 기본값 처리 호환).
- 삭제/복원은 `delete()` / `restore()` **public** 메서드로 직접 호출 (별도 `softDelete()` 래퍼 불필요).

> [!IMPORTANT]
> 조회 시에는 반드시 `deleted = false` 조건을 추가하거나, Hibernate `@SQLRestriction` / `@Where`를 활용합니다.

### 3.4 상태 이력 테이블

상태는 메인 엔티티에 저장하지 않고 **별도 이력 테이블**로 분리합니다. (예: `exam_status`, `examinee_status`)
이력 테이블은 **BaseEntity를 상속하지 않으며**, `PK`, `FK`, `changed_at`, `code` 4개 컬럼만 가집니다.

```java
@Entity
@Table(name = "exam_status")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_status_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Column(name = "code", nullable = false, length = 10)
    private String code;                // 예: EXM_SCH, EXM_PRG

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;
}
```

### 3.5 `columnDefinition` + `@JdbcTypeCode` 동반 규칙

`CHAR(N)` 처럼 **`length` 만으로 표현되지 않는 고정 길이/특수 SQL 타입**은 `@Column(columnDefinition = "...")` 로 정의합니다.
이때 **반드시 `@JdbcTypeCode(java.sql.Types.XXX)` 을 함께 부착**해야 합니다.

```java
import org.hibernate.annotations.JdbcTypeCode;
import java.sql.Types;

@Column(name = "pin_code", nullable = false, columnDefinition = "CHAR(6)")
@JdbcTypeCode(Types.CHAR)               // ✅ JDBC 가 CHAR 로 바인딩하도록 명시
private String pinCode;

@Column(nullable = false, columnDefinition = "CHAR(7)")
@JdbcTypeCode(Types.CHAR)
private String code;                     // ExamineeStatus.code
```

> [!IMPORTANT]
> `@JdbcTypeCode` 누락 시 Hibernate 는 String 을 기본 `VARCHAR` 로 바인딩합니다.
> 로컬(`ddl-auto=create`/`update`) 에서는 동작하지만, **운영(`ddl-auto=validate`) 에서는 실제 컬럼 타입(CHAR)과 메타데이터(VARCHAR) 불일치로 부팅이 실패**합니다.
> 즉 어노테이션 누락은 “로컬 그린 / 운영 빨강” 형태로 늦게 드러나므로 작성 시점에 짝으로 부착하는 것을 규칙으로 강제합니다.

| 컬럼 타입 | 권장 정의 | 예시 |
|---|---|---|
| `VARCHAR(N)` | `@Column(length = N)` (기본 매핑) — `@JdbcTypeCode` 불필요 | `@Column(length = 30) String email;` |
| `CHAR(N)` | `columnDefinition = "CHAR(N)"` + `@JdbcTypeCode(Types.CHAR)` | `pin_code CHAR(6)`, bcrypt `password CHAR(60)` |
| `TEXT` (장문) | `columnDefinition = "TEXT"` + `@JdbcTypeCode(SqlTypes.LONGVARCHAR)` | `description TEXT` |
| `JSONB` (PostgreSQL) | `columnDefinition = "JSONB"` + `@JdbcTypeCode(SqlTypes.JSON)` | `device_info JSONB` |

> 적용 대상 예: `Proctor.password (CHAR(60))`, `Proctor.phone (CHAR(11))`, `Examinee.pinCode (CHAR(6))`, `ExamStatus.code / ExamineeStatus.code (CHAR(7))`, `Exam.description (TEXT)`.

---

## 4. Controller 컨벤션

### 4.1 클래스 구조

```java
@RestController
@RequestMapping("/api/v1/web/exam")      // API 버저닝: /api/v1/{web|app}/{도메인}
@RequiredArgsConstructor                  // 생성자 주입
public class ExamController implements ExamControllerDocs {  // Swagger 문서 인터페이스

    private final ExamService examService;

    @PostMapping
    public ExamResponseDto.ExamInfo createExam(
            @AuthenticationPrincipal CustomUserPrincipal principal,   // Spring Security Principal 주입
            @Valid @RequestBody ExamRequestDto.Create request) {

        // 반환 타입은 DTO 그대로. GlobalResponseHandler 가 ApiResponse 로 자동 래핑
        return examService.createExam(principal.getUserId(), request);
    }
}
```

> [!NOTE]
> 인증 유저는 Spring Security의 `@AuthenticationPrincipal CustomUserPrincipal`로 주입받아 `principal.getUserId()`로 ID를 꺼내 사용합니다.

### 4.2 규칙 상세

| 규칙 | 설명 |
|---|---|
| **API 접두사** | Web Server는 `/api/v1/web/` / App Server는 `/api/v1/app/` 접두사 사용 |
| **응답 래핑** | Controller는 DTO를 바로 반환. `ApiResponse<T>` 래핑은 `GlobalResponseHandler`가 자동 수행 (수동 래핑 금지) |
| **인증 유저** | `@AuthenticationPrincipal CustomUserPrincipal principal` 로 주입, `principal.getUserId()` 사용 |
| **Validation** | `@Valid` + `@RequestBody`로 DTO 검증 |
| **Swagger 분리** | `controller/docs/{Domain}ControllerDocs.java` 인터페이스에 Swagger 어노테이션 정의, Controller는 `implements` |
| **비즈니스 로직 금지** | Controller는 요청 수신 → Service 호출 → 응답 반환만 수행 |

### 4.3 `ApiResponse<T>` 공통 응답 구조

`global/response/ApiResponse`는 **record**로 정의되며 5개 컴포넌트를 가집니다.

```java
public record ApiResponse<T>(
        boolean success,                      // true / false
        String code,                          // 성공: "SUCCESS" · 실패: ErrorCode.code (예: "COMMON-001")
        String message,                       // 한글 메시지
        T data,                               // 응답 데이터 (nullable)
        List<FieldErrorDetail> errors         // Validation 실패 시만 채워짐 (그 외 null)
) {
    public record FieldErrorDetail(String field, Object rejectedValue, String reason) {}
}
```

| 팩토리 메서드 | 용도 |
|---|---|
| `ApiResponse.success(T data)` | 기본 성공 메시지 + 데이터 |
| `ApiResponse.success(String message, T data)` | 성공 메시지 커스터마이즈 |
| `ApiResponse.fail(String code, String message)` | 에러 응답 |
| `ApiResponse.fail(String code, String message, List<FieldErrorDetail> errors)` | 필드 단위 검증 에러 응답 |

> [!NOTE]
> 기본 성공 메시지는 `"요청이 성공적으로 처리되었습니다."`. 실패 응답은 `success=false`, `code=ErrorCode.code`, `data=null`.

### 4.4 응답 자동 래핑 — `GlobalResponseHandler`

`global/response/GlobalResponseHandler`가 `ResponseBodyAdvice`로 모든 Controller 응답을 가로채 `ApiResponse<T>`로 **자동 래핑**합니다.

- `null` 반환 시 `ApiResponse.success(null)` 로 감쌈.
- 이미 `ApiResponse` 이거나 `ResponseEntity<ApiResponse>` 라면 그대로 통과 (예: 예외 핸들러 응답).
- `/swagger-ui/**`, `/v3/api-docs/**` 는 래핑 제외.

> [!IMPORTANT]
> **팀 컨벤션: Controller는 DTO(또는 `void`)를 바로 반환합니다.**
> 수동으로 `ApiResponse.success(...)` 로 감싸지 않습니다. 자동 래핑에 일관되게 맡겨 중복 래핑을 방지합니다.
> (§4.1 예시 참고 — `return examService.createExam(...)` 처럼 DTO 직접 반환)

---

## 5. Service 컨벤션

> 아래 예시는 `PROCTOR_NOT_FOUND` 등 **도메인 ErrorCode가 추가된 이후 시점**의 예시입니다.
> 현재 ErrorCode에 구현된 것은 `COMMON-xxx`, `AUTH-xxx` 뿐이므로 도메인 작업 시 §8.1처럼 해당 enum 값을 먼저 추가해야 합니다.

```java
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)               // 클래스 레벨: 읽기 전용 트랜잭션
public class ExamService {

    private final ExamRepository examRepository;
    private final ProctorRepository proctorRepository;

    @Transactional                             // 쓰기 메서드만 개별 @Transactional
    public ExamResponseDto.ExamInfo createExam(Integer proctorId, ExamRequestDto.Create request) {
        Proctor proctor = proctorRepository.findById(proctorId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROCTOR_NOT_FOUND));

        Exam exam = Exam.builder()
                .proctor(proctor)
                .title(request.getTitle())
                .scheduledStart(request.getScheduledStart())
                .scheduledEnd(request.getScheduledEnd())
                .build();

        Exam saved = examRepository.save(exam);
        return ExamResponseDto.ExamInfo.from(saved);    // from() 팩토리 사용
    }
}
```

| 규칙 | 설명 |
|---|---|
| **클래스 레벨** | `@Transactional(readOnly = true)` (기본 읽기 전용) |
| **쓰기 메서드** | 개별 `@Transactional` 오버라이드 |
| **엔티티 조회 실패** | `orElseThrow(() -> new BusinessException(ErrorCode.XXX))` |
| **반환값** | Entity가 아닌 **ResponseDto의 내부 클래스** 반환 |
| **DTO 변환** | ResponseDto의 `from()` 정적 팩토리 메서드 사용 |
| **로깅** | `@Slf4j` + `log.info()` / `log.error()` |
| **Javadoc** | 공개 메서드 + helper 모두 §5.1 형식 준수 |
| **helper 구획** | 공개 메서드와 private helper 사이에 `// =====...===== helpers` 구분선 (§5.1) |

### 5.1 메서드 Javadoc 형식

서비스 메서드는 다음 두 형식 중 하나를 사용합니다 — 본문 코드를 읽기 전에 “무슨 일이 일어나는지” 한눈에 파악되도록 강제합니다.

**형식**:
```
/**
 * <명사구 요약>.                              ← 1줄 요약. 마침표로 끝냄.
 * <동작·검증·예외에 대한 1~3 문장 설명>.       ← 부연. "~한다 / ~를 던진다" 어조.
 */
```

**공개 메서드 예시** (ExamService / ExamineeService):

```java
/**
 * 시험 생성.
 * access URL(UUID) 생성 후 시험을 저장하고, 초기 상태(EXM_SCH) 이력을 함께 기록한다.
 */
@Transactional
public ExamResponseDto.Created createExam(...) { ... }

/**
 * 응시자 등록.
 * 시험 소유권 + 등록 가능 상태 + 정원을 검증한 뒤 6자리 PIN 을 생성하고,
 * 응시자와 초기 상태(TKR_REG) 이력을 함께 저장한다. PIN 안내 메일은 트랜잭션 커밋 후 발송된다.
 */
@Transactional
public ExamineeResponseDto.Created register(...) { ... }
```

**Helper 메서드 예시**:

```java
/**
 * 시험 조회 + 소유권 검증.
 * 시험이 없으면 EXAM_NOT_FOUND, 타 감독관 소유면 EXAM_ACCESS_DENIED 를 던진다.
 */
private Exam loadExamOwned(...) { ... }

/**
 * 정원 초과 검증.
 * 현재 등록자 수가 maxExaminees 이상이면 EXAMINEE_EXAM_FULL 을 던진다.
 */
private void ensureCapacity(...) { ... }
```

**섹션 구분선** — 공개 메서드 영역과 private helper 영역을 한눈에 분리합니다:

```java
public ExamineeResponseDto.StatusHistory statusHistory(...) { ... }

// ==================================================================== helpers

private Exam loadExamOwned(...) { ... }
```

helper 가 많을 때는 sub-section 으로 한 번 더 묶을 수 있습니다 (예: `// ============================================================ mail (afterCommit)`).

| 규칙 | 설명 |
|---|---|
| **공개 메서드 Javadoc** | 1줄 요약(명사구 + 마침표) + 부연 1~3문장. 검증·예외·트랜잭션 경계 설명 포함 |
| **helper Javadoc** | 동일 형식. throw 하는 ErrorCode 를 명시 |
| **금지 형식** | endpoint 번호로 구분하는 `// ============================================================ 4.1 등록` 같은 마커. 대신 Javadoc 으로 정보 표현 |
| **helpers 구분선** | `// ==================================================================== helpers` (등호 68자, 공개 메서드 ↔ private helper 경계) |
| **sub-section 구분선** | `// ============================================================ 주제명` (등호 60자) |

> [!TIP]
> 어조는 “~한다 / ~를 던진다 / ~이다” 로 통일합니다. “~합니다” 존댓말은 사용하지 않습니다 (코드 주석은 짧고 명확하게).

---

## 6. Repository 컨벤션

```java
@Repository
public interface ExamRepository extends JpaRepository<Exam, Integer> {
    List<Exam> findByProctorIdAndDeletedFalse(Integer proctorId);
    Optional<Exam> findByIdAndDeletedFalse(Integer examId);
}
```

| 규칙 | 설명 |
|---|---|
| **인터페이스** | `extends JpaRepository<Entity, Integer>` (ERD PK INTEGER 기준) |
| **어노테이션** | `@Repository` 명시 |
| **메서드 네이밍** | Spring Data JPA 쿼리 메서드 명명 규칙 준수 |
| **반환 타입** | 단건 `Optional<T>`, 다건 `List<T>` |
| **소프트 삭제** | 조회 메서드에 `AndDeletedFalse` 조건 필수 포함 |

---

## 7. 상태값 관리: 코드 테이블 vs Enum

ANVI는 **상태값**과 **단순 타입 구분**에 다른 방식을 사용합니다.

### 7.1 상태값 → 공통 코드 테이블 사용

엔티티의 **상태 전이**(시험 상태, 응시자 상태, 기기 상태, 감지 리뷰 상태)는 **Java Enum이 아닌 DB 코드 테이블**(`code_group` + `code_detail`)로 관리합니다.

| 이유 | 설명 |
|---|---|
| **확장성** | 신규 상태 추가 시 DB INSERT만으로 처리, 재배포 불필요 |
| **중앙 관리** | 코드 조회 API를 통해 프론트/앱이 상태 목록을 동적으로 가져옴 |
| **다국어 대응** | `code_detail.value` 등에 한글명/영문명을 직접 관리 |

**DB 저장 형식**: `{그룹접두어}_{상태약어}` 형태의 전역 고유 VARCHAR

```
EXM_SCH  (시험 예정)      EXM_PRG  (시험 진행중)     EXM_CMP  (시험 종료)
TKR_REG  (응시자 등록)    TKR_CON  (응시자 접속)     TKR_CMP  (응시자 완료)
DEV_CON  (기기 연결)      DEV_DIS  (기기 끊김)       DEV_CMP  (기기 완료)
DET_PND  (감지 대기)      DET_CFM  (부정행위 확정)   DET_FPS  (오탐 처리)
```

Java에서는 상수 클래스로 참조값을 관리합니다.

```java
public final class StatusCodes {
    // Exam
    public static final String EXAM_SCHEDULED  = "EXM_SCH";
    public static final String EXAM_IN_PROGRESS = "EXM_PRG";
    public static final String EXAM_COMPLETED  = "EXM_CMP";
    public static final String EXAM_CANCELLED  = "EXM_CAN";
    // Examinee
    public static final String EXAMINEE_REGISTERED = "TKR_REG";
    // ...
    private StatusCodes() {}
}
```

### 7.2 단순 타입 구분 → Java Enum 사용

상태 전이가 아닌 **단순 분류값**은 기존 방식대로 Java Enum을 사용합니다.

#### description 필드가 있는 Enum

```java
@Getter
@RequiredArgsConstructor
public enum DetectionType {
    SUSPICIOUS("의심 행동"),
    CHEATING("부정행위 확정");

    private final String description;
}
```

#### 단순 Enum

```java
public enum AiDelegate {
    NPU, GPU, CPU
}

public enum ReportType {
    PDF, EXCEL
}
```

| 규칙 | 설명 |
|---|---|
| **위치** | `domain/{도메인}/type/` 패키지 |
| **한글 설명** | 비즈니스 의미가 있으면 `description` 필드 + `@Getter` + `@RequiredArgsConstructor` |
| **DB 저장** | `@Enumerated(EnumType.STRING)` — 문자열로 저장 |
| **네이밍** | `SCREAMING_SNAKE_CASE` |

### 7.3 ANVI 주요 Enum 목록

| Enum | 위치 | 값 | 비고 |
|---|---|---|---|
| `DetectionType` | `detection/type` | `SUSPICIOUS`, `CHEATING` | 감지 유형 |
| `VlmScenario` | `detection/type` | `PHONE_USAGE`, `UNAUTHORIZED_MATERIAL`, `PERSON_PRESENCE`, `GAZE_AWAY`, `ABSENCE`, `OTHER` | VLM 시나리오 |
| `RiskLevel` | `detection/type` | `LOW`, `MEDIUM`, `HIGH` | 위험 등급 |
| `AiDelegate` | `device/type` | `NPU`, `GPU`, `CPU` | AI 추론 자원 |
| `ReportType` | `report/type` | `PDF`, `EXCEL` | 리포트 유형 |

> [!NOTE]
> `ExamStatus`, `ExamineeStatus`, `ExamineeDeviceStatus`, `DetectionLogStatus`(감지 리뷰 판정 포함)는 **Enum이 아닌 DB 코드 테이블**로 관리합니다.
> 즉, 감지 리뷰의 `PENDING`/`CONFIRMED`/`FALSE_POSITIVE`는 `DET_PND`/`DET_CFM`/`DET_FPS` 코드로 `detection_log_status` 이력 테이블에 기록됩니다.

---

## 8. 에러 처리 컨벤션

### 8.1 `ErrorCode` Enum

코드 형식은 **`{GROUP}-{NNN}`** (대문자 도메인 그룹 + 3자리 숫자).
어노테이션은 `@Getter @RequiredArgsConstructor`.

```java
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    // Common (공통)
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COMMON-001", "서버 오류가 발생했습니다."),
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "COMMON-002", "입력값이 올바르지 않습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "COMMON-003", "허용되지 않은 메서드입니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "COMMON-004", "요청한 리소스를 찾을 수 없습니다."),

    // Auth (인증/인가)
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "AUTH-001", "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "AUTH-002", "접근 권한이 없습니다."),

    // 🚧 아래는 도메인 추가 시 작성 (접두사 예시만, 숫자는 001부터)
    // PROCTOR_NOT_FOUND(HttpStatus.NOT_FOUND, "PROCTOR-001", "해당 감독관을 찾을 수 없습니다."),
    // EXAM_NOT_FOUND(HttpStatus.NOT_FOUND, "EXAM-001", "해당 시험을 찾을 수 없습니다."),
    // EXAMINEE_NOT_FOUND(HttpStatus.NOT_FOUND, "EXAMINEE-001", "해당 응시자를 찾을 수 없습니다."),
    // INVALID_PIN(HttpStatus.UNAUTHORIZED, "EXAMINEE-002", "PIN이 올바르지 않습니다."),
    ;

    private final HttpStatus httpStatus;
    private final String code;        // {GROUP}-{NNN}
    private final String message;     // 한글 에러 메시지
}
```

### 8.2 에러 코드 그룹 규칙

| GROUP | 도메인 | 비고 |
|---|---|---|
| `COMMON` | 공통/서버 오류 | 500, 400(Validation), 405, 404 |
| `AUTH` | 인증/인가 | 401, 403, 토큰 만료 등 |
| `PROCTOR` | 감독관 | Web 전용 |
| `EXAM` | 시험 | |
| `EXAMINEE` | 응시자 | App 전용 |
| `DEVICE` | 응시자 기기 | App 전용 |
| `PRECHECK` | 사전 점검 | App 전용 |
| `DETECTION` | 감지 로그 | |
| `REPORT` | 리포트 | Web 전용 |

현재 구현된 값은 `COMMON-001~004`, `AUTH-001~002` 뿐이며 나머지는 도메인 추가 시 001부터 순차 부여합니다.

### 8.3 `BusinessException`

`RuntimeException`을 상속하고 `ErrorCode`를 final 필드로 가집니다. 생성자는 **2개** 제공:

```java
// 기본: ErrorCode.message 를 그대로 사용
throw new BusinessException(ErrorCode.EXAM_NOT_FOUND);

// 문맥 메시지 오버라이드 (ErrorCode는 유지)
throw new BusinessException(ErrorCode.EXAM_NOT_FOUND,
        "시험 id=" + examId + " 를 찾을 수 없습니다.");
```

`errorCode`는 `@Getter`로 노출되어 `GlobalExceptionHandler`가 HTTP 상태·code 결정에 사용합니다.

### 8.4 `GlobalExceptionHandler`

`@RestControllerAdvice`로 아래 예외를 **전역 처리**합니다.

> [!NOTE]
> **비즈니스 예외 래핑 목적의 try-catch 외에는 중복 catch 지양.**
> 즉, 외부 API 호출 실패 등 `BusinessException`으로 감싸서 다시 던지는 용도의 try-catch는 정상 패턴이지만, 단순 로깅이나 응답 변환 목적의 catch는 추가하지 않습니다 (로깅은 AOP, 응답 래핑은 Handler가 담당).

| 예외 | 매핑 ErrorCode | HTTP |
|---|---|---|
| `BusinessException` | 내장 `ErrorCode` 사용 | ErrorCode 기준 |
| `MethodArgumentNotValidException` | `INVALID_INPUT_VALUE` + `errors: List<FieldErrorDetail>` | 400 |
| `AuthenticationException` | `UNAUTHORIZED` | 401 |
| `AccessDeniedException` | `FORBIDDEN` | 403 |
| `HttpRequestMethodNotSupportedException` | `METHOD_NOT_ALLOWED` | 405 |
| `Exception` (fallback) | `INTERNAL_SERVER_ERROR` | 500 |

---

## 9. Swagger (API 문서화) 컨벤션

### 9.1 ControllerDocs 인터페이스 분리

```java
@Tag(name = "시험 관리 API", description = "감독관의 시험 생성/수정/삭제/상태 변경 API")
public interface ExamControllerDocs {

    @Operation(summary = "시험 생성", description = "감독관이 새 시험을 생성합니다.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "성공"),
        @ApiResponse(responseCode = "400", description = "EXAM-002: 진행 중인 시험이 아닙니다."),
        @ApiResponse(responseCode = "404", description = "PROCTOR-001: 해당 감독관을 찾을 수 없습니다.")
    })
    ApiResponse<ExamResponseDto.ExamInfo> createExam(
            @Parameter(hidden = true) CustomUserPrincipal principal,
            @RequestBody ExamRequestDto.Create request);
}
```

| 규칙 | 설명 |
|---|---|
| **인터페이스 위치** | `controller/docs/{Domain}ControllerDocs.java` |
| **`@Tag`** | 인터페이스에 API 그룹명 정의 |
| **`@Operation`** | 각 메서드에 summary + description |
| **`@ApiResponses`** | 응답 코드별 에러 코드 표기 (ErrorCode 코드 사용) |
| **`@Schema`** | DTO 필드마다 description + example 표기 |

### 9.2 DTO 필드 문서화

```java
@Schema(description = "시험 제목", example = "2026년 1학기 중간고사")
private String title;

@Schema(description = "예정 시작 일시", example = "2026-04-20T10:00:00Z")
private LocalDateTime scheduledStart;

@Schema(description = "최대 응시자 수", example = "100")
private Integer maxExaminees;
```

---

## 10. 인증/보안 컨벤션

ANVI는 **사용자 유형에 따른 이중 인증** 방식을 사용합니다.

### 10.1 감독관 인증 (Web Server)

| 항목 | 현재 상태 |
|---|---|
| **인증 방식** | JWT **Access Token만** 구현 (Refresh Token 🚧 미구현) |
| **Access Token** | `Authorization: Bearer {token}` 헤더. 만료는 `jwt.access-token-expiration` (ms) 프로퍼티 |
| **JWT 라이브러리** | jjwt 사용 (버전은 §12.1 참조). 서명키 `Keys.hmacShaKeyFor(secret)` (HMAC-SHA, secret ≥ 32B) |
| **Provider** | `JwtProvider.createAccessToken(Integer userId, String role)` — userId와 role 만 클레임에 포함 |
| **필터** | `JwtAuthenticationFilter` 가 `Authorization` 헤더를 파싱해 `CustomUserPrincipal(userId, role)`을 `SecurityContext`에 주입 |
| **Principal** | `CustomUserPrincipal(Integer userId, String role)` — `getAuthorities()`는 `[SimpleGrantedAuthority(role)]` 반환 |
| **Refresh Token** | 🚧 미구현 (HttpOnly 쿠키, reissue 엔드포인트, 블랙리스트 TODO) |
| **블랙리스트** | 🚧 Redis 인프라는 준비됨 (`RedisConfig` fail-fast ping), 로직 미구현 |
| **비밀번호 해시** | **BCrypt** (`BCryptPasswordEncoder` 빈, `SecurityConfig`) |
| **인증 유저 주입** | `@AuthenticationPrincipal CustomUserPrincipal principal` 로 주입 |
| **인증 실패 (401)** | `CustomAuthenticationEntryPoint` → `ApiResponse.fail("AUTH-001", ...)` |
| **인가 실패 (403)** | `CustomAccessDeniedHandler` → `ApiResponse.fail("AUTH-002", ...)` |
| **SecurityConfig 기본값** | `anyRequest().authenticated()` · `/swagger-ui/**`, `/v3/api-docs/**`, `/error` 만 permitAll |

**application.yml 샘플**
```yaml
jwt:
  secret: ${JWT_SECRET}            # 32바이트 이상
  access-token-expiration: 1800000 # 30분 (ms)
```

### 10.2 응시자 인증 (App Server)

App Server 측은 아직 구현 전입니다. 계획:

| 항목 | 계획 |
|---|---|
| **인증 방식** | QR/URL + PIN 6자리 기반 세션 토큰 발급 (회원가입 없음) |
| **세션 토큰** | JWT 형태로 발급, `Authorization: Bearer {token}` 헤더 |
| **PIN 검증** | `(exam_id, pin_code)` 조합이 UNIQUE. 일정 횟수 실패 시 잠금 처리 |
| **토큰 유효기간** | 시험 종료 시각까지 |
| **인증 유저 주입** | `@AuthenticationPrincipal CustomUserPrincipal principal` (감독관과 동일) |

---

## 11. 네이밍 요약표

| 대상 | 규칙 | 예시 |
|---|---|---|
| **패키지** | `lowercase` | `exam`, `examinee`, `detection`, `report` |
| **클래스** | `PascalCase` | `ExamService`, `ExamineeDevice`, `DetectionLog` |
| **DTO 파일** | `{Domain}RequestDto` / `{Domain}ResponseDto` | `ExamRequestDto.java`, `ExamResponseDto.java` |
| **DTO 내부 클래스** | 행위/명사 `PascalCase` | `Create`, `Register`, `Update`, `Review`, `ExamInfo`, `Detail` |
| **Entity 필드** | `camelCase` | `scheduledStart`, `maxExaminees`, `lastHeartbeat` |
| **DB 컬럼** | `snake_case` | `scheduled_start`, `max_examinees`, `last_heartbeat` |
| **DB 테이블** | `snake_case` + **단수형** | `exam`, `examinee`, `examinee_device`, `detection_log` |
| **Enum 값** | `SCREAMING_SNAKE_CASE` | `SUSPICIOUS`, `PHONE_USAGE`, `NPU` |
| **상태 코드** | `{GROUP}_{STATE}` (VARCHAR) | `EXM_SCH`, `TKR_CON`, `DEV_DIS`, `DET_CFM` |
| **ErrorCode enum명** | `SCREAMING_SNAKE_CASE` | `EXAM_NOT_FOUND`, `INVALID_PIN` |
| **ErrorCode.code** | `{GROUP}-{NNN}` | `COMMON-001`, `AUTH-001`, `EXAM-001` |
| **API 경로** | `kebab-case` (경로), `camelCase` (파라미터) | `/api/v1/web/exam/{examId}/status/history` |

---

## 12. 주요 의존성 & 어노테이션 매핑

```
Lombok         → @Getter, @Builder, @NoArgsConstructor, @RequiredArgsConstructor, @Slf4j
Spring         → @RestController, @Service, @Repository, @Transactional
JPA            → @Entity, @Table, @Id, @ManyToOne, @Enumerated, @SQLRestriction
Validation     → @Valid, @NotBlank, @Email, @Pattern, @Size
Swagger        → @Tag, @Operation, @Schema, @ApiResponses, @Parameter
Security       → @AuthenticationPrincipal (Principal = CustomUserPrincipal)
Real-time      → @EventListener (Redis Pub/Sub), SseEmitter (SSE)
```

### 12.1 주요 라이브러리

| 라이브러리 | 버전 | 용도 |
|---|---|---|
| Spring Boot | 3.5.x | 전체 프레임워크 |
| `spring-boot-starter-data-redis` | (Boot 관리) | Redis Pub/Sub, (예정) JWT 블랙리스트 |
| `io.jsonwebtoken:jjwt` | 0.12.5 | JWT 생성/검증 |
| `springdoc-openapi-starter-webmvc-ui` | 2.8.16 | Swagger UI |
| `org.postgresql:postgresql` | runtimeOnly | PostgreSQL 드라이버 |

---

## 13. 로깅 컨벤션

ANVI는 **요청 단위 traceId + Controller/Service 자동 로깅** 방식을 사용합니다.
수동으로 `log.info("진입…")` / `log.info("종료…")`를 찍지 마세요 — 중복입니다.

### 13.1 요청/응답 로깅 — `RequestLoggingFilter`

`global/filter/RequestLoggingFilter` (HIGHEST_PRECEDENCE)가 모든 HTTP 요청에 다음을 수행합니다:

- 8자리 UUID `traceId`를 MDC에 주입 (로그 패턴에 `%X{traceId}` 포함 권장)
- `[REQUEST] METHOD URI` 로깅
- 응답 시 `[RESPONSE] METHOD URI status=... duration=...ms` 로깅
- 예외 발생 시 `[EXCEPTION]` 라인 추가
- `/swagger-ui/**`, `/v3/api-docs/**` 는 제외

### 13.2 메서드 실행 로깅 — `LoggingAspect`

`global/aop/LoggingAspect`가 아래 포인트컷에 AOP로 실행 시간 및 예외를 자동 기록합니다:

- `com.ssafy.anvi.{app|web}.domain..controller..*`
- `com.ssafy.anvi.{app|web}.domain..service..*`

출력 형식:

| 태그 | 설명 |
|---|---|
| `[START]` | 메서드 진입 시 |
| `[END] - {ms}ms` | 정상 종료 시 |
| `[WARN]` | `BusinessException` 발생 (비즈니스 예외) |
| `[ERROR]` | 그 외 예외 발생 |

메시지 포맷은 `global/logging/LogMessageUtil` 유틸을 통해 통일됩니다.

### 13.3 수동 로그 규칙

| 상황 | 권장 |
|---|---|
| 메서드 진입/종료 | ❌ AOP가 처리. 추가 로깅 금지 |
| 비즈니스 분기/중요 상태 변경 | ✅ `log.info("[상태] examId={} → {}", id, status)` |
| 외부 API/AI 호출 결과 | ✅ `log.info` / 실패는 `log.warn` |
| 복구 불가 오류 | ✅ `log.error`. 단, Controller 내부는 try-catch 추가 금지/Service 내부 try-catch로 감싸지 않고 `BusinessException` throw 권장 |

---

## 부록. ANVI 도메인 목록

| 도메인 | 서버 | 엔티티 | 설명 |
|---|---|---|---|
| `proctor` | Web | `Proctor` | 감독관 |
| `exam` | Web / App | `Exam`, `ExamStatus` | 시험 |
| `examinee` | Web / App | `Examinee`, `ExamineeStatus` | 응시자 |
| `device` | App | `ExamineeDevice`, `ExamineeDeviceStatus` | 응시자 기기 |
| `precheck` | App | `PrecheckResult` | 사전 점검 결과 |
| `detection` | Web / App | `DetectionLog`, `DetectionLogStatus` | AI 감지 로그 |
| `report` | Web | `ExamReport` | 감독 리포트 |
| `code` | Web / App | `CodeGroup`, `CodeDetail` | 공통 코드 |
| `auth` | Web / App | — | 인증 (감독관 JWT / 응시자 PIN) |
| `sse` | Web / App | — | 실시간 이벤트 연결 |
