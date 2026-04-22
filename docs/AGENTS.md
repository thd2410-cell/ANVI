# 🤖 AGENTS.md (Map for AI Assistants)

당신이 이 리포지토리에 처음 방문한 AI 에이전트라면, 가장 먼저 이 문서를 읽으십시오. 
이 문서는 당신에게 모든 비즈니스 로직을 가르쳐주기 위한 1,000쪽짜리 매뉴얼이 아닙니다. 대신, 당신이 필요한 정보를 찾기 위해 **어디로 향해야 하는지(Where to go)** 를 알려주는 '지도(Map)' 역할을 합니다. 

이 지도를 바탕으로 프로젝트 구조를 스캔하고, 필요한 디렉토리나 문서로 직접 이동하여 컨텍스트를 확보하십시오.

---

## 🗺️ 1. Project Directory Structure

이 레포지토리는 크게 안드로이드 클라이언트 앱과, 이를 보조하는 스프링 부트 파이프라인(+React 프론트엔드)으로 이뤄져 있습니다.

- **`/ANDROID`** : 안드로이드 클라이언트 (Main Focus)
  - 코어 아키텍처: Kotlin, Jetpack Compose, CameraX, 코루틴(Coroutines).
- **`/BACKEND`** (또는 Server Root) : 서버 애플리케이션
  - 코어 아키텍처: Spring Boot, PostgreSQL, Redis, SSE(Server-Sent Events).
- **`/FRONTEND`** : 감독관용 웹 대시보드 관리자 페이지 (React).
- **`/docs`** : 개발 산출물 및 기획 문서 모음.

---

## 🎯 2. The Big Picture (시스템 구조 탐색)

당신이 만약 아키텍처나 모듈 간의 의존성, 혹은 데이터의 흐름을 파악해야 한다면 아래 문서를 **가장 먼저** 읽으십시오.

* **`ARCHITECTURE.md` (루트 디렉토리)**
  - 이 프로젝트의 가장 높은 수준의 계층 구조와 "절대 위반해서는 안 되는" 아키텍처 바운더리가 적혀 있습니다.
  - 모듈을 엮거나 새로운 데이터 전송 파이프라인을 뚫기 전에 이 문서를 읽고 허락된 경계망 안인지 확인하십시오.

* **`Gemma4.md` (루트 디렉토리)**
  - ANVI 프로젝트의 핵심 코어인 **On-Device VLM (Gemma 4 Edge)** 구동 방법과, YOLO 모델(객체 탐지)과의 연동 기획이 적혀 있습니다.
  - VLM 동적 프롬프트 생성(Dynamic Query Generation) 규칙이 필요하다면 이 문서를 읽으십시오.

---

## 🧠 3. Key Components (코드 네비게이션)

특정 기능을 수정하거나 추가할 때, 다음 키워드(클래스/모듈 이름)를 IDE의 전역 검색(Search Everywhere)으로 찾아 분석하십시오.

#### 📷 Vision & AI Layer (CameraX + LiteRT)
- **`VlmInferenceEngine`** : 2.5GB 딥러닝 모델(Gemma)을 메모리에 올려 관리하고, 텍스트+이미지 멀티모달 추론을 담당합니다. 
- **`AnviQueryGenerator`** : YOLO 좌표를 자연어 텍스트 문맥으로 바꿔 VLM용 프롬프트를 만드는 공장입니다.
- **`ProctoringState`** : 무상태(Stateless) AI를 대신하여 시간과 관련된 카운팅 연산(Debouncing)을 제어합니다. 이벤트가 발생할 트리거 조건을 여기서 통제합니다.

#### 🌐 Data & Network Layer
- **`ImageDeidentifier`** : 얼굴 등 민감한 개인정보를 클라이언트(엣지) 단에서 제일 먼저 마스킹/모자이크 처리합니다. (매우 중요: 절대 서버로 원본이 송출되면 안 됨)
- **`EvidenceDispatcher`** : 비식별화된 증거물과 JSON 메타로그를 합쳐 Spring Backend(REST)로 밀어 넣습니다.
- **`SseClient`** : 백엔드의 상태를 체크하고, 양방향 메시지를 수신합니다.

---

## 🚦 4. Implicit Rules for Agents

AI 에이전트가 코드를 작성할 때 다음 불변성(Invariants)을 절대 지켜주십시오.

1. **Do not embed large models into Git**: `.litert` 나 `.litertlm` 같은 모델 파일(수십 MB ~ 수 GB)은 **Git LFS** 포인터로 통제되고 있습니다. 함부로 모델 파라미터를 임포트하거나 용량을 증가시키는 작업을 수행할 때는 `git lfs pull` 이 정상적으로 선행되었는지 확인하십시오.
2. **State belongs in the architecture, not in AI**: LiteRT 모델 자체에 어떠한 임시 State(메모리)도 저장하지 마십시오. 기억과 카운팅의 역할은 반드시 `ProctoringState` 같은 Kotlin 애플리케이션 레이어에 구현하십시오.
3. **Respect Privacy**: 디버깅 용도라 할지라도 안드로이드 화면 전체나 비마스킹 원본 사진을 디스크 캐시나 갤러리 공용 폴더에 무단으로 덤프(Dump)하는 로그 코드를 작성하지 마십시오.

이제 당신은 어디로 가야 할지 알고 있습니다. 필요한 문서나 디렉토리를 열어 문제 해결을 시작하십시오.
