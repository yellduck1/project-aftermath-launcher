#Requires -Version 7.0
param([Parameter(Mandatory)][string]$Version,[Parameter(Mandatory)][string]$ReleaseDirectory,[string]$Notes='Обновление Project Aftermath.')
$ErrorActionPreference='Stop'
$repoFolder=Split-Path -Parent $PSScriptRoot
$local=Get-Content -LiteralPath (Join-Path $repoFolder '.publisher.local.json') -Raw | ConvertFrom-Json
$gh=$local.gh;$repo='yellduck1/project-aftermath-launcher'
$required=@('Project-Aftermath-Setup.exe','update.properties','update.properties.sig','Project-Aftermath-Setup.sha256')
foreach($name in $required){if(-not(Test-Path -LiteralPath (Join-Path $ReleaseDirectory $name))){throw ('Missing release asset: '+$name)}}
& $gh release view ('v'+$Version) --repo $repo *> $null
if($LASTEXITCODE -eq 0){throw 'This release version already exists. Publish a new version instead of replacing a released installer.'}
$notesFile=Join-Path $ReleaseDirectory 'release-notes.md'
$body="## Project Aftermath $Version`n`n$Notes`n`n### Скачать`nProject-Aftermath-Setup.exe — установщик с модами и музыкой.`n`nУстановка поверх существующей папки сохраняет миры и пользовательские настройки.`nОбновления внутри лаунчера доступны начиная с версии 1.2.0.`n"
[IO.File]::WriteAllText($notesFile,$body,[Text.UTF8Encoding]::new($false))
$assets=@($required | ForEach-Object {Join-Path $ReleaseDirectory $_})
& $gh release create ('v'+$Version) @assets --repo $repo --title ('Project Aftermath '+$Version) --notes-file $notesFile --draft
if($LASTEXITCODE -ne 0){throw 'Draft release creation/upload failed.'}
$remote=& $gh release view ('v'+$Version) --repo $repo --json assets | ConvertFrom-Json
foreach($name in $required){$asset=$remote.assets | Where-Object name -eq $name;if(-not $asset -or $asset.size -ne (Get-Item -LiteralPath (Join-Path $ReleaseDirectory $name)).Length){throw ('Uploaded asset verification failed: '+$name)}}
& $gh release edit ('v'+$Version) --repo $repo --draft=false --latest
if($LASTEXITCODE -ne 0){throw 'Release publication failed.'}
