package com.isaev.neondodge;

import android.graphics.Shader;
import android.graphics.RadialGradient;
import android.graphics.LinearGradient;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/** Пауза, настройки и итог забега. */
abstract class OverlayScreens extends InfoScreens {

    OverlayScreens(Context context) {
        super(context);
    }

    void drawPause(Canvas c) {
        pFill.setColor(0xD0050812);
        c.drawRect(-100f, -100f, W + 100f, worldH + 100f, pFill);

        float l = UI_PAD;
        float r = W - UI_PAD;
        float pw = r - l;
        float inner = pw - 96f;
        float panelH = 744f;
        float pt = Math.max(insetTop + 40f, (worldH - panelH) / 2f);
        box(c, l, pt, r, pt + panelH, 44f, 0xF00E1630, UI_LINE);
        tube(c, W / 2f - 90f, pt, W / 2f + 90f, pt, C_CYAN, 4f);

        float cx = W / 2f;
        float y = pt + 116f;
        text(c, sPause, cx, y, 58f, UI_INK, tfDisplay, Paint.Align.CENTER);
        y += 50f;
        updateShownScore();
        text(c, sScore + " " + shownScoreText + "   ·   " + formatTime((int) elapsed),
                cx, y, 26f, UI_FOG, tfMed, Paint.Align.CENTER);
        y += 98f;

        primaryButton(c, B_CONTINUE, cx, y, inner, 132f, sTapContinue, C_CYAN, 0.5f);
        y += 66f + 92f;

        // Звук — три круглых переключателя: горящее кольцо — включено,
        // перечёркнутая иконка — выключено.
        int[] ids = {B_MUSIC, B_SOUND, B_VIBRATION};
        String[] labels = {sMusic, sSound, sVibration};
        boolean[] on = {musicOn, soundOn, vibOn};
        float slot = inner / 3f;
        float rr = 52f;
        for (int i = 0; i < 3; i++) {
            float tcx = cx - inner / 2f + slot * (i + 0.5f);
            boolean down = pressed(ids[i]);
            pFill.setColor(down ? UI_SURFACE_HI : (on[i] ? 0x1F5FF3FF : 0x0FFFFFFF));
            c.drawCircle(tcx, y, rr, pFill);
            if (on[i]) {
                strokeStyle(0x305FF3FF, 10f);
                c.drawCircle(tcx, y, rr, pStroke);
            }
            strokeStyle(on[i] ? C_CYAN : 0x26FFFFFF, on[i] ? 3f : 2f);
            c.drawCircle(tcx, y, rr, pStroke);
            strokeReset();
            int ic = on[i] ? 0xFFDFFBFF : UI_DIM;
            if (i == 0) {
                iconNote(c, tcx, y, 20f, ic);
            } else if (i == 1) {
                iconSpeaker(c, tcx, y, 20f, ic);
            } else {
                iconVibrate(c, tcx, y, 20f, ic);
            }
            if (!on[i]) {
                iconSlash(c, tcx, y, 22f, ic);
            }
            textC(c, labels[i], tcx, y + rr + 34f, 23f, on[i] ? UI_INK : UI_FOG,
                    tfMed, Paint.Align.CENTER);
            addHit(ids[i], tcx - slot / 2f, y - rr - 10f, tcx + slot / 2f, y + rr + 56f);
        }
        y += rr + 96f;

        pFill.setColor(UI_LINE);
        c.drawRect(cx - inner / 2f, y - 1f, cx + inner / 2f, y + 1f, pFill);
        y += 74f;

        // Правила и выход — одной строкой. Первое нажатие «выйти» раскрывает
        // кнопку на всю ширину с предупреждением, второе завершает забег.
        boolean armed = exitArmed > 0f;
        float bh = 100f;
        float half = (inner - 18f) / 2f;
        if (!armed) {
            float rcx = cx - inner / 2f + half / 2f;
            ghostButton(c, B_PAUSE_RULES, rcx, y, half, bh, sRulesButton, 0, false);
        }
        float ew = armed ? inner : half;
        float ecx = armed ? cx : cx + inner / 2f - half / 2f;
        ghostButton(c, B_EXIT, ecx, y, ew, bh, armed ? sExitConfirm : sToMenu, 1, armed);
    }

