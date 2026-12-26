package com.isaev.neondodge;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Отрисовка мира: фон, звёзды, игрок, астероиды, бонусы, частицы. */
abstract class GameRenderer extends GameLoop {

    GameRenderer(Context context) {
        super(context);
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (scale <= 0f || worldH <= 0f) {
            return;
        }
        c.save();
        c.translate(viewOffsetX, 0f);
        c.scale(scale, scale);
        hitCount = 0;
        hitState = state;

        pBg.setShader(bgShader);
        c.drawRect(0f, 0f, W, worldH, pBg);
        if (nebulaOne != null) {
            pNebula.setShader(nebulaOne);
            c.drawRect(0f, 0f, W, worldH, pNebula);
            pNebula.setShader(nebulaTwo);
            c.drawRect(0f, 0f, W, worldH, pNebula);
        }
        drawStars(c);

        c.save();
        if (shake > 0.5f) {
            c.translate((rnd.nextFloat() - 0.5f) * shake,
                    (rnd.nextFloat() - 0.5f) * shake);
        }
        boolean menuSurface = state == ST_MENU || state == ST_SETTINGS
                || state == ST_STATS || state == ST_SKINS
                || state == ST_HISTORY || state == ST_WORKSHOP || state == ST_PROFILE
                || (state == ST_RULES && rulesReturn == ST_MENU);
        if (menuSurface) {
            layoutMenu();
            drawMenuDecor(c);
        } else {
            drawWorld(c);
        }
        c.restore();

        if (slowTimer > 0f && state == ST_PLAY) {
            pFill.setColor(0x165FF3FF);
            c.drawRect(0f, 0f, W, worldH, pFill);
            float slowPulse = 0.6f + 0.4f * (float) Math.sin(time * 5f);
            strokeStyle(withAlpha(C_ICE, (int) (105f * slowPulse)), 10f);
            c.drawRect(5f, 5f, W - 5f, worldH - 5f, pStroke);
            strokeReset();
        }

        if (runEventKind != RE_NONE && state == ST_PLAY && !bossSys.active()) {
            drawEventAtmosphere(c);
        }

        if (flash > 0f) {
            pFlash.setColor(C_RED);
            pFlash.setAlpha((int) (120f * clamp(flash, 0f, 1f)));
            c.drawRect(-100f, -100f, W + 100f, worldH + 100f, pFlash);
        }

        if (!menuSurface) {
            if (hudScrim == null) {
                rebuildScrim();
            }
            pScrim.setShader(hudScrim);
            c.drawRect(0f, 0f, W, hudScrimH, pScrim);
            drawHud(c);
            drawBossHpBar(c);
        }
        if (state == ST_MENU) {
            drawMenu(c);
        } else if (state == ST_SETTINGS) {
            drawSettings(c);
        } else if (state == ST_PROFILE) {
            drawProfile(c);
        } else if (state == ST_STATS) {
            drawStats(c);
        } else if (state == ST_HISTORY) {
            drawHistory(c);
        } else if (state == ST_SKINS) {
            drawSkins(c);
        } else if (state == ST_WORKSHOP) {
            drawWorkshop(c);
        } else if (state == ST_RULES) {
            drawRules(c);
        } else if (state == ST_PAUSE) {
            drawPause(c);
        } else if (state == ST_OVER) {
            updateShownScore();
            drawOver(c);
        } else {
            drawTutorial(c);
            drawAnnounce(c);
            drawResumeCountdown(c);
            drawBossApproachBanner(c);
        }
        if (showHudGuide) {
            // Modal guide owns all touches, including the dimmed area.
            hitCount = 0;
            drawHudGuide(c);
        }
        drawToast(c);

        c.restore();
    }

