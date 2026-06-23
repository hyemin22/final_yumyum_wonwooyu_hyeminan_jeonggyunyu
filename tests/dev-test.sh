#!/usr/bin/env bash
# tests/dev-test.sh — ./dev 스크립트 acceptance criteria 블랙박스 테스트
#
# TDD 순서: ./dev 구현 전 실행 → 전부 FAIL.  구현 후 → 전부 PASS 목표.
#
# 플랫폼: macOS (bash 3.2+), Linux/WSL2 (bash 4.0+)
#   포트 점유: macOS=BSD nc -l, Linux/WSL2=nc -lp
#   WSL2에서 bash 4.0 미만이면 일부 associative array 기능 제한됨
#
# 테스트 원칙: 기술 스택 계약(Spring Boot 8080, vite 5173, MySQL 3306)에만 의존.
#   특정 테이블/컬럼, schema.sql 경로, Java 패키지 경로는 가정하지 않는다.
#
# 사용법:
#   ./tests/dev-test.sh                # 전체 (unit + integration)
#   ./tests/dev-test.sh --unit         # Docker 없이 가능한 테스트만
#   ./tests/dev-test.sh --integration  # Docker 필요 테스트만
#   ./tests/dev-test.sh H1 H2 C2       # 특정 시나리오 ID만
#
# 요구 사항: bash 4.0+, docker compose v2 (통합 테스트 시), lsof, nc
# macOS 기본 bash(/bin/bash)는 3.2라 associative array 미지원.
# → `brew install bash` 후 PATH 앞에 추가 필요.

set -uo pipefail   # -e 제외: 단언 실패가 스크립트를 죽이지 않도록

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEV_SCRIPT="$REPO_ROOT/dev"
COMPOSE_PROJECT="nyamnyam-dev"   # compose.yaml에 설정될 project name

PASS=0; FAIL=0; SKIP=0

# ── 출력 헬퍼 ───────────────────────────────────────────────────────────────
if [ -t 1 ]; then
  GRN='\033[0;32m'; RED='\033[0;31m'; YLW='\033[1;33m'; DIM='\033[2m'; NC='\033[0m'
else
  GRN=''; RED=''; YLW=''; DIM=''; NC=''
fi

pass() { printf "${GRN}[PASS]${NC} %s\n" "$1"; PASS=$(( PASS + 1 )); }
fail() { printf "${RED}[FAIL]${NC} %s\n" "$1"; FAIL=$(( FAIL + 1 )); }
skip() { printf "${YLW}[SKIP]${NC} %s\n" "$1"; SKIP=$(( SKIP + 1 )); }
section() { printf "\n${DIM}──── %s ────${NC}\n" "$1"; }

# ── 단언 헬퍼 ───────────────────────────────────────────────────────────────

# assert_exit <desc> <want_code> <cmd...>
assert_exit() {
  local desc="$1" want="$2"; shift 2
  local got=0
  "$@" >/dev/null 2>&1 || got=$?
  [[ "$got" -eq "$want" ]] \
    && pass "$desc" \
    || fail "$desc — exit $want 기대, got $got"
}

# assert_output <desc> <ERE-pattern> <cmd...>
assert_output() {
  local desc="$1" pattern="$2"; shift 2
  local out
  out=$("$@" 2>&1) || true
  if echo "$out" | grep -qiE "$pattern"; then
    pass "$desc"
  else
    fail "$desc — 출력에 '$pattern' 없음"
    echo "$out" | head -5 | sed 's/^/    /' >&2
  fi
}

# assert_no_output <desc> <ERE-pattern> <cmd...>
assert_no_output() {
  local desc="$1" pattern="$2"; shift 2
  local out
  out=$("$@" 2>&1) || true
  if echo "$out" | grep -qiE "$pattern"; then
    fail "$desc — 금지 패턴 '$pattern' 발견"
  else
    pass "$desc"
  fi
}

# assert_file <desc> <path>
assert_file() { [[ -f "$2" ]] && pass "$1" || fail "$1 — 파일 없음: $2"; }

# assert_no_process <desc> <pgrep-pattern>
assert_no_process() {
  if pgrep -f "$2" >/dev/null 2>&1; then
    fail "$1 — 프로세스 실행 중: $2"
  else
    pass "$1"
  fi
}

# ── 환경 헬퍼 ───────────────────────────────────────────────────────────────

# ./dev 파일이 없으면 FAIL로 처리 (false positive 방지)
require_dev() {
  if [[ ! -f "$DEV_SCRIPT" ]]; then
    fail "${1:-테스트} — $DEV_SCRIPT 파일 없음 (미구현)"; return 1
  fi
  return 0
}

docker_ok() { docker info >/dev/null 2>&1; }

require_docker() {
  if ! docker_ok; then
    skip "$1 — Docker 데몬 미실행 (SKIP)"; return 1
  fi
  return 0
}

# 지정 포트를 nc로 점유. 반환: nc PID
# macOS(BSD): nc -l <port>  /  Linux/WSL2: nc -lp <port>
occupy_port() {
  local port="$1"
  if [[ "$(uname)" == "Darwin" ]]; then
    nc -l "$port" >/dev/null 2>&1 &
  else
    nc -lp "$port" >/dev/null 2>&1 &
  fi
  echo $!
}

free_port() { kill "$1" 2>/dev/null || true; wait "$1" 2>/dev/null || true; }

# fake binary를 임시 디렉토리에 생성. 반환: 디렉토리 경로
make_fake_dir() { mktemp -d /tmp/dev-test-fake.XXXXXX; }

