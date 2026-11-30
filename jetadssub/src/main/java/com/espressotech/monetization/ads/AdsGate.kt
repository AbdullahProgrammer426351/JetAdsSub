package com.espressotech.monetization.ads

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object AdsGate {
    enum class AdProvider { GOOGLE_MEDIATION, YANDEX, STORE }

    var provider: AdProvider = AdProvider.STORE
        internal set
    var isSdkReady: Boolean by mutableStateOf(false)
        internal set
    var isSubscribedProvider: () -> Boolean = { false }
    var isPersonalizedAdsAllowed: () -> Boolean = { true }
    var canRequestAds: Boolean by mutableStateOf(true)
    var consentRevision: Int by mutableIntStateOf(0)
        private set
    var canShowResumeAppOpen: Boolean = false
    var isFullScreenAdShowing: Boolean = false
    var isSubscriptionScreenVisible: Boolean = false

    private var lastFullScreenAdClosedAtMillis: Long = 0L

    /**
     * A resume/app-open ad must never follow another full-screen ad. The Activity lifecycle
     * around ad dismissal is not consistent across ad providers, so suppression is tracked
     * here instead of relying only on Activity callbacks.
     */
    fun onFullScreenAdClosed() {
        lastFullScreenAdClosedAtMillis = SystemClock.elapsedRealtime()
    }

    fun isResumeAdSuppressed(): Boolean {
        if (isSubscriptionScreenVisible) return true
        return SystemClock.elapsedRealtime() - lastFullScreenAdClosedAtMillis <
            RESUME_AD_SUPPRESSION_WINDOW_MS
    }

    var isBannerEnabled: Boolean = true
    var isNativeEnabled: Boolean = true
    var isInterstitialEnabled: Boolean = true
    var isFrequencyInterstitialEnabled: Boolean = true
    var isAppOpenEnabled: Boolean = true
    var isFrequencyAppOpenEnabled: Boolean = true

    fun notifyConsentStateChanged() {
        consentRevision += 1
    }

    private const val RESUME_AD_SUPPRESSION_WINDOW_MS = 3_000L
}
