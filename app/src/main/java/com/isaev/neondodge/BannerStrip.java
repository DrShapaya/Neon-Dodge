package com.isaev.neondodge;

import android.app.Activity;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.FrameLayout;

import com.yandex.mobile.ads.banner.BannerAdEventListener;
import com.yandex.mobile.ads.banner.BannerAdSize;
import com.yandex.mobile.ads.banner.BannerAdView;
import com.yandex.mobile.ads.common.AdRequest;
import com.yandex.mobile.ads.common.AdRequestError;
import com.yandex.mobile.ads.common.ImpressionData;

/** A measured inline ad. Loading and refreshing never resize a live run. */
@android.annotation.SuppressLint("ViewConstructor") // Created only by MainActivity, never inflated from XML.
final class BannerStrip extends FrameLayout {
    private static final int HEIGHT_DP = 56;
    private static final long REFRESH_MS = 45_000L;
    private static final int MAX_FAILURES = 3;

    final int zoneHeight;
    private final GameView game;
    private final String unitId;
    private final Runnable request = this::requestBanner;
    private BannerAdView current, pending;
    private boolean ready, resumed, fullscreen, destroyed;
    private final BannerLayout layout = new BannerLayout();
    private long nextRequestAt;
    private int safeTop, failures;

    BannerStrip(Activity activity, GameView game, String unitId) {
        super(activity);
        this.game = game;
        this.unitId = unitId;
        zoneHeight = Math.round(HEIGHT_DP * getResources().getDisplayMetrics().density);
        setBackgroundColor(0xFF121417);
        setVisibility(INVISIBLE);
        addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            if (r - l == oldR - oldL || destroyed) return;
            discard(pending);
            discard(current);
            pending = current = null;
            failures = 0;
            nextRequestAt = 0;
            sync();
        });
    }

    void initialize() {
        ready = true;
        sync();
    }

    void setSafeTop(int top) {
        safeTop = top;
        sync();
    }

    void setRunning(boolean active) {
        layout.setRunning(active, current != null);
        sync();
    }

    void setResumed(boolean active) {
        resumed = active;
        sync();
    }

    void setFullscreen(boolean active) {
        fullscreen = active;
        sync();
    }

    private void sync() {
        removeCallbacks(request);
        if (destroyed) return;
        layout.setLoaded(current != null);
        boolean visible = layout.visible(fullscreen);
        setVisibility(visible ? VISIBLE : INVISIBLE);
        LayoutParams params = (LayoutParams) game.getLayoutParams();
        int top = layout.topMargin(safeTop, zoneHeight);
        if (params.topMargin != top) {
            params.topMargin = top;
            game.setLayoutParams(params);
        }
        if (!ready || !resumed || fullscreen || getWidth() <= 0
                || pending != null || failures >= MAX_FAILURES) return;
        if (current == null || visible) {
            postDelayed(request, Math.max(0L, nextRequestAt - SystemClock.uptimeMillis()));
        }
    }

    private void requestBanner() {
        if (destroyed || pending != null || !resumed || fullscreen) return;
        float density = getResources().getDisplayMetrics().density;
        int widthDp = (int) (getWidth() / density);
        if (widthDp < 1) return;
        BannerAdView next = new BannerAdView(getContext());
        pending = next;
        next.setAdSize(BannerAdSize.inline(getContext(), widthDp, HEIGHT_DP));
        next.setVisibility(INVISIBLE);
        addView(next, new LayoutParams(Math.round(widthDp * density), LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        next.setBannerAdEventListener(new BannerAdEventListener() {
            @Override public void onAdLoaded() { next.post(() -> publish(next, 0)); }
            @Override public void onAdFailedToLoad(AdRequestError error) { failed(next); }
            @Override public void onAdClicked() {}
            @Override public void onImpression(ImpressionData data) {}
        });
        next.loadAd(new AdRequest.Builder(unitId).build());
    }

    private void publish(BannerAdView next, int attempt) {
        if (destroyed || pending != next) return;
        if (next.isLayoutRequested() || next.getWidth() <= 0 || next.getHeight() <= 0) {
            if (attempt < 20) next.postDelayed(() -> publish(next, attempt + 1), 50);
            else failed(next);
            return;
        }
        discard(current);
        current = next;
        pending = null;
        failures = 0;
        nextRequestAt = SystemClock.uptimeMillis() + REFRESH_MS;
        current.setVisibility(VISIBLE);
        sync();
    }

    private void failed(BannerAdView next) {
        if (destroyed || pending != next) return;
        pending = null;
        discard(next);
        failures++;
        nextRequestAt = SystemClock.uptimeMillis() + REFRESH_MS;
        sync();
    }

    private void discard(BannerAdView ad) {
        if (ad == null) return;
        ad.setBannerAdEventListener(null);
        removeView(ad);
        ad.destroy();
    }

    void destroy() {
        destroyed = true;
        removeCallbacks(request);
        discard(pending);
        discard(current);
        pending = current = null;
    }
}
