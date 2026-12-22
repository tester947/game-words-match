package com.wordhunt.englishmaster

import android.app.Activity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.wordhunt.englishmaster.core.util.Clock
import com.wordhunt.englishmaster.data.json.ContentRepository
import com.wordhunt.englishmaster.data.local.GameDatabase
import com.wordhunt.englishmaster.data.local.PlayerSettings
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.platform.ads.Ads
import com.wordhunt.englishmaster.platform.analytics.Analytics
import com.wordhunt.englishmaster.platform.analytics.Event
import com.wordhunt.englishmaster.platform.audio.GameAudio
import com.wordhunt.englishmaster.platform.audio.Sfx
import com.wordhunt.englishmaster.platform.billing.Billing
import com.wordhunt.englishmaster.platform.billing.Store
import com.wordhunt.englishmaster.platform.speech.Speaker
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAds : Ads {
    override val ready = MutableStateFlow(true)
    override val rewardedReady = MutableStateFlow(true)
    override val privacyOptionsRequired = MutableStateFlow(false)
    var started = 0
    var levelsFinished = 0
    val interstitialRequests = ArrayList<Int>()

    /** What the next rewarded ad does: true = watched to the end, false = closed early. */
    var watched = true

    override fun start(activity: Activity) { started++ }
    override fun onLevelFinished() { levelsFinished++ }
    override fun showInterstitial(activity: Activity, premium: Boolean, nextLevel: Int, onDone: () -> Unit) {
        interstitialRequests += nextLevel
        onDone()
    }
    override fun showRewarded(activity: Activity, onResult: (earned: Boolean) -> Unit) = onResult(watched)
    override fun showPrivacyOptions(activity: Activity) = Unit

    @Composable
    override fun Banner(modifier: Modifier) = Box(modifier.testTag("banner"))
}

class FakeBilling : Billing {
    override val store = MutableStateFlow(Store(available = true, price = "£2.99"))
    override val premium = MutableStateFlow<Boolean?>(null)
    override fun connect() = Unit
    override fun buyPremium(activity: Activity) { premium.value = true }
    override fun restore() { store.value = store.value.copy(message = "No earlier purchase was found on this account.") }
}

class FakeSpeaker : Speaker {
    override val status = MutableStateFlow(Speaker.Status.READY)
    val spoken = ArrayList<String>()
    override fun prepare() = Unit
    override fun speak(text: String, rate: Float) { spoken += text }
    override fun stop() = Unit
}

class SilentAudio : GameAudio {
    val played = ArrayList<Sfx>()
    var settings = PlayerSettings()
    override fun apply(settings: PlayerSettings) { this.settings = settings }
    override fun play(sfx: Sfx) { played += sfx }
    override fun setForeground(foreground: Boolean) = Unit
}

class FakeClock(var millis: Long = NOON) : Clock {
    override fun now() = millis
    fun addDays(days: Int) { millis += days * 86_400_000L }

    companion object {
        /** 22 December 2026, 12:00 UTC. */
        const val NOON = 1_797_940_800_000L
    }
}

/** A complete app with real content, rules and database, and fakes for ads, billing, voice and sound. */
class TestApp(dbName: String? = null, val clock: FakeClock = FakeClock()) {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    val ads = FakeAds()
    val billing = FakeBilling()
    val speaker = FakeSpeaker()
    val audio = SilentAudio()
    val events = ArrayList<Event>()
    val container = AppContainer(
        context, clock,
        if (dbName == null) Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java).build()
        else Room.databaseBuilder(context, GameDatabase::class.java, dbName).build(),
        ads, billing, speaker, audio, Analytics { event, _ -> synchronized(events) { events += event } },
    )

    // Tests block the main thread while they look things up, so they must not wait for a lock the app holds there.
    val content = ContentRepository(context.assets)
    val game = GameRepository(container.database, content, clock)

    fun close() = container.database.close()

    companion object {
        fun deleteDatabase(name: String) = InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(name)
    }
}
