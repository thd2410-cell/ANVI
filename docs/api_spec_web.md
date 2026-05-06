**ANVI Application**

**API 명세서 (WEB 서버)**

Android App (APP 서버)  |  감독관 웹 (WEB 서버)

# **1\. 개요**

이 문서는 ANVI Application Server와 Client Device(Android App, Web Browser) 간의 연동 통신 규격을 명시한다. Device는 HTTPS RESTful API 방식으로 접속하며, SSE(Server-Sent Events)를 통한 실시간 연결도 지원한다.

## **1.1 서버 구분**

| 구분 | 대상 클라이언트 | 주요 역할 |
| ----- | ----- | ----- |
| **APP 서버** | Android 앱 (ANVI 앱) | 응시자 PIN 인증, 기기 등록 / 하트비트, 사전 점검 결과 저장, AI 감지 로그 전송, 응시자 상태 전이 |
| **WEB 서버** | 감독관 웹 브라우저 | 감독관 계정 관리, 시험 CRUD, 응시자 관리, 감지 로그 조회 / 판정, 기기 / 사전 점검 read-only 조회, 대시보드 / SSE / 리포트 |

## **1.2 공통 응답 형식**

* 성공 시 HTTP 200/201, 실패 시 4xx/5xx 반환

* 모든 API는 JWT Bearer Token 인증을 사용한다. (공개 API 제외)

* 날짜/시간 형식 : ISO 8601 (예: 2026-04-16T10:00:00Z)

* Soft Delete 적용 : deleted=true, deleted\_at 필드로 논리 삭제 처리

## **1.3 서비스 URL**

* 배포 서버 : https://{서버주소} (미정, 추후 업데이트)

* APP API Base : https://{서버주소}/api/v1/app

* WEB API Base : https://{서버주소}/api/v1/web

# **2\. WEB 서버 API — 감독관 (Proctor)**

## **2.1 감독관 로그인 (Login)**

### **2.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 감독관이 이메일과 비밀번호로 인증하고 JWT 토큰 세트를 발급받습니다.

### **2.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/auth/login

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 이메일 | **email** | admin@anvi.io | proctor.email |
| String | 비밀번호 | **password** | Admin1234\!@ | HTTPS 통신 필수 |

### **2.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 접근 토큰 | **accessToken** | eyJhbGci... | 수명: 30분 |
| String | 갱신 토큰 | **refreshToken** | eyJhbGci... | 수명: 14일 |
| Long | 감독관 ID | **proctorId** | 1 | proctor.proctor\_id |
| String | 이름 | **name** | 홍길동 |  |
| Boolean | 관리자 여부 | **admin** | false | proctor.admin |

## **2.2 감독관 로그아웃 (Logout)**

### **2.2.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 서버의 Refresh Token을 폐기하여 세션을 종료합니다.

### **2.2.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/auth/logout

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 갱신 토큰 | **refreshToken** | eyJhbGci... | 서버에서 즉시 파기 |

### **2.2.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 처리 결과 | **message** | 로그아웃 되었습니다. | 별도 data 없음 |

## **2.3 Access 토큰 재발급**

### **2.3.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 만료된 Access Token을 Refresh Token으로 재발급합니다.

### **2.3.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/auth/refresh

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 갱신 토큰 | **refreshToken** | eyJhbGci... | Not Blank |

### **2.3.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 새 접근 토큰 | **accessToken** | eyJhbGci... |  |
| String | 새 갱신 토큰 | **refreshToken** | eyJhbGci... | Rotation 적용 |

## **2.4 감독관 회원가입 (Sign Up)**

### **2.4.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 신규 감독관 계정을 생성합니다. 초기 관리자 계정 또는 관리자가 신규 감독관을 등록하는 방식입니다.

### **2.4.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/auth/signup

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 이메일 | **email** | admin@anvi.io | proctor.email, 중복 불가 |
| String | 비밀번호 | **password** | Admin1234\!@ | 영문+숫자+특수문자 |
| String | 이름 | **name** | 홍길동 | proctor.name |
| String | 전화번호 | **phone** | 01012345678 | Optional, 하이픈 제외 |
| String | 소속 기관 | **organization** | SSAFY | Optional |

### **2.4.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 감독관 ID | **proctorId** | 1 | proctor.proctor\_id |
| String | 이메일 | **email** | admin@anvi.io |  |
| String | 이름 | **name** | 홍길동 |  |

## **2.5 내 정보 조회**

### **2.5.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 현재 로그인된 감독관의 프로필 정보를 조회합니다.

