param(
    [switch]$StrictArt,
    [switch]$StrictAudio,
    [switch]$StrictInlineActions
)

$worldLabel = "World 1"
. "$PSScriptRoot/world_content_common.ps1"

function Get-RoomInlineDescriptions($room) {
    $descriptions = New-Object System.Collections.Generic.List[string]
    if (-not [string]::IsNullOrWhiteSpace([string]$room.description)) {
        [void]$descriptions.Add([string]$room.description)
    }
    if (-not [string]::IsNullOrWhiteSpace([string]$room.description_dark)) {
        [void]$descriptions.Add([string]$room.description_dark)
    }
    foreach ($variant in As-Array $room.description_variants) {
        if (-not [string]::IsNullOrWhiteSpace([string]$variant.description)) {
            [void]$descriptions.Add([string]$variant.description)
        }
    }
    return @($descriptions)
}

function Test-InlineActionNameAppearsInAnyDescription([string]$label, $room) {
    foreach ($description in Get-RoomInlineDescriptions $room) {
        if (Test-InlineActionNameAppearsInDescription $label $description) { return $true }
    }
    return $false
}

# An inline action is only tappable while its name appears in the description that is currently
# rendered. A description_variant that omits an action's name therefore makes that action
# unreachable for as long as the variant is active -- unless the same condition that activates the
# variant also disables the action, which is legitimate authoring (the object is gone from fiction).
$script:AcknowledgedVariantStrandings = @(
    # "<room>|<variant requires>|<action>" -- the state change removes the object from the world.
    "workshop_yard|loader_cleared|loader diagnostic strip",
    "workshop_floor|ms_w1_mq01_cutter_under_load|repair bench",
    "workshop_floor|ms_w1_mq01_cutter_surge|repair bench",
    "workshop_floor|event:w1_mq01_confirm_governor|repair bench",
    "workshop_floor|cryo_inductor_installed|repair bench",
    "medbay_vents|toxic_blockage_cleared|toxic blockage",
    "server_hub|override_applied|terminal"
)

function Test-InlineActionIsInline($action) {
    if ($action.hide_inline -eq $true) { return $false }
    $type = ([string]$action.type).Trim().ToLowerInvariant()
    if ($type -in @("shop", "tinkering", "firstaid", "first_aid", "rest_stop", "reststop", "rest", "fish", "fishing")) { return $false }
    return $true
}

function Get-EffectiveInlineDescription($room, [string]$rawDescription, $action) {
    if ($room.id -eq "mine_junction" -and [string]$action.show_when_milestone -eq "ms_mine_power_on") {
        return "The [action:return board|return board] reads 4-C.`n`n$rawDescription"
    }
    return $rawDescription
}

function Get-VariantConditionKey($variant) {
    $parts = New-Object System.Collections.Generic.List[string]
    foreach ($milestone in As-Array $variant.requires_milestones) { [void]$parts.Add([string]$milestone) }
    foreach ($eventId in As-Array $variant.requires_events) { [void]$parts.Add("event:" + [string]$eventId) }
    foreach ($entry in $variant.requires_state.PSObject.Properties) { [void]$parts.Add([string]$entry.Name) }
    foreach ($milestone in As-Array $variant.forbidden_milestones) { [void]$parts.Add("!" + [string]$milestone) }
    return ($parts -join ",")
}

function Get-UnconditionalSingleMilestone($variant) {
    $reqMilestones = @(As-Array $variant.requires_milestones | Where-Object { -not [string]::IsNullOrWhiteSpace([string]$_) })
    if ($reqMilestones.Count -ne 1) { return $null }
    if (@(As-Array $variant.requires_events).Count -gt 0) { return $null }
    if (@(As-Array $variant.forbidden_milestones).Count -gt 0) { return $null }
    if ($null -ne $variant.requires_state -and @($variant.requires_state.PSObject.Properties).Count -gt 0) { return $null }
    if ($null -ne $variant.forbidden_state -and @($variant.forbidden_state.PSObject.Properties).Count -gt 0) { return $null }
    return [string]$reqMilestones[0]
}

