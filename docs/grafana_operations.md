# Grafana / Prometheus 운영자 접근 가이드

## Grafana (운영자·팀원 모두)

- URL: https://anvi.info/grafana/
- 로그인: `.env` 의 `GRAFANA_ADMIN_USER` / `GRAFANA_ADMIN_PASSWORD`
- 대시보드: ANVI 폴더 → `ANVI Heartbeat`
- 사용자 추가: Administration → Users → Invite (Role: Viewer 권장)

## Prometheus (운영자 only, 외부 차단)

직접 브라우저로 접근 불가. SSH 터널 사용:

```bash
ssh -L 9090:anvi-prometheus:9090 ubuntu@<EC2_IP>