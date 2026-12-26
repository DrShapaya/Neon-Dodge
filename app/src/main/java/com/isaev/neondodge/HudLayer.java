package com.isaev.neondodge;

import android.graphics.Shader;
import android.graphics.LinearGradient;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/** HUD во время забега: счёт, жизни, множители, бонусы, подсказки. */
abstract class HudLayer extends UiKit {

    HudLayer(Context context) {
        super(context);
    }

    private LinearGradient scoreGradient;
    private boolean scoreGradientGold;

    void drawHud(Canvas c) {
        float top = insetTop;
        float hy = top + 66f;

        // Счёт — Unbounded; под ним полоса «до рекорда», золотая после рекорда.
        updateShownScore();
        float scoreSize = Math.min(96f, 96f * 500f / Math.max(1f, textWidth(shownScoreText, 96f, tfDisplay)));
        textGlow(c, shownScoreText, W / 2f, top + 112f - (96f - scoreSize) * 0.36f, scoreSize,
                0xFFF2FEFF, 0x805FF3FF, tfDisplay, 0.15f);
        int best = progress.bestForMode(mode);
        float barW = 330f;
        float barY = top + 146f;
        box(c, W / 2f - barW / 2f, barY - 5f, W / 2f + barW / 2f, barY + 5f, 5f, 0x1AFFFFFF, 0);
        float ratio = best > 0 ? clamp(score / best, 0f, 1f) : 0f;
        boolean beaten = best > 0 && score > best;
        if (ratio > 0.01f) {
            float br = W / 2f - barW / 2f + barW * ratio;
            if (scoreGradient == null || scoreGradientGold != beaten) {
                scoreGradientGold = beaten;
                scoreGradient = new LinearGradient(W / 2f - barW / 2f, 0f, W / 2f + barW / 2f, 0f,
                        beaten ? C_GOLD : C_CYAN, beaten ? 0xFFFFE9A6 : C_GOLD, Shader.TileMode.CLAMP);
            }
            pShade.setShader(scoreGradient);
            tmpRect.set(W / 2f - barW / 2f, barY - 5f, Math.max(br, W / 2f - barW / 2f + 10f),
                    barY + 5f);
            c.drawRoundRect(tmpRect, 5f, 5f, pShade);
            pShade.setShader(null);
        }
        if (best != hudBestValue) {
            hudBestValue = best;
            hudBestText = sBest + " " + fmt(best);
        }
        text(c, hudBestText, W / 2f, top + 190f, 27f,
                0xFF93A9C2, tfBold, Paint.Align.CENTER);

        // Множители: звёзды, близкие пролёты и постоянный множитель уровня.
        int tenths = Math.round(scoreMult * 10f);
        if (tenths != hudMultTenths) {
            hudMultTenths = tenths;
            hudMultText = "x" + fmtMult(scoreMult);
        }
        int closeTenths = Math.round(closeMult * 10f);
        if (closeTenths != hudCloseTenths) {
            hudCloseTenths = closeTenths;
            hudCloseText = "x" + fmtMult(closeMult);
        }
        String levelText = "x" + fmtMult(levelMult);
        float my = top + 262f;
        float mw = chipWidth(hudMultText);
        float cw = chipWidth(hudCloseText);
        float lw = chipWidth(levelText);
        float hw = hardcoreMode ? chipWidth("x2") : 0f;
        float gap = 18f;
        float total = mw + gap + cw + gap + lw + (hardcoreMode ? gap + hw : 0f);
        float ml = W / 2f - total / 2f;
        hudChip(c, ml, my, mw, hudMultText, tenths > 10 ? C_GOLD : 0, 0);
        hudChip(c, ml + mw + gap, my, cw, hudCloseText, closeTenths > 10 ? C_MAGENTA : 0, 1);
        hudChip(c, ml + mw + gap + cw + gap, my, lw, levelText,
                levelMult > 1.01f ? C_CYAN : 0, 2);
        if (hardcoreMode) {
            hudChip(c, ml + mw + gap + cw + gap + lw + gap, my, hw, "x2", C_RED, 3);
        }

        float under = my + 74f;
        // Во время боя с титаном слот чипа занимает HP-бар: опускаем комбо и бонусы ниже.
        if (bossSys.hudBarVisible()) {
            under += 100f;
        }
        if (bossMult > 1.01f && !bossSys.hudBarVisible() && bossSys.deathSubPhase == 0) {
            String bt = sBossMultiplier + " x" + fmtMult(bossMult);
            float bw = measure(bt, 27f, tfBlack) + 48f;
            box(c, W / 2f - bw / 2f, under - 26f, W / 2f + bw / 2f, under + 26f,
                    26f, 0x33FFD75E, 0xAAFFD75E);
            textC(c, bt, W / 2f, under, 27f, C_GOLD, tfBlack, Paint.Align.CENTER);
            under += 70f;
        }

        if (combo >= 2) {
            float pop = 1f + 0.30f * comboPop;
            float a = Math.min(1f, comboTimer / 0.6f);
            c.save();
            c.scale(pop, pop, W / 2f, under + 20f);
            textGlow(c, sCombo + " x" + combo, W / 2f, under + 36f, 48f,
                    Color.argb((int) (245f * a), 255, 233, 166),
                    Color.argb((int) (200f * a), 255, 215, 94), tfDisplay, 0.25f);
            c.restore();
        }

        if (zenMode) {
            float zw = measure(sZen, 30f, tfDisplayBold) + 52f;
            box(c, UI_PAD, hy - 30f, UI_PAD + zw, hy + 30f, 30f, 0x22B6FF5C, 0x88B6FF5C);
            textC(c, sZen, UI_PAD + zw / 2f, hy, 30f, C_LIME, tfDisplayBold, Paint.Align.CENTER);
        } else {
            // Жизни: живое сердце светится, потерянное — пустой контур.
            for (int i = 0; i < maxLives; i++) {
                float hx = UI_PAD + 30f + i * 72f;
                if (i < lives) {
                    drawGlow(c, hx, hy, 90f, C_RED, 110);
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
        // Активные бонусы — компактными пилюлями по левому краю (не пересекаются с центром и боссом).
        float ey = my + 82f;
        if (shieldCharges > 0) {
            ey = drawCompactEffect(c, P_SHIELD, UI_PAD, ey,
                    clamp((float) shieldCharges / Math.max(1, progress.maxShieldCharges()), 0f, 1f), 0f);
        }
        if (magnetTimer > 0f) {
            ey = drawCompactEffect(c, P_MAGNET, UI_PAD, ey, magnetTimer / magnetDuration(), magnetTimer);
        }
        if (slowTimer > 0f) {
            ey = drawCompactEffect(c, P_SLOW, UI_PAD, ey, slowTimer / slowDuration(), slowTimer);
        }
        if (phaseTimer > 0f) {
            ey = drawCompactEffect(c, P_PHASE, UI_PAD, ey, phaseTimer / phaseDuration(), phaseTimer);
        }
        if (doubleTimer > 0f) {
            drawCompactEffect(c, P_DOUBLE, UI_PAD, ey, doubleTimer / doubleDuration(), doubleTimer);
        }

        if (runEventKind != RE_NONE && !bossSys.active()) {
            drawEventPill(c, pauseBtnX() + 50f, my + 52f);
        }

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

    float chipWidth(String value) {
        return 76f + 14f + measure(value, 32f, tfBlack) + 26f;
    }

    /**
     * Чип множителя: иконка в кольце и значение. Выше x1 кольцо и число
     * загораются цветом множителя. icon: 0 — звезда, 1 — пролёт, 2 — уровень.
     */
    void hudChip(Canvas c, float l, float cy, float w, String value, int lit, int icon) {
        boolean on = lit != 0;
        box(c, l, cy - 38f, l + w, cy + 38f, 38f,
                on ? withAlpha(lit, 0x24) : 0x99101634, on ? withAlpha(lit, 0x8C) : 0x1AFFFFFF);
        float ix = l + 38f;
        strokeStyle(on ? lit : 0x26FFFFFF, 5f);
        c.drawCircle(ix, cy, 27f, pStroke);
        strokeReset();
        pFill.setColor(0xFF1A1730);
        c.drawCircle(ix, cy, 22f, pFill);
        int ic = on ? lit : 0xAA9FB8CC;
        if (icon == 0) {
            iconSpark(c, ix, cy, 13f, ic);
        } else if (icon == 1) {
            iconNearMiss(c, ix, cy, 13f, ic);
        } else if (icon == 2) {
            iconUpgrade(c, ix, cy, 11f, ic);
        } else {
            iconSkull(c, ix, cy, 13f, ic);
        }
        textC(c, value, ix + 27f + 14f, cy, 32f, on ? mix(lit, 0xFFFFFFFF, 0.3f) : 0xFFA9C4D6,
                tfBlack, Paint.Align.LEFT);
    }

    /** Компактная вертикальная пилюля активного бонуса; возвращает следующую Y-позицию. */
    float drawCompactEffect(Canvas c, int kind, float l, float cy, float frac, float secs) {
        int col = bonusColor(kind);
        String label;
        if (kind == P_DOUBLE) {
            label = "x" + fmtMult(progress.temporaryMultiplier()) + " "
                    + String.format(sSecondsShort, Math.max(1, (int) Math.ceil(secs)));
        } else if (kind == P_SHIELD) {
            label = shieldCharges > 1 ? ("x" + shieldCharges) : sBonusName[kind];
        } else {
            label = String.format(sSecondsShort, Math.max(1, (int) Math.ceil(secs)));
        }
        float w = 54f + measure(label, 23f, tfBold) + 22f;
        box(c, l, cy - 28f, l + w, cy + 28f, 28f, 0xCC101634, withAlpha(col, 0x80));
        if (kind == P_DOUBLE) {
            strokeStyle(C_GOLD, 2.5f);
            tmpRect.set(l + 3f, cy - 31f, l + w - 3f, cy + 31f);
            c.drawRoundRect(tmpRect, 31f, 31f, pStroke);
            strokeReset();
        }
        float ix = l + 28f;
        strokeStyle(0x24FFFFFF, 4f);
        c.drawCircle(ix, cy, 20f, pStroke);
        strokeStyle(col, 4f);
        tmpRect.set(ix - 20f, cy - 20f, ix + 20f, cy + 20f);
        c.drawArc(tmpRect, -90f, 360f * clamp(frac, 0f, 1f), false, pStroke);
        strokeReset();
        drawBonusIcon(c, kind, ix, cy, 10.5f, 240);
        textC(c, label, ix + 28f, cy, 23f, mix(col, 0xFFFFFFFF, 0.55f), tfBold, Paint.Align.LEFT);
        return cy + 66f;
    }

    /** Компактный бейдж активного события арены справа под паузой. */
    void drawEventPill(Canvas c, float rightX, float topY) {
        int idx = clamp(runEventKind - 1, 0, sEventBadge.length - 1);
        int col = eventColor(runEventKind);
        int secs = Math.max(1, (int) Math.ceil(runEventLeft));
        String label = sEventBadge[idx] + " · " + String.format(sSecondsShort, secs);
        float w = 36f + measure(label, 21f, tfBold) + 20f;
        float left = rightX - w;
        box(c, left, topY, rightX, topY + 54f, 20f, 0xCC101634, withAlpha(col, 0x99));

        float pulse = 0.65f + 0.35f * (float) Math.sin(time * 8f);
        float dx = left + 20f;
        float dy = topY + 23f;
        drawGlow(c, dx, dy, 24f, col, (int) (130f * pulse));
        pFill.setColor(col);
        c.drawCircle(dx, dy, 6.5f, pFill);
        textC(c, label, dx + 14f, dy, 21f, mix(col, 0xFFFFFFFF, 0.55f), tfBold, Paint.Align.LEFT);

        float ratio = clamp(runEventLeft / EVENT_DURATION, 0f, 1f);
        float barL = left + 16f;
        float barR = rightX - 16f;
        float barY = topY + 41f;
        box(c, barL, barY, barR, barY + 5f, 2.5f, 0x26FFFFFF, 0);
        if (ratio > 0.01f) {
            box(c, barL, barY, Math.max(barL + 5f, barL + (barR - barL) * ratio), barY + 5f,
                    2.5f, col, 0);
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

        if (bossSys.active()) {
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

    @Override
    void drawBossApproachBanner(Canvas c) {
        if (!bossApproachingWarning) {
            return;
        }
        int bossKind = (runBossSeed + bossSys.stage) % 4;
        int bossCol = BOSS_COLORS[bossKind % BOSS_COLORS.length];
        String bossName = getBossName(bossKind);
        String tactic = sBossBriefingTactic[bossKind % sBossBriefingTactic.length];

        float cardW = W - UI_PAD * 2f;
        float textW = cardW - 140f;
        int lines = countWrapped(tactic, 21f, textW, tfMed);
        float cardH = 120f + lines * 28f;
        float cardX = UI_PAD;
        float cardY = insetTop + 318f;

        float pulse = 0.72f + 0.28f * (float) Math.sin(time * 10f);
        box(c, cardX, cardY, cardX + cardW, cardY + cardH, 22f,
                0xDD090F22, withAlpha(bossCol, (int) (185f * pulse)));
        drawGlow(c, cardX + 58f, cardY + cardH * 0.46f, 88f, bossCol, 120);
        drawBossPreview(c, cardX + 58f, cardY + cardH * 0.46f, 26f, bossKind);

        float tx = cardX + 112f;
        text(c, sBossEmpWarning, tx, cardY + 38f, 20f, C_GOLD, tfDisplayBold, Paint.Align.LEFT);
        text(c, bossName, tx, cardY + 76f, 31f, 0xFFFFFFFF, tfDisplayBold, Paint.Align.LEFT);
        drawWrapped(c, tactic, tx, cardY + 106f, 21f, textW, UI_FOG, tfMed, Paint.Align.LEFT, 27f);

        float ratio = clamp(bossWarnTimer / 1.6f, 0f, 1f);
        float barL = cardX + 22f;
        float barR = cardX + cardW - 22f;
        float barY = cardY + cardH - 16f;
        box(c, barL, barY, barR, barY + 5f, 2.5f, 0x26FFFFFF, 0);
        if (ratio > 0.01f) {
            box(c, barL, barY, Math.max(barL + 5f, barL + (barR - barL) * ratio), barY + 5f,
                    2.5f, bossCol, 0);
        }
    }

    /** Мини-превью панели HP титана для шагов обучения, когда бой с боссом не идёт. */
    void drawDemoBossPanel(Canvas c, boolean highlightOverload) {
        float barY = insetTop + 334f;
        float barW = BOSS_PANEL_WIDTH;
        float barH = 18f;
        float left = W / 2f - barW / 2f;
        int col = BOSS_COLORS[0];

        box(c, left - 16f, barY - 32f, left + barW + 16f, barY + barH + 50f,
                8f, 0xEE090D16, withAlpha(col, 120));
        float headerY = barY - 15f;
        textC(c, getBossName(0), W / 2f, headerY, 22f, C_GOLD, tfDisplayBold, Paint.Align.CENTER);
        textC(c, "2/3", left + barW - 26f, headerY, 15f, UI_FOG, tfBold, Paint.Align.CENTER);

        float segGap = 6f;
        float segW = (barW - segGap * 4f) / 5f;
        for (int i = 0; i < 5; i++) {
            float sx = left + i * (segW + segGap);
            int fill = i < 3 ? withAlpha(col, 225) : (i == 3 ? 0xD0FFD060 : 0x33000000);
            int line = i < 3 ? 0xFFFFFFFF : (i == 3 ? 0xFFFFE9A6 : 0x55FF4F6A);
            box(c, sx, barY, sx + segW, barY + barH, 4f, fill, line);
        }

        float ovY = barY + barH + 8f;
        float ovH = 12f;
        box(c, left, ovY, left + barW, ovY + ovH, 4f, 0x55000000,
                highlightOverload ? C_GOLD : 0x66FFFFFF);
        box(c, left + 2f, ovY + 2f, left + 2f + (barW - 4f) * 0.78f, ovY + ovH - 2f,
                3f, highlightOverload ? C_GOLD : C_CYAN, 0);
        textC(c, sBossOverload + " 78%", W / 2f, ovY + ovH + 15f, 20f,
                highlightOverload ? C_GOLD : C_CYAN, tfBlack, Paint.Align.CENTER);
    }

    @Override
    void drawHudGuide(Canvas c) {
        // Затемнение всего экрана
        pFill.setColor(0xFA050916);
        c.drawRect(-50f, -50f, W + 50f, worldH + 50f, pFill);

        float cardW = W - UI_PAD * 2f;
        float cardH = 508f;
        float cardX = UI_PAD;
        float cardY = worldH * 0.42f;
        float demoCenter = cardY - 240f;
        c.save();
        if (hudGuideStep == 0) {
            c.translate(0f, demoCenter - insetTop - 160f);
        } else if (hudGuideStep == 1 || hudGuideStep == 2) {
            c.scale(1.45f, 1.45f, W / 2f, demoCenter);
            c.translate(0f, demoCenter - insetTop - 350f);
        }

        switch (hudGuideStep) {
            case 0:
                if (state != ST_PLAY && state != ST_PAUSE) {
                    float hy = insetTop + 66f;
                    for (int i = 0; i < 3; i++) {
                        drawHeart(c, UI_PAD + 30f + i * 72f, hy, 24f, C_RED, i < 2 ? 245 : 70);
                    }
                    textGlow(c, "12 450", W / 2f, insetTop + 112f, 84f, 0xFFF2FEFF, 0x805FF3FF,
                            tfDisplay, 0.15f);
                    float my = insetTop + 252f;
                    float cw = chipWidth("x1.5");
                    float ml = W / 2f - (cw * 3f + 36f) / 2f;
                    hudChip(c, ml, my, cw, "x1.5", C_GOLD, 0);
                    hudChip(c, ml + cw + 18f, my, cw, "x1.2", C_MAGENTA, 1);
                    hudChip(c, ml + (cw + 18f) * 2f, my, cw, "x1.1", C_CYAN, 2);
                }
                strokeStyle(C_CYAN, 3.5f);
                c.drawRect(UI_PAD - 10f, insetTop + 20f, W - UI_PAD + 10f, insetTop + 302f, pStroke);
                drawGlow(c, W / 2f, insetTop + 160f, W * 0.7f, C_CYAN, 80);
                strokeReset();
                break;
            case 1:
                if (!bossSys.hudBarVisible()) {
                    drawDemoBossPanel(c, false);
                }
                strokeStyle(C_MAGENTA, 3.5f);
                c.drawRect(W / 2f - (BOSS_PANEL_WIDTH / 2f + 21f), insetTop + 298f, W / 2f + (BOSS_PANEL_WIDTH / 2f + 21f), insetTop + 358f, pStroke);
                drawGlow(c, W / 2f, insetTop + 328f, W * 0.65f, C_MAGENTA, 85);
                strokeReset();
                break;
            case 2:
                if (!bossSys.hudBarVisible()) {
                    drawDemoBossPanel(c, true);
                }
                strokeStyle(C_GOLD, 3.5f);
                c.drawRect(W / 2f - (BOSS_PANEL_WIDTH / 2f + 21f), insetTop + 356f, W / 2f + (BOSS_PANEL_WIDTH / 2f + 21f), insetTop + 406f, pStroke);
                drawGlow(c, W / 2f, insetTop + 380f, W * 0.6f, C_GOLD, 110);
                strokeReset();
                break;
            case 3:
                float demoY = demoCenter;
                float bx1 = W * 0.28f;
                drawGlow(c, bx1, demoY, 110f, C_MINT, 150);
                float bH = 34f;
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(C_MINT);
                pStroke.setStrokeWidth(8f);
                pStroke.setAlpha(80);
                c.drawLine(bx1, demoY - bH, bx1, demoY + bH, pStroke);
                strokeReset();
                pFill.setColor(0x60FFFFFF);
                c.drawCircle(bx1, demoY, 26f, pFill);
                drawHeart(c, bx1, demoY, 19f, 0xFFFF3366, 255);
                textC(c, sHudGuideDemoBonus, bx1, demoY + 54f, 22f, C_MINT, tfBold, Paint.Align.CENTER);

                float bx2 = W * 0.72f;
                drawGlow(c, bx2, demoY, 110f, C_RED, 150);
                pFill.setColor(C_RED);
                c.drawCircle(bx2, demoY, 26f, pFill);
                strokeStyle(0xFFFFFFFF, 2.5f);
                for (int sp = 0; sp < 6; sp++) {
                    float sAng = (float) Math.toRadians(sp * 60f + time * 60f);
                    c.drawLine(bx2 + (float) Math.cos(sAng) * 22f, demoY + (float) Math.sin(sAng) * 22f,
                            bx2 + (float) Math.cos(sAng) * 36f, demoY + (float) Math.sin(sAng) * 36f, pStroke);
                }
                strokeReset();
                textC(c, sHudGuideDemoEnemy, bx2, demoY + 54f, 22f, C_RED, tfBold, Paint.Align.CENTER);
                break;
            case 4:
                float touchDemoY = demoCenter - effectiveFingerOffset() * 0.5f;
                drawGlow(c, W / 2f, touchDemoY, 130f, C_CYAN, 120);
                drawPlayer(c, W / 2f, touchDemoY);
                strokeStyle(0x995FF3FF, 2.5f);
                c.drawCircle(W / 2f, touchDemoY + effectiveFingerOffset(), 32f, pStroke);
                strokeReset();
                break;
        }

        c.restore();
        float closeX = W - UI_PAD - 54f;
        float closeY = insetTop + 84f;
        roundButton(c, B_GUIDE_CLOSE, closeX, closeY, 54f);
        strokeStyle(UI_INK, 5f);
        c.drawLine(closeX - 15f, closeY - 15f, closeX + 15f, closeY + 15f, pStroke);
        c.drawLine(closeX - 15f, closeY + 15f, closeX + 15f, closeY - 15f, pStroke);
        strokeReset();
        box(c, cardX, cardY, cardX + cardW, cardY + cardH, 40f, 0xFF0D1630, UI_LINE);

        float ty = cardY + 64f;
        textC(c, sHudGuideStepTitle[hudGuideStep], W / 2f, ty, fitText(sHudGuideStepTitle[hudGuideStep], 36f, cardW - 72f, tfDisplayBold), C_CYAN, tfDisplayBold, Paint.Align.CENTER);

        ty += 78f;
        drawWrapped(c, sHudGuideStepDesc[hudGuideStep], W / 2f, ty, 32f, cardW - 96f,
                UI_INK, tfMed, Paint.Align.CENTER, 44f);

        float dotY = cardY + cardH - 88f;
        float dotR = 8f;
        float dotGap = 28f;
        float dotStartX = W / 2f - (HUD_GUIDE_STEPS - 1) * dotGap / 2f;
        for (int d = 0; d < HUD_GUIDE_STEPS; d++) {
            float dx = dotStartX + d * dotGap;
            boolean activeDot = (d == hudGuideStep);
            pFill.setColor(activeDot ? C_CYAN : 0x44FFFFFF);
            c.drawCircle(dx, dotY, activeDot ? dotR * 1.3f : dotR, pFill);
        }

        float btnY = dotY;
        float btnW = 266f;
        float btnH = 108f;

        if (hudGuideStep > 0) {
            float b1X = cardX + 40f + btnW / 2f;
            boolean down1 = pressed(B_GUIDE_PREV);
            box(c, b1X - btnW / 2f, btnY - btnH / 2f, b1X + btnW / 2f, btnY + btnH / 2f, 22f,
                    down1 ? 0x22FFFFFF : 0x12FFFFFF, UI_LINE);
            textC(c, sBtnPrev, b1X, btnY, 32f, UI_INK, tfBold, Paint.Align.CENTER);
            addHit(B_GUIDE_PREV, b1X - btnW / 2f, btnY - btnH / 2f, b1X + btnW / 2f, btnY + btnH / 2f);
        }

        float b2X = cardX + cardW - 40f - btnW / 2f;
        boolean isLast = (hudGuideStep == HUD_GUIDE_STEPS - 1);
        int nextBtnId = isLast ? B_GUIDE_CLOSE : B_GUIDE_NEXT;
        String nextLabel = isLast ? sBtnFinish : sBtnNext;
        boolean down2 = pressed(nextBtnId);
        box(c, b2X - btnW / 2f, btnY - btnH / 2f, b2X + btnW / 2f, btnY + btnH / 2f, 22f,
                down2 ? 0xFF36C6DA : C_CYAN, 0);
        textC(c, nextLabel, b2X, btnY, 32f, UI_ON_ACCENT, tfBold, Paint.Align.CENTER);
        addHit(nextBtnId, b2X - btnW / 2f, btnY - btnH / 2f, b2X + btnW / 2f, btnY + btnH / 2f);
    }
}
