package com.wordhunt.englishmaster.platform.analytics

import android.util.Log
import com.wordhunt.englishmaster.BuildConfig

/** The product events named in the blueprint. */
enum class Event {
    LEVEL_STARTED, WORD_FOUND, LEVEL_COMPLETED, HINT_USED, LEARNING_CARD_VIEWED, WORD_FAVOURITED,
    REVISION_COMPLETED, DAILY_CHALLENGE_COMPLETED, AD_REWARD_GRANTED, PURCHASE_COMPLETED,
}

fun interface Analytics {
    fun log(event: Event, detail: String)
}

/** Version 1 collects nothing: events only reach the debug log. A remote sink would need consent and a store disclosure. */
class DebugAnalytics : Analytics {
    override fun log(event: Event, detail: String) {
        if (BuildConfig.DEBUG) Log.d("Analytics", "${event.name.lowercase()} $detail")
    }
}
