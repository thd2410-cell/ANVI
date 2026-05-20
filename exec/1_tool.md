# ANVI 포팅 매뉴얼

> **온디바이스 AI 기반 시험 감독 솔루션**
> SSAFY 14기 S301 BADO · Edint 社 기업연계 프로젝트
> 작성일: 2026-05-20

---

## 1. 사용 도구

### 1.1 협업 도구
| 도구 | 용도 |
|---|---|
| GitLab | 소스 코드 형상관리 + CI/CD |
| JIRA | 이슈/태스크 관리 + 스마트 커밋 연동 |
| Notion | 문서/회의록/일정 공유 |
| Mattermost | 팀 커뮤니케이션 |
| Figma | UI/UX 디자인 |
| Discord | 음성 회의 |

### 1.2 개발 도구
| 도구 | 버전 | 용도 |
|---|---|---|
| IntelliJ IDEA | 2024.3 | Spring Boot, Java |
| Android Studio | Koala / 2024.1+ | Android (Kotlin) |
| VSCode | 1.95+ | React, 일반 편집 |
| Postman | latest | API 테스트 |
| DBeaver | 24.x | PostgreSQL 클라이언트 |
| Docker Desktop | 4.30+ | 로컬 컨테이너 실행 |
| Git Bash | latest | Windows 환경 셸 |

---

## 2. 개발 환경

### 2.1 공통 요구사항
| 항목 | 버전 |
|---|---|
| **OS** | Ubuntu 22.04 LTS (운영) / Windows 11 또는 macOS (개발) |
| **JDK** | OpenJDK 17 (Eclipse Temurin 권장) |
| **Node.js** | 24.x |
| **Gradle** | 8.14.4 (wrapper 포함, 별도 설치 불필요) |
| **Docker** | 27.5+ |
| **Docker Compose** | v2 (Docker Desktop 내장) |
| **PostgreSQL** | 18-alpine (Docker) |
| **Redis** | 7-alpine (Docker) |

### 2.2 Backend (Spring Boot)
- **Language**: Java 17
- **Framework**: Spring Boot 3.5.13
- **Build**: Gradle 8.14.4
- **JPA**: Hibernate 6.6.45
- **주요 라이브러리**: Spring Security 6.5.9, Spring Data JPA, Spring Data Redis, JJWT 0.12.5, SpringDoc OpenAPI 2.8.16, AWS SDK v2 (S3), OpenPDF 1.3.39, ZXing 3.5.3, Micrometer Prometheus

### 2.3 Frontend (Web)
- **Framework**: React 18 + TypeScript
- **Build**: Vite
- **Package manager**: npm (`package-lock.json` 사용)

### 2.4 Android
- **Language**: Kotlin
- **UI**: Jetpack Compose
- **카메라**: CameraX
- **AI 추론**: LiteRT (TFLite)
- **로컬 DB**: Room
- **Concurrency**: Kotlin Coroutines

### 2.5 AI 모델
- **객체 탐지**: Ultralytics YOLO (TFLite 변환)
- **VLM**: Gemma 4 Edge (`.litertlm` 포맷, Git LFS 관리)
- **추론 위치**: Android 디바이스 (온디바이스)
- **추론 위임**: NPU / GPU / CPU 자동 선택