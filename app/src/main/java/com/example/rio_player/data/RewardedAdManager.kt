package com.example.rio_player.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.rio_player.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages preloading and displaying Google AdMob Rewarded Ads for Rio Shop
 * (3 ads per theme, 1 ad per app icon).
 */
object RewardedAdManager {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var currentAd: RewardedAd? = null

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun preload(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            if (currentAd != null || _isLoading.value) return@post
            _isLoading.value = true
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                BuildConfig.ADMOB_REWARDED_AD_UNIT_ID,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        currentAd = ad
                        _isLoading.value = false
                        _isAdReady.value = true
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.e("RewardedAdManager", "Preload failed: code=${loadAdError.code} domain=${loadAdError.domain} msg=${loadAdError.message} resp=${loadAdError.responseInfo}")
                        currentAd = null
                        _isLoading.value = false
                        _isAdReady.value = false
                    }
                }
            )
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onDismissedWithoutReward: () -> Unit = {},
        onError: (String) -> Unit
    ) {
        val appContext = activity.applicationContext
        mainHandler.post {
            val readyAd = currentAd
            if (readyAd != null) {
                presentAd(
                    activity = activity,
                    ad = readyAd,
                    onRewardEarned = onRewardEarned,
                    onDismissedWithoutReward = onDismissedWithoutReward,
                    onError = onError
                )
                return@post
            }

            // Load on demand if not yet preloaded
            _isLoading.value = true
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                BuildConfig.ADMOB_REWARDED_AD_UNIT_ID,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        _isLoading.value = false
                        _isAdReady.value = true
                        if (activity.isFinishing || activity.isDestroyed) {
                            currentAd = ad
                            return
                        }
                        presentAd(
                            activity = activity,
                            ad = ad,
                            onRewardEarned = onRewardEarned,
                            onDismissedWithoutReward = onDismissedWithoutReward,
                            onError = onError
                        )
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.e("RewardedAdManager", "On-demand load failed: code=${loadAdError.code} domain=${loadAdError.domain} msg=${loadAdError.message} resp=${loadAdError.responseInfo}")
                        currentAd = null
                        _isLoading.value = false
                        _isAdReady.value = false
                        val detail = if (BuildConfig.DEBUG) " [AdMob ${loadAdError.code}: ${loadAdError.message}]" else ""
                        onError("No hay anuncios disponibles en este momento. Revisa tu conexión e inténtalo de nuevo.$detail")
                    }
                }
            )
        }
    }

    private fun presentAd(
        activity: Activity,
        ad: RewardedAd,
        onRewardEarned: () -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onError: (String) -> Unit
    ) {
        currentAd = null
        _isAdReady.value = false
        var rewardEarned = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preload(activity.applicationContext)
                if (!rewardEarned) {
                    onDismissedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preload(activity.applicationContext)
                onError("No se pudo mostrar el anuncio. Inténtalo nuevamente.")
            }
        }

        ad.show(activity) {
            rewardEarned = true
            onRewardEarned()
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
