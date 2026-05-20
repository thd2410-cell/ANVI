# ANVI 포팅 매뉴얼

> **온디바이스 AI 기반 시험 감독 솔루션**
> SSAFY 14기 S301 BADO · Edint 社 기업연계 프로젝트
> 작성일: 2026-05-20

---

## 3. 운영 인프라

### 3.1 인프라 토폴로지
```
                       ┌──── AWS EC2 (Ubuntu 22.04) ────┐
                       │                                  │
[Android 응시자]──HTTPS─→  Nginx (Reverse Proxy + TLS)   │
[감독관 브라우저]─HTTPS─→     ├─→ React FE (port 80)     │
                       │     ├─→ App Server :8090       │
                       │     └─→ Web Server :9090       │
                       │                                  │
                       │  Redis Sentinel (1M+1R+3S)      │
                       │  PostgreSQL 18                  │
                       │  GitLab Runner × 2              │
                       └──────────────────────────────────┘

CI/CD : Developer → GitLab develop → Runner → Docker Build & Run → EC2
APK   : GitLab → Firebase App Distribution
```

### 3.2 컨테이너 구성 (`INFRA/docker-compose.yml`)
| 컨테이너명 | 이미지 | 호스트 포트 | 비고 |
|---|---|---|---|
| `anvi-nginx` | nginx:latest | 80, 443 | TLS termination |
| `anvi-postgres` | postgres:18-alpine | 127.0.0.1:5432 | TZ=Asia/Seoul |
| `anvi-redis-master` | redis:7-alpine | 127.0.0.1:6379 | |
| `anvi-redis-replica` | redis:7-alpine | (internal) | |
| `anvi-redis-sentinel-{1,2,3}` | redis:7-alpine | 127.0.0.1:26379-26381 | quorum=2 |
| `anvi-fe` | $FE_IMAGE | (internal 80) | React 정적 nginx |
| `anvi-app` | $APP_IMAGE | 127.0.0.1:8090 | Spring App Server |
| `anvi-web` | $WEB_IMAGE | 127.0.0.1:9090 | Spring Web Server |
| `gitlab-runner-android` | gitlab/gitlab-runner | — | APK 빌드 |
| `gitlab-runner-infra` | gitlab/gitlab-runner | — | 서버 빌드/배포 |

### 3.3 네트워크
- 모든 컨테이너는 `anvi-net` 외부 bridge 네트워크 공유
- 최초 1회: `docker network create anvi-net`

### 3.4 도메인 & SSL
- 도메인: `anvi.info`, `www.anvi.info`
- 인증서: Let's Encrypt (certbot)
- 인증서 경로: `/etc/letsencrypt/live/anvi.info/{fullchain.pem, privkey.pem}`
- certbot 갱신 webroot: `/var/www/certbot`

---

## 4. 빌드 및 배포

### 4.1 브랜치 전략 (Git-Flow)
- `master`: 공식 릴리즈
- `develop`: 개발 통합 (CI 자동 빌드/배포 트리거 브랜치)
- `feature/<JIRA-번호>-<설명>`: 기능 개발 단위 (develop에서 분기)

### 4.2 커밋 컨벤션
```
<feat|fix|docs|init|test|refact|style|chore|design> : <50자 이내 제목>

<본문 (선택, 72자 이내, "-"로 항목 구분)>

#<JIRA-이슈번호>
```

### 4.3 CI/CD 파이프라인 (`.gitlab-ci.yml`)
**Stages**: build → deploy → server_build → server_deploy → server_verify

| Job | 트리거 | 동작 |
|---|---|---|
| `build_and_deploy_apk` | `ANDROID/**` + develop push | APK 빌드 → Firebase App Distribution |
| `build_app_image` / `build_web_image` / `build_fe_image` | `BE/app/**` / `BE/web/**` / `FE/**` 변경 | Docker 이미지 빌드 + push (Docker Hub) |
| `deploy_{app,web,fe}` | develop push | EC2에서 새 이미지로 `docker compose up -d --no-deps` |
| `verify_{app,web,fe}_deploy` | deploy 성공 후 | 컨테이너 동작 확인 |

### 4.4 Docker 이미지 태그 규칙
- Registry: Docker Hub `$DOCKERHUB_USERNAME/anvi`
- 태그 패턴:
  - `app-<short_sha>` / `app-develop-latest`
  - `web-<short_sha>` / `web-develop-latest`
  - `fe-<short_sha>` / `fe-develop-latest`

### 4.5 수동 배포 (긴급 시)
```bash
# 운영 EC2에 SSH 접속 후
cd /path/to/S14P31S301

# 최신 이미지 pull + 컨테이너 교체 (해당 서비스만)
docker compose -f INFRA/docker-compose.yml --env-file INFRA/.env \
  pull anvi-app && \
docker compose -f INFRA/docker-compose.yml --env-file INFRA/.env \
  up -d --no-deps anvi-app

# nginx config 변경 시 (config는 호스트 마운트라 reload 만)
docker exec anvi-nginx nginx -t && docker exec anvi-nginx nginx -s reload
```

