package com.example.app

import android.content.Context
import android.content.SharedPreferences

class SixHourAdManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("fasttube_ad_prefs", Context.MODE_PRIVATE)

    private val sixHoursMs = 6 * 60 * 60 * 1000L
    private val twentyFourHoursMs = 24 * 60 * 60 * 1000L

    fun is24hAdFreeActive(): Boolean {
        val until = prefs.getLong(KEY_AD_FREE_24H_UNTIL, 0L)
        return System.currentTimeMillis() < until
    }

    fun activate24hAdFree() {
        val newUntil = System.currentTimeMillis() + twentyFourHoursMs
        prefs.edit().putLong(KEY_AD_FREE_24H_UNTIL, newUntil).apply()
    }

    fun checkAndTriggerSixHourAd(showLongAd: (onAdFinished: () -> Unit) -> Unit) {
        if (is24hAdFreeActive()) return

        val now = System.currentTimeMillis()
        val lastShownAt = prefs.getLong(KEY_LAST_SIX_HOUR_AD_TIME, 0L)

        // নতুন ইউজার প্রথমবার অ্যাপ ওপেন করলে সাথে সাথে অ্যাড না দিয়ে বর্তমান সময় সেভ করবে
        if (lastShownAt == 0L) {
            prefs.edit().putLong(KEY_LAST_SIX_HOUR_AD_TIME, now).apply()
            return
        }

        // ৬ ঘণ্টা পার হলে অ্যাড দেখাবে
        if ((now - lastShownAt) >= sixHoursMs) {
            showLongAd {
                prefs.edit().putLong(KEY_LAST_SIX_HOUR_AD_TIME, System.currentTimeMillis()).apply()
            }
        }
    }

    companion object {
        private const val KEY_AD_FREE_24H_UNTIL = "ad_free_24h_until"
        private const val KEY_LAST_SIX_HOUR_AD_TIME = "last_six_hour_ad_time"
    }
}
