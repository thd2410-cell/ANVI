<!-- ============================================ -->
<!--        ANVI README           -->
<!-- ============================================ -->

<p align="center">
  <img src="public/images/Anvi_thumbnail.png" alt="ANVI Banner" width="100%" />
</p>

<h1 align="center">ANVI</h1>

<p align="center">
  <b>온디바이스 AI 기반 시험 부정행위 감독 솔루션</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" />
  <img src="https://img.shields.io/badge/LiteRT-FF6F00?style=flat-square&logo=tensorflow&logoColor=white" />
  <img src="https://img.shields.io/badge/Gemma-4285F4?style=flat-square&logo=google&logoColor=white" />
  <img src="https://img.shields.io/badge/YOLO-00FFFF?style=flat-square&logo=yolo&logoColor=black" />
  <img src="https://img.shields.io/badge/Spring%20Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white" />
  <img src="https://img.shields.io/badge/React-61DAFB?style=flat-square&logo=react&logoColor=black" />
  <img src="https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white" />
  <img src="https://img.shields.io/badge/Redis-DC382D?style=flat-square&logo=redis&logoColor=white" />
  <img src="https://img.shields.io/badge/AWS-232F3E?style=flat-square&logo=amazonaws&logoColor=white" />
  <img src="https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white" />
  <img src="https://img.shields.io/badge/GitLab%20CI-FC6D26?style=flat-square&logo=gitlab&logoColor=white" />
</p>

- **개발 기간** : 2026-04-09 ~ 2026-05-21 (약 6주)
- **플랫폼** : Android 앱 (응시자) + Web 대시보드 (감독관)
- **개발 인원** : 6명
- **기관** : 삼성 청년 SW 아카데미 14기 & Edint

---

## 🔎 목차

<div align="center">

### <a href="#intro">📌 프로젝트 소개</a>

### <a href="#background">💡 기획 의도 / 배경</a>

### <a href="#developers">🌟 팀원 구성</a>

### <a href="#features">✨ 주요 기능</a>

### <a href="#techStack">🛠️ 기술 스택</a>

### <a href="#architecture">🏗️ 시스템 아키텍처</a>

### <a href="#quickstart">🚀 빠른 시작</a>

### <a href="#directories">📂 디렉터리 구조</a>

### <a href="#troubleshooting">🔧 트러블 슈팅</a>

### <a href="#deliverables">📦 프로젝트 산출물</a>

</div>
<br>

## 📌 프로젝트 소개

<a name="intro"></a>

<p align="center">
  <img src="public/images/ANVI_logo.png" alt="ANVI 서비스 소개" width="80%" />
</p>

**ANVI**는 비대면 시험 응시자를 위한 **온디바이스 AI 시험 감독 서비스**입니다.

응시자의 Android 스마트폰을 보조 카메라로 활용하여, **YOLO 객체 탐지**와 **Gemma 4 VLM(Vision-Language Model)**로 부정행위를 실시간 감지합니다. 모든 AI 추론은 응시자의 기기 안에서 완결되며, 서버에는 비식별 처리된 의심 스냅샷과 메타데이터만 전송됩니다.

> 💡 **온디바이스 AI 추론 + 프라이버시 보호 + 실시간 감독 대시보드**를 하나로 합친 차세대 시험 감독 솔루션

---

## 💡 기획 의도 / 배경

<a name="background"></a>

### 기존 서버 중심 감독 솔루션의 한계

비대면 시험이 확산되며 AI 기반 시험 감독 수요가 급증했지만, 기존 서버 중심 솔루션은 다음의 구조적 문제를 안고 있습니다.

- **개인정보 침해 우려** — 응시자의 얼굴·신분증·환경 영상을 서버로 전송 및 저장
- **네트워크 의존성** — 서버가 모든 추론을 수행하므로 네트워크 불안정 시 감독 품질 저하
- **서버 비용 급증** — 다수 응시자의 영상 데이터를 동시 처리하는 GPU 인프라 비용
- **실시간성 한계** — 서버 왕복 지연으로 인한 감지 속도 저하

### ANVI의 해결 방향 — 엣지에서의 AI 추론

ANVI는 AI 추론을 **응시자의 Android 디바이스에서 직접 수행**하는 온디바이스 방식을 채택합니다.