### **2.5.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/proctor/me

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| – | 별도 요청 Body나 Parameter 없음 | **–** | – | 인증 토큰으로 사용자 식별 |

### **2.5.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 감독관 ID | **proctorId** | 1 |  |
| String | 이메일 | **email** | admin@anvi.io |  |
| String | 이름 | **name** | 홍길동 |  |
| String | 전화번호 | **phone** | 01012345678 |  |
| String | 소속 기관 | **organization** | SSAFY |  |
| Boolean | 관리자 여부 | **admin** | false |  |
| String | 마지막 로그인 | **lastLoginAt** | 2026-04-16T10:00:00Z | ISO 8601 |

## **2.6 감독관 정보 수정**

### **2.6.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 현재 로그인된 감독관의 프로필 정보를 수정합니다.

### **2.6.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/proctor/me

**Method : PATCH**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 이름 | **name** | 홍길동 | Optional |
| String | 전화번호 | **phone** | 01012345678 | Optional |
| String | 소속 기관 | **organization** | SSAFY | Optional |

### **2.6.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 감독관 ID | **proctorId** | 1 |  |
| String | 수정 일시 | **modifiedAt** | 2026-04-20T10:00:00Z | ISO 8601 |

## **2.7 비밀번호 변경**

### **2.7.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 현재 로그인된 감독관의 비밀번호를 변경합니다.

### **2.7.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/proctor/me/password

**Method : PATCH**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 현재 비밀번호 | **currentPassword** | Admin1234\!@ | Not Blank |
| String | 새 비밀번호 | **newPassword** | NewPass5678\!@ | 영문+숫자+특수문자 조합 |

### **2.7.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 처리 결과 | **message** | 비밀번호가 변경되었습니다. | 별도 data 없음 |

# **3\. WEB 서버 API — 시험 관리 (Exam)**

## **3.1 시험 생성**

### **3.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 새로운 시험을 생성합니다. 생성 시 접속 URL(access\_url)이 자동 발급됩니다.

### **3.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 시험 제목 | **title** | 2026 상반기 모의고사 | exam.title, 최대 50자 |
| String | 시험 설명 | **description** | 전산 직군 적성 평가 | Optional |
| String | 입장 허용 시작 일시 | **admissionStartAt** | 2026-04-20T09:00:00Z | exam.admission\_start\_at |
| String | 예정 시작 일시 | **scheduledStart** | 2026-04-20T10:00:00Z | exam.scheduled\_start |
| String | 예정 종료 일시 | **scheduledEnd** | 2026-04-20T12:00:00Z | exam.scheduled\_end |
| Integer | 시험 시간(분) | **durationMinutes** | 120 | exam.duration\_minutes |
| Integer | 최대 응시자 수 | **maxExaminees** | 50 | exam.max\_examinees |

### **3.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 시험 ID | **examId** | 1 | exam.exam\_id |
| String | 시험 제목 | **title** | 2026 상반기 모의고사 |  |
| String | 접속 URL | **accessUrl** | https://.../exam/abc123 | 자동 생성된 고유 URL |
| String | 생성 일시 | **createdAt** | 2026-04-16T10:00:00Z |  |

## **3.2 시험 목록 조회**

### **3.2.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 로그인된 감독관이 생성한 시험 목록을 페이징하여 조회합니다.

### **3.2.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Integer | 페이지 번호 | **page** | 0 | Query Parameter, 기본값 0 |
| Integer | 페이지 크기 | **size** | 20 | Query Parameter, 기본값 20 |

### **3.2.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 전체 시험 수 | **totalElements** | 15 |  |
| Integer | 전체 페이지 수 | **totalPages** | 1 |  |
| Boolean | 마지막 페이지 여부 | **isLast** | true |  |
| Array | 시험 목록 | **exams** |  |  |
| Long | (List) 시험 ID | **examId** | 1 |  |
| String | (List) 시험 제목 | **title** | 2026 상반기 모의고사 |  |
| String | (List) 예정 시작 | **scheduledStart** | 2026-04-20T10:00:00Z |  |
| String | (List) 예정 종료 | **scheduledEnd** | 2026-04-20T12:00:00Z |  |
| String | (List) 현재 상태 | **currentStatus** | SCHEDULED | 최신 exam\_status.code |
| Integer | (List) 응시자 수 | **examineeCount** | 30 | 등록된 응시자 수 |

## **3.3 시험 상세 조회**

### **3.3.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 시험의 상세 정보를 조회합니다.

### **3.3.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 조회할 시험 ID |

