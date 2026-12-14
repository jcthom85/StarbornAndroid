package com.example.starborn.feature.combat

import com.example.starborn.core.MoshiProvider
import com.example.starborn.domain.model.Enemy
import com.example.starborn.feature.combat.ui.components.fitEnemyFormationRow
import com.example.starborn.feature.combat.ui.components.preferredBattleSpriteScale
import com.example.starborn.feature.combat.ui.components.usesBossBattleStage
import com.example.starborn.feature.enemy.EnemyPresentationTier
import com.example.starborn.feature.enemy.enemyPresentationTier
import com.squareup.moshi.Types
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BossFormationSizingTest {
    @Test
    fun catalogBossesAndTheirEscortsFitAcrossPhoneAndTabletWidths() {
        val type = Types.newParameterizedType(List::class.java, Enemy::class.java)
        val catalog = requireNotNull(MoshiProvider.instance.adapter<List<Enemy>>(type)
            .fromJson(File("src/main/assets/enemies.json").readText()))
        val bosses = catalog.filter { enemyPresentationTier(it.tier) == EnemyPresentationTier.BOSS }
        assertTrue(bosses.isNotEmpty() && bosses.all { it.usesBossBattleStage() })
        val compositeGroups = bosses.mapNotNull { it.composite?.group }.toSet()
        val compositeParts = catalog.filter { enemy ->
            enemy.composite?.group?.let(compositeGroups::contains) == true
        }
        assertTrue(compositeParts.isNotEmpty() && compositeParts.all { it.usesBossBattleStage() })
        val standard = catalog.first { it.id == "siren_skimmer" }
        val elite = catalog.first { enemyPresentationTier(it.tier) == EnemyPresentationTier.ELITE && it.composite == null }
        assertTrue(!standard.usesBossBattleStage() && !elite.usesBossBattleStage())

        for (boss in bosses.filter { it.composite == null }) {
            for (stageWidth in listOf(244f, 320f, 380f, 600f)) {
                val base = minOf(200f, (stageWidth - 24f) / 3f)
                val bossSprite = base * 0.88f * boss.preferredBattleSpriteScale()
                val standardSprite = base * 0.88f * standard.preferredBattleSpriteScale()
                val eliteSprite = base * 0.88f * elite.preferredBattleSpriteScale()
                val solo = fitEnemyFormationRow(stageWidth, 12f, base, listOf(true to bossSprite)).single()
                assertTrue("${boss.id} solo fills at least half the stage", solo * 0.96f >= stageWidth * 0.50f)

                val row = listOf(true to bossSprite, false to eliteSprite, false to standardSprite)
                val (bossSlot, eliteSlot, standardSlot) = fitEnemyFormationRow(stageWidth, 12f, base, row)
                assertTrue("${boss.id} row fits at $stageWidth", bossSlot + eliteSlot + standardSlot + 24f <= stageWidth + .01f)
                assertTrue("${boss.id} leads the formation", bossSlot > eliteSlot && eliteSlot > standardSlot)
                assertTrue("Standard enemies retain tappable slots", standardSlot >= 44f)
            }
        }
    }
}
