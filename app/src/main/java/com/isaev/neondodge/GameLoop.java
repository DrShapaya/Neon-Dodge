package com.isaev.neondodge;

import android.content.Context;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Build;
import android.view.Choreographer;

/** Раскладка экрана, игровой цикл и обновление мира. */
abstract class GameLoop extends GameSpawner {

    GameLoop(Context context) {
        super(context);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) {
            return;
        }
        // A newly measured banner or rotation invalidates the previous touch map.
        hitState = -1;
        pressedId = B_NONE;
        draggingOffset = scrollDragging = false;
        draggingAudioSlider = B_NONE;
        scrollVel = 0f;
        // Keep the portrait game field readable on tablets and landscape
        // windows: letterbox the 1080xvariable-height world instead of
        // stretching the menu into a narrow strip.
        scale = Math.min(w / W, h / 1920f);
        viewOffsetX = (w - W * scale) * 0.5f;
        worldH = h / scale;

        bgShader = new LinearGradient(0f, 0f, 0f, worldH,
                0xFF05070F, 0xFF0B1730, Shader.TileMode.CLAMP);
        nebulaOne = new RadialGradient(W * 0.18f, worldH * 0.10f, W * 1.15f,
                new int[]{0x2E5A35FF, 0x00000000}, null, Shader.TileMode.CLAMP);
        nebulaTwo = new RadialGradient(W * 0.92f, worldH * 0.58f, W * 0.95f,
                new int[]{0x2635E0C0, 0x00000000}, null, Shader.TileMode.CLAMP);

