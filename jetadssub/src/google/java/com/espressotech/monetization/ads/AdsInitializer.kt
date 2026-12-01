package com.espressotech.monetization.ads

import android.app.Activity
import com.espressotech.monetization.Monetization
import com.google.android.gms.ads.MobileAds
import com.yandex.mobile.ads.common.YandexAds

object AdsInitializer {
    fun initialize(activity: Activity) {
        if (!AdsGate.canRequestAds) return
        if (AdsGate.provider == AdsGate.AdProvider.YANDEX) {
            YandexAds.enableLogging(Monetization.config.isDebug)
            YandexAds.enableDebugErrorIndicator(Monetization.config.isDebug)
            YandexAds.setUserConsent(AdsGate.isPersonalizedAdsAllowed())
            YandexAds.setLocationTracking(AdsGate.isPersonalizedAdsAllowed())
        }
        if (AdsGate.isSdkReady) {
            preload(activity)
            return
        }
        when (AdsGate.provider) {
            AdsGate.AdProvider.YANDEX -> {
                YandexAds.initialize(activity.applicationContext) {
                    AdsGate.isSdkReady = true
                    preload(activity)
                }
            }
            AdsGate.AdProvider.GOOGLE_MEDIATION -> {
                if (!Monetization.isAdMobAdsEnabled) return
                if (!Monetization.isMetaMediationEnabled) {
                    // This legacy GMA SDK API suppresses mediation adapter initialization before
                    // the first request. Meta is the only bundled mediation adapter in this SDK.
                    MobileAds.disableMediationAdapterInitialization(activity.applicationContext)
                }
                // Google supported requests immediately after initialize() in the original
                // pre-Yandex implementation; its SDK queues work while initialization finishes.
                MobileAds.initialize(activity)
                AdsGate.isSdkReady = true
                preload(activity)
            }
            AdsGate.AdProvider.STORE -> Unit
        }
    }

    private fun preload(activity: Activity) {
        InterstitialAdManager.shared.load(activity)
        InterstitialAdManager.frequencyShared.load(activity)
        FrequencyAppOpenAdManager.shared.load(activity)
        AppOpenAdManager.shared.loadIfNeeded(activity)
    }
}