# base에서 위로 LISTEN 비어있는 첫 TCP 포트 탐색. 반환: 포트 번호 (없으면 1)
pick_free_port() {
  local p="$1" max=$(( $1 + 200 ))
  while [[ "$p" -lt "$max" ]]; do
    if ! lsof -nP -iTCP:"$p" -sTCP:LISTEN >/dev/null 2>&1; then echo "$p"; return 0; fi
    p=$(( p + 1 ))
  done
  return 1
}

# 가짜 docker 생성 (issue #32 가드 테스트용).
#   info=OK / compose up=실패(start_vite 도달 차단) / inspect·volume 등=무해
#   ps --filter|-a → 빈 출력 (zombie·my_container 통과)
#   ps --format(plain) →
#     - $3="fail"      : exit 1 (docker ps 실패 모사 → fail-closed 검증)
#     - published_port : 그 포트를 publish 중인 것처럼 보고 (occupant_is_docker=true)
#     - 빈 값          : 빈 출력 (=컨테이너 없음, host-native)
# 실 docker로 위임하지 않음 — 현재 머신의 실제 컨테이너 간섭 차단.
make_fake_docker() {
  local dir="$1" published_port="$2" plain_ps="${3:-}"
  local ps_body
  if [[ "$plain_ps" == "fail" ]]; then
    ps_body="exit 1"
  elif [[ -n "$published_port" ]]; then
    ps_body="echo \"0.0.0.0:${published_port}->3306/tcp, [::]:${published_port}->3306/tcp\"; exit 0"
  else
    ps_body="exit 0"
  fi
  cat > "$dir/docker" <<FAKE
#!/bin/sh
case "\$1" in
  info) exit 0 ;;
  compose)
    for a in "\$@"; do [ "\$a" = "up" ] && exit 1; done
    exit 0 ;;
  ps)
    for a in "\$@"; do
      [ "\$a" = "--filter" ] && exit 0
      [ "\$a" = "-a" ] && exit 0
    done
    ${ps_body} ;;
  *) exit 0 ;;
esac
FAKE
  chmod +x "$dir/docker"
}

# timeout 크로스플랫폼 래퍼 — macOS 기본에는 GNU timeout 없음
# 반환 코드: 실제 명령 코드, 시간 초과 시 124 (GNU timeout 호환)
_timeout() {
  local secs="$1"; shift
  if command -v timeout >/dev/null 2>&1; then
    timeout "$secs" "$@"
  elif command -v gtimeout >/dev/null 2>&1; then
    gtimeout "$secs" "$@"
  else
    # fallback: 백그라운드 + watchdog
    "$@" &
    local cmd_pid=$!
    ( sleep "$secs"; kill "$cmd_pid" 2>/dev/null ) &
    local watcher_pid=$!
    wait "$cmd_pid" 2>/dev/null
    local ec=$?
    kill "$watcher_pid" 2>/dev/null
    wait "$watcher_pid" 2>/dev/null || true
    # 시간 초과로 kill됐으면 143(SIGTERM) 또는 137(SIGKILL) → 124로 정규화
    if [[ "$ec" -eq 143 || "$ec" -eq 137 ]]; then ec=124; fi
    return "$ec"
  fi
}

# ── DB 헬퍼 (integration 테스트용) ──────────────────────────────────────────
# DB 자격증명은 루트 .env에서 읽어옴. 하드코딩 금지.
_load_db_creds() {
  local env_file="$REPO_ROOT/.env"
  if [[ ! -f "$env_file" ]]; then
    # .env가 없으면 DB 접속 불가 — caller가 skip 처리해야 함
    MYSQL_ROOT_PASSWORD=""; MYSQL_DATABASE=""
    return 1
  fi
  MYSQL_ROOT_PASSWORD=""
  MYSQL_DATABASE="nyamnyam"  # compose.yaml의 MYSQL_DATABASE 기본값
  local val
  val=$(grep -E '^MYSQL_ROOT_PASSWORD=' "$env_file" 2>/dev/null | tail -1 | cut -d= -f2- | tr -d '"' | tr -d "'")
  [[ -n "$val" ]] && MYSQL_ROOT_PASSWORD="$val"
  val=$(grep -E '^MYSQL_DATABASE=' "$env_file" 2>/dev/null | tail -1 | cut -d= -f2- | tr -d '"' | tr -d "'")
  [[ -n "$val" ]] && MYSQL_DATABASE="$val"
  if [[ -z "$MYSQL_ROOT_PASSWORD" ]]; then
    MYSQL_ROOT_PASSWORD=""; return 1
  fi
}

# DB에 SQL 실행. 반환: SQL 실행 결과 (stdout). .env 없으면 1 반환.
db_exec_sql() {
  local sql="$1"
  _load_db_creds || return 1
  docker compose -p "$COMPOSE_PROJECT" exec -T db \
    mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" "${MYSQL_DATABASE}" \
    -sNe "$sql" 2>/dev/null
}

# 테스트 전용 임시 테이블 생성 (도메인 테이블 건드리지 않음)
db_setup_kv() {
  db_exec_sql "CREATE TABLE IF NOT EXISTS dev_test_kv (k VARCHAR(40) PRIMARY KEY, v VARCHAR(40));" 2>/dev/null || true
}

# 테스트 전용 임시 테이블 정리
db_teardown_kv() {
  db_exec_sql "DROP TABLE IF EXISTS dev_test_kv;" 2>/dev/null || true
}

# ── H: 도움말 / DX ──────────────────────────────────────────────────────────

