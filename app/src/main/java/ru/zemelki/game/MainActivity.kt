package ru.zemelki.game

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.yandex.mobile.ads.banner.BannerAdSize
import com.yandex.mobile.ads.banner.BannerAdView
import com.yandex.mobile.ads.common.AdError
import com.yandex.mobile.ads.common.AdRequest
import com.yandex.mobile.ads.common.AdRequestConfiguration
import com.yandex.mobile.ads.common.AdRequestError
import com.yandex.mobile.ads.common.ImpressionData
import com.yandex.mobile.ads.common.MobileAds
import com.yandex.mobile.ads.rewarded.Reward
import com.yandex.mobile.ads.rewarded.RewardedAd
import com.yandex.mobile.ads.rewarded.RewardedAdEventListener
import com.yandex.mobile.ads.rewarded.RewardedAdLoadListener
import com.yandex.mobile.ads.rewarded.RewardedAdLoader

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var rewardedAd: RewardedAd? = null
    private var rewardedAdLoader: RewardedAdLoader? = null

    // ЗАМЕНИТЕ НА СВОИ ID ИЗ КАБИНЕТА РСЯ ПЕРЕД ПУБЛИКАЦИЕЙ В RUSTORE:
    private val BANNER_AD_UNIT_ID = "demo-banner-yandex"
    private val REWARDED_AD_UNIT_ID = "demo-rewarded-yandex"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        MobileAds.initialize(this) {}

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF0A0F0A.toInt())
        }

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(WebAppInterface(), "Android")
            loadUrl("file:///android_asset/index.html")
        }

        val bannerContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val bannerAd = BannerAdView(this).apply {
            setAdUnitId(BANNER_AD_UNIT_ID)
            setAdSize(BannerAdSize.stickySize(this@MainActivity, 360))
            loadAd(AdRequest.Builder().build())
        }
        bannerContainer.addView(bannerAd)

        root.addView(webView)
        root.addView(bannerContainer)
        setContentView(root)

        setupRewardedAd()
    }

    private fun setupRewardedAd() {
        rewardedAdLoader = RewardedAdLoader(this).apply {
            setAdLoadListener(object : RewardedAdLoadListener {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                }
                override fun onAdFailedToLoad(error: AdRequestError) {
                    rewardedAd = null
                }
            })
        }
        loadNextRewardedAd()
    }

    private fun loadNextRewardedAd() {
        rewardedAdLoader?.loadAd(AdRequestConfiguration.Builder(REWARDED_AD_UNIT_ID).build())
    }

    inner class WebAppInterface {
        @JavascriptInterface
        fun showRewardedAd() {
            runOnUiThread {
                val ad = rewardedAd
                if (ad != null) {
                    ad.setAdEventListener(object : RewardedAdEventListener {
                        override fun onAdShown() {}
                        override fun onAdFailedToShow(adError: AdError) { loadNextRewardedAd() }
                        override fun onAdDismissed() {
                            rewardedAd = null
                            loadNextRewardedAd()
                        }
                        override fun onAdClicked() {}
                        override fun onAdImpression(impressionData: ImpressionData?) {}
                        override fun onRewarded(reward: Reward) {
                            webView.evaluateJavascript("claimAdReward();", null)
                        }
                    })
                    ad.show(this@MainActivity)
                } else {
                    // Если ролик ещё не успел загрузиться — даём награду, чтобы не ломать UX
                    webView.evaluateJavascript("claimAdReward();", null)
                    loadNextRewardedAd()
                }
            }
        }
    }
}
