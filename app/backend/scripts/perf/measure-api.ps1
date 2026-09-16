param(
  [string]$BaseUrl = "http://localhost:8084",
  [int]$WarmupIterations = 100,
  [int]$Iterations = 50,
  [int]$Rounds = 3,
  [Alias("TerminalsOpen")]
  [int]$TerminalsOpenDuringMeasurement = 0,
  [string]$BearerToken = "",
  [string]$Output = ""
)

$ErrorActionPreference = "Stop"
if ($WarmupIterations -lt 0 -or $Iterations -le 0 -or $Rounds -le 0 -or $TerminalsOpenDuringMeasurement -lt 0) {
  throw "WarmupIterations and TerminalsOpenDuringMeasurement must be >= 0; Iterations and Rounds must be > 0."
}

try { Add-Type -AssemblyName System.Net.Http } catch { }
$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromSeconds(30)
if ($BearerToken) {
  $client.DefaultRequestHeaders.Authorization = New-Object System.Net.Http.Headers.AuthenticationHeaderValue -ArgumentList @("Bearer", $BearerToken)
}

$endpoints = @(
  @{ name = "categories"; path = "/api/categories" },
  @{ name = "products"; path = "/api/products?page=1&size=12" },
  @{ name = "product-detail"; path = "/api/products/1" },
  @{ name = "posts-latest"; path = "/api/posts?page=1&size=12&sort=latest" },
  @{ name = "posts-hot"; path = "/api/posts?page=1&size=12&sort=hot" },
  @{ name = "posts-recommended"; path = "/api/posts?page=1&size=12&sort=recommended" },
  @{ name = "post-detail"; path = "/api/posts/1" },
  @{ name = "articles"; path = "/api/articles?page=1&size=12" },
  @{ name = "article-detail"; path = "/api/articles/1" },
  @{ name = "cart"; path = "/api/cart" },
  @{ name = "orders"; path = "/api/orders?page=1&size=10" },
  @{ name = "me-profile"; path = "/api/me/profile" },
  @{ name = "ai-status"; path = "/api/ai/status" },
  @{ name = "media-read"; path = "/api/media/1" }
)

function Invoke-Sample([string]$url) {
  $watch = [System.Diagnostics.Stopwatch]::StartNew()
  $response = $null
  try {
    $response = $client.GetAsync($url).GetAwaiter().GetResult()
    $watch.Stop()
    [pscustomobject]@{ elapsedMs = [double]$watch.Elapsed.TotalMilliseconds; status = [int]$response.StatusCode; error = $null }
  } catch {
    $watch.Stop()
    [pscustomobject]@{ elapsedMs = [double]$watch.Elapsed.TotalMilliseconds; status = 0; error = $_.Exception.Message }
  } finally {
    if ($null -ne $response) { $response.Dispose() }
  }
}

function Get-Percentile([double[]]$values, [double]$percentile) {
  $sorted = @($values | Sort-Object)
  $index = [Math]::Max(0, [Math]::Ceiling($sorted.Count * $percentile) - 1)
  return [double]$sorted[$index]
}

function Get-Median([double[]]$values) {
  $sorted = @($values | Sort-Object)
  $middle = [int][Math]::Floor($sorted.Count / 2)
  if (($sorted.Count % 2) -eq 0) { return (($sorted[$middle - 1] + $sorted[$middle]) / 2) }
  return [double]$sorted[$middle]
}

function Get-Range([double[]]$values) {
  $sorted = @($values | Sort-Object)
  return [pscustomobject]@{
    min = [Math]::Round($sorted[0], 2)
    max = [Math]::Round($sorted[$sorted.Count - 1], 2)
  }
}

$results = foreach ($endpoint in $endpoints) {
  $url = $BaseUrl.TrimEnd("/") + $endpoint.path
  $roundResults = @()
  for ($round = 1; $round -le $Rounds; $round++) {
    for ($warmup = 0; $warmup -lt $WarmupIterations; $warmup++) {
      [void](Invoke-Sample $url)
    }

    $samples = @()
    for ($i = 0; $i -lt $Iterations; $i++) { $samples += Invoke-Sample $url }
    $latencies = @($samples | ForEach-Object elapsedMs | Sort-Object)
    $errors = @($samples | Where-Object { $_.status -eq 0 -or $_.status -ge 500 })
    $roundResults += [pscustomobject]@{
      round = $round
      samples = $Iterations
      p50Ms = [Math]::Round((Get-Percentile $latencies 0.50), 2)
      p95Ms = [Math]::Round((Get-Percentile $latencies 0.95), 2)
      maxMs = [Math]::Round(($latencies | Measure-Object -Maximum).Maximum, 2)
      errorRate = [Math]::Round($errors.Count / $Iterations, 4)
      statuses = @($samples | Group-Object status | ForEach-Object { "{0}:{1}" -f $_.Name, $_.Count })
    }
  }

  [pscustomobject]@{
    name = $endpoint.name
    method = "GET"
    path = $endpoint.path
    samplesPerRound = $Iterations
    rounds = $Rounds
    warmupPerRound = $WarmupIterations
    p50Ms = [Math]::Round((Get-Median @($roundResults | ForEach-Object p50Ms)), 2)
    p95Ms = [Math]::Round((Get-Median @($roundResults | ForEach-Object p95Ms)), 2)
    maxMs = [Math]::Round((Get-Median @($roundResults | ForEach-Object maxMs)), 2)
    p50RangeMs = Get-Range @($roundResults | ForEach-Object p50Ms)
    p95RangeMs = Get-Range @($roundResults | ForEach-Object p95Ms)
    maxRangeMs = Get-Range @($roundResults | ForEach-Object maxMs)
    errorRate = [Math]::Round((Get-Median @($roundResults | ForEach-Object errorRate)), 4)
    roundResults = $roundResults
  }
}

$result = [pscustomobject]@{
  measuredAt = (Get-Date).ToString("o")
  baseUrl = $BaseUrl
  protocol = "serial GET; per endpoint and round: warmup $WarmupIterations (excluded), then $Iterations formal samples; $Rounds rounds; report median and inter-round min-max."
  environment = [pscustomobject]@{
    powershell = $PSVersionTable.PSVersion.ToString()
    os = $env:OS
    processorCount = [Environment]::ProcessorCount
    terminalsOpenDuringMeasurement = $TerminalsOpenDuringMeasurement
  }
  results = @($results)
}

$json = $result | ConvertTo-Json -Depth 8
if ($Output) { $json | Set-Content -LiteralPath $Output -Encoding UTF8 }
$json

if ($null -ne $client) { $client.Dispose() }