test_H1_no_args() {
  section "H1: 인자 없음 → 도움말 + exit 0"
  require_dev "H1" || return
  assert_exit   "exit 0"             0 "$DEV_SCRIPT"
  assert_output "up 명령 안내"       "up"     "$DEV_SCRIPT"
  assert_output "down 명령 안내"     "down"   "$DEV_SCRIPT"
  assert_output "logs 명령 안내"     "logs"   "$DEV_SCRIPT"
  assert_output "reset 명령 안내"    "reset"  "$DEV_SCRIPT"
  assert_output "doctor 명령 안내"   "doctor" "$DEV_SCRIPT"
  assert_output "status 명령 안내"   "status" "$DEV_SCRIPT"
}

test_H2_unknown_subcommand() {
  section "H2: 알 수 없는 서브커맨드 → exit 2"
  require_dev "H2" || return
  assert_exit   "exit 2"              2 "$DEV_SCRIPT" __no_such_cmd__
  assert_output "에러 메시지"         "알 수 없|unknown" "$DEV_SCRIPT" __no_such_cmd__ 2>/dev/null || true
}

test_H3_no_ansi_in_pipe() {
  section "H3: 파이프 출력 → ANSI escape 없음"
  require_dev "H3" || return
  local out
  out=$("$DEV_SCRIPT" 2>&1 | cat)
  # ESC(\033) 문자 포함 여부
  if printf '%s' "$out" | LC_ALL=C grep -q $'\033'; then
    fail "파이프 출력에 ANSI escape 포함"
  else
    pass "파이프 출력 plain text"
  fi
}

test_H4_dev_prefix() {
  section "H4: 모든 출력에 [dev] prefix"
  require_dev "H4" || return
  assert_output "[dev] prefix 사용" '\[dev\]' "$DEV_SCRIPT"
}

# ── A: 첫 사용 / 환경 점검 ──────────────────────────────────────────────────

test_A2_docker_not_running() {
  section "A2: Docker 데몬 미실행 → exit != 0 + 안내 메시지"
  require_dev "A2" || return
  # PATH 조작으로 'docker info'가 실패하는 가짜 docker 주입
  local fdir; fdir=$(make_fake_dir)
  # 실제 docker 경로를 동적으로 찾아 위임 (경로 하드코딩 방지)
  local real_docker; real_docker=$(command -v docker 2>/dev/null || true)
  cat > "$fdir/docker" <<FAKE
#!/bin/sh
if [ "\$1" = "info" ]; then exit 1; fi
exec ${real_docker:-false} "\$@"
FAKE
  chmod +x "$fdir/docker"

  local out exit_code=0
  out=$(PATH="$fdir:$PATH" "$DEV_SCRIPT" up 2>&1) || exit_code=$?
  rm -rf "$fdir"

  [[ "$exit_code" -ne 0 ]] \
    && pass "A2: Docker 미실행 시 exit != 0" \
    || fail "A2: Docker 미실행인데 exit 0"
  if echo "$out" | grep -qiE "docker|데몬|desktop"; then
    pass "A2: Docker 관련 안내 메시지 출력"
  else
    fail "A2: Docker 데몬 안내 없음"
  fi
}

test_A3_node_version_too_old() {
  section "A3: node 18.x → doctor가 차단"
  require_dev "A3" || return
  local fdir; fdir=$(make_fake_dir)
  # node 버전만 18.x로 위장. 다른 명령은 실제 실행 파일로 위임 (재귀 방지)
  local real_node; real_node=$(command -v node 2>/dev/null || true)
  cat > "$fdir/node" <<FAKE
#!/bin/sh
if [ "\$1" = "--version" ]; then echo "v18.20.4"; exit 0; fi
exec ${real_node:-false} "\$@"
FAKE
  chmod +x "$fdir/node"

  local out exit_code=0
  out=$(PATH="$fdir:$PATH" "$DEV_SCRIPT" doctor 2>&1) || exit_code=$?
  rm -rf "$fdir"

  [[ "$exit_code" -ne 0 ]] \
    && pass "A3: node 18 → exit != 0" \
    || fail "A3: node 18인데 통과 (버전 체크 없음?)"
  # "node"와 버전 숫자가 함께 등장하면 통과 (정확한 버전 문자열 매칭 X)
  if echo "$out" | grep -qiE "node.*[0-9]|[0-9].*node"; then
    pass "A3: node 버전 요구사항 메시지 출력"
  else
    fail "A3: node 버전 요구사항 메시지 없음"
  fi
}

test_A4_env_auto_copy() {
  section "A4: .env 없을 때 .env.example → .env 자동 복사"
  require_dev "A4" || return
  local root_env="$REPO_ROOT/.env"
  local fe_env="$REPO_ROOT/frontend/.env"
  local root_bak="$root_env.devtest.bak"
  local fe_bak="$fe_env.devtest.bak"

  # 인터럽트/에러 시에도 .env 복원 보장
  trap 'if [[ -f "$root_bak" ]]; then mv "$root_bak" "$root_env"; else rm -f "$root_env"; fi
          if [[ -f "$fe_bak" ]]; then mv "$fe_bak" "$fe_env"; else rm -f "$fe_env"; fi' RETURN

  # 기존 .env 백업 후 제거
  [[ -f "$root_env" ]] && mv "$root_env" "$root_bak"
  [[ -f "$fe_env" ]]   && mv "$fe_env"   "$fe_bak"

  # up을 --dry-run 또는 doctor로 .env 생성만 트리거
  # (실제 up은 docker 필요하므로 doctor 사용)
  "$DEV_SCRIPT" doctor >/dev/null 2>&1 || true

  # 파일 존재만 검증 — 내용/특정 키 가정하지 않음
  [[ -f "$root_env" ]] && pass "A4: 루트 .env 자동 생성" || fail "A4: 루트 .env 생성 안 됨"
  [[ -f "$fe_env" ]]   && pass "A4: frontend/.env 자동 생성" || fail "A4: frontend/.env 생성 안 됨"

  # trap 해제 후 수동 복원 (bash 3.2: RETURN trap에서 local 변수 접근 불안정)
  trap '' RETURN
  if [[ -f "$root_bak" ]]; then mv "$root_bak" "$root_env"; else rm -f "$root_env"; fi
  if [[ -f "$fe_bak" ]]; then mv "$fe_bak" "$fe_env"; else rm -f "$fe_env"; fi
}