function Test-VariantDisablesAction($variant, $action, [string[]]$dominatedMilestones = @()) {
    $variantMilestones = @(As-Array $variant.requires_milestones | ForEach-Object { [string]$_ })
    $variantForbidden = @(As-Array $variant.forbidden_milestones | ForEach-Object { [string]$_ }) + @($dominatedMilestones)

    # Match ExplorationController visibility only when the variant proves the action is hidden.
    # An unspecified state key is unknown, even when the room has an initial value.
    $hideState = [string]$action.hide_when_state
    if ($action.type -eq "container" -and $action.state_key -and
        $variant.requires_state.($action.state_key) -eq $true) { return $true }
    if ($hideState -and $variant.requires_state.$hideState -eq $true) { return $true }
    $showState = [string]$action.show_when_state
    if ($showState -and $variant.requires_state.$showState -eq $false) { return $true }

    $hidden = $action.hide_when_milestone ?? $action.requires_milestone_not_set ?? $action.forbidden_milestone
    foreach ($id in @($hidden) + @(As-Array $action.forbidden_milestones) + @(As-Array $action.hide_when_any_milestone)) {
        if ($id -and $variantMilestones -contains $id) { return $true }
    }

    $requiredIds = @(As-Array $action.requires_milestones) + @(As-Array $action.show_when_milestones) +
        @($action.requires_milestone, $action.show_when_milestone)
    foreach ($required in $requiredIds) {
        if ($required -and $variantForbidden -contains $required) { return $true }
    }

    return $false
}


$world1HubIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($hub in $hubs) {
    if ($hub.world_id -eq "world_1") { Add-SetValue $world1HubIds $hub.id }
}

