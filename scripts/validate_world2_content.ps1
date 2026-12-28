param(
    [switch]$StrictArt,
    [switch]$StrictAudio,
    [switch]$StrictInlineActions
)

$worldLabel = "World 2"
. "$PSScriptRoot/world_content_common.ps1"


# Enumerate the flags actually read by each room. Match the first applicable
# variant, then resolve markers against the actions visible in that same state.
$caseCount = 0
$variantCount = 0
function Test-Conditions($variant, $flags) {
    foreach ($id in $variant.requires_milestones + @($variant.requires_events)) {
        if ($id -and !$flags[$id]) { return $false }
    }
    foreach ($id in $variant.forbidden_milestones + @($variant.forbidden_events)) {
        if ($id -and $flags[$id]) { return $false }
    }
    foreach ($p in $variant.requires_state.PSObject.Properties) {
        if ($flags[$p.Name] -ne $p.Value) { return $false }
    }
    foreach ($p in $variant.forbidden_state.PSObject.Properties) {
        if ($flags[$p.Name] -eq $p.Value) { return $false }
    }
    return $true
}

function Test-Visible($action, $flags) {
    if ($action.hide_inline -or ($action.type -eq 'container' -and $flags[[string]$action.state_key])) { return $false }
    foreach ($id in @($action.show_when_state, $action.show_when_milestone) + @($action.show_when_milestones)) {
        if ($id -and !$flags[$id]) { return $false }
    }
    $hide = $action.hide_when_milestone ?? $action.requires_milestone_not_set ?? $action.forbidden_milestone
    foreach ($id in @($hide, $action.hide_when_state, $action.hide_when_event_completed) +
        @($action.forbidden_milestones) + @($action.hide_when_any_milestone)) {
        if ($id -and $flags[$id]) { return $false }
    }
    return $true
}

function Test-RoomLinks($room) {
    $variants = @(As-Array $room.description_variants)
    $script:variantCount += $variants.Count
    $keys = @(
        foreach ($v in $variants) {
            $v.requires_milestones; $v.forbidden_milestones; $v.requires_events; $v.forbidden_events
            $v.requires_state.PSObject.Properties.Name; $v.forbidden_state.PSObject.Properties.Name
        }
        foreach ($a in $room.actions) {
            $a.show_when_state; $a.hide_when_state; $a.show_when_milestone; $a.show_when_milestones
            $a.hide_when_milestone; $a.requires_milestone_not_set; $a.forbidden_milestone
            $a.forbidden_milestones; $a.hide_when_any_milestone; $a.hide_when_event_completed
            if ($a.type -eq 'container') { $a.state_key }
        }
    ) | Where-Object { $_ } | Sort-Object -Unique
    $keys = @($keys | Where-Object { $_ })
    if ($keys.Count -gt 20) { throw "Split state audit for $($room.id) into smaller cases." }
    $problems = [System.Collections.Generic.HashSet[string]]::new()
    foreach ($copy in @($room.description) + @($variants.description)) {
        if ($copy -match '(?i)\[action:[^\]]*$') { $errors.Add("$($room.id) unclosed inline marker") }
        foreach ($token in [regex]::Matches([string]$copy, '(?i)\[action:([^\]]*)\]')) {
            $parts = $token.Groups[1].Value.Split('|')
            if ($parts[0] -notin $room.actions.name -or !$parts[-1].Trim() -or $parts.Count -gt 2) {
                $errors.Add("$($room.id) invalid inline action $token")
            }
        }
    }
    for ($mask = 0; $mask -lt (1 -shl $keys.Count); $mask++) {
        $script:caseCount++
        $flags = @{}
        for ($i=0; $i -lt $keys.Count; $i++) { $flags[$keys[$i]] = [bool]($mask -band (1 -shl $i)) }
        $copy = $room.description
        $index = 0
        for ($i=0; $i -lt $variants.Count; $i++) {
            if (Test-Conditions $variants[$i] $flags) {
                $copy = $variants[$i].description
                $index = $i+1
                break
            }
        }
        $visible = @{}
        foreach ($action in $room.actions) {
            if (!(Test-Visible $action $flags)) { continue }
            $name = $action.name
            if ($visible.ContainsKey($name)) { [void]$problems.Add("ambiguous '$name'") }
            $visible[$name] = $action
        }
        foreach ($name in $visible.Keys) {
            $pattern = '(?i)\[action:' + [regex]::Escape($name) + '(?:\||\])'
            if ($copy -match $pattern) { continue }
            $plain = $copy -replace '(?i)\[(npc|action):[^\]]+\]', ' '
            if ($plain -notmatch ('(?i)(?<![\p{L}\d])' + [regex]::Escape($name) + '(?![\p{L}\d])')) {
                [void]$problems.Add("copy $index lacks '$name'")
            }
        }
    }
    foreach ($problem in $problems) { $warnings.Add("$($room.id) inline $problem") }
}