### **3.3.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 시험 ID | **examId** | 1 |  |
| String | 시험 제목 | **title** | 2026 상반기 모의고사 |  |
| String | 시험 설명 | **description** | 전산 직군 적성 평가 |  |
| String | 접속 URL | **accessUrl** | https://.../exam/abc123 |  |
| String | 입장 허용 시작 | **admissionStartAt** | 2026-04-20T09:00:00Z |  |
| String | 예정 시작 | **scheduledStart** | 2026-04-20T10:00:00Z |  |
| String | 예정 종료 | **scheduledEnd** | 2026-04-20T12:00:00Z |  |
| Integer | 시험 시간(분) | **durationMinutes** | 120 |  |
| Integer | 최대 응시자 수 | **maxExaminees** | 50 |  |
| String | 현재 상태 | **currentStatus** | SCHEDULED | 최신 exam\_status |
| String | 생성 일시 | **createdAt** | 2026-04-16T10:00:00Z |  |

## **3.4 시험 수정**

### **3.4.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 시험 시작 전 시험 정보를 수정합니다.

### **3.4.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}

**Method : PATCH**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 수정할 시험 ID |
| String | 시험 제목 | **title** | 수정된 시험명 | Optional |
| String | 시험 설명 | **description** | 수정된 설명 | Optional |
| String | 예정 시작 일시 | **scheduledStart** | 2026-04-21T10:00:00Z | Optional |
| String | 예정 종료 일시 | **scheduledEnd** | 2026-04-21T12:00:00Z | Optional |
| Integer | 시험 시간(분) | **durationMinutes** | 120 | Optional |
| Integer | 최대 응시자 수 | **maxExaminees** | 50 | Optional |

### **3.4.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 시험 ID | **examId** | 1 |  |
| String | 수정 일시 | **modifiedAt** | 2026-04-16T11:00:00Z | ISO 8601 |

## **3.5 시험 삭제**

### **3.5.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 시험을 논리 삭제(Soft Delete) 처리합니다.

### **3.5.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}

**Method : DELETE**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 삭제할 시험 ID |

### **3.5.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 처리 결과 | **message** | 시험이 삭제되었습니다. | 별도 data 없음 |

## **3.6 시험 상태 변경**

### **3.6.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 시험의 상태를 변경합니다. 상태 변경 이력이 exam\_status 테이블에 기록됩니다.

### **3.6.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}/status

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 대상 시험 ID |
| String | 상태 코드 | **code** | EXM\_PRG | 예) EXM\_SCH, EXM\_PRG, EXM\_CMP, EXM\_CAN |

### **3.6.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 시험 ID | **examId** | 1 |  |
| String | 변경된 상태 | **statusCode** | EXM\_PRG |  |
| String | 변경 일시 | **changedAt** | 2026-04-20T10:00:00Z |  |

## **3.7 시험 상태 이력 조회**

### **3.7.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 시험의 상태 변경 이력을 조회합니다.

### **3.7.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}/status/history

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 조회할 시험 ID |

### **3.7.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Array | 상태 이력 목록 | **statusHistory** |  |  |
| Long | (List) 이력 ID | **examStatusId** | 1 | exam\_status.exam\_status\_id |
| String | (List) 상태 코드 | **code** | EXM\_PRG |  |
| String | (List) 변경 일시 | **changedAt** | 2026-04-20T10:00:00Z | ISO 8601 |

## **3.8 시험 종합 대시보드**

### **3.8.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : "진행 중인 시험 관리" 페이지의 상단 종합 카운트 박스를 위한 데이터를 한 번에 반환합니다. 응시자 상태별 카운트 + 감지 통계 (detection_type / verdict 별).

### **3.8.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}/dashboard

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 조회할 시험 ID |

