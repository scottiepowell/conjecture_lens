[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$ZipPath
)

$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $ZipPath -PathType Leaf)) { throw "ZIP not found: $ZipPath" }
$extract = Join-Path $env:RUNNER_TEMP ("Conjecture Lens smoke " + [guid]::NewGuid().ToString('N'))
$reviewRoot = Join-Path $env:RUNNER_TEMP ("Conjecture Lens review data " + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $extract, $reviewRoot -Force | Out-Null
$reviewPids = [System.Collections.Generic.List[int]]::new()

function Quote-ProcessArgument([string]$value) { return '"' + $value.Replace('"', '\"') + '"' }
function Invoke-Launcher([string]$launcher, [string]$example, [string]$engine, [string]$engineRoot) {
    $suffix = [guid]::NewGuid().ToString('N')
    $outLog = Join-Path $env:RUNNER_TEMP ("launcher-$suffix.out.log")
    $errLog = Join-Path $env:RUNNER_TEMP ("launcher-$suffix.err.log")
    $launcherArgs = @('-NoProfile', '-File', (Quote-ProcessArgument $launcher), '-Example', $example, '-NoBrowser', '-ReviewRoot', (Quote-ProcessArgument $engineRoot))
    $launcherProcess = Start-Process -FilePath $engine -ArgumentList $launcherArgs -RedirectStandardOutput $outLog -RedirectStandardError $errLog -PassThru
    if (-not $launcherProcess.WaitForExit(15000)) {
        $launcherProcess.Kill()
        throw "Launcher timed out for $example."
    }
    @((Get-Content -LiteralPath $outLog -ErrorAction SilentlyContinue), (Get-Content -LiteralPath $errLog -ErrorAction SilentlyContinue))
}

function Invoke-ReviewSmoke([string]$example, [string]$engine, [string]$engineRoot) {
    $launcher = Join-Path $extract 'Start-ConjectureLens.ps1'
    $output = Invoke-Launcher $launcher $example $engine $engineRoot
    $urlLine = $output | Where-Object { $_ -like 'URL=http://127.0.0.1:*' } | Select-Object -First 1
    $pidLine = $output | Where-Object { $_ -like 'PID=*' } | Select-Object -First 1
    if ($null -eq $urlLine -or $null -eq $pidLine) { throw "Launcher failed for ${example}: $($output -join ' ')" }
    $url = ($urlLine -replace '^URL=', '').Trim()
    $javaPid = [int](($pidLine -replace '^PID=', '').Trim())
    $reviewPids.Add($javaPid)
    try {
        $page = (Invoke-WebRequest -UseBasicParsing -TimeoutSec 10 -Uri $url).Content
        if ($page -notmatch 'attached IDs:') { throw "$example page did not show citation IDs." }
        if ($page -notmatch 'Evidence support:</strong> unverified') { throw "$example page did not show unverified support." }
        $post = Invoke-WebRequest -UseBasicParsing -TimeoutSec 10 -Method Post -Uri ($url + 'review') -Body @{ claim = '0'; judgment = 'fully-supported'; note = 'windows smoke' }
        if ($post.StatusCode -notin @(200, 303)) { throw "$example save returned $($post.StatusCode)." }
        if ($post.StatusCode -eq 200 -and $post.Content -notmatch 'fully-supported') { throw "$example save response did not show the saved judgment." }
    }
    finally {
        Stop-Process -Id $javaPid -Force -ErrorAction SilentlyContinue
        & taskkill.exe /PID $javaPid /T /F 2>$null | Out-Null
    }
    $output2 = Invoke-Launcher $launcher $example $engine $engineRoot
    $url2Line = $output2 | Where-Object { $_ -like 'URL=http://127.0.0.1:*' } | Select-Object -First 1
    $pid2Line = $output2 | Where-Object { $_ -like 'PID=*' } | Select-Object -First 1
    if ($null -eq $url2Line -or $null -eq $pid2Line) { throw "Launcher restart failed for $example." }
    $javaPid2 = [int](($pid2Line -replace '^PID=', '').Trim())
    $reviewPids.Add($javaPid2)
    try {
        $page2 = (Invoke-WebRequest -UseBasicParsing -TimeoutSec 10 -Uri (($url2Line -replace '^URL=', '').Trim())).Content
        if ($page2 -notmatch 'fully-supported' -or $page2 -notmatch 'windows smoke') { throw "$example rating did not reload." }
    }
    finally {
        Stop-Process -Id $javaPid2 -Force -ErrorAction SilentlyContinue
        & taskkill.exe /PID $javaPid2 /T /F 2>$null | Out-Null
    }
    Write-Output "$example smoke passed"
}

function Invoke-VersionNegative([string]$engine) {
    $launcher = Join-Path $extract 'Start-ConjectureLens.ps1'
    $suffix = [guid]::NewGuid().ToString('N')
    $outLog = Join-Path $env:RUNNER_TEMP ("negative-$suffix.out.log")
    $errLog = Join-Path $env:RUNNER_TEMP ("negative-$suffix.err.log")
    $negativeArgs = @('-NoProfile', '-File', (Quote-ProcessArgument $launcher), '-Example', 'noaa', '-NoBrowser', '-TestJavaVersion', (Quote-ProcessArgument '17.0.0'))
    $probe = Start-Process -FilePath $engine -ArgumentList $negativeArgs -RedirectStandardOutput $outLog -RedirectStandardError $errLog -PassThru
    if (-not $probe.WaitForExit(15000)) { $probe.Kill(); throw "Version negative test timed out for ${engine}." }
    $text = ((Get-Content -LiteralPath $outLog -ErrorAction SilentlyContinue) + (Get-Content -LiteralPath $errLog -ErrorAction SilentlyContinue)) -join ' '
    if ($probe.ExitCode -eq 0 -or $text -notmatch 'Java 21 or newer is required' -or $text -match 'NativeCommandError') { throw "Version negative test failed for ${engine}: $text" }
    Write-Output "$engine Java 17 negative test passed"
}

try {
    Expand-Archive -LiteralPath $ZipPath -DestinationPath $extract -Force
    $engines = @('pwsh', 'powershell') | Where-Object { $null -ne (Get-Command $_ -ErrorAction SilentlyContinue) }
    if ($engines.Count -lt 2) { throw 'Both PowerShell 7 (pwsh) and Windows PowerShell 5.1 (powershell) are required on the hosted runner.' }
    foreach ($engine in $engines) {
        $engineRoot = Join-Path $reviewRoot $engine
        New-Item -ItemType Directory -Path $engineRoot -Force | Out-Null
        Invoke-ReviewSmoke 'noaa' $engine $engineRoot
        Invoke-ReviewSmoke 'usgs' $engine $engineRoot
        Invoke-VersionNegative $engine
    }
}
finally {
    foreach ($reviewPid in $reviewPids) {
        Stop-Process -Id $reviewPid -Force -ErrorAction SilentlyContinue
        & taskkill.exe /PID $reviewPid /T /F 2>$null | Out-Null
    }
    Start-Sleep -Seconds 1
    try { if (Test-Path -LiteralPath $extract) { Remove-Item -LiteralPath $extract -Recurse -Force -ErrorAction Stop } }
    catch { Write-Warning "Could not remove smoke extraction directory immediately: $extract" }
    try { if (Test-Path -LiteralPath $reviewRoot) { Remove-Item -LiteralPath $reviewRoot -Recurse -Force -ErrorAction Stop } }
    catch { Write-Warning "Could not remove smoke review directory immediately: $reviewRoot" }
}
exit 0