$world2HubIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($hub in $hubs) {
    if ($hub.world_id -eq "world_2") { Add-SetValue $world2HubIds $hub.id }
}

$world2Nodes = @($nodes | Where-Object { $_.world_id -eq "world_2" -or $world2HubIds.Contains([string]$_.hub_id) })
$world2RoomIds = New-Object System.Collections.Generic.HashSet[string]
$world2NodeByRoomId = @{}
foreach ($node in $world2Nodes) {
    foreach ($roomId in As-Array $node.rooms) {
        Add-SetValue $world2RoomIds $roomId
        $roomKey = [string]$roomId
        if ([string]::IsNullOrWhiteSpace($roomKey)) { continue }
        if ($world2NodeByRoomId.ContainsKey($roomKey)) {
            $errors.Add("World 2 room '$roomKey' is listed in multiple nodes ('$($world2NodeByRoomId[$roomKey].id)' and '$($node.id)').")
        } else {
            $world2NodeByRoomId[$roomKey] = $node
        }
    }
}

$roomsById = @{}
foreach ($room in $rooms) { if ($room.id) { $roomsById[$room.id] = $room } }
$itemIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($item in $items) { Add-SetValue $itemIds $item.id }
$enemyIds = New-Object System.Collections.Generic.HashSet[string]
$enemiesById = @{}
foreach ($enemy in $enemies) {
    Add-SetValue $enemyIds $enemy.id
    if ($enemy.id) { $enemiesById[$enemy.id] = $enemy }
}
$actorIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($npc in $npcs) { Add-SetValue $actorIds $npc.id }
foreach ($character in $characters) { Add-SetValue $actorIds $character.id }
$milestoneIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($milestone in $milestones) { Add-SetValue $milestoneIds $milestone.id }

$world2Rooms = New-Object System.Collections.Generic.List[object]
foreach ($roomId in $world2RoomIds) {
    if (-not $roomsById.ContainsKey($roomId)) {
        $errors.Add("World 2 node references missing room '$roomId'.")
    } else {
        $world2Rooms.Add($roomsById[$roomId])
    }
}

foreach ($hub in $hubs | Where-Object { $world2HubIds.Contains([string]$_.id) }) {
    Validate-RequiredCopy "World 2 hub '$($hub.id)' title" $hub.title
    Validate-RequiredCopy "World 2 hub '$($hub.id)' description" $hub.description
}

foreach ($node in $world2Nodes) {
    Validate-RequiredCopy "World 2 node '$($node.id)' title" $node.title
}

foreach ($room in $world2Rooms) {
    Validate-RequiredCopy "Room '$($room.id)' title" $room.title
    Validate-RequiredCopy "Room '$($room.id)' description" $room.description

    foreach ($entry in $room.item_flavor.PSObject.Properties) {
        Validate-OptionalCopy "Room '$($room.id)' item_flavor '$($entry.Name)'" $entry.Value
    }
    foreach ($entry in $room.enemy_flavor.PSObject.Properties) {
        Validate-OptionalCopy "Room '$($room.id)' enemy_flavor '$($entry.Name)'" $entry.Value
    }
    $variantIndex = 0
    foreach ($variant in As-Array $room.description_variants) {
        $variantIndex++
        Validate-RequiredCopy "Room '$($room.id)' description variant $variantIndex" $variant.description
    }
    foreach ($entry in $room.blocked_directions.PSObject.Properties) {
        $block = $entry.Value
        Validate-OptionalCopy "Room '$($room.id)' blocked '$($entry.Name)' locked message" $block.message_locked
        Validate-OptionalCopy "Room '$($room.id)' blocked '$($entry.Name)' unlock message" $block.message_unlock
    }
    foreach ($action in As-Array $room.actions) {
        $actionContext = "Room '$($room.id)' action '$($action.name)'"
        Validate-RequiredCopy "$actionContext name" $action.name
        Validate-OptionalCopy "$actionContext condition_unmet_message" $action.condition_unmet_message
        Validate-OptionalCopy "$actionContext already_open_message" $action.already_open_message
        Validate-OptionalCopy "$actionContext popup_title" $action.popup_title
    }
    Test-RoomLinks $room
    foreach ($variant in As-Array $room.description_variants) {
        if ($variant.background_image) { Validate-ImageAsset "variant $($room.id)" $variant.background_image 768 1024 }
    }
}

