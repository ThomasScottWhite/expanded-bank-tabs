$ErrorActionPreference = 'Stop'

# Prefer the workspace JDK; JAVA_HOME remains available for other machines.
$jdk = Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot '.local/java') -Directory -ErrorAction SilentlyContinue |
    Where-Object { Test-Path (Join-Path $_.FullName 'bin/javac.exe') } |
    Select-Object -First 1
if ($jdk) {
    $env:JAVA_HOME = $jdk.FullName
}
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'bin/javac.exe'))) {
    throw 'Install JDK 11 and set JAVA_HOME, or extract it into .local/java/<jdk-folder>.'
}

$gradleArgs = @($args)
if ($gradleArgs.Count -eq 0) {
    $gradleArgs = @('run')
}

Push-Location $PSScriptRoot
try {
    & (Join-Path $PSScriptRoot 'gradlew.bat') @gradleArgs "-PruneLiteHome=$(Join-Path $PSScriptRoot '.local/runelite-home')" --console=plain
    $result = $LASTEXITCODE
} finally {
    Pop-Location
}
exit $result
