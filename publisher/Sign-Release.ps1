#Requires -Version 7.0
param([Parameter(Mandatory)][string]$Version,[Parameter(Mandatory)][string]$Installer,[Parameter(Mandatory)][string]$OutputDirectory,[string]$Notes='Обновление Project Aftermath.')
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'Release-Key.ps1')
if($Version -notmatch '^\d{1,6}\.\d{1,6}\.\d{1,6}$'){throw 'Invalid release version.'}
$repo='yellduck1/project-aftermath-launcher'
New-Item -ItemType Directory $OutputDirectory -Force | Out-Null
$hash=(Get-FileHash -LiteralPath $Installer -Algorithm SHA256).Hash.ToLowerInvariant()
$size=(Get-Item -LiteralPath $Installer).Length
$escapedNotes=$Notes.Replace('\','\\').Replace("`r",'').Replace("`n",'\n')
$manifest="format=1`nversion=$Version`ninstaller.url=https://github.com/$repo/releases/download/v$Version/Project-Aftermath-Setup.exe`ninstaller.sha256=$hash`ninstaller.size=$size`nnotes=$escapedNotes`n"
$bytes=[Text.UTF8Encoding]::new($false).GetBytes($manifest)
$signer=Get-AftermathSigner
try {
    $pinned=[IO.File]::ReadAllBytes((Join-Path (Split-Path -Parent $PSScriptRoot) 'update-public-key.der'))
    if([Convert]::ToBase64String($pinned) -ne [Convert]::ToBase64String($signer.ExportSubjectPublicKeyInfo())){throw 'Signing key does not match the launcher public key. Do not rotate the key without migrating clients.'}
    $signature=$signer.SignData($bytes,[Security.Cryptography.HashAlgorithmName]::SHA256,[Security.Cryptography.RSASignaturePadding]::Pkcs1)
    [IO.File]::WriteAllBytes((Join-Path $OutputDirectory 'update.properties'),$bytes)
    [IO.File]::WriteAllBytes((Join-Path $OutputDirectory 'update.properties.sig'),$signature)
    [IO.File]::WriteAllText((Join-Path $OutputDirectory 'Project-Aftermath-Setup.sha256'),$hash+'  Project-Aftermath-Setup.exe'+[Environment]::NewLine,[Text.Encoding]::ASCII)
}finally{$signer.Dispose()}
Write-Output ('Signed release '+$Version+' ('+$size+' bytes)')
