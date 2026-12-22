package com.wordhunt.englishmaster.platform.ads

/** Decides when a full-screen ad may appear between levels. Never during a puzzle or a lesson. */
class InterstitialPolicy(
    private val levelsBetweenAds: Int = 3,
    private val millisBetweenAds: Long = 150_000,
    private val firstLevelWithAds: Int = 6,
) {
    private var finishedSinceAd = 0
    private var lastShownAt: Long? = null

    fun onLevelFinished() {
        finishedSinceAd++
    }

    fun mayShow(now: Long, premium: Boolean, nextLevel: Int): Boolean {
        val last = lastShownAt
        return !premium && nextLevel >= firstLevelWithAds && finishedSinceAd >= levelsBetweenAds &&
            (last == null || now - last >= millisBetweenAds)
    }

    fun onShown(now: Long) {
        finishedSinceAd = 0
        lastShownAt = now
    }
}

/**
 * Turns the callbacks of one rewarded ad into exactly one answer: true only if the reward was
 * earned, delivered when the ad closes. Closing early or failing to show gives false.
 */
class RewardGate(private val onResult: (Boolean) -> Unit) {
    private var earned = false
    private var delivered = false

    @Synchronized
    fun onEarned() {
        earned = true
    }

    fun onClosed() = deliver { earned }
    fun onFailed() = deliver { false }

    private fun deliver(result: () -> Boolean) {
        val value = synchronized(this) {
            if (delivered) return
            delivered = true
            result()
        }
        onResult(value)
    }
}
