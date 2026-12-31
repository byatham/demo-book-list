#!/usr/bin/env bash
# Spring Boot endpoint smoke/health validation for the uploaded java.zip project.
# Default mode checks normal/read-only endpoints plus a few small, bounded checks.
# Optional modes: --sre-lab (requires profile sre-lab and sre.lab.enabled=true)
#                 --include-load (runs short CPU/GC/DB/thread pressure tests)
#                 --include-errors (calls endpoints that intentionally return 4xx/5xx)

set -u

BASE_URL="${BASE_URL:-http://localhost:8080}"
CONNECT_TIMEOUT="${CONNECT_TIMEOUT:-3}"
MAX_TIME="${MAX_TIME:-15}"
SRE_LAB=false
INCLUDE_LOAD=false
INCLUDE_ERRORS=false

for arg in "$@"; do
  case "$arg" in
    --sre-lab) SRE_LAB=true ;;
    --include-load) INCLUDE_LOAD=true ;;
    --include-errors) INCLUDE_ERRORS=true ;;
    -h|--help)
      echo "Usage: BASE_URL=http://localhost:8082 $0 [--sre-lab] [--include-load] [--include-errors]"
      exit 0
      ;;
    *) echo "Unknown option: $arg" >&2; exit 2 ;;
  esac
done

STAMP="$(date '+%Y%m%d-%H%M%S')"
REPORT="endpoint-health-${STAMP}.csv"
BODY_FILE="$(mktemp)"
trap 'rm -f "$BODY_FILE"' EXIT

TOTAL=0
PASSED=0
FAILED=0
SKIPPED=0

printf 'timestamp,method,path,expected_status,actual_status,result,duration_seconds\n' > "$REPORT"

check() {
  local method="$1" path="$2" expected="$3" data="${4:-}" content_type="${5:-application/json}" extra_header="${6:-}"
  local status duration result now
  TOTAL=$((TOTAL + 1))
  : > "$BODY_FILE"

  local -a args
  args=(-sS -o "$BODY_FILE" -w '%{http_code} %{time_total}' --connect-timeout "$CONNECT_TIMEOUT" --max-time "$MAX_TIME" -X "$method")
  if [[ -n "$data" ]]; then
    args+=(-H "Content-Type: $content_type" --data "$data")
  fi
  if [[ -n "$extra_header" ]]; then args+=(-H "$extra_header"); fi

  local output
  output="$(curl "${args[@]}" "${BASE_URL}${path}" 2>/dev/null)" || output="000 0"
  status="${output%% *}"
  duration="${output#* }"

  if [[ "$status" == "$expected" ]]; then
    result="PASS"; PASSED=$((PASSED + 1))
  else
    result="FAIL"; FAILED=$((FAILED + 1))
  fi

  now="$(date '+%Y-%m-%d %H:%M:%S')"
  printf '%s,%s,"%s",%s,%s,%s,%s\n' "$now" "$method" "$path" "$expected" "$status" "$result" "$duration" >> "$REPORT"
  printf '%-5s %-38s expected=%-3s actual=%-3s time=%ss\n' "$result" "$path" "$expected" "$status" "$duration"
  if [[ "$result" == "FAIL" ]]; then
    printf '       response: '
    head -c 240 "$BODY_FILE" | tr '\n' ' '
    printf '\n'
  fi
}

skip() { SKIPPED=$((SKIPPED + 1)); printf 'SKIP  %-38s %s\n' "$1" "$2"; }

printf '\nSpring Boot endpoint validation\nBase URL: %s\nReport:   %s\n\n' "$BASE_URL" "$REPORT"

# First verify that the application is reachable. Actuator may be disabled in some profiles.
check GET /actuator/health 200

# BookController. Add a book first so GET /book/1 has a record in this in-memory list.
check POST /book/save 200 '{"id":901,"name":"Endpoint smoke-test book","authorName":"SRE Lab"}'
check GET /book/all 200
check GET /book/1 200

# Dashboard and JSON endpoints.
check GET /api/dashboard 200
check GET /api/json/read 200

# SRE metrics/status endpoints (read-only).
check GET /sre/gc/heap 200
check GET /api/sre/hikari/status 200
check GET /api/sre/db-pool/status 200
check GET /api/connection/status 200
check GET /api/memory/leakCount 200
check GET /api/thread/count 200
check GET /api/sre/memory/status 200
check GET /api/sre/leaks/status 200

