package com.example.passwordverify;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

public class MainActivity extends AppCompatActivity {

    // আপনার GitHub Pages ওয়েবসাইটের লিংক (প্রয়োজনে ?uid=...&token=... সহ বট থেকে আসবে)
    private static final String START_URL = "https://YOUR-USERNAME.github.io/password-verify/";

    // আপনার AdMob Rewarded Ad Unit ID
    private static final String REWARDED_AD_UNIT_ID = "ca-app-pub-6738467381947258/5486015873";

    private WebView webView;
    private RewardedAd rewardedAd;
    private boolean isLoadingAd = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Google Mobile Ads SDK ইনিশিয়ালাইজ করা
        MobileAds.initialize(this, initializationStatus -> loadRewardedAd());

        webView = findViewById(R.id.webView);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        // JavaScript থেকে Java মেথড কল করার জন্য Bridge যুক্ত করা
        webView.addJavascriptInterface(new WebAppInterface(), "AndroidInterface");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String url = uri.toString();

                // টেলিগ্রাম লিংক (https://t.me/... বা tg://...) হলে সরাসরি Telegram অ্যাপ বা ব্রাউজারে খুলবে
                if (url.startsWith("https://t.me/") || url.startsWith("http://t.me/") || url.startsWith("tg://")) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Telegram খোলা যাচ্ছে না", Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }
                return false;
            }
        });

        // অ্যাপ যদি কোনো Deep Link বা Intent URL নিয়ে খোলে, সেটি ব্যবহার করবে; নাহলে START_URL লোড করবে
        String targetUrl = START_URL;
        Intent intent = getIntent();
        if (intent != null && intent.getData() != null) {
            String incomingUrl = intent.getData().toString();
            if (incomingUrl.startsWith("http")) {
                targetUrl = incomingUrl;
            }
        }

        webView.loadUrl(targetUrl);
    }

    private void loadRewardedAd() {
        if (isLoadingAd || rewardedAd != null) return;
        isLoadingAd = true;

        AdRequest adRequest = new AdRequest.Builder().build();
        RewardedAd.load(
                this,
                REWARDED_AD_UNIT_ID,
                adRequest,
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(@NonNull RewardedAd ad) {
                        rewardedAd = ad;
                        isLoadingAd = false;
                    }

                    @Override
                    public void onAdFailedToLoad(@NonNull LoadAdError loadAdError) {
                        rewardedAd = null;
                        isLoadingAd = false;
                    }
                }
        );
    }

    private void showRewardedAdNow() {
        if (rewardedAd != null) {
            rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override
                public void onAdDismissedFullScreenContent() {
                    rewardedAd = null;
                    loadRewardedAd();
                }

                @Override
                public void onAdFailedToShowFullScreenContent(@NonNull com.google.android.gms.ads.AdError adError) {
                    rewardedAd = null;
                    loadRewardedAd();
                }
            });

            rewardedAd.show(this, rewardItem -> {
                // ইউজার Rewarded Ad পুরোপুরি দেখলে WebView-এর JS ফাংশন কল হবে
                runOnUiThread(() ->
                        webView.evaluateJavascript("if(window.onRewardedAdEarned){ window.onRewardedAdEarned(); }", null)
                );
            });
        } else {
            Toast.makeText(this, "Rewarded Ad লোড হচ্ছে, অনুগ্রহ করে কিছুক্ষণ পর চেষ্টা করুন...", Toast.LENGTH_SHORT).show();
            loadRewardedAd();
        }
    }

    public class WebAppInterface {
        @JavascriptInterface
        public void showRewardedAd(String adUnitIdFromJs) {
            runOnUiThread(() -> showRewardedAdNow());
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
