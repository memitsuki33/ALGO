param(
    [Parameter(Mandatory = $true)]
    [string]$AudioPath,
    [Parameter(Mandatory = $true)]
    [string]$StopSignalPath
)

$ErrorActionPreference = 'Stop'
$player = $null

try {
    $resolvedAudioPath = (Resolve-Path -LiteralPath $AudioPath).Path
    $playerType = [Windows.Media.Playback.MediaPlayer, Windows.Media.Playback, ContentType = WindowsRuntime]
    $sourceType = [Windows.Media.Core.MediaSource, Windows.Media.Core, ContentType = WindowsRuntime]

    $player = $playerType::new()
    $player.IsLoopingEnabled = $false
    $player.Volume = 1.0
    $player.Source = $sourceType::CreateFromUri([Uri]::new($resolvedAudioPath))
    $player.Play()

    $watch = [System.Diagnostics.Stopwatch]::StartNew()
    $started = $false
    $duration = [TimeSpan]::Zero
    while (-not (Test-Path -LiteralPath $StopSignalPath)) {
        $session = $player.PlaybackSession
        $state = $session.PlaybackState.ToString()
        if ($state -eq 'Playing') {
            if (-not $started) {
                $started = $true
                $watch.Restart()
            }
            if ($duration -eq [TimeSpan]::Zero) {
                $duration = $session.NaturalDuration
            }
            if ($duration -gt [TimeSpan]::Zero -and $watch.Elapsed -ge $duration) {
                break
            }
        } elseif ($started -and $state -ne 'Buffering' -and $state -ne 'Opening') {
            break
        }
        Start-Sleep -Milliseconds 50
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
