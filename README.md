# JetAdsSub

Android library for store billing and ad handling used by Espresso Tech apps. It contains no subscription screen or application specific UI. It provides billing state and checkout operations, ad managers and ad slots, consent handling, and market/provider selection.

## Add it to an app

Publish a versioned Git tag and consume the library artifact from JitPack (the artifact path for this multi module repository is `com.github.<owner>.JetAdsSub:jetadssub:<version>`). Add JitPack to the consuming project's dependency repositories, then:

```kotlin
dependencies {
    implementation("com.github.<owner>.JetAdsSub:jetadssub:<version>")
}
```

The app must select the matching `google` or `huawei` library flavor. The examples use the same `store` flavor dimension. Keep matching app and library variants (Google Play with `google`, Huawei AppGallery with `huawei`).

Initialize once in the app's `Application.onCreate`; the library retains application context and selects its market policy there:

```kotlin
Monetization.initialize(
    context = this,
    config = MonetizationConfig(
        isDebug = BuildConfig.DEBUG,
        remoteConfigPrefix = "my_app",
        productIds = listOf("weekly", "yearly"),
        defaultProductId = "weekly",
        adUnitIds = AdUnitIds(/* app's Google/Huawei unit IDs */),
        yandexAdUnitIds = YandexAdUnitIds(/* app's Yandex unit IDs */),
        weekLabel = "week",
        noSubscriptionFoundMessage = "No subscription found",
        russianMarketUsesAdsInsteadOfSubscription = true,
    ),
    enableHuaweiAds = true,
    enableYandexAds = true,
)
```

The two provider switches default to `true`; pass `false` to disable either provider. Product IDs and ad unit IDs remain app supplied. Set `russianMarketUsesAdsInsteadOfSubscription` to grant effective premium access without a store purchase in the Russian market. Google builds select Yandex when the device region is RU or its timezone is a recognized Russian timezone, provided Yandex IDs and the enable switch are present. Language alone does not select Yandex. A debug-only `ads_provider_override` Activity extra accepts `google` or `yandex`.

SDK initialization that needs an Activity stays in the Activity flow. After the host has resolved subscription entitlement, initialize Remote Config and consent, then invoke `AdsInitializer.initialize(activity)` from the consent completion callback. This avoids requesting ads before consent and keeps Activity lifecycle ownership with the app. The library owns the SDK calls and preload behavior.

Create `SubscriptionViewModel` after `Monetization.initialize`. Its `uiState` exposes store entitlement and effective access; `onHostReady`, `purchase`, `restorePurchases`, and `handlePurchaseResult` are the UI independent billing operations. The app owns its purchase screen and calls these APIs from that screen.

## Build variants

The library has `google` and `huawei` product flavors. Google Ads, Yandex, Google Play Billing, and UMP dependencies are confined to `google`; Huawei Ads and IAP dependencies are confined to `huawei`. Both use the same public package and config. Firebase Remote Config is used for the debug test-ad switch. Apps using ads should include the Firebase configuration required by their app setup.

## Source

Initial implementation is consolidated from the `monetization` module in Image-to-Word and PDF Compressor, with the provider and Russian market policy approach cross checked against Paraphraser. No example project files were modified.
