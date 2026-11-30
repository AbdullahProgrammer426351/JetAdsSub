package com.espressotech.monetization.ads

import android.content.Context
import android.graphics.Color
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.espressotech.monetization.R
import com.yandex.mobile.ads.common.AdBindingResult
import com.yandex.mobile.ads.common.AdRequest as YandexAdRequest
import com.yandex.mobile.ads.common.AdRequestError
import com.yandex.mobile.ads.common.ImpressionData
import com.yandex.mobile.ads.nativeads.MediaView as YandexMediaView
import com.yandex.mobile.ads.nativeads.NativeAd as YandexNativeAd
import com.yandex.mobile.ads.nativeads.NativeAdEventListener
import com.yandex.mobile.ads.nativeads.NativeAdLoadListener
import com.yandex.mobile.ads.nativeads.NativeAdLoader
import com.yandex.mobile.ads.nativeads.NativeAdView as YandexNativeAdView
import com.yandex.mobile.ads.nativeads.NativeAdViewBinder
import com.yandex.mobile.ads.nativeads.Rating
import java.util.Locale

@Composable
fun NativeAdCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val adUnitId = if (AdsGate.provider == AdsGate.AdProvider.YANDEX) {
        AdsId.yandexNativeId
    } else {
        AdsId.nativeId
    }

    if (activity == null || adUnitId.isBlank() || AdsGate.isSubscribedProvider() ||
        !AdsGate.isNativeEnabled || !AdsGate.canRequestAds || !AdsGate.isSdkReady
    ) return

    if (AdsGate.provider == AdsGate.AdProvider.YANDEX) {
        YandexNativeAdCard(modifier, adUnitId)
        return
    }

    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }
    var adLoader by remember { mutableStateOf<AdLoader?>(null) }

    DisposableEffect(nativeAd) {
        val ad = nativeAd
        onDispose { ad?.destroy() }
    }

    LaunchedEffect(adUnitId, AdsGate.consentRevision) {
        adLoader = AdLoader.Builder(context, adUnitId)
            .forNativeAd { ad ->
                nativeAd?.destroy()
                nativeAd = ad
                adLoader = null
            }
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e(TAG, "Google native ad failed: ${error.code} ${error.message}")
                    adLoader = null
                }
            })
            .build()

        val request = AdRequestHelper.createRequest(AdsGate.isPersonalizedAdsAllowed())
        adLoader?.loadAd(request)
    }

    nativeAd?.let { ad ->
        key(ad) {
            AndroidView(
                modifier = modifier,
                factory = { ctx ->
                    val layoutParamsParent = FrameLayout(ctx)
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.native_ad_view, layoutParamsParent, false) as NativeAdView
                    populateNativeAdView(ad, view)
                    view
                },
                onRelease = { it.destroy() },
            )
        }
    }
}

@Composable
private fun YandexNativeAdCard(modifier: Modifier, adUnitId: String) {
    val context = LocalContext.current
    var loadedNativeAd by remember { mutableStateOf<YandexNativeAd?>(null) }
    val loader = remember { NativeAdLoader(context.applicationContext) }

    DisposableEffect(loader) {
        onDispose { loader.cancelLoading() }
    }

    DisposableEffect(loadedNativeAd) {
        val ad = loadedNativeAd
        onDispose { ad?.setNativeAdEventListener(null) }
    }

    LaunchedEffect(adUnitId, AdsGate.consentRevision) {
        loader.loadAd(
            YandexAdRequest.Builder(adUnitId).build(),
            object : NativeAdLoadListener {
                override fun onAdLoaded(nativeAd: YandexNativeAd) {
                    loadedNativeAd = nativeAd
                }

                override fun onAdFailedToLoad(error: AdRequestError) {
                    Log.e(TAG, "Yandex native ad failed: ${error.code} ${error.description}")
                    loadedNativeAd = null
                }
            },
        )
    }

    loadedNativeAd?.let { ad ->
        key(ad) {
            AndroidView(
                modifier = modifier,
                factory = { ctx -> createYandexNativeView(ctx, ad) },
            )
        }
    }
}

