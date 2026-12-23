package com.wordhunt.englishmaster.platform.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AgeRestrictedTreatment
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.wordhunt.englishmaster.BuildConfig
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface Ads {
    /** True once consent is settled and the SDK is running. */
    val ready: StateFlow<Boolean>
    val rewardedReady: StateFlow<Boolean>

    /** True when the law where the player lives requires a way to reopen the consent form. */
    val privacyOptionsRequired: StateFlow<Boolean>

    /** Asks for consent if needed, then starts the SDK. Never blocks the game. */
    fun start(activity: Activity)
    fun onLevelFinished()

    /** Shows an ad if the policy allows and one is loaded, then always calls [onDone]. */
    fun showInterstitial(activity: Activity, premium: Boolean, nextLevel: Int, onDone: () -> Unit)
    fun showRewarded(activity: Activity, onResult: (earned: Boolean) -> Unit)
    fun showPrivacyOptions(activity: Activity)

    @Composable
    fun Banner(modifier: Modifier)
}

internal fun adRequestConfiguration(ageTreatment: String): RequestConfiguration = RequestConfiguration.Builder()
    .setAgeRestrictedTreatment(
        // Not valueOf: Google ships this enum without it, so calling it compiles but crashes the app.
        when (ageTreatment) {
            "TEEN" -> AgeRestrictedTreatment.TEEN
            "UNSPECIFIED" -> AgeRestrictedTreatment.UNSPECIFIED
            else -> AgeRestrictedTreatment.CHILD
        },
    )
    .setMaxAdContentRating(RequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_G)
    .build()

/** AdMob through Google's GMA Next-Gen SDK. SDK callbacks arrive on background threads, so results are posted to the main thread. */
class AdMobAds(private val policy: InterstitialPolicy = InterstitialPolicy()) : Ads {
    override val ready = MutableStateFlow(false)
    override val rewardedReady = MutableStateFlow(false)
    override val privacyOptionsRequired = MutableStateFlow(false)

    private val main = Handler(Looper.getMainLooper())
    private var started = false
    private var initializing = false
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false

    override fun start(activity: Activity) {
        if (started) return
        started = true
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        val request = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(BuildConfig.ADMOB_AGE_TREATMENT == "CHILD")
            .build()
        consent.requestConsentInfoUpdate(
            activity,
            request,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.w(TAG, "Consent form: ${error.message}")
                    onConsentSettled(activity, consent)
                }
            },
            { error ->
                // Offline, most likely. Consent given in an earlier session still counts.
                Log.w(TAG, "Consent update: ${error.message}")
                started = false
                onConsentSettled(activity, consent)
            },
        )
    }

    private fun onConsentSettled(activity: Activity, consent: ConsentInformation) {
        privacyOptionsRequired.value =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (!consent.canRequestAds() || initializing) return
        initializing = true
        val context = activity.applicationContext
        val config = InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID)
            .setRequestConfiguration(adRequestConfiguration(BuildConfig.ADMOB_AGE_TREATMENT))
            .build()
        // Google asks for this off the main thread; it can take long enough to freeze the screen.
        thread(name = "ads-init") {
            MobileAds.initialize(context, config) {
                main.post {
                    ready.value = true
                    loadInterstitial()
                    loadRewarded()
                }
            }
        }
    }

    private fun loadInterstitial() {
        if (!ready.value || loadingInterstitial || interstitial != null) return
        loadingInterstitial = true
        InterstitialAd.load(
            AdRequest.Builder(BuildConfig.ADMOB_INTERSTITIAL_ID).build(),
            object : AdLoadCallback<InterstitialAd> {
                override fun onAdLoaded(ad: InterstitialAd) {
                    main.post { loadingInterstitial = false; interstitial = ad }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    main.post { loadingInterstitial = false }
                }
            },
        )
    }

    private fun loadRewarded() {
        if (!ready.value || loadingRewarded || rewarded != null) return
        loadingRewarded = true
        RewardedAd.load(
            AdRequest.Builder(BuildConfig.ADMOB_REWARDED_ID).build(),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    main.post { loadingRewarded = false; rewarded = ad; rewardedReady.value = true }
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    main.post { loadingRewarded = false }
                }
            },
        )
    }

    override fun onLevelFinished() {
        policy.onLevelFinished()
        // A natural moment to retry anything that failed to load earlier, for example while offline.
        loadInterstitial()
        loadRewarded()
    }

    override fun showInterstitial(activity: Activity, premium: Boolean, nextLevel: Int, onDone: () -> Unit) {
        val ad = interstitial
        if (ad == null || !policy.mayShow(SystemClock.elapsedRealtime(), premium, nextLevel)) return onDone()
        interstitial = null
        val once = RewardGate { main.post { onDone(); loadInterstitial() } }
        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdDismissedFullScreenContent() = once.onClosed()
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) = once.onFailed()
        }
        policy.onShown(SystemClock.elapsedRealtime())
        ad.show(activity)
    }

    override fun showRewarded(activity: Activity, onResult: (Boolean) -> Unit) {
        val ad = rewarded ?: return onResult(false)
        rewarded = null
        rewardedReady.value = false
        val gate = RewardGate { earned -> main.post { onResult(earned); loadRewarded() } }
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() = gate.onClosed()
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) = gate.onFailed()
        }
        ad.show(activity) { gate.onEarned() }
    }

    override fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "Privacy options: ${error.message}")
        }
    }

    @Composable
    override fun Banner(modifier: Modifier) {
        val isReady by ready.collectAsState()
        if (!isReady) return
        val context = LocalContext.current
        val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp().value.toInt() }
        val size = remember(width) { AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, width) }
        val view = remember(size) {
            AdView(context).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                loadAd(BannerAdRequest.Builder(BuildConfig.ADMOB_BANNER_ID, size).build(), object : AdLoadCallback<BannerAd> {})
            }
        }
        DisposableEffect(view) { onDispose { view.destroy() } }
        AndroidView(factory = { view }, modifier = modifier.fillMaxWidth().height(size.height.dp))
    }

    private companion object {
        const val TAG = "Ads"
    }
}