$sectorRooms = @($rooms | Where-Object id -like 'sector9_*')
if ($sectorRooms.Count -ne 93 -or $world2Rooms.Count -ne 93) { $errors.Add('Expected exactly 93 Sector 9 rooms.') }
foreach ($room in $sectorRooms) {
    if (!$world2RoomIds.Contains($room.id)) { $errors.Add("Unassigned Sector 9 room $($room.id)") }
}
$cardinalDirections = @("north", "south", "east", "west")
foreach ($node in $world2Nodes) {
    $nodeRoomIds = New-Object System.Collections.Generic.HashSet[string]
    foreach ($roomId in As-Array $node.rooms) { Add-SetValue $nodeRoomIds $roomId }

    $entryRoomId = [string]$node.entry_room
    if ([string]::IsNullOrWhiteSpace($entryRoomId)) {
        $errors.Add("World 2 node '$($node.id)' has no entry_room.")
        continue
    }
    if (-not $nodeRoomIds.Contains($entryRoomId)) {
        $errors.Add("World 2 node '$($node.id)' entry_room '$entryRoomId' is not listed in its rooms.")
        continue
    }
    if (-not $roomsById.ContainsKey($entryRoomId)) { continue }

    $visited = New-Object System.Collections.Generic.HashSet[string]
    $queue = [System.Collections.Generic.Queue[string]]::new()
    [void]$visited.Add($entryRoomId)
    $queue.Enqueue($entryRoomId)

    while ($queue.Count -gt 0) {
        $currentRoomId = $queue.Dequeue()
        if (-not $roomsById.ContainsKey($currentRoomId)) { continue }
        $room = $roomsById[$currentRoomId]
        if ($null -eq $room.connections) { continue }
        foreach ($entry in $room.connections.PSObject.Properties) {
            $connectedRoomId = [string]$entry.Value
            # The turbine branch shares the Source Gate node but its physical
            # approach runs through Stasis. Walk reciprocal links within this hub.
            if ($world2NodeByRoomId[$connectedRoomId].hub_id -eq $node.hub_id -and !$visited.Contains($connectedRoomId)) {
                [void]$visited.Add($connectedRoomId)
                $queue.Enqueue($connectedRoomId)
            }
        }
    }

    foreach ($roomId in @($nodeRoomIds)) {
        if ($roomsById.ContainsKey($roomId) -and -not $visited.Contains($roomId)) {
            $errors.Add("World 2 node '$($node.id)' room '$roomId' is not reachable from entry_room '$entryRoomId' through hub connections.")
        }
    }
}

foreach ($room in $world2Rooms) {
    if ($null -eq $room.connections) { continue }
    foreach ($entry in $room.connections.PSObject.Properties) {
        $direction = [string]$entry.Name
        if ($cardinalDirections -notcontains $direction) { continue }

        $connectedRoomId = [string]$entry.Value
        if ([string]::IsNullOrWhiteSpace($connectedRoomId) -or -not $roomsById.ContainsKey($connectedRoomId)) { continue }
        if (-not $world2RoomIds.Contains($connectedRoomId)) { continue }

        $oppositeDirection = Get-OppositeDirection $direction
        $backConnection = Get-RoomConnection $roomsById[$connectedRoomId] $oppositeDirection
        if ($backConnection -ne [string]$room.id) {
            $errors.Add("Room '$($room.id)' connection '$direction' points to '$connectedRoomId', but '$connectedRoomId' does not point '$oppositeDirection' back to '$($room.id)'.")
        }
    }
}