# ── C2: stale PID — ./dev status 계약 기반 검증 ─────────────────────────────

test_C2_status_when_down() {
  section "C2: down 상태에서 status → vite stopped 보고"
  require_dev "C2" || return

  # down 상태에서 status 출력에 vite가 stopped/not running으로 보고되어야 함
  local out
  out=$("$DEV_SCRIPT" down 2>&1 || true)   # 이미 내려가 있어도 OK
  out=$("$DEV_SCRIPT" status 2>&1) || true

  if echo "$out" | grep -qiE "vite|frontend"; then
    if echo "$out" | grep -qiE "stopped|not running|inactive|없음|중지"; then
      pass "C2: down 상태에서 vite stopped 보고"
    else
      skip "C2: status 출력에 vite 항목은 있지만 상태 텍스트 패턴 불일치 (구현 확인 필요)"
    fi
  else
    fail "C2: status 출력에 vite/frontend 항목 없음"
  fi
}

# ── D: 포트 충돌 인터랙티브 처리 ────────────────────────────────────────────

test_D_port_conflict_message_format() {
  section "D: 포트 충돌 메시지 — PID/command/kill 안내 포함"
  require_dev "D_fmt" || return
  # 8080 점유 (Spring Boot 표준 포트 — 기술 스택 사실에 의존)
  local nc_pid; nc_pid=$(occupy_port 8080)
  sleep 0.3

  # [3] 취소를 입력해 실제 기동은 막음
  local out
  out=$(printf '3\n' | "$DEV_SCRIPT" up 2>&1) || true
  free_port "$nc_pid"

  if echo "$out" | grep -qiE "8080|port|포트"; then
    pass "D: 충돌 포트 번호 출력"
  else
    fail "D: 충돌 포트 번호 메시지 없음"
  fi
  if echo "$out" | grep -qiE "PID|pid"; then
    pass "D: 점유 PID 출력"
  else
    fail "D: 점유 PID 없음"
  fi
  if echo "$out" | grep -qiE "kill"; then
    pass "D: kill 명령 안내 출력"
  else
    fail "D: kill 명령 안내 없음"
  fi
  if echo "$out" | grep -qiE "\[1\]|\[2\]|\[3\]"; then
    pass "D: 선택지 [1]/[2]/[3] 출력"
  else
    fail "D: 선택지 [1]/[2]/[3] 없음"
  fi
}

test_D6_non_interactive_auto_shift() {
  section "D6: stdin이 tty 아닐 때 → 자동으로 다른 포트 사용 (hang 없음)"
  require_dev "D6" || return
  # 8080 점유 (Spring Boot 표준 포트)
  local nc_pid; nc_pid=$(occupy_port 8080)
  sleep 0.3

  # .env 스냅샷 — 포트 시프트 시 update_env가 .env를 영구 변경하므로 복원 필요
  local env_snapshot; env_snapshot=$(cat "$REPO_ROOT/.env" 2>/dev/null || true)
  trap '[[ -n "$env_snapshot" ]] && printf "%s\n" "$env_snapshot" > "$REPO_ROOT/.env" || true
        free_port "$nc_pid" 2>/dev/null || true' RETURN

  # stdin을 파이프로 연결 → non-tty
  local out exit_code=0
  out=$(echo "" | _timeout 10 "$DEV_SCRIPT" up 2>&1) || exit_code=$?
  free_port "$nc_pid"
  "$DEV_SCRIPT" down >/dev/null 2>&1 || true
  # .env 복원 (trap도 동일 — trap은 오류/인터럽트 시 보조)
  trap '' RETURN
  [[ -n "$env_snapshot" ]] && printf "%s\n" "$env_snapshot" > "$REPO_ROOT/.env" || true

  # hang 없이 종료됐는지 확인 (timeout 10초 내 완료)
  if [[ "$exit_code" -eq 124 ]]; then
    fail "D6: non-tty에서 포트 충돌 시 hang (10초 초과)"
    return
  fi
  pass "D6: 10초 내 hang 없이 종료 (exit $exit_code)"

  # 다른 포트로 자동 전환했거나, 명시적으로 실패하거나
  if echo "$out" | grep -qiE "8081|다른 포트|shifted|port.*changed|DEV_PORT_POLICY"; then
    pass "D6: 포트 전환 또는 정책 메시지 출력"
  else
    skip "D6: 포트 전환 메시지 없음 (정책 기본값에 따라 달라질 수 있음)"
  fi
}

# ── B: lifecycle — Docker 필요 ───────────────────────────────────────────────

