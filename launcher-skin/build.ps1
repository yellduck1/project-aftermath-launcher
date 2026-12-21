param([string]$Jdk = 'C:\Program Files\Java\jdk-17')
$ErrorActionPreference = 'Stop'
$sourceDir = $PSScriptRoot
$workDir = Split-Path -Parent $sourceDir
$buildDir = Join-Path $workDir 'skin-build'
$classesDir = Join-Path $buildDir 'classes'
$dependencyDir = Join-Path $workDir 'tools\jlayer'
New-Item -ItemType Directory -Path $buildDir,$classesDir -Force | Out-Null
$sourceFiles = @(Get-ChildItem -LiteralPath (Join-Path $sourceDir 'src') -Filter '*.java' -Recurse -File | ForEach-Object FullName)
& (Join-Path $Jdk 'bin\javac.exe') --release 8 -encoding UTF-8 -cp (Join-Path $dependencyDir 'jlayer-1.0.1.jar') -d $classesDir $sourceFiles
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }
Copy-Item -Path (Join-Path $sourceDir 'resources\*') -Destination $classesDir -Recurse -Force
Push-Location -LiteralPath $classesDir
try {
    & (Join-Path $Jdk 'bin\jar.exe') xf (Join-Path $dependencyDir 'jlayer-1.0.1.jar')
    if ($LASTEXITCODE -ne 0) { throw 'JLayer extraction failed.' }
} finally { Pop-Location }
& (Join-Path $Jdk 'bin\jar.exe') cfm (Join-Path $buildDir 'aftermath-skin.jar') (Join-Path $sourceDir 'MANIFEST.MF') -C $classesDir .
if ($LASTEXITCODE -ne 0) { throw 'Agent packaging failed.' }
Copy-Item -LiteralPath (Join-Path $dependencyDir 'jlayer-1.0.1-sources.jar') -Destination (Join-Path $buildDir 'jlayer-1.0.1-sources.jar') -Force
Copy-Item -LiteralPath (Join-Path $sourceDir 'THIRD-PARTY-NOTICES.txt') -Destination $buildDir -Force
Copy-Item -LiteralPath (Join-Path $sourceDir 'JLayer-LGPL-2.1.txt') -Destination $buildDir -Force
Get-Item -LiteralPath (Join-Path $buildDir 'aftermath-skin.jar') | Select-Object FullName,Length
