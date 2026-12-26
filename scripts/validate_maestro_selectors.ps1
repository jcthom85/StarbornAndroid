# Checks Maestro flow selectors that quote authored game content against the
# assets those strings came from.
#
# The Maestro suite rotted badly through mid-2026: a canon migration rewrote
# dialogue and room prose, and several flows kept asserting the old wording.
# Nothing linked the two, so the breakage was invisible until a device run.
# This validator closes that gap the same way validate_world1_content.ps1's
# -StrictInlineActions links room actions to room descriptions.
#
# It deliberately only inspects selectors that look like authored prose --
# long, sentence-like strings -- because UI chrome ("CONTINUE", "MENU") lives in
# Kotlin, not in the asset JSON, and would produce nothing but false positives.
#
# Exit code 1 on findings when -Strict is passed; otherwise warnings only.

param(
    [switch]$Strict,
    [switch]$IncludeHistorical
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot 'explicit_action_references.ps1')
$root = Split-Path -Parent $PSScriptRoot
$assets = Join-Path $root "app/src/main/assets"
$flowDir = Join-Path $root "playtests/maestro"

function Read-AssetText($name) {
    $path = Join-Path $assets $name
    if (-not (Test-Path $path)) { return "" }
    return (Get-Content $path -Raw)
}

# One haystack of every string the flows could legitimately quote: authored
# content from the assets, plus UI chrome (labels, contentDescriptions) which
# lives in Kotlin. A selector missing from BOTH is the real signal -- copy that
# was rewritten or removed and left a flow behind.
$sourceDirs = @(
    Join-Path $root "app/src/main/java"
    Join-Path $root "gameRuntime/src/main/kotlin"
    Join-Path $root "shared/src"
)
$sourceText = $sourceDirs | Where-Object { Test-Path $_ } |
    Get-ChildItem -Filter *.kt -Recurse |
    ForEach-Object { Get-Content $_.FullName -Raw }

$haystack = @(
    Read-AssetText "dialogue.json"
    Read-AssetText "rooms.json"
    Read-AssetText "events.json"
    Read-AssetText "quests.json"
    Read-AssetText "cinematics.json"
    Read-AssetText "items.json"
    Read-AssetText "tutorial_scripts.json"
    Read-AssetText "npcs.json"
    Read-AssetText "milestones.json"
    Read-AssetText "shops.json"
    Read-AssetText "hub_node_descriptions.json"
    Read-AssetText "hubs.json"
    Read-AssetText "hub_nodes.json"
    Read-AssetText "skills.json"
    Read-AssetText "enemies.json"
    Read-AssetText "statuses.json"
    Read-AssetText "recipes_tinkering.json"
    Read-AssetText "recipes_cooking.json"
    Read-AssetText "recipes_fishing.json"
    Read-AssetText "tuning_puzzles.json"
    ($sourceText -join "`n")
) -join "`n"

# JSON escapes apostrophes/quotes; normalise so "Loader's idle" matches.
$normalizedHaystack = $haystack -replace '\\"', '"' -replace '\\u0027', "'"
$normalizedHaystack = ConvertTo-RenderedReferenceText $normalizedHaystack

# Expand only the cooldown formatter's actual template, not an allowlist of
# expected labels. Copy changes still invalidate old selectors. Numerical
# correctness remains covered by AbilityCooldownLabelTest and device flows.
$cooldownSource = Get-Content (Join-Path $root "gameRuntime/src/main/kotlin/com/example/starborn/domain/combat/CombatClarity.kt") -Raw
$cooldownTemplate = [regex]::Match($cooldownSource, '"\$\{countLabel\(effective\)\}([^"\r\n]*)"')
if ($cooldownTemplate.Success) {
    $cooldownSuffix = $cooldownTemplate.Groups[1].Value
    $normalizedHaystack += "`n1 turn$cooldownSuffix`n2 turns$cooldownSuffix"
}

# Map accessibility text combines an authored room title and a status in Kotlin.
# Expand the current-location prefix only while the formatter still builds that pair.
$mapSource = Join-Path $root "shared/src/androidJvmMain/kotlin/com/example/starborn/ui/map/MapPresentation.kt"
if (Test-Path $mapSource) {
    $formatter = [regex]::Match((Get-Content $mapSource -Raw),
        '(?s)fun mapRoomDescription\([^)]*\): String = buildList \{\s*add\(cell\.title\)\s*add\(when \{\s*cell\.isCurrent -> "([^"]+)"[^\n]*\n.*?\n\}\.joinToString\("([^"]+)"\)')
    if ($formatter.Success) {
        $suffix = $formatter.Groups[2].Value + $formatter.Groups[1].Value
        $labels = foreach ($room in ((Read-AssetText "rooms.json") | ConvertFrom-Json)) {
            if ($room.title) { $room.title + $suffix }
        }
        $normalizedHaystack += [Environment]::NewLine + ($labels -join [Environment]::NewLine)
    }
}

$findings = New-Object System.Collections.Generic.List[string]
$checked = 0

function Test-AuthoredSelector([string]$Probe) {
    if ($normalizedHaystack.Contains($Probe)) { return $true }
    # Selectors are regex: apostrophe wildcards and alternatives are legitimate.
    try { return [regex]::IsMatch($normalizedHaystack, $Probe, [System.Text.RegularExpressions.RegexOptions]::CultureInvariant, [TimeSpan]::FromSeconds(1)) }
    catch { return $false }
}