foreach ($room in $world2Rooms) {
    foreach ($entry in $room.connections.PSObject.Properties) {
        if (-not $roomsById.ContainsKey([string]$entry.Value)) {
            $errors.Add("Room '$($room.id)' connection '$($entry.Name)' points to missing room '$($entry.Value)'.")
        }
    }
    foreach ($itemId in As-Array $room.items) {
        if (-not $itemIds.Contains([string]$itemId)) { $errors.Add("Room '$($room.id)' references unknown item '$itemId'.") }
    }
    foreach ($entry in $room.item_flavor.PSObject.Properties) {
        if (-not $itemIds.Contains([string]$entry.Name)) { $errors.Add("Room '$($room.id)' item_flavor references unknown item '$($entry.Name)'.") }
    }
    foreach ($enemyId in As-Array $room.enemies) {
        if (-not $enemyIds.Contains([string]$enemyId)) { $errors.Add("Room '$($room.id)' references unknown enemy '$enemyId'.") }
    }
    foreach ($party in As-Array $room.enemy_parties) {
        foreach ($enemyId in As-Array $party) {
            if (-not $enemyIds.Contains([string]$enemyId)) { $errors.Add("Room '$($room.id)' enemy party references unknown enemy '$enemyId'.") }
        }
    }
    foreach ($entry in $room.enemy_flavor.PSObject.Properties) {
        if (-not $enemyIds.Contains([string]$entry.Name)) { $errors.Add("Room '$($room.id)' enemy_flavor references unknown enemy '$($entry.Name)'.") }
    }
    foreach ($actorId in As-Array $room.npcs) {
        if (-not $actorIds.Contains([string]$actorId)) { $errors.Add("Room '$($room.id)' references unknown actor '$actorId'.") }
    }
    foreach ($rule in As-Array $room.npc_presence) {
        if (-not $actorIds.Contains([string]$rule.npc)) { $errors.Add("Room '$($room.id)' npc_presence references unknown actor '$($rule.npc)'.") }
        foreach ($milestoneId in As-Array $rule.requires_milestones) {
            if (-not $milestoneIds.Contains([string]$milestoneId)) { $errors.Add("Room '$($room.id)' npc_presence requires unknown milestone '$milestoneId'.") }
        }
        foreach ($milestoneId in As-Array $rule.forbidden_milestones) {
            if (-not $milestoneIds.Contains([string]$milestoneId)) { $errors.Add("Room '$($room.id)' npc_presence forbids unknown milestone '$milestoneId'.") }
        }
    }
}

foreach ($hub in $hubs | Where-Object { $world2HubIds.Contains([string]$_.id) }) {
    Validate-ImageAsset "hub '$($hub.id)' background" $hub.background_image 768 1024
}
foreach ($node in $world2Nodes) {
    Validate-ImageAsset "node '$($node.id)' icon" $node.icon_image 512 512
}
foreach ($room in $world2Rooms) {
    Validate-ImageAsset "room '$($room.id)' background" $room.background_image 768 1024
    $relative = $room.background_image -replace '^images/', 'images/desktop/'
    $wide = Join-Path "$root/desktopApp/src/main/gameAssets" $relative
    if (!(Test-Path -LiteralPath $wide)) { $wide = Join-Path $assetPackAssets $relative }
    if (!(Test-Path -LiteralPath $wide)) {
        $warnings.Add("Missing widescreen image for $($room.id)")
    } else {
        $info = Get-WebPInfo $wide
        if (!$info.Valid -or $info.Width -lt 1920 -or $info.Height -lt 1080) {
            $warnings.Add("Invalid widescreen image for $($room.id)")
        }
    }
}

$world2EnemyIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($room in $world2Rooms) {
    foreach ($enemyId in As-Array $room.enemies) { Add-SetValue $world2EnemyIds $enemyId }
    foreach ($party in As-Array $room.enemy_parties) {
        foreach ($enemyId in As-Array $party) { Add-SetValue $world2EnemyIds $enemyId }
    }
}
foreach ($enemyId in @($world2EnemyIds)) {
    if ($enemiesById.ContainsKey($enemyId)) {
        Validate-ImageAsset "enemy '$enemyId' combat portrait" $enemiesById[$enemyId].portrait 768 768
    }
}

$world2ActorIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($room in $world2Rooms) {
    foreach ($actorId in As-Array $room.npcs) { Add-SetValue $world2ActorIds $actorId }
    foreach ($rule in As-Array $room.npc_presence) { Add-SetValue $world2ActorIds $rule.npc }
}

foreach ($character in $characters) {
    Validate-ImageAsset "character '$($character.id)' portrait" $character.mini_icon_path 768 768
    Validate-ImageAsset "character '$($character.id)' combat portrait" $character.combat_icon_path 768 768
}

foreach ($npc in $npcs) {
    if ($world2ActorIds.Contains([string]$npc.id)) {
        Validate-RequiredCopy "World 2 NPC '$($npc.id)' name" $npc.name
        Validate-RequiredCopy "World 2 NPC '$($npc.id)' description" $npc.description
        Validate-OptionalCopy "World 2 NPC '$($npc.id)' role" $npc.role
        foreach ($interaction in As-Array $npc.interactions) {
            Validate-RequiredCopy "World 2 NPC '$($npc.id)' interaction label" $interaction.label
        }
        Validate-ImageAsset "NPC '$($npc.id)' portrait" $npc.portrait 768 768
    }
}

$catalogIds = New-Object System.Collections.Generic.HashSet[string]
$requiredAudioIds = New-Object System.Collections.Generic.HashSet[string]

