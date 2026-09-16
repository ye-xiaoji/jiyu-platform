param(
  [string]$PsqlPath = "psql",
  [int[]]$ScaleSizes = @(1000, 10000, 100000),
  [string]$Output = ""
)

$ErrorActionPreference = "Stop"
$Database = "jiyu_test"
$ResetScript = Join-Path $PSScriptRoot "..\reset-jiyu-test.sql"
$ExplainScript = Join-Path $PSScriptRoot "explain-sql.ps1"
$resetCompleted = $false

if (-not (Test-Path -LiteralPath $ResetScript)) { throw "Missing reset script: $ResetScript" }
if (-not (Test-Path -LiteralPath $ExplainScript)) { throw "Missing explain script: $ExplainScript" }
if (@($ScaleSizes | Where-Object { $_ -le 0 }).Count -gt 0) { throw "ScaleSizes must contain only positive integers." }
$psqlCommand = Get-Command $PsqlPath -ErrorAction SilentlyContinue
if ($null -eq $psqlCommand) { throw "psql executable not found. Install PostgreSQL client or pass -PsqlPath with an explicit psql.exe path; no data was changed." }

$env:PGDATABASE = $Database
$env:PGUSER = if ($env:DB_USERNAME) { $env:DB_USERNAME } else { "postgres" }
if ($env:DB_PASSWORD) { $env:PGPASSWORD = $env:DB_PASSWORD }
if ($env:DB_HOST) { $env:PGHOST = $env:DB_HOST }
if ($env:DB_PORT) { $env:PGPORT = $env:DB_PORT }

function Invoke-Psql([string]$sql, [string[]]$extraArgs = @()) {
  $args = @("-X", "--no-password", "-v", "ON_ERROR_STOP=1", "-d", $Database) + $extraArgs
  if ($sql) { $args += @("-c", $sql) }
  $output = & $PsqlPath @args 2>&1
  if ($LASTEXITCODE -ne 0) { throw ("psql failed: " + ($output -join " ")) }
  return @($output)
}

function Reset-TestDatabase {
  $output = & $PsqlPath -X --no-password -v ON_ERROR_STOP=1 -d $Database -f $ResetScript 2>&1
  if ($LASTEXITCODE -ne 0) { throw ("test database reset failed: " + ($output -join " ")) }
  return @($output)
}