function Get-SupportedSuiteFlows([string]$maestroRoot) {
    $manifestPath = Join-Path $maestroRoot "suites.json"
    if (-not (Test-Path -LiteralPath $manifestPath)) {
        return @(Get-ChildItem -Path $maestroRoot -Filter *.yaml -Recurse)
    }
    $manifest = Get-Content -LiteralPath $manifestPath -Raw | ConvertFrom-Json
    $visited = New-Object System.Collections.Generic.HashSet[string]([System.StringComparer]::OrdinalIgnoreCase)
    $queue = [System.Collections.Generic.Queue[string]]::new()
    foreach ($suiteProp in $manifest.suites.PSObject.Properties) {
        $entryPath = [IO.Path]::GetFullPath((Join-Path $maestroRoot ([string]$suiteProp.Value.flow)))
        if (Test-Path -LiteralPath $entryPath) {
            if ($visited.Add($entryPath)) { $queue.Enqueue($entryPath) }
        }
    }
    while ($queue.Count -gt 0) {
        $current = $queue.Dequeue()
        $dir = Split-Path -Parent $current
        $uncommented = (Get-Content -LiteralPath $current) | Where-Object { $_ -notmatch '^\s*#' }
        foreach ($line in $uncommented) {
            foreach ($match in [regex]::Matches($line, '\b(?:runFlow|file)\s*:\s*["'']?([^"''\r\n#,}]+\.yaml)\b')) {
                $childRel = $match.Groups[1].Value.Trim()
                $childFull = [IO.Path]::GetFullPath((Join-Path $dir $childRel))
                if ($childFull.StartsWith($maestroRoot, [System.StringComparison]::OrdinalIgnoreCase) -and (Test-Path -LiteralPath $childFull)) {
                    if ($visited.Add($childFull)) { $queue.Enqueue($childFull) }
                }
            }
        }
    }
    return @($visited | Sort-Object | ForEach-Object { Get-Item -LiteralPath $_ })
}

$targetFlows = if ($IncludeHistorical) {
    @(Get-ChildItem -Path $flowDir -Filter *.yaml -Recurse)
} else {
    Get-SupportedSuiteFlows ([IO.Path]::GetFullPath($flowDir))
}

foreach ($flow in $targetFlows) {
    $lines = Get-Content $flow.FullName
    for ($i = 0; $i -lt $lines.Count; $i++) {
        $line = $lines[$i]
        if ($line -match '^\s*#') { continue }

        # Only selector-bearing directives. notVisible/assertNotVisible are
        # excluded on purpose: asserting the absence of a string that no longer
        # exists anywhere is legitimate (and often the point of the assertion).
        if ($line -match '(notVisible:|assertNotVisible:)') { continue }
        if ($line -notmatch '(visible:|tapOn:|assertVisible:)\s*"(.+)"\s*$') { continue }
        $selector = $Matches[2]

        # Strip regex affixes the flows use for partial matching.
        $probe = $selector -replace '^\.\*', '' -replace '\.\*$', ''

        # Heuristic: authored prose only. Skip short labels and UI chrome.
        if ($probe.Length -lt 25) { continue }
        if ($probe -notmatch '\s') { continue }
        if ($probe -cmatch '^[A-Z0-9 ,&:''-]+$') { continue }   # ALL-CAPS headers
        # Interior regex wildcards mean the literal never appears contiguously, so
        # the whole selector cannot be matched as one string. Check each literal
        # segment between wildcards instead -- skipping these outright is exactly
        # where drift hides (a renamed line inside ".*A.*B.*" went undetected).
        if ($probe -match '\.\*') {
            # Segments use a lower bar than whole selectors, and deliberately do NOT
            # skip ALL-CAPS: system/PA lines like "SOURCE BEAST CONTAINMENT BREACH"
            # are authored copy that changes. The ALL-CAPS filter was only needed
            # before the Kotlin source joined the haystack; real UI chrome now
            # matches there instead of being reported.
            foreach ($segment in ($probe -split '\.\*')) {
                $seg = $segment.Trim()
                if ($seg.Length -lt 12) { continue }
                if ($seg -notmatch '\s') { continue }
                $checked++
                if (-not (Test-AuthoredSelector $seg)) {
                    $findings.Add("$($flow.Name) line $($i + 1): selector segment not found in any authored asset -- `"$seg`"")
                }
            }
            continue
        }

        # Labels the UI composes at runtime ("Item acquired: $item") never exist
        # as a whole literal in either source or assets; only the prefix does.
        $composed = $false
        foreach ($prefix in @(
            "Item acquired:", "Acquired ", "Craft ", "Dismiss ", "Engage ",
            "Save Slot", "Load Slot", "Details for ", "Travel ", "Enter ", "Auto-Fill "
        )) {
            if ($probe.StartsWith($prefix)) { $composed = $true; break }
        }
        if ($composed) { continue }

        $checked++
        if (Test-AuthoredSelector $probe) { continue }

        $rel = $flow.Name
        $findings.Add("$rel line $($i + 1): selector text not found in any authored asset -- `"$probe`"")
    }
}

foreach ($finding in $findings) { Write-Warning $finding }

if ($findings.Count -gt 0) {
    Write-Host ""
    Write-Host "Maestro selector validation: $($findings.Count) selector(s) quote prose that no longer exists in the assets."
    Write-Host "Either the copy was rewritten (update the flow) or the selector was always wrong."
    if ($Strict) { exit 1 }
    exit 0
}

Write-Host "Maestro selector validation passed: $checked prose selector(s) across $($targetFlows.Count) flow(s) matched authored content."