### **3.8.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Object | 시험 정보 | **exam** |  |  |
| Long | (exam) 시험 ID | **examId** | 10 |  |
| String | (exam) 제목 | **title** | SSAFY 알고리즘 테스트 |  |
| String | (exam) 예정 시작 | **scheduledStart** | 2026-04-28T14:00:00Z |  |
| String | (exam) 예정 종료 | **scheduledEnd** | 2026-04-28T16:00:00Z |  |
| String | (exam) 현재 상태 | **currentStatus** | IN\_PROGRESS | SCHEDULED / IN\_PROGRESS / COMPLETED / CANCELLED |
| Object | 응시자 카운트 | **examineeCounts** |  | 응시자별 latest examinee\_status 기준 |
| Long | (examineeCounts) 전체 | **total** | 48 | examinee 총 수 |
| Long | (examineeCounts) REGISTERED | **registered** | 1 | TKR\_REG |
| Long | (examineeCounts) CONNECTED | **connected** | 45 | TKR\_CON |
| Long | (examineeCounts) COMPLETED | **completed** | 0 | TKR\_CMP |
| Long | (examineeCounts) ABSENT | **absent** | 0 | TKR\_ABS |
| Long | (examineeCounts) DISCONNECTED | **disconnected** | 0 | device 도메인 미구현 — 현재 항상 0 stub |
| Object | 감지 카운트 | **detectionCounts** |  | exam의 모든 detection\_log 집계 |
| Long | (detectionCounts) 전체 | **total** | 7 | cheating + suspicious |
| Long | (detectionCounts) 부정 확정 | **cheating** | 3 | detection\_type=CHEATING |
| Long | (detectionCounts) 의심 행동 | **suspicious** | 4 | detection\_type=SUSPICIOUS |
| Long | (detectionCounts) 미처리 | **pending** | 5 | verdict IS NULL |
| Long | (detectionCounts) 부정 확정됨 | **confirmed** | 1 | verdict=TRUE |
| Long | (detectionCounts) 오탐 처리됨 | **falsePositive** | 1 | verdict=FALSE |

# **4\. WEB 서버 API — 응시자 관리 (Examinee)**

## **4.1 응시자 등록**

### **4.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 시험에 응시자를 등록합니다. 등록 시 6자리 PIN 코드가 자동 생성됩니다.

### **4.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}/examinee

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 응시자를 등록할 시험 ID |
| String | 이름 | **name** | 홍길동 | examinee.name, 최대 10자 |
| String | 이메일 | **email** | hong@ssafy.com | NOT NULL, 시험 안내 이메일 발송 필수 |

### **4.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 응시자 ID | **examineeId** | 1 | examinee.examinee\_id |
| String | 이름 | **name** | 홍길동 |  |
| String | PIN 코드 | **pinCode** | 482931 | 6자리 자동 생성, 앱 로그인에 사용 |
| String | 생성 일시 | **createdAt** | 2026-04-16T10:00:00Z |  |

## **4.2 응시자 수정**

### **4.2.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 등록된 응시자의 이름 또는 이메일을 수정합니다.

### **4.2.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/examinee/{examineeId}

**Method : PATCH**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examineeId** | 1 | 수정할 응시자 ID |
| String | 이름 | **name** | 홍길동 | Optional |
| String | 이메일 | **email** | hong@ssafy.com | Optional |

### **4.2.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 응시자 ID | **examineeId** | 1 |  |
| String | 수정 일시 | **modifiedAt** | 2026-04-16T11:00:00Z | ISO 8601 |

## **4.3 PIN 코드 재발급**

### **4.3.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 응시자의 PIN 코드를 재발급하고 이메일로 재발송합니다.

### **4.3.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/examinee/{examineeId}/pin

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examineeId** | 1 | 대상 응시자 ID |

### **4.3.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 응시자 ID | **examineeId** | 1 |  |
| String | 새 PIN 코드 | **pinCode** | 719283 | 새로 발급된 6자리 PIN |
| String | 발급 일시 | **createdAt** | 2026-04-16T10:00:00Z |  |

## **4.4 응시자 목록 조회**

### **4.4.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 시험에 등록된 응시자 목록을 조회합니다.

### **4.4.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}/examinee

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 조회할 시험 ID |
| Integer | 페이지 번호 | **page** | 0 | 기본값 0 |
| Integer | 페이지 크기 | **size** | 20 | 기본값 20 |

### **4.4.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 전체 응시자 수 | **totalElements** | 30 |  |
| Integer | 전체 페이지 수 | **totalPages** | 2 |  |
| Boolean | 마지막 페이지 여부 | **isLast** | false |  |
| Array | 응시자 목록 | **examinees** |  |  |
| Long | (List) 응시자 ID | **examineeId** | 1 |  |
| String | (List) 이름 | **name** | 홍길동 |  |
| String | (List) 이메일 | **email** | hong@ssafy.com |  |
| String | (List) 현재 상태 | **currentStatus** | CONNECTED | 최신 examinee\_status.code |
| Boolean | (List) 사전점검 완료 | **precheckDone** | false | precheck\_result 기준 (현재 stub: false) |
| Object | (List) 응시자별 감지 통계 | **detectionStats** |  | batch group-by 집계 |
| Long | (detectionStats) 부정 감지 수 | **cheating** | 2 | detection\_type=CHEATING |
| Long | (detectionStats) 의심 감지 수 | **suspicious** | 3 | detection\_type=SUSPICIOUS |

