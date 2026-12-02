package com.espressotech.monetization.ads

import android.app.Activity
import android.util.Log
import com.huawei.hms.ads.AdListener
import com.huawei.hms.ads.AdParam
import com.huawei.hms.ads.InterstitialAd
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class InterstitialAdManager(private val adType: AdType) {
    enum class AdType { NORMAL, FREQUENCY }

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingAd = false
    private var isShowingAd = false
    private val pendingLoadCallbacks = mutableListOf<Pair<() -> Unit, () -> Unit>>()

    val isLoaded: Boolean get() = interstitialAd?.isLoaded == true

    private val adUnitId: String
        get() = when (adType) {
            AdType.NORMAL -> AdsId.interstitialId
            AdType.FREQUENCY -> AdsId.frequencyInterstitialId
        }

    private val isAdEnabled: Boolean
        get() = when (adType) {
            AdType.NORMAL -> AdsGate.isInterstitialEnabled
            AdType.FREQUENCY -> AdsGate.isFrequencyInterstitialEnabled
        }

    fun load(activity: Activity) {
        loadInternal(activity)
    }

    fun loadWithCallback(
        activity: Activity,
        onFailed: () -> Unit,
        onLoaded: () -> Unit,
    ) {
        Log.d(TAG, "${adType}_INTERSTITIAL show requested: subscriptionVisible=${AdsGate.isSubscriptionScreenVisible}")
        if (isLoaded) {
            onLoaded()
            return
        }
        loadInternal(activity, onLoaded, onFailed)
    }

    private fun loadInternal(
        activity: Activity,
        onLoaded: () -> Unit = {},
        onFailed: () -> Unit = {},
    ) {
        if (adUnitId.isBlank() || !AdsGate.canRequestAds || !isAdEnabled || AdsGate.isSubscribedProvider()) {
            onFailed()
            return
        }
        if (isLoaded) {
            onLoaded()
            return
        }
        pendingLoadCallbacks += onLoaded to onFailed
        if (isLoadingAd) return
        isLoadingAd = true

        // Construct with the application context so a process-wide manager cannot retain
        // an obsolete Activity across configuration changes. The current Activity is
        // supplied explicitly when the ad is shown.
        val ad = InterstitialAd(activity.applicationContext).apply { adId = adUnitId }
        ad.adListener = object : AdListener() {
            override fun onAdLoaded() {
                isLoadingAd = false
                interstitialAd = ad
                val callbacks = pendingLoadCallbacks.toList()
                pendingLoadCallbacks.clear()
                callbacks.forEach { it.first() }
            }

            override fun onAdFailed(errorCode: Int) {
                isLoadingAd = false
                interstitialAd = null
                val callbacks = pendingLoadCallbacks.toList()
                pendingLoadCallbacks.clear()
                callbacks.forEach { it.second() }
            }
        }
        ad.loadAd(AdParam.Builder().build())
    }

    /** Wait for one load attempt, then show the ad or continue when loading fails/times out. */
    suspend fun showWhenReady(
        activity: Activity,
        timeoutMs: Long = 5_000L,
        onClose: (() -> Unit)? = null,
    ) {
        val loaded = if (isLoaded) {
            true
        } else {
            withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine { continuation ->
                    loadWithCallback(
                        activity = activity,
                        onFailed = { if (continuation.isActive) continuation.resume(false) },
                        onLoaded = { if (continuation.isActive) continuation.resume(true) },
                    )
                }
            } == true
        }

        if (loaded) show(activity, onClose = onClose) else onClose?.invoke()
    }

    fun show(
        activity: Activity,
        onCompleted: (() -> Unit)? = null,
        onClose: (() -> Unit)? = null,
    ) {
        var didClose = false
        fun closeOnce() {
            if (!didClose) {
                didClose = true
                onClose?.invoke()
            }
        }

        // A paywall is already a full-screen monetization surface. Do not allow a
        // delayed or duplicate interstitial callback to stack another ad over it.
        if (AdsGate.isSubscriptionScreenVisible ||
            AdsGate.isSubscribedProvider() || !AdsGate.canRequestAds || !isAdEnabled || isShowingAd
        ) {
            closeOnce()
            return
        }
        val ad = interstitialAd
        if (ad?.isLoaded != true) {
            load(activity)
            closeOnce()
            return
        }

        isShowingAd = true
        Log.d(TAG, "${adType}_INTERSTITIAL showing via Petal")
        AdsGate.isFullScreenAdShowing = true
        ad.adListener = object : AdListener() {
            override fun onAdClosed() {
                isShowingAd = false
                AdsGate.isFullScreenAdShowing = false
                AdsGate.onFullScreenAdClosed()
                Log.d(TAG, "${adType}_INTERSTITIAL closed")
                interstitialAd = null
                closeOnce()
                onCompleted?.invoke()
                load(activity)
            }

            override fun onAdFailed(errorCode: Int) {
                isShowingAd = false
                AdsGate.isFullScreenAdShowing = false
                AdsGate.onFullScreenAdClosed()
                interstitialAd = null
                closeOnce()
                load(activity)
            }
        }
        runCatching { ad.show(activity) }.onFailure {
            isShowingAd = false
            AdsGate.isFullScreenAdShowing = false
            AdsGate.onFullScreenAdClosed()
            interstitialAd = null
            closeOnce()
            load(activity)
        }
    }

    companion object {
        private const val TAG = "InterstitialAdManager"
        val shared = InterstitialAdManager(AdType.NORMAL)
        val frequencyShared = InterstitialAdManager(AdType.FREQUENCY)
    }
}