# REST practice endpoints. User data is in-memory and the POST creates one test user.
check GET /api/practice/users 200
check POST /api/practice/users 201 '{"name":"Endpoint Smoke Test","email":"endpoint-smoke@example.test","city":"Hyderabad"}'
created_user_id="$(sed -n 's/.*"id"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' "$BODY_FILE" | head -n 1)"
if [[ -n "$created_user_id" ]]; then
  check GET "/api/practice/users/${created_user_id}" 200
  check PUT "/api/practice/users/${created_user_id}" 200 '{"name":"Updated Smoke User","email":"updated-smoke@example.test","city":"Hyderabad"}'
  check PATCH "/api/practice/users/${created_user_id}" 200 '{"city":"Secunderabad"}'
  check DELETE "/api/practice/users/${created_user_id}" 204
  check GET "/api/practice/users/${created_user_id}" 404
else
  skip '/api/practice/users/{id} CRUD' 'could not read created user ID from POST response'
fi
check GET '/api/practice/users/page?page=0&size=5' 200
check GET '/api/practice/users/cursor?afterId=0&limit=5' 200
check GET /api/practice/cache 200
check GET /api/practice/correlation 200 '' application/json 'X-Correlation-ID: endpoint-smoke-001'
check GET /api/practice/content 200 '' application/json 'Accept: application/json'
check GET /api/practice/content 200 '' application/json 'Accept: text/plain'
check GET /api/practice/v1/info 200
check GET /api/practice/v2/info 200
check GET '/api/practice/timeout?delayMs=10' 200
check GET '/api/practice/retry?failCount=1&maxAttempts=2' 200
check GET '/api/practice/circuit-breaker?fail=false' 200
check POST /api/practice/payments 201 '{"amount":10.50}' application/json 'Idempotency-Key: endpoint-smoke-payment-001'
check POST /api/practice/payments 200 '{"amount":10.50}' application/json 'Idempotency-Key: endpoint-smoke-payment-001'
check PUT /api/practice/resources/1 200 '{"name":"Smoke-test resource"}' application/json 'If-Match: "v1"'
check GET /api/practice/resources/1 200
check POST /api/practice/jobs 202

# Student endpoints: GETs are read-only. /load and POST create database records, so omitted.
check GET /api/students 200
check GET /api/students/count 200

# Upstream test endpoints: these depend on the UpstreamService configuration.
check GET /api/upstream/success 200

# Resilience endpoint with fail=false should exercise the successful path.
check GET /api/sre/resilience/execute 200

# Error endpoints deliberately produce non-2xx responses. Run only when requested.
if [[ "$INCLUDE_ERRORS" == true ]]; then
  for spec in '400:400' '401:401' '403:403' '404:404' '405:405' '408:408' '409:409' '415:415' '422:422' '429:429' '500:500' '502:502' '503:503' '504:504'; do
    path="${spec%%:*}"; expected="${spec##*:}"
    check GET "/api/errors/${path}" "$expected"
  done
  check GET /api/errors/null-pointer 500
  check GET /api/errors/arithmetic 500
  check GET /api/errors/runtime 500
  check GET /api/errors/illegal-argument 500
  check GET /api/dashboard/null 500
  check GET /api/practice/errors/400 400
  check GET /api/practice/errors/401 401
  check GET /api/practice/errors/403 403
  check GET /api/practice/errors/404 404
  check GET /api/practice/errors/500 500
  check GET /sre/error/500 500
  check GET /sre/error/404 404
  check GET /sre/error/exception 500
else
  skip '/api/errors/* and simulated failures' 'rerun with --include-errors; these intentionally return 4xx/5xx'
fi

# Optional bounded load checks. Do not run these against production.
if [[ "$INCLUDE_LOAD" == true ]]; then
  check GET '/sre/cpu/spike?seconds=2' 200
  check GET '/sre/gc/allocate?mb=4' 200
  check GET '/api/test/slow-query?seconds=1' 200
  check GET '/api/test/hold-connection?seconds=1' 200
  check GET '/api/sre/hikari/hold?seconds=1' 200
  check GET '/api/sre/db-pool/hold?seconds=1' 200
  check GET '/sre/api/slow?delayMs=100' 200
  check GET '/sre/threads/hold?durationMs=100' 200
else
  skip 'CPU/GC/slow-query/connection-hold' 'rerun with --include-load in an isolated test environment'
fi

# SRE-lab profile endpoints are disabled unless both profile and property are enabled.
if [[ "$SRE_LAB" == true ]]; then
  check GET /sre/memory/status 200
  check GET /sre/logs/generate 200
  # Deliberately retained memory is allocated and then released in the same run.
  check POST '/sre/memory/pressure?mb=2' 200
  check POST /sre/memory/release 200
  check POST '/sre/cpu/spike?seconds=1' 200
else
  skip '/sre-lab profile endpoints' 'requires --sre-lab and application profile/property configuration'
fi

printf '\nSummary: total=%d passed=%d failed=%d skipped=%d\n' "$TOTAL" "$PASSED" "$FAILED" "$SKIPPED"
printf 'CSV report: %s/%s\n' "$PWD" "$REPORT"

if [[ "$FAILED" -gt 0 ]]; then exit 1; else exit 0; fi
