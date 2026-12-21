param([string]$Root,[string]$Installer,[string]$ExpectedHash,[long]$ExpectedSize,[string]$WaitPids)
$ErrorActionPreference='Stop'
$log=Join-Path (Split-Path -Parent $Installer) 'update-install.log'
try {
    $deadline=(Get-Date).AddHours(24)
    $watched=@($WaitPids.Split(',') | ForEach-Object {[int]$_})
    do {
        $running=@($watched | Where-Object {Get-Process -Id $_ -ErrorAction SilentlyContinue})
        if($running.Count -eq 0){break}
        if((Get-Date) -gt $deadline){throw 'Installation cancelled: launcher/game remained open for 24 hours.'}
        Start-Sleep -Seconds 2
    }while($true)
    if((Get-Item -LiteralPath $Installer).Length -ne $ExpectedSize -or (Get-FileHash -LiteralPath $Installer -Algorithm SHA256).Hash.ToLowerInvariant() -ne $ExpectedHash){throw 'Installer integrity check failed.'}
    $backup=Join-Path $Root ('updates\backups\'+(Get-Date -Format 'yyyyMMdd-HHmmss'))
    New-Item -ItemType Directory -Path $backup -Force | Out-Null
    foreach($relative in @('game\mods','game\config','game\options.txt','game\servers.dat','skin\music.properties')) {
        $source=Join-Path $Root $relative
        if(Test-Path -LiteralPath $source) {
            $target=Join-Path $backup $relative
            New-Item -ItemType Directory -Path (Split-Path -Parent $target) -Force | Out-Null
            Copy-Item -LiteralPath $source -Destination $target -Recurse -Force
        }
    }
    $arguments=@('/SILENT','/NORESTART','/SP-',('/DIR="'+$Root+'"'),('/LOG="'+$log+'"'))
    $setupProcess=Start-Process -FilePath $Installer -ArgumentList $arguments -WindowStyle Hidden -Wait -PassThru
    if($setupProcess.ExitCode -ne 0){throw ('Setup exit code: '+$setupProcess.ExitCode)}
    Start-Process -FilePath (Join-Path $Root 'LL.exe') -WorkingDirectory $Root -WindowStyle Hidden
}catch {
    $_.Exception.Message | Out-File -LiteralPath $log -Encoding utf8 -Append
    Add-Type -AssemblyName System.Windows.Forms
    [Windows.Forms.MessageBox]::Show(('Обновление не установлено. Файлы игры сохранены.'+[Environment]::NewLine+$_.Exception.Message),'Project Aftermath') | Out-Null
    exit 1
}