---

## 5. 외부 서비스 / 계정 정보

### 5.1 필수 외부 서비스
| 서비스 | 용도 | 필요한 자격증명 |
|---|---|---|
| **Docker Hub** | 이미지 레지스트리 | username + access token (private repo) |
| **AWS S3** | 비식별 이미지 저장 + 리포트 PDF | App용/Web용 IAM access key 각 1쌍, region (`ap-northeast-2`), bucket 이름 |
| **Gmail SMTP** | 응시자 안내 메일 발송 | 발송 계정 이메일 + Google 앱 비밀번호 (16자리) |
| **Firebase** | APK QA 배포 (App Distribution) | CI 토큰 (`firebase login:ci`), Android App ID |
| **Let's Encrypt** | HTTPS 인증서 | certbot webroot 경로 보장 |
| **GitLab** | 소스 + CI/CD | repo + runner 등록 토큰 |
| **JIRA** | 이슈 트래킹 + 스마트 커밋 | GitLab Integration 토큰 |

### 5.2 GitLab CI/CD Variables (필수)
GitLab Project → Settings → CI/CD → Variables에 등록:

| Variable | 설명 |
|---|---|
| `DOCKERHUB_USERNAME` | Docker Hub 계정명 |
| `DOCKERHUB_TOKEN` | Docker Hub PAT |
| `FIREBASE_TOKEN` | Firebase CI 토큰 |
| `FIREBASE_APP_ID` | Android App ID |
| `GOOGLE_SERVICES_JSON` | 파일 변수, `google-services.json` 내용 |
| `INFRA_ENV_FILE` | 운영 `.env` 파일 변수 |

### 5.3 GitLab Runner 등록
- **Runner 태그**:
  - `android` (APK 빌드용 — `reactnativecommunity/react-native-android:latest` 이미지 사용)
  - `infra` (서버 빌드/배포용 — `docker:27-cli` 이미지)
- Runner는 EC2에 컨테이너로 실행 (`gitlab-runner-android`, `gitlab-runner-infra`)
- 등록: `docker exec -it gitlab-runner-android gitlab-runner register` (대화형)

---

## 6. 환경 변수 설정

### 6.1 운영 `.env` (`INFRA/.env`)
`INFRA/.env.example`을 복사 후 값 채움. **반드시 GitLab의 `INFRA_ENV_FILE` 변수에도 동일 내용 등록.**

```bash
# Spring 프로파일
SPRING_PROFILES_ACTIVE=prod

# PostgreSQL (컨테이너용)
POSTGRES_DB=anvi
POSTGRES_USER=anvi_user
POSTGRES_PASSWORD=<강력한_비밀번호>

# Spring → PostgreSQL 접속
DB_URL=jdbc:postgresql://anvi-postgres:5432/anvi
DB_USERNAME=anvi_user
DB_PASSWORD=<위와 동일>

# Redis Sentinel
REDIS_SENTINEL_MASTER=mymaster
REDIS_SENTINEL_NODES=anvi-redis-sentinel-1:26379,anvi-redis-sentinel-2:26379,anvi-redis-sentinel-3:26379

# JWT (Web Server 인증)
JWT_SECRET_KEY=<32바이트 이상 안전한 키>

# Gmail SMTP (Web Server 메일 발송)
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=<gmail_email>
MAIL_PASSWORD=<Google_앱_비밀번호_16자리>
MAIL_FROM=<발신_이메일>
MAIL_FROM_NAME=ANVI

# Docker 이미지 태그 (CI 가 inline export — .env에는 기본값만)
APP_IMAGE=<dockerhub_user>/anvi:app-develop-latest
WEB_IMAGE=<dockerhub_user>/anvi:web-develop-latest
FE_IMAGE=<dockerhub_user>/anvi:fe-develop-latest

# AWS S3
AWS_REGION=ap-northeast-2
S3_BUCKET=<버킷명>
APP_AWS_ACCESS_KEY_ID=<App용 access key>
APP_AWS_SECRET_ACCESS_KEY=<App용 secret>
WEB_AWS_ACCESS_KEY_ID=<Web용 access key>
WEB_AWS_SECRET_ACCESS_KEY=<Web용 secret>
```

### 6.2 Spring Profile 별 동작
| Profile | `ddl-auto` | DB URL 소스 | 비고 |
|---|---|---|---|
| `local` | `update` | application-local.yaml 의 localhost | 개발자 PC |
| `prod` | `validate` | ENV 변수 `DB_URL` | 운영 EC2 |

### 6.3 Android `local.properties`
APK 빌드 시 `ANDROID/local.properties`:
```properties
sdk.dir=/path/to/Android/Sdk
apiBaseUrl=https://anvi.info/
```

### 6.4 React `.env` (선택)
필요시 `FE/.env.production`:
```
VITE_API_BASE_URL=/api/v1/web
```
