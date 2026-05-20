# ANVI 포팅 매뉴얼

> **온디바이스 AI 기반 시험 감독 솔루션**
> SSAFY 14기 S301 BADO · Edint 社 기업연계 프로젝트
> 작성일: 2026-05-20

---

## 7. 데이터베이스 정보

### 7.1 접속
| 항목 | 값 |
|---|---|
| Host (호스트 측) | `127.0.0.1:5432` |
| Host (컨테이너 측) | `anvi-postgres:5432` |
| Database | `anvi` |
| User | `anvi_user` |
| Password | 위 `.env` 의 `POSTGRES_PASSWORD` |

### 7.2 스키마
- 정의 파일: [INFRA/db/ANVI_Schema_v1.sql](INFRA/db/ANVI_Schema_v1.sql)
- Hibernate `ddl-auto`:
  - `local` 프로파일 → `update` (자동 생성)
  - `prod` 프로파일 → `validate` (앱 부팅 전 스키마 미리 적용 필요)
- 운영 최초 부팅 시:
  ```bash
  docker exec -i anvi-postgres psql -U anvi_user -d anvi -v ON_ERROR_STOP=1 \
    < INFRA/db/ANVI_Schema_v1.sql
  ```

### 7.3 테이블 (12개)
**핵심 (8개)**: `code_group`, `code_detail`, `proctor`, `exam`, `examinee`, `examinee_device`, `precheck_result`, `detection_log`
**상태 이력 (4개)**: `exam_status`, `examinee_status`, `examinee_device_status`, `detection_log_status`

### 7.4 공통 코드 (수동 INSERT 필요)
앱 부팅 후 또는 SQL 직접 적용:

```sql
INSERT INTO code_group (group_id, group_name, used) VALUES
  ('EXM', '시험 상태', TRUE), ('TKR', '응시자 상태', TRUE),
  ('DEV', '기기 상태', TRUE), ('DET', '감지 리뷰 상태', TRUE);

INSERT INTO code_detail (status_value_id, group_id, value, used) VALUES
  ('EXM_SCH','EXM','SCHEDULED',TRUE), ('EXM_PRG','EXM','IN_PROGRESS',TRUE),
  ('EXM_CMP','EXM','COMPLETED',TRUE), ('EXM_CAN','EXM','CANCELLED',TRUE),
  ('TKR_REG','TKR','REGISTERED',TRUE), ('TKR_CON','TKR','CONNECTED',TRUE),
  ('TKR_CMP','TKR','COMPLETED',TRUE), ('TKR_ABS','TKR','ABSENT',TRUE),
  ('DEV_CON','DEV','CONNECTED',TRUE), ('DEV_PAU','DEV','PAUSED',TRUE),
  ('DEV_DIS','DEV','DISCONNECTED',TRUE), ('DEV_CMP','DEV','COMPLETED',TRUE),
  ('DET_PND','DET','PENDING',TRUE), ('DET_CFM','DET','CONFIRMED',TRUE),
  ('DET_FPS','DET','FALSE_POSITIVE',TRUE);
```

---

## 8. 초기 운영 환경 구축 절차

### 8.1 EC2 사전 준비
```bash
# 1. 도커/도커컴포즈 설치
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker ubuntu
sudo apt install -y docker-compose-plugin

# 2. Git 설치 + 프로젝트 클론
sudo apt install -y git git-lfs
git clone https://lab.ssafy.com/s14-final/S14P31S301.git
cd S14P31S301
git lfs install && git lfs pull   # Gemma 모델 등 LFS 객체

# 3. Docker network 생성
docker network create anvi-net

# 4. Let's Encrypt 인증서 발급 (certbot)
sudo snap install certbot --classic
sudo certbot certonly --webroot -w /var/www/certbot -d anvi.info -d www.anvi.info
```

### 8.2 `.env` 작성
```bash
cp INFRA/.env.example INFRA/.env
vim INFRA/.env   # 위 §6.1 의 모든 값 채움
```

### 8.3 스택 기동
```bash
# 1. Postgres 만 먼저 띄움
docker compose -f INFRA/docker-compose.yml --env-file INFRA/.env up -d postgres

# 2. Postgres ready 대기
until docker exec anvi-postgres psql -U anvi_user -d anvi -c 'SELECT 1' > /dev/null 2>&1; do
  sleep 1
done

# 3. 스키마 적용 (운영 prod 프로파일은 ddl-auto: validate)
docker exec -i anvi-postgres psql -U anvi_user -d anvi -v ON_ERROR_STOP=1 \
  < INFRA/db/ANVI_Schema_v1.sql

# 4. 공통 코드 INSERT (위 §7.4)

# 5. 나머지 서비스 기동
docker compose -f INFRA/docker-compose.yml --env-file INFRA/.env up -d
```

### 8.4 GitLab Runner 등록
```bash
docker exec -it gitlab-runner-infra gitlab-runner register
# 대화형 입력:
#   URL: https://lab.ssafy.com
#   Token: <GitLab Project > Settings > CI/CD > Runners 에서 발급>
#   Description: anvi-infra
#   Tags: infra
#   Executor: docker
#   Default image: docker:27-cli

docker exec -it gitlab-runner-android gitlab-runner register
# 동상, Tags: android, Default image: reactnativecommunity/react-native-android:latest
```

### 8.5 첫 배포
GitLab develop 브랜치에 빈 commit + push → CI 가 자동으로 모든 이미지 빌드/배포 → 운영 가동.

---

## 9. 로컬 개발 환경 구축

### 9.1 Backend (Spring Boot)
```bash
# 1. 의존성 서비스 (PostgreSQL, Redis) 만 띄움
docker compose -f INFRA/docker-compose.local.yml up -d

# 2. IntelliJ 에서 BE/app 또는 BE/web 프로젝트 import
# 3. VM options 에 추가:
-Dspring.profiles.active=local

# 4. Run > Edit Configurations 에서 환경변수 추가:
JWT_SECRET=<dev secret>
AWS_ACCESS_KEY_ID=<dev key>
...

# 5. AppApplication.java / WebApplication.java Run
```

### 9.2 Frontend (React)
```bash
cd FE
npm ci
npm run dev   # 기본 http://localhost:5173, vite proxy 가 /api 를 localhost:9090 으로
```

### 9.3 Android
1. Android Studio 에서 `ANDROID/` 폴더 열기
2. `local.properties` 작성 (위 §6.3)
3. `app/google-services.json` 배치 (Firebase 콘솔에서 다운로드)
4. Gemma 모델 LFS: `git lfs pull`
5. Sync Project → Run