try {
  # This query is a second safety gate: the target is fixed in this script and must be jiyu_test.
  $databaseName = (Invoke-Psql "SELECT current_database();" -extraArgs @("-A", "-t")) -join ""
  if ($databaseName.Trim() -ne $Database) { throw "Safety stop: connected database is '$databaseName', expected '$Database'." }

  $scaleResults = @()
  foreach ($ScaleSize in $ScaleSizes) {
    $seedSql = @"
BEGIN;
TRUNCATE TABLE
    sys_user, cart_item, orders, order_item, post, article, comment,
    content_like, favorite, media_file, purchase_intent, ai_message,
    ai_call_log, ai_session, product_sku, product, product_category
RESTART IDENTITY CASCADE;

INSERT INTO sys_user (username, email, password_hash, nickname, role, status, email_verified, version, must_change_password)
VALUES ('perf_user', 'perf@example.invalid', 'perf-only', 'perf', 'USER', 'NORMAL', TRUE, 0, FALSE);
INSERT INTO product_category (name, sort, status) VALUES ('perf', 0, 'ENABLED');

INSERT INTO product (title, subtitle, brand, category_id, cover_url, description, sales, status, recommended, favorite_count)
SELECT 'perf-product-' || g, 'scale', 'perf', 1, 'https://example.invalid/p.png', 'scale', g % 1000, 'ON_SALE', (g % 10 = 0), g % 100
FROM generate_series(1, $ScaleSize) AS series(g);
INSERT INTO product_sku (product_id, spec_label, spec, price_cents, stock, status, version)
SELECT g, 'spec-' || g, '{}'::jsonb, 1000 + (g % 1000), 10, 'ENABLED', 0
FROM generate_series(1, $ScaleSize) AS series(g);

INSERT INTO post (user_id, type, text, images, video_url, version, created_at, updated_at, like_count, favorite_count, visibility_status, help_status)
SELECT 1, 'DEVLOG', 'perf post ' || g, '[]'::jsonb, NULL, 0,
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second',
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second',
       g % 100, g % 50, 'VISIBLE', NULL
FROM generate_series(1, $ScaleSize) AS series(g);
INSERT INTO article (user_id, category, title, cover_url, summary, content, version, created_at, updated_at, like_count, favorite_count, visibility_status)
SELECT 1, 'SOFTWARE', 'perf article ' || g, NULL, 'scale summary', 'scale content ' || g, 0,
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second',
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second',
       g % 100, g % 50, 'VISIBLE'
FROM generate_series(1, $ScaleSize) AS series(g);
INSERT INTO comment (target_type, target_id, parent_id, user_id, content, version, created_at, updated_at, visibility_status)
SELECT 'POST', ((g - 1) % $ScaleSize) + 1, NULL, 1, 'perf comment ' || g, 0,
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second',
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second', 'VISIBLE'
FROM generate_series(1, $ScaleSize) AS series(g);
INSERT INTO orders (user_id, order_no, status, total_price_cents, contact_name, contact_email, remark, client_request_id, version, created_at, updated_at)
SELECT 1, 'PERF-' || LPAD(g::text, 10, '0'), 'PENDING_PAYMENT', 1000 + g, 'perf', 'perf@example.invalid', NULL, NULL, 0,
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second',
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second'
FROM generate_series(1, $ScaleSize) AS series(g);
INSERT INTO media_file (owner_id, media_type, storage_key, original_name, mime_type, size_bytes, width, height, version, created_at, updated_at, deleted_at)
SELECT 1, 'IMAGE', 'perf/' || g || '.jpg', 'perf.jpg', 'image/jpeg', 1024, 1, 1, 0,
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second',
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second', NULL
FROM generate_series(1, $ScaleSize) AS series(g);
INSERT INTO purchase_intent (user_id, product_id, sku_id, type, message, contact, status, version, created_at, updated_at)
SELECT 1, g, g, CASE WHEN g % 2 = 0 THEN 'CONSULT' ELSE 'PURCHASE' END, 'perf intent', NULL, 'PENDING', 0,
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second',
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second'
FROM generate_series(1, $ScaleSize) AS series(g);
INSERT INTO ai_session (user_id, title, created_at, updated_at)
SELECT 1, 'perf-' || g, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM generate_series(1, $ScaleSize) AS series(g);
INSERT INTO ai_call_log (user_id, session_id, provider, model, status, error_code, prompt_tokens, completion_tokens, reasoning_tokens, latency_ms, created_at)
SELECT 1, g, 'perf', 'perf', CASE WHEN g % 10 = 0 THEN 'FAILED' ELSE 'SUCCESS' END, NULL, 0, 0, 0, 1,
       CURRENT_TIMESTAMP - (g % 100000) * INTERVAL '1 second'
FROM generate_series(1, $ScaleSize) AS series(g);
COMMIT;
"@
    [void](Invoke-Psql $seedSql)

    $counts = Invoke-Psql "SELECT 'product=' || COUNT(*) || ',post=' || (SELECT COUNT(*) FROM post) || ',article=' || (SELECT COUNT(*) FROM article) || ',comment=' || (SELECT COUNT(*) FROM comment) || ',orders=' || (SELECT COUNT(*) FROM orders) || ',media=' || (SELECT COUNT(*) FROM media_file) || ',purchase_intent=' || (SELECT COUNT(*) FROM purchase_intent) || ',ai_session=' || (SELECT COUNT(*) FROM ai_session) || ',ai_call_log=' || (SELECT COUNT(*) FROM ai_call_log) FROM product;" -extraArgs @("-A", "-t")
    $explain = & powershell.exe -NoProfile -ExecutionPolicy Bypass -File $ExplainScript -PsqlPath $PsqlPath 2>&1
    if ($LASTEXITCODE -ne 0) { throw ("scale EXPLAIN failed at $ScaleSize rows: " + ($explain -join " ")) }

    $scaleResults += [pscustomobject]@{
      rowsPerTargetTable = $ScaleSize
      counts = ($counts -join "")
      explain = ($explain -join "`n")
    }
  }
}
finally {
  # Always restore the documented seed-only state. This reset script refuses any database other than jiyu_test.
  try {
    [void](Reset-TestDatabase)
    $resetCompleted = $true
  } catch {
    Write-Error $_
  }
}

$result = [pscustomobject]@{
  measuredAt = (Get-Date).ToString("o")
  database = $Database
  safety = "Database name is hardcoded to jiyu_test and checked with current_database(); jiyu is never a target."
  scaleSizes = @($ScaleSizes)
  resetCompleted = $resetCompleted
  resetScript = $ResetScript
  results = @($scaleResults)
}
$json = $result | ConvertTo-Json -Depth 12
if ($Output) { $json | Set-Content -LiteralPath $Output -Encoding UTF8 }
$json
