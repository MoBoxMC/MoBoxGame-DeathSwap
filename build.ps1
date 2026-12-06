param(
    [switch]$SkipTests,
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$LocalRepository = (Join-Path (Split-Path -Parent $PSScriptRoot) ".m2repo")
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$mvn = Join-Path $root "mvnw.cmd"

Write-Host "==== MoBoxGame-DeathSwap 构建 ===="

if (-not (Test-Path -LiteralPath $mvn)) {
    Write-Host "找不到 Maven Wrapper：$mvn"
    exit 1
}

if (-not [string]::IsNullOrWhiteSpace($JavaHome)) {
    if (-not (Test-Path -LiteralPath (Join-Path $JavaHome "bin\java.exe"))) {
        Write-Host "JAVA_HOME 不是有效 JDK：$JavaHome"
        exit 1
    }
    $env:JAVA_HOME = $JavaHome
    $env:Path = (Join-Path $JavaHome "bin") + ";" + $env:Path
}

$repoArgument = "-Dmaven.repo.local=" + ($LocalRepository -replace "\\", "/")

Push-Location $root
try {
    if ($SkipTests) {
        & $mvn -B clean package $repoArgument -DskipTests
    } else {
        & $mvn -B clean package $repoArgument
    }
    if ($LASTEXITCODE -ne 0) {
        Write-Host "构建失败，退出码：$LASTEXITCODE"
        exit $LASTEXITCODE
    }
    Write-Host "构建完成：target\MoBoxGame-DeathSwap.jar"
} finally {
    Pop-Location
}