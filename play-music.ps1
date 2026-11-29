param(
    [Parameter(Mandatory = $true)]
    [string]$AudioPath,
    [Parameter(Mandatory = $true)]
    [string]$StopSignalPath,
    [Parameter(Mandatory = $true)]
    [string]$PauseSignalPath,
    [Parameter(Mandatory = $true)]
    [string]$DuckSignalPath,
    [Parameter(Mandatory = $true)]
    [long]$ParentProcessId,
    [Parameter(Mandatory = $true)]
    [long]$ParentJvmStartTime
)

$ErrorActionPreference = 'Stop'
$player = $null
$isPaused = $false
$unixEpoch = [datetime]::SpecifyKind([datetime]'1970-01-01', [DateTimeKind]::Utc)

try {
    $resolvedAudioPath = (Resolve-Path -LiteralPath $AudioPath).Path
    $playerType = [Windows.Media.Playback.MediaPlayer, Windows.Media.Playback, ContentType = WindowsRuntime]
    $sourceType = [Windows.Media.Core.MediaSource, Windows.Media.Core, ContentType = WindowsRuntime]

    $player = $playerType::new()
    $player.IsLoopingEnabled = $true
    $player.Volume = 0.35
    $player.Source = $sourceType::CreateFromUri([Uri]::new($resolvedAudioPath))
    $player.Play()

    while (-not (Test-Path -LiteralPath $StopSignalPath)) {
        $parentProcess = Get-Process -Id $ParentProcessId -ErrorAction SilentlyContinue
        if ($null -eq $parentProcess) {
            break
        }
        $parentStartTimeUtc = $parentProcess.StartTime.ToUniversalTime()
        $parentStartTime = [long]($parentStartTimeUtc.Subtract($unixEpoch).TotalMilliseconds)
        if ([Math]::Abs($parentStartTime - $ParentJvmStartTime) -gt 10000) {
            break
        }

        $shouldPause = Test-Path -LiteralPath $PauseSignalPath
        if ($shouldPause -and -not $isPaused) {
            $player.Pause()
            $isPaused = $true
        } elseif (-not $shouldPause -and $isPaused) {
            $player.Play()
            $isPaused = $false
        }
        if (-not $isPaused) {
            if (Test-Path -LiteralPath $DuckSignalPath) {
                $player.Volume = 0.10
            } else {
                $player.Volume = 0.35
            }
        }
        Start-Sleep -Milliseconds 100
    }
}
finally {
    if ($null -ne $player) {
        try {
            $player.Pause()
        }
        finally {
            $player.Dispose()
        }
    }
}
