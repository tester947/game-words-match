package com.wordhunt.englishmaster

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Starts the app exactly as a phone does, with the real AdMob, Play Billing, speech and sound services. */
@RunWith(AndroidJUnit4::class)
class RealAppTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun waitFor(text: String) = rule.waitUntil(60_000) {
        rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun startsPlaysAndSurvivesBackgroundAndRecreation() {
        waitFor("Daily challenge")
        rule.onAllNodes(hasText("Worlds")).onFirst().performClick()
        waitFor("Word Garden")
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        waitFor("Word Garden")
        rule.activityRule.scenario.recreate()
        waitFor("Word Garden")
        rule.onAllNodes(hasText("Word Garden")).onFirst().performClick()
        rule.waitUntil(20_000) { rule.onAllNodes(hasText("1")).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasText("1")).onFirst().performClick()
        rule.waitUntil(20_000) { rule.onAllNodesWithTag("grid").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun consentAndTestAdsAreConfigured() {
        waitFor("Daily challenge")
        assertTrue(BuildConfig.ADMOB_REWARDED_ID.startsWith("ca-app-pub-3940256099942544"))
        val container = (rule.activity.application as WordHuntApp).container
        rule.waitUntil(60_000) { container.ads.ready.value }
        // Whether an ad arrives depends on Google's servers, so it is reported rather than required.
        runCatching { rule.waitUntil(45_000) { container.ads.rewardedReady.value } }
        android.util.Log.i("RealAppTest", "AdMob ready=${container.ads.ready.value} rewarded test ad loaded=${container.ads.rewardedReady.value}")
    }
}
