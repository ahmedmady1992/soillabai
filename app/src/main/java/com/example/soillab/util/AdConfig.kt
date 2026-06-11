package com.example.soillab.util

import com.example.soillab.BuildConfig

object AdConfig {
    /**
     * Set this to false ONLY when you have verified your production ad units
     * and are ready for the final store build.
     */
    private const val FORCE_TEST_ADS = false

    // Interstitial Ad Unit IDs
    private const val INTERSTITIAL_TEST_ID = "ca-app-pub-3940256099942544/1033173712"
    private const val INTERSTITIAL_PROD_ID = "ca-app-pub-5449555994889303/3882772739"

    // Rewarded Ad Unit IDs
    private const val REWARDED_TEST_ID = "ca-app-pub-3940256099942544/5224354917"
    private const val REWARDED_PROD_ID = "ca-app-pub-5449555994889303/2453664790"

    // Banner Ad Unit IDs
    private const val BANNER_TEST_ID = "ca-app-pub-3940256099942544/6300978111"
    private const val BANNER_PROD_ID = "ca-app-pub-5449555994889303/6190770529"

    val interstitialId: String
        get() = if (BuildConfig.DEBUG || FORCE_TEST_ADS) INTERSTITIAL_TEST_ID else INTERSTITIAL_PROD_ID

    val rewardedId: String
        get() = if (BuildConfig.DEBUG || FORCE_TEST_ADS) REWARDED_TEST_ID else REWARDED_PROD_ID

    val bannerId: String
        get() = if (BuildConfig.DEBUG || FORCE_TEST_ADS) BANNER_TEST_ID else BANNER_PROD_ID
}