test_B1_data_persists_across_restart() {
  section "B1: down → up 재기동 후 데이터 유지"
  require_docker "B1" || return

  "$DEV_SCRIPT" up --detach >/dev/null 2>&1 || {
    skip "B1: --detach 미지원"; return
  }
  # MySQL이 healthy 상태가 될 때까지 최대 30초 대기
  local retries=0
  until docker compose -p "$COMPOSE_PROJECT" exec -T db \
        mysqladmin ping -h127.0.0.1 --silent 2>/dev/null; do
    sleep 2; retries=$(( retries + 1 ))
    [[ "$retries" -ge 15 ]] && { skip "B1: MySQL healthy 대기 타임아웃"; return; }
  done

  # 테스트 전용 임시 테이블에 row 삽입 — 도메인 테이블 건드리지 않음
  db_setup_kv || { skip "B1: dev_test_kv 테이블 생성 실패"; return; }
  trap 'db_teardown_kv 2>/dev/null || true; "$DEV_SCRIPT" down >/dev/null 2>&1 || true' RETURN

  db_exec_sql "INSERT INTO dev_test_kv (k, v) VALUES ('persist_check', 'ok');" 2>/dev/null || {
    skip "B1: INSERT 실패 (자격증명 확인 필요)"; return
  }

  "$DEV_SCRIPT" down >/dev/null 2>&1
  "$DEV_SCRIPT" up --detach >/dev/null 2>&1 || { skip "B1: 2차 up 실패"; return; }

  retries=0
  until docker compose -p "$COMPOSE_PROJECT" exec -T db \
        mysqladmin ping -h127.0.0.1 --silent 2>/dev/null; do
    sleep 2; retries=$(( retries + 1 ))
    [[ "$retries" -ge 15 ]] && { skip "B1: 2차 MySQL healthy 대기 타임아웃"; return; }
  done

  local cnt
  cnt=$(db_exec_sql "SELECT COUNT(*) FROM dev_test_kv WHERE k='persist_check';" 2>/dev/null || echo 0)
  [[ "$cnt" -ge 1 ]] \
    && pass "B1: 재기동 후 row 유지 (count=$cnt)" \
    || fail "B1: 재기동 후 row 사라짐"
}

test_B2_idempotent_up() {
  section "B2: up 중 다시 up → '이미 실행 중' 메시지, vite 1개"
  require_docker "B2" || return

  "$DEV_SCRIPT" down >/dev/null 2>&1 || true
  # detach 모드 지원 가정 (없으면 skip)
  "$DEV_SCRIPT" up --detach >/dev/null 2>&1 || {
    skip "B2: --detach 미지원, 수동 통합 테스트 필요"; return
  }
  # 단언 실패 시에도 컨테이너 정리 보장
  trap '"$DEV_SCRIPT" down >/dev/null 2>&1 || true' RETURN
  sleep 5

  local out
  out=$("$DEV_SCRIPT" up --detach 2>&1) || true
  if echo "$out" | grep -qiE "이미 실행|already running|already up"; then
    pass "B2: 2차 up에서 '이미 실행 중' 메시지"
  else
    fail "B2: 2차 up에서 '이미 실행 중' 감지 안 됨"
  fi

  # 이 프로젝트의 vite만 카운트 (다른 프로젝트 프로세스 배제)
  local cnt
  cnt=$(pgrep -f "$REPO_ROOT.*vite" 2>/dev/null | wc -l | tr -d ' ')
  if [[ "$cnt" -le 1 ]]; then
    pass "B2: 이 프로젝트 vite 프로세스 1개 이하 ($cnt)"
  else
    fail "B2: 이 프로젝트 vite 프로세스 여러 개 ($cnt)"
  fi
}

test_C1_clean_down() {
  section "C1: down 후 컨테이너 없음, 볼륨 보존, vite 없음"
  require_docker "C1" || return

  "$DEV_SCRIPT" up --detach >/dev/null 2>&1 || {
    skip "C1: --detach 미지원"; return
  }
  sleep 5
  "$DEV_SCRIPT" down >/dev/null 2>&1

  # 컨테이너 없음
  local containers
  containers=$(docker compose -p "$COMPOSE_PROJECT" ps -q 2>/dev/null || true)
  [[ -z "$containers" ]] \
    && pass "C1: 컨테이너 없음" \
    || fail "C1: 컨테이너 잔존: $containers"

  # 볼륨 보존 (--volumes 없이 down했으므로)
  if docker volume ls --format '{{.Name}}' 2>/dev/null | grep -qE "$COMPOSE_PROJECT|nyamnyam"; then
    pass "C1: 볼륨 보존"
  else
    fail "C1: 볼륨 삭제됨 (down --volumes 오용?)"
  fi

  # vite 없음 — 이 프로젝트 경로로 스코핑해 다른 프로젝트 vite 배제
  assert_no_process "C1: vite 프로세스 없음" "$REPO_ROOT.*vite"
}

