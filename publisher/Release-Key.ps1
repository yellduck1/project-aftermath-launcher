#Requires -Version 7.0
$ErrorActionPreference='Stop'
function Get-AftermathSigner {
    $keyFolder=Join-Path $env:LOCALAPPDATA 'Project Aftermath Publisher'
    New-Item -ItemType Directory -Path $keyFolder -Force | Out-Null
    $keyFile=Join-Path $keyFolder 'release-key.dpapi'
    $rsa=[Security.Cryptography.RSA]::Create(3072)
    if(Test-Path -LiteralPath $keyFile) {
        $privateBytes=[Security.Cryptography.ProtectedData]::Unprotect([IO.File]::ReadAllBytes($keyFile),$null,[Security.Cryptography.DataProtectionScope]::CurrentUser)
        $read=0
        $rsa.ImportPkcs8PrivateKey($privateBytes,[ref]$read)
        [Array]::Clear($privateBytes,0,$privateBytes.Length)
    } else {
        $privateBytes=$rsa.ExportPkcs8PrivateKey()
        [IO.File]::WriteAllBytes($keyFile,[Security.Cryptography.ProtectedData]::Protect($privateBytes,$null,[Security.Cryptography.DataProtectionScope]::CurrentUser))
        [Array]::Clear($privateBytes,0,$privateBytes.Length)
    }
    return $rsa
}
