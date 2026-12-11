# restore-neon.ps1 - nap lai mot ban sao luu trong backups/ len Postgres tu xa (Neon).
#
# Xoa TOAN BO du lieu dang co tren database do roi nap ban sao luu, trong MOT transaction:
# loi o bat ky buoc nao thi database giu nguyen nhu cu. Truoc khi xoa, tu luu mot ban du phong
# vao backups/neon-before-<gio>.dump.
#
#   powershell -ExecutionPolicy Bypass -File scripts\demo-capstone2\restore-neon.ps1
#
# Script hoi chuoi ket noi (nhap an, khong ghi ra file hay dong lenh). Xong thi restart service
# tren Render: ket noi cu cua backend con tro toi cac bang da bi xoa.
param(
    [string]$Name = 'vietwood-crossplant-before-video-2026-12-07',
    [string]$PgBin = 'C:\Program Files\PostgreSQL\16\bin',
    [string]$SslMode = 'require'
)
$ErrorActionPreference = 'Stop'
$backups = Join-Path $PSScriptRoot 'backups'
$dump = Join-Path $backups "$Name.dump"
if (-not (Test-Path $dump)) { throw "Khong thay file: $dump" }
$psql = Join-Path $PgBin 'psql.exe'

$secure = Read-Host 'Dan chuoi ket noi Neon (postgresql://...), chu se bi an' -AsSecureString
$url = (New-Object System.Net.NetworkCredential('', $secure)).Password
if ($url -notmatch 'postgres(ql)?://[^\s''"]+') { throw 'Chuoi ket noi phai co dang postgresql://user:pass@host/db' }
$uri = [Uri]$Matches[0]
$user, $pass = $uri.UserInfo -split ':', 2
$env:PGHOST = $uri.Host -replace '-pooler\.', '.'
$env:PGPORT = if ($uri.Port -gt 0) { $uri.Port } else { 5432 }
$env:PGUSER = [Uri]::UnescapeDataString($user)
$env:PGPASSWORD = [Uri]::UnescapeDataString($pass)
$env:PGDATABASE = $uri.AbsolutePath.Trim('/')
$env:PGSSLMODE = $SslMode
$env:PGCLIENTENCODING = 'UTF8'

function Invoke-Sql([string]$Sql) {
    $out = & $psql -X -A -t -q -v ON_ERROR_STOP=1 -c $Sql
    if ($LASTEXITCODE -ne 0) { throw 'Truy van loi (xem dong tren).' }
    return $out
}
function Show-State {
    if ((Invoke-Sql "SELECT to_regclass('public.companies') IS NOT NULL") -ne 't') { Write-Host '  (chua co bang nao)'; return }
    Invoke-Sql "SELECT '  schema V' || max(version::int) FROM flyway_schema_history WHERE version ~ '^[0-9]+`$'"
    Invoke-Sql "SELECT '  cong ty: ' || string_agg(code, ', ') FROM companies"
    Invoke-Sql "SELECT '  tai khoan: ' || string_agg(username, ', ' ORDER BY username) FROM users"
    Invoke-Sql "SELECT '  don ban=' || (SELECT count(*) FROM sales_orders) || ' lenh SX=' || (SELECT count(*) FROM work_orders) || ' don mua=' || (SELECT count(*) FROM purchase_orders) || ' vat tu=' || (SELECT count(*) FROM items)"
}

$sqlFile = Join-Path $env:TEMP ("neon-restore-" + [Guid]::NewGuid().ToString('N') + '.sql')
try {
    Write-Host "`nDatabase: $($env:PGDATABASE) @ $($env:PGHOST)"
    Write-Host 'Dang co:'
    Show-State

    $serverMajor = [int][Math]::Floor([int](Invoke-Sql 'SHOW server_version_num') / 10000)
    $localMajor = [int]([regex]::Match((& "$PgBin\pg_dump.exe" --version), '(\d+)\.').Groups[1].Value)
    if ($serverMajor -gt $localMajor) {
        Write-Host "`nNeon chay Postgres $serverMajor, pg_dump tren may la $localMajor nen KHONG tu sao luu duoc."
        Write-Host 'Vao Neon Console -> Branches -> New branch (tu branch hien tai) de giu ban cu.'
        if ((Read-Host 'Tao branch du phong xong thi go: DA SAO LUU') -cne 'DA SAO LUU') { Write-Host 'Da huy, chua thay doi gi.'; exit 1 }
    } else {
        $before = Join-Path $backups ("neon-before-" + (Get-Date -Format 'yyyy-MM-dd-HHmm') + '.dump')
        & "$PgBin\pg_dump.exe" -Fc -f $before
        if ($LASTEXITCODE -ne 0) { throw 'Sao luu that bai, chua thay doi gi.' }
        Write-Host "`nDa sao luu ban hien tai: $before"
    }

    Write-Host "`nSe XOA toan bo du lieu tren va nap: $Name"
    if ((Read-Host 'Go XOA de tiep tuc') -cne 'XOA') { Write-Host 'Da huy, chua thay doi gi.'; exit 1 }

    & "$PgBin\pg_restore.exe" --no-owner --no-privileges -f $sqlFile $dump
    if ($LASTEXITCODE -ne 0) { throw 'Khong doc duoc ban sao luu, chua thay doi gi.' }
    & $psql -X -q -1 -v ON_ERROR_STOP=1 -o NUL -c "SET lock_timeout = '30s'; SET client_min_messages = warning" `
        -c 'DROP SCHEMA public CASCADE' -c 'CREATE SCHEMA public' -c 'GRANT USAGE ON SCHEMA public TO PUBLIC' -f $sqlFile
    if ($LASTEXITCODE -ne 0) { throw 'Nap that bai, da hoan tac: du lieu tren Neon van nhu cu.' }
    & $psql -X -q -c 'ANALYZE'

    Write-Host "`nXONG. Hien co:"
    Show-State
    Write-Host "`nViec con lai: Render -> service backend -> Manual Deploy -> Restart service."
} finally {
    if (Test-Path $sqlFile) { Remove-Item $sqlFile -Force }
    $env:PGPASSWORD = $null
}
