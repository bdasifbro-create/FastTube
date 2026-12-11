package com.example.app

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.material.appbar.MaterialToolbar

class MainActivity : AppCompatActivity() {

    private lateinit var adManager: SixHourAdManager
    private lateinit var webView: WebView
    private lateinit var bannerContainer: FrameLayout
    private var bannerAdView: AdView? = null
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null

    private val telegramUrl = "https://t.me/your_telegram_channel"

    private val testBannerAdUnitId = "ca-app-pub-3940256099942544/6300978111"
    private val testInterstitialAdUnitId = "ca-app-pub-3940256099942544/1033173712"
    private val testRewardedAdUnitId = "ca-app-pub-3940256099942544/5224354917"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_main)

            adManager = SixHourAdManager(this)
            bannerContainer = findViewById(R.id.banner_ad_container)
            webView = findViewById(R.id.main_webview)

            setupWebView()
            setupToolbarAndMenu()
            setupBottomTabs()

            try {
                MobileAds.initialize(this) {
                    runOnUiThread {
                        setupBannerAd()
                        loadInterstitialAd()
                        loadRewardedAd()
                    }
                }
            } catch (_: Exception) {
            }

            startBackgroundPlaybackService("FastTube Ready")

            adManager.checkAndTriggerSixHourAd { onAdFinished ->
                showLoadedInterstitial(onAdFinished)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Startup error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupBannerAd() {
        try {
            val adView = AdView(this).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = testBannerAdUnitId
            }
            bannerContainer.removeAllViews()
            bannerContainer.addView(adView)
            bannerContainer.visibility = FrameLayout.VISIBLE
            adView.loadAd(AdRequest.Builder().build())
            bannerAdView = adView
        } catch (_: Exception) {
        }
    }

    private fun loadInterstitialAd() {
        try {
            InterstitialAd.load(
                this,
                testInterstitialAdUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                    }
                }
            )
        } catch (_: Exception) {
        }
    }

    private fun showLoadedInterstitial(onAdFinished: () -> Unit) {
        val ad = interstitialAd
        if (ad != null && !isFinishing) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    loadInterstitialAd()
                    onAdFinished()
                }
            }
            ad.show(this)
        } else {
            loadInterstitialAd()
            onAdFinished()
        }
    }

    private fun loadRewardedAd() {
        try {
            RewardedAd.load(
                this,
                testRewardedAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                    }
                }
            )
        } catch (_: Exception) {
        }
    }

    private fun activateRemoveAds24hWithReward() {
        if (adManager.is24hAdFreeActive()) {
            Toast.makeText(this, "24h ad-free already active", Toast.LENGTH_SHORT).show()
            return
        }

        val ad = rewardedAd
        if (ad != null && !isFinishing) {
            var earned = false
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    rewardedAd = null
                    loadRewardedAd()
                    if (earned) {
                        adManager.activate24hAdFree()
                        Toast.makeText(this@MainActivity, "Ads removed for 24h", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            ad.show(this) {
                earned = true
            }
        } else {
            loadRewardedAd()
            Toast.makeText(this, "Rewarded ad loading, try again", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupWebView() {
        try {
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    val title = view?.title?.takeIf { it.isNotBlank() } ?: "FastTube"
                    startBackgroundPlaybackService(title)
                }
            }
            webView.loadUrl("https://m.youtube.com")
        } catch (_: Exception) {
        }
    }

    private fun setupToolbarAndMenu() {
        val toolbar = findViewById<MaterialToolbar>(R.id.top_toolbar)
        toolbar.inflateMenu(R.menu.top_menu)
        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_join_telegram -> {
                    openExternalUrl(telegramUrl)
                    true
                }
                R.id.action_remove_ads_24h -> {
                    activateRemoveAds24hWithReward()
                    true
                }
                R.id.action_app_settings -> {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                    }
                    startActivity(intent)
                    true
                }
                R.id.action_reload -> {
                    webView.reload()
                    true
                }
                R.id.action_share_app -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Check out FastTube!")
                    }
                    startActivity(Intent.createChooser(shareIntent, "Share FastTube"))
                    true
                }
                R.id.action_exit -> {
                    try {
                        stopService(Intent(this, MediaPlaybackService::class.java))
                    } catch (_: Exception) {
                    }
                    finishAffinity()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupBottomTabs() {
        findViewById<Button>(R.id.tab_home).setOnClickListener {
            webView.loadUrl("https://m.youtube.com")
        }
        findViewById<Button>(R.id.tab_shorts).setOnClickListener {
            webView.loadUrl("https://m.youtube.com/shorts")
        }
        findViewById<Button>(R.id.tab_you).setOnClickListener {
            webView.loadUrl("https://m.youtube.com/feed/library")
        }
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startBackgroundPlaybackService(title: String) {
        try {
            val intent = Intent(this, MediaPlaybackService::class.java).apply {
                putExtra(MediaPlaybackService.EXTRA_TITLE, title)
            }
            ContextCompat.startForegroundService(this, intent)
        } catch (_: Exception) {
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            bannerAdView?.pause()
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            bannerAdView?.resume()
            adManager.checkAndTriggerSixHourAd { onAdFinished ->
                showLoadedInterstitial(onAdFinished)
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            bannerAdView?.destroy()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
