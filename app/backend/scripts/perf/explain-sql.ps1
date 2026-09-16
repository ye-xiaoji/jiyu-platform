param(
  [string]$PsqlPath = "psql",
  [string]$Database = "jiyu_test",
  [string]$Output = ""
)

$ErrorActionPreference = "Stop"
$queries = @(
  @{ name = "products-page"; sql = "SELECT p.id, p.title FROM product p WHERE p.status = 'ON_SALE' ORDER BY p.recommended DESC, p.created_at DESC LIMIT 12 OFFSET 0" },
  @{ name = "product-detail"; sql = "SELECT p.*, s.id AS sku_id FROM product p LEFT JOIN product_sku s ON s.product_id = p.id WHERE p.id = 1" },
  @{ name = "posts-latest"; sql = "SELECT p.id FROM post p WHERE p.visibility_status = 'VISIBLE' ORDER BY p.created_at DESC LIMIT 12" },
  @{ name = "posts-score"; sql = "SELECT p.id, p.like_count + p.favorite_count * 2 AS score FROM post p WHERE p.visibility_status = 'VISIBLE' ORDER BY score DESC, p.created_at DESC LIMIT 12" },
  @{ name = "articles-page"; sql = "SELECT a.id, a.title FROM article a WHERE a.visibility_status = 'VISIBLE' ORDER BY a.created_at DESC LIMIT 12" },
  @{ name = "comments-page"; sql = "SELECT c.id FROM comment c WHERE c.visibility_status = 'VISIBLE' ORDER BY c.created_at DESC LIMIT 20" },
  @{ name = "orders-page"; sql = "SELECT o.id FROM orders o WHERE o.user_id = 1 ORDER BY o.created_at DESC LIMIT 10" },
  @{ name = "media-references"; sql = "SELECT mf.id FROM media_file mf WHERE mf.id = 1" },
  @{ name = "purchase-intents"; sql = "SELECT pi.id FROM purchase_intent pi WHERE pi.status = 'PENDING' ORDER BY pi.created_at DESC LIMIT 20" },
  @{ name = "ai-call-stats"; sql = "SELECT acl.status, count(*) FROM ai_call_log acl GROUP BY acl.status" }
)

$env:PGDATABASE = $Database
$env:PGUSER = if ($env:DB_USERNAME) { $env:DB_USERNAME } else { "postgres" }
if ($env:DB_PASSWORD) { $env:PGPASSWORD = $env:DB_PASSWORD }
if ($env:DB_HOST) { $env:PGHOST = $env:DB_HOST }
if ($env:DB_PORT) { $env:PGPORT = $env:DB_PORT }

$rows = foreach ($query in $queries) {
  $plan = & $PsqlPath -X --no-password -A -t -v ON_ERROR_STOP=1 -d $Database -c ("EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) " + $query.sql) 2>&1
  if ($LASTEXITCODE -ne 0) { throw ("psql failed for {0}: {1}" -f $query.name, ($plan -join " ")) }
  [pscustomobject]@{ name = $query.name; plan = ($plan -join "") }
}

$json = $rows | ConvertTo-Json -Depth 10
if ($Output) { $json | Set-Content -LiteralPath $Output -Encoding UTF8 }
$json
