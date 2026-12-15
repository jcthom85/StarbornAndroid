package com.example.starborn.feature.enemy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnemyPresentationSizingTest {

    @Test
    fun `raw enemy tiers resolve to three presentation classes`() {
        listOf("standard", "common", "normal", "hazard", null).forEach { tier ->
            assertEquals(EnemyPresentationTier.STANDARD, enemyPresentationTier(tier))
        }
        assertEquals(EnemyPresentationTier.ELITE, enemyPresentationTier("elite"))
        assertEquals(EnemyPresentationTier.ELITE, enemyPresentationTier("mini-boss"))
        assertEquals(EnemyPresentationTier.BOSS, enemyPresentationTier("boss"))
    }

    @Test
    fun `combat scale increases with threat class`() {
        val standard = combatEnemySpriteScale("standard")
        val elite = combatEnemySpriteScale("elite")
        val boss = combatEnemySpriteScale("boss")

        assertTrue(elite > standard)
        assertTrue(boss > elite)
    }

    @Test
    fun `exploration scale increases with threat class`() {
        val standard = explorationEnemySpriteScale(EnemyPresentationTier.STANDARD)
        val elite = explorationEnemySpriteScale(EnemyPresentationTier.ELITE)
        val boss = explorationEnemySpriteScale(EnemyPresentationTier.BOSS)

        assertTrue(elite > standard)
        assertTrue(boss > elite)
    }

    @Test
    fun `group suffix distinguishes identical enemies from mixed parties`() {
        assertEquals(null, enemyGroupCountLabel(listOf("slag_golem")))
        assertEquals("×2", enemyGroupCountLabel(listOf("orbital_fighter", "orbital_fighter")))
        assertEquals("+1", enemyGroupCountLabel(listOf("slag_golem", "welder_bot")))
        assertEquals("+2", enemyGroupCountLabel(listOf("slag_golem", "slag_golem", "welder_bot")))
    }

    @Test
    fun `solo exploration visual presence scales cleanly from standard to elite to boss`() {
        val stageWidth = 364f
        val openHeight = 380f
        val standardRendered = explorationEnemyMemberSizeDp(
            stageWidthDp = stageWidth,
            partyCount = 1,
            isSoloBoss = false,
            leadTier = EnemyPresentationTier.STANDARD,
            availableHeightDp = openHeight
        ) * explorationEnemySpriteScale(EnemyPresentationTier.STANDARD)
        val eliteRendered = explorationEnemyMemberSizeDp(
            stageWidthDp = stageWidth,
            partyCount = 1,
            isSoloBoss = false,
            leadTier = EnemyPresentationTier.ELITE,
            availableHeightDp = openHeight
        ) * explorationEnemySpriteScale(EnemyPresentationTier.ELITE)
        val bossRendered = explorationEnemyMemberSizeDp(
            stageWidthDp = stageWidth,
            partyCount = 1,
            isSoloBoss = true,
            soloBossMemberCount = 1,
            leadTier = EnemyPresentationTier.BOSS,
            availableHeightDp = openHeight
        ) * explorationEnemySpriteScale(EnemyPresentationTier.BOSS)

        assertTrue("Elite ($eliteRendered) should tower over Standard ($standardRendered)", eliteRendered > standardRendered * 1.15f)
        assertTrue("Boss ($bossRendered) should tower over Elite ($eliteRendered)", bossRendered > eliteRendered * 1.25f)
        assertTrue("Boss rendered height ($bossRendered) should stay below available stage clearance", bossRendered <= openHeight - 32f)
    }

    @Test
    fun `multi party sizing scales down and prevents edge clipping or horizontal overlap`() {
        val stageWidth = 364f
        val twoEnemyFactor = explorationEnemyClusterWidthFactor(2)
        val singleSize = explorationEnemyMemberSizeDp(stageWidthDp = stageWidth, partyCount = 1, isSoloBoss = false)
        val twoPartySize = explorationEnemyMemberSizeDp(
            stageWidthDp = stageWidth,
            partyCount = 2,
            isSoloBoss = false,
            rowClusterWidthFactorSums = listOf(twoEnemyFactor + twoEnemyFactor),
            maxSingleClusterWidthFactor = twoEnemyFactor
        )
        assertTrue("Two-party member size ($twoPartySize) should scale down from solo ($singleSize)", twoPartySize < singleSize)

        val clusterW = explorationEnemyClusterWidthDp(2, twoPartySize, isSoloBoss = false)
        val offsets = resolveRowHorizontalOffsets(
            widths = listOf(clusterW, clusterW),
            centerFractions = listOf(0.26f, 0.74f),
            stageWidthDp = stageWidth,
            edgePaddingDp = 4f,
            minGapDp = 8f
        )
        assertEquals(2, offsets.size)
        assertTrue("Left cluster must stay inside left edge", offsets[0] >= 4f - 0.01f)
        assertTrue("Right cluster must stay inside right edge", offsets[1] + clusterW <= stageWidth - 4f + 0.01f)
        assertTrue(
            "Clusters must not overlap horizontally (leftEnd=${offsets[0] + clusterW}, rightStart=${offsets[1]})",
            offsets[0] + clusterW <= offsets[1] + 0.01f
        )
    }

    @Test
    fun `boss height adapts to tight top-card clearance without losing scale in open rooms`() {
        val tightBoss = explorationEnemyMemberSizeDp(
            stageWidthDp = 364f,
            partyCount = 1,
            isSoloBoss = true,
            availableHeightDp = 260f
        )
        val spaciousBoss = explorationEnemyMemberSizeDp(
            stageWidthDp = 364f,
            partyCount = 1,
            isSoloBoss = true,
            hasRoomEntities = true,
            availableHeightDp = 400f
        )
        assertTrue("Spacious boss ($spaciousBoss) should be larger than tight boss ($tightBoss)", spaciousBoss > tightBoss)
        assertTrue(
            "Tight boss rendered height must clear top cards",
            tightBoss * explorationEnemySpriteScale(EnemyPresentationTier.BOSS) <= 260f - 35f
        )
    }

    @Test
    fun `aggression countdown labels and party matching behave consistently`() {
        assertEquals("! 3s", aggressionCountdownLabel(2_600L))
        assertEquals("! 1s", aggressionCountdownLabel(900L))
        assertEquals("!", aggressionCountdownLabel(600L))
        assertTrue(matchesAggressionParty("moving_patrol_1", "patrol_1"))
        assertTrue(matchesAggressionParty("patrol_1", "patrol_1"))
    }
}