- **YOLO 경량 모델**이 1차 객체 탐지(스마트폰·이어폰·시선 등)를 수행하고,
- 의심 조건이 누적되면 **Gemma 4 VLM**이 정밀 판별(부정행위 여부 + 신뢰도)을 수행하며,
- 비식별화된 스냅샷과 판단 메타데이터(JSON)만 서버로 전송됩니다.

→ **개인정보 보호**, **실시간성**, **서버 비용 절감**을 동시에 달성합니다.

---

## 🌟 팀원 구성

<a name="developers"></a>

<div align="center">

<table>
    <tr>
        <td width="33%" align="center">
            <img src="public/images/team/member1.png" width="140px" /> <br>
            <b>박형주</b> <br>팀장 (AI & Android) <br>
        </td>
        <td width="33%" align="center">
            <img src="public/images/team/member2.png" width="140px" /> <br>
            <b>김민상</b> <br>팀원 (AI & Android & Infra) <br>
        </td>
        <td width="33%" align="center">
            <img src="public/images/team/member3.png" width="140px" /> <br>
            <b>박재서</b> <br>팀원 (Frontend & Android) <br>
        </td>
    </tr>
    <tr>
        <td>
            <sub>
                · 데이터셋 수집·전처리 <br>
                · 온디바이스 AI 파이프라인 설계 <br>
                · YOLO 모델 파인튜닝 <br>
                · YOLO + Gemma VLM 통합 <br>
                · 감지 상태 머신 구현 <br>
                · Gemma VLM 동적 프롬프트 최적화 <br>
                · 모자이크 비식별 처리 기술 적용
            </sub>
        </td>
        <td>
            <sub>
                · 데이터셋 수집·전처리 <br>
                · ML Kit OCR & ArcFace 기반 온디바이스 본인인증(신원확인) 구현 <br>
                · CameraX 연동 환경 사전 점검 및 YOLO 모델 객체 감지 상태 머신 설계 <br>
                · FaceAligner 알고리즘 기반 얼굴 정렬 및 임베딩 추출 <br>
                · 5프레임 연속 시퀀스 설계 <br>
                · Firebase 기반 APK CI/CD 파이프라인 구축 <br>
                · APP EC2/Docker 인프라 운영
            </sub>
        </td>
        <td>
            <sub>
                · Android 앱 UI/UX 구현 <br>
                · React 웹 사용자 정보 UI 구현 <br>
                · 앱 사전 점검/시험 관련 API 연동  <br>
                · SSE·Heartbeat 기반 실시간 상태 연동 <br>
                · 웹/앱 와이어프레임 제작 <br>
            </sub>
        </td>
    </tr>
    <tr>
        <td width="33%" align="center">
            <img src="public/images/team/member4.png" width="140px" /> <br>
            <b>송이룸</b> <br>팀원 (Frontend & Android) <br>
        </td>
        <td width="33%" align="center">
            <img src="public/images/team/member5.png" width="140px" /> <br>
            <b>정혜원</b> <br>팀원 (Backend & Infra) <br>
        </td>
        <td width="33%" align="center">
            <img src="public/images/team/member6.png" width="140px" /> <br>
            <b>함지수</b> <br>팀원 (Backend) <br>
        </td>
    </tr>
    <tr>
        <td>
            <sub>
                · React 컴포넌트 설계 <br>
                · 사전 점검 플로우 UI <br>
                · 대시보드 및 시험 현황 관리 화면 구현 <br>
                · 시험/응시자/감지 로그 API 연동 <br>
                · 실시간 감독 알림 상태 UI <br>
            </sub>
        </td>
        <td>
            <sub>
                · App Server API <br>
                · Redis Pub/Sub 이벤트 브로커 <br>
                · SSE 실시간 채널 구축 <br>
                · Grafana 모니터링 운영 <br>
                · Redis Sentinel 구조 구축 <br>
                · EC2 / S3 / docker 인프라 구축 및 운영
            </sub>
        </td>
        <td>
            <sub>
                · Backend Leader <br>
                · Web Server API <br>
                · DB 설계 및 ERD 작성 <br>
                · 백엔드 컨벤션 정리 <br>
                · Notion 관리 <br>
            </sub>
        </td>
    </tr>
