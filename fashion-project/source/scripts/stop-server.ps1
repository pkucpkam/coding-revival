param(
    [string]$TomcatHome = "F:\App\Dev\Tomcat\apache-tomcat-9.0.120"
)

$ErrorActionPreference = "Stop"
$SourceDir = Split-Path -Parent $PSScriptRoot
$CatalinaBase = Join-Path $SourceDir "target\tomcat-base"

$env:CATALINA_HOME = $TomcatHome
$env:CATALINA_BASE = $CatalinaBase
if (-not $env:JAVA_HOME -and (Test-Path "E:\App\Java")) {
    $env:JAVA_HOME = "E:\App\Java"
}

& (Join-Path $TomcatHome "bin\catalina.bat") stop
