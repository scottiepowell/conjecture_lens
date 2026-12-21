[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$OutputPath
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$jar = Join-Path $root 'target/conjecture-lens-0.1.0.jar'
if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) {
    throw "Packaged JAR not found at $jar. Run mvn clean verify first."
}

$stage = Join-Path $env:RUNNER_TEMP ("ConjectureLens-package-" + [guid]::NewGuid().ToString('N'))
try {
    New-Item -ItemType Directory -Path $stage -Force | Out-Null
    New-Item -ItemType Directory -Path (Join-Path $stage 'fixtures/task0049/sources/01-noaa-outlook') -Force | Out-Null
    New-Item -ItemType Directory -Path (Join-Path $stage 'fixtures/task0049/sources/02-usgs-magnitude') -Force | Out-Null
    New-Item -ItemType Directory -Path (Join-Path $stage 'fixtures/task0069/demo-answers') -Force | Out-Null
    Copy-Item $jar (Join-Path $stage 'conjecture-lens-0.1.0.jar')
    Copy-Item (Join-Path $root 'Start-ConjectureLens.ps1') $stage
    Copy-Item (Join-Path $root 'README-Windows.md') $stage
    Copy-Item (Join-Path $root 'fixtures/task0049/sources/01-noaa-outlook/labeled.json') (Join-Path $stage 'fixtures/task0049/sources/01-noaa-outlook/labeled.json')
    Copy-Item (Join-Path $root 'fixtures/task0049/sources/02-usgs-magnitude/labeled.json') (Join-Path $stage 'fixtures/task0049/sources/02-usgs-magnitude/labeled.json')
    Copy-Item (Join-Path $root 'fixtures/task0069/demo-answers/noaa-manual.txt') (Join-Path $stage 'fixtures/task0069/demo-answers/noaa-manual.txt')
    Copy-Item (Join-Path $root 'fixtures/task0069/demo-answers/usgs-manual.txt') (Join-Path $stage 'fixtures/task0069/demo-answers/usgs-manual.txt')
    $parent = Split-Path -Parent $OutputPath
    New-Item -ItemType Directory -Path $parent -Force | Out-Null
    if (Test-Path -LiteralPath $OutputPath) { Remove-Item -LiteralPath $OutputPath -Force }
    Compress-Archive -Path (Join-Path $stage '*') -DestinationPath $OutputPath -CompressionLevel Optimal
    Write-Output "Created $OutputPath"
}
finally {
    if (Test-Path -LiteralPath $stage) { Remove-Item -LiteralPath $stage -Recurse -Force }
}
