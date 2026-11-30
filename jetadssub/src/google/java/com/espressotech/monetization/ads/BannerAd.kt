package com.espressotech.monetization.ads

import android.app.Activity
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.yandex.mobile.ads.banner.BannerAdSize
import com.yandex.mobile.ads.banner.BannerAdEventListener
import com.yandex.mobile.ads.banner.BannerAdView
import com.yandex.mobile.ads.common.AdRequest as YandexAdRequest
import com.yandex.mobile.ads.common.AdRequestError
import com.yandex.mobile.ads.common.ImpressionData
import kotlin.math.roundToInt

/** Provider-neutral banner used by all existing Compose screens. */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    val activity = LocalActivity.current ?: return
    if (AdsGate.isSubscribedProvider() || !AdsGate.isBannerEnabled ||
        !AdsGate.canRequestAds || !AdsGate.isSdkReady
    ) return

    key(AdsGate.provider, AdsGate.consentRevision) {
        if (AdsGate.provider == AdsGate.AdProvider.YANDEX) {
            YandexBanner(activity, modifier)
        } else {
            GoogleBanner(activity, modifier)
        }
    }
}

@Composable
private fun GoogleBanner(activity: Activity, modifier: Modifier) {
    val adUnitId = AdsId.bannerId
    if (adUnitId.isBlank()) return
    // Preserve the original AdMob integration from before Yandex was added.
    val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, 360)
    AndroidView(
        modifier = modifier.fillMaxWidth().height(50.dp),
        factory = {
            AdView(it).apply {
                setAdSize(adSize)
                this.adUnitId = adUnitId
                adListener = object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.e(TAG, "Google banner failed: ${error.code} ${error.message}")
                    }
                }
                loadAd(AdRequestHelper.createRequest(AdsGate.isPersonalizedAdsAllowed()))
            }
        },
        onRelease = { it.destroy() },
    )
}

@Composable
private fun YandexBanner(activity: Activity, modifier: Modifier) {
    val adUnitId = AdsId.yandexBannerId
    if (adUnitId.isBlank()) return
    val widthDp = (activity.resources.displayMetrics.widthPixels /
        activity.resources.displayMetrics.density).roundToInt()
    val adSize = BannerAdSize.sticky(activity, widthDp)
    AndroidView(
        modifier = modifier.fillMaxWidth().height(adSize.height.dp),
        factory = {
            BannerAdView(it).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                setAdSize(adSize)
                setBannerAdEventListener(object : BannerAdEventListener {
                    override fun onAdLoaded() = Unit
                    override fun onAdFailedToLoad(error: AdRequestError) {
                        Log.e(TAG, "Yandex banner failed: ${error.code} ${error.description}")
                    }
                    override fun onAdClicked() = Unit
                    override fun onImpression(impressionData: ImpressionData?) = Unit
                })
                loadAd(YandexAdRequest.Builder(adUnitId).build())
            }
        },
        onRelease = { it.destroy() },
    )
}

private const val TAG = "BannerAd"
