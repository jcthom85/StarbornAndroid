# Shared by the World 1 and World 2 content validators.
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$assets = Join-Path $root "app/src/main/assets"
$assetPackAssets = Join-Path $root "world_assets/src/main/assets"
$rawDir = Join-Path $root "app/src/main/res/raw"
$assetAudioDir = Join-Path $assetPackAssets "audio"
$minImageBytes = 4096
$minAudioBytes = 4096
$pngSignature = [byte[]](0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

function Read-AssetJson($name) {
    Get-Content (Join-Path $assets $name) -Raw | ConvertFrom-Json
}

function As-Array($value) {
    if ($null -eq $value) { return @() }
    if ($value -is [System.Array]) { return $value }
    return @($value)
}

function Read-FileHeader($path, [int]$count) {
    if (-not (Test-Path -LiteralPath $path)) { return $null }
    $stream = [System.IO.File]::OpenRead($path)
    try {
        $buffer = [byte[]]::new($count)
        $read = $stream.Read($buffer, 0, $count)
        if ($read -lt $count) { return $null }
        return ,$buffer
    } finally {
        $stream.Dispose()
    }
}

function Read-BigEndianUInt32($bytes, [int]$offset) {
    return ([uint32]$bytes[$offset] -shl 24) -bor ([uint32]$bytes[$offset + 1] -shl 16) -bor ([uint32]$bytes[$offset + 2] -shl 8) -bor [uint32]$bytes[$offset + 3]
}

function Get-PngInfo($path) {
    $header = Read-FileHeader $path 24
    if ($null -eq $header) {
        return [pscustomobject]@{ Valid = $false; Width = 0; Height = 0; Reason = "file is shorter than a PNG header" }
    }
    for ($i = 0; $i -lt $pngSignature.Length; $i++) {
        if ($header[$i] -ne $pngSignature[$i]) {
            return [pscustomobject]@{ Valid = $false; Width = 0; Height = 0; Reason = "missing PNG signature" }
        }
    }
    $chunkName = [System.Text.Encoding]::ASCII.GetString($header, 12, 4)
    if ($chunkName -ne "IHDR") {
        return [pscustomobject]@{ Valid = $false; Width = 0; Height = 0; Reason = "missing IHDR chunk" }
    }
    return [pscustomobject]@{
        Valid = $true
        Width = [int](Read-BigEndianUInt32 $header 16)
        Height = [int](Read-BigEndianUInt32 $header 20)
        Reason = ""
    }
}

function Read-LittleEndianUInt24($bytes, [int]$offset) {
    return [uint32]$bytes[$offset] -bor ([uint32]$bytes[$offset + 1] -shl 8) -bor ([uint32]$bytes[$offset + 2] -shl 16)
}

function Read-LittleEndianUInt16($bytes, [int]$offset) {
    return [uint32]$bytes[$offset] -bor ([uint32]$bytes[$offset + 1] -shl 8)
}

# Room and node art ships as lossy WebP. Without this the dimension guard below silently stops
# checking the moment an asset is converted, which is exactly when a bad export would slip through.
function Get-WebPInfo($path) {
    $header = Read-FileHeader $path 32
    if ($null -eq $header) {
        return [pscustomobject]@{ Valid = $false; Width = 0; Height = 0; Reason = "file is shorter than a WebP header" }
    }
    $riff = [System.Text.Encoding]::ASCII.GetString($header, 0, 4)
    $webp = [System.Text.Encoding]::ASCII.GetString($header, 8, 4)
    if ($riff -ne "RIFF" -or $webp -ne "WEBP") {
        return [pscustomobject]@{ Valid = $false; Width = 0; Height = 0; Reason = "missing RIFF/WEBP signature" }
    }
    $fourCC = [System.Text.Encoding]::ASCII.GetString($header, 12, 4)
    switch ($fourCC) {
        "VP8X" {
            # Extended format: 24-bit canvas width-1 / height-1 at offset 24.
            return [pscustomobject]@{
                Valid = $true
                Width = [int]((Read-LittleEndianUInt24 $header 24) + 1)
                Height = [int]((Read-LittleEndianUInt24 $header 27) + 1)
                Reason = ""
            }
        }
        "VP8 " {
            # Simple lossy: 3-byte start code 9D 01 2A, then 14-bit width / height.
            if ($header[23] -ne 0x9D -or $header[24] -ne 0x01 -or $header[25] -ne 0x2A) {
                return [pscustomobject]@{ Valid = $false; Width = 0; Height = 0; Reason = "missing VP8 start code" }
            }
            return [pscustomobject]@{
                Valid = $true
                Width = [int]((Read-LittleEndianUInt16 $header 26) -band 0x3FFF)
                Height = [int]((Read-LittleEndianUInt16 $header 28) -band 0x3FFF)
                Reason = ""
            }
        }
        "VP8L" {
            # Lossless: signature byte 0x2F, then 14-bit width-1 / height-1 bit-packed.
            if ($header[20] -ne 0x2F) {
                return [pscustomobject]@{ Valid = $false; Width = 0; Height = 0; Reason = "missing VP8L signature" }
            }
            $bits = [uint32]$header[21] -bor ([uint32]$header[22] -shl 8) -bor ([uint32]$header[23] -shl 16) -bor ([uint32]$header[24] -shl 24)
            return [pscustomobject]@{
                Valid = $true
                Width = [int](($bits -band 0x3FFF) + 1)
                Height = [int](((($bits -shr 14)) -band 0x3FFF) + 1)
                Reason = ""
            }
        }
        default {
            return [pscustomobject]@{ Valid = $false; Width = 0; Height = 0; Reason = "unrecognized WebP chunk '$fourCC'" }
        }
    }
}

function Get-AssetFile($relativePath) {
    if ([string]::IsNullOrWhiteSpace($relativePath)) { return $null }
    foreach ($assetRoot in @($assets, $assetPackAssets)) {
        $path = Join-Path $assetRoot $relativePath
        if (Test-Path -LiteralPath $path) {
            return Get-Item -LiteralPath $path
        }
    }
    return $null
}

function Has-Asset($relativePath) {
    return $null -ne (Get-AssetFile $relativePath)
}

function Validate-ImageAsset($label, $relativePath, [int]$minimumWidth, [int]$minimumHeight) {
    if ([string]::IsNullOrWhiteSpace($relativePath)) {
        $warnings.Add("Missing $worldLabel image: $label has no path.")
        return
    }
    $file = Get-AssetFile $relativePath
    if ($null -eq $file) {
        $warnings.Add("Missing $worldLabel image: $label -> $relativePath")
        return
    }
    if ($file.Length -lt $minImageBytes) {
        $warnings.Add("Invalid $worldLabel image: $label -> $relativePath is only $($file.Length) bytes.")
    }
    if ($file.Extension -ieq ".png" -or $file.Extension -ieq ".webp") {
        $info = if ($file.Extension -ieq ".png") { Get-PngInfo $file.FullName } else { Get-WebPInfo $file.FullName }
        if (-not $info.Valid) {
            $warnings.Add("Invalid $worldLabel image: $label -> $relativePath ($($info.Reason)).")
        } elseif ($info.Width -lt $minimumWidth -or $info.Height -lt $minimumHeight) {
            $warnings.Add("Invalid $worldLabel image: $label -> $relativePath is $($info.Width)x$($info.Height), expected at least ${minimumWidth}x${minimumHeight}.")
        }
    } elseif ($file.Extension -notin @(".jpg", ".jpeg")) {
        $warnings.Add("Invalid $worldLabel image: $label -> $relativePath uses unsupported extension '$($file.Extension)'.")
    }
}

function Normalize-CueId($cueId) {
    if ([string]::IsNullOrWhiteSpace($cueId)) { return $null }
    return $cueId.Trim().ToLowerInvariant().Replace('-', '_')
}

function Get-RawAudioFile($cueId) {
    $name = Normalize-CueId $cueId
    if (-not $name) { return $null }
    foreach ($dir in @($rawDir, $assetAudioDir)) {
        if (-not (Test-Path -LiteralPath $dir)) { continue }
        $found = Get-ChildItem -LiteralPath $dir -File -ErrorAction SilentlyContinue | Where-Object { $_.BaseName -eq $name } | Select-Object -First 1
        if ($null -ne $found) { return $found }
    }
    return $null
}

function Has-RawAudio($cueId) {
    return $null -ne (Get-RawAudioFile $cueId)
}

function Validate-RawAudio($cueId) {
    if ([string]::IsNullOrWhiteSpace($cueId)) { return }
    $file = Get-RawAudioFile $cueId
    if ($null -eq $file) {
        $warnings.Add("Missing raw audio resource for $worldLabel cue: $cueId")
        return
    }
    if ($file.Length -lt $minAudioBytes) {
        $warnings.Add("Invalid raw audio resource for $worldLabel cue '$cueId': $($file.Name) is only $($file.Length) bytes.")
        return
    }
    $header = Read-FileHeader $file.FullName 12
    if ($null -eq $header) {
        $warnings.Add("Invalid raw audio resource for $worldLabel cue '$cueId': $($file.Name) is too short to inspect.")
        return
    }
    if ($file.Extension -ieq ".mp3") {
        $hasId3 = [System.Text.Encoding]::ASCII.GetString($header, 0, 3) -eq "ID3"
        $hasFrameSync = $header[0] -eq 0xFF -and (($header[1] -band 0xE0) -eq 0xE0)
        if (-not ($hasId3 -or $hasFrameSync)) {
            $warnings.Add("Invalid raw audio resource for $worldLabel cue '$cueId': $($file.Name) is not a recognizable MP3.")
        }
    } elseif ($file.Extension -ieq ".wav") {
        $riff = [System.Text.Encoding]::ASCII.GetString($header, 0, 4)
        $wave = [System.Text.Encoding]::ASCII.GetString($header, 8, 4)
        if ($riff -ne "RIFF" -or $wave -ne "WAVE") {
            $warnings.Add("Invalid raw audio resource for $worldLabel cue '$cueId': $($file.Name) is not a recognizable WAV.")
        }
    } else {
        $warnings.Add("Invalid raw audio resource for $worldLabel cue '$cueId': unsupported extension '$($file.Extension)'.")
    }
}

function Add-SetValue($set, $value) {
    if (-not [string]::IsNullOrWhiteSpace($value)) { [void]$set.Add($value) }
}

function Split-CueLayers($cueId) {
    if ([string]::IsNullOrWhiteSpace($cueId)) { return @() }
    return @(([string]$cueId) -split '[+,;]' | ForEach-Object { $_.Trim() } | Where-Object { $_ })
}

function Get-JsonPropertyValue($object, [string]$name) {
    if ($null -eq $object -or [string]::IsNullOrWhiteSpace($name)) { return $null }
    $property = $object.PSObject.Properties[$name]
    if ($null -eq $property) { return $null }
    return [string]$property.Value
}

function Get-OppositeDirection([string]$direction) {
    switch ($direction) {
        "north" { return "south" }
        "south" { return "north" }
        "east" { return "west" }
        "west" { return "east" }
        default { return $null }
    }
}

function Get-RoomConnection($room, [string]$direction) {
    if ($null -eq $room -or $null -eq $room.connections) { return $null }
    $property = $room.connections.PSObject.Properties[$direction]
    if ($null -eq $property) { return $null }
    return [string]$property.Value
}

function Has-PlaceholderCopy($text) {
    if ([string]::IsNullOrWhiteSpace($text)) { return $false }
    return [regex]::IsMatch(
        [string]$text,
        "(?i)\b(placeholder|todo|tbd|fixme|lorem ipsum|demo)\b|\(default\)|\bdefault\):|'\`$scene_id'"
    )
}

function Get-InlineActionNameVariants([string]$label) {
    if ([string]::IsNullOrWhiteSpace($label)) { return @() }
    $variants = New-Object System.Collections.Generic.List[string]
    [void]$variants.Add($label)

    $dashNormalized = $label.Replace("-", " ")
    if ($dashNormalized -ne $label) { [void]$variants.Add($dashNormalized) }

    $apostropheNormalized = $label.Replace([string][char]0x2019, "'")
    if ($apostropheNormalized -ne $label) { [void]$variants.Add($apostropheNormalized) }

    return @($variants | Select-Object -Unique)
}

function Test-InlineActionNameAppearsInDescription([string]$label, [string]$description) {
    if ([string]::IsNullOrWhiteSpace($label) -or [string]::IsNullOrWhiteSpace($description)) { return $false }
    $haystack = $description.ToLowerInvariant()
    foreach ($variant in Get-InlineActionNameVariants $label) {
        if ([string]::IsNullOrWhiteSpace($variant)) { continue }
        if ($haystack.Contains($variant.ToLowerInvariant())) { return $true }
    }
    return $false
}

function Validate-PolishedCopy($context, $text) {
    if (Has-PlaceholderCopy $text) {
        $errors.Add("$context contains placeholder copy: '$text'.")
    }
}

function Validate-RequiredCopy($context, $text) {
    if ([string]::IsNullOrWhiteSpace($text)) {
        $errors.Add("$context is missing display copy.")
        return
    }
    Validate-PolishedCopy $context $text
}

function Validate-OptionalCopy($context, $text) {
    if (-not [string]::IsNullOrWhiteSpace($text)) {
        Validate-PolishedCopy $context $text
    }
}

$hubs = Read-AssetJson "hubs.json"
$nodes = Read-AssetJson "hub_nodes.json"
$rooms = Read-AssetJson "rooms.json"
$items = Read-AssetJson "items.json"
$enemies = Read-AssetJson "enemies.json"
$npcs = Read-AssetJson "npcs.json"
$characters = Read-AssetJson "characters.json"
$milestones = Read-AssetJson "milestones.json"
$audioCatalog = Read-AssetJson "audio_catalog.json"
$audioBindings = Read-AssetJson "audio_bindings.json"

$errors = New-Object System.Collections.Generic.List[string]
$warnings = New-Object System.Collections.Generic.List[string]
