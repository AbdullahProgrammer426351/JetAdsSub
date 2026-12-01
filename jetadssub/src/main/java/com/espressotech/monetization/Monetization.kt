package com.espressotech.monetization

import android.content.Context
import com.espressotech.monetization.config.MonetizationConfig
import com.espressotech.monetization.MarketAccessPolicy

object Monetization {
    private var appContext: Context? = null
    private var storedConfig: MonetizationConfig? = null
    var isHuaweiAdsEnabled: Boolean = true
        private set
    var isYandexAdsEnabled: Boolean = true
        private set
    var isAdMobAdsEnabled: Boolean = true
        private set
    var isMetaMediationEnabled: Boolean = true
        private set

    val isInitialized: Boolean get() = storedConfig != null

    val config: MonetizationConfig
        get() = storedConfig
            ?: error("Monetization.initialize(context, config) must be called before use")

    val applicationContext: Context
        get() = appContext
            ?: error("Monetization.initialize(context, config) must be called before use")

    /** Call once from Application.onCreate. Provider and Russian market policy are selected here. */
    @JvmOverloads
    fun initialize(
        context: Context,
        config: MonetizationConfig,
        enableHuaweiAds: Boolean = true,
        enableYandexAds: Boolean = true,
        enableAdMobAds: Boolean = true,
        enableMetaMediation: Boolean = true,
    ) {
        appContext = context.applicationContext
        storedConfig = config
        isHuaweiAdsEnabled = enableHuaweiAds
        isYandexAdsEnabled = enableYandexAds
        isAdMobAdsEnabled = enableAdMobAds
        isMetaMediationEnabled = enableMetaMediation
        MarketAccessPolicy.initialize(context.applicationContext)
    }
}
