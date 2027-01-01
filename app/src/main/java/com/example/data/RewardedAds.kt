package com.example.data

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * v10.0 AdMob rewarded ad: 2ta ad dekhle +2 free scan.
 *
 * Zihad-er real AdMob ID bosano ache (App ID manifest-e,
 * Rewarded unit niche default). Engine tab-er field diye unit
 * ID bodlano jay. Sotti kotha: AdMob app review pending thakle
 * real ad nao aste pare — tokhon honest error dekhabe, fake
 * ad/reward deya hobe na.
 */
object RewardedAds {
    private const val PREFS = "admob_settings"
    private const val KEY_UNIT_ID = "rewarded_unit_id"
    // Zihad-er real Rewarded ad unit (2027-01-02)
    const val DEFAULT_UNIT_ID = "ca-app-pub-7830005237072224/2463043896"
    private var initialized = false
    private var loading = false

    fun unitId(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_UNIT_ID, null)?.trim()
            ?.ifBlank { DEFAULT_UNIT_ID } ?: DEFAULT_UNIT_ID

    fun saveUnitId(context: Context, unitId: String) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_UNIT_ID, unitId.trim()).apply()
    }

    fun isSetup(context: Context): Boolean = unitId(context).isNotBlank()

    /**
     * Rewarded ad load kore dekhay. Reward pele onReward(grantedScan)
     * — 2ta ad sesh hole +2 scan. Sob obosthay onMessage-e Bangla
     * karon jabe, chupchap fail hobe na.
     */
    fun showRewardedAd(
        activity: Activity,
        onReward: (grantedScans: Int) -> Unit,
        onMessage: (String) -> Unit
    ) {
        val unit = unitId(activity)
        if (unit.isBlank()) {
            onMessage(
                "Ad setup baki: Admin Zihad-ke AdMob Rewarded ad " +
                    "unit ID bosate hobe. ID bosale 2ta ad dekhle " +
                    "+2 free scan paba."
            )
            return
        }
        if (loading) {
            onMessage("Ad load hocche, ektu opekkha koro…")
            return
        }
        if (!initialized) {
            MobileAds.initialize(activity) { }
            initialized = true
        }
        loading = true
        onMessage("Ad load hocche…")
        RewardedAd.load(
            activity,
            unit,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    loading = false
                    var rewarded = false
                    ad.fullScreenContentCallback =
                        object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                if (!rewarded) {
                                    onMessage(
                                        "Ad majhkhane bondho — " +
                                            "scan jog holo na. " +
                                            "Puro ad dekhle reward paba."
                                    )
                                }
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                error: AdError
                            ) {
                                onMessage(
                                    "Ad dekhano gelo na (${error.message}). " +
                                        "Pore abar try koro."
                                )
                            }
                        }
                    ad.show(activity) {
                        rewarded = true
                        val granted = AccessManager(activity)
                            .recordRewardedAdWatched()
                        onReward(granted)
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                    onMessage(
                        "Ad load holo na (${error.message}). " +
                            "Internet/AdMob setup check kore pore " +
                            "abar try koro."
                    )
                }
            }
        )
    }
}
