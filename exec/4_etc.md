# ANVI 포팅 매뉴얼

> **온디바이스 AI 기반 시험 감독 솔루션**
> SSAFY 14기 S301 BADO · Edint 社 기업연계 프로젝트
> 작성일: 2026-05-20

---

## 12. 보안 점검 체크리스트

- [ ] `.env`, `local.properties`, `google-services.json`은 `.gitignore` 처리, 커밋 금지
- [ ] JWT secret 32바이트 이상, 운영/개발 키 분리
- [ ] BCrypt cost 10 이상 (`BCryptPasswordEncoder` 기본값)
- [ ] PostgreSQL/Redis 포트 `127.0.0.1` 으로만 바인딩 (외부 직접 접속 차단)
- [ ] HTTPS 외 평문 HTTP 차단 (nginx `return 301 https://...`)
- [ ] S3 버킷 public read 비활성, 모든 객체 Presigned URL로만 접근
- [ ] 응시자 PIN 6자리, 일정 실패 횟수 후 잠금 (TODO: 미구현)
- [ ] 운영 EC2 SSH 키 인증 only, 패스워드 비활성
- [ ] Actuator endpoint `/actuator/**` 외부 차단 또는 인증 보호 (운영 배포 시)

---

## 13. 참고 문서

| 문서 | 위치 |
|---|---|
| 프로젝트 기획안 | [docs/proposal.md](docs/proposal.md) |
| Web API 명세 | [docs/api_spec_web.md](docs/api_spec_web.md) |
| App API 명세 | [docs/app_api_spec_detailed.md](docs/app_api_spec_detailed.md) |
| 데이터베이스 스키마 | [docs/database_schema.md](docs/database_schema.md) |
| 백엔드 컨벤션 | [docs/backend_conventions.md](docs/backend_conventions.md) |
| GitLab 컨벤션 | [docs/gitlab_convention.md](docs/gitlab_convention.md) |
| 단위 테스트 가이드 | [docs/unit_test_guide.md](docs/unit_test_guide.md) |
| 사용자 플로우 | [docs/user_flow.md](docs/user_flow.md) |