</table>

</div>
<br>

---

## ✨ 주요 기능

<a name="features"></a>

### 💡 핵심 기능 한눈에 보기

<div align="center">

| 📱 Android (응시자용 앱) | 🖥️ Web (감독관용 대시보드) |
| :---: | :---: |
| <img src="public/images/app/부정행위1_휴대폰.gif" width="280" alt="APP 시연 화면" /> | <img src="public/images/web/실시간알림.gif" width="500" alt="WEB 시연 화면" /> |
| **Edge AI 기반 실시간 부정행위 감지**<br><sub>(YOLO + Gemma VLM 온디바이스 추론)</sub> | **실시간 다중 모니터링 및 자동 리포트**<br><sub>(SSE 실시간 이벤트 푸시 & 판단 리뷰)</sub> |

</div>

<br>

### 🤖 온디바이스 AI 부정행위 감지

YOLO + Gemma VLM 두 단계 추론으로 부정행위를 정밀하게 판별합니다.

- **YOLO 객체 탐지** — 매 프레임 스마트폰·이어폰·응시자 부재·다중 인원을 1차 탐지
- **상태 머신 누적 판정** — 3초 연속 감지 시 트리거 → 의심 조건 활성화
- **Gemma 4 VLM 정밀 판별** — 이미지 + 상황 메타데이터를 멀티모달 입력으로 받아 자연어 추론
- **NPU → GPU → CPU 자동 위임** — 기기 성능에 따라 최적 추론 경로 선택
- **클래스별 중복 전송 차단** — 응시자×감지 유형 단위로 1회만 서버 전송 (S3 비용 보호)

<div align="center">
  <img src="public/images/app/부정행위1_휴대폰.gif" width="280" />
  <img src="public/images/app/부정행위2_이어폰.gif" width="280" />
</div>

### 🔒 프라이버시 보호 사전 점검

시험 시작 전 본인 확인 + 환경 점검을 **온디바이스에서 완결**합니다.

- **기기 상태 점검** — 카메라/마이크/저장공간/배터리/네트워크 확인
- **본인 확인** — ML Kit OCR + ArcFace 얼굴 매칭, 신분증 이미지 서버 비전송
- **환경 촬영** — 360° 회전으로 주변 환경 검증, 영상 서버 비전송
- **카메라 위치 점검** — 응시 자세 가이드 + 시선 위치 검증
- 서버에는 **항목별 통과 여부(Boolean)만** 저장

<div align="center">

<table align="center">
  <tr>
    <td align="center" width="50%"><b>시험 입장</b></td>
    <td align="center" width="50%"><b>1. 기기 점검</b></td>
  </tr>
  <tr>
    <td><img src="public/images/app/시험입장.gif" width="100%" /></td>
    <td><img src="public/images/app/사전점검1_기기상태점검.gif" width="100%" /></td>
  </tr>
  <tr>
    <td align="center"><b>2. 본인 확인</b></td>
    <td align="center"><b>3. 환경 촬영</b></td>
  </tr>
  <tr>
    <td><img src="public/images/app/사전점검2_본인확인.gif" width="100%" /></td>
    <td><img src="public/images/app/사전점검3_주변환경촬영.gif" width="100%" /></td>
  </tr>
  <tr>
    <td align="center"><b>4. 카메라 세팅</b></td>
    <td align="center"><b>시험 시작</b></td>
  </tr>
  <tr>
    <td><img src="public/images/app/사전점검4_카메라세팅.gif" width="100%" /></td>
    <td><img src="public/images/app/시험입장대기.gif" width="100%" /></td>
  </tr>
</table>

</div>

### 📊 실시간 감독 대시보드

감독관 웹에서 다수의 응시자 상태를 실시간으로 모니터링합니다.

- **SSE 기반 실시간 이벤트 푸시** — Redis Pub/Sub → Web Server → 브라우저
- **30초 하트비트** 응시자 연결 상태 추적, 60초 초과 시 자동 `DISCONNECTED` 판정
- **위험도별 색상 코드** — `HIGH` / `MEDIUM` / `LOW` 시각화
- **감지 이미지 즉시 리뷰** — 비식별 처리된 S3 URL 스트리밍