## **4.5 응시자 상세 조회**

### **4.5.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 응시자의 상세 정보 및 기기 정보를 조회합니다.

### **4.5.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/examinee/{examineeId}

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examineeId** | 1 | 조회할 응시자 ID |

### **4.5.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 응시자 ID | **examineeId** | 1 |  |
| String | 이름 | **name** | 홍길동 |  |
| String | 이메일 | **email** | hong@ssafy.com |  |
| String | 현재 상태 | **currentStatus** | CONNECTED | 최신 examinee\_status |
| Object | 기기 정보 | **device** |  | examinee\_device 기준 |
| String | (device) 모델 | **deviceModel** | Galaxy S24 |  |
| String | (device) OS | **osVersion** | Android 14 |  |
| String | (device) ANVI 앱 버전 | **appVersion** | 1.2.3 |  |
| String | (device) AI 자원 | **aiDelegate** | NPU | NPU/GPU/CPU |
| String | (device) 마지막 하트비트 | **lastHeartbeat** | 2026-04-20T10:30:00Z |  |
| Object | 사전 점검 | **precheck** |  | precheck\_result 기준 |
| Boolean | (precheck) 본인확인 | **identityVerified** | true |  |
| Boolean | (precheck) 환경 촬영 | **environmentVerified** | true |  |
| Boolean | (precheck) 카메라 위치 | **cameraPositionVerified** | true |  |
| Boolean | (precheck) 배터리 최적화 해제 | **batteryOptimizationOff** | true |  |

## **4.6 응시자 삭제**

### **4.6.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 시험에서 응시자를 논리 삭제합니다.

### **4.6.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/examinee/{examineeId}

**Method : DELETE**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examineeId** | 1 | 삭제할 응시자 ID |

### **4.6.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 처리 결과 | **message** | 응시자가 삭제되었습니다. | 별도 data 없음 |

## **4.7 응시자 상태 이력 조회**

### **4.7.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 응시자의 상태 변경 이력을 조회합니다.

### **4.7.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/examinee/{examineeId}/status/history

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examineeId** | 1 | 조회할 응시자 ID |

### **4.7.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Array | 상태 이력 목록 | **statusHistory** |  |  |
| Long | (List) 이력 ID | **examineeStatusId** | 1 | examinee\_status.examinee\_status\_id |
| String | (List) 상태 코드 | **code** | TKR\_CON |  |
| String | (List) 변경 일시 | **changedAt** | 2026-04-20T10:05:00Z |  |

## **4.8 응시자 상세 대시보드**

### **4.8.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : "실시간 시험 리포트" 페이지의 헤더/4개 통계 박스/처리 현황/시나리오 분포 영역에 필요한 데이터를 한 번에 반환합니다. 감지 타임라인 본체는 별도 GET /detection-log?examineeId=... 호출 유지.

### **4.8.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/examinee/{examineeId}/dashboard

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examineeId** | 1 | 조회할 응시자 ID |

### **4.8.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Object | 응시자 정보 | **examinee** |  |  |
| Long | (examinee) 응시자 ID | **examineeId** | 1 |  |
| String | (examinee) 이름 | **name** | 이OO |  |
| String | (examinee) 현재 상태 | **currentStatus** | CONNECTED | REGISTERED / CONNECTED / COMPLETED / ABSENT |
| String | (examinee) 첫 접속 시각 | **connectedAt** | 2026-04-10T13:52:00Z | TKR\_CON 의 첫 이력 changedAt. 미접속 시 null |
| String | (examinee) 기기 연결 상태 | **deviceConnectionStatus** | null | device 도메인 미구현 — 현재 항상 null |
| Object | 시험 정보 | **exam** |  |  |
| Long | (exam) 시험 ID | **examId** | 10 |  |
| String | (exam) 제목 | **title** | SSAFY 알고리즘 테스트 |  |
| String | (exam) 예정 시작 | **scheduledStart** | 2026-04-10T14:00:00Z |  |
| String | (exam) 예정 종료 | **scheduledEnd** | 2026-04-10T16:00:00Z |  |
| String | (exam) 현재 상태 | **currentStatus** | IN\_PROGRESS |  |
| Object | 감지 통계 | **detectionStats** |  |  |
| Long | (detectionStats) 전체 | **total** | 5 |  |
| Object | (detectionStats) 타입별 | **byType** |  |  |
| Long | (byType) 부정 확정 | **cheating** | 2 |  |
| Long | (byType) 의심 행동 | **suspicious** | 3 |  |
| Object | (detectionStats) 판정별 | **byVerdict** |  |  |
| Long | (byVerdict) 미처리 | **pending** | 4 | verdict IS NULL |
| Long | (byVerdict) 부정 확정 | **confirmed** | 1 | verdict=TRUE |
| Long | (byVerdict) 오탐 처리 | **falsePositive** | 0 | verdict=FALSE |
| Array | (detectionStats) VLM 시나리오별 | **byVlmScenario** |  | count DESC, NULL 시나리오 제외 |
| String | (byVlmScenario List) 시나리오 코드 | **code** | PHN\_001 | DB raw 값 |
| Long | (byVlmScenario List) 카운트 | **count** | 2 |  |

