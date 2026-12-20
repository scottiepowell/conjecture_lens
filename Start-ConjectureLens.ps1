[CmdletBinding()]
param(
    [ValidateSet('noaa', 'usgs')][string]$Example = 'noaa',
    [switch]$NoBrowser,
    [string]$ReviewRoot
)

$ErrorActionPreference = 'Stop'
$bundle = $PSScriptRoot
$jar = Join-Path $bundle 'conjecture-lens-0.1.0.jar'
if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) { throw "The Conjecture Lens JAR is missing from this bundle: $jar" }

$javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
if ($null -eq $javaCommand) {
    throw 'Java 21 or newer is required. Install a Java 21 JDK and put its bin directory on PATH; Maven and a source checkout are not required.'
}
$versionText = (& $javaCommand.Source -version 2>&1 | Out-String)
$versionMatch = [regex]::Match($versionText, 'version "(?<major>[0-9]+)')
if (-not $versionMatch.Success -or [int]$versionMatch.Groups['major'].Value -lt 21) {
    throw "Java 21 or newer is required. Detected: $($versionText.Trim())"
}

if ([string]::IsNullOrWhiteSpace($ReviewRoot)) {
    if ([string]::IsNullOrWhiteSpace($env:LOCALAPPDATA)) { throw 'LOCALAPPDATA is unavailable; pass -ReviewRoot to a writable local directory.' }
    $ReviewRoot = Join-Path $env:LOCALAPPDATA 'ConjectureLens\reviews'
}
New-Item -ItemType Directory -Path $ReviewRoot -Force | Out-Null

if ($Example -eq 'noaa') {
    $source = Join-Path $bundle 'fixtures/task0049/sources/01-noaa-outlook/labeled.json'
    $answer = Join-Path $bundle 'fixtures/task0069/demo-answers/noaa-manual.txt'
    $store = Join-Path $ReviewRoot 'noaa.tsv'
} else {
    $source = Join-Path $bundle 'fixtures/task0049/sources/02-usgs-magnitude/labeled.json'
    $answer = Join-Path $bundle 'fixtures/task0069/demo-answers/usgs-manual.txt'
    $store = Join-Path $ReviewRoot 'usgs.tsv'
}

$psi = [Diagnostics.ProcessStartInfo]::new()
$psi.FileName = $javaCommand.Source
$psi.WorkingDirectory = $bundle
$psi.UseShellExecute = $false
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
foreach ($arg in @('-jar', $jar, 'review-screen', $source, $answer, $store, '0')) { [void]$psi.ArgumentList.Add($arg) }
$process = [Diagnostics.Process]::new()
$process.StartInfo = $psi
if (-not $process.Start()) { throw 'Could not start Java.' }
try {
    $lineTask = $process.StandardOutput.ReadLineAsync()
    if (-not $lineTask.Wait(10000)) { throw 'The review app did not print a loopback URL within 10 seconds.' }
    $urlLine = $lineTask.Result
    if ($urlLine -notmatch '^http://127\.0\.0\.1:\d+/$') {
        $errorText = $process.StandardError.ReadToEnd()
        throw "The review app did not return a loopback URL. Output: $urlLine $errorText"
    }
    Write-Output "URL=$urlLine"
    Write-Output "PID=$($process.Id)"
    Write-Output "ReviewStore=$store"
    if (-not $NoBrowser) { Start-Process $urlLine }
}
catch {
    if (-not $process.HasExited) { $process.Kill() }
    throw
}
