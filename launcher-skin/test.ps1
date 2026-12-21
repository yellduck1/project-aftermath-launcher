param(
    [Parameter(Mandatory=$true)][string]$MusicDir,
    [string]$Jdk = 'C:\Program Files\Java\jdk-17'
)
$ErrorActionPreference = 'Stop'
$workDir = Split-Path -Parent $PSScriptRoot
$buildDir = Join-Path $workDir 'skin-build'
$testsDir = Join-Path $buildDir 'tests'
$agentJar = Join-Path $buildDir 'aftermath-skin.jar'
New-Item -ItemType Directory -Path $testsDir -Force | Out-Null
$sources = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'test') -Filter '*.java' -Recurse -File | ForEach-Object FullName)
& (Join-Path $Jdk 'bin\javac.exe') --release 8 -encoding UTF-8 -cp $agentJar -d $testsDir $sources
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
& (Join-Path $Jdk 'bin\java.exe') -cp "$testsDir;$agentJar" aftermath.skin.AudioSelfTest $MusicDir
if ($LASTEXITCODE -ne 0) { throw 'Audio test failed.' }
& (Join-Path $Jdk 'bin\java.exe') -cp "$testsDir;$agentJar" aftermath.skin.PlaylistSelfTest $MusicDir
if ($LASTEXITCODE -ne 0) { throw 'Playlist test failed.' }
