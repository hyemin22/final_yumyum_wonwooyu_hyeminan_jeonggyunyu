#Requires -Version 5.1
# dev.ps1 — 냠냠 Windows dev 환경 관리 스크립트
# 전제: Docker Desktop 설치 및 실행 (호스트에 Node.js / JDK 불필요)
# 실행: powershell -ExecutionPolicy Bypass -File .\dev.ps1 up
$ErrorActionPreference = 'Stop'
$Root = $PSScriptRoot
Set-Location $Root

# ── 출력 헬퍼 ───────────────────────────────────────────────────────────────
function Write-DevLog  { param([string]$msg) Write-Host "[dev] $msg" }

# ── compose 래퍼 (항상 두 파일 병합) ────────────────────────────────────────
function Invoke-Compose {
    docker compose -p nyamnyam-dev `
        -f "$Root\compose.yaml" `
        -f "$Root\compose.windows.yaml" `
        @args
}

# ── .env 파서 ────────────────────────────────────────────────────────────────
# docker compose가 루트 .env를 자동 substitution하므로 export 불필요.
# GMS 경고 + URL 배너 표시용으로만 사용.
function Read-DotEnv {
    param([string]$path)
    $h = @{}
    if (-not (Test-Path $path)) { return $h }
    foreach ($line in Get-Content $path) {
        if ($line -match '^\s*#')                                      { continue }
        if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
            $h[$Matches[1]] = $Matches[2].Trim().Trim('"')
        }
    }
    return $h
}

# ── seed ─────────────────────────────────────────────────────────────────────
# 순서 중요: seed-demo가 recipe.source_url / food.food_code를 서브셀렉트로 참조.
# stdin 리다이렉트: PowerShell에 `< file` 없음. Get-Content | docker는 $OutputEncoding으로
# 재인코딩되어 한글 UTF-8 파일 손상. cmd /c에 raw 바이트 리다이렉트를 위임.
function Invoke-Seed {
    $state = (Invoke-Compose ps --format '{{.State}}' db 2>$null) | Select-Object -First 1
    if ($state -ne 'running') {
        Write-Error '[dev] 오류: db 컨테이너가 실행 중이지 않습니다. 먼저: .\dev.ps1 up'
        return
    }

    $e  = Read-DotEnv "$Root\.env"
    $pw = if ($e['MYSQL_ROOT_PASSWORD']) { $e['MYSQL_ROOT_PASSWORD'] } else { '' }
    $db = if ($e['MYSQL_DATABASE'])      { $e['MYSQL_DATABASE'] }      else { 'nyamnyam' }

    $seedFiles = @(
        'backend\src\main\resources\db\seed-foods-full.sql',
        'db\seed-dev.sql',
        'db\seed-foods.sql',
        'db\seed-demo.sql'
    )

    # 문자열이 'docker'로 시작 → cmd가 따옴표 안 벗김, 경로 부분만 인용
    $composeCmd = "docker compose -p nyamnyam-dev -f `"$Root\compose.yaml`" -f `"$Root\compose.windows.yaml`""

    foreach ($f in $seedFiles) {
        $path = Join-Path $Root $f
        if (-not (Test-Path $path)) {
            Write-DevLog "시드 파일 없음(건너뜀): $f"
            continue
        }
        Write-DevLog "시드 주입 중 (멱등): $f ..."
        $cmdLine = "$composeCmd exec -T -e MYSQL_PWD=$pw db mysql --default-character-set=utf8mb4 -uroot $db < `"$path`""
        & cmd.exe /c $cmdLine
        if ($LASTEXITCODE -ne 0) {
            Write-Error "[dev] 오류: 실패: $f"
            Write-DevLog '  이후 시드는 앞 시드(recipe·food)에 의존 — 중단합니다(FK 연쇄 에러 방지).'
            Write-DevLog '  해결: .\dev.ps1 reset 후 .\dev.ps1 up'
            return
        }
        Write-DevLog "  완료: $f"
    }
    Write-DevLog '시드 주입 완료.'
}

# ── up ───────────────────────────────────────────────────────────────────────
function Invoke-Up {
    # 1. Docker Desktop 실행 확인
    docker info *> $null
    if ($LASTEXITCODE -ne 0) {
        Write-Error '[dev] 오류: Docker Desktop이 실행 중이지 않습니다. Docker Desktop을 먼저 실행하세요.'
        exit 1
    }

    # 2. .env 자동 생성 (bash ensure_env 미러, dev:76-95)
    if (-not (Test-Path "$Root\.env")) {
        if (-not (Test-Path "$Root\.env.example")) {
            Write-Error '[dev] 오류: .env.example을 찾을 수 없습니다.'
            exit 1
        }
        Copy-Item "$Root\.env.example" "$Root\.env"
        Write-Warning '[dev] .env가 없어 .env.example에서 복사했습니다. (운영용 아님)'
    }
    if (-not (Test-Path "$Root\frontend\.env")) {
        if (Test-Path "$Root\frontend\.env.example") {
            Copy-Item "$Root\frontend\.env.example" "$Root\frontend\.env"
            Write-DevLog 'frontend/.env를 .env.example에서 복사했습니다.'
        } else {
            'VITE_API_BASE_URL=http://localhost:8080' | Set-Content "$Root\frontend\.env"
            Write-DevLog 'frontend/.env 기본값으로 생성했습니다.'
        }
    }

    # 3. GMS 키 미설정 경고 (비차단 — AI 기능만 비동작)
    $envv = Read-DotEnv "$Root\.env"
    if (-not $envv['GMS_API_KEY']) {
        Write-Warning '[dev] AI 기능 비활성(GMS_API_KEY 미설정) — .env에 키 입력 시 활성화'
    }

    # 4. compose up (db healthy + 전 컨테이너 기동까지 대기)
    Write-DevLog 'DB + backend + frontend 기동 중 (처음 빌드 시 수분 소요)...'
    Invoke-Compose up --build --wait
    if ($LASTEXITCODE -ne 0) {
        Write-Error '[dev] 오류: 컨테이너 기동 실패.'
        Write-DevLog '최근 backend 로그:'
        Invoke-Compose logs --tail=50 backend
        Write-DevLog '포트 충돌이면 .env의 *_HOST_PORT 값을 바꾼 뒤 다시 시도하세요.'
        Write-DevLog '흔한 원인: 로컬 MySQL(3306), 다른 서비스(8080).'
        exit 1
    }
    Write-DevLog 'DB + backend + frontend 컨테이너 기동 완료.'

    # 5. dev 시드 주입 (멱등)
    Invoke-Seed

    # 6. backend TCP 준비확인 폴링
    # compose --wait는 Spring 부팅 완료를 보장 못 함 (backend에 healthcheck 없음).
    $be = if ($envv['BACKEND_HOST_PORT']) { $envv['BACKEND_HOST_PORT'] } else { '8080' }
    Write-DevLog 'backend 준비 확인 중...'
    for ($i = 0; $i -lt 60; $i++) {
        try {
            $tcp = New-Object System.Net.Sockets.TcpClient
            $tcp.Connect('localhost', [int]$be)
            $tcp.Close()
            break
        } catch {
            Start-Sleep -Seconds 2
        }
    }

    # 7. 서비스 URL 출력
    $fe = if ($envv['VITE_HOST_PORT'])  { $envv['VITE_HOST_PORT'] }  else { '5173' }
    $dp = if ($envv['DB_HOST_PORT'])    { $envv['DB_HOST_PORT'] }    else { '3306' }
    $dn = if ($envv['MYSQL_DATABASE']) { $envv['MYSQL_DATABASE'] } else { 'nyamnyam' }
    Write-Host ''
    Write-Host '=========================================='
    Write-Host "  Frontend  : http://localhost:$fe"
    Write-Host "  Backend   : http://localhost:$be"
    Write-Host "  MySQL     : mysql://localhost:$dp/$dn"
    Write-Host '  Mailpit   : http://localhost:8025'
    Write-Host '=========================================='
}

# ── help ─────────────────────────────────────────────────────────────────────
function Show-Help {
    Write-Host ''
    Write-Host '[dev] 냠냠 Windows dev 환경 관리 스크립트'
    Write-Host ''
    Write-Host '  .\dev.ps1 up           DB + backend + frontend 컨테이너 기동 + 시드 주입'
    Write-Host '  .\dev.ps1 down         모든 서비스 종료 (볼륨 보존)'
    Write-Host '  .\dev.ps1 reset        DB + 프론트 node_modules 볼륨 삭제 (확인 필요)'
    Write-Host '  .\dev.ps1 seed         dev 시드 주입 (멱등, up 시 자동 실행)'
    Write-Host '  .\dev.ps1 status       각 서비스 상태 출력'
    Write-Host '  .\dev.ps1 logs [svc]   로그 follow (svc: db|backend|frontend)'
    Write-Host ''
    Write-Host '  실행: powershell -ExecutionPolicy Bypass -File .\dev.ps1 up'
    Write-Host '  포트: MySQL 3306 / Spring Boot 8080 / Vue 5173 / Mailpit UI 8025'
    Write-Host ''
}

# ── 진입점 ───────────────────────────────────────────────────────────────────
$cmd = if ($args.Count -gt 0) { $args[0] } else { 'help' }
switch ($cmd) {
    'up'    { Invoke-Up }
    'down'  { Invoke-Compose down }
    'reset' {
        Write-Warning '[dev] MySQL 볼륨과 frontend_node_modules를 삭제합니다. 모든 데이터가 사라집니다.'
        $ans = Read-Host '[dev] 계속하려면 yes를 입력하세요'
        if ($ans -ne 'yes') { Write-DevLog '취소했습니다.'; exit 0 }
        Invoke-Compose down -v
        Write-DevLog "볼륨 삭제 완료. 다음 'up' 시 스키마가 재적용됩니다."
    }
    'seed'  { Invoke-Seed }
    'status'{ Invoke-Compose ps }
    'logs'  {
        $svc = if ($args.Count -gt 1) { $args[1] } else { $null }
        if ($svc) { Invoke-Compose logs --tail=200 -f $svc }
        else      { Invoke-Compose logs --tail=200 -f }
    }
    default { Show-Help }
}
