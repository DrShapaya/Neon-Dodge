package com.isaev.neondodge;

import android.graphics.Typeface;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/** HUD во время забега: счёт, жизни, множители, бонусы, подсказки. */
abstract class HudLayer extends UiKit {

    HudLayer(Context context) {
        super(context);
    }

    private float cachedTotal = -1f;
    private String totalText;
    private float previousElapsed, previousStars = 1f, previousNear = 1f;
    private int previousShields;
    private float previousMagnet, previousSlow, previousPhase, previousBoost;
    private String notice;
    private int noticeColor;
    private float noticeUntil;
    private int displayedCombo;
    private String comboText;

    void drawHud(Canvas c) {
        if (state == ST_PAUSE) return;
        HudLayout layout = HudLayout.forHeight(worldH - insetTop - insetBottom);
        updateShownScore();
        float size = fittedSize(shownScoreText, layout.scoreSize, tfDisplay, HudLayout.SCORE_W);
        int best = progress.bestForMode(mode);
        int ink = best > 0 && score > best ? C_GOLD : UI_INK;
        textC(c, shownScoreText, HudLayout.SCORE_X, insetTop + 53f, size,
                ink, tfDisplay, Paint.Align.CENTER);

        drawHealth(c, insetTop + 55f);
        float total = currentScoreFactor();
        if (cachedTotal != total) {
            totalText = "×" + fmtMult(total);
            cachedTotal = total;
        }
        hudLabel(c, sHudTotal, HudLayout.TOTAL_X, insetTop + 28f,
                HudLayout.TOTAL_W, 28f, UI_FOG);
        hudLabel(c, totalText, HudLayout.TOTAL_X, insetTop + 70f,
                HudLayout.TOTAL_W, 46f, C_CYAN);

        drawStatusStrip(c, layout);
        drawPauseButton(c);
    }

    private float fittedSize(String label, float size, Typeface face, float width) {
        return HudLayout.fit(size, measure(label, size, face), width);
    }

    private void hudLabel(Canvas c, String label, float x, float y, float width, float size, int ink) {
        textC(c, label, x, y, fittedSize(label, size, tfBlack, width), ink, tfBlack, Paint.Align.CENTER);
    }

    private void drawHealth(Canvas c, float hy) {
        if (zenMode) {
            hudLabel(c, sZen, UI_PAD + 94f, hy, 188f, 38f, C_LIME);
            return;
        }
        for (int i = 0; i < maxLives; i++) {
            float hx = UI_PAD + 28f + i * 69f;
            if (i < lives) {
                drawHeart(c, hx, hy, 27f, C_RED, 255);
                drawHeart(c, hx - 7f, hy - 7f, 8f, 0xFFFFD9E0, 130);
            } else {
                c.save();
                c.translate(hx, hy);
                c.scale(27f, 27f);
                strokeStyle(UI_DIM, 2.4f / 27f);
                c.drawPath(heartPath, pStroke);
                strokeReset();
                c.restore();
            }
        }
    }

    private void drawStatusStrip(Canvas c, HudLayout layout) {
        float y = insetTop + layout.stripY;
        if (shieldCharges > 0) {
            float x = HudLayout.effectX(0);
            drawBonusIcon(c, P_SHIELD, x, y, 25f, 255);
            hudLabel(c, String.valueOf(shieldCharges), x + 46f, y, 32f, 34f, C_MINT);
        }
        if (magnetTimer > 0f) drawTimedEffect(c, layout, 1, P_MAGNET, magnetTimer / magnetDuration());
        if (slowTimer > 0f) drawTimedEffect(c, layout, 2, P_SLOW, slowTimer / slowDuration());
        if (phaseTimer > 0f) drawTimedEffect(c, layout, 3, P_PHASE, phaseTimer / phaseDuration());
        if (doubleTimer > 0f) drawTimedEffect(c, layout, 4, P_DOUBLE, doubleTimer / doubleDuration());

        updateNotice();
        boolean boss = bossActive || bossDeathPhase != 0;
        if (elapsed < noticeUntil) {
            hudLabel(c, notice, HudLayout.NOTICE_X, boss ? y - 9f : y,
                    HudLayout.NOTICE_W, 30f, noticeColor);
        } else if (boss) {
            String name = bossAnnounceName.isEmpty() ? getBossName(bossKind) : bossAnnounceName;
            hudLabel(c, name, HudLayout.NOTICE_X, y - 9f, HudLayout.NOTICE_W, 30f, C_GOLD);
        }
        if (combo >= 2) {
            if (combo != displayedCombo) {
                displayedCombo = combo;
                comboText = sCombo + " " + combo;
            }
            hudLabel(c, comboText, HudLayout.COMBO_X, y, HudLayout.COMBO_W, 32f, C_GOLD);
        }
    }