foreach ($cue in As-Array $audioCatalog.cues) { Add-SetValue $catalogIds $cue.id }
foreach ($track in As-Array $audioCatalog.tracks) { Add-SetValue $catalogIds $track.id }
function Add-AudioRequirement($label, $cueId) {
    $layers = @(Split-CueLayers $cueId)
    if ($layers.Count -eq 0) {
        $errors.Add("$label does not resolve an audio cue.")
        return
    }
    foreach ($layer in $layers) { Add-SetValue $requiredAudioIds $layer }
}

foreach ($hubId in $world2HubIds) {
    Add-AudioRequirement "World 2 hub '$hubId' music binding" (Get-JsonPropertyValue $audioBindings.music $hubId)
    Add-AudioRequirement "World 2 hub '$hubId' ambience binding" (Get-JsonPropertyValue $audioBindings.ambience $hubId)
}
foreach ($room in $world2Rooms) {
    $roomId = [string]$room.id
    $node = $world2NodeByRoomId[$roomId]
    $hubId = if ($null -ne $node) { [string]$node.hub_id } else { $null }

    $musicBinding = Get-JsonPropertyValue $audioBindings.room_music $roomId
    if ([string]::IsNullOrWhiteSpace($musicBinding)) { $musicBinding = Get-JsonPropertyValue $audioBindings.node_music ([string]$node.id) }
    if ([string]::IsNullOrWhiteSpace($musicBinding)) { $musicBinding = Get-JsonPropertyValue $audioBindings.music $hubId }
    Add-AudioRequirement "World 2 room '$roomId' music binding" $musicBinding

    $ambienceBinding = Get-JsonPropertyValue $audioBindings.ambience $roomId
    if ([string]::IsNullOrWhiteSpace($ambienceBinding)) { $ambienceBinding = Get-JsonPropertyValue $audioBindings.ambience $hubId }
    Add-AudioRequirement "World 2 room '$roomId' ambience binding" $ambienceBinding

    if (-not [string]::IsNullOrWhiteSpace($room.weather)) {
        Add-AudioRequirement "World 2 room '$roomId' weather '$($room.weather)' binding" (Get-JsonPropertyValue $audioBindings.weather ([string]$room.weather))
    }
}
# Weather is visual in these destinations. Check each explicitly mixed layer, including the handoff.
$mixRooms = @($world2Rooms | ForEach-Object { $_.id }) + @(
    "astra_bridge", "astra_common_room", "astra_quarters", "astra_cargo_bay", "astra_simulation_deck", "spire_sewers_landing"
)
foreach ($roomId in $mixRooms) {
    $beds = $audioBindings.world2_beds.PSObject.Properties[$roomId].Value
    $layers = @($beds.PSObject.Properties | Where-Object { $_.Name })
    if ($layers.Count -lt 1 -or $layers.Count -gt 2) { $errors.Add("Invalid audio layer count in '$roomId'.") }
    foreach ($bed in $layers) {
        if ($bed.Value -le 0 -or $bed.Value -gt 1) { $errors.Add("Invalid audio gain in '$roomId'.") }
        Add-AudioRequirement "World 2 mix '$roomId'" $bed.Name
    }
}
foreach ($enemy in @("the_beast", "ruin_guardian")) {
    Add-AudioRequirement "Combat music '$enemy'" (Get-JsonPropertyValue $audioBindings.combat_music $enemy)
}
foreach ($sectionName in @("ui", "battle")) {
    $section = $audioBindings.$sectionName
    foreach ($entry in $section.PSObject.Properties) {
        foreach ($layer in Split-CueLayers $entry.Value) { Add-SetValue $requiredAudioIds $layer }
    }
}

foreach ($cueId in $requiredAudioIds) {
    if (-not $catalogIds.Contains([string]$cueId)) { $warnings.Add("Audio binding uses cue not listed in catalog: $cueId") }
    Validate-RawAudio $cueId
}

foreach ($warning in $warnings) { Write-Warning $warning }

Write-Host "World 2 validation checked $($world2Rooms.Count) rooms across $($world2Nodes.Count) nodes, $variantCount variants, $caseCount states, $($requiredAudioIds.Count) cues. Errors: $($errors.Count). Warnings: $($warnings.Count)."
foreach ($problem in $errors) { Write-Host "ERROR: $problem" }
if ($errors.Count -or ($StrictInlineActions -and @($warnings -match 'inline').Count) -or
    ($StrictArt -and @($warnings -match 'image').Count) -or ($StrictAudio -and @($warnings -match 'audio').Count)) { exit 1 }
