param(
  [string]$BaseUrl = "http://localhost:8084",
  [string]$Path = "/api/media/1",
  [int]$WarmupIterations = 100,
  [int]$Iterations = 50,
  [int]$Rounds = 3,
  [Alias("TerminalsOpen")]
  [int]$TerminalsOpenDuringMeasurement = 0,
  [int]$Bytes = 65536,
  [string]$Output = ""
)

$ErrorActionPreference = "Stop"
if ($WarmupIterations -lt 0 -or $Iterations -le 0 -or $Rounds -le 0 -or $Bytes -le 0 -or $TerminalsOpenDuringMeasurement -lt 0) {
  throw "WarmupIterations and TerminalsOpenDuringMeasurement must be >= 0; Iterations, Rounds and Bytes must be > 0."
}

try { Add-Type -AssemblyName System.Net.Http } catch { }
$client = New-Object System.Net.Http.HttpClient
$client.Timeout = [TimeSpan]::FromSeconds(30)
$url = $BaseUrl.TrimEnd("/") + $Path

function Invoke-RangeSample([string]$requestUrl, [int]$requestBytes) {
  $request = $null
  $response = $null
  $watch = [System.Diagnostics.Stopwatch]::StartNew()
  try {
    $request = New-Object System.Net.Http.HttpRequestMessage -ArgumentList @([System.Net.Http.HttpMethod]::Get, $requestUrl)
    $range = New-Object System.Net.Http.Headers.RangeHeaderValue -ArgumentList @([Nullable[long]]0, [Nullable[long]]($requestBytes - 1))
    $request.Headers.Range = $range
    $response = $client.SendAsync($request).GetAwaiter().GetResult()
    $response.Content.ReadAsByteArrayAsync().GetAwaiter().GetResult() | Out-Null
    $watch.Stop()
    [pscustomobject]@{ elapsedMs = [double]$watch.Elapsed.TotalMilliseconds; status = [int]$response.StatusCode; error = $null }
  } catch {
    $watch.Stop()
    [pscustomobject]@{ elapsedMs = [double]$watch.Elapsed.TotalMilliseconds; status = 0; error = $_.Exception.Message }
  } finally {
    if ($null -ne $response) { $response.Dispose() }
    if ($null -ne $request) { $request.Dispose() }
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

$roundResults = @()
for ($round = 1; $round -le $Rounds; $round++) {
  for ($warmup = 0; $warmup -lt $WarmupIterations; $warmup++) {
    [void](Invoke-RangeSample $url $Bytes)
  }

  $samples = @()
  for ($i = 0; $i -lt $Iterations; $i++) { $samples += Invoke-RangeSample $url $Bytes }
  $latencies = @($samples | ForEach-Object elapsedMs | Sort-Object)
  $roundResults += [pscustomobject]@{
    round = $round
    samples = $Iterations
    p50Ms = [Math]::Round((Get-Percentile $latencies 0.50), 2)
    p95Ms = [Math]::Round((Get-Percentile $latencies 0.95), 2)
    maxMs = [Math]::Round(($latencies | Measure-Object -Maximum).Maximum, 2)
    statuses = @($samples | Group-Object status | ForEach-Object { "{0}:{1}" -f $_.Name, $_.Count })
  }
}

$result = [pscustomobject]@{
  measuredAt = (Get-Date).ToString("o")
  baseUrl = $BaseUrl
  method = "GET"
  path = $Path
  range = "bytes=0-$($Bytes - 1)"
  samplesPerRound = $Iterations
  rounds = $Rounds
  warmupPerRound = $WarmupIterations
  protocol = "per round: warmup $WarmupIterations (excluded), then $Iterations formal samples; $Rounds rounds; report median and inter-round min-max; includes response-body read time."
  environment = [pscustomobject]@{
    powershell = $PSVersionTable.PSVersion.ToString()
    os = $env:OS
    processorCount = [Environment]::ProcessorCount
    terminalsOpenDuringMeasurement = $TerminalsOpenDuringMeasurement
  }
  p50Ms = [Math]::Round((Get-Median @($roundResults | ForEach-Object p50Ms)), 2)
  p95Ms = [Math]::Round((Get-Median @($roundResults | ForEach-Object p95Ms)), 2)
  maxMs = [Math]::Round((Get-Median @($roundResults | ForEach-Object maxMs)), 2)
  p50RangeMs = Get-Range @($roundResults | ForEach-Object p50Ms)
  p95RangeMs = Get-Range @($roundResults | ForEach-Object p95Ms)
  maxRangeMs = Get-Range @($roundResults | ForEach-Object maxMs)
  roundResults = $roundResults
}

$json = $result | ConvertTo-Json -Depth 8
if ($Output) { $json | Set-Content -LiteralPath $Output -Encoding UTF8 }
$json

if ($null -ne $client) { $client.Dispose() }
