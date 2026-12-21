param([string]$GameDir='D:\Games\Project Aftermath\game', [string]$Jdk='C:\Program Files\Java\jdk-17')
$ErrorActionPreference='Stop'
$projectDir=$PSScriptRoot
$classpath=@(Get-ChildItem -LiteralPath (Join-Path $GameDir 'libraries') -Filter '*.jar' -Recurse -File | ForEach-Object {$_.FullName.Replace('\','/')}) -join ';'
$classes=Join-Path $projectDir 'classes'
New-Item -ItemType Directory $classes -Force | Out-Null
$arguments=@('--release','17','-encoding','UTF-8','-proc:none','-classpath',('"'+$classpath+'"'),'-d',('"'+$classes.Replace('\','/')+'"'))
$arguments+=@(Get-ChildItem (Join-Path $projectDir 'src') -Recurse -Filter '*.java' | ForEach-Object {'"'+$_.FullName.Replace('\','/')+'"'})
$argumentsFile=Join-Path $projectDir 'javac.args'
[IO.File]::WriteAllLines($argumentsFile,$arguments,[Text.UTF8Encoding]::new($false))
& (Join-Path $Jdk 'bin/javac.exe') ('@'+$argumentsFile)
if($LASTEXITCODE -ne 0){throw 'Presentation compilation failed'}
& (Join-Path $Jdk 'bin/jar.exe') cf (Join-Path $projectDir 'aftermath_presentation-1.0.0.jar') -C $classes . -C (Join-Path $projectDir 'resources') .
if($LASTEXITCODE -ne 0){throw 'Presentation packaging failed'}