<div align="center">
  <img src="public/images/web/응시자_접속.gif" width="400" />
  <img src="public/images/web/응시자상세.gif" width="400" />
</div>

### 🗂️ 시험 운영 및 리포트

- **QR/URL + 6자리 PIN** 응시자 입장 (회원가입 불필요)
- 감독관이 응시자 등록 시 **이메일 자동 발송** (시험 안내 + QR/URL + PIN)
- 시험 종료 후 **PDF 리포트 자동 생성** (S3 Pre-signed URL 다운로드)
- AI 감지 결과에 대한 감독관 수동 판정(`CONFIRMED` / `FALSE_POSITIVE`)

<div align="center">
  <img src="public/images/web/시험_생성.gif" width="400" />
  <img src="public/images/web/부정행위_리포트.jpg" width="400" />
</div>

---

## 🛠️ 기술 스택

<a name="techStack"></a>

### 📱 Android (응시자 앱)

<div align="center">

| 영역 | 기술 |
|------|------|
| Language | Kotlin 2.3.20 |
| UI | Jetpack Compose (BOM 2026.02.01), Material3 |
| Camera | CameraX 1.4.0 |
| AI Runtime | LiteRT 1.0.1 (TFLite) · LiteRT-LM 0.11.0 (Gemma VLM) |
| Vision/ML | MediaPipe Tasks Vision 0.10.14 · ML Kit Korean OCR 16.0.1 |
| 모델 | YOLO26n FP16 · Gemma 4 E2B · ArcFace ResNet-50 |
| Local DB | Room |
| Network | Retrofit 2.11.0 · OkHttp 4.12.0 |
| Background | WorkManager 2.10.0 |
| Telemetry | Firebase Crashlytics |
| Build | AGP 9.1.1 |

</div>

### 🖥️ Frontend (감독관 Web)

<div align="center">

| 영역 | 기술 |
|------|------|
| Framework | React 18 + TypeScript |
| Build | Vite |
| Styling | Tailwind CSS |
| Real-time | Server-Sent Events (SSE) |

</div>

### ⚙️ Backend

<div align="center">

| 영역 | 기술 |
|------|------|
| Framework | Spring Boot 3.5.13 (Java 17) |
| ORM | Spring Data JPA · Hibernate 6.6.45 |
| Security | Spring Security 6.5.9 · JJWT 0.12.5 |
| Database | PostgreSQL 18 |
| Cache / Broker | Redis 7 (Sentinel HA, Pub/Sub) |
| Storage | AWS S3 (SDK v2, Pre-signed URL) |
| Document | OpenPDF 1.3.39 · ZXing 3.5.3 (QR) |
| API Docs | SpringDoc OpenAPI 2.8.16 (Swagger) |

</div>

### 🛠 DevOps & Infra

<div align="center">

| 영역 | 기술 |
|------|------|
| Cloud | AWS EC2 (Ubuntu 22.04 LTS) |
| Reverse Proxy | Nginx + Let's Encrypt (HTTPS) |
| Container | Docker 27.5+ · Docker Compose v2 |
| CI/CD | GitLab CI · GitLab Runner (Docker Executor) |
| APK 배포 | Firebase App Distribution |
| 모니터링 | Prometheus + Grafana · Micrometer |
| 모델 호스팅 | Hugging Face Hub (Gemma VLM LFS) |

</div>

### 🤝 Collaboration

<div align="center">

| 도구 | 용도 |
|------|------|
| GitLab | 소스 코드 형상관리 + CI/CD |
| JIRA | 이슈/태스크 관리 + 스마트 커밋 연동 |
| Notion | 문서/회의록/일정 공유 |
| Mattermost | 팀 커뮤니케이션 |
| Figma | UI/UX 디자인 |
| Discord | 음성 회의 |

</div>
<br>

---

## 🏗️ 시스템 아키텍처

<a name="architecture"></a>

### 🖧 System Architecture

<details align="left">
  <summary><strong>📱 Android 앱 아키텍처 보기</strong></summary>
  <div align="center">
    <br>
    <img src="public/images/architecture/ANVI_APP_SA.drawio.png" alt="Android 앱 아키텍처" width="100%" />
  </div>
</details>