private fun createYandexNativeView(context: Context, ad: YandexNativeAd): YandexNativeAdView {
    val root = YandexNativeAdView(context)
    val density = context.resources.displayMetrics.density
    fun dp(value: Int) = (value * density).toInt()

    val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(8), dp(12), dp(8))
        setBackgroundColor(Color.WHITE)
    }

    val sponsored = TextView(context).apply { textSize = 11f }
    val age = TextView(context).apply { textSize = 11f }
    val warning = TextView(context).apply { textSize = 11f }
    val feedback = ImageView(context).apply {
        minimumWidth = dp(32)
        minimumHeight = dp(32)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
    }
    val attributionRow = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(sponsored)
        addView(age, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(warning)
        addView(feedback, LinearLayout.LayoutParams(dp(32), dp(32)))
    }

    val icon = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    val favicon = ImageView(context).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    val title = TextView(context).apply {
        textSize = 16f
        setTextColor(Color.BLACK)
        maxLines = 2
    }
    val domain = TextView(context).apply {
        textSize = 12f
        setTextColor(Color.DKGRAY)
    }
    val headlineText = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(title)
        addView(domain)
    }
    val headlineRow = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            marginEnd = dp(8)
        })
        addView(headlineText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(favicon, LinearLayout.LayoutParams(dp(32), dp(32)))
    }

    val body = TextView(context).apply {
        setTextColor(Color.DKGRAY)
        maxLines = 2
    }
    val price = TextView(context).apply { textSize = 12f }
    val rating = YandexRatingView(context)
    val reviewCount = TextView(context).apply { textSize = 12f }
    val detailsRow = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(rating)
        addView(reviewCount)
        addView(price)
    }
    val media = YandexMediaView(context).apply {
        minimumWidth = dp(300)
        minimumHeight = dp(160)
    }
    val callToAction = TextView(context).apply {
        textSize = 15f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(255, 100, 126))
        setPadding(0, dp(8), 0, dp(8))
    }

    content.addView(attributionRow)
    content.addView(headlineRow)
    content.addView(body)
    content.addView(detailsRow)
    content.addView(media, LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(160),
    ))
    content.addView(callToAction)
    root.addView(content, ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    ))

    val binder = NativeAdViewBinder.Builder(root)
        .setAgeView(age)
        .setBodyView(body)
        .setCallToActionView(callToAction)
        .setDomainView(domain)
        .setFaviconView(favicon)
        .setFeedbackView(feedback)
        .setIconView(icon)
        .setMediaView(media)
        .setPriceView(price)
        .setRatingView(rating)
        .setReviewCountView(reviewCount)
        .setSponsoredView(sponsored)
        .setTitleView(title)
        .setWarningView(warning)
        .build()

    when (val result = ad.bindNativeAd(binder)) {
        is AdBindingResult.Failure -> {
            root.visibility = View.GONE
            Log.e(
                TAG,
                "Yandex native bind failed; missing=${result.missingAssetName}",
                result.exception,
            )
        }
        AdBindingResult.Success -> {
            root.visibility = View.VISIBLE
            ad.setNativeAdEventListener(object : NativeAdEventListener {
                override fun onAdClicked() = Unit
                override fun onImpression(impressionData: ImpressionData?) = Unit
            })
        }
    }
    return root
}

private class YandexRatingView(context: Context) : TextView(context), Rating {
    private var value = 0f

    override fun getRating(): Float = value

    override fun setRating(rating: Float) {
        value = rating
        text = if (rating > 0f) String.format(Locale.getDefault(), "★ %.1f", rating) else ""
    }
}

private fun populateNativeAdView(nativeAd: NativeAd, adView: NativeAdView) {
    val headlineView = adView.findViewById<TextView>(R.id.ad_headline)
    val advertiserView = adView.findViewById<TextView>(R.id.ad_advertiser)
    val bodyView = adView.findViewById<TextView>(R.id.ad_body)
    val iconView = adView.findViewById<ImageView>(R.id.ad_icon)
    val mediaView = adView.findViewById<MediaView>(R.id.ad_media)
    val ctaView = adView.findViewById<TextView>(R.id.ad_cta)

    headlineView.text = nativeAd.headline
    adView.headlineView = headlineView

    val advertiser = nativeAd.advertiser
    if (advertiser == null) {
        advertiserView.visibility = android.view.View.GONE
    } else {
        advertiserView.text = advertiser
        advertiserView.visibility = android.view.View.VISIBLE
        adView.advertiserView = advertiserView
    }

    val body = nativeAd.body
    if (body == null) {
        bodyView.visibility = android.view.View.GONE
    } else {
        bodyView.text = body
        bodyView.visibility = android.view.View.VISIBLE
        adView.bodyView = bodyView
    }

    val icon = nativeAd.icon
    if (icon == null) {
        iconView.visibility = android.view.View.GONE
    } else {
        iconView.setImageDrawable(icon.drawable)
        iconView.visibility = android.view.View.VISIBLE
        adView.iconView = iconView
    }

    val callToAction = nativeAd.callToAction
    if (callToAction == null) {
        ctaView.visibility = View.GONE
        adView.callToActionView = null
    } else {
        ctaView.text = callToAction
        ctaView.visibility = View.VISIBLE
        adView.callToActionView = ctaView
    }

    adView.mediaView = mediaView
    mediaView.mediaContent = nativeAd.mediaContent

    adView.setNativeAd(nativeAd)
}

private const val TAG = "NativeAdCard"