    /** Кнопка-строка паузы: иконка и подпись; danger — красное предупреждение. */
    void ghostButton(Canvas c, int id, float cx, float cy, float w, float h, String label,
                     int icon, boolean danger) {
        boolean down = pressed(id);
        int accent = danger ? C_RED : 0xFFFFFFFF;
        box(c, cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f, h / 2f,
                down ? withAlpha(accent, 0x22) : (danger ? 0x18FF4F6A : 0x0DFFFFFF),
                danger ? 0xAAFF4F6A : UI_LINE);
        int col = danger ? 0xFFFF8A9C : UI_INK;
        float size = danger ? 26f : 28f;
        float tw = measure(label, size, tfBold);
        float total = tw + 54f;
        float ix = cx - total / 2f + 16f;
        if (icon == 0) {
            iconDoc(c, ix, cy, 16f, col);
        } else {
            iconExit(c, ix, cy, 16f, col);
        }
        textC(c, label, ix + 38f + tw / 2f, cy, size, col, tfBold, Paint.Align.CENTER);
        addHit(id, cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
    }

    void drawSettings(Canvas c) {
        drawScreenBg(c);
        float top = drawHeader(c, sSettings);
        float y = beginScroll(c, top);
        float l = UI_PAD;
        float r = W - UI_PAD;

        y = sectionLabel(c, sControlMode, y);
        boolean offsetEnabled = controlMode == CONTROL_ABOVE;
        String hint = offsetEnabled ? sOffsetHint : sControlAtHint;
        int hintLines = countWrapped(hint, 24f, r - l - 72f, tfMed);
        float ch = 330f + hintLines * 34f;
        card(c, l, y, r, y + ch, 0, false);

        float segH = 88f;
        float sy = y + 30f + segH / 2f;
        float sl0 = l + 30f;
        float sr0 = r - 30f;
        box(c, sl0, sy - segH / 2f, sr0, sy + segH / 2f, segH / 2f, 0x99060914, UI_LINE);
        float segW = (sr0 - sl0 - 12f) / 2f;
        for (int i = 0; i < 2; i++) {
            float sl = sl0 + 6f + i * segW;
            float sr = sl + segW;
            boolean sel = controlMode == i;
            if (sel) {
                box(c, sl, sy - segH / 2f + 6f, sr, sy + segH / 2f - 6f,
                        (segH - 12f) / 2f, 0x305FF3FF, 0xCC5FF3FF);
            }
            textC(c, i == CONTROL_ABOVE ? sControlAbove : sControlAt, (sl + sr) / 2f, sy,
                    27f, sel ? UI_INK : UI_FOG, tfCond, Paint.Align.CENTER);
            addHit(B_CONTROL + i, sl, sy - segH / 2f, sr, sy + segH / 2f);
        }

        float ry = sy + segH / 2f + 64f;
        text(c, sOffset, l + 36f, ry, 28f, offsetEnabled ? UI_INK : UI_DIM, tfMed,
                Paint.Align.LEFT);
        text(c, offsetEnabled ? String.valueOf((int) fingerOffset) : "—", r - 36f, ry + 2f,
                36f, offsetEnabled ? C_CYAN : UI_DIM, tfBlack, Paint.Align.RIGHT);

        offsetSliderX1 = l + 56f;
        offsetSliderX2 = r - 56f;
        float sly = ry + 66f;
        box(c, offsetSliderX1, sly - 5f, offsetSliderX2, sly + 5f, 5f,
                offsetEnabled ? 0x33FFFFFF : 0x14FFFFFF, 0);
        float kx = offsetSliderX1 + (offsetSliderX2 - offsetSliderX1)
                * (fingerOffset - OFFSET_MIN) / (OFFSET_MAX - OFFSET_MIN);
        if (kx > offsetSliderX1 + 1f) {
            box(c, offsetSliderX1, sly - 5f, kx, sly + 5f, 5f,
                    offsetEnabled ? C_CYAN : 0x335FF3FF, 0);
        }
        if (offsetEnabled) {
            drawGlow(c, kx, sly, draggingOffset ? 130f : 90f, C_CYAN, 120);
            pFill.setColor(0xFFFFFFFF);
            c.drawCircle(kx, sly, draggingOffset ? 24f : 20f, pFill);
            pFill.setColor(C_CYAN);
            c.drawCircle(kx, sly, 11f, pFill);
            addHit(B_SLIDER, offsetSliderX1 - 40f, sly - 56f, offsetSliderX2 + 40f, sly + 56f);
        } else {
            pFill.setColor(0x55FFFFFF);
            c.drawCircle(kx, sly, 15f, pFill);
        }
        drawWrapped(c, hint, l + 36f, sly + 70f, 24f, r - l - 72f,
                offsetEnabled ? UI_FOG : 0xCC7CF9D0, tfMed, Paint.Align.LEFT, 34f);
        y += ch + 32f;

        y = sectionLabel(c, sLanguage, y);
        float optionH = 104f;
        card(c, l, y, r, y + optionH, 0, false);
        drawSettingsChoice(c, y, B_LANGUAGE_RU, B_LANGUAGE_EN, sRussian, sEnglish,
                languageTag.equals("ru"));
        y += optionH + 32f;

        y = sectionLabel(c, sRefreshRate, y);
        card(c, l, y, r, y + optionH, 0, false);
        drawSettingsChoice(c, y, B_HZ_60, B_HZ_120, sHz60, sHz120, targetHz == 60);
        y += optionH + 32f;

        y = sectionLabel(c, sSoundSection, y);
        float rowH = 104f;
        card(c, l, y, r, y + rowH * 5f, 0, false);
        int[] ids = {B_MUSIC, B_SOUND, B_VIBRATION};
        String[] labels = {sMusic, sSound, sVibration};
        boolean[] on = {musicOn, soundOn, vibOn};
        for (int i = 0; i < 5; i++) {
            float rt = y + i * rowH;
            float rcy = rt + rowH / 2f;
            if (i > 0) {
                pFill.setColor(UI_LINE);
                c.drawRect(l + 36f, rt - 1f, r - 36f, rt + 1f, pFill);
            }
            if (i < 3) {
                if (pressed(ids[i])) {
                    box(c, l + 4f, rt + 4f, r - 4f, rt + rowH - 4f, 24f, 0x12FFFFFF, 0);
                }
                textC(c, labels[i], l + 36f, rcy, 29f, UI_INK, tfMed, Paint.Align.LEFT);
                switchToggle(c, r - 84f, rcy, on[i]);
                addHit(ids[i], l, rt, r, rt + rowH);
            } else {
                int sliderId = i == 3 ? B_MUSIC_VOLUME : B_SOUND_VOLUME;
                String label = i == 3 ? sMusicVolume : sSoundVolume;
                float value = i == 3 ? musicVolume : soundVolume;
                drawVolumeSlider(c, sliderId, label, value, rt, l, r);
            }
        }
        y += rowH * 5f + 32f;

        float h = 104f;
        boolean down = pressed(B_TUTORIAL);
        card(c, l, y, r, y + h, 0, false);
        if (down) {
            box(c, l, y, r, y + h, 28f, 0x18FFFFFF, 0);
        }
        textC(c, sReplayTutorial, l + 36f, y + h / 2f, 29f, UI_INK, tfMed, Paint.Align.LEFT);
        iconReplay(c, r - 56f, y + h / 2f, 20f, UI_FOG);
        addHit(B_TUTORIAL, l, y, r, y + h);
        y += h + 40f;

        if (versionName != null && versionName.length() > 0) {
            text(c, "Neon Dodge · " + sVersion + " " + versionName, W / 2f, y + 20f, 23f,
                    UI_DIM, tfMed, Paint.Align.CENTER);
            y += 40f;
        }
        endScroll(c, y);
    }

    void drawSettingsChoice(Canvas c, float y, int firstId, int secondId,
                            String first, String second, boolean firstSelected) {
        float l = UI_PAD + 30f;
        float r = W - UI_PAD - 30f;
        float h = 88f;
        float gap = 12f;
        float w = (r - l - gap) / 2f;
        for (int i = 0; i < 2; i++) {
            float sl = l + i * (w + gap);
            float sr = sl + w;
            boolean selected = i == 0 ? firstSelected : !firstSelected;
            int id = i == 0 ? firstId : secondId;
            box(c, sl, y + 8f, sr, y + 8f + h, h / 2f,
                    selected ? 0x305FF3FF : 0x99060914,
                    selected ? 0xCC5FF3FF : UI_LINE);
            textC(c, i == 0 ? first : second, (sl + sr) / 2f, y + 8f + h / 2f,
                    27f, selected ? UI_INK : UI_FOG, tfCond, Paint.Align.CENTER);
            addHit(id, sl, y + 8f, sr, y + 8f + h);
        }
    }

    void drawVolumeSlider(Canvas c, int id, String label, float value,
                          float rowTop, float l, float r) {
        textC(c, label, l + 36f, rowTop + 30f, 27f, UI_INK, tfMed, Paint.Align.LEFT);
        textC(c, ((int) (value * 100f)) + "%", r - 36f, rowTop + 30f,
                25f, C_CYAN, tfBlack, Paint.Align.RIGHT);
        volumeSliderX1 = l + 56f;
        volumeSliderX2 = r - 56f;
        float sy = rowTop + 70f;
        box(c, volumeSliderX1, sy - 5f, volumeSliderX2, sy + 5f, 5f, 0x33FFFFFF, 0);
        float kx = volumeSliderX1 + (volumeSliderX2 - volumeSliderX1) * value;
        box(c, volumeSliderX1, sy - 5f, kx, sy + 5f, 5f, C_CYAN, 0);
        drawGlow(c, kx, sy, 90f, C_CYAN, 120);
        pFill.setColor(0xFFFFFFFF);
        c.drawCircle(kx, sy, 20f, pFill);
        pFill.setColor(C_CYAN);
        c.drawCircle(kx, sy, 11f, pFill);
        addHit(id, volumeSliderX1 - 40f, sy - 42f, volumeSliderX2 + 40f, sy + 42f);
    }

    ResultLayout.Ad resultAdState() {
        return getContext() instanceof MainActivity
                ? ((MainActivity) getContext()).reviveAdState() : ResultLayout.Ad.UNAVAILABLE;
    }

    /** Fixed score and actions; only the middle panel moves. */
    void drawOver(Canvas c) {
        float top = insetTop;
        float cx = W / 2f;
        float l = UI_PAD;
        float r = W - UI_PAD;
        ResultLayout layout = new ResultLayout(top, worldH - insetBottom, revivePending);
        int mc = modeColor(mode);
        String modeLabel = sModeNames[mode];
        pFill.setColor(0xF5060816);
        c.drawRect(-100f, -100f, W + 100f, worldH + 100f, pFill);

        c.save();
        c.clipRect(0f, top, W, layout.detailsTop);
        c.translate(0f, top);
        float headerScale = layout.headerHeight / 460f;
        c.scale(headerScale, headerScale, cx, 0f);
        float rcy = 190f;
        if (newRecord) {
            float rot = ValueAnimator.areAnimatorsEnabled() ? time * 9f : 0f;
            pShade.setShader(new RadialGradient(cx, rcy, 440f,
                    new int[]{0x38FFD75E, 0x00FFD75E}, null, Shader.TileMode.CLAMP));
            tmpRect.set(cx - 440f, rcy - 440f, cx + 440f, rcy + 440f);
            for (int k = 0; k < 20; k++) {
                c.drawArc(tmpRect, rot + k * 18f, 6f, true, pShade);
            }
            pShade.setShader(null);
        } else {
            drawGlow(c, cx, rcy, 760f, mc, 55);
        }

        // Бейдж: рекорд — золото с кубком, иначе точка и название режима.
        float py = 62f;
        String badge = newRecord ? String.format(sNewRecordMode, modeLabel) : modeLabel;
        float bw = measure(badge, 32f, tfBlack) + 110f;
        int bc = newRecord ? C_GOLD : mc;
        box(c, cx - bw / 2f, py - 42f, cx + bw / 2f, py + 42f, 42f,
                withAlpha(bc, 0x29), withAlpha(bc, 0x99));
        if (newRecord) {
            iconTrophy(c, cx - bw / 2f + 50f, py, 17f, C_GOLD);
        } else {
            pFill.setColor(mc);
            c.drawCircle(cx - bw / 2f + 50f, py, 10f, pFill);
        }
        textC(c, badge, cx - bw / 2f + 80f, py, 32f, newRecord ? 0xFFFFE9A6 : UI_INK, tfBlack,
                Paint.Align.LEFT);

        // Show the exact score immediately, including when system animation is disabled.
        String result = fmt((int) score);
        pText.setTypeface(tfDisplay);
        pText.setLetterSpacing(0.02f);
        pText.setTextSize(158f);
        float scoreSize = ResultLayout.fit(158f, pText.measureText(result), r - l - 24f);
        textGlow(c, result, cx, rcy + scoreSize * .36f, scoreSize,
                newRecord ? 0xFFFFF6D8 : 0xFFFFFFFF,
                newRecord ? 0xE6FFD75E : 0xAA5FF3FF, tfDisplay, 0.2f);
        String under = newRecord
                ? (runPrevBest > 0 ? String.format(sRecordWas, fmt(runPrevBest),
                fmt((int) score - runPrevBest)) : sRecordFirst)
                : sBest + "  " + fmt(progress.bestForMode(mode));
        textC(c, under, cx, 326f, ResultLayout.fit(34f, measure(under, 34f, tfBold), r - l),
                newRecord ? 0xFFC9B98A : UI_FOG, tfBold, Paint.Align.CENTER);
        String earned = revivePending ? getContext().getString(R.string.result_pending)
                : getContext().getString(R.string.result_earned, fmt(runNeonGained));
        textC(c, earned, cx, 402f, ResultLayout.fit(40f, measure(earned, 40f, tfBlack), r - l),
                revivePending ? UI_FOG : C_CYAN, tfBlack, Paint.Align.CENTER);
        c.restore();

        float y = beginScroll(c, layout.detailsTop);
        scrollBottom = layout.detailsBottom;
        c.clipRect(0f, scrollTop, W, scrollBottom);
        y = drawRankCard(c, l, r, y) + 26f;

        // Три плитки статистики.
        float gap = 22f;
        float tw = (r - l - gap * 2f) / 3f;
        float th = 250f;
        String[] values = {formatTime((int) elapsed), fmt(runDodged), "x" + fmtMult(runMaxOverallMult)};
        String[] labels = {sStatName[2], sStatName[0], sStatMaxMult};
        for (int i = 0; i < 3; i++) {
            float tl = l + i * (tw + gap);
            box(c, tl, y, tl + tw, y + th, 44f, 0xBF101634, 0x12FFFFFF);
            float tcx = tl + tw / 2f;
            if (i == 0) {
                iconClock(c, tcx, y + 62f, 20f, UI_FOG);
            } else if (i == 1) {
                iconNearMiss(c, tcx, y + 62f, 20f, 0xFFFF8FE6);
            } else {
                iconSpark(c, tcx, y + 62f, 20f, C_GOLD);
            }
            float size = ResultLayout.fit(54f, measure(values[i], 54f, tfDisplay), tw - 26f);
            textC(c, values[i], tcx, y + 132f, size, UI_INK, tfDisplay, Paint.Align.CENTER);
            float labelSize = ResultLayout.fit(28f, measure(labels[i], 28f, tfBold), tw - 24f);
            textC(c, labels[i], tcx, y + 194f, labelSize, UI_FOG, tfBold, Paint.Align.CENTER);
        }
        y += th + 34f;

        if (!runEvents.isEmpty()) {
            textC(c, getContext().getString(R.string.all_rewards, runEvents.size()), l, y + 28f,
                    34f, UI_INK, tfBlack, Paint.Align.LEFT);
            y += 76f;
            for (RunEvent event : runEvents) {
                if (y + 122f > scrollTop && y < scrollBottom) {
                    drawRunEvent(c, event, l, r, y, 122f);
                }
                y += 142f;
            }
        }
        endScroll(c, y);

        float h = layout.actionHeight;
        float menuX = cx;
        float menuW = r - l;
        if (revivePending) {
            ResultLayout.Ad ad = resultAdState();
            if (ad == ResultLayout.Ad.READY) {
                secondaryButton(c, B_REVIVE, cx, layout.reviveY, r - l, h,
                        sReviveWithAd, C_CYAN, C_CYAN);
            } else {
                String notice = ad == ResultLayout.Ad.LOADING ? sAdLoading
                        : getContext().getString(ad == ResultLayout.Ad.SHOWING
                                ? R.string.ad_showing : R.string.ad_unavailable);
                textC(c, notice, cx, layout.reviveY, Math.min(34f, h * .29f),
                        UI_FOG, tfBold, Paint.Align.CENTER);
            }
            // Ending without leaving the screen exposes newly banked rewards.
            menuW = (r - l - 22f) / 2f;
            menuX = r - menuW / 2f;
            secondaryButton(c, B_FINISH_RUN, l + menuW / 2f, layout.menuY, menuW, h,
                    getContext().getString(R.string.finish_run), UI_FOG, UI_INK);
        }
        primaryButton(c, B_AGAIN, cx, layout.againY, r - l, h, sPlayAgain, C_CYAN, 1f);
        secondaryButton(c, B_MENU, menuX, layout.menuY, menuW, h, sToMenu, UI_FOG, UI_INK);
    }

    /** Прогресс ранга и остаток до следующего. */
    float drawRankCard(Canvas c, float l, float r, float y) {
        float h = 236f;
        box(c, l, y, r, y + h, 50f, 0xD1101634, 0x14FFFFFF);
        int rank = progress.rank();
        boolean up = rank > runRankBefore;
        String title = up ? String.format(sRankUp, runRankBefore, rank)
                : String.format(sRankLabel, rank);
        text(c, title, l + 44f, y + 66f, 36f, UI_INK, tfDisplayBold, Paint.Align.LEFT);
        long lo = GameRules.rankThreshold(rank);
        long hi = GameRules.rankThreshold(rank + 1);
        float span = Math.max(1f, hi - lo);
        float after = clamp((progress.neonEarned - lo) / span, 0f, 1f);
        float before = up ? 0f : clamp((runNeonBefore - lo) / span, 0f, 1f);
        float bl = l + 44f;
        float br = r - 44f;
        float by = y + 112f;
        box(c, bl, by - 11f, br, by + 11f, 11f, 0x14FFFFFF, 0);
        if (before > 0.005f) {
            box(c, bl, by - 11f, bl + (br - bl) * before, by + 11f, 11f, C_CYAN, 0);
        }
        if (after > before + 0.005f) {
            float gs = bl + (br - bl) * before;
            float ge = bl + (br - bl) * after;
            drawGlow(c, (gs + ge) / 2f, by, Math.max(80f, ge - gs), C_GOLD, 70);
            pShade.setShader(new LinearGradient(gs, 0f, ge, 0f, C_GOLD, 0xFFFFB13D,
                    Shader.TileMode.CLAMP));
            tmpRect.set(gs, by - 11f, Math.max(ge, gs + 22f), by + 11f);
            c.drawRoundRect(tmpRect, 11f, 11f, pShade);
            pShade.setShader(null);
        }
        String note = zenMode ? sModeHints[Progress.MODE_ZEN]
                : String.format(sRankToNext, rank + 1, fmt(hi - progress.neonEarned));
        text(c, note, l + 44f, y + 182f,
                ResultLayout.fit(30f, measure(note, 30f, tfBold), r - l - 88f),
                UI_FOG, tfBold, Paint.Align.LEFT);
        return y + h;
    }

    /** Строка ленты наград: значок по типу события, текст и значение справа. */
    void drawRunEvent(Canvas c, RunEvent e, float l, float r, float y, float h) {
        int col;
        switch (e.kind) {
            case RunEvent.ACHIEVEMENT:
                col = C_GOLD;
                break;
            case RunEvent.SKIN:
                col = C_VIOLET;
                break;
            default:
                col = C_CYAN;
                break;
        }
        box(c, l, y, r, y + h, 40f, withAlpha(col, 0x16), withAlpha(col, 0x59));
        float ix = l + 30f + 39f;
        float cy = y + h / 2f;
        strokeStyle(col, 5f);
        c.drawCircle(ix, cy, 36f, pStroke);
        strokeReset();
        if (e.kind == RunEvent.ACHIEVEMENT) {
            iconTrophy(c, ix, cy, 15f, col);
        } else if (e.kind == RunEvent.SKIN) {
            iconOrb(c, ix + 2f, cy, 14f, mix(col, 0xFFFFFFFF, 0.4f));
        } else {
            iconUpgrade(c, ix, cy, 14f, col);
        }
        float tx = ix + 39f + 30f;
        float vw = e.value.length() > 0 ? measure(e.value, 33f, tfBlack) + 30f : 0f;
        String label = e.text;
        float maxW = r - 30f - vw - tx;
        float labelSize = ResultLayout.fit(34f, measure(label, 34f, tfBold), maxW);
        textC(c, label, tx, cy, labelSize, UI_INK, tfBold, Paint.Align.LEFT);
        if (vw > 0f) {
            textC(c, e.value, r - 30f, cy, 33f, mix(col, 0xFFFFFFFF, 0.4f), tfBlack, Paint.Align.RIGHT);
        }
    }
}