<details align="left">
  <summary><strong>☁️ AWS EC2 백엔드 아키텍처 보기</strong></summary>
  <div align="center">
    <br>
    <img src="public/images/architecture/ANVI_EC2_SA.png" alt="AWS EC2 백엔드 아키텍처" width="100%" />
  </div>
</details>

### 핵심 설계 포인트

| 설계 요소 | 구현 방식 | 효과 |
|-----------|----------|------|
| **온디바이스 추론** | YOLO + Gemma VLM 모두 Android 디바이스에서 LiteRT로 실행 | 서버 GPU 인프라 비용 0, 네트워크 지연 제거 |
| **2단계 AI 파이프라인** | YOLO(경량) 1차 탐지 → 상태머신 누적 → VLM(정밀) 판별 | VLM 호출 빈도 최소화, 배터리·발열 절감 |
| **Edge 비식별화** | `ImageDeidentifier`가 얼굴 영역 블러 후에만 네트워크 계층 통과 | 개인 식별 정보 서버 비전송 (Privacy by Design) |
| **2-서버 분리** | App Server(:8081) + Web Server(:8082) 역할 분리, 단일 DB 공유 | 장애 격리, 독립적 스케일아웃 |
| **Redis Pub/Sub** | App Server PUBLISH → Web Server SUBSCRIBE → SSE Push | 서버 간 느슨한 결합 + 실시간성 |
| **로그 배치 적재** | Redis LPUSH 버퍼링 → 스케줄러가 Bulk INSERT | DB 커넥션/트랜잭션 오버헤드 대폭 감소 |
| **클래스별 dedup** | `ProctoringPipeline` 진입부에서 (응시자 × 감지 유형) 1회 차단 | VLM 컴퓨팅 + S3 비용 + 배터리 동시 보호 |
| **VLM 백엔드 폴백** | GPU 비전 → CPU 비전 자동 폴백 (Adreno 드라이버 호환성 대응) | S22 Ultra 등 일부 기기 초기화 실패 방지 |
| **모델 호스팅** | Hugging Face Hub LFS CDN | Google Drive 쿼터 이슈 회피 + 안정적 다운로드 |
| **오프라인 복원력** | Room DB 영속 큐 + WorkManager 재전송 | 네트워크 단절 시에도 감지 로그 유실 0 |

> 자세한 아키텍처 불변성·모듈 경계는 [ARCHITECTURE.md](ARCHITECTURE.md)를 참고하세요.

### 🚀 CI/CD Pipeline

<details align="left">
  <summary><strong>자세히</strong></summary>
  <div align="center">

<!-- TODO: CI/CD 파이프라인 다이어그램 이미지 삽입 -->

```
Developer ──push──→ GitLab (develop)
                       │
                       ├─ Backend Job → Docker Build → EC2 Deploy
                       │     (BE/app, BE/web)
                       │
                       ├─ Frontend Job → Vite Build → Nginx 정적 배포
                       │
                       └─ Android Job → Gradle Build → Firebase App Distribution
```

  </div>
</details>

---

## 🚀 빠른 시작

<a name="quickstart"></a>

### 사전 요구사항

- JDK 17 (Eclipse Temurin 권장)
- Node.js 24.x
- Docker 27.5+ / Docker Compose v2
- Android Studio Koala (2024.1+)
- Git LFS (Gemma 모델 등 대용량 자산)

### 1단계: 저장소 클론

```bash
git clone https://lab.ssafy.com/s14-final/S14P31S301.git
cd S14P31S301
git lfs install && git lfs pull
```

### 2단계: 인프라 기동 (PostgreSQL + Redis)

```bash
cp INFRA/.env.example INFRA/.env
# .env 파일을 본인 환경에 맞게 편집

docker compose -f INFRA/docker-compose.local.yml up -d
```

### 3단계: Backend 실행

```bash
cd BE/app
./gradlew bootRun --args='--spring.profiles.active=local'

# 새 터미널에서
cd BE/web
./gradlew bootRun --args='--spring.profiles.active=local'
```

### 4단계: Frontend 실행

```bash
cd FE
npm ci
npm run dev   # http://localhost:5173
```

### 5단계: Android 빌드

