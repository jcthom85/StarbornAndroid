package com.example.starborn.feature.hub

import com.example.starborn.core.MoshiProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.data.assets.AssetJsonReader
import com.example.starborn.data.assets.WorldAssetDataSource
import com.example.starborn.feature.hub.presentation.HubMapLayouts
import com.example.starborn.feature.hub.ui.HubMapTransform
import org.junit.Assert.*
import org.junit.Test

class HubMapLayoutTest {
    private val assets = WorldAssetDataSource(AssetJsonReader(DesktopAssetProvider(), MoshiProvider.instance))

    @Test fun `every hub and destination has an authored visible ground anchor`() {
        assertEquals(assets.loadHubs().map { it.id }.toSet(), HubMapLayouts.all.keys)
        assets.loadHubs().forEach { hub ->
            val layout = HubMapLayouts.all.getValue(hub.id)
            val expected = assets.loadHubNodes().filter { it.hubId == hub.id }.map { it.id }.toSet() +
                if (hub.id == "hub_astra") setOf("astra_disembark") else emptySet()
            assertEquals(hub.id, expected, layout.sites.keys)
            (layout.sites.values + listOfNotNull(layout.astraDock)).forEach { site ->
                assertTrue(site.x in 0f..1f)
                assertTrue(site.y in .24f.. .81f)
                assertTrue(site.artworkWidth in 0f..0.4f)
            }
            if (hub.id != "hub_astra") layout.sites.filterKeys { it != "hangar_bay" }.values.forEach {
                assertTrue("${hub.id} must display destination artwork", it.artworkWidth > 0f)
            }
        }
    }

    @Test fun `portrait map fills the screen with no letterboxing and matching anchor transform`() {
        listOf(320f to 640f, 400f to 890f, 800f to 1280f).forEach { (width, height) ->
            val fit = HubMapTransform.cover(width, height, 1088f / 1920f)
            assertTrue(fit.x(0f) <= 0f && fit.x(1f) >= width)
            assertTrue(fit.y(0f) <= 0f && fit.y(1f) >= height)
            assertEquals(width / 2, fit.x(.5f), .001f)
            assertEquals(height / 2, fit.y(.5f), .001f)
            assertEquals(1088f / 1920f, fit.width / fit.imageHeight, .001f)
        }
    }
    @Test fun `destination area fits between controls at compact and enlarged text heights`() {
        listOf(360f to 320f, 400f to 580f, 800f to 650f).forEach { (width, height) ->
            val fit = HubMapTransform.fit(width, height, 1088f / 1920f)
            assertTrue(fit.x(0f) >= -.001f && fit.x(1f) <= width + .001f)
            assertTrue(fit.y(.14f) >= -.001f && fit.y(.9f) <= height + .001f)
            assertEquals(width / 2, fit.x(.5f), .001f)
            assertEquals(1088f / 1920f, fit.width / fit.imageHeight, .001f)
        }
    }

    @Test fun `nodeMatchesQuest ignores generic id words like source and node`() {
        val w6Nodes = assets.loadHubNodes()
            .filter { it.hubId == "hub_11_event_horizon" }
            .map {
                com.example.starborn.feature.hub.viewmodel.HubNodeUi(
                    id = it.id,
                    title = it.title,
                    entryRoom = it.entryRoom,
                    centerX = it.position.centerX,
                    centerY = it.position.centerY,
                    sizeHint = it.size.first().toFloat(),
                    discovered = true
                )
            }
        val quest = com.example.starborn.feature.hub.viewmodel.HubQuestUi(
            id = "w6_mq26",
            title = "Find Zeke in the Source",
            objective = "Locate Zeke's Nightmare inside the fractured Source.",
            stageTitle = "Event Horizon"
        )
        val matched = w6Nodes.filter {
            com.example.starborn.feature.hub.presentation.nodeMatchesQuest(it, quest)
        }.map { it.id }
        assertEquals(listOf("source_zeke_nightmare_node"), matched)
    }

    @Test fun `solveHubLabelLayout avoids label collisions on crowded portrait hubs`() {
        val viewW = 412f
        val viewH = 620f
        val tf = HubMapTransform.fit(viewW, viewH, 1088f / 1920f)
        val viewport = com.example.starborn.feature.hub.presentation.HubLabelRect(6f, 4f, viewW - 6f, viewH - 4f)
        val image = com.example.starborn.feature.hub.presentation.HubLabelRect(
            tf.offsetX.coerceAtLeast(0f), 0f, (tf.offsetX + tf.width).coerceAtMost(viewW), viewH
        )
        listOf("hub_1_homestead", "hub_8_assembly_line", "hub_11_event_horizon").forEach { hubId ->
            val layout = HubMapLayouts.all.getValue(hubId)
            val entries = layout.sites.entries.map { it.key to it.value } +
                listOfNotNull(layout.astraDock?.let { "astra_access" to it })
            val inputs = entries.map { (id, site) ->
                val ax = tf.x(site.x)
                val ay = tf.y(site.y)
                val artSize = minOf(tf.width * site.artworkWidth, viewW * 0.34f)
                val art = if (artSize > 0f) {
                    val left = (ax - artSize * 0.5f).coerceIn(0f, (viewW - artSize).coerceAtLeast(0f))
                    val top = (ay - artSize * 0.94f).coerceIn(0f, (viewH - artSize).coerceAtLeast(0f))
                    com.example.starborn.feature.hub.presentation.HubLabelRect(
                        left + artSize * 0.14f, top + artSize * 0.10f,
                        left + artSize * 0.86f, top + artSize * 0.94f
                    )
                } else null
                com.example.starborn.feature.hub.presentation.HubLabelInput(
                    id = id,
                    anchor = com.example.starborn.feature.hub.presentation.HubLabelPoint(ax, ay),
                    artwork = art,
                    size = com.example.starborn.feature.hub.presentation.HubLabelSize(96f, 26f)
                )
            }
            val placements = com.example.starborn.feature.hub.presentation.solveHubLabelLayout(
                nodes = inputs, image = image, viewport = viewport, gap = 4f, minimumTarget = 36f
            )
            assertEquals(inputs.size, placements.size)
            val rects = placements.values.map { it.bounds }
            for (i in rects.indices) {
                assertTrue("Inside viewport ($hubId)", rects[i].left >= viewport.left - 0.1f && rects[i].right <= viewport.right + 0.1f)
                assertTrue("Inside viewport Y ($hubId)", rects[i].top >= viewport.top - 0.1f && rects[i].bottom <= viewport.bottom + 0.1f)
                for (j in i + 1 until rects.size) {
                    val ox = (minOf(rects[i].right, rects[j].right) - maxOf(rects[i].left, rects[j].left)).coerceAtLeast(0f)
                    val oy = (minOf(rects[i].bottom, rects[j].bottom) - maxOf(rects[i].top, rects[j].top)).coerceAtLeast(0f)
                    assertEquals("Labels must not overlap in $hubId", 0f, ox * oy, 0.01f)
                }
            }
        }
    }

}
