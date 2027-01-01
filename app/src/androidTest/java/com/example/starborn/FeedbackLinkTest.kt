package com.example.starborn

import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.starborn.feature.feedback.SendFeedbackButton
import com.example.starborn.ui.theme.StarbornTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class FeedbackLinkTest {
    @get:Rule val compose = createComposeRule()

    // Exercise the actual buttons without opening a browser or posting any data.
    private fun show(source: String, launch: (Intent) -> Unit) {
        assumeTrue(BuildConfig.ENABLE_FEEDBACK)
        compose.setContent {
            val base = LocalContext.current
            val intercept = remember(base) {
                object : ContextWrapper(base) {
                    override fun startActivity(intent: Intent) = launch(intent)
                }
            }
            CompositionLocalProvider(LocalContext provides intercept) {
                StarbornTheme {
                    SendFeedbackButton(
                        source,
                        cardStyle = source == "exploration",
                        location = if (source == "title") " " else "Pod Bay & Lift",
                        quest = when (source) {
                            "title" -> null
                            "combat" -> "w1_mq05"
                            else -> "The Launch #1"
                        }
                    )
                }
            }
        }
        val label = if (source == "exploration") "Send Playtest Feedback" else "Send Feedback"
        compose.onNodeWithText(label).assertIsDisplayed().performClick()
        compose.waitForIdle()
    }

    private fun checkLink(source: String) {
        val intents = mutableListOf<Intent>()
        show(source) { intents.add(it) }
        val intent = intents.single()
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertTrue(intent.extras == null)
        val uri = requireNotNull(intent.data)
        assertEquals("https://starborn-beta-feedback.jasonthomas-dev.chatgpt.site/", uri.toString().substringBefore('?'))
        val fields = mutableMapOf(
            "source" to source,
            "build" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            "device" to "${Build.MODEL} · Android ${Build.VERSION.RELEASE}"
        )
        if (source != "title") {
            fields["location"] = "Pod Bay & Lift"
            fields["quest"] = if (source == "combat") "w1_mq05" else "The Launch #1"
        }
        assertEquals(fields.keys, uri.queryParameterNames)
        fields.forEach { (name, value) -> assertEquals(listOf(value), uri.getQueryParameters(name)) }
    }

    @Test fun titleOmitsEmptyContext() = checkLink("title")
    @Test fun explorationEncodesLocationAndQuest() = checkLink("exploration")
    @Test fun combatIncludesQuestId() = checkLink("combat")

    private fun blocked(reason: RuntimeException) {
        show("combat") { throw reason }
        compose.onNodeWithText("Nothing was sent.", substring = true).assertIsDisplayed()
        compose.onNodeWithText(BuildConfig.VERSION_NAME, substring = true).assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Couldn’t open the feedback form").assertDoesNotExist()
        compose.onNodeWithText("Send Feedback").assertIsDisplayed()
    }

    @Test fun missingBrowserOffersEmail() = blocked(ActivityNotFoundException())
    @Test fun blockedBrowserOffersEmail() = blocked(SecurityException())
}