    void drawStars(Canvas c) {
        for (int i = 0; i < starX.length; i++) {
            float tw = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(time * 1.6f + starPh[i]));
            pFill.setColor(0xFFDDF2FF);
            pFill.setAlpha((int) (190f * tw));
            c.drawCircle(starX[i], starY[i], starSize[i], pFill);
        }
    }

    void drawWorld(Canvas c) {
        drawSolarFlares(c);
        drawBossTelegraphs(c);
        drawBossConduits(c);
        drawBossBullets(c);
        drawBossLaser(c);
        drawStrikeImpact(c);
        for (int i = 0; i < pickups.size(); i++) {
            drawPickup(c, pickups.get(i));
        }
        for (int i = 0; i < obstacles.size(); i++) {
            drawObs(c, obstacles.get(i));
        }
        drawParticles(c);
        drawBombWave(c);
        drawEssenceHarvest(c);
        drawScorePops(c);
        if (state != ST_OVER) {
            drawPlayer(c, px, py);
        }
    }

    int eventColor(int kind) {
        switch (kind) {
            case RE_MINE_STORM: return C_RED;
            case RE_SPLIT_FIELD: return C_GOLD;
            case RE_BLUE_RUSH: return C_CYAN;
            case RE_STAR_FALL: return C_LIME;
            case RE_GRAVITY_SURGE: return C_VIOLET;
            case RE_SOLAR_FLARE: return C_ORANGE;
            default: return C_CYAN;
        }
    }

    void drawEventAtmosphere(Canvas c) {
        int col = eventColor(runEventKind);
        float pulse = 0.55f + 0.45f * (float) Math.sin(time * 5.5f);
        strokeStyle(withAlpha(col, (int) (75f * pulse)), 10f);
        c.drawLine(5f, 0f, 5f, worldH, pStroke);
        c.drawLine(W - 5f, 0f, W - 5f, worldH, pStroke);
        if (runEventKind == RE_BLUE_RUSH) {
            strokeStyle(withAlpha(C_CYAN, 70), 3f);
            for (int i = 0; i < 6; i++) {
                float lx = (i % 2 == 0) ? 24f + i * 16f : W - 24f - i * 16f;
                float ly = ((time * 1150f + i * 280f) % (worldH + 200f)) - 150f;
                c.drawLine(lx, ly, lx, ly + 110f, pStroke);
            }
        }
        strokeReset();
    }

    void drawSolarFlares(Canvas c) {
        if (runEventKind != RE_SOLAR_FLARE) {
            return;
        }
        float top = insetTop + 40f;
        if (flareWarnTimer > 0f) {
            float blink = 0.5f + 0.5f * (float) Math.sin(time * 24f);
            for (int i = 0; i < 2; i++) {
                float fx = i == 0 ? flareX1 : flareX2;
                pFill.setColor(withAlpha(C_ORANGE, (int) (36f * blink)));
                c.drawRect(fx - 30f, top, fx + 30f, worldH, pFill);
                strokeStyle(C_ORANGE, 3.5f);
                pStroke.setAlpha((int) (200f * blink));
                c.drawLine(fx - 30f, top, fx - 30f, worldH, pStroke);
                c.drawLine(fx + 30f, top, fx + 30f, worldH, pStroke);
                strokeReset();
                float arrowY = ((time * 520f) % (worldH - top - 160f)) + top + 70f;
                textC(c, "▼", fx, arrowY, 28f, C_GOLD, tfBlack, Paint.Align.CENTER);
            }
        } else if (flareFireTimer > 0f) {
            float a = clamp(flareFireTimer / 0.36f, 0.35f, 1f);
            for (int i = 0; i < 2; i++) {
                float fx = i == 0 ? flareX1 : flareX2;
                pFill.setColor(withAlpha(C_ORANGE, (int) (175f * a)));
                c.drawRect(fx - 34f, top, fx + 34f, worldH, pFill);
                pFill.setColor(withAlpha(0xFFFFFFFF, (int) (245f * a)));
                c.drawRect(fx - 13f, top, fx + 13f, worldH, pFill);
                drawGlow(c, fx, top + 20f, 110f, C_ORANGE, (int) (220f * a));
            }
        }
    }

    void drawStrikeImpact(Canvas c) {
        if (bossStrikeFlashTimer <= 0f) {
            return;
        }
        float prog = 1f - clamp(bossStrikeFlashTimer / 0.45f, 0f, 1f);
        float alpha = 1f - prog;
        float rad = 60f + prog * 280f;
        strokeStyle(C_GOLD, 10f * alpha);
        pStroke.setAlpha((int) (220f * alpha));
        c.drawCircle(bossStrikeX, bossStrikeY, rad, pStroke);
        strokeStyle(0xFFFFFFFF, 4f * alpha);
        pStroke.setAlpha((int) (240f * alpha));
        c.drawCircle(bossStrikeX, bossStrikeY, rad * 0.72f, pStroke);
        strokeReset();
    }

    void drawBombWave(Canvas c) {
        if (bombWaveTimer <= 0f) {
            return;
        }
        float progress = 1f - clamp(bombWaveTimer / BOMB_WAVE_DURATION, 0f, 1f);
        float maxR = Math.max(W, worldH) * 1.35f;
        float curR = progress * maxR;
        float a = 1f - progress;

        strokeStyle(C_ORANGE, 18f * (1f - progress * 0.5f));
        pStroke.setAlpha((int) (170f * a));
        c.drawCircle(bombWaveOriginX, bombWaveOriginY, curR, pStroke);

        strokeStyle(0xFFFFFFFF, 6f * (1f - progress * 0.4f));
        pStroke.setAlpha((int) (240f * a));
        c.drawCircle(bombWaveOriginX, bombWaveOriginY, curR, pStroke);

        if (curR > 40f) {
            strokeStyle(C_GOLD, 3f);
            pStroke.setAlpha((int) (130f * a));
            c.drawCircle(bombWaveOriginX, bombWaveOriginY, curR * 0.92f, pStroke);
        }
        strokeReset();
    }

    void drawBossHpBar(Canvas c) {
        if (!bossSys.hudBarVisible()) {
            return;
        }
        float barY = insetTop + 334f;
        float barW = BOSS_PANEL_WIDTH;
        float barH = 18f;
        float left = W / 2f - barW / 2f;
        int bossCol = BOSS_COLORS[bossSys.kind % BOSS_COLORS.length];

        refreshBossHudTitle();

        // 1. Технологичная подложка с кибер-скобками (Cyber Frame)
        float padX = 16f;
        float topY = barY - 32f;
        float botY = barY + barH + 50f;
        box(c, left - padX, topY, left + barW + padX, botY, 8f, 0xCC090D16, withAlpha(bossCol, 80));

        // Угловые кибер-скобки (Cyber Brackets)
        strokeStyle(withAlpha(bossCol, 180), 2f);
        float brkLen = 14f;
        // Top-left
        c.drawLine(left - padX, topY + brkLen, left - padX, topY, pStroke);
        c.drawLine(left - padX, topY, left - padX + brkLen, topY, pStroke);
        // Top-right
        c.drawLine(left + barW + padX - brkLen, topY, left + barW + padX, topY, pStroke);
        c.drawLine(left + barW + padX, topY, left + barW + padX, topY + brkLen, pStroke);
        // Bottom-left
        c.drawLine(left - padX, botY - brkLen, left - padX, botY, pStroke);
        c.drawLine(left - padX, botY, left - padX + brkLen, botY, pStroke);
        // Bottom-right
        c.drawLine(left + barW + padX - brkLen, botY, left + barW + padX, botY, pStroke);
        c.drawLine(left + barW + padX, botY, left + barW + padX, botY - brkLen, pStroke);
        strokeReset();

        // 2. Верхняя информационная строка: [ ТИТАН 01 ]    ИМЯ    ФАЗА 1/3
        float headerY = barY - 15f;

        // Левый бейдж: номер титана в забеге
        float badgeW = textWidth(bossHudBadge, 18f, tfBold) + 18f;
        box(c, left, headerY - 11f, left + badgeW, headerY + 11f, 5f, 0x335FF3FF, 0x885FF3FF);
        textC(c, bossHudBadge, left + badgeW / 2f, headerY, 18f, C_CYAN, tfBold, Paint.Align.CENTER);

        // Правый статус: СРЫВ ФАЗЫ или номер фазы
        boolean isBreak = bossSys.state == BossSystem.BREAK;
        String statusText = isBreak ? sBossStatusBreak : bossHudPhaseText;
        int statusCol = isBreak ? C_GOLD : UI_FOG;
        float statusW = textWidth(statusText, 18f, tfBold) + 18f;
        box(c, left + barW - statusW, headerY - 11f, left + barW, headerY + 11f, 5f,
                isBreak ? 0x44FFD75E : 0x22FFFFFF, isBreak ? C_GOLD : 0x44FFFFFF);
        textC(c, statusText, left + barW - statusW / 2f, headerY, 18f, statusCol, tfBold, Paint.Align.CENTER);

        // Центр: Имя титана с неоновым свечением
        drawGlow(c, W / 2f, headerY, 40f, bossCol, 120);
        textC(c, bossHudTitle, W / 2f, headerY, 23f, C_GOLD, tfDisplayBold, Paint.Align.CENTER);

        // Индикатор ярости (Rage): пульсирующий ромб, если перегрузка >= 75%
        if (bossSys.overloadRatio() >= 0.75f) {
            float pulse = 0.6f + 0.4f * (float) Math.sin(time * 14f);
            float ix = left + badgeW + 16f;
            float iy = headerY;
            pFill.setColor(withAlpha(C_MAGENTA, (int) (180f + 75f * pulse)));
            hexPath.reset();
            hexPath.moveTo(ix, iy - 9f);
            hexPath.lineTo(ix + 8f, iy);
            hexPath.lineTo(ix, iy + 9f);
            hexPath.lineTo(ix - 8f, iy);
            hexPath.close();
            c.drawPath(hexPath, pFill);
            strokeStyle(0xFFFFFFFF, 2f);
            pStroke.setAlpha((int) (200f * pulse));
            c.drawPath(hexPath, pStroke);
            strokeReset();
        }

        // 3. Сегменты HP (с поддержкой Ghost Damage Bar)
        float segGap = 6f;
        float segW = (barW - segGap * (bossSys.maxHp - 1)) / bossSys.maxHp;

        for (int i = 0; i < bossSys.maxHp; i++) {
            float sx = left + i * (segW + segGap);
            boolean filled = (i < bossSys.hp);
            boolean ghost = !filled && (i < bossGhostHp);

            if (filled) {
                // Активный целый сегмент: неоновый градиент босса + верхний блик
                box(c, sx, barY, sx + segW, barY + barH, 4f, withAlpha(bossCol, 220), 0xFFFFFFFF);
                pFill.setColor(withAlpha(0xFFFFFFFF, 120));
                c.drawRect(sx + 3f, barY + 2f, sx + segW - 3f, barY + 6f, pFill);
            } else if (ghost) {
                // Фантомный сегмент: вспышка и плавное таяние полученного урона (Ghost Damage)
                float ghostAlpha = clamp(bossGhostHp - i, 0f, 1f);
                int ghostCol = withAlpha(0xFFFFD060, (int) (230f * ghostAlpha));
                box(c, sx, barY, sx + segW, barY + barH, 4f, ghostCol, 0xFFFFE9A6);
                pFill.setColor(withAlpha(0xFFFFFFFF, (int) (180f * ghostAlpha)));
                c.drawRect(sx + 2f, barY + 2f, sx + segW - 2f, barY + 5f, pFill);
            } else {
                // Потерянный сегмент: пустой технологичный слот
                box(c, sx, barY, sx + segW, barY + barH, 4f, 0x2A000000, 0x44FF4F6A);
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(0x33FF4F6A);
                pStroke.setStrokeWidth(1.5f);
                c.drawLine(sx + 4f, barY + barH / 2f, sx + segW - 4f, barY + barH / 2f, pStroke);
                strokeReset();
            }
        }

        // Вспышка срыва фазы (BREAK Flash)
        if (bossBreakFlash > 0.01f) {
            pFill.setColor(withAlpha(0xFFFFFFFF, (int) (120f * bossBreakFlash)));
            tmpRect.set(left, barY, left + barW, barY + barH);
            c.drawRoundRect(tmpRect, 4f, 4f, pFill);
        }

        // 4. Шкала «Перегрузка» (Overload Core): 12px, градиент C_CYAN → C_GOLD, пульс при >= 75%
        float ovY = barY + barH + 8f;
        float ovH = 12f;
        float ovRatio = bossSys.overloadRatio();

        // Фон канала перегрузки
        box(c, left, ovY, left + barW, ovY + ovH, 4f, 0x44000000, 0x55FFFFFF);

        // Заполнение перегрузки (без аллокации шейдера в каждом кадре)
        if (ovRatio > 0.001f) {
            float fillW = (barW - 4f) * ovRatio;
            int ovCol = ovRatio >= 0.999f ? C_GOLD : (ovRatio >= 0.75f ? 0xFFFFA034 : C_CYAN);

            tmpRect.set(left + 2f, ovY + 2f, left + 2f + fillW, ovY + ovH - 2f);
            pFill.setColor(ovCol);
            c.drawRoundRect(tmpRect, 3f, 3f, pFill);
            pFill.setColor(0x55FFFFFF);
            c.drawRect(left + 3f, ovY + 2.5f, left + 1f + fillW, ovY + 5.5f, pFill);

            // Бегущий импульс по заполненной полосе
            float scanX = left + 2f + ((time * 360f) % Math.max(8f, fillW));
            pFill.setColor(0x99FFFFFF);
            c.drawRect(Math.max(left + 2f, scanX - 10f), ovY + 2f,
                    Math.min(left + 2f + fillW, scanX + 10f), ovY + ovH - 2f, pFill);
        }

        // Текст статуса перегрузки под шкалой
        float textY = ovY + ovH + 15f;
        String ovLabel = (ovRatio >= 0.999f) ? sBossOverloadReady : (sBossOverload + " " + bossOverloadText);
        int ovTextCol = (ovRatio >= 0.999f) ? C_GOLD : (ovRatio >= 0.75f ? 0xFFFFA034 : C_CYAN);
        textC(c, ovLabel, W / 2f, textY, 20f, ovTextCol, tfBlack, Paint.Align.CENTER);
    }

    /** Кэш названия, номера титана и фазы HP для верхнего информационного ряда HUD. */
    void refreshBossHudTitle() {
        String name = getBossName(bossSys.kind);
        int curStage = Math.max(1, bossSys.stage);
        if (!name.equals(bossHudName) || bossSys.phase != bossHudPhase || curStage != bossHudStage) {
            bossHudName = name;
            bossHudPhase = bossSys.phase;
            bossHudStage = curStage;
            bossHudTitle = name;
            bossHudBadge = String.format(java.util.Locale.getDefault(), sBossTitanBadge, curStage);
            bossHudPhaseText = String.format(java.util.Locale.getDefault(), sBossPhaseOf, bossSys.phase, BossSpec.PHASE_THREE);
        }
    }

    void drawBossTelegraphs(Canvas c) {
        drawBossTelegraphPool(c);
        // Кольцо перегрузки вокруг тела титана (с радиальными технологичными засечками)
        Obs boss = findBossObs();
        if (boss != null && (bossSys.state == BossSystem.FIGHT || bossSys.state == BossSystem.BREAK)) {
            float ratio = bossSys.overloadRatio();
            int ringCol = ratio >= 0.999f ? C_GOLD : (ratio >= 0.75f ? 0xFFFFA034 : C_CYAN);
            float rr = boss.r + 24f;
            strokeStyle(ringCol, 3.5f + 3.5f * ratio);
            pStroke.setAlpha((int) (100f + 140f * ratio));
            c.drawCircle(boss.x, boss.y, rr, pStroke);
            strokeReset();

            c.save();
            c.translate(boss.x, boss.y);
            c.rotate(time * 50f);
            strokeStyle(0xFFFFFFFF, 2.5f);
            pStroke.setAlpha((int) (70f + 170f * ratio));
            for (int k = 0; k < 8; k++) {
                c.drawLine(rr - 4f, 0f, rr + 5f, 0f, pStroke);
                c.rotate(45f);
            }
            strokeReset();
            c.restore();
        }

        // 1. Прицел лазера Prism: прицельный луч из кристалла, парные линзы или сканирующий веер.
        if (bossLaserAimTimer > 0f && boss != null) {
            float a = 0.5f + 0.5f * (float) Math.sin(time * 22f);
            if (bossSys.kind == BOSS_KIND_PRISM && bossSys.phase == BossSpec.PHASE_THREE) {
                float radStart = (float) Math.toRadians(62f);
                float radEnd = (float) Math.toRadians(118f);
                pFill.setColor(withAlpha(C_MAGENTA, (int) (26f + 22f * a)));
                hexPath.reset();
                hexPath.moveTo(boss.x, bossLaserY);
                hexPath.lineTo(boss.x + (float) Math.cos(radStart) * (worldH + W),
                        bossLaserY + (float) Math.sin(radStart) * (worldH + W));
                hexPath.lineTo(boss.x + (float) Math.cos(radEnd) * (worldH + W),
                        bossLaserY + (float) Math.sin(radEnd) * (worldH + W));
                hexPath.close();
                c.drawPath(hexPath, pFill);

                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setStrokeWidth(3.5f);
                pStroke.setColor(C_CYAN);
                for (int i = 0; i < 7; i++) {
                    float rad = (float) Math.toRadians(62f + i * (56f / 6f));
                    float ex = boss.x + (float) Math.cos(rad) * worldH;
                    float ey = bossLaserY + (float) Math.sin(rad) * worldH;
                    pStroke.setAlpha(i == 0 ? (int) (180f + 70f * a) : (int) (55f + 95f * a));
                    c.drawLine(boss.x, bossLaserY, ex, ey, pStroke);
                }
                pStroke.setStyle(Paint.Style.FILL);
            } else if (bossLaserDual) {
                for (int i = 0; i < 2; i++) {
                    float lx = (i == 0) ? bossLaserX : bossLaserX2;
                    strokeStyle(withAlpha(C_MAGENTA, 150), 2.5f);
                    c.drawLine(boss.x, boss.y, lx, bossLaserY, pStroke);
                    strokeReset();
                    drawPrismLens(c, lx, bossLaserY, 18f, C_CYAN);

                    pStroke.setStyle(Paint.Style.STROKE);
                    pStroke.setStrokeWidth(4f);
                    pStroke.setColor(C_CYAN);
                    pStroke.setAlpha((int) (190f * a));
                    c.drawLine(lx, bossLaserY, lx, worldH, pStroke);
                    pFill.setColor(0x185FF3FF);
                    c.drawRect(lx - bossLaserWidth, bossLaserY,
                            lx + bossLaserWidth, worldH, pFill);
                    pStroke.setStyle(Paint.Style.FILL);
                }
            } else {
                boolean locked = bossLaserAimTimer <= BossRules.PRISM_LOCK;
                int aimCol = locked ? C_GOLD : C_CYAN;
                float rad = (float) Math.toRadians(bossLaserAngle);
                float dx = (float) Math.cos(rad);
                float dy = (float) Math.sin(rad);
                float ex = boss.x + dx * (worldH + W);
                float ey = bossLaserY + dy * (worldH + W);
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(withAlpha(aimCol, (int) ((locked ? 65f : 32f) * (0.6f + 0.4f * a))));
                pStroke.setStrokeWidth(bossLaserWidth * 2f);
                c.drawLine(boss.x, bossLaserY, ex, ey, pStroke);
                pStroke.setColor(locked ? 0xFFFFFFFF : C_CYAN);
                pStroke.setAlpha((int) (135f + 115f * a));
                pStroke.setStrokeWidth(locked ? 5f : 3.5f);
                c.drawLine(boss.x, bossLaserY, ex, ey, pStroke);
                strokeReset();
            }
        }

        // 2. Предупреждающая полоса тарана (Striker)
        if (bossDashWarnTimer > 0f) {
            float a = 0.5f + 0.5f * (float) Math.sin(time * 24f);
            float laneW = 140f;
            float topY = bossStopY();
            float botY = groundY() - 55f;
            pFill.setColor(withAlpha(C_ORANGE, (int) (45f * a)));
            c.drawRect(bossDashX - laneW / 2f, topY, bossDashX + laneW / 2f, botY + 55f, pFill);

            strokeStyle(C_ORANGE, 4f);
            pStroke.setAlpha((int) (200f * a));
            c.drawLine(bossDashX - laneW / 2f, topY, bossDashX - laneW / 2f, botY + 55f, pStroke);
            c.drawLine(bossDashX + laneW / 2f, topY, bossDashX + laneW / 2f, botY + 55f, pStroke);
            c.drawCircle(bossDashX, botY, 52f * (0.85f + 0.15f * a), pStroke);
            strokeReset();

            float arrowY = ((time * 600f) % Math.max(100f, botY - topY - 80f)) + topY + 40f;
            textC(c, "▼ ▼ ▼", bossDashX, arrowY, 28f, C_ORANGE, tfBlack, Paint.Align.CENTER);
        }

        // Vortex фаза 3: кольцо с двумя разрывами (разрывы совпадают с реальными).
        if (bossRingTelegraphTimer > 0f && boss != null) {
            float a = clamp(bossRingTelegraphTimer / 0.85f, 0f, 1f);
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 20f);
            float rr = boss.r + 130f + 65f * (1f - a);
            c.save();
            c.clipRect(0f, insetTop + 408f, W, worldH);
            c.translate(boss.x, boss.y + boss.r * 0.4f);
            c.rotate(bossRingAxis - 90f);
            float gap = BossRules.RING_GAP_DEG;
            float span = 180f - 2f * gap;
            strokeStyle(C_MAGENTA, 8f);
            pStroke.setAlpha((int) (170f + 70f * pulse));
            tmpRect.set(-rr, -rr, rr, rr);
            c.drawArc(tmpRect, 90f + gap, span, false, pStroke);
            c.drawArc(tmpRect, 270f + gap, span, false, pStroke);
            strokeReset();

            strokeStyle(C_MINT, 5f);
            pStroke.setAlpha((int) (175f + 70f * (1f - a)));
            c.drawArc(tmpRect, 90f - gap, gap * 2f, false, pStroke);
            c.drawArc(tmpRect, 270f - gap, gap * 2f, false, pStroke);
            for (int i = 0; i < 3; i++) {
                float y = rr + 32f + i * 36f;
                pStroke.setAlpha(220 - i * 52);
                c.drawLine(-16f, y, 0f, y + 13f, pStroke);
                c.drawLine(16f, y, 0f, y + 13f, pStroke);
            }
            c.restore();
            strokeReset();
        }

        // Nexus фазы 2–3: сменная решётка (2 или 3 колонки с безопасными разрывами).
        if (bossGridTelegraphTimer > 0f) {
            float a = 0.55f + 0.45f * (float) Math.sin(time * 22f);
            float half = bossGridColumnHalf();
            float emitterY = bossStopY() - 18f;
            int cols = bossGridColumnCount();
            for (int i = 0; i < cols; i++) {
                float x = bossGridColumnX(i);
                drawPrismLens(c, x, emitterY, 16f, C_VIOLET);
                pFill.setColor(withAlpha(C_VIOLET, (int) (48f * a)));
                c.drawRect(x - half, emitterY, x + half, worldH, pFill);
                strokeStyle(C_VIOLET, 3f);
                pStroke.setAlpha((int) (190f * a));
                c.drawLine(x - half, emitterY, x - half, worldH, pStroke);
                c.drawLine(x + half, emitterY, x + half, worldH, pStroke);
                strokeReset();
            }
        }

        // Striker: предупреждение о световых барьерах с пилонами сверху.
        if (bossBarrierWarnTimer > 0f) {
            float a = 0.72f + 0.28f * (float) Math.sin(time * 18f);
            float half = bossBarrierHalf();
            float top = bossStopY() - 18f;
            for (int i = 0; i < 2; i++) {
                float x = (i == 0) ? bossBarrierX1 : bossBarrierX2;
                drawPrismLens(c, x, top, 15f, C_GOLD);
                pFill.setColor(withAlpha(C_GOLD, (int) (36f * a)));
                c.drawRect(x - half, top, x + half, worldH, pFill);
                strokeStyle(C_GOLD, 3f);
                pStroke.setAlpha((int) (195f * a));
                c.drawLine(x - half, top, x - half, worldH, pStroke);
                c.drawLine(x + half, top, x + half, worldH, pStroke);
                strokeReset();
            }
        }

        // Nexus: две орбитальные дроны-турели с направленным стволом и прицельным импульсом.
        if (boss != null && bossSys.state == BossSystem.FIGHT
                && bossSys.kind == BOSS_KIND_NEXUS) {
            boolean charging = bossTurretTimer <= BossRules.TURRET_LOCK;
            float aimX = charging ? turretTargetX : px;
            float aimY = charging ? turretTargetY : py;
            if (charging) {
                float r = PLAYER_R + 14f + 75f * bossTurretTimer;
                tmpRect.set(aimX - r, aimY - r, aimX + r, aimY + r);
                strokeStyle(C_MAGENTA, 5f);
                for (int k = 0; k < 4; k++) {
                    c.drawArc(tmpRect, time * 90f + k * 90f, 54f, false, pStroke);
                }
                strokeReset();
            }
            for (int i = 0; i < 2; i++) {
                float rad = (float) Math.toRadians(bossTurretAngle + i * 180f);
                float tx = boss.x + (float) Math.cos(rad) * boss.r * 1.35f;
                float ty = boss.y + (float) Math.sin(rad) * boss.r * 0.95f;
                float aimAng = (float) Math.atan2(aimY - ty, aimX - tx);
                drawGlow(c, tx, ty, 42f, charging ? C_MAGENTA : C_VIOLET, charging ? 210 : 150);

                if (charging) {
                    strokeStyle(0x88FF4FD8, 2f);
                    c.drawLine(tx, ty, aimX, aimY, pStroke);
                    strokeReset();
                }
                float sightLen = charging ? 110f : 65f;
                strokeStyle(charging ? C_MAGENTA : C_VIOLET, charging ? 3f : 2f);
                pStroke.setAlpha(charging ? 200 : 110);
                c.drawLine(tx, ty, tx + (float) Math.cos(aimAng) * sightLen,
                        ty + (float) Math.sin(aimAng) * sightLen, pStroke);
                strokeReset();

                drawHex(c, tx, ty, 15f, bossTurretAngle * 2f + i * 30f, C_VIOLET);
                pFill.setColor(charging ? C_GOLD : 0xFFFFFFFF);
                c.drawCircle(tx, ty, 5f, pFill);
            }
        }
    }

    void drawPrismLens(Canvas c, float x, float y, float r, int color) {
        drawGlow(c, x, y, r * 3.2f, color, 175);
        hexPath.reset();
        hexPath.moveTo(x, y - r);
        hexPath.lineTo(x + r * 0.8f, y);
        hexPath.lineTo(x, y + r);
        hexPath.lineTo(x - r * 0.8f, y);
        hexPath.close();
        pFill.setColor(withAlpha(color, 180));
        c.drawPath(hexPath, pFill);
        strokeStyle(0xFFFFFFFF, 2.2f);
        c.drawPath(hexPath, pStroke);
        strokeReset();
    }

    void drawBossTelegraphPool(Canvas c) {
        for (int i = 0; i < bossTelegraphs.size(); i++) {
            BossTelegraph t = bossTelegraphs.get(i);
            float a = clamp(t.life / Math.max(0.01f, t.maxLife), 0f, 1f);
            if (t.type == BossTelegraph.LASER) {
                strokeStyle(C_CYAN, 2f);
                pStroke.setAlpha((int) (100f * a));
                for (float y = t.y; y < worldH; y += 34f) {
                    c.drawLine(t.x, y, t.x, Math.min(worldH, y + 16f), pStroke);
                }
                strokeReset();
            } else if (t.type == BossTelegraph.DASH) {
                strokeStyle(C_ORANGE, 2f);
                pStroke.setAlpha((int) (100f * a));
                c.drawRect(t.x - t.size / 2f, t.y, t.x + t.size / 2f, worldH, pStroke);
                strokeReset();
            } else if (t.type == BossTelegraph.GRID) {
                strokeStyle(C_VIOLET, 2f);
                pStroke.setAlpha((int) (90f * a));
                int cols = bossGridColumnCount();
                for (int col = 0; col < cols; col++) {
                    float x = bossGridColumnX(col);
                    c.drawLine(x - t.size, t.y, x - t.size, worldH, pStroke);
                    c.drawLine(x + t.size, t.y, x + t.size, worldH, pStroke);
                }
                strokeReset();
            }
        }
    }

    void drawBossLaser(Canvas c) {
        if (bossLaserFireTimer > 0f) {
            Obs laserBoss = findBossObs();
            float ox = laserBoss != null ? laserBoss.x : bossLaserX;
            if (bossSys.kind == BOSS_KIND_PRISM && bossSys.phase == BossSpec.PHASE_THREE) {
                drawLaserBeam(c, ox, bossLaserY, bossLaserAngle);
            } else if (bossLaserDual) {
                if (laserBoss != null) {
                    strokeStyle(withAlpha(C_MAGENTA, 180), 3f);
                    c.drawLine(laserBoss.x, laserBoss.y, bossLaserX, bossLaserY, pStroke);
                    c.drawLine(laserBoss.x, laserBoss.y, bossLaserX2, bossLaserY, pStroke);
                    strokeReset();
                }
                drawPrismLens(c, bossLaserX, bossLaserY, 20f, C_CYAN);
                drawPrismLens(c, bossLaserX2, bossLaserY, 20f, C_CYAN);
                drawLaserBeam(c, bossLaserX, bossLaserY, 90f);
                drawLaserBeam(c, bossLaserX2, bossLaserY, 90f);
            } else {
                drawLaserBeam(c, ox, bossLaserY, bossLaserAngle);
            }
        }

        // Nexus: орбитальная лазерная решётка со сменной схемой колонок.
        if (bossGridFireTimer > 0f) {
            float a = clamp(bossGridFireTimer / 0.48f, 0.35f, 1f);
            float half = bossGridColumnHalf();
            float top = bossStopY() - 18f;
            int cols = bossGridColumnCount();
            for (int i = 0; i < cols; i++) {
                float x = bossGridColumnX(i);
                drawPrismLens(c, x, top, 18f, C_VIOLET);
                pFill.setColor(withAlpha(C_VIOLET, (int) (185f * a)));
                c.drawRect(x - half, top, x + half, worldH, pFill);
                pFill.setColor(withAlpha(0xFFFFFFFF, (int) (240f * a)));
                c.drawRect(x - half * 0.35f, top, x + half * 0.35f, worldH, pFill);

                strokeStyle(0xFFFFFFFF, 2.5f);
                pStroke.setAlpha((int) (220f * a));
                c.drawLine(x - half, top, x - half, worldH, pStroke);
                c.drawLine(x + half, top, x + half, worldH, pStroke);
                strokeReset();
            }
        }

        // Striker: активные световые барьеры с пилонами.
        if (bossBarrierFireTimer > 0f) {
            float a = clamp(bossBarrierFireTimer / 0.9f, 0.45f, 1f);
            float half = bossBarrierHalf();
            float top = bossStopY() - 18f;
            for (int i = 0; i < 2; i++) {
                float x = (i == 0) ? bossBarrierX1 : bossBarrierX2;
                drawPrismLens(c, x, top, 18f, C_GOLD);
                pFill.setColor(withAlpha(C_GOLD, (int) (150f * a)));
                c.drawRect(x - half, top, x + half, worldH, pFill);
                pFill.setColor(withAlpha(0xFFFFFFFF, (int) (230f * a)));
                c.drawRect(x - half * 0.4f, top, x + half * 0.4f, worldH, pFill);

                strokeStyle(C_GOLD, 2f);
                pStroke.setAlpha((int) (200f * a));
                c.drawLine(x - half, top, x - half, worldH, pStroke);
                c.drawLine(x + half, top, x + half, worldH, pStroke);
                strokeReset();
            }
        }
    }

    /** Мощный лазерный луч с дульным свечением, ореолом и белым плазменным ядром. */
    void drawLaserBeam(Canvas c, float x, float y, float angleDeg) {
        float laserW = bossLaserWidth * 2f;
        float end = y + worldH + W;
        c.save();
        c.rotate(angleDeg - 90f, x, y);
        if (bossSys.kind == BOSS_KIND_PRISM) {
            // Спектральное расщепление луча Призмы (хроматическая дисперсия)
            pFill.setColor(0x35FF4FD8);
            c.drawRect(x - laserW * 2.2f, y, x + laserW * 2.2f, end, pFill);
            pFill.setColor(0x455FF3FF);
            c.drawRect(x - laserW * 1.5f, y, x + laserW * 1.5f, end, pFill);
            pFill.setColor(0x70FFD75E);
            c.drawRect(x - laserW * 0.9f, y, x + laserW * 0.9f, end, pFill);
            pFill.setColor(0xFFFFFFFF);
            c.drawRect(x - laserW * 0.40f, y, x + laserW * 0.40f, end, pFill);
            strokeStyle(0xFFFFFFFF, 2f);
            pStroke.setAlpha(180);
            c.drawCircle(x, y + 25f, 32f, pStroke);
            c.drawCircle(x, y + 60f, 48f, pStroke);
            strokeReset();
        } else {
            pFill.setColor(0x385FF3FF);
            c.drawRect(x - laserW * 1.8f, y, x + laserW * 1.8f, end, pFill);
            pFill.setColor(C_CYAN);
            c.drawRect(x - laserW, y, x + laserW, end, pFill);
            pFill.setColor(0xFFFFFFFF);
            c.drawRect(x - laserW * 0.45f, y, x + laserW * 0.45f, end, pFill);
        }
        c.restore();

        // Дульная вспышка в точке излучения
        drawGlow(c, x, y, 85f, (bossSys.kind == BOSS_KIND_PRISM) ? C_MAGENTA : C_CYAN, 220);
        pFill.setColor(0xFFFFFFFF);
        c.drawCircle(x, y, 18f, pFill);
    }

    void drawBossConduits(Canvas c) {
        if (bossConduits.isEmpty()) {
            return;
        }

        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setStrokeWidth(3f);
        pStroke.setColor(0x665FF3FF);
        for (int i = 0; i < bossConduits.size() - 1; i++) {
            BossConduit c1 = bossConduits.get(i);
            BossConduit c2 = bossConduits.get(i + 1);
            if (!c1.active && !c2.active) {
                c.drawLine(c1.x, c1.y, c2.x, c2.y, pStroke);
            }
        }
        strokeReset();

        for (int i = 0; i < bossConduits.size(); i++) {
            BossConduit con = bossConduits.get(i);
            float s = con.appearAnim * (1f + 0.08f * (float) Math.sin(con.pulse));
            float r = con.r * s;

            if (con.active) {
                drawGlow(c, con.x, con.y, r * 1.8f, C_MINT, 95);
                strokeStyle(withAlpha(C_MINT, 150), 2.5f);
                c.drawCircle(con.x, con.y, r * 0.48f, pStroke);
                strokeReset();
                pFill.setColor(0x997CF9D0);
                c.drawCircle(con.x, con.y, r * 0.22f, pFill);
            } else {
                boolean isNextChain = (con.index == bossConduitExpected);
                int col = isNextChain ? C_GOLD : C_CYAN;
                drawGlow(c, con.x, con.y, r * 3.0f, col, isNextChain ? 165 : 125);
                pFill.setColor(withAlpha(col, 38));
                c.drawCircle(con.x, con.y, r, pFill);
                strokeStyle(col, isNextChain ? 4.2f : 3.2f);
                c.drawCircle(con.x, con.y, r, pStroke);
                strokeReset();

                if (isNextChain) {
                    float chainPulse = 1.18f + 0.14f * (float) Math.sin(time * 8f);
                    strokeStyle(withAlpha(C_GOLD, 160), 2f);
                    c.drawCircle(con.x, con.y, r * chainPulse, pStroke);
                    strokeReset();
                }

                hexPath.reset();
                hexPath.moveTo(con.x, con.y - r * 0.55f);
                hexPath.lineTo(con.x + r * 0.55f, con.y);
                hexPath.lineTo(con.x, con.y + r * 0.55f);
                hexPath.lineTo(con.x - r * 0.55f, con.y);
                hexPath.close();
                pFill.setColor(0xFFFFFFFF);
                c.drawPath(hexPath, pFill);

                textC(c, String.valueOf(i + 1), con.x, con.y, 22f, UI_ON_ACCENT, tfBlack, Paint.Align.CENTER);

                if (con.life > 0f) {
                    float lifeRatio = clamp(con.life / BossRules.CONDUIT_LIFETIME_MAX, 0f, 1f);
                    strokeStyle(withAlpha(col, (int) (80f + 130f * lifeRatio)), 2.5f);
                    tmpRect.set(con.x - r * 1.28f, con.y - r * 1.28f,
                            con.x + r * 1.28f, con.y + r * 1.28f);
                    c.drawArc(tmpRect, -90f, 360f * lifeRatio, false, pStroke);
                    strokeReset();
                }
            }
        }

        if (conduitArcTimer > 0f) {
            float progress = clamp(conduitArcTimer / 0.45f, 0f, 1f);
            float targetX = W / 2f;
            float targetY = bossStopY();
            for (int i = 0; i < obstacles.size(); i++) {
                if (obstacles.get(i).boss) {
                    targetX = obstacles.get(i).x;
                    targetY = obstacles.get(i).y;
                    break;
                }
            }
            float midX1 = conduitArcX + (targetX - conduitArcX) * 0.33f + (float) Math.sin(time * 65f) * 34f;
            float midY1 = conduitArcY + (targetY - conduitArcY) * 0.33f;
            float midX2 = conduitArcX + (targetX - conduitArcX) * 0.66f - (float) Math.cos(time * 55f) * 34f;
            float midY2 = conduitArcY + (targetY - conduitArcY) * 0.66f;
            strokeStyle(withAlpha(C_GOLD, (int) (220f * progress)), 14f * progress);
            c.drawLine(conduitArcX, conduitArcY, midX1, midY1, pStroke);
            c.drawLine(midX1, midY1, midX2, midY2, pStroke);
            c.drawLine(midX2, midY2, targetX, targetY, pStroke);
            strokeStyle(0xFFFFFFFF, 5.5f * progress);
            pStroke.setAlpha((int) (245f * progress));
            c.drawLine(conduitArcX, conduitArcY, midX1, midY1, pStroke);
            c.drawLine(midX1, midY1, midX2, midY2, pStroke);
            c.drawLine(midX2, midY2, targetX, targetY, pStroke);
            strokeReset();
        }
    }

    void drawBossBullets(Canvas c) {
        for (int i = 0; i < bossBullets.size(); i++) {
            BossBullet b = bossBullets.get(i);
            if (b.reflected) {
                drawGlow(c, b.x, b.y, b.r * 4.5f, C_MINT, 190);
                pFill.setColor(C_MINT);
                c.drawCircle(b.x, b.y, b.r, pFill);
                pFill.setColor(0xFFFFFFFF);
                c.drawCircle(b.x, b.y, b.r * 0.5f, pFill);
            } else if (b.kind == BULLET_REFLECTABLE) {
                float pulse = 0.88f + 0.12f * (float) Math.sin(time * 8f);
                drawGlow(c, b.x, b.y, b.r * 4.6f * pulse, C_GOLD, 220);

                // Чёткое внешнее кольцо зоны отражения, чтобы игрок видел дистанцию парирования
                strokeStyle(withAlpha(C_GOLD, 70), 2.5f);
                float reflectR = b.r + PLAYER_R + BossRules.REFLECT_MARGIN;
                tmpRect.set(b.x - reflectR, b.y - reflectR, b.x + reflectR, b.y + reflectR);
                for (int k = 0; k < 4; k++) {
                    c.drawArc(tmpRect, 22f + k * 90f, 46f, false, pStroke);
                }

                // Кольцо парирования с 4 рисками
                c.save();
                c.translate(b.x, b.y);
                c.rotate(time * 120f);
                strokeStyle(C_GOLD, 3f);
                c.drawCircle(0f, 0f, b.r * 1.38f, pStroke);
                for (int k = 0; k < 4; k++) {
                    float rAng = (float) Math.toRadians(k * 90f);
                    c.drawLine((float) Math.cos(rAng) * b.r * 1.15f, (float) Math.sin(rAng) * b.r * 1.15f,
                            (float) Math.cos(rAng) * b.r * 1.58f, (float) Math.sin(rAng) * b.r * 1.58f, pStroke);
                }
                strokeReset();
                c.restore();

                pFill.setColor(C_GOLD);
                c.drawCircle(b.x, b.y, b.r, pFill);
                pFill.setColor(0xFFFFFFFF);
                c.drawCircle(b.x, b.y, b.r * 0.48f, pFill);

                // Текстовый бейдж [ОТРАЗИ]
                if (bossSys.kind != BOSS_KIND_STRIKER || (b.timer > 0.32f && b.vy < 300f)) {
                    float labelX = clamp(b.x, 62f, W - 62f);
                    textC(c, sPickupReflect, labelX, b.y - b.r * 2.2f, 18f, C_GOLD, tfDisplayBold, Paint.Align.CENTER);
                }
            } else if (b.kind == BULLET_SPIRAL) {
                drawGlow(c, b.x, b.y, b.r * 3.2f, b.color, 150);
                pFill.setColor(b.color);
                c.drawCircle(b.x, b.y, b.r, pFill);
                pFill.setColor(0xFFFFFFFF);
                c.drawCircle(b.x, b.y, b.r * 0.35f, pFill);
            } else if (b.kind == BULLET_MINE) {
                float pulse = 0.75f + 0.25f * (float) Math.sin(time * 9f + b.timer * 4f);
                drawGlow(c, b.x, b.y, b.r * 3.4f * pulse, C_VIOLET, 160);
                if (b.timer > 0.55f) {
                    strokeStyle(withAlpha(C_VIOLET, (int) (45f + 35f * pulse)), 2f);
                    c.drawCircle(b.x, b.y, 150f, pStroke);
                    strokeReset();
                }
                c.save();
                c.rotate(b.timer * 90f, b.x, b.y);
                hexPath.reset();
                hexPath.moveTo(b.x, b.y - b.r);
                hexPath.lineTo(b.x + b.r, b.y);
                hexPath.lineTo(b.x, b.y + b.r);
                hexPath.lineTo(b.x - b.r, b.y);
                hexPath.close();
                pFill.setColor(C_VIOLET);
                c.drawPath(hexPath, pFill);
                strokeStyle(0xFFFFFFFF, 2.5f);
                pStroke.setAlpha(210);
                c.drawPath(hexPath, pStroke);
                strokeReset();
                c.restore();
                pFill.setColor(0xFFFFFFFF);
                c.drawCircle(b.x, b.y, b.r * 0.22f, pFill);
            } else if (bossSys.kind == BOSS_KIND_PRISM) {
                // Кристаллический граненый осколок Призмы с преломлением света
                drawGlow(c, b.x, b.y, b.r * 3.6f, b.color, 160);
                c.save();
                c.translate(b.x, b.y);
                float flightAngle = (float) Math.toDegrees(Math.atan2(b.vy, b.vx)) + 90f;
                c.rotate(flightAngle);
                hexPath.reset();
                hexPath.moveTo(0f, -b.r * 1.3f);
                hexPath.lineTo(b.r * 0.65f, 0f);
                hexPath.lineTo(0f, b.r * 1.1f);
                hexPath.lineTo(-b.r * 0.65f, 0f);
                hexPath.close();
                pFill.setColor(b.color);
                c.drawPath(hexPath, pFill);
                strokeStyle(0xFFFFFFFF, 2f);
                c.drawPath(hexPath, pStroke);
                strokeReset();
                pFill.setColor(0xFFFFFFFF);
                c.drawCircle(0f, 0f, b.r * 0.3f, pFill);
                c.restore();
            } else {
                drawGlow(c, b.x, b.y, b.r * 3.8f, b.color, 145);
                pFill.setColor(b.color);
                c.drawCircle(b.x, b.y, b.r, pFill);
                pFill.setColor(0xFFFFFFFF);
                c.drawCircle(b.x - b.r * 0.25f, b.y - b.r * 0.25f, b.r * 0.28f, pFill);
            }
        }
    }

    void drawEssenceHarvest(Canvas c) {
        if (bossSys.deathSubPhase < 2) {
            return;
        }

        for (int i = 0; i < essenceOrbs.size(); i++) {
            EssenceOrb orb = essenceOrbs.get(i);
            if (orb.absorbed) continue;
            drawGlow(c, orb.x, orb.y, orb.r * 4.0f, orb.color, 190);
            pFill.setColor(orb.color);
            c.drawCircle(orb.x, orb.y, orb.r, pFill);
            pFill.setColor(0xFFFFFFFF);
            c.drawCircle(orb.x, orb.y, orb.r * 0.45f, pFill);
        }

        if (playerAbsorptionPulse > 0.01f) {
            float waveR = PLAYER_R + (1f - playerAbsorptionPulse) * 140f;
            strokeStyle(C_GOLD, 6f * playerAbsorptionPulse);
            pStroke.setAlpha((int) (220f * playerAbsorptionPulse));
            c.drawCircle(px, py, waveR, pStroke);

            strokeStyle(C_CYAN, 3.5f * playerAbsorptionPulse);
            pStroke.setAlpha((int) (180f * playerAbsorptionPulse));
            c.drawCircle(px, py, waveR * 0.7f, pStroke);
            strokeReset();
        }

        if (bossSys.state == BossSystem.REWARD) {
            float midY = worldH * 0.38f;
            textGlow(c, sBossEssenceHarvested, W / 2f, midY, 46f,
                    0xFFFFFFFF, 0xFFFFD75E, tfDisplay);

            textGlow(c, bossRollupScoreText, W / 2f, midY + 68f, 62f,
                    C_GOLD, 0xAAFFD75E, tfDisplayBold);
        }
    }

    void drawParticles(Canvas c) {
        for (int i = 0; i < particles.size(); i++) {
            Particle p = particles.get(i);
            float lr = clamp(p.life / p.maxLife, 0f, 1f);
            int baseA = Color.alpha(p.color);
            int alpha = (int) (baseA * lr);
            if (p.style == 1) {
                // Расширяющееся кольцо-импульс
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(p.color);
                pStroke.setAlpha(alpha);
                pStroke.setStrokeWidth(3.5f * lr);
                float curR = p.size * (0.8f + (1f - lr) * 2.2f);
                c.drawCircle(p.x, p.y, curR, pStroke);
                pStroke.setStyle(Paint.Style.FILL);
            } else if (p.style == 2) {
                // Искрящийся штрих-след
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(p.color);
                pStroke.setAlpha(alpha);
                pStroke.setStrokeWidth(2.8f * lr);
                c.drawLine(p.x, p.y, p.x - p.vx * 0.05f, p.y - p.vy * 0.05f, pStroke);
                pStroke.setStyle(Paint.Style.FILL);
            } else if (p.style == 3) {
                // Мягкое полупрозрачное эхо
                pFill.setColor(p.color);
                pFill.setAlpha((int) (alpha * 0.45f));
                c.drawCircle(p.x, p.y, p.size * (0.85f + 0.15f * lr), pFill);
            } else if (p.style == 4) {
                // Ударная волна взрыва заданного конечного радиуса
                float prog = 1f - lr;
                float curR = p.size * (0.20f + 0.80f * prog);
                strokeStyle(withAlpha(p.color, alpha), 7f * lr);
                c.drawCircle(p.x, p.y, curR, pStroke);
                strokeStyle(withAlpha(0xFFFFFFFF, (int) (alpha * 0.8f)), 2.5f * lr);
                c.drawCircle(p.x, p.y, curR * 0.88f, pStroke);
                strokeReset();
            } else {
                pFill.setColor(p.color);
                pFill.setAlpha(alpha);
                c.drawCircle(p.x, p.y, p.size * (0.4f + 0.6f * lr), pFill);
            }
        }
    }

    /** Общий рендер ядра и декоративного узора скина сферы для игры и витрины. */
    void drawSphereStyle(Canvas c, float x, float y, float r, int si, float a) {
        int outer = SPHERE_OUTER[si];
        int inner = SPHERE_INNER[si];
        float sc = r / PLAYER_R;

        strokeStyle(outer, 3f * sc);
        pStroke.setAlpha((int) (110f * a));
        c.drawCircle(x, y, r + 8f * sc, pStroke);
        strokeReset();

        pFill.setColor(outer);
        pFill.setAlpha((int) (255f * a));
        c.drawCircle(x, y, r, pFill);

        pFill.setColor(inner);
        pFill.setAlpha((int) (255f * a));
        c.drawCircle(x, y, r * 0.65f, pFill);

        pFill.setColor(0xFFFFFFFF);
        pFill.setAlpha((int) (255f * a));
        c.drawCircle(x, y, r * 0.28f, pFill);

        pStroke.setStyle(Paint.Style.STROKE);
        switch (si) {
            case 0: {
                float rAngle = time * 85f;
                strokeStyle(outer, 2.5f * sc);
                pStroke.setAlpha((int) (140f * a));
                c.save();
                c.rotate(rAngle, x, y);
                tmpRect.set(x - r - 12f * sc, y - r * 0.5f, x + r + 12f * sc, y + r * 0.5f);
                c.drawOval(tmpRect, pStroke);
                c.rotate(90f, x, y);
                c.drawOval(tmpRect, pStroke);
                c.restore();
                strokeReset();
                pFill.setColor(0xFFFFFFFF);
                pFill.setAlpha((int) (255f * a));
                for (int k = 0; k < 2; k++) {
                    double ang = Math.toRadians(rAngle + k * 180f);
                    c.drawCircle(x + (float) Math.cos(ang) * (r + 12f * sc),
                            y + (float) Math.sin(ang) * (r * 0.5f), 3.5f * sc, pFill);
                }
                break;
            }
            case 1: {
                float rot = time * 45f;
                hexPath.reset();
                for (int k = 0; k < 6; k++) {
                    double ang = Math.toRadians(rot + k * 60f);
                    float hx = x + (float) Math.cos(ang) * (r + 14f * sc);
                    float hy = y + (float) Math.sin(ang) * (r + 14f * sc);
                    if (k == 0) hexPath.moveTo(hx, hy);
                    else hexPath.lineTo(hx, hy);
                }
                hexPath.close();
                strokeStyle(outer, 3.5f * sc);
                pStroke.setAlpha((int) (180f * a));
                c.drawPath(hexPath, pStroke);
                strokeReset();
                break;
            }
            case 2: {
                float rot = time * 30f;
                strokeStyle(outer, 2.5f * sc);
                pStroke.setAlpha((int) (170f * a));
                for (int k = 0; k < 8; k++) {
                    double ang = Math.toRadians(rot + k * 45f);
                    float ca = (float) Math.cos(ang);
                    float sa = (float) Math.sin(ang);
                    float tip = r + (16f + (k % 2 == 0 ? 8f : 2f)) * sc;
                    c.drawLine(x + ca * (r + 4f * sc), y + sa * (r + 4f * sc),
                            x + ca * tip, y + sa * tip, pStroke);
                }
                strokeReset();
                break;
            }
            case 3: {
                float rot = -time * 70f;
                strokeStyle(outer, 3.5f * sc);
                pStroke.setAlpha((int) (190f * a));
                for (int k = 0; k < 6; k++) {
                    double ang = Math.toRadians(rot + k * 60f);
                    float ca = (float) Math.cos(ang);
                    float sa = (float) Math.sin(ang);
                    c.drawLine(x + ca * (r + 3f * sc), y + sa * (r + 3f * sc),
                            x + ca * (r + 16f * sc), y + sa * (r + 16f * sc), pStroke);
                }
                strokeReset();
                break;
            }
            case 4: {
                float rot = time * 110f;
                strokeStyle(outer, 3f * sc);
                pStroke.setAlpha((int) (180f * a));
                tmpRect.set(x - r - 15f * sc, y - r - 15f * sc, x + r + 15f * sc, y + r + 15f * sc);
                c.drawArc(tmpRect, rot, 70f, false, pStroke);
                c.drawArc(tmpRect, rot + 180f, 70f, false, pStroke);
                strokeReset();
                break;
            }
            case 5: {
                float wave1 = 0.5f + 0.5f * (float) Math.sin(time * 3f);
                float wave2 = 0.5f + 0.5f * (float) Math.sin(time * 3f + 1.5f);
                strokeStyle(0x66FFFFFF, 2.5f * sc);
                pStroke.setAlpha((int) (102f * a));
                c.drawCircle(x, y, r + (10f + 8f * wave1) * sc, pStroke);
                strokeStyle(0x33A4D8FF, 2f * sc);
                pStroke.setAlpha((int) (51f * a));
                c.drawCircle(x, y, r + (16f + 12f * wave2) * sc, pStroke);
                strokeReset();
                break;
            }
            case 6: {
                float pulse = 0.8f + 0.2f * (float) Math.sin(time * 4f);
                strokeStyle(0xFFFF9E4F, 4f * sc);
                pStroke.setAlpha((int) (190f * a));
                c.drawCircle(x, y, r + (12f + 3f * pulse) * sc, pStroke);
                strokeStyle(0xFFFF4F4F, 2.5f * sc);
                pStroke.setAlpha((int) (130f * a));
                c.drawCircle(x, y, r + (20f + 5f * pulse) * sc, pStroke);
                strokeReset();
                break;
            }
            case 7: {
                float rot = time * 50f;
                strokeStyle(outer, 2.5f * sc);
                pStroke.setAlpha((int) (170f * a));
                c.drawCircle(x, y, r + 14f * sc, pStroke);
                strokeReset();
                pFill.setColor(0xFFFFFFFF);
                pFill.setAlpha((int) (255f * a));
                for (int k = 0; k < 4; k++) {
                    double ang = Math.toRadians(rot + k * 90f);
                    c.drawCircle(x + (float) Math.cos(ang) * (r + 14f * sc),
                            y + (float) Math.sin(ang) * (r + 14f * sc), 3f * sc, pFill);
                }
                break;
            }
        }
        pStroke.setStyle(Paint.Style.FILL);
    }

    void drawPlayer(Canvas c, float x, float y) {
        float a = 1f;
        if (invuln > 0f && state == ST_PLAY) {
            a = ((int) (invuln * 14f) % 2 == 0) ? 0.3f : 1f;
        }
        if (phaseTimer > 0f && state == ST_PLAY) {
            a *= 0.65f;
        }

        int si = clamp(progress.sphereSkin, 0, Progress.SPHERE_COUNT - 1);
        int outer = SPHERE_OUTER[si];
        int inner = SPHERE_INNER[si];

        // Визуализация активных бонусов на сфере
        if (state == ST_PLAY) {
            if (magnetTimer > 0f) {
                float mProg = (time * 1.4f) % 1f;
                float mR = PLAYER_R + (1f - mProg) * 78f;
                strokeStyle(withAlpha(C_MAGENTA, (int) (160f * mProg)), 2.8f);
                c.drawCircle(x, y, mR, pStroke);
                strokeReset();
            }
            if (phaseTimer > 0f) {
                float pPulse = 0.6f + 0.4f * (float) Math.sin(time * 12f);
                drawGlow(c, x, y, 220f, C_VIOLET, (int) (130f * pPulse));
                strokeStyle(withAlpha(C_VIOLET, (int) (200f * pPulse)), 3.2f);
                tmpRect.set(x - PLAYER_R - 18f, y - PLAYER_R - 18f,
                        x + PLAYER_R + 18f, y + PLAYER_R + 18f);
                c.drawArc(tmpRect, time * 180f, 110f, false, pStroke);
                c.drawArc(tmpRect, time * 180f + 180f, 110f, false, pStroke);
                strokeReset();
            }
            if (doubleTimer > 0f) {
                float dPulse = 0.65f + 0.35f * (float) Math.sin(time * 9f);
                strokeStyle(withAlpha(C_GOLD, (int) (190f * dPulse)), 2.8f);
                c.drawCircle(x, y, PLAYER_R + 18f, pStroke);
                strokeReset();
                pFill.setColor(C_GOLD);
                for (int k = 0; k < 4; k++) {
                    double ang = Math.toRadians(time * 150f + k * 90f);
                    c.drawCircle(x + (float) Math.cos(ang) * (PLAYER_R + 18f),
                            y + (float) Math.sin(ang) * (PLAYER_R + 18f), 4f, pFill);
                }
            }
        }


        drawGlow(c, x, y, 260f, outer, (int) (165f * a));
        drawSphereStyle(c, x, y, PLAYER_R, si, a);

        if (shieldCharges > 0) {
            float pulse = 0.65f + 0.35f * (float) Math.sin(time * 5.5f);
            pStroke.setStyle(Paint.Style.STROKE);
            pStroke.setColor(C_MINT);
            pStroke.setAlpha((int) (185f * pulse));
            pStroke.setStrokeWidth(4f);
            c.drawCircle(x, y, PLAYER_R + 23f + 3f * pulse, pStroke);
            pStroke.setColor(0xFFFFFFFF);
            pStroke.setAlpha((int) (90f * pulse));
            pStroke.setStrokeWidth(1.6f);
            c.drawCircle(x, y, PLAYER_R + 31f, pStroke);
            if (shieldCharges > 1) {
                pStroke.setColor(C_CYAN);
                pStroke.setAlpha((int) (150f * pulse));
                pStroke.setStrokeWidth(2.2f);
                c.drawCircle(x, y, PLAYER_R + 39f, pStroke);
            }
            pStroke.setStyle(Paint.Style.FILL);
            int motes = shieldCharges > 1 ? 8 : 4;
            for (int i = 0; i < motes; i++) {
                double ang = Math.toRadians(time * (shieldCharges > 1 ? -120f : 90f) + i * (360f / motes));
                pFill.setColor(i % 2 == 0 ? C_MINT : C_CYAN);
                pFill.setAlpha(210);
                float dist = shieldCharges > 1 ? (PLAYER_R + 33f) : (PLAYER_R + 27f);
                c.drawCircle(x + (float) Math.cos(ang) * dist,
                        y + (float) Math.sin(ang) * dist, 3.4f, pFill);
            }
        }
    }

    void drawObs(Canvas c, Obs o) {
        if (!o.boss && o.warnTimer > 0f && o.y < 250f) {
            float a = clamp((250f - o.y) / 100f, 0f, 1f) * Math.min(1f, o.warnTimer * 8f);
            float wy = insetTop + 316f;
            pStroke.setStyle(Paint.Style.STROKE);
            pStroke.setColor(o.color);
            pStroke.setAlpha((int) (220f * a));
            pStroke.setStrokeWidth(4f);
            c.drawLine(o.x, wy - 25f, o.x, wy + 18f, pStroke);
            c.drawLine(o.x, wy + 18f, o.x - 10f, wy + 4f, pStroke);
            c.drawLine(o.x, wy + 18f, o.x + 10f, wy + 4f, pStroke);
            pStroke.setStyle(Paint.Style.FILL);
        }
        if (o.boss) {
            float bx = o.x + bossWobble;
            float by = o.y;
            float pulse = 0.88f + 0.12f * (float) Math.sin(time * 5f);
            boolean hitFlash = o.bounceFlash > 0.25f;
            int bossCol = (bossSys.stun > 0f || hitFlash) ? 0xFFFFFFFF : o.color;

            // 0. ENTER Анимация: голографический сканер посадки
            if (bossSys.state == BossSystem.ENTER) {
                float scanAlpha = 0.5f + 0.5f * (float) Math.sin(time * 16f);
                pFill.setColor(withAlpha(bossCol, (int) (35f * scanAlpha)));
                c.drawRect(bx - o.r * 1.2f, by, bx + o.r * 1.2f, bossStopY() + 80f, pFill);
                strokeStyle(bossCol, 2f);
                pStroke.setAlpha((int) (140f * scanAlpha));
                c.drawLine(bx - o.r * 1.2f, bossStopY(), bx + o.r * 1.2f, bossStopY(), pStroke);
                strokeReset();
            }

            // 0. BREAK Электрические разряды перегрузки по корпусу
            if (bossSys.state == BossSystem.BREAK) {
                drawGlow(c, bx, by, o.r * 4.2f, 0xFFFFFFFF, 220);
                strokeStyle(C_CYAN, 3.5f);
                pStroke.setAlpha(230);
                for (int arc = 0; arc < 4; arc++) {
                    float a1 = (float) Math.toRadians(arc * 90f + time * 300f);
                    float a2 = (float) Math.toRadians(arc * 90f + 45f + time * 300f);
                    float x1 = bx + (float) Math.cos(a1) * o.r * 0.95f;
                    float y1 = by + (float) Math.sin(a1) * o.r * 0.95f;
                    float xMid = bx + (float) Math.cos((a1 + a2) / 2f) * o.r * 1.25f;
                    float yMid = by + (float) Math.sin((a1 + a2) / 2f) * o.r * 1.25f;
                    float x2 = bx + (float) Math.cos(a2) * o.r * 0.95f;
                    float y2 = by + (float) Math.sin(a2) * o.r * 0.95f;
                    c.drawLine(x1, y1, xMid, yMid, pStroke);
                    c.drawLine(xMid, yMid, x2, y2, pStroke);
                }
                strokeReset();
            } else {
                drawGlow(c, bx, by, o.r * 3.8f, bossCol, hitFlash ? 240 : 200);
            }

            drawBossModel(c, bossSys.kind, bx, by, o.r, o.rot, bossCol, pulse,
                    bossSys.phase, bossSys.hp, bossSys.maxHp, true);
            return;
        }
        switch (o.type) {
            case T_GREEN:
                drawObsGreen(c, o);
                break;
            case T_BLUE:
                drawObsBlue(c, o);
                break;
            case T_VIOLET:
                drawObsViolet(c, o);
                break;
            case T_ORANGE:
                drawObsOrange(c, o);
                break;
            case T_RED:
                drawObsRed(c, o);
                break;
            case T_SPLIT:
                drawObsSplit(c, o);
                break;
            case T_MINE:
                drawObsMine(c, o);
                break;
            case T_GRAVITY:
                drawObsGravity(c, o);
                break;
            case T_ARMOR:
            default:
                drawObsArmor(c, o);
                break;
        }
    }

    /** Превью титана для экрана «Правила» (переиспользует общую модель отрисовки). */
    void drawBossPreview(Canvas c, float x, float y, float r, int kind) {
        int col = BOSS_COLORS[kind % BOSS_COLORS.length];
        float pulse = 0.93f + 0.07f * (float) Math.sin(time * 4f + kind);
        drawGlow(c, x, y, r * 3.2f, col, 145);
        drawBossModel(c, kind, x, y, r, time * 42f + kind * 25f, col, pulse, 2, 3, 3, false);
    }

    void drawBossModel(Canvas c, int kind, float bx, float by, float r, float rot,
                       int bossCol, float pulse, int phase, int hp, int maxHp, boolean isLive) {
        switch (kind) {
            case BOSS_KIND_PRISM: {
                float aimIntensity = (isLive && bossLaserAimTimer > 0f)
                        ? clamp(bossLaserAimTimer / 1.1f, 0f, 1f) : 0f;
                float rotSpeed = rot + ((isLive && bossLaserAimTimer > 0f) ? time * 180f : 0f);

                // Орбитальные призматические спутники (2..4 в зависимости от фазы)
                int satCount = Math.min(4, Math.max(2, phase + 1));
                for (int s = 0; s < satCount; s++) {
                    double ang = Math.toRadians(time * 55f + s * (360f / satCount));
                    float sx = bx + (float) Math.cos(ang) * r * 1.32f;
                    float sy = by + (float) Math.sin(ang) * r * 1.05f;
                    float sr = r * 0.16f;
                    hexPath.reset();
                    hexPath.moveTo(sx, sy - sr * 1.3f);
                    hexPath.lineTo(sx + sr, sy);
                    hexPath.lineTo(sx, sy + sr * 1.3f);
                    hexPath.lineTo(sx - sr, sy);
                    hexPath.close();
                    pFill.setColor(withAlpha(s % 2 == 0 ? C_CYAN : C_GOLD, 210));
                    c.drawPath(hexPath, pFill);
                    strokeStyle(0xFFFFFFFF, 1.8f);
                    c.drawPath(hexPath, pStroke);
                    strokeReset();
                }

                // Сходящиеся спектральные лучи накачки кристалла при прицеливании лазера
                if (isLive && bossLaserAimTimer > 0f) {
                    int[] spectralColors = {0xFFFF3366, 0xFFFFB800, 0xFF00E5FF, 0xFFA46BFF};
                    for (int k = 0; k < 4; k++) {
                        strokeStyle(spectralColors[k], 3f);
                        pStroke.setAlpha((int) (210f * (0.4f + 0.6f * (float) Math.sin(time * 28f + k))));
                        float rad = (float) Math.toRadians(k * 90f + rotSpeed);
                        float ox = bx + (float) Math.cos(rad) * r * 1.75f;
                        float oy = by + (float) Math.sin(rad) * r * 1.75f;
                        c.drawLine(ox, oy, bx, by, pStroke);
                        strokeReset();
                    }
                }

                float prismBy = by;
                if (isLive && bossLaserFireTimer > 0f) {
                    prismBy -= 8f * clamp(bossLaserFireTimer / 0.5f, 0f, 1f);
                    drawGlow(c, bx, prismBy, r * 4.5f, 0xFFFFFFFF, 240);
                }

                c.save();
                c.translate(bx, prismBy);
                c.rotate(rotSpeed);

                float rx = r * 0.90f * pulse;
                float ry = r * 1.05f * pulse;
                int[] facetColors = (isLive && bossLaserFireTimer > 0f)
                        ? new int[]{0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF}
                        : new int[]{0xFFFF2A6D, 0xFFFFB703, 0xFF00F0FF, 0xFF7209B7};

                hexPath.reset();
                hexPath.moveTo(0f, 0f);
                hexPath.lineTo(-rx, 0f);
                hexPath.lineTo(0f, -ry);
                hexPath.close();
                pFill.setColor(withAlpha(facetColors[0], 215));
                c.drawPath(hexPath, pFill);

                hexPath.reset();
                hexPath.moveTo(0f, 0f);
                hexPath.lineTo(0f, -ry);
                hexPath.lineTo(rx, 0f);
                hexPath.close();
                pFill.setColor(withAlpha(facetColors[1], 230));
                c.drawPath(hexPath, pFill);

                hexPath.reset();
                hexPath.moveTo(0f, 0f);
                hexPath.lineTo(rx, 0f);
                hexPath.lineTo(0f, ry);
                hexPath.close();
                pFill.setColor(withAlpha(facetColors[2], 220));
                c.drawPath(hexPath, pFill);

                hexPath.reset();
                hexPath.moveTo(0f, 0f);
                hexPath.lineTo(0f, ry);
                hexPath.lineTo(-rx, 0f);
                hexPath.close();
                pFill.setColor(withAlpha(facetColors[3], 200));
                c.drawPath(hexPath, pFill);

                strokeStyle(0xFFFFFFFF, Math.max(1.8f, r * 0.036f));
                c.drawLine(-rx, 0f, 0f, -ry, pStroke);
                c.drawLine(0f, -ry, rx, 0f, pStroke);
                c.drawLine(rx, 0f, 0f, ry, pStroke);
                c.drawLine(0f, ry, -rx, 0f, pStroke);
                c.drawLine(-rx, 0f, rx, 0f, pStroke);
                c.drawLine(0f, -ry, 0f, ry, pStroke);
                strokeReset();

                c.rotate(-rotSpeed * 2.4f);
                float coreR = r * (0.38f + 0.16f * aimIntensity);
                hexPath.reset();
                hexPath.moveTo(0f, -coreR);
                hexPath.lineTo(coreR, 0f);
                hexPath.lineTo(0f, coreR);
                hexPath.lineTo(-coreR, 0f);
                hexPath.close();
                pFill.setColor(0xFFFFFFFF);
                c.drawPath(hexPath, pFill);
                drawGlow(c, 0f, 0f, coreR * 2.8f, C_CYAN, 190);
                c.restore();
                break;
            }

            case BOSS_KIND_VORTEX: {
                // Гравитационная линза и втягивающие кольца
                float ripple = (time * 1.4f) % 1f;
                strokeStyle(withAlpha(C_VIOLET, (int) (130f * ripple)), Math.max(1.5f, r * 0.03f));
                c.drawCircle(bx, by, r * (1.42f - 0.65f * ripple), pStroke);
                strokeReset();

                // Внешний 4-рукавный аккреционный диск
                c.save();
                c.translate(bx, by);
                c.rotate(-time * 125f);
                strokeStyle(0xFFA46BFF, Math.max(2f, r * 0.055f));
                tmpRect.set(-r * 1.12f, -r * 1.12f, r * 1.12f, r * 1.12f);
                for (int a = 0; a < 4; a++) {
                    c.drawArc(tmpRect, a * 90f + 8f, 62f, false, pStroke);
                }
                c.rotate(time * 220f);
                strokeStyle(C_ORANGE, Math.max(1.8f, r * 0.042f));
                tmpRect.set(-r * 0.88f, -r * 0.88f, r * 0.88f, r * 0.88f);
                for (int a = 0; a < 3; a++) {
                    c.drawArc(tmpRect, a * 120f + 15f, 75f, false, pStroke);
                }
                strokeReset();

                // Втягивающиеся искры материи
                pFill.setColor(0xFFFFD75E);
                for (int k = 0; k < 6; k++) {
                    float f = ((time * 0.9f + k / 6f) % 1f);
                    float dist = r * (1.28f - 0.62f * f);
                    double ang = Math.toRadians(time * 160f + k * 60f + f * 90f);
                    pFill.setAlpha((int) (230f * (1f - f * 0.5f)));
                    c.drawCircle((float) Math.cos(ang) * dist, (float) Math.sin(ang) * dist,
                            Math.max(2f, r * 0.045f * (1f - f * 0.4f)), pFill);
                }
                c.restore();

                // Ядро сингулярности и фотонный горизонт событий
                pFill.setColor(0xFF060110);
                c.drawCircle(bx, by, r * 0.66f, pFill);
                strokeStyle(bossCol, Math.max(2.5f, r * 0.065f));
                c.drawCircle(bx, by, r * 0.66f, pStroke);
                strokeStyle(0xFFFFFFFF, Math.max(1.2f, r * 0.022f));
                c.drawCircle(bx, by, r * 0.58f, pStroke);
                strokeReset();

                if (isLive && bossPullPulseTimer > 0f) {
                    float pulseNorm = bossPullPulseTimer / 0.65f;
                    strokeStyle(C_ORANGE, 3.2f);
                    for (int ring = 1; ring <= 3; ring++) {
                        float ringR = r * (0.8f + (ring * 0.75f) * pulseNorm);
                        pStroke.setAlpha((int) (185f * pulseNorm));
                        c.drawCircle(bx, by, ringR, pStroke);
                    }
                    strokeReset();
                }
                break;
            }

            case BOSS_KIND_STRIKER: {
                float strikerBy = by;

                if (isLive && bossDashWarnTimer > 0f) {
                    float windup = 1f - clamp(bossDashWarnTimer / 0.9f, 0f, 1f);
                    strikerBy -= 28f * windup;

                    float plumeH = 38f + 26f * (float) Math.sin(time * 32f);
                    pFill.setColor(withAlpha(C_ORANGE, 215));
                    c.drawCircle(bx - r * 0.42f, strikerBy - r * 0.75f - plumeH * 0.5f, 12f, pFill);
                    c.drawCircle(bx + r * 0.42f, strikerBy - r * 0.75f - plumeH * 0.5f, 12f, pFill);
                    pFill.setColor(0xFFFFFFFF);
                    c.drawCircle(bx - r * 0.42f, strikerBy - r * 0.75f - plumeH * 0.25f, 6f, pFill);
                    c.drawCircle(bx + r * 0.42f, strikerBy - r * 0.75f - plumeH * 0.25f, 6f, pFill);
                }

                if (isLive && bossDashTimer > 0f) {
                    float ghostDy = bossDashImpacted ? 38f : -38f;
                    drawStrikerBody(c, bx, strikerBy + ghostDy, r, withAlpha(bossCol, 95), false);
                    drawStrikerBody(c, bx, strikerBy + ghostDy * 2f, r, withAlpha(bossCol, 45), false);
                }

                drawStrikerBody(c, bx, strikerBy, r, bossCol, true);
                break;
            }

            case BOSS_KIND_NEXUS:
            default: {
                // Внешние орбитальные броневые сегменты: число светящихся щитков = текущее HP!
                int totalSegs = Math.max(3, maxHp);
                float segSpan = 360f / totalSegs;
                float arcPad = 14f;
                c.save();
                c.translate(bx, by);
                c.rotate(-time * 38f);
                tmpRect.set(-r * 1.16f, -r * 1.16f, r * 1.16f, r * 1.16f);
                for (int s = 0; s < totalSegs; s++) {
                    boolean intact = s < hp;
                    strokeStyle(intact ? C_CYAN : 0x33FFFFFF, Math.max(2f, r * (intact ? 0.06f : 0.025f)));
                    c.drawArc(tmpRect, s * segSpan + arcPad * 0.5f, segSpan - arcPad, false, pStroke);
                }
                strokeReset();
                c.restore();

                drawHex(c, bx, by, r * pulse * 0.94f, rot, bossCol);

                // Внутренний вращающийся ротор матрицы
                c.save();
                c.translate(bx, by);
                c.rotate(-rot * 1.5f);
                strokeStyle(withAlpha(0xFFFFFFFF, 190), Math.max(1.8f, r * 0.04f));
                c.drawCircle(0f, 0f, r * 0.56f, pStroke);
                for (int k = 0; k < 4; k++) {
                    double ang = Math.toRadians(k * 90f);
                    c.drawLine((float) Math.cos(ang) * r * 0.44f, (float) Math.sin(ang) * r * 0.44f,
                            (float) Math.cos(ang) * r * 0.68f, (float) Math.sin(ang) * r * 0.68f, pStroke);
                }
                strokeReset();
                c.restore();

                // Центральный кибер-глаз
                float eyeDx = isLive ? clamp((px - bx) / W * 18f, -14f, 14f) : (float) Math.sin(time * 2f) * r * 0.08f;
                float eyeDy = isLive ? clamp((py - by) / worldH * 18f, -14f, 14f) : (float) Math.cos(time * 2.5f) * r * 0.05f;
                pFill.setColor(0xFF140826);
                c.drawCircle(bx + eyeDx * 0.5f, by + eyeDy * 0.5f, r * 0.30f, pFill);
                pFill.setColor(C_RED);
                c.drawCircle(bx + eyeDx, by + eyeDy, r * 0.17f, pFill);
                pFill.setColor(0xFFFFFFFF);
                c.drawCircle(bx + eyeDx - r * 0.04f, by + eyeDy - r * 0.04f, Math.max(2.5f, r * 0.055f), pFill);
                break;
            }
        }
    }

    /** Многослойный корпус Apex Striker: крылья, плазменные клинки, сопла и энергоядро. */
    void drawStrikerBody(Canvas c, float x, float y, float r, int color, boolean fullDetail) {
        c.save();
        c.translate(x, y);

        // Внешние стреловидные крылья-клинки
        hexPath.reset();
        hexPath.moveTo(0f, r * 0.68f);
        hexPath.lineTo(r * 1.15f, -r * 0.48f);
        hexPath.lineTo(r * 0.88f, -r * 0.85f);
        hexPath.lineTo(r * 0.32f, -r * 0.46f);
        hexPath.lineTo(-r * 0.32f, -r * 0.46f);
        hexPath.lineTo(-r * 0.88f, -r * 0.85f);
        hexPath.lineTo(-r * 1.15f, -r * 0.48f);
        hexPath.close();
        pFill.setColor(withAlpha(color, fullDetail ? 160 : 80));
        c.drawPath(hexPath, pFill);
        strokeStyle(fullDetail ? color : withAlpha(color, 120), Math.max(2f, r * 0.042f));
        c.drawPath(hexPath, pStroke);

        // Центральный ударный корпус (таранный клин)
        hexPath.reset();
        hexPath.moveTo(0f, r * 1.06f);
        hexPath.lineTo(r * 0.56f, -r * 0.58f);
        hexPath.lineTo(0f, -r * 0.28f);
        hexPath.lineTo(-r * 0.56f, -r * 0.58f);
        hexPath.close();
        pFill.setColor(fullDetail ? withAlpha(color, 235) : withAlpha(color, 95));
        c.drawPath(hexPath, pFill);
        strokeStyle(0xFFFFFFFF, Math.max(1.8f, r * 0.042f));
        c.drawPath(hexPath, pStroke);
        strokeReset();

        if (fullDetail) {
            // Двойные плазменные факелы двигателей
            float jet = r * (0.34f + 0.14f * (float) Math.sin(time * 38f));
            strokeStyle(C_ORANGE, Math.max(2.5f, r * 0.075f));
            c.drawLine(-r * 0.36f, -r * 0.52f, -r * 0.36f, -r * 0.52f - jet, pStroke);
            c.drawLine(r * 0.36f, -r * 0.52f, r * 0.36f, -r * 0.52f - jet, pStroke);
            strokeStyle(0xFFFFFFFF, Math.max(1.2f, r * 0.032f));
            c.drawLine(-r * 0.36f, -r * 0.52f, -r * 0.36f, -r * 0.52f - jet * 0.55f, pStroke);
            c.drawLine(r * 0.36f, -r * 0.52f, r * 0.36f, -r * 0.52f - jet * 0.55f, pStroke);
            strokeReset();

            // Центральное энергоядро
            pFill.setColor(0xFFFFFFFF);
            c.drawCircle(0f, r * 0.14f, r * 0.16f, pFill);
            pFill.setColor(C_ORANGE);
            c.drawCircle(-r * 0.72f, -r * 0.42f, r * 0.09f, pFill);
            c.drawCircle(r * 0.72f, -r * 0.42f, r * 0.09f, pFill);
        }
        c.restore();
    }

    /** 1. T_GREEN: Рикошет — Вращающийся 4-лопастной бритвенный сюрикен */
    void drawObsGreen(Canvas c, Obs o) {
        float bf = o.bounceFlash;
        drawGlow(c, o.x, o.y, o.r * 2.9f, o.color, 110 + (int) (130f * bf));

        c.save();
        c.translate(o.x, o.y);
        if (bf > 0f) {
            c.scale(1f + 0.30f * bf, 1f - 0.20f * bf);
        }
        c.rotate(o.rot);

        // 4-лопастной сюрикен
        obsPath.reset();
        float outerR = o.r * 1.05f;
        float innerR = o.r * 0.32f;
        for (int i = 0; i < 4; i++) {
            double tipAng = Math.toRadians(i * 90f);
            double baseAng = Math.toRadians(i * 90f + 45f);
            float tx = (float) Math.cos(tipAng) * outerR;
            float ty = (float) Math.sin(tipAng) * outerR;
            float bx = (float) Math.cos(baseAng) * innerR;
            float by = (float) Math.sin(baseAng) * innerR;
            if (i == 0) {
                obsPath.moveTo(tx, ty);
            } else {
                obsPath.lineTo(tx, ty);
            }
            obsPath.lineTo(bx, by);
        }
        obsPath.close();

        pFill.setColor(o.color);
        pFill.setAlpha(55);
        c.drawPath(obsPath, pFill);

        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(5f);
        pStroke.setAlpha(240);
        c.drawPath(obsPath, pStroke);

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(1.8f);
        pStroke.setAlpha(bf > 0f ? 240 : 130);
        c.drawPath(obsPath, pStroke);

        // Внутренний ротор
        c.rotate(-o.rot * 2f);
        obsInnerPath.reset();
        float r2 = o.r * 0.45f;
        obsInnerPath.moveTo(0f, -r2);
        obsInnerPath.lineTo(r2, 0f);
        obsInnerPath.lineTo(0f, r2);
        obsInnerPath.lineTo(-r2, 0f);
        obsInnerPath.close();

        pFill.setColor(withAlpha(o.color, 90));
        c.drawPath(obsInnerPath, pFill);
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2f);
        pStroke.setAlpha(180);
        c.drawPath(obsInnerPath, pStroke);

        pFill.setColor(0xFFFFFFFF);
        c.drawCircle(0f, 0f, o.r * 0.16f, pFill);
        strokeReset();
        c.restore();
    }

    /** 2. T_BLUE: Быстрый — Сверхзвуковая кинетическая стрела / Дельта-перехватчик */
    void drawObsBlue(Canvas c, Obs o) {
        drawGlow(c, o.x, o.y, o.r * 2.7f, o.color, 120);

        c.save();
        c.translate(o.x, o.y);
        float tilt = clamp(o.vx * 0.08f, -18f, 18f);
        c.rotate(tilt);
        c.scale(0.84f, 1.24f);

        // 1. Сверхзвуковые дуги ударной волны перед носом
        float wavePhase = (time * 8f) % 1f;
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(2.5f);
        pStroke.setAlpha((int) (140f * (1f - wavePhase)));
        tmpRect.set(-o.r * 0.9f, o.r * 0.6f + wavePhase * 18f,
                o.r * 0.9f, o.r * 1.5f + wavePhase * 18f);
        c.drawArc(tmpRect, 30f, 120f, false, pStroke);

        // 2. Двойные плазменные струи двигателей
        float fl1 = o.r * 0.65f + (float) Math.sin(time * 40f) * 7f;
        float fl2 = o.r * 0.65f + (float) Math.cos(time * 35f) * 7f;
        float engX = o.r * 0.38f;
        float engY = -o.r * 0.50f;

        pStroke.setColor(0xFF1FC2FF);
        pStroke.setStrokeWidth(6f);
        pStroke.setAlpha(200);
        c.drawLine(-engX, engY, -engX, engY - fl1, pStroke);
        c.drawLine(engX, engY, engX, engY - fl2, pStroke);

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2.5f);
        pStroke.setAlpha(240);
        c.drawLine(-engX, engY, -engX, engY - fl1 * 0.65f, pStroke);
        c.drawLine(engX, engY, engX, engY - fl2 * 0.65f, pStroke);

        // 3. Стреловидный корпус перехватчика
        obsPath.reset();
        obsPath.moveTo(0f, o.r * 1.15f);
        obsPath.lineTo(o.r * 0.85f, -o.r * 0.65f);
        obsPath.lineTo(o.r * 0.35f, -o.r * 0.40f);
        obsPath.lineTo(0f, -o.r * 0.22f);
        obsPath.lineTo(-o.r * 0.35f, -o.r * 0.40f);
        obsPath.lineTo(-o.r * 0.85f, -o.r * 0.65f);
        obsPath.close();

        pFill.setColor(withAlpha(o.color, 60));
        c.drawPath(obsPath, pFill);

        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(5f);
        pStroke.setAlpha(240);
        c.drawPath(obsPath, pStroke);

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(1.8f);
        pStroke.setAlpha(160);
        c.drawPath(obsPath, pStroke);

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2.8f);
        pStroke.setAlpha(220);
        c.drawLine(0f, -o.r * 0.15f, 0f, o.r * 0.95f, pStroke);

        strokeReset();
        c.restore();
    }

    /** 3. T_VIOLET: Самонаводящийся — Дрон-охотник с кибернетическим глазом, следящим за игроком */
    void drawObsViolet(Canvas c, Obs o) {
        drawGlow(c, o.x, o.y, o.r * 2.8f, o.color, 115);

        c.save();
        c.translate(o.x, o.y);

        pStroke.setStyle(Paint.Style.STROKE);
        if (o.vx > 8f) {
            float jlen = Math.min(22f, o.vx * 0.28f);
            pStroke.setColor(0xFFE28FFF);
            pStroke.setStrokeWidth(4.5f);
            c.drawLine(-o.r * 0.85f, 0f, -o.r * 0.85f - jlen, 0f, pStroke);
        } else if (o.vx < -8f) {
            float jlen = Math.min(22f, -o.vx * 0.28f);
            pStroke.setColor(0xFFE28FFF);
            pStroke.setStrokeWidth(4.5f);
            c.drawLine(o.r * 0.85f, 0f, o.r * 0.85f + jlen, 0f, pStroke);
        }

        // 1. Восьмиугольный корпус
        obsPath.reset();
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45f + 22.5f);
            float rad = (i % 2 == 0) ? o.r * 0.98f : o.r * 0.85f;
            float hx = (float) Math.cos(ang) * rad;
            float hy = (float) Math.sin(ang) * rad;
            if (i == 0) obsPath.moveTo(hx, hy);
            else obsPath.lineTo(hx, hy);
        }
        obsPath.close();

        pFill.setColor(withAlpha(o.color, 50));
        c.drawPath(obsPath, pFill);

        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(5f);
        pStroke.setAlpha(235);
        c.drawPath(obsPath, pStroke);

        // 2. Внешняя оправа сенсора и засечки прицела
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2f);
        pStroke.setAlpha(110);
        c.drawCircle(0f, 0f, o.r * 0.60f, pStroke);

        pStroke.setStrokeWidth(2.4f);
        pStroke.setAlpha(170);
        for (int k = 0; k < 4; k++) {
            double ang = Math.toRadians(k * 90f + time * 45f);
            float ca = (float) Math.cos(ang);
            float sa = (float) Math.sin(ang);
            c.drawLine(ca * o.r * 0.48f, sa * o.r * 0.48f,
                    ca * o.r * 0.64f, sa * o.r * 0.64f, pStroke);
        }

        // 3. Кибернетический глаз, следящий за игроком
        float dx = px - o.x;
        float dy = py - o.y;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        float eyeOffset = o.r * 0.24f;
        float pupilX = dist > 1f ? (dx / dist) * eyeOffset : 0f;
        float pupilY = dist > 1f ? (dy / dist) * eyeOffset : 0f;

        pFill.setColor(0xFF38085C);
        c.drawCircle(pupilX, pupilY, o.r * 0.28f, pFill);
        pStroke.setColor(C_MAGENTA);
        pStroke.setStrokeWidth(2.5f);
        pStroke.setAlpha(220);
        c.drawCircle(pupilX, pupilY, o.r * 0.28f, pStroke);

        pFill.setColor(0xFFFF2A4B);
        c.drawCircle(pupilX, pupilY, o.r * 0.14f, pFill);
        pFill.setColor(0xFFFFFFFF);
        c.drawCircle(pupilX - 2f, pupilY - 2f, o.r * 0.06f, pFill);

        strokeReset();
        c.restore();
    }

    /** 4. T_ORANGE: Импульсный — Тяжёлый ракетный перехватчик с мощными форсажными факелами */
    void drawObsOrange(Canvas c, Obs o) {
        boolean boosting = o.burstPhase < 0.30f;
        if (o.burstPhase > 0.73f) {
            float charge = clamp((o.burstPhase - 0.73f) / 0.32f, 0f, 1f);
            strokeStyle(C_ORANGE, 4f);
            for (int i = 0; i < 3; i++) {
                float y = o.y + o.r + 18f + 32f * i + charge * 26f;
                pStroke.setAlpha((int) ((245 - 55 * i) * charge));
                c.drawLine(o.x - 16f, y, o.x, y + 12f, pStroke);
                c.drawLine(o.x + 16f, y, o.x, y + 12f, pStroke);
            }
            strokeReset();
        }
        drawGlow(c, o.x, o.y, o.r * (boosting ? 3.2f : 2.6f), o.color, boosting ? 190 : 85);

        c.save();
        c.translate(o.x, o.y);

        if (boosting) {
            float boostT = o.burstPhase / 0.30f;
            float sy = 1.32f - 0.12f * boostT;
            float sx = 0.82f + 0.08f * boostT;
            c.scale(sx, sy);
        } else {
            c.scale(1.08f, 0.94f);
        }

        // 1. Форсажные факелы двух двигателей
        float engX = o.r * 0.44f;
        float engY = -o.r * 0.40f;
        float flameLen = boosting
                ? (o.r * 1.35f + (float) Math.sin(time * 50f) * 12f)
                : (o.r * 0.35f + (float) Math.sin(time * 20f) * 4f);

        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(0xFFFF9500);
        pStroke.setStrokeWidth(boosting ? 8.5f : 4f);
        pStroke.setAlpha(boosting ? 230 : 120);
        c.drawLine(-engX, engY, -engX, engY - flameLen, pStroke);
        c.drawLine(engX, engY, engX, engY - flameLen, pStroke);

        pStroke.setColor(0xFFFFE875);
        pStroke.setStrokeWidth(boosting ? 4f : 1.8f);
        pStroke.setAlpha(boosting ? 255 : 160);
        c.drawLine(-engX, engY, -engX, engY - flameLen * 0.65f, pStroke);
        c.drawLine(engX, engY, engX, engY - flameLen * 0.65f, pStroke);

        // 2. Стреловидный тяжёлый носовой клин
        obsPath.reset();
        obsPath.moveTo(0f, o.r * 1.05f);
        obsPath.lineTo(o.r * 0.88f, o.r * 0.10f);
        obsPath.lineTo(o.r * 0.65f, -o.r * 0.55f);
        obsPath.lineTo(o.r * 0.22f, -o.r * 0.35f);
        obsPath.lineTo(0f, -o.r * 0.20f);
        obsPath.lineTo(-o.r * 0.22f, -o.r * 0.35f);
        obsPath.lineTo(-o.r * 0.65f, -o.r * 0.55f);
        obsPath.lineTo(-o.r * 0.88f, o.r * 0.10f);
        obsPath.close();

        pFill.setColor(withAlpha(o.color, boosting ? 80 : 45));
        c.drawPath(obsPath, pFill);

        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(5.5f);
        pStroke.setAlpha(240);
        c.drawPath(obsPath, pStroke);

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2f);
        pStroke.setAlpha(boosting ? 220 : 120);
        c.drawPath(obsPath, pStroke);

        pFill.setColor(boosting ? 0xFFFFFFFF : withAlpha(o.color, 170));
        c.drawCircle(0f, o.r * 0.25f, o.r * 0.22f, pFill);

        strokeReset();
        c.restore();
    }

    /** 5. T_RED: Титан / Колосс — Огромный шипастый астероид-джаггернаут с пылающим лавовым ядром */
    void drawObsRed(Canvas c, Obs o) {
        float pulse = 0.93f + 0.07f * (float) Math.sin(time * 5f);
        drawGlow(c, o.x, o.y, o.r * 3.1f, o.color, 135);

        c.save();
        c.translate(o.x, o.y);
        c.rotate(o.rot * 0.4f);

        // 1. Концентрическая гравитационная ударная волна
        float shockProg = (time * 1.6f) % 1f;
        float shockR = o.r * (1.1f + shockProg * 1.3f);
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(C_RED);
        pStroke.setStrokeWidth(3f * (1f - shockProg));
        pStroke.setAlpha((int) (150f * (1f - shockProg)));
        c.drawCircle(0f, 0f, shockR, pStroke);

        // 2. 8-шипастый монолитный бастион
        obsPath.reset();
        for (int i = 0; i < 8; i++) {
            double tipAng = Math.toRadians(i * 45f);
            double baseAng = Math.toRadians(i * 45f + 22.5f);
            float tx = (float) Math.cos(tipAng) * o.r * 1.05f * pulse;
            float ty = (float) Math.sin(tipAng) * o.r * 1.05f * pulse;
            float bx = (float) Math.cos(baseAng) * o.r * 0.74f;
            float by = (float) Math.sin(baseAng) * o.r * 0.74f;
            if (i == 0) obsPath.moveTo(tx, ty);
            else obsPath.lineTo(tx, ty);
            obsPath.lineTo(bx, by);
        }
        obsPath.close();

        pFill.setColor(0x35FF2A4B);
        c.drawPath(obsPath, pFill);

        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(7.5f);
        pStroke.setAlpha(245);
        c.drawPath(obsPath, pStroke);

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2f);
        pStroke.setAlpha(90);
        c.drawPath(obsPath, pStroke);

        // 3. Радиальные раскалённые трещины/жилы
        pStroke.setColor(0xFFFF851B);
        pStroke.setStrokeWidth(3.5f);
        pStroke.setAlpha(200);
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45f);
            float ca = (float) Math.cos(ang);
            float sa = (float) Math.sin(ang);
            c.drawLine(ca * o.r * 0.35f, sa * o.r * 0.35f,
                    ca * o.r * 0.95f, sa * o.r * 0.95f, pStroke);
        }

        // 4. Пылающее лавовое ядро
        pFill.setColor(0xFFFF3355);
        c.drawCircle(0f, 0f, o.r * 0.40f * pulse, pFill);
        pFill.setColor(0xFFFFE875);
        c.drawCircle(0f, 0f, o.r * 0.22f * pulse, pFill);

        strokeReset();
        c.restore();
    }

    /** 6. T_SPLIT: Делящийся — Нестабильный бинарный кристалл с электрическими дугами */
    void drawObsSplit(Canvas c, Obs o) {
        drawGlow(c, o.x, o.y, o.r * 2.7f, o.color, 125);
        float remaining = o.splitY - o.y;
        if (o.canSplit && remaining > 0f && remaining < o.baseVy * 0.45f) {
            float reach = (105f + 55f * difficulty) * 0.32f;
            float y = o.splitY + o.r * 0.18f;
            strokeStyle(o.color, 3f);
            pStroke.setAlpha((int) (200f - 140f * remaining / (o.baseVy * 0.45f)));
            for (int side = -1; side <= 1; side += 2) {
                float x = o.x + side * o.r * 0.38f;
                float end = x + side * reach;
                float bottom = y + o.baseVy * 1.10f * 0.32f;
                c.drawLine(x, y, end, bottom, pStroke);
                c.drawCircle(end, bottom, 7f, pStroke);
            }
            strokeReset();
        }

        c.save();
        c.translate(o.x, o.y);
        c.rotate(o.rot);

        if (!o.canSplit) {
            obsPath.reset();
            obsPath.moveTo(0f, -o.r * 1.15f);
            obsPath.lineTo(o.r * 0.65f, 0f);
            obsPath.lineTo(0f, o.r * 1.15f);
            obsPath.lineTo(-o.r * 0.65f, 0f);
            obsPath.close();

            pFill.setColor(withAlpha(o.color, 70));
            c.drawPath(obsPath, pFill);
            pStroke.setStyle(Paint.Style.STROKE);
            pStroke.setColor(o.color);
            pStroke.setStrokeWidth(4.5f);
            c.drawPath(obsPath, pStroke);
            pStroke.setColor(0xFFFFFFFF);
            pStroke.setStrokeWidth(1.8f);
            c.drawPath(obsPath, pStroke);
            strokeReset();
            c.restore();
            return;
        }

        float jitter = (float) Math.sin(time * 35f) * 3.5f;

        for (int side = -1; side <= 1; side += 2) {
            float ox = side * (o.r * 0.32f) + (side > 0 ? jitter : -jitter);
            obsPath.reset();
            obsPath.moveTo(ox, -o.r * 0.95f);
            obsPath.lineTo(ox + side * o.r * 0.55f, 0f);
            obsPath.lineTo(ox, o.r * 0.95f);
            obsPath.lineTo(ox - side * o.r * 0.08f, 0f);
            obsPath.close();

            pFill.setColor(withAlpha(o.color, 65));
            c.drawPath(obsPath, pFill);

            pStroke.setStyle(Paint.Style.STROKE);
            pStroke.setColor(o.color);
            pStroke.setStrokeWidth(4.5f);
            c.drawPath(obsPath, pStroke);

            pStroke.setColor(0xFFFFFFFF);
            pStroke.setStrokeWidth(1.8f);
            c.drawPath(obsPath, pStroke);
        }

        // Электрические молнии между половинами кристалла
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2.5f);
        pStroke.setAlpha(230);
        float zapY1 = (float) Math.sin(time * 28f) * o.r * 0.4f;
        float zapY2 = -zapY1 * 0.8f;
        c.drawLine(-o.r * 0.20f, zapY1 - 8f, 0f, zapY1 + 6f, pStroke);
        c.drawLine(0f, zapY1 + 6f, o.r * 0.20f, zapY1 - 5f, pStroke);
        c.drawLine(-o.r * 0.20f, zapY2 + 5f, 0f, zapY2 - 6f, pStroke);
        c.drawLine(0f, zapY2 - 6f, o.r * 0.20f, zapY2 + 8f, pStroke);

        strokeReset();
        c.restore();
    }

    /** 7. T_MINE: Пространственная мина — Выдвижные детонаторы, радарная волна и круговой таймер */
    void drawObsMine(Canvas c, Obs o) {
        boolean armed = o.mineArmed;
        float fuseFrac = armed ? clamp(o.fuse / MINE_FUSE_TIME, 0f, 1f) : 0f;
        float phase = armed ? fuseFrac * (12f + fuseFrac * 9f) : time * 8f;
        float blink = 0.5f + 0.5f * (float) Math.sin(phase);
        int mineCol = armed ? mix(o.color, C_RED, fuseFrac) : o.color;

        drawGlow(c, o.x, o.y, o.r * (armed ? 3.2f : 2.6f), mineCol, armed ? 180 : 100);

        if (armed) {
            float pulseRadar = fuseFrac;
            pFill.setColor(withAlpha(C_RED, (int) (16f + 25f * blink * fuseFrac)));
            c.drawCircle(o.x, o.y, MINE_BLAST_R, pFill);

            pStroke.setStyle(Paint.Style.STROKE);
            pStroke.setColor(withAlpha(C_RED, (int) (140f * (1f - pulseRadar))));
            pStroke.setStrokeWidth(3f);
            c.drawCircle(o.x, o.y, MINE_BLAST_R * pulseRadar, pStroke);

            pStroke.setColor(withAlpha(C_RED, (int) (100f + 140f * blink)));
            pStroke.setStrokeWidth(2.5f + 1.5f * blink);
            c.drawCircle(o.x, o.y, MINE_BLAST_R, pStroke);
            float r = MINE_BLAST_R;
            tmpRect.set(o.x - r, o.y - r, o.x + r, o.y + r);
            pStroke.setStrokeWidth(6f);
            pStroke.setColor(mix(C_GOLD, C_RED, fuseFrac));
            c.drawArc(tmpRect, -90f, 360f * (1f - fuseFrac), false, pStroke);
        }

        c.save();
        c.translate(o.x, o.y);
        c.rotate(o.rot);

        // Выдвигающиеся сенсорные иглы-детонаторы
        float spikeReach = armed ? (1.10f + 0.15f * blink) : 0.95f;
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(mineCol);
        pStroke.setStrokeWidth(3.8f);
        pStroke.setAlpha(230);
        for (int k = 0; k < 8; k++) {
            double ang = Math.toRadians(k * 45f);
            float ca = (float) Math.cos(ang);
            float sa = (float) Math.sin(ang);
            c.drawLine(ca * o.r * 0.45f, sa * o.r * 0.45f,
                    ca * o.r * spikeReach, sa * o.r * spikeReach, pStroke);
            pFill.setColor(armed ? (blink > 0.5f ? 0xFFFFFFFF : C_RED) : mineCol);
            c.drawCircle(ca * o.r * spikeReach, sa * o.r * spikeReach, 3.5f, pFill);
        }

        pFill.setColor(0xFF1E0E08);
        c.drawCircle(0f, 0f, o.r * 0.52f, pFill);

        pStroke.setColor(mineCol);
        pStroke.setStrokeWidth(4.5f);
        c.drawCircle(0f, 0f, o.r * 0.52f, pStroke);

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(1.8f);
        pStroke.setAlpha(120);
        c.drawCircle(0f, 0f, o.r * 0.40f, pStroke);

        pFill.setColor(armed ? (blink > 0.4f ? 0xFFFFFFFF : C_RED) : mineCol);
        c.drawCircle(0f, 0f, o.r * 0.22f, pFill);

        if (armed) {
            pStroke.setColor(0xFFFFE875);
            pStroke.setStrokeWidth(3.5f);
            tmpRect.set(-o.r * 0.32f, -o.r * 0.32f, o.r * 0.32f, o.r * 0.32f);
            c.drawArc(tmpRect, -90f, (1f - fuseFrac) * 360f, false, pStroke);
        }

        strokeReset();
        c.restore();
    }

    /** 8. T_GRAVITY: Сингулярность — Космическая чёрная дыра с аккреционным диском и искажением пространства */
    void drawObsGravity(Canvas c, Obs o) {
        drawGlow(c, o.x, o.y, o.r * 3.3f, o.color, 150);

        float ripple1 = (time * 1.5f) % 1f;
        float ripple2 = (time * 1.5f + 0.5f) % 1f;
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(2f);
        pStroke.setAlpha((int) (90f * (1f - ripple1)));
        c.drawCircle(o.x, o.y, o.r * (1.2f + ripple1 * 1.2f), pStroke);
        pStroke.setAlpha((int) (90f * (1f - ripple2)));
        c.drawCircle(o.x, o.y, o.r * (1.2f + ripple2 * 1.2f), pStroke);

        c.save();
        c.translate(o.x, o.y);

        // Вращающийся спиральный аккреционный диск
        c.rotate(time * 140f);
        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(3.5f);
        pStroke.setAlpha(200);
        for (int a = 0; a < 4; a++) {
            float armAngle = a * 90f;
            tmpRect.set(-o.r * 0.92f, -o.r * 0.92f, o.r * 0.92f, o.r * 0.92f);
            c.drawArc(tmpRect, armAngle, 65f, false, pStroke);
        }

        c.rotate(time * 80f);
        pStroke.setColor(0xFFF396FF);
        pStroke.setStrokeWidth(2.2f);
        for (int a = 0; a < 4; a++) {
            float armAngle = a * 90f + 45f;
            tmpRect.set(-o.r * 0.65f, -o.r * 0.65f, o.r * 0.65f, o.r * 0.65f);
            c.drawArc(tmpRect, armAngle, 55f, false, pStroke);
        }

        pFill.setColor(0xFFFFFFFF);
        for (int k = 0; k < 4; k++) {
            double ang = Math.toRadians(time * 220f + k * 90f);
            float distM = o.r * (0.45f + 0.25f * (float) Math.sin(time * 4f + k));
            c.drawCircle((float) Math.cos(ang) * distM, (float) Math.sin(ang) * distM, 3f, pFill);
        }

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(3.5f);
        pStroke.setAlpha(255);
        c.drawCircle(0f, 0f, o.r * 0.44f, pStroke);

        pFill.setColor(0xFF040108);
        c.drawCircle(0f, 0f, o.r * 0.40f, pFill);

        strokeReset();
        c.restore();
    }

    /** 9. T_ARMOR: Бронированный — Тяжёлый бастион с композитными плитами и силовым щитом Эгида */
    void drawObsArmor(Canvas c, Obs o) {
        drawGlow(c, o.x, o.y, o.r * 2.9f, o.color, 135);

        c.save();
        c.translate(o.x, o.y);
        c.rotate(o.rot * 0.5f);

        // Силовое поле «Эгида»
        float shieldPulse = 0.5f + 0.5f * (float) Math.sin(time * 6f);
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(C_CYAN);
        pStroke.setStrokeWidth(3f + shieldPulse * 1.5f);
        pStroke.setAlpha(140 + (int) (70f * shieldPulse));
        tmpRect.set(-o.r * 1.14f, -o.r * 1.14f, o.r * 1.14f, o.r * 1.14f);
        for (int s = 0; s < 4; s++) {
            c.drawArc(tmpRect, s * 90f + time * 35f, 70f, false, pStroke);
        }

        pFill.setColor(0xFFFFFFFF);
        for (int s = 0; s < 4; s++) {
            double ang = Math.toRadians(s * 90f + time * 35f);
            c.drawCircle((float) Math.cos(ang) * o.r * 1.14f,
                    (float) Math.sin(ang) * o.r * 1.14f, 4f, pFill);
        }

        // Сегментированный бастион
        obsPath.reset();
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(i * 60f);
            float hx = (float) Math.cos(ang) * o.r * 0.92f;
            float hy = (float) Math.sin(ang) * o.r * 0.92f;
            if (i == 0) obsPath.moveTo(hx, hy);
            else obsPath.lineTo(hx, hy);
        }
        obsPath.close();

        pFill.setColor(0x45E5A824);
        c.drawPath(obsPath, pFill);

        pStroke.setColor(o.color);
        pStroke.setStrokeWidth(7.5f);
        pStroke.setAlpha(245);
        c.drawPath(obsPath, pStroke);

        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2f);
        pStroke.setAlpha(120);
        c.drawPath(obsPath, pStroke);

        obsInnerPath.reset();
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(i * 60f + 30f);
            float hx = (float) Math.cos(ang) * o.r * 0.54f;
            float hy = (float) Math.sin(ang) * o.r * 0.54f;
            if (i == 0) obsInnerPath.moveTo(hx, hy);
            else obsInnerPath.lineTo(hx, hy);
        }
        obsInnerPath.close();
        pStroke.setStrokeWidth(2.8f);
        pStroke.setAlpha(170);
        c.drawPath(obsInnerPath, pStroke);

        pFill.setColor(0xFFFFE875);
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(i * 60f);
            c.drawCircle((float) Math.cos(ang) * o.r * 0.72f,
                    (float) Math.sin(ang) * o.r * 0.72f, 3.5f, pFill);
        }

        pFill.setColor(0xFFFFFFFF);
        c.drawCircle(0f, 0f, o.r * 0.22f, pFill);

        strokeReset();
        c.restore();
    }

    void drawEnemyPreview(Canvas c, float x, float y, float r, int type) {
        previewObs.type = type;
        previewObs.x = x;
        previewObs.y = y;
        previewObs.r = r;
        previewObs.rot = time * 45f + type * 30f;
        previewObs.color = OBS_COLORS[type % OBS_COLORS.length];
        previewObs.burstPhase = (time * 0.9f + type * 0.3f) % 1.05f;
        previewObs.bounceFlash = 0f;
        previewObs.mineArmed = false;
        previewObs.fuse = 0f;
        previewObs.canSplit = true;
        previewObs.armorHits = 2;
        previewObs.boss = false;
        previewObs.vx = 0f;
        previewObs.vy = 200f;
        drawObs(c, previewObs);
    }

    void drawPickup(Canvas c, Pickup p) {
        int col = (p.kind == P_HEART) ? 0xFFFF4D79 : bonusColor(p.kind);
        float pulse = 1f + 0.08f * (float) Math.sin(time * 5f + p.rot * 0.04f);

        // 1. ВЕРТИКАЛЬНЫЙ СВЕТОВОЙ ЛУЧ-МАЯК (Loot Beacon Beam):
        // Ни у одного врага в игре нет вертикального луча! Это мгновенный визуальный якорь «ДОБЫЧА».
        float beamH = p.r * 3.6f;
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(col);
        pStroke.setStrokeWidth(14f);
        pStroke.setAlpha(40);
        c.drawLine(p.x, p.y - beamH, p.x, p.y + beamH, pStroke);
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setStrokeWidth(2.8f);
        pStroke.setAlpha(125);
        c.drawLine(p.x, p.y - beamH * 0.75f, p.x, p.y + beamH * 0.75f, pStroke);
        pStroke.setStyle(Paint.Style.FILL);

        // 2. ВРАЩАЮЩЕЕСЯ КОЛЬЦО БЕЗОПАСНОСТИ С 4 ТОЧКАМИ-МАЯКАМИ (Orbit Beacon Ring):
        c.save();
        c.translate(p.x, p.y);
        c.rotate(time * 65f);
        float orbitR = p.r * 1.35f * pulse;
        strokeStyle(0x66FFFFFF, 1.8f);
        c.drawCircle(0f, 0f, orbitR, pStroke);
        pFill.setColor(0xFFFFFFFF);
        for (int b = 0; b < 4; b++) {
            float ang = (float) Math.toRadians(b * 90f);
            c.drawCircle((float) Math.cos(ang) * orbitR, (float) Math.sin(ang) * orbitR, 3f, pFill);
        }
        strokeReset();
        c.restore();

        // 3. БЕЛАЯ КОНТРАСТНАЯ ПОДЛОЖКА (Pristine Core Disk):
        pFill.setColor(0x40FFFFFF);
        c.drawCircle(p.x, p.y, p.r * 0.95f, pFill);

        drawGlow(c, p.x, p.y, p.r * 4.2f, col, 140);

        if (p.kind == P_HEART) {
            float hpPulse = 1f + 0.12f * (float) Math.sin(time * 6f);
            drawHeart(c, p.x, p.y, p.r * 0.75f * hpPulse, 0xFFFF3366, 255);
            drawHeart(c, p.x, p.y, p.r * 0.44f * hpPulse, 0xFFFFFFFF, 220);
            return;
        }

        if (p.kind != P_STAR) {
            drawBonusIcon(c, p.kind, p.x, p.y, p.r * 0.92f * pulse, 255);
            return;
        }

        // Звезда с алмазными гранями
        starPath.reset();
        for (int i = 0; i < 8; i++) {
            float rr = (i % 2 == 0) ? p.r : p.r * 0.34f;
            double ang = Math.toRadians(p.rot + i * 45f);
            float sx = p.x + (float) Math.cos(ang) * rr;
            float sy = p.y + (float) Math.sin(ang) * rr;
            if (i == 0) {
                starPath.moveTo(sx, sy);
            } else {
                starPath.lineTo(sx, sy);
            }
        }
        starPath.close();

        pFill.setColor(C_GOLD);
        pFill.setAlpha(245);
        c.drawPath(starPath, pFill);
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setAlpha(200);
        pStroke.setStrokeWidth(2.5f);
        c.drawPath(starPath, pStroke);
        pStroke.setStyle(Paint.Style.FILL);
    }

    int bonusColor(int kind) {
        switch (kind) {
            case P_HEART:
                return C_RED;
            case P_SHIELD:
                return C_MINT;
            case P_MAGNET:
                return C_MAGENTA;
            case P_SLOW:
                return C_ICE;
            case P_BOMB:
                return C_ORANGE;
            case P_PHASE:
                return C_VIOLET;
            case P_DOUBLE:
                return C_GOLD;
            default:
                return C_GOLD;
        }
    }

    void drawBonusIcon(Canvas c, int kind, float x, float y, float size, int alpha) {
        int col = bonusColor(kind);
        switch (kind) {
            case P_SHIELD: {
                c.save();
                c.translate(x, y);
                c.scale(size, size);
                pFill.setColor(col);
                pFill.setAlpha(alpha / 4);
                c.drawPath(shieldPath, pFill);
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(col);
                pStroke.setAlpha(alpha);
                pStroke.setStrokeWidth(0.17f);
                c.drawPath(shieldPath, pStroke);
                pStroke.setColor(0xFFFFFFFF);
                pStroke.setAlpha(alpha / 2);
                pStroke.setStrokeWidth(0.07f);
                c.drawPath(shieldPath, pStroke);
                pStroke.setStyle(Paint.Style.FILL);
                c.restore();
                break;
            }
            case P_MAGNET: {
                float sx = size * 0.58f;
                float top = y - size * 0.92f;
                float arcY = y + size * 0.12f;
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setStrokeCap(Paint.Cap.ROUND);
                pStroke.setColor(col);
                pStroke.setAlpha(alpha);
                pStroke.setStrokeWidth(size * 0.34f);
                c.drawLine(x - sx, top, x - sx, arcY, pStroke);
                c.drawLine(x + sx, top, x + sx, arcY, pStroke);
                tmpRect.set(x - sx, arcY - sx, x + sx, arcY + sx);
                c.drawArc(tmpRect, 0f, 180f, false, pStroke);
                pStroke.setStrokeCap(Paint.Cap.BUTT);
                pStroke.setStyle(Paint.Style.FILL);
                pFill.setColor(0xFFFFFFFF);
                pFill.setAlpha(alpha);
                c.drawCircle(x - sx, top + size * 0.12f, size * 0.17f, pFill);
                c.drawCircle(x + sx, top + size * 0.12f, size * 0.17f, pFill);
                break;
            }
            case P_SLOW: {
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setStrokeCap(Paint.Cap.ROUND);
                pStroke.setColor(col);
                pStroke.setAlpha(alpha);
                pStroke.setStrokeWidth(size * 0.16f);
                c.drawCircle(x, y, size * 0.82f, pStroke);
                c.drawLine(x, y, x, y - size * 0.48f, pStroke);
                c.drawLine(x, y, x + size * 0.42f, y + size * 0.12f, pStroke);
                pStroke.setStrokeCap(Paint.Cap.BUTT);
                pStroke.setStyle(Paint.Style.FILL);
                pFill.setColor(0xFFFFFFFF);
                pFill.setAlpha(alpha);
                c.drawCircle(x, y, size * 0.15f, pFill);
                break;
            }
            case P_BOMB: {
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(col);
                pStroke.setAlpha(alpha);
                pStroke.setStrokeWidth(size * 0.16f);
                c.drawCircle(x, y + size * 0.12f, size * 0.56f, pStroke);
                c.drawLine(x, y - size * 0.44f, x + size * 0.26f, y - size * 0.78f, pStroke);
                c.drawLine(x + size * 0.26f, y - size * 0.78f,
                        x + size * 0.50f, y - size * 0.62f, pStroke);
                strokeReset();
                break;
            }
            case P_PHASE: {
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(col);
                pStroke.setAlpha(alpha);
                pStroke.setStrokeWidth(size * 0.14f);
                c.drawCircle(x, y, size * 0.74f, pStroke);
                c.drawCircle(x, y, size * 0.34f, pStroke);
                c.drawLine(x - size * 0.95f, y, x + size * 0.95f, y, pStroke);
                strokeReset();
                break;
            }
            case P_DOUBLE: {
                pStroke.setStyle(Paint.Style.STROKE);
                pStroke.setColor(col);
                pStroke.setAlpha(alpha);
                pStroke.setStrokeWidth(size * 0.16f);
                c.drawCircle(x, y, size * 0.82f, pStroke);
                pStroke.setColor(0xFFFFFFFF);
                pStroke.setAlpha(alpha / 2);
                pStroke.setStrokeWidth(size * 0.06f);
                c.drawCircle(x, y, size * 0.94f, pStroke);
                pStroke.setStyle(Paint.Style.FILL);
                textC(c, "×" + fmtMult(progress.temporaryMultiplier()), x, y, size * 0.72f, col, tfBlack, Paint.Align.CENTER);
                break;
            }
            default:
                break;
        }
    }

    void drawHex(Canvas c, float x, float y, float r, float rot, int color) {
        hexPath.reset();
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(rot + i * 60f);
            float hx = x + (float) Math.cos(ang) * r;
            float hy = y + (float) Math.sin(ang) * r;
            if (i == 0) {
                hexPath.moveTo(hx, hy);
            } else {
                hexPath.lineTo(hx, hy);
            }
        }
        hexPath.close();

        drawGlow(c, x, y, r * 2.6f, color, 80);
        pFill.setColor(color);
        pFill.setAlpha(34);
        c.drawPath(hexPath, pFill);
        pStroke.setStyle(Paint.Style.STROKE);
        pStroke.setColor(color);
        pStroke.setAlpha(210);
        pStroke.setStrokeWidth(5f);
        c.drawPath(hexPath, pStroke);
        pStroke.setColor(0xFFFFFFFF);
        pStroke.setAlpha(55);
        pStroke.setStrokeWidth(1.6f);
        c.drawPath(hexPath, pStroke);
        pStroke.setStyle(Paint.Style.FILL);
    }

    void drawHeart(Canvas c, float x, float y, float size, int color, int alpha) {
        c.save();
        c.translate(x, y);
        c.scale(size, size);
        pFill.setColor(color);
        pFill.setAlpha(alpha);
        c.drawPath(heartPath, pFill);
        c.restore();
    }

    void drawGlow(Canvas c, float x, float y, float size, int color, int alpha) {
        if (alpha <= 0) {
            return;
        }
        tmpRect.set(x - size * 0.5f, y - size * 0.5f, x + size * 0.5f, y + size * 0.5f);
        pGlow.setColorFilter(filter(color));
        pGlow.setAlpha(Math.min(255, alpha));
        c.drawBitmap(glowBmp, srcGlow, tmpRect, pGlow);
    }

    PorterDuffColorFilter filter(int color) {
        Integer key = color;
        PorterDuffColorFilter f = filters.get(key);
        if (f == null) {
            f = new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN);
            filters.put(key, f);
        }
        return f;
    }
}