# **5\. WEB 서버 API — 감지 로그 (Detection Log)**

## **5.1 감지 로그 목록 조회**

### **5.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 응시자 또는 시험의 AI 감지 로그 목록을 페이징 조회합니다.

### **5.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/detection-log

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 응시자 ID 필터 | **examineeId** | 1 | Query Parameter, Optional. examineeId / examId 중 최소 1개 필수 |
| Long | 시험 ID 필터 | **examId** | 1 | Query Parameter, Optional. 둘 다 비면 DETECTION-003 (400) |
| String | 감지 유형 필터 | **detectionType** | SUSPICIOUS | SUSPICIOUS / CHEATING, Optional |
| String | 판정 필터 | **verdict** | pending | pending / confirmed / falsePositive (case-insensitive), Optional. 진행 중 시험 페이지의 실시간 알림이 verdict=pending 폴링에 사용 |
| Integer | 페이지 번호 | **page** | 0 | 기본값 0 |
| Integer | 페이지 크기 | **size** | 20 | 기본값 20, 최대 100 |

### **5.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 전체 건수 | **totalElements** | 12 |  |
| Array | 감지 로그 목록 | **logs** |  | 최신순 정렬 |
| Long | (List) 로그 ID | **logId** | 1 | detection\_log.log\_id |
| Long | (List) 응시자 ID | **examineeId** | 1 |  |
| String | (List) 감지 시각 | **detectedAt** | 2026-04-20T10:15:00Z |  |
| String | (List) 감지 유형 | **detectionType** | SUSPICIOUS | SUSPICIOUS / CHEATING |
| String | (List) 시나리오 코드 | **vlmScenario** | PHN\_001 | detection\_log.vlm\_scenario |
| Double | (List) 신뢰도 | **confidence** | 0.9345 | 0.0 \~ 1.0 |
| String | (List) 이미지 URL | **imageUrl** | https://s3.../img.jpg | S3 비식별 이미지 |
| Boolean | (List) 최종 판정 | **verdict** | null | null=미판정, true=부정행위, false=정상 |

## **5.2 감지 로그 상세 조회**

### **5.2.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 감지 로그의 상세 정보(원본 추론 JSON, VLM 결과 포함)를 조회합니다.

### **5.2.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/detection-log/{logId}

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **logId** | 1 | 조회할 감지 로그 ID |

### **5.2.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 로그 ID | **logId** | 1 |  |
| Long | 응시자 ID | **examineeId** | 1 |  |
| String | 감지 시각 | **detectedAt** | 2026-04-20T10:15:00Z |  |
| String | 감지 유형 | **detectionType** | CHEATING | SUSPICIOUS / CHEATING |
| String | VLM 판단 결과 | **vlmResult** | 응시자가 스마트폰을 조작하고 있습니다. |  |
| String | VLM 시나리오 코드 | **vlmScenario** | PHN\_001 |  |
| Double | 신뢰도 | **confidence** | 0.9800 |  |
| String | 이미지 URL | **imageUrl** | https://s3.../img.jpg | S3 비식별 이미지 |
| Object | 원본 추론 JSON | **rawInference** | {...} | detection\_log.raw\_inference (JSONB) |
| Boolean | 최종 판정 | **verdict** | true | true=부정행위, false=정상, null=미판정 |
| String | 생성 일시 | **createdAt** | 2026-04-20T10:15:01Z |  |

## **5.3 감지 로그 최종 판정 (Verdict)**

### **5.3.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 감독관이 AI 감지 로그에 대해 최종 부정행위 여부를 판정합니다. verdict 값이 업데이트됩니다.

### **5.3.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/detection-log/{logId}/verdict

**Method : PATCH**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **logId** | 1 | 판정할 감지 로그 ID |
| Boolean | 최종 판정 여부 | **verdict** | true | true=부정행위 확정, false=오탐 처리 |

