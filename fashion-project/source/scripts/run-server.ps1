param(
    [string]$MavenBin = "E:\App\Maven\apache-maven-3.9.9\bin\mvn.cmd",
    [string]$TomcatHome = "F:\App\Dev\Tomcat\apache-tomcat-9.0.120",
    [switch]$Background,
    [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"
$SourceDir = Split-Path -Parent $PSScriptRoot

if (-not (Test-Path $TomcatHome)) {
    throw "Tomcat not found at $TomcatHome"
}

if (-not $SkipBuild) {
    if (-not (Test-Path $MavenBin)) {
        $cmd = Get-Command mvn -ErrorAction SilentlyContinue
        if ($cmd) { $MavenBin = $cmd.Source } else { throw "Maven not found at $MavenBin" }
    }
    Write-Host "[1/3] Building WAR with Maven..."
    Push-Location $SourceDir
    try {
        & $MavenBin clean package
        if ($LASTEXITCODE -ne 0) { throw "Maven package failed with exit code $LASTEXITCODE" }
    } finally {
        Pop-Location
    }
} else {
    Write-Host "[1/3] Skipping Maven build (using existing target\fs.war)..."
}

$CatalinaBase = Join-Path $SourceDir "target\tomcat-base"
Write-Host "[2/3] Preparing isolated CATALINA_BASE at $CatalinaBase..."
if (Test-Path $CatalinaBase) {
    Remove-Item -Recurse -Force $CatalinaBase
}
New-Item -ItemType Directory -Path "$CatalinaBase\conf", "$CatalinaBase\logs", "$CatalinaBase\temp", "$CatalinaBase\webapps", "$CatalinaBase\work" | Out-Null
Copy-Item -Path "$TomcatHome\conf\*" -Destination "$CatalinaBase\conf" -Recurse -Force
Copy-Item -Path (Join-Path $SourceDir "target\fs.war") -Destination "$CatalinaBase\webapps\fs.war" -Force

$env:CATALINA_HOME = $TomcatHome
$env:CATALINA_BASE = $CatalinaBase
if (-not $env:JAVA_HOME) {
    if (Test-Path "E:\App\Java") { $env:JAVA_HOME = "E:\App\Java" }
}

Write-Host "[3/3] Starting Tomcat 9 at http://localhost:8080/fs ..."
$CatalinaBat = Join-Path $TomcatHome "bin\catalina.bat"
if ($Background) {
    & $CatalinaBat start
} else {
    & $CatalinaBat run
}