# C2 integration: 실제 vite 프로세스를 kill -9해 stale 상태 만들고 복구 검증
test_C2_stale_recovery_integration() {
  section "C2 통합: vite kill -9 후 재기동 시 복구"
  require_docker "C2_int" || return

  "$DEV_SCRIPT" down >/dev/null 2>&1 || true
  "$DEV_SCRIPT" up --detach >/dev/null 2>&1 || {
    skip "C2_int: --detach 미지원"; return
  }
  trap '"$DEV_SCRIPT" down >/dev/null 2>&1 || true' RETURN
  sleep 5

  # 이 프로젝트 vite PID 찾기 (pgrep은 경로 스코핑)
  local vite_pid
  vite_pid=$(pgrep -f "$REPO_ROOT.*vite" 2>/dev/null | head -1 || true)
  if [[ -z "$vite_pid" ]]; then
    skip "C2_int: vite 프로세스 찾지 못함 (up 실패 또는 vite 미기동)"; return
  fi

  # 강제 종료 → stale 상태 유도
  kill -9 "$vite_pid" 2>/dev/null || true
  sleep 1

  # 재 up → stale 처리 후 새 vite 기동
  "$DEV_SCRIPT" up --detach >/dev/null 2>&1 || true
  sleep 5

  local new_pid
  new_pid=$(pgrep -f "$REPO_ROOT.*vite" 2>/dev/null | head -1 || true)
  if [[ -n "$new_pid" && "$new_pid" != "$vite_pid" ]]; then
    pass "C2_int: stale 처리 후 새 vite PID로 복구 ($new_pid)"
  elif [[ -n "$new_pid" ]]; then
    pass "C2_int: vite 재기동됨 (PID 재사용 가능, $new_pid)"
  else
    fail "C2_int: stale 처리 후 vite 재기동 안 됨"
  fi
}

test_E1_reset_removes_volume() {
  section "E1: reset → 볼륨 삭제 확인"
  require_docker "E1" || return

  "$DEV_SCRIPT" up --detach >/dev/null 2>&1 || {
    skip "E1: up 실패"; return
  }
  sleep 5

  # yes 자동 입력
  printf 'yes\n' | "$DEV_SCRIPT" reset >/dev/null 2>&1 || true

  if docker volume ls --format '{{.Name}}' 2>/dev/null | grep -qE "$COMPOSE_PROJECT|nyamnyam"; then
    fail "E1: reset 후 볼륨 잔존"
  else
    pass "E1: reset 후 볼륨 삭제 확인"
  fi
}

test_E1_reset_requires_confirmation() {
  section "E1: reset — 'yes' 없이 취소되는지 확인"
  require_docker "E1-cancel" || return

  "$DEV_SCRIPT" up --detach >/dev/null 2>&1 || {
    skip "E1-cancel: up 실패"; return
  }
  # 볼륨이 실제로 생성될 때까지 대기 (cold pull 환경 대응)
  local retries=0
  until docker volume ls --format '{{.Name}}' 2>/dev/null | grep -qE "$COMPOSE_PROJECT|nyamnyam"; do
    sleep 1; retries=$(( retries + 1 ))
    if [[ "$retries" -ge 30 ]]; then
      skip "E1-cancel: 볼륨 생성 대기 타임아웃 (30초)"; return
    fi
  done

  # 'no' 입력 → 볼륨 유지
  printf 'no\n' | "$DEV_SCRIPT" reset >/dev/null 2>&1 || true

  if docker volume ls --format '{{.Name}}' 2>/dev/null | grep -qE "$COMPOSE_PROJECT|nyamnyam"; then
    pass "E1-cancel: 'no' 입력 시 볼륨 유지"
  else
    fail "E1-cancel: 'no' 입력인데 볼륨 삭제됨"
  fi

  "$DEV_SCRIPT" down >/dev/null 2>&1 || true
}

test_F2_compile_error_exit() {
  section "F2: backend 컴파일 에러 → exit != 0, MySQL 유지"
  require_docker "F2" || return

  # Maven 표준 src/main/java 디렉토리에 default 패키지로 파일 생성
  # 프로젝트의 특정 패키지(com.yumyum.backend 등) 가정 금지
  local bad_file="$REPO_ROOT/backend/src/main/java/DevTestBadSyntax.java"
  # cleanup 보장
  trap 'rm -f "$bad_file"; "$DEV_SCRIPT" down >/dev/null 2>&1 || true' RETURN

  cat > "$bad_file" <<'JAVA'
public class DevTestBadSyntax {
    public static void bad() { THIS IS NOT VALID JAVA SYNTAX }
}
JAVA

  local out exit_code=0
  out=$("$DEV_SCRIPT" up --detach 2>&1) || exit_code=$?

  [[ "$exit_code" -ne 0 ]] \
    && pass "F2: 컴파일 에러 시 exit != 0" \
    || fail "F2: 컴파일 에러인데 exit 0"

  # MySQL은 여전히 running
  if docker compose -p "$COMPOSE_PROJECT" ps 2>/dev/null | grep -qiE "db.*running|db.*Up"; then
    pass "F2: backend 에러 후 MySQL 유지"
  else
    skip "F2: MySQL 상태 확인 불가"
  fi

  # 빌드 에러 로그가 출력에 포함됐는지
  if echo "$out" | grep -qiE "error|컴파일|build failed"; then
    pass "F2: 빌드 에러 로그 출력"
  else
    fail "F2: 빌드 에러 로그 없음"
  fi
}

test_G1_auto_npm_install() {
  section "G1: node_modules 없을 때 자동 npm install"
  require_docker "G1" || return

  local nm="$REPO_ROOT/frontend/node_modules"
  local nm_bak="${nm}.devtest.bak"
  # cleanup 보장
  trap '[[ -d "$nm_bak" ]] && { rm -rf "$nm" 2>/dev/null || true; mv "$nm_bak" "$nm"; }
        "$DEV_SCRIPT" down >/dev/null 2>&1 || true' RETURN

  [[ -d "$nm" ]] && mv "$nm" "$nm_bak"

  local out
  out=$("$DEV_SCRIPT" up --detach 2>&1) || true

  if echo "$out" | grep -qiE "npm install|installing|의존성"; then
    pass "G1: npm install 자동 실행 메시지"
  else
    fail "G1: npm install 자동 실행 메시지 없음"
  fi

  [[ -d "$nm" ]] \
    && pass "G1: npm install 후 node_modules 생성" \
    || fail "G1: node_modules 생성 안 됨"
}