### **5.3.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 로그 ID | **logId** | 1 |  |
| Boolean | 최종 판정 | **verdict** | true | 업데이트된 판정 |
| String | 수정 일시 | **modifiedAt** | 2026-04-20T11:00:00Z |  |

## **5.4 감지 로그 상태 이력 조회**

### **5.4.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 감지 로그의 리뷰 상태 변경 이력을 조회합니다.

### **5.4.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/detection-log/{logId}/status/history

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **logId** | 1 | 조회할 감지 로그 ID |

### **5.4.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Array | 상태 이력 목록 | **statusHistory** |  | 최신순 |
| Long | (List) 이력 ID | **detectionStatusId** | 1 |  |
| String | (List) 상태 코드 | **code** | DET\_PND | DET\_PND / DET\_CFM / DET\_FPS |
| String | (List) 변경 일시 | **changedAt** | 2026-04-20T11:00:00Z | ISO 8601 |

# **6\. WEB 서버 API — 실시간 모니터링 (SSE)**

## **6.1 감독관 SSE 연결**

### **6.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 감독관이 시험 진행 중 실시간으로 응시자 접속/해제 및 AI 감지 이벤트를 수신합니다.

### **6.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}/sse

**Method : GET (SSE)**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 모니터링할 시험 ID |
| String | 헤더 (Header) | **Authorization** | Bearer eyJhbGci... | JWT 액세스 토큰 |

### **6.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 이벤트 유형 | **event** | EXAMINEE\_CONNECTED | EXAMINEE\_CONNECTED / EXAMINEE\_DISCONNECTED / DETECTION\_ALERT / EXAM\_STARTED / EXAM\_ENDED / HEARTBEAT |
| Object | 이벤트 데이터 | **data** | {} | 이벤트 유형에 따라 상이 |

# **7\. WEB 서버 API — 응시자별 리포트 발송 (Report)**

> **플로우**: 시험 종료 (EXM\_CMP) 시 시스템이 응시자별 PDF 를 생성해 각자의 이메일로 발송. PDF 안에는 본인 감지 로그 + verdict + 감독관 연락처 (이의 제기 시 회신용) 포함.
>
> **이의 제기는 본 서비스 밖** — 응시자가 안내된 이메일로 직접 회신해 진행. 시스템은 이의 제기 데이터를 저장하지 않음 (DB / API 없음).
>
> **발송 추적도 본 서비스 밖** — 발송 결과는 application log 에만 남김. 발송 실패 / 재발송이 필요하면 감독관이 동일 endpoint 를 다시 호출. DB 테이블 없음.

## **7.1 시험 리포트 일괄 발송**

### **7.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저 (또는 시험 종료 자동 트리거)

* 목적 : 시험에 등록된 응시자 N명 각각의 PDF 리포트를 생성하고 이메일로 일괄 발송합니다. 비동기 작업 — 즉시 응답하고 백그라운드에서 처리.

* 호출 시점 : 시험이 COMPLETED 상태일 때만 가능. 시험 상태 EXM\_CMP 전이 시 시스템이 자동 1회 호출. 감독관이 동일 endpoint 를 다시 호출하면 전체 응시자에게 재발송 (멱등성 책임은 호출자).

### **7.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/exam/{examId}/report

**Method : POST**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examId** | 1 | 대상 시험 ID |

### **7.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 시험 ID | **examId** | 1 |  |
| Integer | 발송 작업 예약 수 | **dispatchedCount** | 48 | 백그라운드 작업으로 큐잉된 응시자 수 |
| String | 작업 시작 일시 | **startedAt** | 2026-04-20T16:30:00Z | 즉시 응답. 실제 발송은 백그라운드 |

# **8\. 공통 API — 코드 조회 (Code)**

## **8.1 코드 그룹 목록 조회**

### **8.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저 / Android 앱 (ANVI 앱)

* 목적 : 사용 가능한 코드 그룹 전체 목록을 조회합니다.

### **8.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/code

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| – | 별도 요청 없음 | **–** | – |  |

### **8.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Array | 코드 그룹 목록 | **groups** |  |  |
| String | (List) 그룹 ID | **groupId** | EXM | CHAR(3) |
| String | (List) 그룹명 | **groupName** | 시험 상태 |  |
| Boolean | (List) 활성 여부 | **used** | true |  |

## **8.2 코드 상세 목록 조회**

### **8.2.1 개요**

* 연동 시스템 : 감독관 웹 브라우저 / Android 앱 (ANVI 앱)

