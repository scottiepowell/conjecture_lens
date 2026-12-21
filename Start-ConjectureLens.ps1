[CmdletBinding()]
param(
    [ValidateSet('noaa', 'usgs')][string]$Example = 'noaa',
    [switch]$NoBrowser,
    [string]$ReviewRoot,
    [string]$TestJavaVersion,
    [string]$JavaPath
)

$ErrorActionPreference = 'Stop'
$bundle = $PSScriptRoot
$jar = Join-Path $bundle 'conjecture-lens-0.1.0.jar'
if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) { throw "The Conjecture Lens JAR is missing from this bundle: $jar" }

if ([string]::IsNullOrWhiteSpace($JavaPath)) {
    $javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($null -eq $javaCommand) {
        throw 'Java 21 or newer is required. Install a Java 21 JDK and put its bin directory on PATH; Maven and a source checkout are not required.'
    }
    $javaExecutable = $javaCommand.Source
} else {
    try { $javaExecutable = [System.IO.Path]::GetFullPath($JavaPath) }
    catch { throw "The explicit JavaPath is invalid: $JavaPath" }
    if (-not [System.IO.File]::Exists($javaExecutable) -or [System.IO.Path]::GetFileName($javaExecutable) -ine 'java.exe') {
        throw "The explicit JavaPath does not point to a java.exe: $JavaPath"
    }
}
$versionText = $TestJavaVersion
if ([string]::IsNullOrWhiteSpace($versionText)) {
    $versionInfo = New-Object System.Diagnostics.ProcessStartInfo
    $versionInfo.FileName = $javaExecutable
    $versionInfo.Arguments = '-version'
    $versionInfo.UseShellExecute = $false
    $versionInfo.RedirectStandardOutput = $true
    $versionInfo.RedirectStandardError = $true
    $versionInfo.CreateNoWindow = $true
    $versionProcess = New-Object System.Diagnostics.Process
    $versionProcess.StartInfo = $versionInfo
    if (-not $versionProcess.Start()) { throw 'Could not start Java for version detection.' }
    $versionOut = $versionProcess.StandardOutput.ReadToEnd()
    $versionErr = $versionProcess.StandardError.ReadToEnd()
    $versionProcess.WaitForExit()
    if ($versionProcess.ExitCode -ne 0) { throw "Java version check failed (exit $($versionProcess.ExitCode)): $versionErr" }
    $versionText = "$versionOut`n$versionErr"
}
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

function Quote-ProcessArgument([string]$value) {
    return '"' + $value.Replace('"', '\"') + '"'
}

$logRoot = Join-Path $env:TEMP 'ConjectureLens'
New-Item -ItemType Directory -Path $logRoot -Force | Out-Null
$suffix = [guid]::NewGuid().ToString('N')
$stdoutLog = Join-Path $logRoot ("review-$suffix.out.log")
$stderrLog = Join-Path $logRoot ("review-$suffix.err.log")
$arguments = @('-jar', (Quote-ProcessArgument $jar), 'review-screen', (Quote-ProcessArgument $source), (Quote-ProcessArgument $answer), (Quote-ProcessArgument $store), '0')
$process = Start-Process -FilePath $javaExecutable -ArgumentList $arguments -WorkingDirectory $bundle -RedirectStandardOutput $stdoutLog -RedirectStandardError $stderrLog -PassThru
try {
    $deadline = [DateTime]::UtcNow.AddSeconds(10)
    $urlLine = $null
    while ([DateTime]::UtcNow -lt $deadline -and $null -eq $urlLine) {
        if (Test-Path -LiteralPath $stdoutLog) {
            $urlLine = Get-Content -LiteralPath $stdoutLog | Where-Object { $_ -match '^http://127\.0\.0\.1:\d+/$' } | Select-Object -First 1
        }
        if ($null -eq $urlLine) { Start-Sleep -Milliseconds 100 }
    }
    if ($null -eq $urlLine) {
        $errorText = if (Test-Path -LiteralPath $stderrLog) { Get-Content -Raw -LiteralPath $stderrLog } else { '' }
        throw "The review app did not return a loopback URL within 10 seconds. $errorText"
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