    // One transient cue, timed in run seconds so pausing freezes it. Never
    // change pickup timers or call scoreFactor() from the drawing path.
    private void updateNotice() {
        if (elapsed < previousElapsed) {
            noticeUntil = 0f;
            previousStars = previousNear = 1f;
            previousShields = 0;
            previousMagnet = previousSlow = previousPhase = previousBoost = 0f;
        }
        if (doubleTimer > previousBoost) {
            showNotice(sHudBoost, C_GOLD);
        } else if (shieldCharges > previousShields) {
            showNotice(sBonusName[P_SHIELD], C_MINT);
        } else if (phaseTimer > previousPhase) {
            showNotice(sBonusName[P_PHASE], C_VIOLET);
        } else if (magnetTimer > previousMagnet) {
            showNotice(sBonusName[P_MAGNET], C_MAGENTA);
        } else if (slowTimer > previousSlow) {
            showNotice(sBonusName[P_SLOW], C_ICE);
        } else if (scoreMult > previousStars) {
            showNotice(sBonusName[P_STAR] + " +" + fmtMult(scoreMult - previousStars), C_GOLD);
        } else if (closeMult > previousNear) {
            showNotice(sHudNear + " +" + fmtMult(closeMult - previousNear), C_MAGENTA);
        }
        previousElapsed = elapsed;
        previousStars = scoreMult;
        previousNear = closeMult;
        previousShields = shieldCharges;
        previousMagnet = magnetTimer;
        previousSlow = slowTimer;
        previousPhase = phaseTimer;
        previousBoost = doubleTimer;
    }

    private void showNotice(String label, int color) {
        notice = label;
        noticeColor = color;
        noticeUntil = elapsed + 1.35f;
    }

    private void drawTimedEffect(Canvas c, HudLayout layout, int slot, int kind, float fraction) {
        float x = HudLayout.effectX(slot);
        float y = insetTop + layout.stripY;
        float r = layout.ringRadius;
        int col = bonusColor(kind);
        pFill.setColor(0xAD101634);
        c.drawCircle(x, y, r, pFill);
        strokeStyle(UI_LINE, 5f);
        c.drawCircle(x, y, r, pStroke);
        strokeStyle(col, 5f);
        tmpRect.set(x - r, y - r, x + r, y + r);
        c.drawArc(tmpRect, -90f, 360f * clamp(fraction, 0f, 1f), false, pStroke);
        strokeReset();
        if (kind != P_DOUBLE) {
            drawBonusIcon(c, kind, x, y, r * 0.58f, 255);
            return;
        }
        // The world pickup contains "×N". Use a bolt in the HUD instead:
        // this temporary factor is already included in the cyan total.
        iconPath.reset();
        iconPath.moveTo(x + 5f, y - 19f);
        iconPath.lineTo(x - 13f, y + 3f);
        iconPath.lineTo(x - 2f, y + 3f);
        iconPath.lineTo(x - 6f, y + 19f);
        iconPath.lineTo(x + 13f, y - 4f);
        iconPath.lineTo(x + 2f, y - 4f);
        iconPath.close();
        pFill.setColor(col);
        c.drawPath(iconPath, pFill);
    }

    private void drawPauseButton(Canvas c) {
        float bx = pauseBtnX();
        float by = pauseBtnY();
        boolean down = state == ST_PLAY && pressed(B_PAUSE);
        pFill.setColor(down ? UI_SURFACE_HI : 0xBF101634);
        c.drawCircle(bx, by, 50f, pFill);
        strokeStyle(0x1FFFFFFF, 2f);
        c.drawCircle(bx, by, 50f, pStroke);
        strokeReset();
        box(c, bx - 13f, by - 17f, bx - 4f, by + 17f, 4f, 0xF0DFF5FF, 0);
        box(c, bx + 4f, by - 17f, bx + 13f, by + 17f, 4f, 0xF0DFF5FF, 0);
        if (state == ST_PLAY) {
            addHit(B_PAUSE, bx - 70f, by - 70f, bx + 70f, by + 70f);
        }
    }

