# JetAdsSub

Android library for store billing and ad handling used by Espresso Tech apps. It contains no subscription screen or application specific UI. It provides billing state and checkout operations, ad managers and ad slots, consent handling, and market/provider selection.

## Add it to an app

Publish a versioned Git tag and consume the Google Play artifact from JitPack (`com.github.<owner>.JetAdsSub:jetadssub:<version>`). The Huawei AppGallery variant is published separately as `com.github.<owner>.JetAdsSub:jetadssub-huawei:<version>`. Each coordinate contains one store variant, so the consuming app does not need matching Gradle flavors.

```kotlin
dependencies {
    implementation("com.github.<owner>.JetAdsSub:jetadssub:<version>")
}
```

Add JitPack and Yandex's Maven repository to dependency resolution; Huawei apps also need Huawei's Maven repository. For AppGallery, replace `jetadssub` with `jetadssub-huawei` in the dependency coordinate.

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
    enableAdMobAds = true,
    enableMetaMediation = true,
)
```

The switches default to `true`; pass `false` to disable a provider. Google and Yandex are selected as providers according to Russian market detection and the switches. AdMob is the Google provider; Meta Audience Network is bundled as its AdMob mediation adapter. Setting `enableMetaMediation = false` disables mediation adapter initialization before AdMob initializes (Meta is the only mediation adapter bundled here). Product IDs and production ad unit IDs remain app supplied. Set `russianMarketUsesAdsInsteadOfSubscription` to grant effective premium access without a store purchase in the Russian market. Google builds select Yandex when the device region is RU or its timezone is a recognized Russian timezone, provided Yandex IDs and the enable switch are present. Language alone does not select Yandex. A debug-only `ads_provider_override` Activity extra accepts `google` or `yandex`; using it also selects the library's hardcoded test IDs for that debug run, independent of the Remote Config test-ID value. Release builds ignore the override and always use production IDs.

For store-managed releases, call `Monetization.checkForUpdates(activity)` once when the main Activity starts. It uses AppGallery checkUpdate in the Huawei artifact and is a no-op in the Google artifact. SDK initialization that needs an Activity stays in the Activity flow. After the host has resolved subscription entitlement, initialize Remote Config and consent, then invoke `AdsInitializer.initialize(activity)` from the consent completion callback. This avoids requesting ads before consent and keeps Activity lifecycle ownership with the app. The library owns the SDK calls and preload behavior. `InterstitialAdManager.shared.showWhenReady(activity, onClose = ...)` is available in both store artifacts, so shared app startup flows can use the same API for Google, Yandex, and Huawei builds.

Create `SubscriptionViewModel` after `Monetization.initialize`. Its `uiState` exposes store entitlement and effective access; `onHostReady`, `purchase`, `restorePurchases`, and `handlePurchaseResult` are the UI independent billing operations. The app owns its purchase screen and calls these APIs from that screen.

## Build variants

The library has `google` and `huawei` product flavors. Google Ads, Yandex, Meta's AdMob mediation adapter, Google Play Billing, and UMP dependencies are confined to `google`; Huawei Ads and IAP dependencies are confined to `huawei`. Both use the same public package and config. Firebase Remote Config keys use `<suffix>_<remoteConfigPrefix>`: `bannerAdStatus`, `nativeAdStatus`, `interstitialAdStatus`, `frequencyinterstitialAdStatus`, `appOpenAdStatus`, and `frequency_appOpenAdStatus` toggle individual formats; `enableTestAds` selects library test IDs. Status flags default to enabled. The test-ID flag defaults to enabled locally but is honored only in debug builds; release always uses production IDs. The test Google Mobile Ads, Yandex, and Huawei IDs are hardcoded in the library. Apps using ads should include the Firebase configuration required by their app setup.

## Source

Initial implementation is consolidated from the `monetization` module in Image-to-Word and PDF Compressor, with the provider and Russian market policy approach cross checked against Paraphraser. No example project files were modified.
