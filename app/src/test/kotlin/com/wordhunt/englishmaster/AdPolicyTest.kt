package com.wordhunt.englishmaster

import com.wordhunt.englishmaster.platform.ads.InterstitialPolicy
import com.wordhunt.englishmaster.platform.ads.RewardGate
import com.wordhunt.englishmaster.platform.ads.adRequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.AgeRestrictedTreatment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyTest {
    @Test fun `debug builds only use Google's test ads`() {
        for (id in listOf(BuildConfig.ADMOB_APP_ID, BuildConfig.ADMOB_BANNER_ID, BuildConfig.ADMOB_INTERSTITIAL_ID, BuildConfig.ADMOB_REWARDED_ID)) {
            if (BuildConfig.DEBUG) assertTrue(id.startsWith("ca-app-pub-3940256099942544"))
        }
    }

    // Runs against Google's real library, which is missing some methods that the compiler believes are there.
    @Test fun `every age setting reaches the ads library`() {
        assertEquals(AgeRestrictedTreatment.CHILD, adRequestConfiguration("CHILD").ageRestrictedTreatment)
        assertEquals(AgeRestrictedTreatment.TEEN, adRequestConfiguration("TEEN").ageRestrictedTreatment)
        assertEquals(AgeRestrictedTreatment.UNSPECIFIED, adRequestConfiguration("UNSPECIFIED").ageRestrictedTreatment)
    }

    @Test fun `interstitials wait for three levels and two and a half minutes`() {
        val policy = InterstitialPolicy()
        assertFalse(policy.mayShow(0, premium = false, nextLevel = 20))
        repeat(3) { policy.onLevelFinished() }
        assertFalse("never in the first levels", policy.mayShow(0, premium = false, nextLevel = 5))
        assertFalse("never for premium", policy.mayShow(0, premium = true, nextLevel = 20))
        assertTrue(policy.mayShow(0, premium = false, nextLevel = 20))
        policy.onShown(0)
        repeat(3) { policy.onLevelFinished() }
        assertFalse(policy.mayShow(149_999, premium = false, nextLevel = 23))
        assertTrue(policy.mayShow(150_000, premium = false, nextLevel = 23))
    }

    private fun results(block: RewardGate.() -> Unit) = ArrayList<Boolean>().also { list -> RewardGate { list += it }.block() }

    @Test fun `a reward is given once, after the ad closes`() {
        assertEquals(emptyList<Boolean>(), results { onEarned() })
        assertEquals(listOf(true), results { onEarned(); onEarned(); onClosed(); onClosed(); onFailed() })
    }

    @Test fun `closing early or failing gives no reward`() {
        assertEquals(listOf(false), results { onClosed(); onEarned(); onClosed() })
        assertEquals(listOf(false), results { onFailed(); onClosed() })
    }
}