    void drawResumeCountdown(Canvas c) {
        if (resumeTimer <= 0f) {
            return;
        }
        int n = (int) Math.ceil(resumeTimer / (RESUME_TIME / 3f));
        float local = resumeTimer - (n - 1) * (RESUME_TIME / 3f);
        float t = clamp(local / (RESUME_TIME / 3f), 0f, 1f);
        float sz = 150f + 70f * t;
        textGlow(c, String.valueOf(Math.max(1, n)), W / 2f, worldH * 0.45f + sz * 0.35f, sz,
                Color.argb((int) (255f * Math.min(1f, t * 1.6f)), 255, 255, 255),
                0xCC5FF3FF, tfDisplay);
    }

    void drawTutorial(Canvas c) {
        if (tutorialDone || elapsed > 6.5f) {
            return;
        }
        float a = clamp(elapsed / 0.6f, 0f, 1f)
                * clamp((6.5f - elapsed) / 1.0f, 0f, 1f);
        if (a <= 0.01f) {
            return;
        }

        float x = W / 2f + (float) Math.sin(time * 1.8f) * W * 0.17f;
        float yLo = playerMinY();
        float yHi = Math.max(yLo, worldH - insetBottom - 50f);
        float y = clamp(py + Math.max(effectiveFingerOffset(), 70f), yLo, yHi)
                + (float) Math.sin(time * 2.4f) * 7f;

        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(C_CYAN);
        pStroke.setAlpha((int) (70f * a));
        pStroke.setStrokeWidth(2f);
        c.drawLine(px, py + PLAYER_R + 6f, x, y - 40f, pStroke);
        pStroke.setStyle(Paint.Style.FILL);

        drawGlow(c, x, y, 190f, C_CYAN, (int) (120f * a));
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(C_CYAN);
        pStroke.setAlpha((int) (220f * a));
        pStroke.setStrokeWidth(4f);
        c.drawCircle(x, y, 38f, pStroke);
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setAlpha((int) (120f * a));
        pStroke.setStrokeWidth(1.5f);
        c.drawCircle(x, y, 52f, pStroke);
        pStroke.setStyle(Paint.Style.FILL);

        pFill.setColor(0xFFFFFFFF);
        pFill.setAlpha((int) (215f * a));
        c.drawCircle(x, y, 11f, pFill);

        float textY = Math.max(insetTop + 340f, py - 262f);
        float tw = measure(sTutorial, 32f, tfMed) + 64f;
        box(c, W / 2f - tw / 2f, textY - 46f, W / 2f + tw / 2f, textY + 24f, 35f,
                Color.argb((int) (200f * a), 14, 22, 48), 0);
        text(c, sTutorial, W / 2f, textY, 32f,
                Color.argb((int) (240f * a), 232, 247, 255), tfMed, Paint.Align.CENTER);
    }

    void drawAnnounce(Canvas c) {
        if (announceTimer <= 0f) {
            return;
        }
        float a;
        if (announceTimer > 1.15f) {
            a = (2.8f - announceTimer) / 0.6f;
        } else {
            a = announceTimer / 1.15f;
        }
        a = clamp(a, 0f, 1f);

        if (bossActive) {
            textGlow(c, sBossWarningTitle, W / 2f, worldH * 0.28f, 34f,
                    Color.argb((int) (255f * a), 255, 79, 106),
                    Color.argb((int) (200f * a), 255, 79, 106), tfDisplay);
            textGlow(c, bossAnnounceName, W / 2f, worldH * 0.34f, 62f,
                    Color.argb((int) (255f * a), 255, 255, 255),
                    Color.argb((int) (210f * a), 255, 215, 94), tfDisplayBold);
        } else {
            textGlow(c, sSpeedUp, W / 2f, worldH * 0.32f, 56f,
                    Color.argb((int) (255f * a), 255, 255, 255),
                    Color.argb((int) (170f * a), 255, 79, 216), tfDisplay);
        }
    }
}
