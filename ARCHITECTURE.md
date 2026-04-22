# Architecture

이 문서는 ANVI 프로젝트의 고수준 아키텍처(High-Level Architecture)를 설명합니다. 
반복적인 기여자(Core Contributors)와 새로운 팀원이 프로젝트의 전체적인 물리적 구조를 파악하고, 코드를 변경할 위치를 빠르게 찾도록 돕는 것이 목적입니다. 이 문서는 구체적인 코드 변동 사항보다는 아키텍처의 불변성(Invariants)과 모듈 간 경계에 초점을 맞추므로, 일 년에 몇 번 정도만 검토 및 갱신하는 것을 권장합니다.

## Overview

ANVI는 모바일 엣지(Edge) 기반의 온디바이스 AI 감독관 앱과 중앙 웹 관리 시스템으로 구성된 시험 감독 플랫폼입니다. 
응시자는 안드로이드 스마트폰 카메라를 통해 시험 환경을 모니터링받으며, 감독관은 React 기반 웹 프론트엔드를 통해 실시간 모니터링을 진행합니다.

이 시스템의 핵심 철학은 **"클라이언트 중심의 추론(On-Device AI)과 서버 부하의 최소화"** 및 **"Edge에서의 개인정보 보호"**입니다. 
모든 영상 프레임을 서버로 지속 전송하여 분석하지 않고, 모바일 디바이스 안에서 일차적으로 가벼운 물체 감지(YOLO)를 수행한 후, 의심 조건이 누적되면 무거운 시각-언어 모델(Gemma VLM)이 정밀 판별을 수행합니다. 최종적으로 '의심되는 상황'의 비식별화된 스냅샷과 증거 메타데이터(JSON)만을 서버로 전송합니다.

---

## Code Map

핵심 컴포넌트와 그 역할을 탐색하기 위한 가이드입니다. IDE에서 파일에 직접 링크하기보다 아래 명시된 **클래스나 모듈 이름으로 검색(Search Everywhere)** 하여 코드를 확인하세요.

### 1. Android Client (응시자)
모바일 앱은 CameraX의 실시간 스트림을 받아 AI로 분석하고 판단하는 두 가지 메인 계층으로 나뉩니다.

* **AI Layer**
  - `CameraInput` : CameraX를 통해 프레임을 획득하고 분석 가능한 스트림으로 넘깁니다. 
  - `YoloFrameAnalyzer` / `YoloDetector` : 초 단위로 프레임에서 물체(스마트폰 등)와 시선을 추출하고 좌표를 반환하는 경량 모델 계층입니다.
  - `ProctoringState` (추론 제어 로직) : YOLO의 연속적인 추론 결과를 누적하여 Debouncing 처리(예: 3초간 스마트폰 감지 시 트리거)를 수행하는 '상태 머신(State Machine)'입니다.
  - `AnviQueryGenerator` : YOLO가 추출한 좌표와 상황 메타데이터를 VLM이 이해할 수 있는 자연어 텍스트 문장으로 변환합니다.
  - `VlmInferenceEngine` : LiteRT-LM 기반의 On-Device VLM(Gemma) 모듈입니다. `ProctoringState`에서 판별 조건이 충족되면 이미지 스트림과 Query Generator의 텍스트를 함께(Multimodal) 입력받아 치팅 여부를 분석합니다.

* **Data & Network Layer**
  - `EventLogGenerator` : VLM의 판별 결과와 메타데이터를 묶어 정형화된 JSON 형태의 Event Log로 가공합니다.
  - `ImageDeidentifier` : 서버 전송 전, 캡처된 원본 이미지에서 응시자의 얼굴 영역 등을 블러(Masking) 처리하여 개인정보를 보호합니다.
  - `EvidenceDispatcher` : 비식별화된 이미지와 이벤트를 묶어 서버의 REST API로 POST 요청을 보내는 네트워크 클라이언트입니다.
  - `SseClient` : 백엔드의 상태 진단(Health Check) 및 양방향 신호를 수신합니다.
  - `LocalEventDao` / `Room Database` : 네트워크 단절에 대비한 로컬 저장소 계층입니다. 전송에 실패한 Evidence를 임시 큐잉했다가 연결 재개 시 재전송합니다.