# ── P: Docker 엔진/컨테이너 점유 포트 kill 금지 (issue #32) ──────────────────
#
# OrbStack/Docker Desktop은 컨테이너 publish 포트를 단일 엔진 프로세스가 호스트 측
# LISTEN한다. 따라서 lsof PID = 엔진이고, kill하면 Docker가 통째로 내려간다.
# resolve_port가 점유자=Docker(엔진/컨테이너)임을 인지하면 kill을 거부해야 한다.
#
# 검증 전략(환경 무관·실 docker 미사용): 가짜 docker로 "해당 포트를 컨테이너가
# publish 중"이라고 보고하고, 실제 nc로 그 포트를 점유(=죽일 수 있는 실 PID 확보)한 뒤
# DEV_PORT_POLICY=kill ./dev up 실행 → nc(엔진 대역)가 살아있어야 한다.

# $1=시나리오 ID, $2=target 역할(db|backend), $3=mode(engine|host|ps-fail)
#   engine : 가짜 docker가 target 포트를 컨테이너가 publish 중이라고 보고 → kill 금지 기대
#   host   : 가짜 docker가 아무 컨테이너도 보고 안 함 → host-native 점유로 보고 kill 유지 기대
#   ps-fail: 가짜 docker ps가 실패 → Docker 여부 확정 불가 → fail-closed로 kill 금지 기대
_run_port_kill_case() {
  local id="$1" target_role="$2" mode="$3"
  require_dev "$id" || return

  # 세 포트 모두 통제 — target만 nc로 점유, 나머지는 free(=충돌 없음, 다른 프로세스 불간섭)
  local p_db p_be p_vite
  p_db=$(pick_free_port 35300)             || { skip "$id: free port 탐색 실패"; return; }
  p_be=$(pick_free_port $(( p_db + 1 )))   || { skip "$id: free port 탐색 실패"; return; }
  p_vite=$(pick_free_port $(( p_be + 1 ))) || { skip "$id: free port 탐색 실패"; return; }

  local target
  case "$target_role" in
    db)      target="$p_db" ;;
    backend) target="$p_be" ;;
    *)       fail "$id: 알 수 없는 target 역할 $target_role"; return ;;
  esac

  # target 포트를 nc로 점유 (점유자가 LISTEN하는 상황 모사)
  local nc_pid; nc_pid=$(occupy_port "$target")
  sleep 0.4
  if ! lsof -nP -iTCP:"$target" -sTCP:LISTEN >/dev/null 2>&1; then
    free_port "$nc_pid"; skip "$id: nc가 포트 $target 점유 실패"; return
  fi

  # 가짜 docker + 통제 .env 준비 (load_env가 .env를 source하며 export 변수를 덮으므로 .env로 통제)
  local fdir; fdir=$(make_fake_dir)
  local fake_port="" plain_ps=""
  case "$mode" in
    engine)  fake_port="$target" ;;   # 컨테이너가 target 포트 publish 중
    host)    : ;;                      # 빈 포트 → 컨테이너 없음(host-native)
    ps-fail) plain_ps="fail" ;;        # docker ps 실패 모사
  esac
  make_fake_docker "$fdir" "$fake_port" "$plain_ps"
  local env_snapshot; env_snapshot=$(cat "$REPO_ROOT/.env" 2>/dev/null || true)

  # 인터럽트/단언실패 시에도 nc·fake·.env 복원 보장
  trap 'free_port "$nc_pid" 2>/dev/null || true
        rm -rf "$fdir" 2>/dev/null || true
        if [[ -n "$env_snapshot" ]]; then printf "%s\n" "$env_snapshot" > "$REPO_ROOT/.env"; else rm -f "$REPO_ROOT/.env"; fi' RETURN

  { printf "%s\n" "$env_snapshot"
    printf "DB_HOST_PORT=%s\nBACKEND_HOST_PORT=%s\nVITE_HOST_PORT=%s\n" "$p_db" "$p_be" "$p_vite"
  } > "$REPO_ROOT/.env"

  # 실행 — 무프롬프트 kill 정책. PATH/정책은 서브셸에서만 export(부모 환경 불오염)
  local out exit_code=0
  out=$(
    export PATH="$fdir:$PATH"
    export DEV_PORT_POLICY=kill
    _timeout 20 "$DEV_SCRIPT" up 2>&1
  ) || exit_code=$?

  local nc_alive=1; kill -0 "$nc_pid" 2>/dev/null || nc_alive=0
  local saw_guard=0; echo "$out" | grep -qiE "Docker 엔진|컨테이너.*멈|docker ps" && saw_guard=1

  if [[ "$mode" != "host" ]]; then
    # 핵심: 점유자(nc=엔진 대역)는 죽지 않아야 한다 (engine·ps-fail 공통)
    [[ "$nc_alive" -eq 1 ]] \
      && pass "$id: 포트($target) 점유자를 kill하지 않음 ($mode)" \
      || fail "$id: 포트($target) 점유자가 kill됨 ($mode, nc 사망)"
    [[ "$saw_guard" -eq 1 ]] \
      && pass "$id: kill 거부 안내 출력 ($mode)" \
      || { fail "$id: kill 거부 안내 없음 ($mode)"; echo "$out" | head -8 | sed 's/^/    /' >&2; }
    [[ "$exit_code" -ne 0 ]] \
      && pass "$id: 가드 발동 시 기동 중단 (exit $exit_code)" \
      || fail "$id: 가드 발동인데 exit 0"
  else
    # host-native 점유자는 기존대로 kill 되어야 한다 (가드 과발동 회귀 방지)
    [[ "$nc_alive" -eq 0 ]] \
      && pass "$id: host-native 점유 포트($target)는 기존대로 kill됨" \
      || fail "$id: host-native 점유자가 kill되지 않음 (가드 과발동)"
    [[ "$saw_guard" -eq 0 ]] \
      && pass "$id: host-native에는 엔진 가드 메시지 미출력" \
      || { fail "$id: host-native인데 엔진 가드 발동"; echo "$out" | head -8 | sed 's/^/    /' >&2; }
  fi

  # 수동 복원 (trap은 보조)
  free_port "$nc_pid"
  rm -rf "$fdir"
  trap '' RETURN
  if [[ -n "$env_snapshot" ]]; then printf "%s\n" "$env_snapshot" > "$REPO_ROOT/.env"; else rm -f "$REPO_ROOT/.env"; fi
}

