#Requires -Version 7.0
param([string]$Version,[string]$Notes='Обновление модов и оформления Project Aftermath.',[switch]$PrepareOnly)
$ErrorActionPreference='Stop'
$repository='yellduck1/project-aftermath-launcher'
$repoFolder=Split-Path -Parent $PSScriptRoot
$localFile=Join-Path $repoFolder '.publisher.local.json'
if(-not(Test-Path -LiteralPath $localFile)){throw 'Local publisher settings are missing. Restore .publisher.local.json from the publisher workstation.'}
$local=Get-Content -LiteralPath $localFile -Raw | ConvertFrom-Json
$gh=$local.gh
if(-not(Test-Path -LiteralPath $gh)){throw 'GitHub CLI is missing.'}
if(-not $PrepareOnly -or -not $Version) {
    & $gh auth status --hostname github.com *> $null
    if($LASTEXITCODE -ne 0){& $gh auth login --hostname github.com --git-protocol https --web; if($LASTEXITCODE -ne 0){throw 'GitHub sign-in did not finish.'}}
}
if(-not $Version) {
    $latest=& $gh api ('repos/'+$repository+'/releases/latest') --jq '.tag_name' 2>$null
    if($LASTEXITCODE -ne 0){$Version='1.2.0'}else{
        $numbers=$latest.TrimStart('v').Split('.')
        $Version=('{0}.{1}.{2}' -f $numbers[0],$numbers[1],([int]$numbers[2]+1))
    }
}
if($Version -notmatch '^\d{1,6}\.\d{1,6}\.\d{1,6}$'){throw 'Use a version like 1.2.1.'}
$workspace=$local.workspace
$versionFile=Join-Path $workspace 'work/skin-src/resources/aftermath/release.version'
[IO.File]::WriteAllText($versionFile,$Version+[Environment]::NewLine,[Text.Encoding]::ASCII)
& (Join-Path $workspace 'work/skin-src/build.ps1')
if($LASTEXITCODE -ne 0){throw 'Launcher build failed.'}
$built=Join-Path $workspace 'work/skin-build/aftermath-skin.jar'
foreach($relative in @('work/stage/app/skin/aftermath-skin.jar','work/music-release/app/skin/aftermath-skin.jar')) {
    $target=Join-Path $workspace $relative
    if(Test-Path -LiteralPath $target){Remove-Item -LiteralPath $target}
    Copy-Item -LiteralPath $built -Destination $target
}
Push-Location -LiteralPath $workspace
try {
    & python work/menu-update/stage_update.py --presentation-only
    if($LASTEXITCODE -ne 0){throw 'Source archive preparation failed.'}
    & python work/catalog-release/prepare.py
    if($LASTEXITCODE -ne 0){throw 'Client snapshot failed.'}
    & (Join-Path $workspace 'work/tools/inno/app/ISCC.exe') ('/DReleaseVersion='+$Version) (Join-Path $workspace 'work/music-release/setup.iss') *> (Join-Path $workspace 'work/github-publisher/build.log')
    if($LASTEXITCODE -ne 0){throw 'Installer compilation failed. See work/github-publisher/build.log.'}
    $extracted=Join-Path $workspace ('work/github-publisher/verify-'+$Version+'-'+(Get-Date -Format 'yyyyMMdd-HHmmss'))
    & (Join-Path $workspace 'work/tools/innoextract/innoextract.exe') --silent --output-dir $extracted (Join-Path $workspace 'outputs/Project-Aftermath-Setup.exe') *> (Join-Path $workspace 'work/github-publisher/extract.log')
    if($LASTEXITCODE -ne 0){throw 'Installer extraction failed.'}
    & python work/catalog-release/verify.py $extracted
    if($LASTEXITCODE -ne 0){throw 'Installer payload verification failed.'}
}finally{Pop-Location}
$installer=Join-Path $workspace 'outputs/Project-Aftermath-Setup.exe'
$releaseFolder=Join-Path $workspace ('work/github-publisher/releases/'+$Version)
New-Item -ItemType Directory -Path $releaseFolder -Force | Out-Null
Copy-Item -LiteralPath $installer -Destination (Join-Path $releaseFolder 'Project-Aftermath-Setup.exe') -Force
& (Join-Path $PSScriptRoot 'Sign-Release.ps1') -Version $Version -Installer (Join-Path $releaseFolder 'Project-Aftermath-Setup.exe') -Notes $Notes -OutputDirectory $releaseFolder
if($PrepareOnly){Write-Output ('Prepared release: '+$releaseFolder);return}
& (Join-Path $PSScriptRoot 'Upload-Release.ps1') -Version $Version -ReleaseDirectory $releaseFolder -Notes $Notes
if($LASTEXITCODE -ne 0){throw 'Release upload failed.'}
Write-Output ('Published https://github.com/'+$repository+'/releases/tag/v'+$Version)