        recalcInsets();
        rebuildScrim();
        if (state == ST_MENU || state == ST_OVER || state == ST_SETTINGS
                || state == ST_STATS || state == ST_SKINS
                || state == ST_WORKSHOP
                || state == ST_HISTORY) {
            px = W / 2f;
            targetX = px;
            py = groundY();
            targetY = py;
        }
    }

    float touchTargetY(float touchY) {
        return clamp(touchY - effectiveFingerOffset(), playerMinY(), playerMaxY());
    }

    float effectiveFingerOffset() {
        return controlMode == CONTROL_AT ? 0f : fingerOffset;
    }

    void recalcInsets() {
        if (scale <= 0f) {
            return;
        }
        insetTop = insetTopPx / scale;
        insetBottom = insetBottomPx / scale;
    }

    public void setSafeInsets(int topPx, int bottomPx) {
        insetTopPx = topPx;
        insetBottomPx = bottomPx;
        recalcInsets();
        rebuildScrim();
        if (state == ST_MENU || state == ST_SETTINGS || state == ST_OVER
                || state == ST_STATS || state == ST_SKINS
                || state == ST_HISTORY || state == ST_WORKSHOP) {
            py = groundY();
            targetY = py;
        }
    }

    void rebuildScrim() {
        float h = Math.max(340f, insetTop + 320f);
        hudScrimH = h;
        hudScrim = new LinearGradient(0f, 0f, 0f, h,
                new int[]{0xCC05070F, 0x8005070F, 0x0005070F},
                new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP);
    }

    float groundY() {
        return clamp(worldH - 250f - insetBottom, playerMinY(), playerMaxY());
    }

    float playerMinY() {
        return Math.max(PLAYER_R + 24f, insetTop + 210f);
    }

    float playerMaxY() {
        return Math.max(playerMinY() + 1f,
                worldH - insetBottom - PLAYER_R - 24f);
    }

    void startLoop() {
        if (running) {
            return;
        }
        running = true;
        lastNs = 0L;
        Choreographer.getInstance().postFrameCallback(this);
    }

    void stopLoop() {
        running = false;
        Choreographer.getInstance().removeFrameCallback(this);
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!running) {
            return;
        }
        // Keep menus and gameplay on the same 60 FPS frame cadence.
        long minFrameNs = targetHz == 120 ? 8_333_333L : 16_000_000L;
        if (lastNs != 0L && frameTimeNanos - lastNs < minFrameNs) {
            Choreographer.getInstance().postFrameCallback(this);
            return;
        }
        if (lastNs == 0L) {
            lastNs = frameTimeNanos;
        }
        float dt = (frameTimeNanos - lastNs) / 1_000_000_000f;
        lastNs = frameTimeNanos;
        if (dt > 0.05f) {
            dt = 0.05f;
        }
        if (dt < 0f) {
            dt = 0f;
        }
        update(dt);
        invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        applyTargetRefreshRate();
        startAudioInit();
        startLoop();
    }

    void applyTargetRefreshRate() {
        if (Build.VERSION.SDK_INT >= 35) {
            setRequestedFrameRate(targetHz);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopLoop();
        releaseAudio();
        releaseMusic();
        super.onDetachedFromWindow();
    }

    public void onHostPause() {
        if (state == ST_PLAY) {
            pauseGame();
        }
        draggingOffset = false;
        draggingAudioSlider = B_NONE;
        pressedId = B_NONE;
        scrollDragging = false;
        progress.saveStats();
        pauseMusic();
        stopLoop();
    }

    public void onHostResume() {
        // Не блокируем первый кадр меню декодированием OGG; музыка стартует
        // при начале забега или возвращении из паузы.
        if (state == ST_PLAY || state == ST_PAUSE) {
            startMusicIfEnabled();
        }
        startLoop();
    }

    void update(float dt) {
        time += dt;
        if (inputLock > 0f) {
            inputLock -= dt;
        }
        if (flash > 0f) {
            flash = Math.max(0f, flash - dt * 2.2f);
        }
        if (shake > 0f) {
            shake = Math.max(0f, shake - dt * 95f);
        }
        if (announceTimer > 0f) {
            announceTimer -= dt;
        }
        if (comboPop > 0f) {
            comboPop = Math.max(0f, comboPop - dt * 3.2f);
        }
        if (toastTimer > 0f) {
            toastTimer = Math.max(0f, toastTimer - dt);
        }
        updateUi(dt);
        if (state == ST_PLAY && resumeTimer <= 0f) {
            if (magnetTimer > 0f) {
                magnetTimer = Math.max(0f, magnetTimer - dt);
            }
            if (slowTimer > 0f) {
                slowTimer = Math.max(0f, slowTimer - dt);
            }
        }

        updateStars(dt);
        updateParticles(dt);
        updateScorePops(dt);

        if (state == ST_PLAY) {
            if (resumeTimer > 0f) {
                resumeTimer = Math.max(0f, resumeTimer - dt);
                updateResume(dt);
            } else if (hitStop > 0f) {
                hitStop = Math.max(0f, hitStop - dt);
                targetX = clamp(targetX, PLAYER_R + 6f, W - PLAYER_R - 6f);
                targetY = clamp(targetY, playerMinY(), playerMaxY());
            } else {
                updatePlay(dt);
            }
        } else if (state == ST_MENU || state == ST_SETTINGS
                || state == ST_STATS || state == ST_SKINS
                || state == ST_HISTORY) {
            updateMenu(dt);
        } else if (state == ST_OVER) {
            overTime += dt;
        }
    }

    /** Во время отсчёта мир стоит, а сфера уже слушается пальца. */
    void updateResume(float dt) {
        targetX = clamp(targetX, PLAYER_R + 6f, W - PLAYER_R - 6f);
        targetY = clamp(targetY, playerMinY(), playerMaxY());
        float k = 1f - (float) Math.exp(-16f * dt);
        followTarget(k);
        px = clamp(px, PLAYER_R + 6f, W - PLAYER_R - 6f);
        py = clamp(py, playerMinY(), playerMaxY());
        invuln = Math.max(invuln, 0.5f);
    }

    void updateStars(float dt) {
        float extra = state == ST_PLAY && resumeTimer <= 0f ? 40f + difficulty * 90f : 0f;
        for (int i = 0; i < starX.length; i++) {
            starY[i] += (starSpd[i] + extra) * dt;
            if (starY[i] > worldH + 12f) {
                starY[i] = -12f;
                starX[i] = rnd.nextFloat() * W;
            }
        }
    }

    void updateMenu(float dt) {
        ambientTimer -= dt;
        if (ambientTimer <= 0f) {
            ambientTimer = 0.10f;
            int col = rnd.nextBoolean() ? 0xAA5FF3FF : 0xAAFF4FD8;
            addParticle(rnd.nextFloat() * W, worldH + 16f,
                    (rnd.nextFloat() - 0.5f) * 30f,
                    -(30f + rnd.nextFloat() * 70f),
                    2.4f + rnd.nextFloat() * 2.6f,
                    1.8f + rnd.nextFloat() * 3.4f,
                    col, 0f);
        }
    }

    void updatePlay(float dt) {
        elapsed += dt;
        float diffCap = zenMode ? 0.60f : 1f;
        float diffTime = zenMode ? 120f : 90f;
        difficulty = Math.min(diffCap, elapsed / diffTime);
        // После достижения потолка сложность не останавливается: давление
        // растёт ещё несколько минут, но медленно и с жёстким лимитом.
        float late = zenMode ? 0f : Math.max(0f, elapsed - diffTime);
        latePressure = Math.min(0.30f, late / 300f);
        float f = scoreFactor();
        float scoreTick = dt * (70f + 120f * difficulty)
                * (1f + 0.25f * latePressure);
        score += scoreTick * f;
        neonBase += scoreTick * GameRules.neonMult(f);
        if (countsPersistentProgress()) {
            progress.totalTime += dt;
        }
        if (countsPersistentProgress() && (int) elapsed > progress.bestTime) {
            progress.bestTime = (int) elapsed;
        }

        if (comboTimer > 0f) {
            comboTimer -= dt;
            if (comboTimer <= 0f) {
                combo = 0;
            }
        }

        int level = (int) (elapsed / 30f);
        if (level > lastLevel) {
            lastLevel = level;
            float waveStep = 0.10f + progress.levelMultiplierStep() * 0.50f;
            levelMult += waveStep;
            announceTimer = 1.65f;
            float waveBonus = award(120f * level);
            addScorePop(px, py - 85f, sSpeedUp + " +" + fmt((int) waveBonus), C_CYAN);
            playSound(sndPower, 1.15f);
        }

        if (invuln > 0f) {
            invuln -= dt;
        }
        phaseTimer = Math.max(0f, phaseTimer - dt);
        doubleTimer = Math.max(0f, doubleTimer - dt);
        spawnPauseTimer = Math.max(0f, spawnPauseTimer - dt);
        if (bombWaveTimer > 0f) {
            bombWaveTimer -= dt;
        }

        updateLateEvent(dt);

        // Титаны приходят каждые 75 секунд. Короткий импульс ЭМИ (1.6 с) очищает поле
        // и предупреждает игрока без блокировки обзора громоздкими окнами.
        if (elapsed >= nextBossAt) {
            nextBossAt += BOSS_INTERVAL;
            if (bossSys.active()) {
                bossPending = true;
                bossQueueTimer = 8f;
            } else if (!bossApproachingWarning) {
                triggerBossApproachEmp();
            }
        }
        if (bossApproachingWarning) {
            bossWarnTimer -= dt;
            if (bossWarnTimer <= 0f) {
                bossApproachingWarning = false;
                spawnBoss(++bossSys.stage);
                announceTimer = 2.2f;
            }
        }
        if (bossPending && !bossSys.active() && !bossApproachingWarning) {
            bossQueueTimer -= dt;
            if (bossQueueTimer <= 0f) {
                bossPending = false;
                triggerBossApproachEmp();
            }
        }

        targetX = clamp(targetX, PLAYER_R + 6f, W - PLAYER_R - 6f);
        targetY = clamp(targetY, playerMinY(), playerMaxY());

        float k = 1f - (float) Math.exp(-16f * dt);
        followTarget(k);
        px = clamp(px, PLAYER_R + 6f, W - PLAYER_R - 6f);
        py = clamp(py, playerMinY(), playerMaxY());

        trailTimer -= dt;
        if (trailTimer <= 0f) {
            int ti = clamp(progress.trailSkin, 0, Progress.TRAIL_COUNT - 1);
            trailTimer = TRAIL_RATE[ti];
            float pyOffset = py + PLAYER_R * 0.65f;
            switch (ti) {
                case 0: // Неон: двойной неоновый поток слева и справа
                    addParticle(px - 14f, pyOffset, (rnd.nextFloat() - 0.5f) * 20f,
                            60f + rnd.nextFloat() * 70f, 0.40f, 6.5f, 0xCC5FF3FF, 0f, 0);
                    addParticle(px + 14f, pyOffset, (rnd.nextFloat() - 0.5f) * 20f,
                            60f + rnd.nextFloat() * 70f, 0.40f, 6.5f, 0xCC5FF3FF, 0f, 0);
                    break;
                case 1: // Искры: электрические штрихи во все стороны
                    for (int s = 0; s < 2; s++) {
                        float sAngle = rnd.nextFloat() * 6.28f;
                        float sSpd = 90f + rnd.nextFloat() * 160f;
                        addParticle(px + (rnd.nextFloat() - 0.5f) * 16f, pyOffset,
                                (float) Math.cos(sAngle) * sSpd,
                                50f + (float) Math.sin(sAngle) * sSpd * 0.6f,
                                0.28f + rnd.nextFloat() * 0.20f, 8f,
                                rnd.nextBoolean() ? 0xFFFFFFFF : 0xFFFFD75E, 0f, 2);
                    }
                    break;
                case 2: // Пламя: градиент от белого к огненно-рыжему с подъёмом
                    int flameCol = rnd.nextFloat() < 0.35f ? 0xFFFFF6D0
                            : (rnd.nextBoolean() ? 0xFFFF9E4F : 0xFFFF4F4F);
                    addParticle(px + (rnd.nextFloat() - 0.5f) * 18f, pyOffset,
                            (rnd.nextFloat() - 0.5f) * 45f,
                            50f + rnd.nextFloat() * 100f,
                            0.45f + rnd.nextFloat() * 0.25f,
                            7f + rnd.nextFloat() * 8f, flameCol, -60f, 0);
                    break;
                case 3: // Тень / Призрак: мягкие призрачные эхо-силуэты сферы
                    addParticle(px, py, 0f, 20f, 0.55f, PLAYER_R * 0.95f, 0x55A46BFF, 0f, 3);
                    break;
                case 4: // Магнит: вихревые частицы электромагнитного поля
                    float magPhase = time * 18f;
                    float mx = px + (float) Math.sin(magPhase) * 26f;
                    addParticle(mx, pyOffset, (float) Math.cos(magPhase) * 60f,
                            55f + rnd.nextFloat() * 70f, 0.38f, 7f, 0xEEFF4FD8, 0f, 0);
                    addParticle(px - (mx - px), pyOffset, -(float) Math.cos(magPhase) * 60f,
                            55f + rnd.nextFloat() * 70f, 0.38f, 7f, 0xEE8B4FFF, 0f, 0);
                    break;
                case 5: // Комета: сверкающее ядро и россыпь космической пыли
                    addParticle(px + (rnd.nextFloat() - 0.5f) * 8f, pyOffset,
                            (rnd.nextFloat() - 0.5f) * 30f, 90f + rnd.nextFloat() * 110f,
                            0.42f, 9f, 0xFFFFE5D0, 0f, 0);
                    for (int ci = 0; ci < 2; ci++) {
                        addParticle(px + (rnd.nextFloat() - 0.5f) * 24f, pyOffset + rnd.nextFloat() * 12f,
                                (rnd.nextFloat() - 0.5f) * 110f, 60f + rnd.nextFloat() * 80f,
                                0.32f, 3.5f, 0xDDFF7A45, 0f, 0);
                    }
                    break;
                case 6: // Импульс: расходящиеся ударные звуковые кольца
                    addParticle(px, pyOffset, 0f, 35f, 0.48f, 18f, 0xEE65E6C5, 0f, 1);
                    break;
            }
        }

        float sdt = dt * slowFactor();

        spawnTimer -= sdt;
        if (!bossSys.active() && spawnTimer <= 0f && spawnPauseTimer <= 0f && elapsed > 0.7f) {
            spawnObstacle();
            float base;
            if (zenMode) {
                base = 1.05f - 0.30f * difficulty;
            } else if (hardcoreMode) {
                base = 0.72f - 0.42f * difficulty;
            } else {
                base = 0.78f - 0.40f * difficulty;
            }
            spawnTimer = base * (1f - 0.25f * latePressure)
                    * (0.72f + gameRnd.nextFloat() * 0.62f);
        }

        coinTimer -= dt;
        if (coinTimer <= 0f) {
            spawnPickup(P_STAR);
            coinTimer = 3.0f + pickupRnd.nextFloat() * 2.6f;
        }

        if (lives < maxLives) {
            heartTimer -= dt * progress.secondWindRateScale();
            if (heartTimer <= 0f) {
                spawnPickup(P_HEART);
                heartTimer = 24f;
            }
        }

        specialTimer -= dt;
        if (specialTimer <= 0f && elapsed > 3f) {
            spawnRandomSpecialPickup();
            specialTimer = 15f + pickupRnd.nextFloat() * 9f;
        }

        updateObstacles(dt);
        updateBossMechanics(dt, sdt);
        updatePickups(dt);

        checkTimer -= dt;
        if (checkTimer <= 0f) {
            checkTimer = 0.25f;
            checkProgress();
        }
        saveTimer -= dt;
        if (saveTimer <= 0f) {
            saveTimer = 5f;
            progress.saveStats();
        }
    }

    void spawnRandomSpecialPickup() {
        float v = pickupRnd.nextFloat();
        if (v < 0.20f) {
            spawnPickup(P_SHIELD);
        } else if (v < 0.38f) {
            spawnPickup(P_MAGNET);
        } else if (v < 0.56f) {
            spawnPickup(P_SLOW);
        } else if (v < 0.72f) {
            spawnPickup(P_BOMB);
        } else if (v < 0.87f) {
            spawnPickup(P_PHASE);
        } else {
            spawnPickup(P_DOUBLE);
        }
    }

    void triggerBossApproachEmp() {
        if (runEventKind != RE_NONE) {
            runEventKind = RE_NONE;
            runEventLeft = 0f;
            runEventTimer = 16f;
            flareWarnTimer = 0f;
            flareFireTimer = 0f;
        }
        bossApproachingWarning = true;
        bossWarnTimer = 1.6f;
        bossBriefingDismissed = true;
        bossCardTimer = 0f;
        spawnPauseTimer = 2.4f;
        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obs obs = obstacles.get(i);
            if (!obs.boss) {
                explode(obs.x, obs.y, 8, obs.color);
                obstacles.remove(i);
            }
        }
        bombWaveOriginX = W / 2f;
        bombWaveOriginY = worldH / 2f;
        bombWaveTimer = BOMB_WAVE_DURATION * 1.3f;
        playSound(sndPower, 0.85f);
        shake = 20f;
        flash = 0.30f;
        announceTimer = 1.6f;
    }

    /** Динамические тематические события арены: 6 разных волн с наградой за прохождение. */
    void updateLateEvent(float dt) {
        if (bossSys.active() || bossApproachingWarning) {
            flareWarnTimer = 0f;
            flareFireTimer = 0f;
            return;
        }
        if (runEventKind != RE_NONE) {
            runEventLeft -= dt;
            float sdt = dt * slowFactor();
            if (runEventKind == RE_SOLAR_FLARE) {
                updateSolarFlares(sdt);
            }
            runEventWaveTimer -= sdt;
            if (runEventWaveTimer <= 0f) {
                if (runEventKind == RE_STAR_FALL) {
                    runEventWaveTimer = 0.95f;
                    spawnPickup(P_STAR);
                } else if (runEventKind == RE_BLUE_RUSH) {
                    runEventWaveTimer = 2.4f;
                    spawnLateEventPattern(T_BLUE, 2);
                } else if (runEventKind == RE_GRAVITY_SURGE) {
                    runEventWaveTimer = 3.2f;
                    spawnPickup(P_STAR);
                    if (countType(T_GRAVITY) < 2) {
                        spawnLateEventPattern(T_GRAVITY, 1);
                    }
                } else if (runEventKind == RE_MINE_STORM) {
                    runEventWaveTimer = 3.4f;
                    spawnLateEventPattern(T_MINE, 2);
                } else if (runEventKind == RE_SPLIT_FIELD) {
                    runEventWaveTimer = 3.2f;
                    spawnLateEventPattern(T_SPLIT, 2);
                } else if (runEventKind == RE_SOLAR_FLARE) {
                    runEventWaveTimer = 3.0f;
                    spawnLateEventPattern(T_ORANGE, 2);
                }
            }
            if (runEventLeft <= 0f) {
                runEventKind = RE_NONE;
                runEventLeft = 0f;
                runEventTimer = EVENT_COOLDOWN;
                flareWarnTimer = 0f;
                flareFireTimer = 0f;
                float clearPts = award(250f * (1f + 0.25f * lastLevel));
                addScorePop(px, py - 95f, sEventCleared + " +" + fmt((int) clearPts), C_MINT);
                toast(sEventCleared + " +" + fmt((int) clearPts));
                spawnPickup(P_STAR);
                if (pickupRnd.nextFloat() < 0.40f) {
                    spawnRandomSpecialPickup();
                }
                playSound(sndPower, 1.3f);
            }
            return;
        }
        if (elapsed < LATE_EVENT_START) {
            return;
        }
        runEventTimer -= dt;
        if (runEventTimer <= 0f) {
            runEventKind = (runEventSeq % RE_COUNT) + 1;
            runEventSeq++;
            runEventLeft = EVENT_DURATION;
            runEventTimer = EVENT_COOLDOWN;
            runEventWaveTimer = 1.3f;
            playSound(sndPower, 1.25f);
            shake = Math.max(shake, 12f);
            switch (runEventKind) {
                case RE_MINE_STORM:
                    toast(sLateMineStorm);
                    spawnLateEventPattern(T_MINE, 3);
                    break;
                case RE_SPLIT_FIELD:
                    toast(sLateSplitField);
                    spawnLateEventPattern(T_SPLIT, 3);
                    break;
                case RE_BLUE_RUSH:
                    toast(sLateBlueRush);
                    spawnLateEventPattern(T_BLUE, 3);
                    break;
                case RE_STAR_FALL:
                    toast(sLateStarFall);
                    for (int s = 0; s < 3; s++) {
                        spawnPickup(P_STAR);
                    }
                    spawnLateEventPattern(T_GREEN, 2);
                    break;
                case RE_GRAVITY_SURGE:
                    toast(sLateGravitySurge);
                    spawnLateEventPattern(T_GRAVITY, 2);
                    spawnPickup(P_STAR);
                    break;
                case RE_SOLAR_FLARE:
                default:
                    toast(sLateSolarFlare);
                    flareCooldown = 0.5f;
                    flareWarnTimer = 0f;
                    flareFireTimer = 0f;
                    spawnLateEventPattern(T_ORANGE, 2);
                    break;
            }
        }
    }

    void updateSolarFlares(float dt) {
        if (flareFireTimer > 0f) {
            flareFireTimer = Math.max(0f, flareFireTimer - dt);
            float hitHalf = 30f + PLAYER_R * 0.72f;
            if (Math.abs(px - flareX1) <= hitHalf || Math.abs(px - flareX2) <= hitHalf) {
                hitLaser();
            }
        } else if (flareWarnTimer > 0f) {
            flareWarnTimer -= dt;
            if (flareWarnTimer <= 0f) {
                flareFireTimer = 0.36f;
                playSound(sndPower, 1.55f);
                shake = Math.max(shake, 16f);
            }
        } else {
            flareCooldown -= dt;
            if (flareCooldown <= 0f) {
                flareCooldown = 2.6f;
                flareWarnTimer = 0.95f;
                float margin = 100f;
                flareX1 = clamp(px + (gameRnd.nextFloat() - 0.5f) * 180f, margin, W - margin);
                float dir = flareX1 < W * 0.5f ? 1f : -1f;
                flareX2 = clamp(flareX1 + dir * (280f + gameRnd.nextFloat() * 140f), margin, W - margin);
                playSound(sndPower, 1.05f);
            }
        }
    }

    void spawnLateEventPattern(int type, int count) {
        for (int i = 0; i < count; i++) {
            int before = obstacles.size();
            spawnObstacle(type);
            if (obstacles.size() > before) {
                Obs o = obstacles.get(obstacles.size() - 1);
                float slotX = W * ((i + 1f) / (count + 1f)) + (gameRnd.nextFloat() - 0.5f) * 90f;
                float minX = o.r + 36f;
                float maxX = W - o.r - 36f;
                o.x = clamp(slotX, minX, maxX);
                if (!GameRules.spawnLaneIsSafe(o.x, px, 155f)) {
                    o.x = clamp(o.x + (o.x < W / 2f ? 210f : -210f), minX, maxX);
                }
                o.y = -o.r - 45f - i * 145f;
                o.warnTimer = Math.max(o.warnTimer, 1.0f);
            }
        }
    }

    void followTarget(float k) {
        // Гравитационные астероиды смещают точку, к которой стремится сфера.
        // Игрок может компенсировать притяжение пальцем.
        float pullX = 0f;
        float pullY = 0f;
        for (int i = 0; i < obstacles.size(); i++) {
            Obs o = obstacles.get(i);
            if (o.type != T_GRAVITY) {
                continue;
            }
            float dx = o.x - px;
            float dy = o.y - py;
            float d2 = dx * dx + dy * dy;
            float range = 340f;
            if (d2 < 1f || d2 > range * range) {
                continue;
            }
            float d = (float) Math.sqrt(d2);
            float strength = 92f * (1f - d / range);
            pullX += dx / d * strength;
            pullY += dy / d * strength;
        }
        if (bossSys.state == BossSystem.FIGHT && bossSys.kind == BOSS_KIND_VORTEX && bossSys.stun <= 0f
                && bossHasArrived()) {
            float dx = (W / 2f) - px;
            float dy = bossStopY() - py;
            float d2 = dx * dx + dy * dy;
            if (d2 > 1f) {
                float d = (float) Math.sqrt(d2);
                // Импульс «притянуло—отпустило»: короткий, но заметный рывок к центру.
                float strength = bossPullPulseTimer > 0f ? 235f : 75f;
                pullX += (dx / d) * strength;
                pullY += (dy / d) * (strength * 0.4f);
            }
        }
        float pullLen = (float) Math.sqrt(pullX * pullX + pullY * pullY);
        float pullCap = bossPullPulseTimer > 0f ? 260f : 132f;
        if (pullLen > pullCap) {
            pullX *= pullCap / pullLen;
            pullY *= pullCap / pullLen;
        }
        px += (targetX + pullX - px) * k;
        py += (targetY + pullY - py) * k;
    }

    float slowFactor() {
        if (bossSlowMoTimer > 0f) {
            return 0.20f;
        }
        return slowTimer > 0f ? SLOW_SCALE : 1f;
    }

    float scoreFactor() {
        float f = scoreMult * closeMult * bossMult * levelMult
                * (hardcoreMode ? HARDCORE_MULT : 1f)
                * (doubleTimer > 0f ? progress.temporaryMultiplier() : 1f);
        f = Math.min(f, 25000f);
        if (state == ST_PLAY) {
            runMaxOverallMult = Math.max(runMaxOverallMult, f);
        }
        return f;
    }

    void updateObstacles(float dt) {
        float sdt = dt * slowFactor();
        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obs o = obstacles.get(i);

            if (o.boss) {
                float stopY = bossStopY();
                if (bossDashTimer > 0f) {
                    o.vy = 0f;
                    o.vx = 0f;
                } else {
                    // Плавное торможение при входе на арену
                    if (o.y < stopY) {
                        float dist = stopY - o.y;
                        o.vy = Math.max(90f, o.baseVy * clamp(dist / 220f, 0.25f, 1f));
                    } else {
                        o.vy = 0f;
                    }
                    o.vx = 0f;
                }
            } else if (o.type == T_ORANGE) {
                o.burstPhase += sdt;
                if (o.burstPhase >= 1.05f) {
                    o.burstPhase -= 1.05f;
                }
                o.vy = o.baseVy * (o.burstPhase < 0.30f ? 2.15f : 0.28f);
            } else if (o.type == T_VIOLET) {
                float desired = clamp((px - o.x) * 0.9f, -70f, 70f);
                o.vx += (desired - o.vx) * Math.min(1f, sdt * 1.1f);
                o.vy = o.baseVy;
            } else if (o.type == T_MINE) {
                if (!o.mineArmed) {
                    o.vy = o.baseVy * 0.72f;
                    if (dist2(o.x, o.y, px, py) <= MINE_TRIGGER_R * MINE_TRIGGER_R) {
                        o.mineArmed = true;
                        o.fuse = 0f;
                        buzz(16);
                        playSound(sndPower, 1.8f);
                    }
                } else {
                    o.fuse += sdt;
                    o.vy *= 0.12f;
                    o.vx *= 0.12f;
                    if (o.fuse >= MINE_FUSE_TIME) {
                        explode(o.x, o.y, 32, o.color);
                        addParticle(o.x, o.y, 0f, 0f, 0.36f, MINE_BLAST_R, C_RED, 0f, 4);
                        playSound(sndHit, 0.85f);
                        shake = Math.max(shake, 20f);
                        flash = 0.25f;
                        float blastR = MINE_BLAST_R + PLAYER_R;
                        if (dist2(o.x, o.y, px, py) <= blastR * blastR) {
                            hit(o);
                        } else {
                            float pts = award(70f);
                            addScorePop(o.x, o.y, "+" + fmt((int) pts), C_LIME);
                            combo++;
                            comboTimer = 1.8f + progress.comboExtraTime();
                        }
                        obstacles.remove(i);
                        continue;
                    }
                }
            } else {
                o.vy = o.baseVy;
            }

            o.y += o.vy * sdt;
            if (!o.boss) {
                o.x += o.vx * sdt;
            }

            if (o.type == T_SPLIT && o.canSplit && o.y >= o.splitY) {
                obstacles.remove(i);
                spawnSplitFragments(o);
                continue;
            }

            if (o.type == T_GREEN) {
                if (o.x < o.r + 8f) {
                    o.x = o.r + 8f;
                    o.vx = Math.abs(o.vx);
                    bounceOff(o);
                } else if (o.x > W - o.r - 8f) {
                    o.x = W - o.r - 8f;
                    o.vx = -Math.abs(o.vx);
                    bounceOff(o);
                }
            } else {
                if (o.x < o.r + 8f) {
                    o.x = o.r + 8f;
                    if (o.vx < 0f) {
                        o.vx = 0f;
                    }
                } else if (o.x > W - o.r - 8f) {
                    o.x = W - o.r - 8f;
                    if (o.vx > 0f) {
                        o.vx = 0f;
                    }
                }
            }

            if (o.bounceFlash > 0f) {
                o.bounceFlash = Math.max(0f, o.bounceFlash - dt * 3.5f);
            }
            o.warnTimer = Math.max(0f, o.warnTimer - dt);
            o.rot += o.vrot * sdt;

            if (o.y > -o.r && o.y < worldH + o.r) {
                if (o.type == T_BLUE && rnd.nextFloat() < 0.20f) {
                    addParticle(o.x + (rnd.nextFloat() - 0.5f) * 12f, o.y - o.r * 0.45f,
                            (rnd.nextFloat() - 0.5f) * 16f, -50f, 0.22f, 3.2f, C_CYAN, 0f, 0);
                } else if (o.type == T_ORANGE && o.burstPhase < 0.30f && rnd.nextFloat() < 0.35f) {
                    addParticle(o.x + (rnd.nextFloat() - 0.5f) * 14f, o.y - o.r * 0.35f,
                            (rnd.nextFloat() - 0.5f) * 26f, -90f, 0.26f, 4.2f, C_ORANGE, 0f, 0);
                } else if (o.type == T_GRAVITY && rnd.nextFloat() < 0.15f) {
                    float a = rnd.nextFloat() * 6.2831853f;
                    float d = o.r * (1.1f + rnd.nextFloat() * 0.7f);
                    addParticle(o.x + (float) Math.cos(a) * d, o.y + (float) Math.sin(a) * d,
                            -(float) Math.cos(a) * 70f, -(float) Math.sin(a) * 70f, 0.30f, 2.8f, C_VIOLET, 0f, 0);
                }
            }

            if (!o.passed && o.y > py + PLAYER_R * 0.5f) {
                o.passed = true;
                runDodged++;
                if (countsPersistentProgress()) {
                    progress.dodged++;
                }
                float dx = Math.abs(o.x - px);
                // В фазе или при обычном уклонении без урона засчитываем комбо
                if ((phaseTimer > 0f || invuln <= 0f) && dx < o.r + PLAYER_R + 92f) {
                    combo++;
                    if (combo > runMaxCombo) {
                        runMaxCombo = combo;
                    }
                    if (countsPersistentProgress() && combo > progress.bestCombo) {
                        progress.bestCombo = combo;
                    }
                    comboTimer = 2.2f + progress.comboExtraTime();
                    comboPop = 1f;
                    if (!hintComboShown) {
                        hintComboShown = true;
                        prefs.edit().putBoolean("hint_combo", true).apply();
                        toast(sHintCombo);
                    }
                    closeMult = Math.min(CLOSE_MULT_CAP, closeMult + progress.closeMultiplierStep());
                    float comboPoints = award(5f * combo);
                    addScorePop(o.x, py - 70f, "+" + fmt((int) comboPoints), C_GOLD);
                    for (int k = 0; k < 3; k++) {
                        addParticle(o.x + (rnd.nextFloat() - 0.5f) * o.r,
                                py - 10f + (rnd.nextFloat() - 0.5f) * 30f,
                                (rnd.nextFloat() - 0.5f) * 130f,
                                -40f - rnd.nextFloat() * 90f,
                                0.35f + rnd.nextFloat() * 0.30f,
                                2f + rnd.nextFloat() * 3f,
                                0xCCFFD75E, 0f);
                    }
                }
            }

            if (phaseTimer > 0f && !o.boss && !o.phaseScored && state == ST_PLAY) {
                float pr = o.r + PLAYER_R * 0.9f;
                if (dist2(o.x, o.y, px, py) < pr * pr) {
                    o.phaseScored = true;
                    combo++;
                    if (combo > runMaxCombo) {
                        runMaxCombo = combo;
                    }
                    if (countsPersistentProgress() && combo > progress.bestCombo) {
                        progress.bestCombo = combo;
                    }
                    comboTimer = 2.2f + progress.comboExtraTime();
                    comboPop = 1f;
                    float pts = award(85f);
                    addScorePop(o.x, o.y - 30f, sPhaseShiftBonus + " +" + fmt((int) pts), C_VIOLET);
                    explode(o.x, o.y, 14, C_VIOLET);
                    playSound(sndCoin, 1.35f);
                    buzz(12);
                }
            }

            if (phaseTimer <= 0f && invuln <= 0f && state == ST_PLAY) {
                if (o.boss && !bossBodyIsDangerous(o)) {
                    continue;
                }
                float rr = o.r * 0.80f + PLAYER_R * 0.80f;
                if (dist2(o.x, o.y, px, py) < rr * rr) {
                    boolean survivesShield = (o.type == T_ARMOR || o.boss)
                            && shieldCharges > 0 && !zenMode;
                    if (o.type == T_ARMOR && !o.boss && survivesShield) {
                        o.armorHits = GameRules.nextArmorHits(o.armorHits);
                        o.bounceFlash = 1f;
                        toast(sArmorCracked);
                        hit(o);
                        continue;
                    }
                    if (o.boss) {
                        hitBossBody(o);
                        continue;
                    }
                    if (!survivesShield) {
                        obstacles.remove(i);
                    }
                    hit(o);
                    continue;
                }
            }
            if (o.y - o.r > worldH + 100f) {
                obstacles.remove(i);
            }
        }
    }

    boolean bossHasArrived() {
        Obs boss = findBossObs();
        return bossSys.state == BossSystem.FIGHT
                && boss != null && boss.y >= bossStopY() - 1f;
    }

    boolean bossBodyIsDangerous(Obs boss) {
        return bossSys.state == BossSystem.FIGHT && boss.y >= bossStopY() - 1f;
    }

    /** Контакт с телом титана: урон, отброс игрока и короткая отдача босса. */
    void hitBossBody(Obs boss) {
        if (invuln > 0f || phaseTimer > 0f || state != ST_PLAY) {
            return;
        }
        hit(boss);
        float dx = px - boss.x;
        float dy = py - boss.y;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d < 1f) {
            dx = 0f;
            dy = 1f;
            d = 1f;
        }
        float push = 140f;
        float nx = clamp(px + dx / d * push, PLAYER_R + 6f, W - PLAYER_R - 6f);
        float ny = clamp(py + dy / d * push, playerMinY(), playerMaxY());
        px = nx;
        py = ny;
        targetX = nx;
        targetY = ny;
        boss.bounceFlash = 1f;
        bossSys.recoil = Math.max(bossSys.recoil, 0.4f);
    }

    void updatePickups(float dt) {
        float sdt = dt * slowFactor();
        float magScale = progress.magnetRadiusScale();
        for (int i = pickups.size() - 1; i >= 0; i--) {
            Pickup p = pickups.get(i);
            boolean pulled = false;
            float dx = px - p.x;
            float dy = py - p.y;
            float d2 = dx * dx + dy * dy;
            float d = (float) Math.sqrt(Math.max(1f, d2));
            float passiveRadius = 135f * magScale;
            if (magnetTimer > 0f) {
                // Стремительно притягивает добычу со всего экрана к сфере игрока
                float boost = 1f + 0.65f * (1f - Math.min(1f, d / 850f));
                float sp = 540f * magScale * boost;
                p.x += dx / d * sp * dt;
                p.y += dy / d * sp * dt;
                pulled = true;
                if (rnd.nextFloat() < dt * 8f) {
                    addParticle(p.x, p.y, (rnd.nextFloat() - 0.5f) * 50f,
                            (rnd.nextFloat() - 0.5f) * 50f,
                            0.25f + rnd.nextFloat() * 0.25f,
                            2.2f + rnd.nextFloat() * 2.2f, C_MAGENTA, 0f);
                }
            } else if (d < passiveRadius) {
                float sp = 320f * (1f - d / passiveRadius * 0.55f) * magScale;
                p.x += dx / d * sp * dt;
                p.y += Math.max(p.vy * sdt, dy / d * sp * dt);
                pulled = true;
            }
            if (!pulled) {
                p.y += p.vy * sdt;
            }
            p.rot += dt * 150f;

            float rr = p.r + PLAYER_R * 0.85f;
            if (dist2(p.x, p.y, px, py) < rr * rr) {
                pickups.remove(i);
                collect(p);
                continue;
            }
            if (p.y - p.r > worldH + 80f) {
                pickups.remove(i);
            }
        }
    }

    /** Multi-stage epic boss encounter with unique attack patterns, conduits, and essence harvesting. */
    void updateBossMechanics(float realDt, float worldDt) {
        if (bossSys.state == BossSystem.IDLE) {
            return;
        }
        if (bossSys.state == BossSystem.DEATH) {
            updateBossDeath(realDt);
            return;
        }
        if (bossSys.state == BossSystem.REWARD) {
            updateBossReward(realDt);
            return;
        }

        Obs boss = findBossObs();
        if (boss == null) {
            cleanBossState();
            return;
        }

        // Анимация запаздывающего урона полосы HP (Ghost Bar) и вспышки срыва
        if (bossGhostDelay > 0f) {
            bossGhostDelay -= realDt;
        } else if (bossGhostHp > bossSys.hp) {
            bossGhostHp = Math.max(bossSys.hp, bossGhostHp - realDt * 1.8f);
        } else {
            bossGhostHp = bossSys.hp;
        }
        bossBreakFlash = Math.max(0f, bossBreakFlash - realDt * 2.2f);
        bossStrikeFlashTimer = Math.max(0f, bossStrikeFlashTimer - realDt);

        // ENTER: титан входит на арену, урона и атак нет.
        if (bossSys.state == BossSystem.ENTER) {
            bossEnterTimer += realDt;
            if (bossCardTimer > 0f) {
                bossCardTimer -= realDt;
            }
            bossWobble = (float) Math.sin(time * 3f) * 4f;
            if (boss.y >= bossStopY()) {
                if (bossSys.stateTimer >= BossRules.ENTER_SECONDS - 0.05f) {
                    shake = 22f;
                    flash = 0.3f;
                    playSound(sndPower, 1.35f);
                }
                bossSys.stateTimer -= realDt;
                if (bossSys.stateTimer <= 0f) {
                    bossSys.enterFight();
                    spawnBossConduits();
                }
            }
            return;
        }

        // BREAK: сегмент HP потерян, титан оглушён.
        if (bossSys.state == BossSystem.BREAK) {
            bossSys.stateTimer -= worldDt;
            bossSys.stun = Math.max(0f, bossSys.stun - worldDt);
            bossSys.recoil = Math.max(0f, bossSys.recoil - worldDt);
            bossWobble = (float) Math.sin(time * 35f) * 14f;
            boss.bounceFlash = Math.max(boss.bounceFlash, 0.6f);
            if (bossSys.stateTimer <= 0f) {
                bossSys.enterFight();
                spawnBossConduits();
            }
            return;
        }

        // FIGHT
        bossSys.decayOverload(worldDt);
        bossSys.recoil = Math.max(0f, bossSys.recoil - worldDt);
        int overloadPct = Math.round(bossSys.overloadRatio() * 100f);
        if (overloadPct != bossOverloadShown) {
            bossOverloadShown = overloadPct;
            bossOverloadText = overloadPct + "%";
        }

        // 1. Оглушение и покачивание босса
        if (bossSys.stun > 0f) {
            bossSys.stun = Math.max(0f, bossSys.stun - worldDt);
            bossWobble = (float) Math.sin(time * 35f) * 14f;
            boss.bounceFlash = Math.max(boss.bounceFlash, 0.6f);
        } else {
            bossWobble = 0f;
            boolean lockHorizontal = (bossSys.kind == BOSS_KIND_PRISM
                    && !bossLaserDual && (bossLaserFireTimer > 0f || (bossLaserAimTimer > 0f
                    && (bossSys.phase == BossSpec.PHASE_THREE || bossLaserAimTimer <= BossRules.PRISM_LOCK))))
                    || (bossSys.kind == BOSS_KIND_NEXUS && bossTurretTimer <= BossRules.TURRET_LOCK)
                    || (bossSys.kind == BOSS_KIND_VORTEX && bossRingTelegraphTimer > 0f);
            if (bossDashTimer <= 0f && !lockHorizontal) {
                BossSpec spec = BossSpec.forKind(bossSys.kind);
                float center = W * 0.5f;
                float target = center + (float) Math.sin(time * spec.moveSpeed + bossSys.stage * 0.31f)
                        * BossSpec.movement(spec.moveAmplitude, spec.moveSpeed, bossSys.phase);
                boss.x += (target - boss.x) * Math.min(1f, worldDt * (1.8f + spec.moveSpeed));
                boss.x = clamp(boss.x, boss.r + 30f, W - boss.r - 30f);
            }
        }
        if (boss.bounceFlash > 0f) {
            boss.bounceFlash = Math.max(0f, boss.bounceFlash - worldDt * 2.6f);
        }

        // 2. Резонаторы перегрузки (Conduits)
        conduitArcTimer = Math.max(0f, conduitArcTimer - worldDt);
        bossRingTelegraphTimer = Math.max(0f, bossRingTelegraphTimer - worldDt);
        bossGridTelegraphTimer = Math.max(0f, bossGridTelegraphTimer - worldDt);
        // Телеграф закончился — превращаем его в настоящую атаку.
        if (bossRingPending && bossRingTelegraphTimer <= 0f) {
            bossRingPending = false;
            spawnVortexRing(boss);
        }
        if (bossGridPending && bossGridTelegraphTimer <= 0f) {
            bossGridPending = false;
            bossGridFireTimer = 0.48f;
            playSound(sndPower, 1.15f);
            shake = 14f;
        }
        for (int i = bossTelegraphs.size() - 1; i >= 0; i--) {
            BossTelegraph telegraph = bossTelegraphs.get(i);
            telegraph.life -= worldDt;
            if (telegraph.life <= 0f) {
                bossTelegraphPool.add(bossTelegraphs.remove(i));
            }
        }
        boolean respawnConduits = false;
        for (int i = 0; i < bossConduits.size(); i++) {
            BossConduit c = bossConduits.get(i);
            c.pulse += worldDt * 3.5f;
            c.appearAnim = Math.min(1f, c.appearAnim + worldDt * 3f);
            if (c.active) {
                continue;
            }
            // Узлы плавно дрейфуют по горизонтали, сохраняя безопасную дистанцию от краёв.
            c.x += c.vx * worldDt;
            float margin = c.r + 34f;
            if (c.x < margin) {
                c.x = margin;
                c.vx = Math.abs(c.vx);
            } else if (c.x > W - margin) {
                c.x = W - margin;
                c.vx = -Math.abs(c.vx);
            }
            c.life -= worldDt;
            if (c.life <= 0f) {
                // Узел не успели собрать — набор переспавнивается в безопасных точках.
                respawnConduits = true;
                continue;
            }
            if (dist2(px, py, c.x, c.y) <= (c.r + PLAYER_R) * (c.r + PLAYER_R)) {
                c.active = true;
                c.life = 0f;
                if (!hintBossConduitShown) {
                    hintBossConduitShown = true;
                    prefs.edit().putBoolean("hint_boss_conduit", true).apply();
                    toast(sBossHintConduit);
                }
                int chainBonusStep = 0;
                if (c.index == bossConduitExpected) {
                    chainBonusStep = c.index;
                    bossConduitExpected++;
                    while (bossConduitExpected < bossConduits.size()
                            && bossConduits.get(bossConduitExpected).active) {
                        bossConduitExpected++;
                    }
                } else if (c.index > bossConduitExpected) {
                    while (bossConduitExpected < bossConduits.size()
                            && bossConduits.get(bossConduitExpected).active) {
                        bossConduitExpected++;
                    }
                }
                conduitArcX = c.x;
                conduitArcY = c.y;
                conduitArcTimer = 0.45f;
                boss.bounceFlash = 0.85f;
                combo++;
                if (combo > runMaxCombo) {
                    runMaxCombo = combo;
                }
                if (countsPersistentProgress() && combo > progress.bestCombo) {
                    progress.bestCombo = combo;
                }
                comboTimer = 2.2f + progress.comboExtraTime();
                comboPop = 1f;
                explode(c.x, c.y, 22, chainBonusStep > 0 ? C_GOLD : C_CYAN);
                playSound(sndCoin, 1.25f + chainBonusStep * 0.14f);
                buzz(18);
                float chainMult = 1f + chainBonusStep * 0.35f;
                float pts = award(250f * progress.conduitDamageScale() * chainMult);
                String popTxt = chainBonusStep > 0
                        ? String.format(sConduitChain, chainBonusStep + 1) + " +" + fmt((int) pts)
                        : "+" + fmt((int) pts);
                addScorePop(c.x, c.y - 35f, popTxt, chainBonusStep > 0 ? C_GOLD : C_CYAN);
                float ovGain = BossRules.conduitOverload(progress.conduitDamageScale())
                        + BossRules.conduitChainBonus(chainBonusStep);
                bossSys.addOverload(ovGain);
            }
        }
        if (respawnConduits && !bossSys.isOverloaded()) {
            spawnBossConduits();
        }

        // 3. Перегрузка 100% → BREAK: сегмент HP, оглушение и очистка арены.
        if (bossSys.isOverloaded()) {
            triggerBossBreak(boss);
            return;
        }

        // 4. Атаки босса (если не оглушён и не в отдаче)
        if (bossSys.stun <= 0f && bossSys.recoil <= 0f) {
            updateBossAttacks(boss, worldDt);
            if (state != ST_PLAY) {
                return;
            }
        }

        // 5. Обновление снарядов босса
        updateBossProjectiles(boss, worldDt);
    }

    /** Сегмент HP потерян: BREAK, очистка пуль и кондуитов. */
    void triggerBossBreak(Obs boss) {
        conduitArcX = boss.x;
        conduitArcY = boss.y;
        if (!bossConduits.isEmpty()) {
            BossConduit last = bossConduits.get(bossConduits.size() - 1);
            conduitArcX = last.x;
            conduitArcY = last.y;
        }
        conduitArcTimer = 0.65f;
        playSound(sndHit, 1.35f);
        playSound(sndPower, 1.4f);
        shake = 28f;
        flash = 0.45f;
        bossSys.hp--;
        bossSys.phase = BossRules.phaseForHp(bossSys.hp, bossSys.maxHp);
        if (countsPersistentProgress()) {
            progress.bossPhasesBroken++;
        }
        bossBreakFlash = 1.0f;
        bossGhostDelay = 0.55f;
        bossOverloadShown = 0;
        bossOverloadText = "0%";
        // Сбиваем текущую атаку: после BREAK босс начинает паттерн заново.
        bossLaserAimTimer = 0f;
        bossLaserFireTimer = 0f;
        bossLaserDual = false;
        bossLaserAngle = 90f;
        bossDashWarnTimer = 0f;
        bossDashTimer = 0f;
        bossDashLegsLeft = 0;
        bossBarrierWarnTimer = 0f;
        bossBarrierFireTimer = 0f;
        bossRingTelegraphTimer = 0f;
        bossRingPending = false;
        bossGridTelegraphTimer = 0f;
        bossGridFireTimer = 0f;
        bossGridPending = false;
        bossPullPulseTimer = 0f;
        bossTurretTimer = 0.85f;
        clearBossTelegraphs();
        explode(boss.x, boss.y, 50, boss.color);
        addScorePop(boss.x, boss.y + 40f, sBossConduitLinked, C_GOLD);
        clearBossBullets();
        clearBossConduits();

        if (bossSys.hp <= 0) {
            bossSys.beginDeath();
            bossDeathTimer = 0f;
            bossSlowMoTimer = 1.0f;
        } else {
            bossSys.beginBreak(BossRules.breakStun(progress.conduitStunBonus()));
        }
    }

    void updateBossAttacks(Obs boss, float dt) {
        switch (bossSys.kind) {
            case BOSS_KIND_PRISM: // Прицельный луч из кристалла / парные линзы / сканирующий свип
                boolean prismPhaseTwo = bossSys.phase >= BossSpec.PHASE_TWO;
                boolean prismPhaseThree = bossSys.phase == BossSpec.PHASE_THREE;
                bossLaserY = boss.y + boss.r * 0.45f;
                if (bossLaserFireTimer > 0f) {
                    bossLaserFireTimer -= dt;
                    if (prismPhaseThree) {
                        // Луч 62°→118°: сканирующий орбитальный луч через зону игрока
                        float sweep = 1f - clamp(bossLaserFireTimer / 0.85f, 0f, 1f);
                        bossLaserAngle = 62f + sweep * 56f;
                        if (bossLaserHitsPlayer(boss.x, bossLaserY, bossLaserAngle)) {
                            hitLaser();
                        }
                    } else if (bossLaserDual) {
                        if (py > bossLaserY && (Math.abs(px - bossLaserX) < bossLaserWidth + PLAYER_R * 0.72f
                                || Math.abs(px - bossLaserX2) < bossLaserWidth + PLAYER_R * 0.72f)) {
                            hitLaser();
                        }
                    } else if (bossLaserHitsPlayer(boss.x, bossLaserY, bossLaserAngle)) {
                        hitLaser();
                    }
                } else if (bossLaserAimTimer > 0f) {
                    bossLaserAimTimer -= dt;
                    if (!prismPhaseThree && !bossLaserDual) {
                        // Первую часть телеграфа прицел ведёт игрока, последние 0.34 с фиксируется для честного рывка.
                        if (bossLaserAimTimer > BossRules.PRISM_LOCK) {
                            bossLaserTargetX = px;
                            bossLaserTargetY = py;
                        }
                        float aimAngle = (float) Math.toDegrees(
                                Math.atan2(Math.max(80f, bossLaserTargetY - bossLaserY), bossLaserTargetX - boss.x));
                        bossLaserAngle = clamp(aimAngle, 52f, 128f);
                    }
                    if (bossLaserAimTimer <= 0f) {
                        bossLaserFireTimer = prismPhaseThree ? 0.85f : 0.48f;
                        playSound(sndPower, 1.6f);
                        shake = 20f;
                    }
                }

                boss.bossShotTimer -= dt;
                if (boss.bossShotTimer <= 0f) {
                    int numShards = BossSpec.shardCount(bossSys.phase);
                    float spread = prismPhaseThree ? 110f : (prismPhaseTwo ? 90f : 70f);
                    float startAngle = -spread / 2f;
                    float step = spread / (numShards - 1);
                    float spd = BossRules.effectiveBulletSpeedForStage(
                            boss.bossStage, mode, bossSys.eliteTier);

                    for (int s = 0; s < numShards; s++) {
                        BossBullet b = obtainBossBullet();
                        if (b == null) {
                            break;
                        }
                        float angle = (float) Math.toRadians(90f + startAngle + s * step);
                        b.x = boss.x;
                        b.y = boss.y + boss.r * 0.7f;
                        b.vx = (float) Math.cos(angle) * spd;
                        b.vy = (float) Math.sin(angle) * spd;
                        b.r = 16f;
                        b.color = boss.color;
                        b.kind = (s == numShards / 2) ? BULLET_REFLECTABLE : BULLET_NORMAL;
                        b.split = prismPhaseThree && b.kind == BULLET_NORMAL;
                        b.splitTimer = 0.65f + s * 0.04f;
                        if (b.kind == BULLET_REFLECTABLE) {
                            b.r = 24f;
                            b.color = C_GOLD;
                        }
                        addBossBullet(b);
                    }
                    boss.bossShotTimer = BossSpec.attackInterval(2.3f, bossSys.phase);
                    if (bossLaserAimTimer <= 0f && bossLaserFireTimer <= 0f) {
                        bossLaserAimTimer = Math.max(0.55f, BossRules.telegraphForStage(boss.bossStage));
                        bossLaserDual = prismPhaseTwo && !prismPhaseThree;
                        if (prismPhaseThree) {
                            bossLaserX = boss.x;
                            bossLaserAngle = 62f;
                        } else if (bossLaserDual) {
                            bossLaserAngle = 90f;
                            float center = BossRules.lensCenter(px, boss.r + 30f, W);
                            bossLaserX = center - BossRules.LENS_OFFSET;
                            bossLaserX2 = center + BossRules.LENS_OFFSET;
                        } else {
                            bossLaserTargetX = px;
                            bossLaserTargetY = py;
                            bossLaserAngle = clamp((float) Math.toDegrees(
                                    Math.atan2(Math.max(80f, bossLaserTargetY - bossLaserY), bossLaserTargetX - boss.x)),
                                    52f, 128f);
                        }
                    }
                }
                break;

            case BOSS_KIND_VORTEX: // Спирали + притяжение + отражаемые ядра + кольцо с разрывами
                boolean vortexPhaseTwo = bossSys.phase >= BossSpec.PHASE_TWO;
                boolean vortexPhaseThree = bossSys.phase == BossSpec.PHASE_THREE;

                bossSpiralTimer -= dt;
                if (bossSpiralTimer <= 0f) {
                    bossSpiralTimer = vortexPhaseThree ? 0.14f : (vortexPhaseTwo ? 0.18f : 0.22f);
                    bossSpiralAngle += vortexPhaseThree ? 30f : 24f;
                    int arms = BossSpec.spiralArms(bossSys.phase);
                    for (int arm = 0; arm < arms; arm++) {
                        BossBullet b = obtainBossBullet();
                        if (b == null) {
                            break;
                        }
                        float rad = (float) Math.toRadians(bossSpiralAngle + arm * (360f / arms));
                        b.x = boss.x;
                        b.y = boss.y + boss.r * 0.5f;
                        float spd = BossRules.effectiveBulletSpeedForStage(
                                boss.bossStage, mode, bossSys.eliteTier);
                        b.vx = (float) Math.cos(rad) * spd;
                        b.vy = Math.max(120f, (float) Math.sin(rad) * spd + 160f);
                        b.r = 14f;
                        b.color = (arm == 0) ? C_MAGENTA : C_VIOLET;
                        b.kind = BULLET_SPIRAL;
                        addBossBullet(b);
                    }
                }

                // Импульс «притянуло—отпустило» и отражаемое ядро (золотое ядро доступно с 1-й фазы!).
                bossPullPulseTimer = Math.max(0f, bossPullPulseTimer - dt);
                bossCoreTimer -= dt;
                if (bossCoreTimer <= 0f) {
                    bossCoreTimer = vortexPhaseTwo ? 4.4f : 5.4f;
                    if (vortexPhaseTwo) {
                        bossPullPulseTimer = 0.65f;
                    }
                    spawnVortexCore(boss);
                }

                // Кольцо с двумя безопасными разрывами (фаза 3).
                if (vortexPhaseThree) {
                    bossRingCooldown -= dt;
                    if (bossRingCooldown <= 0f && bossRingTelegraphTimer <= 0f && !bossRingPending) {
                        bossRingCooldown = 4.6f;
                        bossRingPending = true;
                        bossRingTelegraphTimer = 0.85f;
                        bossRingAlternate = !bossRingAlternate;
                        bossRingAxis = BossRules.ringAxis(boss.x, W, bossRingAlternate);
                        playSound(sndPower, 1.1f);
                    }
                }
                break;

            case BOSS_KIND_STRIKER: // Тараны с ударом о дно арены, сменные световые барьеры, ударная волна
                boolean strikerPhaseTwo = bossSys.phase >= BossSpec.PHASE_TWO;
                boolean strikerPhaseThree = bossSys.phase == BossSpec.PHASE_THREE;

                updateStrikerBarriers(dt);

                if (bossDashTimer > 0f) {
                    bossDashTimer -= dt;
                    boss.x = bossDashX;
                    float dashProgress = 1f - clamp(bossDashTimer / 0.72f, 0f, 1f);
                    if (dashProgress < 0.45f) {
                        float t = dashProgress / 0.45f;
                        boss.y = bossDashStartY + (bossDashTargetY - bossDashStartY) * (t * t);
                    } else {
                        if (!bossDashImpacted) {
                            bossDashImpacted = true;
                            boss.y = bossDashTargetY;
                            bossStrikeFlashTimer = 0.45f;
                            bossStrikeX = boss.x;
                            bossStrikeY = boss.y;
                            shake = Math.max(shake, 28f);
                            playSound(sndHit, 1.55f);
                            buzz(38);
                            explode(boss.x, boss.y, 26, C_GOLD);
                            if (strikerPhaseThree) {
                                spawnStrikerShockwave(boss);
                            }
                        }
                        float t = (dashProgress - 0.45f) / 0.55f;
                        float ease = 1f - (1f - t) * (1f - t);
                        boss.y = bossDashTargetY - (bossDashTargetY - bossDashStartY) * ease;
                    }
                    if (dist2(boss.x, boss.y, px, py) < (boss.r + PLAYER_R) * (boss.r + PLAYER_R)) {
                        hitBossBody(boss);
                    }
                    if (bossDashTimer <= 0f) {
                        boss.y = bossDashStartY;
                        if (bossDashLegsLeft > 0) {
                            // Двойной рывок: полноценный второй телеграф и атака на позицию игрока.
                            bossDashLegsLeft--;
                            bossDashWarnTimer = 0.48f;
                            bossDashX = clamp(px, boss.r + 40f, W - boss.r - 40f);
                            queueBossTelegraph(BossTelegraph.DASH, bossDashX, bossStopY(), 140f,
                                    bossDashWarnTimer);
                            playSound(sndHit, 1.15f);
                        }
                    }
                } else if (bossDashWarnTimer > 0f) {
                    bossDashWarnTimer -= dt;
                    if (bossDashWarnTimer <= 0f) {
                        bossDashTimer = 0.72f;
                        bossDashImpacted = false;
                        boss.x = bossDashX;
                        bossDashStartY = boss.y;
                        bossDashTargetY = groundY() - 55f;
                        playSound(sndHit, 1.4f);
                        shake = 22f;
                    }
                } else {
                    boss.bossShotTimer -= dt;
                    if (boss.bossShotTimer <= 0f) {
                        bossDashWarnTimer = Math.max(0.50f, BossRules.telegraphForStage(boss.bossStage));
                        bossDashX = clamp(px, boss.r + 40f, W - boss.r - 40f);
                        bossDashLegsLeft = strikerPhaseTwo ? 1 : 0;
                        queueBossTelegraph(BossTelegraph.DASH, bossDashX, bossStopY(), 140f,
                                bossDashWarnTimer);
                        boss.bossShotTimer = 3.1f;

                        int bladeCount = strikerPhaseThree ? 4 : 2;
                        for (int blade = 0; blade < bladeCount; blade++) {
                            BossBullet b = obtainBossBullet();
                            if (b == null) {
                                break;
                            }
                            b.x = boss.x;
                            b.y = boss.y + boss.r * 0.6f;
                            float side = blade % 2 == 0 ? -1f : 1f;
                            // Две пары веером, чтобы внутренние клинки не прятались за внешними.
                            b.vx = side * (blade >= 2 ? 145f : (strikerPhaseThree ? 350f : 280f));
                            b.vy = blade >= 2 ? 365f : 260f;
                            b.r = 22f;
                            b.color = C_GOLD;
                            b.kind = BULLET_REFLECTABLE;
                            addBossBullet(b);
                        }
                    }
                }
                break;

            case BOSS_KIND_NEXUS: // Турели, сменная решётка, радиальный залп, мины
            default:
                boolean nexusPhaseTwo = bossSys.phase >= BossSpec.PHASE_TWO;
                boolean nexusPhaseThree = bossSys.phase == BossSpec.PHASE_THREE;

                // Две орбитальные турели стреляют по игроку.
                if (bossTurretTimer > BossRules.TURRET_LOCK) {
                    bossTurretAngle += dt * 65f;
                    turretTargetX = px;
                    turretTargetY = py;
                }
                bossTurretTimer -= dt;
                if (bossTurretTimer <= 0f) {
                    bossTurretTimer = nexusPhaseThree ? 0.95f : 1.35f;
                    spawnNexusTurretShots(boss);
                }

                // Сменная лазерная решётка: чередуются две схемы каналов, чтобы игрок не стоял на месте.
                if (nexusPhaseTwo) {
                    bossGridFireTimer = Math.max(0f, bossGridFireTimer - dt);
                    if (bossGridFireTimer > 0f && bossGridFireHitsPlayer()) {
                        hitLaser();
                    }
                    bossGridCooldown -= dt;
                    if (bossGridCooldown <= 0f && bossGridTelegraphTimer <= 0f
                            && bossGridFireTimer <= 0f && !bossGridPending) {
                        bossGridAlt = !bossGridAlt;
                        bossGridCooldown = 4.6f;
                        bossGridPending = true;
                        bossGridTelegraphTimer = 0.75f;
                        queueBossTelegraph(BossTelegraph.GRID, boss.x, bossStopY(),
                                bossGridColumnHalf(), 0.75f);
                        playSound(sndPower, 1.05f);
                    }
                }

                // Медленные мины (фаза 3).
                if (nexusPhaseThree) {
                    bossMineTimer -= dt;
                    if (bossMineTimer <= 0f) {
                        bossMineTimer = 3.4f;
                        spawnNexusMine(boss);
                    }
                }

                boss.bossShotTimer -= dt;
                if (boss.bossShotTimer <= 0f) {
                    int columns = bossSys.phase == BossSpec.PHASE_ONE ? 5 : 3;
                    int half = columns / 2;
                    for (int s = -half; s <= half; s++) {
                        BossBullet b = obtainBossBullet();
                        if (b == null) {
                            break;
                        }
                        b.x = boss.x + s * 30f;
                        b.y = boss.y + boss.r * 0.7f;
                        b.vx = s * 65f;
                        b.vy = BossRules.effectiveBulletSpeedForStage(
                                boss.bossStage, mode, bossSys.eliteTier);
                        b.r = 17f;
                        b.color = boss.color;
                        b.kind = (s == 0) ? BULLET_REFLECTABLE : BULLET_NORMAL;
                        b.split = false;
                        if (b.kind == BULLET_REFLECTABLE) {
                            b.r = 24f;
                            b.color = C_GOLD;
                        }
                        addBossBullet(b);
                    }
                    if (nexusPhaseTwo) {
                        for (int s = 0; s < 12; s++) {
                            BossBullet b = obtainBossBullet();
                            if (b == null) break;
                            float angle = (float) Math.toRadians(s * 30f + bossSpiralAngle);
                            b.x = boss.x;
                            b.y = boss.y + boss.r * 0.5f;
                            float spd = BossRules.effectiveBulletSpeedForStage(
                                    boss.bossStage, mode, bossSys.eliteTier) * 0.72f;
                            b.vx = (float) Math.cos(angle) * spd;
                            b.vy = (float) Math.sin(angle) * spd;
                            b.kind = s == 0 ? BULLET_REFLECTABLE : BULLET_NORMAL;
                            b.r = b.kind == BULLET_REFLECTABLE ? 24f : 13f;
                            b.color = b.kind == BULLET_REFLECTABLE ? C_GOLD : boss.color;
                            b.split = false;
                            addBossBullet(b);
                        }
                    }
                    bossSpiralAngle += 17f;
                    boss.bossShotTimer = BossSpec.attackInterval(1.8f, bossSys.phase);
                }
                break;
        }
    }

    // ---------------------------------------------------------------------
    // Паттерны титанов: снаряды, кольца, решётка, барьеры и мины
    // ---------------------------------------------------------------------

    /** Попадает ли луч из точки (ox, oy) под углом angleDeg в игрока. */
    boolean bossLaserHitsPlayer(float ox, float oy, float angleDeg) {
        double rad = Math.toRadians(angleDeg);
        float dx = (float) Math.cos(rad);
        float dy = (float) Math.sin(rad);
        float rx = px - ox;
        float ry = py - oy;
        float along = rx * dx + ry * dy;
        if (along < 0f) {
            return false;
        }
        float perp = Math.abs(rx * dy - ry * dx);
        return perp <= bossLaserWidth + PLAYER_R * 0.72f;
    }

    /** Кольцо Vortex: 32 пули и два честных разрыва, в которых можно переждать. */
    void spawnVortexRing(Obs boss) {
        final int count = 32;
        float spd = BossRules.effectiveBulletSpeedForStage(
                boss.bossStage, mode, bossSys.eliteTier) * 0.92f;
        for (int i = 0; i < count; i++) {
            float degrees = bossRingAxis + i * 360f / count;
            float a = (float) Math.toRadians(degrees);
            if (BossRules.inRingGap(degrees, bossRingAxis)) {
                continue;
            }
            BossBullet b = obtainBossBullet();
            if (b == null) {
                break;
            }
            b.x = boss.x;
            b.y = boss.y + boss.r * 0.4f;
            b.vx = (float) Math.cos(a) * spd;
            b.vy = (float) Math.sin(a) * spd;
            b.r = 15f;
            b.color = C_MAGENTA;
            b.kind = BULLET_NORMAL;
            b.split = false;
            addBossBullet(b);
        }
        explode(boss.x, boss.y, 24, C_MAGENTA);
        shake = 16f;
    }

    /** Золотое ядро Vortex: медленно идёт к игроку, его можно отразить. */
    void spawnVortexCore(Obs boss) {
        BossBullet b = obtainBossBullet();
        if (b == null) {
            return;
        }
        float dx = px - boss.x;
        float dy = py - boss.y;
        float d = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));
        float spd = 190f * BossRules.modeBulletScale(mode);
        b.x = boss.x;
        b.y = boss.y + boss.r * 0.7f;
        b.vx = dx / d * spd;
        b.vy = dy / d * spd;
        b.r = 26f;
        b.color = C_GOLD;
        b.kind = BULLET_REFLECTABLE;
        b.split = false;
        addBossBullet(b);
        playSound(sndPower, 0.9f);
    }

    /** Барьеры Striker: чередуют ширину коридора, предупреждение 0.6 с, затем 0.9 с урона. */
    void updateStrikerBarriers(float dt) {
        if (bossSys.phase < BossSpec.PHASE_TWO) {
            return;
        }
        if (bossBarrierFireTimer > 0f) {
            bossBarrierFireTimer = Math.max(0f, bossBarrierFireTimer - dt);
            if (bossBarrierFireTimer > 0f && (bossBarrierHitsPlayer(bossBarrierX1) || bossBarrierHitsPlayer(bossBarrierX2))) {
                hitLaser();
            }
        } else if (bossBarrierWarnTimer > 0f) {
            bossBarrierWarnTimer -= dt;
            if (bossBarrierWarnTimer <= 0f) {
                bossBarrierFireTimer = 0.9f;
                playSound(sndPower, 1.25f);
                shake = 16f;
            }
        } else {
            bossBarrierCooldown -= dt;
            if (bossBarrierCooldown <= 0f) {
                bossBarrierAlt = !bossBarrierAlt;
                bossBarrierCooldown = 5.0f;
                bossBarrierWarnTimer = 0.60f;
                bossBarrierX1 = W * (bossBarrierAlt ? 0.22f : 0.37f);
                bossBarrierX2 = W * (bossBarrierAlt ? 0.78f : 0.63f);
            }
        }
    }

    boolean bossBarrierHitsPlayer(float barrierX) {
        return Math.abs(px - barrierX) <= bossBarrierHalf() + PLAYER_R * 0.75f
                && py > bossStopY() - 40f;
    }

    /** Ударная волна Striker: радиальное кольцо от точки приземления. */
    void spawnStrikerShockwave(Obs boss) {
        final int count = 18;
        float spd = BossRules.effectiveBulletSpeedForStage(
                boss.bossStage, mode, bossSys.eliteTier) * 0.85f;
        float cx = boss.x;
        float cy = boss.y - boss.r * 0.15f;
        for (int i = 0; i < count; i++) {
            float angle = (float) Math.toRadians(i * 20f);
            BossBullet b = obtainBossBullet();
            if (b == null) {
                break;
            }
            b.x = cx;
            b.y = cy;
            b.vx = (float) Math.cos(angle) * spd;
            b.vy = (float) Math.sin(angle) * spd;
            b.r = 13f;
            b.color = C_GOLD;
            b.kind = BULLET_NORMAL;
            b.split = false;
            addBossBullet(b);
        }
        explode(cx, cy, 24, C_GOLD);
    }

    /** Две турели Nexus стреляют по игроку из орбиты вокруг тела. */
    void spawnNexusTurretShots(Obs boss) {
        float spd = BossRules.effectiveBulletSpeedForStage(
                boss.bossStage, mode, bossSys.eliteTier) * 0.9f;
        for (int turret = 0; turret < 2; turret++) {
            float a = (float) Math.toRadians(bossTurretAngle + turret * 180f);
            float ox = boss.x + (float) Math.cos(a) * boss.r * 1.35f;
            float oy = boss.y + (float) Math.sin(a) * boss.r * 0.95f;
            float dx = turretTargetX - ox;
            float dy = turretTargetY - oy;
            float d = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));
            BossBullet b = obtainBossBullet();
            if (b == null) {
                break;
            }
            b.x = ox;
            b.y = oy;
            b.vx = dx / d * spd;
            b.vy = dy / d * spd;
            b.r = 12f;
            b.color = C_VIOLET;
            b.kind = BULLET_NORMAL;
            b.split = false;
            addBossBullet(b);
        }
    }

    /** Медленная мина Nexus: дрейфует вниз и взрывается веером. */
    void spawnNexusMine(Obs boss) {
        BossBullet b = obtainBossBullet();
        if (b == null) {
            return;
        }
        b.x = clamp(boss.x + (rnd.nextFloat() - 0.5f) * W * 0.55f,
                PLAYER_R + 30f, W - PLAYER_R - 30f);
        b.y = boss.y + boss.r * 0.6f;
        b.vx = 0f;
        b.vy = 70f;
        b.r = 19f;
        b.color = C_VIOLET;
        b.kind = BULLET_MINE;
        b.split = false;
        addBossBullet(b);
    }

    void spawnMineBurst(float x, float y) {
        final int count = 8;
        float spd = 240f * BossRules.modeBulletScale(mode);
        for (int i = 0; i < count; i++) {
            float a = (float) Math.toRadians(i * 45f);
            BossBullet b = obtainBossBullet();
            if (b == null) {
                break;
            }
            b.x = x;
            b.y = y;
            b.vx = (float) Math.cos(a) * spd;
            b.vy = (float) Math.sin(a) * spd;
            b.r = 11f;
            b.color = C_VIOLET;
            b.kind = BULLET_NORMAL;
            b.split = false;
            addBossBullet(b);
        }
        explode(x, y, 18, C_VIOLET);
        addParticle(x, y, 0f, 0f, 0.30f, 150f, C_VIOLET, 0f, 4);
        playSound(sndHit, 0.85f);
    }

    /** Prism фаза 3: осколок раскалывается на два под углом. */
    void spawnSplitShards(float x, float y, float vx, float vy, float r, int color) {
        float speed = (float) Math.sqrt(vx * vx + vy * vy) * 0.85f;
        float baseAngle = (float) Math.atan2(vy, vx);
        for (int side = -1; side <= 1; side += 2) {
            BossBullet b = obtainBossBullet();
            if (b == null) {
                break;
            }
            float a = baseAngle + side * 0.42f;
            b.x = x;
            b.y = y;
            b.vx = (float) Math.cos(a) * speed;
            b.vy = (float) Math.sin(a) * speed;
            b.r = Math.max(10f, r * 0.66f);
            b.color = color;
            b.kind = BULLET_NORMAL;
            b.split = false;
            addBossBullet(b);
        }
        explode(x, y, 12, color);
        playSound(sndCoin, 1.8f);
    }

    /** Попадает ли игрок в одну из колонок сменной решётки Nexus. */
    boolean bossGridFireHitsPlayer() {
        if (py < bossStopY() - 40f) {
            return false;
        }
        float half = bossGridColumnHalf() + PLAYER_R * 0.72f;
        int cols = bossGridColumnCount();
        for (int i = 0; i < cols; i++) {
            if (Math.abs(px - bossGridColumnX(i)) <= half) {
                return true;
            }
        }
        return false;
    }

    void updateBossProjectiles(Obs boss, float dt) {
        if (state != ST_PLAY) {
            return;
        }
        for (int i = bossBullets.size() - 1; i >= 0; i--) {
            // Урон может очистить список (Game Over) прямо посреди кадра.
            if (i >= bossBullets.size()) {
                continue;
            }
            BossBullet b = bossBullets.get(i);
            b.timer += dt;
            if (b.reflected) {
                if (boss == null) {
                    b.y -= 800f * dt;
                    if (b.y < -120f) {
                        removeBossBullet(i);
                    }
                    continue;
                }
                float dx = boss.x - b.x;
                float dy = boss.y - b.y;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                if (dist > 1f) {
                    float spd = 950f;
                    b.vx = (dx / dist) * spd;
                    b.vy = (dy / dist) * spd;
                }
                b.x += b.vx * dt;
                b.y += b.vy * dt;

                if (dist2(b.x, b.y, boss.x, boss.y) <= (boss.r + b.r) * (boss.r + b.r)) {
                    removeBossBullet(i);
                    if (countsPersistentProgress()) {
                        progress.bossReflects++;
                    }
                    bossSys.stun = Math.max(bossSys.stun, 0.5f);
                    bossSys.addOverload(BossRules.reflectOverload());
                    explode(boss.x, boss.y, 28, C_MINT);
                    playSound(sndHit, 1.2f);
                    addScorePop(boss.x, boss.y + 45f, sBossReflect + " +500", C_MINT);
                    award(500f);
                    shake = 22f;
                    if (bossSys.isOverloaded()) {
                        triggerBossBreak(boss);
                        return;
                    }
                    continue;
                }
            } else {
                // Prism фаза 3: осколок живёт недолго и раскалывается надвое.
                if (b.split) {
                    b.splitTimer -= dt;
                    if (b.splitTimer <= 0f) {
                        float sx = b.x;
                        float sy = b.y;
                        float svx = b.vx;
                        float svy = b.vy;
                        float sr = b.r;
                        int sc = b.color;
                        removeBossBullet(i);
                        spawnSplitShards(sx, sy, svx, svy, sr, sc);
                        continue;
                    }
                }

                if (b.kind == BULLET_MINE) {
                    // Мина Nexus: медленно дрейфует и взрывается рядом с игроком.
                    b.vx *= Math.max(0f, 1f - dt * 1.6f);
                    b.vy = 70f;
                    b.x += b.vx * dt;
                    b.y += b.vy * dt;
                    float mdx = px - b.x;
                    float mdy = py - b.y;
                    float md2 = mdx * mdx + mdy * mdy;
                    if (b.timer > 0.55f
                            && (md2 < 150f * 150f || b.y > worldH - 70f || b.timer > 6f)) {
                        float mx = b.x;
                        float my = b.y;
                        removeBossBullet(i);
                        spawnMineBurst(mx, my);
                        continue;
                    }
                } else {
                    b.x += b.vx * dt;
                    b.y += b.vy * dt;

                    if (b.x < b.r || b.x > W - b.r) {
                        b.vx = -b.vx;
                        b.x = clamp(b.x, b.r, W - b.r);
                    }
                }

                // Close Dodge для отражения нестабильных ядер (работает и в Фазе)
                if (b.kind == BULLET_REFLECTABLE && !b.reflected && (invuln <= 0f || phaseTimer > 0f)) {
                    float d2 = dist2(b.x, b.y, px, py);
                    float hitDist = (b.r + PLAYER_R) * 0.76f;
                    float reflectDist = b.r + PLAYER_R + BossRules.REFLECT_MARGIN;
                    if (d2 > hitDist * hitDist && d2 <= reflectDist * reflectDist) {
                        b.reflected = true;
                        b.color = C_MINT;
                        b.vy = -700f;
                        b.split = false;
                        if (!hintBossReflectShown) {
                            hintBossReflectShown = true;
                            prefs.edit().putBoolean("hint_boss_reflect", true).apply();
                            toast(sBossHintReflect);
                        }
                        combo++;
                        if (combo > runMaxCombo) {
                            runMaxCombo = combo;
                        }
                        if (countsPersistentProgress() && combo > progress.bestCombo) {
                            progress.bestCombo = combo;
                        }
                        comboTimer = 2.2f + progress.comboExtraTime();
                        comboPop = 1f;
                        closeMult = Math.min(CLOSE_MULT_CAP, closeMult + progress.closeMultiplierStep());
                        hitStop = Math.max(hitStop, 0.03f);
                        explode(b.x, b.y, 14, C_MINT);
                        playSound(sndPower, 1.4f);
                        addScorePop(px, py - 35f, sBossReflect, C_MINT);
                        bumpMultiplier();
                        continue;
                    }
                }

                float hitR = b.kind == BULLET_REFLECTABLE
                        ? (b.r + PLAYER_R) * 0.76f
                        : b.r * 0.85f + PLAYER_R * 0.82f;
                float d2 = dist2(b.x, b.y, px, py);
                if (invuln <= 0f && phaseTimer <= 0f && d2 < hitR * hitR) {
                    hitBossBullet(b);
                    if (i < bossBullets.size() && bossBullets.get(i) == b) {
                        removeBossBullet(i);
                    }
                    continue;
                }

                // Грейз (близкий пролёт) от обычных пуль босса продлевает комбо и даёт очки
                if (b.kind != BULLET_REFLECTABLE && !b.grazed && (phaseTimer > 0f || invuln <= 0f)) {
                    float grazeR = b.r + PLAYER_R + 46f;
                    if (d2 <= grazeR * grazeR) {
                        b.grazed = true;
                        combo++;
                        if (combo > runMaxCombo) {
                            runMaxCombo = combo;
                        }
                        if (countsPersistentProgress() && combo > progress.bestCombo) {
                            progress.bestCombo = combo;
                        }
                        comboTimer = 2.2f + progress.comboExtraTime();
                        comboPop = 1f;
                        closeMult = Math.min(CLOSE_MULT_CAP, closeMult + progress.closeMultiplierStep() * 0.5f);
                        float grazePts = award(25f);
                        addScorePop(b.x, b.y - 24f, "+" + fmt((int) grazePts), C_GOLD);
                        for (int gk = 0; gk < 2; gk++) {
                            addParticle(b.x, b.y, (rnd.nextFloat() - 0.5f) * 140f,
                                    (rnd.nextFloat() - 0.5f) * 140f, 0.25f, 3f, C_GOLD, 0f, 0);
                        }
                    }
                }
            }

            if (b.y - b.r > worldH + 60f || b.y + b.r < -120f) {
                removeBossBullet(i);
            }
        }
    }

    void updateBossDeath(float realDt) {
        bossSlowMoTimer = Math.max(0f, bossSlowMoTimer - realDt);
        bossDeathTimer += realDt;

        // Фаза 1: короткая заморозка и разрушение босса.
        if (bossSys.deathSubPhase == 1) {
            bossWobble = (float) Math.sin(time * 45f) * 18f;
            if (bossDeathTimer >= BossRules.DEATH_FREEZE_SECONDS) {
                bossSys.deathSubPhase = 2;
                bossDeathTimer = 0f;
                for (int i = obstacles.size() - 1; i >= 0; i--) {
                    Obs o = obstacles.get(i);
                    if (o.boss) {
                        bossEssenceX = o.x;
                        bossEssenceY = o.y;
                        explode(o.x, o.y, 70, o.color);
                        obstacles.remove(i);
                        break;
                    }
                }
                clearEssenceOrbs();
                bossEssenceTotal = BossRules.ESSENCE_COUNT;
                bossEssenceAbsorbed = 0;
                for (int e = 0; e < bossEssenceTotal; e++) {
                    EssenceOrb orb = obtainEssenceOrb();
                    orb.x = bossEssenceX;
                    orb.y = bossEssenceY;
                    float ang = (float) (e * (Math.PI * 2.0 / bossEssenceTotal) + rnd.nextFloat() * 0.35f);
                    float spd = 290f + rnd.nextFloat() * 320f;
                    orb.vx = (float) Math.cos(ang) * spd;
                    orb.vy = (float) Math.sin(ang) * spd + 140f;
                    orb.r = 14f + rnd.nextFloat() * 6f;
                    orb.color = (e % 2 == 0) ? C_CYAN : C_GOLD;
                    orb.life = 0f;
                    orb.maxLife = BossRules.DEATH_SCATTER_SECONDS;
                    orb.delay = 0.28f + e * 0.02f;
                    orb.absorbed = false;
                    essenceOrbs.add(orb);
                }
                playSound(sndPower, 1.5f);
                shake = 32f;
                flash = 0.5f;
            }
        }
        // Фаза 2: разлёт эссенции по арене — игрок проносится и собирает сферы.
        else if (bossSys.deathSubPhase == 2) {
            float pullRange = (magnetTimer > 0f ? 2000f : 350f) * progress.magnetRadiusScale();
            float pullRange2 = pullRange * pullRange;
            float minY = Math.max(bossStopY() - 60f, playerMinY());
            float maxY = playerMaxY();
            for (int e = 0; e < essenceOrbs.size(); e++) {
                EssenceOrb orb = essenceOrbs.get(e);
                if (orb.absorbed) continue;
                orb.life += realDt;
                if (orb.life < orb.delay) {
                    float drag = (float) Math.exp(-3.5f * realDt);
                    orb.vx *= drag;
                    orb.vy *= drag;
                } else {
                    float dx = px - orb.x;
                    float dy = py - orb.y;
                    float d2 = dx * dx + dy * dy;
                    float dist = (float) Math.sqrt(Math.max(1f, d2));
                    if (d2 <= pullRange2) {
                        float speed = 980f + (orb.life - orb.delay) * 700f;
                        orb.vx = (dx / dist) * speed;
                        orb.vy = (dy / dist) * speed;
                    } else {
                        // Парит и мягко дрейфует, приглашая игрока подлететь
                        float drag = (float) Math.exp(-2.8f * realDt);
                        orb.vx = orb.vx * drag + (dx / dist) * 95f * realDt;
                        orb.vy = orb.vy * drag + (dy / dist) * 95f * realDt;
                    }
                }
                orb.x = clamp(orb.x + orb.vx * realDt, 55f, W - 55f);
                orb.y = clamp(orb.y + orb.vy * realDt, minY, maxY);

                if (dist2(orb.x, orb.y, px, py) <= (PLAYER_R + orb.r + 24f) * (PLAYER_R + orb.r + 24f)) {
                    orb.absorbed = true;
                    bossEssenceAbsorbed++;
                    playerAbsorptionPulse = 1.0f;
                    award(90f);
                    explode(px, py, 7, orb.color);
                    playSound(sndCoin, 0.92f + bossEssenceAbsorbed * 0.055f);
                    buzz(10);
                }
            }

            if (bossEssenceAbsorbed >= bossEssenceTotal || bossDeathTimer >= BossRules.DEATH_SCATTER_SECONDS) {
                bossDeathTimer = 0f;
                scoreRollupTimer = BossRules.REWARD_ROLLUP_SECONDS;
                clearEssenceOrbs();

                float reward = BossRules.reward(bossSys.stage, bossEssenceAbsorbed, bossEssenceTotal);
                float f = scoreFactor();
                // Очки и неон считаются из одной базы: неон получает потолок
                // множителя и бонус эссенции ровно один раз.
                scoreRollupBonus = reward * f;
                scoreRollupCurrent = 0f;
                scoreRollupNeonBonus = reward * GameRules.neonMult(f) * progress.essenceNeonBonus();
                neonRollupCurrent = 0f;
                bossRollupShown = -1;

                boolean perfect = bossEssenceAbsorbed >= bossEssenceTotal;
                if (perfect) {
                    shieldCharges = Math.min(shieldCharges + 1, progress.maxShieldCharges());
                    if (countsPersistentProgress()) {
                        progress.bossPerfects++;
                    }
                    bossPerfectToastDelay = 0.55f;
                }
                bossMult = BossRules.nextBossMultiplier(bossMult, progress.bossMultiplier());

                if (countsPersistentProgress()) {
                    progress.bossesDefeated++;
                }
                progress.saveStats();
                checkProgress();

                playSound(sndPower, 1.45f);
                toast(sBossEssenceHarvested + " · " + String.format(sBossRewardScore, fmtMult(bossMult)));
                addScorePop(px, py - 110f, "+" + fmt((int) scoreRollupBonus), C_GOLD);
                bossSys.beginReward(BossRules.REWARD_ROLLUP_SECONDS);
            }
        }
    }

    /** REWARD: короткий роллап награды, затем IDLE. */
    void updateBossReward(float realDt) {
        bossSys.stateTimer -= realDt;
        bossSlowMoTimer = Math.max(0f, bossSlowMoTimer - realDt);
        scoreRollupTimer = Math.max(0f, bossSys.stateTimer);
        if (bossPerfectToastDelay > 0f) {
            bossPerfectToastDelay -= realDt;
            if (bossPerfectToastDelay <= 0f) {
                toast(sBossPerfect);
            }
        }
        playerAbsorptionPulse = Math.max(0f, playerAbsorptionPulse - realDt * 2.2f);

        float delta = Math.min(scoreRollupBonus - scoreRollupCurrent,
                scoreRollupBonus * realDt);
        if (delta > 0f) {
            scoreRollupCurrent += delta;
            score += delta;
        }
        float neonDelta = Math.min(scoreRollupNeonBonus - neonRollupCurrent,
                scoreRollupNeonBonus * realDt);
        if (neonDelta > 0f) {
            neonRollupCurrent += neonDelta;
            neonBase += neonDelta;
        }

        int shown = (int) scoreRollupCurrent;
        if (shown != bossRollupShown) {
            bossRollupShown = shown;
            bossRollupScoreText = "+" + fmt(shown);
        }

        addParticle(px + (rnd.nextFloat() - 0.5f) * 60f, py + (rnd.nextFloat() - 0.5f) * 60f,
                (rnd.nextFloat() - 0.5f) * 40f, -90f, 0.35f, 6.5f, C_GOLD, 0f, 0);

        if (bossSys.stateTimer <= 0f) {
            cleanBossState();
            bossPending = false;
            nextBossAt = elapsed + BOSS_INTERVAL;
            invuln = 2.2f;
            spawnPauseTimer = 1.2f;
            bossSlowMoTimer = 0f;
        }
    }

    void hitLaser() {
        damagePlayer(true, null);
    }

    void hitBossBullet(BossBullet bullet) {
        damagePlayer(false, bullet);
    }

    /** Общая обработка урона игроку: щит, zen-режим, жизни и Game Over. */
    void damagePlayer(boolean laser, BossBullet bullet) {
        if (invuln > 0f || phaseTimer > 0f || state != ST_PLAY) {
            return;
        }
        if (shieldCharges > 0) {
            shieldCharges--;
            if (countsPersistentProgress()) {
                progress.shieldBlocks++;
            }
            invuln = (laser ? 1.3f : 1.2f) + progress.shieldInvulnBonus();
            explode(px, py, laser ? 24 : 22, C_MINT);
            playSound(sndPower, 0.85f);
            toast(sShieldBlocked);
            checkProgress();
            return;
        }
        combo = 0;
        comboTimer = 0f;
        comboPop = 0f;
        softenMultipliersAfterHit();
        if (zenMode) {
            shake = laser ? 20f : 18f;
            flash = laser ? 0.5f : 0.45f;
            invuln = laser ? 1.4f : 1.2f;
            explode(px, py, laser ? 14 : 10, C_CYAN);
            if (bullet != null) {
                explode(bullet.x, bullet.y, 10, bullet.color);
            }
            playSound(sndHit, laser ? 1.1f : 1.2f);
            buzz(laser ? 25 : 22);
            return;
        }
        lives--;
        if (laser) {
            hitStop = 0.08f;
        }
        invuln = laser ? 1.6f : 1.7f;
        shake = 30f;
        flash = laser ? 0.6f : 1f;
        explode(px, py, laser ? 28 : 18, laser ? C_RED : C_CYAN);
        if (bullet != null) {
            explode(bullet.x, bullet.y, 12, bullet.color);
        }
        playSound(sndHit, laser ? 1.0f : 0.9f);
        buzz(45);
        if (lives <= 0) {
            if (tryEmergencyPhase()) {
                return;
            }
            gameOver();
        }
    }
    void updateParticles(float dt) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.life -= dt;
            if (p.life <= 0f) {
                particles.remove(i);
                continue;
            }
            p.vy += p.grav * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            float drag = Math.max(0f, 1f - dt * 1.7f);
            p.vx *= drag;
            p.vy *= drag;
        }
    }

    void updateShownScore() {
        int s = (int) score;
        if (s != shownScore) {
            shownScore = s;
            shownScoreText = fmt(s);
        }
    }
}