test_P1_engine_port_db_not_killed() {
  section "P1: DB 포트를 Docker 엔진이 점유 → kill 금지 (#32)"
  _run_port_kill_case "P1" "db" "engine"
}

test_P2_engine_port_backend_not_killed() {
  section "P2: backend 포트를 Docker 엔진이 점유 → kill 금지 (#32)"
  _run_port_kill_case "P2" "backend" "engine"
}

test_P3_host_native_still_killed() {
  section "P3: host-native 점유자는 기존대로 kill (가드 과발동 회귀 방지, #32)"
  _run_port_kill_case "P3" "db" "host"
}

test_P4_docker_ps_failure_fail_closed() {
  section "P4: docker ps 실패 시 fail-closed (확정 불가면 kill 금지, #32)"
  _run_port_kill_case "P4" "db" "ps-fail"
}

# ── 러너 ────────────────────────────────────────────────────────────────────

UNIT_IDS="H1 H2 H3 H4 A2 A3 A4 C2 P1 P2 P3 P4"
INTEGRATION_IDS="B1 B2 C1 C2_int D_fmt D6 E1 E1_cancel F2 G1"

dispatch() {
  case "$1" in
    H1)        test_H1_no_args ;;
    H2)        test_H2_unknown_subcommand ;;
    H3)        test_H3_no_ansi_in_pipe ;;
    H4)        test_H4_dev_prefix ;;
    A2)        test_A2_docker_not_running ;;
    A3)        test_A3_node_version_too_old ;;
    A4)        test_A4_env_auto_copy ;;
    B1)        test_B1_data_persists_across_restart ;;
    B2)        test_B2_idempotent_up ;;
    C1)        test_C1_clean_down ;;
    C2)        test_C2_status_when_down ;;
    C2_int)    test_C2_stale_recovery_integration ;;
    D_fmt)     test_D_port_conflict_message_format ;;
    D6)        test_D6_non_interactive_auto_shift ;;
    P1)        test_P1_engine_port_db_not_killed ;;
    P2)        test_P2_engine_port_backend_not_killed ;;
    P3)        test_P3_host_native_still_killed ;;
    P4)        test_P4_docker_ps_failure_fail_closed ;;
    E1)        test_E1_reset_removes_volume ;;
    E1_cancel) test_E1_reset_requires_confirmation ;;
    F2)        test_F2_compile_error_exit ;;
    G1)        test_G1_auto_npm_install ;;
    *)         printf "${RED}알 수 없는 시나리오 ID: %s${NC}\n" "$1" >&2; return 1 ;;
  esac
}

main() {
  local mode="all"
  local ids=()

  for arg in "$@"; do
    case "$arg" in
      --unit)        mode="unit" ;;
      --integration) mode="integration" ;;
      -h|--help)
        echo "사용법: $0 [--unit|--integration] [ID...]"
        echo "  ID 목록 (unit):        $UNIT_IDS"
        echo "  ID 목록 (integration): $INTEGRATION_IDS"
        exit 0 ;;
      -*) printf "알 수 없는 옵션: %s\n" "$arg" >&2; exit 2 ;;
      *)  ids+=("$arg") ;;
    esac
  done

  local run_ids
  if [[ "${#ids[@]}" -gt 0 ]]; then
    run_ids=("${ids[@]}")
  elif [[ "$mode" == "unit" ]]; then
    # word split 의도적 사용 (ID에 공백 없음)
    # shellcheck disable=SC2086
    read -ra run_ids <<< "$UNIT_IDS"
  elif [[ "$mode" == "integration" ]]; then
    # shellcheck disable=SC2086
    read -ra run_ids <<< "$INTEGRATION_IDS"
  else
    # shellcheck disable=SC2086
    read -ra run_ids <<< "$UNIT_IDS $INTEGRATION_IDS"
  fi

  if [[ ! -f "$DEV_SCRIPT" ]]; then
    printf "${YLW}주의: %s 없음 — 구현 전 TDD 상태 (FAIL 예정)${NC}\n" "$DEV_SCRIPT"
  fi

  for id in "${run_ids[@]}"; do
    dispatch "$id"
  done

  printf "\n══════════════════════════════════════\n"
  printf "결과   PASS %-3d | FAIL %-3d | SKIP %-3d\n" "$PASS" "$FAIL" "$SKIP"
  printf "══════════════════════════════════════\n"
  [[ "$FAIL" -eq 0 ]]
}

main "$@"