1. Android Studio에서 `ANDROID/` 폴더 열기
2. `local.properties`에 API 엔드포인트 설정
3. `app/google-services.json` 배치 (Firebase 콘솔에서 다운로드)
4. Sync Project → Run

> 자세한 운영/포팅 절차는 [exec/](exec/) 디렉터리를 참고하세요.

### 🔧 주요 환경 변수 (.env)

| 변수명 | 설명 |
|--------|------|
| `POSTGRES_PASSWORD` | PostgreSQL 비밀번호 |
| `JWT_SECRET` | JWT 서명용 시크릿 (32바이트 이상) |
| `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | AWS S3 자격 증명 |
| `AWS_S3_BUCKET` | 비식별 감지 이미지 저장 버킷 |
| `REDIS_PASSWORD` | Redis 비밀번호 |
| `SMTP_USERNAME` / `SMTP_PASSWORD` | 응시자 안내 메일 발송 SMTP |
| `FIREBASE_CREDENTIALS` | Firebase Crashlytics 자격 증명 |

---

## 📂 디렉터리 구조

<a name="directories"></a>

<details align="left">
  <summary><strong>📦 전체 구조</strong></summary>

```
S14P31S301/
├── ANDROID/              # 응시자 Android 앱 (Kotlin + Compose)
│   └── app/src/main/java/com/ssafy/anvi/
│       ├── core/ai/      # ModelDownloader, VlmInferenceEngine, ModelPreloader
│       ├── feature/
│       │   ├── monitoring/    # ProctoringPipeline, ObjectDetector, HttpEvidenceSink
│       │   ├── camerasetting/ # 사전 점검 플로우
│       │   └── surroundings/  # 360° 환경 촬영 (RotationTracker)
│       └── app/          # MainActivity, 네비게이션
├── BE/
│   ├── app/              # App Server :8090 (응시자 앱 전용)
│   └── web/              # Web Server :9090 (감독관 웹 전용)
├── FE/                   # React + TypeScript + Vite (감독관 대시보드)
├── AI/
│   ├── train.py          # YOLO 파인튜닝 스크립트
│   ├── weights/          # 학습된 가중치 (.pt)
│   ├── scripts/          # TFLite 변환·양자화 스크립트
│   └── gemma-4-E2B-it-litert-lm/  # Gemma VLM 모델 (LFS)
├── INFRA/
│   ├── docker-compose.yml      # 운영 스택
│   ├── nginx/                  # Reverse Proxy 설정
│   ├── redis/                  # Sentinel HA 설정
│   ├── grafana/                # 대시보드 정의
│   └── prometheus.yml
├── docs/                 # 기획·설계 문서 (proposal, API 명세, DB 스키마 등)
└── exec/                 # 포팅 매뉴얼 (도구, 인프라, 환경, 기타)
```

</details>
<br>

---

## 🔧 트러블 슈팅

<a name="troubleshooting"></a>

<details>
  <summary><strong>1. Google Drive 호스팅 모델 다운로드 실패 (HTML 응답)</strong></summary>

  - **문제** : Drive `confirm token` 쿼터 초과로 2KB짜리 HTML 페이지가 모델로 다운로드됨
  - **원인** : Drive Public 링크는 대용량 파일 + 다수 다운로드 시 일시적으로 HTML 경고 페이지로 응답
  - **해결** :
    - 모델 호스팅을 **Hugging Face Hub LFS CDN**으로 이전 (`litert-community/gemma-4-E2B-it-litert-lm`)
    - 다운로드 직후 Content-Type 검증 + 최소 사이즈(2GB) 검증 추가, 실패 시 즉시 파일 삭제
</details>

<details>
  <summary><strong>2. Galaxy S22 Ultra에서 VLM 초기화 실패</strong></summary>

  - **문제** : 일부 기기에서 Gemma VLM 엔진 초기화가 GPU 비전 백엔드에서 실패하며 부정행위 감지 파이프라인이 동작하지 않음
  - **원인** : Adreno GPU 드라이버 또는 OneUI 메모리 관리 정책과 LiteRT-LM GPU 백엔드의 호환성 이슈로 추정
  - **해결** : VLM 초기화 시 **GPU 비전 → CPU 비전 자동 폴백** 루프 추가 + Crashlytics에 백엔드 라벨 breadcrumb 기록
</details>

<details>
  <summary><strong>3. YOLO 추론 좌표와 UI bbox 좌표 불일치</strong></summary>

  - **문제** : 가로 모드 UI에서 bbox가 회전된 상태로 표시되며 실제 감지는 세로 프레임 기준으로 수행됨
  - **원인** : CameraX 프레임 회전 처리와 모델 입력 회전 처리가 일관되지 않음
  - **해결** : `ObjectDetector`와 `CameraPreview` 양쪽에서 프레임을 **항상 랜드스케이프로 정규화**하도록 강제
</details>

<details>
  <summary><strong>4. VLM Chat Template 중복 래핑</strong></summary>

  - **문제** : VLM이 프롬프트를 제대로 해석하지 못함
  - **원인** : LiteRT-LM Conversation API가 `<start_of_turn>` 마커를 자동 적용하는데, 코드에서도 수동 래핑하여 중복 발생
  - **해결** : `AnviQueryGenerator`에서 수동 마커를 제거하고 SDK 자동 템플릿에 위임, 프롬프트도 마크다운 섹션 구조로 재작성
</details>

<details>
  <summary><strong>5. 감지 로그 dedup 불일치 (sentCount=7, 서버 수신=2)</strong></summary>

  - **문제** : 앱 측 전송 카운터와 서버 수신 카운터가 어긋남
  - **원인** : `HttpEvidenceSink`에서 dedup이 silent return으로 처리되어 파이프라인은 성공으로 카운트
  - **해결** : dedup 책임을 `ProctoringPipeline` 진입부로 이동 — 이미 보고된 (응시자 × 감지 유형)은 VLM/블러/네트워크 호출 자체를 스킵, 별도 `skippedAlreadyReported` 카운터로 가시성 확보
</details>

<details>
  <summary><strong>6. 360° 환경 촬영의 과민한 회전 감지</strong></summary>

  - **문제** : 사전 점검 환경 촬영 단계에서 미세한 손떨림에도 진행이 멈추거나, 방향 잠금이 너무 일찍 결정됨
  - **원인** : 샘플 단위 임계치(5°)를 사용 → 작은 떨림에도 방향이 결정됨
  - **해결** : **누적 net yaw 3°** 방식으로 변경, 작은 떨림은 상쇄되고 명확한 회전 의도에서만 방향 잠금
</details>

<details>
  <summary><strong>7. 신분증 인식 모델(OCR vs VLM) 비교 및 지연 시간·OOM 이슈 해결</strong></summary>

  - **문제** : 신분증 인식 시 VLM을 혼합 적용할 경우 추론에 평균 13.2초가 소요되며, 오히려 인식 정확도 하락(이름 85%, 생년월일 65%)과 잦은 기기 발열 및 메모리 부족(OOM)이 발생함
  - **원인** : VLM의 거대한 연산량이 모바일 기기에서 병목을 일으키며, 자연어 처리 특성상 신분증 내 유사 숫자 패턴(발급일자와 생년월일 등)을 잦게 혼동함
  - **해결** : 성능 테스트 결과를 바탕으로 **고도화된 정규식 파싱을 결합한 ML Kit OCR 단독 방식**을 최종 채택하여, 처리 속도를 **평균 0.2초**로 단축하고 정확도를 **100%**로 끌어올리며 지연 시간 제로화 및 OOM 문제 원천 차단
</details>

<details>
  <summary><strong>8. 인쇄물(신분증)과 실물 카메라 간의 얼굴 인식 도메인 갭(Domain Gap) 극복</strong></summary>

  - **문제** : ArcFace 모델로 신분증 사진과 실물 얼굴을 대조할 때, 코사인 유사도(Cosine Similarity)가 표준 임계값(0.6)보다 현저히 낮게(평균 0.36) 측정되어 본인 인증 실패 빈발
  - **원인** : 신분증 사진은 인쇄물을 다시 촬영한 화질 열화가 있으며 얼굴 비율이 작아, 라이브 카메라 실물 환경과의 피처(Feature) 도메인 갭이 존재함
  - **해결** : 자체 실측 데이터를 바탕으로 보수적 보안 마진을 적용해 임계값을 재설정(중앙값 0.32, 최소 0.25)하고, 5프레임 연속 촬영의 통계적 다중 검증(중앙값, 최소값, 편차) 로직을 추가하여 보안성과 통과율을 동시에 달성
</details>

<details>
  <summary><strong>9. 편향된 조명 환경 데이터셋으로 인한 객체 감지 과적합(Overfitting) 해결</strong></summary>

  - **문제** : YOLO 모델이 부정행위 요소(스마트폰, 이어폰 등)를 감지할 때, 특정 조명(형광등, 주간)에서는 잘 작동하나 역광이나 어두운 실내에서는 인식률이 급감함
  - **원인** : 초기 수집된 학습 데이터셋이 제한된 환경에 치중되어, 응시자들의 다양한 방 구조와 조명 상태에 대한 피처(Feature) 일반화 성능이 부족함
  - **해결** : 명암 대비 변환, 가우시안 노이즈(Gaussian Noise), Random Erasing 등 **데이터 증강(Data Augmentation)** 파이프라인을 전처리 과정에 도입하여 모델의 범용적 탐지 성능을 획기적으로 개선
</details>

---

## 📦 프로젝트 산출물

<a name="deliverables"></a>

<h3><a href="https://youtu.be/IGBDjpGgzEo" target="_blank">📹 Video Portfolio</a></h3>
<div align="center">
  <a href="https://youtu.be/IGBDjpGgzEo" target="_blank">
    <img src="https://img.youtube.com/vi/IGBDjpGgzEo/hqdefault.jpg" alt="영상" width="80%" />
  </a>
</div>
<br>

<h3><a href="https://wakeful-gladiolus-97e.notion.site/c21fecb03348825ea988812d1ea7f2f0?source=copy_link" target="_blank">📝 스프린트 회고 </a></h3>
<div align="center">
  </a>
</div>

<h3>📅 Jira 타임라인</h3>
<details align="left">
  <summary><strong>자세히</strong></summary>
  <div align="center">
  <img src="public/images/JIRA_TIMELINE.png" alt="Jira 타임라인" width="100%" />
  </div>
</details>

<h3>🗄️ ERD</h3>
<details align="left">
  <summary><strong>자세히</strong></summary>
  <div align="center">
  <img src="public/images/ERD.png" alt="ERD" width="100%" />
  </div>
</details>

<h3>🖼️ 화면 설계서 (Figma)</h3>
<details align="left">
  <summary><strong>자세히</strong></summary>
  <div align="center">
  <img src="public/images/app_figma.png" alt="앱 화면 설계서" width="100%" />
  <img src="public/images/web_figma.png" alt="웹 화면 설계서" width="100%" />
  </div>
</details>

<h3>✅ API 연동 규격서</h3>
<details align="left">
  <summary><strong>자세히</strong></summary>
  <div align="center">
  <a href="https://docs.google.com/document/d/1v3wfZoCy8S0JAst9I91bD5HzpNeFN2xB/edit?usp=sharing&ouid=110954088495019042365&rtpof=true&sd=true" target="_blank">
    <img src="public/images/api_spec.png" alt="API 연동 규격서" width="100%" />
  </a>
  <br><br>
  <sub>▲ 클릭하면 Google Docs에서 전체 문서를 볼 수 있습니다</sub>
  </div>
</details>

<h3>📝 요구사항 명세서</h3>
<details align="left">
  <summary><strong>자세히</strong></summary>
  <div align="center">

  <a href="https://docs.google.com/document/d/1eDfUNbYEltd_nuE66w8C3KNoldye75jw/edit?usp=sharing&ouid=110954088495019042365&rtpof=true&sd=true" target="_blank">
    <img src="public/images/requirements_spec_preview.png" alt="요구사항 명세서" width="80%" />
  </a>

  <br><br>
  <sub>▲ 클릭하면 Google Docs에서 전체 문서를 볼 수 있습니다</sub>

  </div>
</details>

---

## 📄 라이선스

이 프로젝트는 SSAFY(삼성 청년 SW 아카데미) 교육 과정의 일환으로 Edint 社와의 기업연계로 제작되었습니다.

---

<p align="center">
  Made with ❤️ by <b>Team ANVI (S301 BADO)</b>
</p>