### 2. Backend Server (Spring Boot & AWS EC2)
Nginx 리버스 프록시 뒤에 위치하며, 데이터 저장 서버와 브로드캐스팅 서버가 분리된 구조입니다.

- `App Server` : 안드로이드에서 전송한 비식별화 이미지를 AWS S3로 업로드하고, 전달받은 JSON 로그를 PostgreSQL Database에 적재합니다.
- `RedisMessageBroker` : App Server가 DB에 저장한 이벤트 메시지를 Pub/Sub 구조를 통해 빠른 속도로 Web Server로 전파합니다.
- `Web Server` : 감독관의 브라우저(React 화면)에 Server-Sent Events(SSE) 형태로 접속하여 실시간 부정행위 로그를 스트리밍합니다.

### 3. Web Frontend (감독관)
- `ReactApp` / `MonitoringDashboard` : 감독관이 도메인을 통해 접근하며, 백엔드로부터 SSE 스트림을 수신하여 다수의 응시자 상태를 실시간 대시보드에 뿌려줍니다.

---

## Architectural Invariants and Boundaries

시스템 전반에 걸쳐 절대적으로 유지되어야 하는 중요한 설계 원칙이자 아키텍처적 경계입니다. 중요한 특성은 종종 특정 로직이 **존재하지 않음(부재)** 으로써 나타납니다.

1. **Server Blindness (서버의 원본 스트림 관리 부재)**
   - 안드로이드 클라이언트와 서버 사이에는 실시간 비디오 스트리밍(WebRTC 등) 연결이 **없습니다.** 서버는 감독관에게 비디오 스트림을 중계하지 않으며, 오직 의심 이벤트가 발생한 시점의 정지된 스냅샷(비식별화 완료)과 VLM 분석 텍스트 정보만 인지합니다.
2. **De-identification at the Edge (완전한 클라이언트 비식별화)**
   - Spring 백엔드로 전송되는 모든 이미지 페이로드는 `EvidenceDispatcher` 네트워크 계층을 통과하기 전에 반드시 `ImageDeidentifier`를 거쳐야 합니다. **서버는 어떠한 경우에도 얼굴 마스킹 등의 비식별화 처리를 백엔드에서 수행하지 않습니다.**
3. **Stateless AI Engine (무상태 AI 추론 경계)**
   - `VlmInferenceEngine`과 `YoloDetector`는 오직 현재 전달받은 단일 프레임과 프롬프트만 확인하고 결과를 반환합니다. "과거 N초 동안"이라는 시간의 맥락을 기억하고 판단하는 역할은 AI 계층 외곽의 `ProctoringState`가 전담하도록 책임이 완전히 격리됩니다.
4. **Resilient Upload Queue (네트워크 폴백 경계)**
   - 이벤트를 전송하는 과정에서 어 어떠한 Network Exception이 발생하더라도 앱 크래시나 로그 유실이 일어나선 안 됩니다. 예외 발생 시 인메모리 방식이 아닌 `Room DB` 영속 계층으로 Fallback 하여 큐잉하는 인프라 바운더리가 보장되어야 합니다.

---

## Cross-cutting Concerns

이러한 수직적, 수평적 경계를 가로질러 전체 시스템에 적용되는 공통 관심사입니다.

* **Deployment & CI/CD**
   - 개발 파이프라인은 GitLab CI를 통해 통제됩니다. `develop` 브랜치에 코드가 병합(Merge)되면,
     - Android: Runner에 의해 Build되어 Firebase App Distribution을 통해 QA/테스터에게 자동 배포됩니다.
     - Backend: Docker Image로 빌드 및 실행(Build & Run)되어 AWS EC2 인스턴스의 안정적인 환경으로 파이프라인이 전개됩니다.
* **Telemetry & Error Logging**
   - 온디바이스에서 2.5GB 모델을 로딩할 때 발생하는 메모리 할당(Mmap) 실패나 추론 지연 같은 엣지 케이스는 산발적으로 출력되지 않아야 합니다. 추후 Crashlytics 모듈을 적용할 것을 대비해, 모든 코어 에러 로그는 단일화된 측정(Telemetry) 인터페이스를 통해서만 수집되도록 중앙화해야 합니다.