$world1Nodes = @($nodes | Where-Object { $_.world_id -eq "world_1" -or $world1HubIds.Contains([string]$_.hub_id) })
$world1RoomIds = New-Object System.Collections.Generic.HashSet[string]
$world1NodeByRoomId = @{}
foreach ($node in $world1Nodes) {
    foreach ($roomId in As-Array $node.rooms) {
        Add-SetValue $world1RoomIds $roomId
        $roomKey = [string]$roomId
        if ([string]::IsNullOrWhiteSpace($roomKey)) { continue }
        if ($world1NodeByRoomId.ContainsKey($roomKey)) {
            $errors.Add("World 1 room '$roomKey' is listed in multiple nodes ('$($world1NodeByRoomId[$roomKey].id)' and '$($node.id)').")
        } else {
            $world1NodeByRoomId[$roomKey] = $node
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

$world1Rooms = New-Object System.Collections.Generic.List[object]
foreach ($roomId in $world1RoomIds) {
    if (-not $roomsById.ContainsKey($roomId)) {
        $errors.Add("World 1 node references missing room '$roomId'.")
    } else {
        $world1Rooms.Add($roomsById[$roomId])
    }
}

foreach ($hub in $hubs | Where-Object { $world1HubIds.Contains([string]$_.id) }) {
    Validate-RequiredCopy "World 1 hub '$($hub.id)' title" $hub.title
    Validate-RequiredCopy "World 1 hub '$($hub.id)' description" $hub.description
}

foreach ($node in $world1Nodes) {
    Validate-RequiredCopy "World 1 node '$($node.id)' title" $node.title
}

foreach ($room in $world1Rooms) {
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
        $appearsAnywhere = Test-InlineActionNameAppearsInAnyDescription ([string]$action.name) $room
        if (-not $appearsAnywhere) {
            $effectiveBase = Get-EffectiveInlineDescription $room ([string]$room.description) $action
            $appearsAnywhere = Test-InlineActionNameAppearsInDescription ([string]$action.name) $effectiveBase
        }
        if (-not $appearsAnywhere) {
            $warnings.Add("$actionContext is not mentioned in any room description, so it cannot be highlighted or tapped inline.")
        }

        # Per-variant reachability: appearing in *some* description is not enough. While a variant is
        # rendered, an action whose name is absent from that variant is untappable.
        if (Test-InlineActionIsInline $action) {
            $dominatedMilestones = New-Object System.Collections.Generic.List[string]
            foreach ($variant in As-Array $room.description_variants) {
                $variantDescription = Get-EffectiveInlineDescription $room ([string]$variant.description) $action
                $dominating = Get-UnconditionalSingleMilestone $variant
                if ([string]::IsNullOrWhiteSpace($variantDescription)) {
                    if ($dominating) { [void]$dominatedMilestones.Add($dominating) }
                    continue
                }
                if (Test-InlineActionNameAppearsInDescription ([string]$action.name) $variantDescription) {
                    if ($dominating) { [void]$dominatedMilestones.Add($dominating) }
                    continue
                }
                if (Test-VariantDisablesAction $variant $action @($dominatedMilestones)) {
                    if ($dominating) { [void]$dominatedMilestones.Add($dominating) }
                    continue
                }
                $conditionKey = Get-VariantConditionKey $variant
                $acknowledgement = "$($room.id)|$conditionKey|$($action.name)"
                if ($script:AcknowledgedVariantStrandings -contains $acknowledgement) {
                    if ($dominating) { [void]$dominatedMilestones.Add($dominating) }
                    continue
                }
                $warnings.Add("$actionContext is missing from the description variant gated on '$conditionKey', so it cannot be highlighted or tapped inline while that variant is active. Name it in the variant, gate the action on the same condition, or add '$acknowledgement' to `$script:AcknowledgedVariantStrandings.")
                if ($dominating) { [void]$dominatedMilestones.Add($dominating) }
            }
        }
    }
}

# The launch rail is retained solely for legacy-save relocation. It must stay unreachable
# from playable rooms; normal navigation uses the pod authorization cinematic.
if ($roomsById.ContainsKey("launch_rail")) {
    $rail = $roomsById["launch_rail"]
    $railConnections = @($rail.connections.PSObject.Properties)
    if ($railConnections.Count -ne 1 -or (Get-RoomConnection $rail "south") -ne "launch_pod") {
        $errors.Add("Legacy launch_rail must retain only its south connection to launch_pod.")
    }
    foreach ($candidate in $rooms) {
        foreach ($connection in @($candidate.connections.PSObject.Properties)) {
            if ([string]$connection.Value -eq "launch_rail") {
                $errors.Add("Legacy launch_rail must have no playable inbound exit; found '$($candidate.id)'.")
            }
        }
    }
}

$cardinalDirections = @("north", "south", "east", "west")
foreach ($node in $world1Nodes) {
    $nodeRoomIds = New-Object System.Collections.Generic.HashSet[string]
    foreach ($roomId in As-Array $node.rooms) { Add-SetValue $nodeRoomIds $roomId }

    $entryRoomId = [string]$node.entry_room
    if ([string]::IsNullOrWhiteSpace($entryRoomId)) {
        $errors.Add("World 1 node '$($node.id)' has no entry_room.")
        continue
    }
    if (-not $nodeRoomIds.Contains($entryRoomId)) {
        $errors.Add("World 1 node '$($node.id)' entry_room '$entryRoomId' is not listed in its rooms.")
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
            if ($nodeRoomIds.Contains($connectedRoomId) -and -not $visited.Contains($connectedRoomId)) {
                [void]$visited.Add($connectedRoomId)
                $queue.Enqueue($connectedRoomId)
            }
        }
    }

    foreach ($roomId in @($nodeRoomIds)) {
        if ($roomId -ne "launch_rail" -and $roomsById.ContainsKey($roomId) -and -not $visited.Contains($roomId)) {
            $errors.Add("World 1 node '$($node.id)' room '$roomId' is not reachable from entry_room '$entryRoomId' through node-local connections.")
        }
    }
}

foreach ($room in $world1Rooms) {
    if ($room.id -eq "launch_rail") { continue } # Compatibility shape is checked explicitly above.
    if ($null -eq $room.connections) { continue }
    foreach ($entry in $room.connections.PSObject.Properties) {
        $direction = [string]$entry.Name
        if ($cardinalDirections -notcontains $direction) { continue }

        $connectedRoomId = [string]$entry.Value
        if ([string]::IsNullOrWhiteSpace($connectedRoomId) -or -not $roomsById.ContainsKey($connectedRoomId)) { continue }
        if (-not $world1RoomIds.Contains($connectedRoomId)) { continue }

        $oppositeDirection = Get-OppositeDirection $direction
        $backConnection = Get-RoomConnection $roomsById[$connectedRoomId] $oppositeDirection
        if ($backConnection -ne [string]$room.id) {
            $errors.Add("Room '$($room.id)' connection '$direction' points to '$connectedRoomId', but '$connectedRoomId' does not point '$oppositeDirection' back to '$($room.id)'.")
        }
    }
}

foreach ($room in $world1Rooms) {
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

foreach ($hub in $hubs | Where-Object { $world1HubIds.Contains([string]$_.id) }) {
    Validate-ImageAsset "hub '$($hub.id)' background" $hub.background_image 768 1024
}
foreach ($node in $world1Nodes) {
    Validate-ImageAsset "node '$($node.id)' icon" $node.icon_image 512 512
}
foreach ($room in $world1Rooms) {
    Validate-ImageAsset "room '$($room.id)' background" $room.background_image 768 1024
}

$world1EnemyIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($room in $world1Rooms) {
    foreach ($enemyId in As-Array $room.enemies) { Add-SetValue $world1EnemyIds $enemyId }
    foreach ($party in As-Array $room.enemy_parties) {
        foreach ($enemyId in As-Array $party) { Add-SetValue $world1EnemyIds $enemyId }
    }
}
foreach ($enemyId in @($world1EnemyIds)) {
    if ($enemiesById.ContainsKey($enemyId)) {
        Validate-ImageAsset "enemy '$enemyId' combat portrait" $enemiesById[$enemyId].portrait 768 768
    }
}

$world1ActorIds = New-Object System.Collections.Generic.HashSet[string]
foreach ($room in $world1Rooms) {
    foreach ($actorId in As-Array $room.npcs) { Add-SetValue $world1ActorIds $actorId }
    foreach ($rule in As-Array $room.npc_presence) { Add-SetValue $world1ActorIds $rule.npc }
}

foreach ($character in $characters) {
    Validate-ImageAsset "character '$($character.id)' portrait" $character.mini_icon_path 768 768
    Validate-ImageAsset "character '$($character.id)' combat portrait" $character.combat_icon_path 768 768
}

foreach ($npc in $npcs) {
    if ($world1ActorIds.Contains([string]$npc.id)) {
        Validate-RequiredCopy "World 1 NPC '$($npc.id)' name" $npc.name
        Validate-RequiredCopy "World 1 NPC '$($npc.id)' description" $npc.description
        Validate-OptionalCopy "World 1 NPC '$($npc.id)' role" $npc.role
        foreach ($interaction in As-Array $npc.interactions) {
            Validate-RequiredCopy "World 1 NPC '$($npc.id)' interaction label" $interaction.label
        }
        Validate-ImageAsset "NPC '$($npc.id)' portrait" $npc.portrait 768 768
    }
}

$catalogIds = New-Object System.Collections.Generic.HashSet[string]
$requiredAudioIds = New-Object System.Collections.Generic.HashSet[string]
$requiredRuntimeAudioIds = @(
    "music_title_theme",
    "music_intro_nova_wordmark",
    "music_nova_bench_intimate",
    "music_nova_farewell",
    "music_victory_standard",
    "music_victory_boss"
)
# Jed shares Nova's theme. The old cutter and victory cues are retired.
# Keep catalog history, but fail if any of these leak into playable content.
$catalogOnlyTracks = @(
    "music_jed_theme", "music_w1_jed_workshop",
    "music_cinematic_cutter_surge", "music_victory_theme"
)
$catalogOnlyPattern = '\b(' + ($catalogOnlyTracks -join '|') + ')\b'
foreach ($file in Get-ChildItem -LiteralPath $assets -File -Filter '*.json') {
    if ($file.Name -eq 'audio_catalog.json') { continue }
    if ([IO.File]::ReadAllText($file.FullName) -match $catalogOnlyPattern) {
        $errors.Add("Catalog-only audio track '$($Matches[1])' referenced by $($file.Name).")
    }
}
foreach ($cueId in $requiredRuntimeAudioIds) { Add-SetValue $requiredAudioIds $cueId }
foreach ($track in As-Array $audioCatalog.tracks) {
    Add-SetValue $catalogIds $track.id
    if ($track.id -in $catalogOnlyTracks) { continue }
    $tags = @(As-Array $track.tags | ForEach-Object { [string]$_ })
    if ($track.id -like "music_w1_*" -or $track.id -eq "music_crash_flight" -or $tags -contains "world_1") {
        Add-SetValue $requiredAudioIds $track.id
    }
}
foreach ($cue in As-Array $audioCatalog.cues) { Add-SetValue $catalogIds $cue.id }

function Add-AudioRequirement($label, $cueId) {
    $layers = @(Split-CueLayers $cueId)
    if ($layers.Count -eq 0) {
        $errors.Add("$label does not resolve an audio cue.")
        return
    }
    foreach ($layer in $layers) { Add-SetValue $requiredAudioIds $layer }
}

foreach ($hubId in $world1HubIds) {
    Add-AudioRequirement "World 1 hub '$hubId' music binding" (Get-JsonPropertyValue $audioBindings.music $hubId)
    Add-AudioRequirement "World 1 hub '$hubId' ambience binding" (Get-JsonPropertyValue $audioBindings.ambience $hubId)
}
foreach ($room in $world1Rooms) {
    $roomId = [string]$room.id
    $node = $world1NodeByRoomId[$roomId]
    $hubId = if ($null -ne $node) { [string]$node.hub_id } else { $null }

    $musicBinding = Get-JsonPropertyValue $audioBindings.music $roomId
    if ([string]::IsNullOrWhiteSpace($musicBinding)) { $musicBinding = Get-JsonPropertyValue $audioBindings.music $hubId }
    Add-AudioRequirement "World 1 room '$roomId' music binding" $musicBinding

    $ambienceBinding = Get-JsonPropertyValue $audioBindings.ambience $roomId
    if ([string]::IsNullOrWhiteSpace($ambienceBinding)) { $ambienceBinding = Get-JsonPropertyValue $audioBindings.ambience $hubId }
    Add-AudioRequirement "World 1 room '$roomId' ambience binding" $ambienceBinding

    if (-not [string]::IsNullOrWhiteSpace($room.weather)) {
        Add-AudioRequirement "World 1 room '$roomId' weather '$($room.weather)' binding" (Get-JsonPropertyValue $audioBindings.weather ([string]$room.weather))
    }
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
foreach ($errorMessage in $errors) { Write-Error $errorMessage }

$inlineActionWarnings = @($warnings | Where-Object { $_ -like "*cannot be highlighted or tapped inline*" })

if (
    $errors.Count -gt 0 -or
    ($StrictArt -and ($warnings | Where-Object { $_ -like "Missing World 1 *image*" }).Count -gt 0) -or
    ($StrictAudio -and ($warnings | Where-Object { $_ -like "*audio*" -or $_ -like "Audio binding*" }).Count -gt 0) -or
    ($StrictInlineActions -and $inlineActionWarnings.Count -gt 0)
) {
    exit 1
}

Write-Host "World 1 validation passed: $($world1Rooms.Count) rooms across $($world1Nodes.Count) nodes. Warnings: $($warnings.Count)."
