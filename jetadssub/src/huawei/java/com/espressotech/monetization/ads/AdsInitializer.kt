package com.espressotech.monetization.ads

import android.app.Activity
import com.huawei.hms.ads.HwAds
import com.espressotech.monetization.Monetization

object AdsInitializer {
    fun initialize(activity: Activity) {
        if (!AdsGate.canRequestAds || !Monetization.isHuaweiAdsEnabled) return
        HwAds.init(activity)
        InterstitialAdManager.shared.load(activity)
        InterstitialAdManager.frequencyShared.load(activity)
    }
}
