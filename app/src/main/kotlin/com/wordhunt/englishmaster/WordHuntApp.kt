package com.wordhunt.englishmaster

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.wordhunt.englishmaster.core.util.Clock
import com.wordhunt.englishmaster.data.json.ContentRepository
import com.wordhunt.englishmaster.data.local.GameDatabase
import com.wordhunt.englishmaster.data.repository.GameRepository
import com.wordhunt.englishmaster.platform.ads.AdMobAds
import com.wordhunt.englishmaster.platform.ads.Ads
import com.wordhunt.englishmaster.platform.analytics.Analytics
import com.wordhunt.englishmaster.platform.analytics.DebugAnalytics
import com.wordhunt.englishmaster.platform.audio.DeviceAudio
import com.wordhunt.englishmaster.platform.audio.GameAudio
import com.wordhunt.englishmaster.platform.billing.Billing
import com.wordhunt.englishmaster.platform.billing.PlayBilling
import com.wordhunt.englishmaster.platform.speech.Speaker
import com.wordhunt.englishmaster.platform.speech.TtsSpeaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Everything the screens need. Tests build one with fakes in place of the device services. */
class AppContainer(
    context: Context,
    val clock: Clock = Clock(System::currentTimeMillis),
    val database: GameDatabase = Room.databaseBuilder(context, GameDatabase::class.java, GameDatabase.NAME).build(),
    val ads: Ads = AdMobAds(),
    val billing: Billing = PlayBilling(context),
    val speaker: Speaker = TtsSpeaker(context),
    val audio: GameAudio = DeviceAudio(context),
    val analytics: Analytics = DebugAnalytics(),
) {
    val content = ContentRepository(context.assets)
    val game = GameRepository(database, content, clock)

    /** For work that must finish even if the screen that started it closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
}

class WordHuntApp : Application() {
    val container by lazy { AppContainer(this) }
}