* 목적 : 특정 그룹에 속한 상태 코드 목록을 조회합니다.

### **8.2.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/code/{groupId}

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| String | 경로 변수 (Path) | **groupId** | EXM | 예) EXM, TKR, DEV, DET |

### **8.2.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Array | 코드 목록 | **codes** |  |  |
| String | (List) 상태 코드 | **statusValueId** | EXM\_SCH | 접두어 포함 전역 고유 코드 |
| String | (List) 상태명 | **value** | SCHEDULED |  |
| Boolean | (List) 활성 여부 | **used** | true |  |

# **9\. WEB 서버 API — 응시자 기기 (Device)**

> App Server 가 INSERT (등록 / 하트비트 / 상태 전이), Web Server 는 read-only 조회만 담당. 응시자 상세 페이지 / dashboard 의 device 관련 stub 자리를 채우는 데 사용.

## **9.1 응시자 기기 정보 조회**

### **9.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 응시자의 현재 기기 정보 (모델 / OS / 앱 버전 / AI delegate / 마지막 하트비트) 를 조회합니다. 한 응시자가 여러 device 이력을 가진 경우 가장 최근 device 1건 반환.

### **9.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/examinee/{examineeId}/device

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examineeId** | 1 | 조회할 응시자 ID |

### **9.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 기기 ID | **deviceId** | 1 | examinee\_device.device\_id |
| String | 기기 모델 | **deviceModel** | Galaxy S24 |  |
| String | OS 버전 | **osVersion** | Android 14 |  |
| String | ANVI 앱 버전 | **appVersion** | 1.2.3 |  |
| String | AI 추론 자원 | **aiDelegate** | NPU | NPU / GPU / CPU |
| String | 현재 연결 상태 | **currentStatus** | CONNECTED | DEV\_CON → CONNECTED 등 |
| String | 마지막 하트비트 | **lastHeartbeat** | 2026-04-20T10:30:00Z | ISO 8601 |
| String | 등록 일시 | **createdAt** | 2026-04-20T09:55:00Z | ISO 8601 |

## **9.2 기기 상태 이력 조회**

### **9.2.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 기기의 연결 상태 변경 이력 (DEV\_CON / DEV\_PAU / DEV\_DIS / DEV\_CMP) 을 최신순으로 조회합니다.

### **9.2.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/device/{deviceId}/status/history

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **deviceId** | 1 | 조회할 기기 ID |

### **9.2.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Array | 상태 이력 목록 | **statusHistory** |  | 최신순 |
| Long | (List) 이력 ID | **deviceStatusId** | 1 |  |
| String | (List) 상태 코드 | **code** | DEV\_CON | DEV\_CON / DEV\_PAU / DEV\_DIS / DEV\_CMP |
| String | (List) 변경 일시 | **changedAt** | 2026-04-20T10:05:00Z | ISO 8601 |

# **10\. WEB 서버 API — 응시자 사전 점검 (Precheck)**

> App Server 가 사전 점검 결과를 INSERT, Web Server 는 read-only 조회만 담당. precheck\_result 는 device\_id 와 1:1 식별 관계.

## **10.1 응시자 사전 점검 결과 조회**

### **10.1.1 개요**

* 연동 시스템 : 감독관 웹 브라우저

* 목적 : 특정 응시자의 사전 점검 통과 여부를 조회합니다. 응시자의 현재 device 의 precheck\_result 1건 반환.

### **10.1.2 요청항목**

**Base URL :** https://{서버주소}/api/v1/web/examinee/{examineeId}/precheck

**Method : GET**

**요청 Parameter**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 경로 변수 (Path) | **examineeId** | 1 | 조회할 응시자 ID |

### **10.1.3 응답항목**

| Type | Description | Element Name | Value | 비고 |
| ----- | ----- | ----- | ----- | ----- |
| Long | 기기 ID | **deviceId** | 1 | precheck\_result.device\_id (PK + FK) |
| Boolean | 본인 확인 통과 | **identityVerified** | true | 신분증/얼굴 일치 |
| Boolean | 환경 촬영 통과 | **environmentVerified** | true | 주변 환경 검증 |
| Boolean | 카메라 위치 확인 | **cameraPositionVerified** | true |  |
| Boolean | 배터리 최적화 해제 | **batteryOptimizationOff** | true |  |
| Boolean | 전체 통과 여부 | **allPassed** | true | 4개 항목 모두 통과 시 true |
| String | 점검 완료 일시 | **completedAt** | 2026-04-20T09:50:00Z | ISO 8601 |
