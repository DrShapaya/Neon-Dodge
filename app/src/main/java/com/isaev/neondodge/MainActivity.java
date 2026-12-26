package com.isaev.neondodge;

import android.annotation.SuppressLint;
import androidx.annotation.RequiresApi;
import android.app.Activity;
import android.content.Context;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.window.OnBackInvokedDispatcher;
import android.content.res.Configuration;
import android.os.LocaleList;
import android.graphics.Color;
import android.widget.FrameLayout;
import com.yandex.mobile.ads.common.AdRequest;
import com.yandex.mobile.ads.common.YandexAds;
import com.yandex.mobile.ads.rewarded.Reward;
import com.yandex.mobile.ads.rewarded.RewardedAd;
import com.yandex.mobile.ads.rewarded.RewardedAdEventListener;
import com.yandex.mobile.ads.rewarded.RewardedAdLoadListener;
import com.yandex.mobile.ads.rewarded.RewardedAdLoader;
import com.yandex.mobile.ads.common.AdError;
import com.yandex.mobile.ads.common.AdRequestError;
import com.yandex.mobile.ads.common.ImpressionData;
import java.util.Locale;

public class MainActivity extends Activity {

    private GameView game;
    private BannerStrip banner;
    private RewardedAdLoader rewardedLoader;
    private RewardedAd rewardedAd;
    private boolean rewardedShowing;
    private static final String BANNER_AD_UNIT_ID = "R-M-20265890-3";
    private static final String REWARDED_AD_UNIT_ID = "R-M-20265890-2";

    @Override
    protected void attachBaseContext(Context newBase) {
        String tag = newBase.getSharedPreferences("neon_dodge", MODE_PRIVATE)
                .getString("language", "ru");
        super.attachBaseContext(withLocale(newBase, tag));
    }

    private static Context withLocale(Context context, String tag) {
        Locale locale = Locale.forLanguageTag(tag == null || tag.isEmpty() ? "ru" : tag);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocales(new LocaleList(locale));
        return context.createConfigurationContext(config);
    }

    void setLanguage(String tag) {
        getSharedPreferences("neon_dodge", MODE_PRIVATE).edit()
                .putString("language", tag).apply();
        recreate();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        game = new GameView(this);
        if (savedInstanceState != null && savedInstanceState.getBoolean("settings_open")) {
            game.go(GameCore.ST_SETTINGS);
            game.scrollY = savedInstanceState.getFloat("settings_scroll");
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(5, 7, 15));
        root.addView(game);
        banner = new BannerStrip(this, game, BANNER_AD_UNIT_ID);
        root.addView(banner, FrameLayout.LayoutParams.MATCH_PARENT, banner.zoneHeight);
        game.onRunChanged = banner::setRunning;
        setContentView(root);
        applyImmersiveMode();
        registerBackHandler();

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int left, top, right, bottom;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets i = insets.getInsets(WindowInsets.Type.displayCutout());
                left = i.left;
                right = i.right;
                top = i.top;
                bottom = i.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(left, 0, right, bottom);
            banner.setSafeTop(top);
            return insets;
        });
        root.requestApplyInsets();

        YandexAds.initialize(this, () -> runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            banner.initialize();
            loadRewarded();
        }));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (game.state == GameCore.ST_SETTINGS) {
            outState.putBoolean("settings_open", true);
            outState.putFloat("settings_scroll", game.scrollY);
        }
    }

    private void loadRewarded() {
        rewardedLoader = new RewardedAdLoader(this);
        rewardedLoader.loadAd(new AdRequest.Builder(REWARDED_AD_UNIT_ID).build(),
                new RewardedAdLoadListener() {
                    @Override
                    public void onAdLoaded(RewardedAd ad) {
                        rewardedAd = ad;
                    }

                    @Override
                    public void onAdFailedToLoad(AdRequestError error) {
                        rewardedAd = null;
                    }
                });
    }

    /** Called by the game only when the player taps the revive CTA. */
    void showRewardedRevive() {
        if (rewardedShowing) {
            return;
        }
        if (rewardedAd == null) {
            game.showAdLoadingMessage();
            return;
        }
        final RewardedAd ad = rewardedAd;
        rewardedShowing = true;
        banner.setFullscreen(true);
        ad.setAdEventListener(new RewardedAdEventListener() {
            @Override
            public void onAdShown() {
            }

            @Override
            public void onAdFailedToShow(AdError error) {
                rewardedShowing = false;
                banner.setFullscreen(false);
                rewardedAd = null;
                loadRewarded();
                game.showAdLoadingMessage();
            }

            @Override
            public void onAdDismissed() {
                rewardedShowing = false;
                banner.setFullscreen(false);
                if (rewardedAd == ad) {
                    rewardedAd = null;
                }
                ad.setAdEventListener(null);
                loadRewarded();
            }

            @Override
            public void onAdClicked() {
            }

            @Override
            public void onAdImpression(ImpressionData impressionData) {
            }

            @Override
            public void onRewarded(Reward reward) {
                game.reviveAfterReward();
            }
        });
        ad.show(this);
    }

    private void applyImmersiveMode() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams params = window.getAttributes();
            if (params.layoutInDisplayCutoutMode != WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS) {
                params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
                window.setAttributes(params);
            }
            window.setDecorFitsSystemWindows(false);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyImmersiveMode();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        banner.setResumed(true);
        if (game != null) {
            game.onHostResume();
        }
    }

    @Override
    protected void onPause() {
        banner.setResumed(false);
        if (game != null) {
            game.onHostPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (banner != null) {
            banner.destroy();
            game.onRunChanged = null;
        }
        if (rewardedAd != null) {
            rewardedAd.setAdEventListener(null);
            rewardedAd = null;
        }
        rewardedLoader = null;
        super.onDestroy();
    }

    private void registerBackHandler() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            BackHandler33.register(this, this::handleBack);
        }
    }

    private void handleBack() {
        if (game == null || !game.handleBack()) {
            finish();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    @SuppressLint("GestureBackNavigation")
    public void onBackPressed() {
        // На Android 13+ событие приходит через OnBackInvokedCallback.
        // На старых версиях этот метод остаётся единственным обработчиком.
        handleBack();
    }

    /** Изолирует API 33+, чтобы класс не загружался на Android 8–12. */
    private static final class BackHandler33 {
        private BackHandler33() {
        }

        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        static void register(Activity activity, Runnable handler) {
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    () -> handler.run());
        }
    }
}
