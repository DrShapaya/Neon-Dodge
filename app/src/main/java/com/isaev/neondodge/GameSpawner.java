package com.isaev.neondodge;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import java.util.Locale;
import java.util.Random;

/** Появление астероидов, бонусов и боссов; игровые события. */
abstract class GameSpawner extends GameAudio {

    GameSpawner(Context context) {
        super(context);
    }

    void spawnObstacle() {
        spawnObstacle(-1);
    }

    void spawnObstacle(int forcedType) {
        Obs o = new Obs();
        o.type = forcedType >= T_GREEN && forcedType <= T_ARMOR
                ? forcedType : pickObstacleType();
        for (int retry = 0; retry < 4 && o.type == T_GRAVITY && countType(T_GRAVITY) >= 2; retry++) {
            o.type = pickObstacleType();
        }
        o.color = OBS_COLORS[o.type];

        o.r = 26f + gameRnd.nextFloat() * 20f;
        if (o.type == T_RED) {
            o.r *= 1.55f;
        } else if (o.type == T_SPLIT) {
            o.r *= 1.22f;
        } else if (o.type == T_MINE) {
            o.r *= 0.86f;
        } else if (o.type == T_ARMOR) {
            o.r *= 1.10f;
            o.armorHits = 2;
        }

        float minX = o.r + 30f;
        float maxX = W - o.r - 30f;
        o.x = minX + gameRnd.nextFloat() * Math.max(1f, maxX - minX);
        // Never drop a new obstacle directly on the player's current lane.
        for (int attempt = 0; attempt < 8 && !GameRules.spawnLaneIsSafe(o.x, px, 150f); attempt++) {
            o.x = minX + gameRnd.nextFloat() * Math.max(1f, maxX - minX);
        }
        o.y = -o.r - 50f;

        float base = (430f + 400f * difficulty) * (1f + 0.30f * latePressure)
                * (0.86f + gameRnd.nextFloat() * 0.5f) * (0.72f + o.r / 60f);
        switch (o.type) {
            case T_BLUE:
                base *= 1.38f;
                break;
            case T_RED:
                base *= 0.82f;
                break;
            case T_VIOLET:
                base *= 0.92f;
                break;
            case T_ORANGE:
                base *= 0.95f;
                break;
            case T_SPLIT:
                base *= 0.86f;
                break;
            case T_MINE:
                base *= 0.78f;
                break;
            case T_GRAVITY:
                base *= 0.90f;
                break;
            case T_ARMOR:
                base *= 0.86f;
                break;
            default:
                break;
        }

        o.baseVy = base;
        o.vy = base;
        o.vx = 0f;
        if (o.type == T_GREEN) {
            o.vx = (gameRnd.nextBoolean() ? 1f : -1f) * (95f + 120f * difficulty);
        } else if (o.type == T_VIOLET) {
            o.vx = (gameRnd.nextFloat() - 0.5f) * 30f;
        }

        if (o.type == T_SPLIT) {
            o.canSplit = true;
            o.splitY = worldH * (0.26f + gameRnd.nextFloat() * 0.18f);
        } else if (o.type == T_MINE) {
            o.mineArmed = false;
            o.fuse = 0f;
            if (!GameRules.spawnLaneIsSafe(o.x, px, 180f)) {
                o.x = clamp(o.x + (o.x < W / 2f ? 220f : -220f), minX, maxX);
            }
        }

        if (o.type == T_GRAVITY || o.type == T_MINE || o.type == T_SPLIT
                || o.type == T_ARMOR) {
            o.warnTimer = 0.85f;
        }

        o.burstPhase = gameRnd.nextFloat() * 1.05f;
        o.rot = gameRnd.nextFloat() * 360f;
        o.vrot = (gameRnd.nextFloat() - 0.5f) * 190f;
        obstacles.add(o);
    }

    /** Три безопасных узла перегрузки: не под игроком, не поверх босса и не ближе 160 px друг к другу. */
    void spawnBossConduits() {
        clearBossConduits();
        bossConduitExpected = 0;
        final int count = BossRules.CONDUIT_COUNT;
        float minY = Math.max(660f, insetTop + 620f);
        float maxY = Math.min(worldH - 240f, groundY() - 60f);
        if (maxY <= minY) {
            maxY = minY + 120f;
        }
        float laneHeight = (maxY - minY) / count;
        Obs boss = findBossObs();

        for (int i = 0; i < count; i++) {
            BossConduit c = obtainBossConduit();
            c.index = i;
            c.active = false;
            c.pulse = 0f;
            c.appearAnim = 0f;
            c.r = 44f;
            c.vx = ((i & 1) == 0 ? 1f : -1f) * (58f + Math.min(6, bossSys.stage) * 10f);
            float eliteShorten = bossSys.eliteTier * 0.75f;
            c.life = Math.max(9f, BossRules.CONDUIT_LIFETIME_MIN - eliteShorten)
                    + gameRnd.nextFloat() * Math.max(1f,
                    BossRules.CONDUIT_LIFETIME_MAX - BossRules.CONDUIT_LIFETIME_MIN);
            float laneY = minY + i * laneHeight + laneHeight * 0.5f;
            placeConduit(c, laneY, minY, maxY, boss);
            bossConduits.add(c);
            explode(c.x, c.y, 14, C_CYAN);
        }
    }

    BossConduit obtainBossConduit() {
        if (bossConduitPool.isEmpty()) {
            return new BossConduit();
        }
        return bossConduitPool.remove(bossConduitPool.size() - 1);
    }

    void clearBossConduits() {
        for (int i = bossConduits.size() - 1; i >= 0; i--) {
            BossConduit c = bossConduits.get(i);
            if (bossConduitPool.size() < BossRules.BOSS_CONDUIT_CAP) {
                bossConduitPool.add(c);
            }
        }
        bossConduits.clear();
    }

    BossBullet obtainBossBullet() {
        if (bossBullets.size() >= BossRules.BOSS_BULLET_CAP) {
            // Сохраняем отражаемые ядра и убираем самый старый обычный снаряд.
            int oldest = -1;
            float oldestTimer = -1f;
            for (int i = 0; i < bossBullets.size(); i++) {
                BossBullet candidate = bossBullets.get(i);
                if (!candidate.reflected && candidate.kind == BULLET_NORMAL
                        && candidate.timer > oldestTimer) {
                    oldest = i;
                    oldestTimer = candidate.timer;
                }
            }
            if (oldest < 0) return null;
            removeBossBullet(oldest);
        }
        BossBullet b;
        if (bossBulletPool.isEmpty()) {
            b = new BossBullet();
        } else {
            b = bossBulletPool.remove(bossBulletPool.size() - 1);
        }
        b.reflected = false;
        b.grazed = false;
        b.timer = 0f;
        b.kind = BULLET_NORMAL;
        b.split = false;
        b.splitTimer = 0f;
        return b;
    }

    void removeBossBullet(int index) {
        BossBullet b = bossBullets.remove(index);
        if (bossBulletPool.size() < BossRules.BOSS_BULLET_CAP) {
            bossBulletPool.add(b);
        }
    }

    void addBossBullet(BossBullet bullet) {
        if (bullet == null) return;
        if (state != ST_PLAY) {
            if (bossBulletPool.size() < BossRules.BOSS_BULLET_CAP) {
                bossBulletPool.add(bullet);
            }
            return;
        }
        float minDistance = 120f + bullet.r + PLAYER_R;
        if (dist2(bullet.x, bullet.y, px, py) < minDistance * minDistance) {
            float dx = bullet.x - px;
            float dy = bullet.y - py;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < 1f) {
                dx = 0f;
                dy = -1f;
                d = 1f;
            }
            bullet.x = clamp(px + dx / d * minDistance, bullet.r, W - bullet.r);
            bullet.y = py + dy / d * minDistance;
        }
        bullet.timer = 0f;
        bossBullets.add(bullet);
    }

    BossTelegraph obtainBossTelegraph() {
        if (bossTelegraphPool.isEmpty()) return null;
        return bossTelegraphPool.remove(bossTelegraphPool.size() - 1);
    }

    void queueBossTelegraph(int type, float x, float y, float size, float duration) {
        if (state != ST_PLAY) return;
        BossTelegraph t = obtainBossTelegraph();
        if (t == null) return;
        t.type = type;
        t.x = x;
        t.y = y;
        t.size = size;
        t.life = duration;
        t.maxLife = duration;
        bossTelegraphs.add(t);
    }

    void clearBossTelegraphs() {
        for (int i = bossTelegraphs.size() - 1; i >= 0; i--) {
            bossTelegraphPool.add(bossTelegraphs.remove(i));
        }
    }

    void clearBossBullets() {
        for (int i = bossBullets.size() - 1; i >= 0; i--) {
            BossBullet b = bossBullets.get(i);
            if (bossBulletPool.size() < BossRules.BOSS_BULLET_CAP) {
                bossBulletPool.add(b);
            }
        }
        bossBullets.clear();
    }

    EssenceOrb obtainEssenceOrb() {
        if (essenceOrbPool.isEmpty()) {
            return new EssenceOrb();
        }
        return essenceOrbPool.remove(essenceOrbPool.size() - 1);
    }

    void clearEssenceOrbs() {
        for (int i = essenceOrbs.size() - 1; i >= 0; i--) {
            EssenceOrb orb = essenceOrbs.get(i);
            if (essenceOrbPool.size() < BossRules.ESSENCE_COUNT) {
                essenceOrbPool.add(orb);
            }
        }
        essenceOrbs.clear();
    }

    Obs findBossObs() {
        for (int i = 0; i < obstacles.size(); i++) {
            if (obstacles.get(i).boss) {
                return obstacles.get(i);
            }
        }
        return null;
    }

    void placeConduit(BossConduit c, float laneY, float minY, float maxY, Obs boss) {
        float margin = c.r + 30f;
        for (int attempt = 0; attempt < 48; attempt++) {
            float x = margin + gameRnd.nextFloat() * Math.max(1f, W - 2f * margin);
            float y = clamp(laneY + (gameRnd.nextFloat() - 0.5f) * 90f, minY, maxY);
            if (conduitSpotIsSafe(x, y, c.r, boss)) {
                c.x = x;
                c.y = y;
                return;
            }
        }
        // Детерминированный запасной вариант: уводим узел в сторону от игрока.
        float dir = px < W / 2f ? 1f : -1f;
        c.x = clamp(px + dir * 280f, margin, W - margin);
        c.y = clamp(laneY, minY, maxY);
    }

    boolean conduitSpotIsSafe(float x, float y, float r, Obs boss) {
        if (dist2(x, y, px, py) < 260f * 260f) {
            return false;
        }
        if (boss != null) {
            float gap = boss.r + r + 50f;
            if (dist2(x, y, boss.x, boss.y) < gap * gap) {
                return false;
            }
        }
        for (int i = 0; i < bossConduits.size(); i++) {
            BossConduit other = bossConduits.get(i);
            if (dist2(x, y, other.x, other.y) < 160f * 160f) {
                return false;
            }
        }
        return true;
    }

    void resetBossTimers() {
        bossWobble = 0f;
        bossLaserAimTimer = 0f;
        bossLaserFireTimer = 0f;
        bossLaserDual = false;
        bossLaserAngle = 90f;
        bossLaserTargetX = W / 2f;
        bossLaserTargetY = worldH;
        bossDashWarnTimer = 0f;
        bossDashTimer = 0f;
        bossDashLegsLeft = 0;
        bossDashImpacted = false;
        bossStrikeFlashTimer = 0f;
        bossBarrierWarnTimer = 0f;
        bossBarrierFireTimer = 0f;
        bossBarrierCooldown = 0f;
        bossBarrierAlt = false;
        bossSpiralTimer = 0f;
        bossSpiralAngle = 0f;
        bossRingTelegraphTimer = 0f;
        bossRingCooldown = 0f;
        bossRingPending = false;
        bossCoreTimer = 0f;
        bossPullPulseTimer = 0f;
        bossGridTelegraphTimer = 0f;
        bossGridFireTimer = 0f;
        bossGridCooldown = 0f;
        bossGridPending = false;
        bossGridAlt = false;
        bossTurretAngle = 0f;
        bossTurretTimer = 0.85f;
        bossRingAlternate = false;
        bossMineTimer = 0f;
        bossSlowMoTimer = 0f;
        bossDeathTimer = 0f;
        bossConduitExpected = 0;
        conduitArcTimer = 0f;
    }

    void cleanBossState() {
        int stageCounter = bossSys.stage;
        for (int i = obstacles.size() - 1; i >= 0; i--) {
            if (obstacles.get(i).boss) {
                obstacles.remove(i);
            }
        }
        bossSys.reset();
        // cleanBossState завершает бой, но номер титана в забеге сохраняется.
        bossSys.stage = stageCounter;
        resetBossTimers();
        clearBossBullets();
        clearBossTelegraphs();
        clearBossConduits();
        clearEssenceOrbs();
        bossEssenceTotal = BossRules.ESSENCE_COUNT;
        bossEssenceAbsorbed = 0;
        scoreRollupBonus = 0f;
        scoreRollupCurrent = 0f;
        scoreRollupNeonBonus = 0f;
        neonRollupCurrent = 0f;
        scoreRollupTimer = 0f;
        bossPerfectToastDelay = 0f;
        bossRollupShown = -1;
        bossRollupScoreText = "+0";
        bossAnnounceName = "";
        bossGhostHp = 3f;
        bossGhostDelay = 0f;
        bossBreakFlash = 0f;
        bossEnterTimer = 0f;
        bossHudStage = -1;
        bossHudPhase = -1;
        bossHudName = "";
        bossHudTitle = "";
        bossHudBadge = "";
        bossHudPhaseText = "";
        bossApproachingWarning = false;
        bossWarnTimer = 0f;
        bossCardTimer = 0f;
        bossBriefingDismissed = false;
    }

    void spawnBoss(int stage) {
        if (bossSys.active()) {
            bossPending = true;
            bossQueueTimer = 8f;
            return;
        }
        stage = Math.max(1, stage);
        // Очистить все падающие обычные камни
        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obs obs = obstacles.get(i);
            if (!obs.boss) {
                explode(obs.x, obs.y, 10, obs.color);
                obstacles.remove(i);
            }
        }
        bombWaveOriginX = W / 2f;
        bombWaveOriginY = worldH / 2f;
        bombWaveTimer = BOMB_WAVE_DURATION;
        flash = 0.45f;
        shake = 25f;
        playSound(sndPower, 0.8f);

        int bossKind = (runBossSeed + stage - 1) % 4;
        bossSys.start(stage, bossKind);
        bossGhostHp = bossSys.hp;
        bossGhostDelay = 0f;
        bossBreakFlash = 0f;
        bossEnterTimer = 0f;
        bossApproachingWarning = false;
        bossWarnTimer = 0f;
        bossBriefingDismissed = true;
        bossCardTimer = 0f;
        bossHudStage = -1;
        bossHudPhase = -1;
        bossHudName = "";
        bossHudTitle = "";
        bossHudBadge = "";
        bossHudPhaseText = "";
        bossOverloadShown = -1;
        bossOverloadText = "0%";
        resetBossTimers();
        scoreRollupBonus = 0f;
        scoreRollupCurrent = 0f;
        scoreRollupNeonBonus = 0f;
        neonRollupCurrent = 0f;
        scoreRollupTimer = 0f;
        bossPerfectToastDelay = 0f;
        bossEssenceAbsorbed = 0;
        clearBossBullets();
        clearBossTelegraphs();
        clearEssenceOrbs();
        clearBossConduits();

        Obs o = new Obs();
        o.boss = true;
        o.bossStage = stage;
        o.type = T_ARMOR;
        // Цвет привязан к типу титана, а не к порядковому номеру стадии.
        o.color = BOSS_COLORS[bossSys.kind % BOSS_COLORS.length];
        o.r = 90f + Math.min(6, stage) * 6f;
        o.x = W / 2f;
        o.y = -o.r - 40f;
        o.baseVy = 260f;
        o.vy = o.baseVy;
        o.vx = (gameRnd.nextBoolean() ? 1f : -1f) * (85f + stage * 15f);
        o.rot = 0f;
        o.vrot = 40f + stage * 8f;
        o.bossShotTimer = 1.3f;
        obstacles.add(o);

        bossAnnounceName = getBossName(bossSys.kind) + " · " + stage;
        announceTimer = 2.8f;
        toast(sBossWarningTitle + ": " + bossAnnounceName);
        if (stage == 1 && !hintBossConduitShown) {
            hintBossConduitShown = true;
            prefs.edit().putBoolean("hint_boss_conduit", true).apply();
            toast(sBossHintConduit);
        }
    }

    void spawnSplitFragments(Obs parent) {
        for (int side = -1; side <= 1; side += 2) {
            Obs f = new Obs();
            f.type = T_SPLIT;
            f.color = parent.color;
            f.r = Math.max(16f, parent.r * 0.58f);
            f.x = clamp(parent.x + side * parent.r * 0.38f,
                    f.r + 8f, W - f.r - 8f);
            f.y = parent.y + parent.r * 0.18f;
            f.baseVy = parent.baseVy * 1.10f;
            f.vy = f.baseVy;
            f.vx = side * (105f + 55f * difficulty);
            f.rot = parent.rot + (side > 0 ? 26f : -26f);
            f.vrot = (side > 0 ? 1f : -1f) * (90f + 40f * difficulty);
            f.canSplit = false;
            f.splitY = Float.MAX_VALUE;
            obstacles.add(f);
        }
        explode(parent.x, parent.y, 12, parent.color);
    }

    int pickObstacleType() {
        // Во время активного события арены смещаем спавн в сторону сигнатурных угроз волны.
        if (runEventKind == RE_MINE_STORM) {
            float r = gameRnd.nextFloat();
            if (r < 0.65f) return T_MINE;
            if (r < 0.82f) return T_ARMOR;
        } else if (runEventKind == RE_SPLIT_FIELD) {
            if (gameRnd.nextFloat() < 0.70f) return T_SPLIT;
        } else if (runEventKind == RE_BLUE_RUSH) {
            float r = gameRnd.nextFloat();
            if (r < 0.56f) return T_BLUE;
            if (r < 0.86f) return T_ORANGE;
        } else if (runEventKind == RE_STAR_FALL) {
            float r = gameRnd.nextFloat();
            if (r < 0.55f) return T_GREEN;
            if (r < 0.80f) return T_BLUE;
        } else if (runEventKind == RE_GRAVITY_SURGE) {
            float r = gameRnd.nextFloat();
            if (r < 0.42f && countType(T_GRAVITY) < 2) return T_GRAVITY;
            if (r < 0.80f) return T_VIOLET;
        } else if (runEventKind == RE_SOLAR_FLARE) {
            float r = gameRnd.nextFloat();
            if (r < 0.46f) return T_ORANGE;
            if (r < 0.78f) return T_RED;
        }

        // Новые механики вводятся бодро, чтобы уже на первой минуте был драйв.
        if (elapsed < 12f) {
            return gameRnd.nextInt(3);
        }
        if (elapsed < 26f) {
            return gameRnd.nextInt(5);
        }
        if (elapsed < 42f) {
            return gameRnd.nextInt(7);
        }
        float v = gameRnd.nextFloat();
        if (v < 0.14f) {
            return T_GREEN;
        }
        if (v < 0.28f) {
            return T_BLUE;
        }
        if (v < 0.41f) {
            return T_VIOLET;
        }
        if (v < 0.54f) {
            return T_ORANGE;
        }
        if (v < 0.67f) {
            return T_RED;
        }
        if (v < 0.76f) {
            return T_SPLIT;
        }
        if (v < 0.85f) {
            return T_MINE;
        }
        if (v < 0.93f) {
            return T_GRAVITY;
        }
        return T_ARMOR;
    }

    int countType(int type) {
        int count = 0;
        for (int i = 0; i < obstacles.size(); i++) {
            if (obstacles.get(i).type == type) {
                count++;
            }
        }
        return count;
    }

    void bounceOff(Obs o) {
        if (o.bounceFlash > 0.5f) {
            return;
        }
        o.bounceFlash = 1f;
        for (int k = 0; k < 4; k++) {
            addParticle(o.x, o.y + (rnd.nextFloat() - 0.5f) * o.r,
                    (o.vx > 0f ? 1f : -1f) * (40f + rnd.nextFloat() * 90f),
                    (rnd.nextFloat() - 0.5f) * 90f,
                    0.25f + rnd.nextFloat() * 0.25f,
                    2f + rnd.nextFloat() * 3f,
                    o.color, 0f);
        }
    }

    void spawnPickup(int kind) {
        Pickup p = new Pickup();
        p.kind = kind;
        switch (kind) {
            case P_HEART:
                p.r = 27f;
                p.vy = 250f;
                break;
            case P_SHIELD:
                p.r = 29f;
                p.vy = 260f;
                break;
            case P_MAGNET:
            case P_SLOW:
            case P_BOMB:
            case P_PHASE:
            case P_DOUBLE:
                p.r = 29f;
                p.vy = 270f;
                break;
            default:
                p.r = 30f;
                p.vy = 300f + difficulty * 130f;
                break;
        }
        p.x = p.r + 40f + pickupRnd.nextFloat() * (W - 2f * p.r - 80f);
        p.y = -p.r - 40f;
        p.rot = pickupRnd.nextFloat() * 360f;
        pickups.add(p);
    }

    void hit(Obs o) {
        // В «Дзене» щит всё равно расходуется: он поглощает столкновение,
        // поэтому предмет не превращается в вечное декоративное кольцо.
        if (shieldCharges > 0) {
            shieldCharges--;
            if (countsPersistentProgress()) {
                progress.shieldBlocks++;
            }
            shake = 24f;
            flash = 0.55f;
            invuln = 1.2f + progress.shieldInvulnBonus();
            explode(px, py, 22, C_MINT);
            explode(o.x, o.y, 14, o.color);
            playSound(sndPower, 0.85f);
            buzz(35);
            toast(sShieldBlocked);
            checkProgress();
            return;
        }
        if (zenMode) {
            combo = 0;
            comboTimer = 0f;
            comboPop = 0f;
            softenMultipliersAfterHit();
            shake = 18f;
            flash = 0.45f;
            invuln = 1.2f;
            explode(px, py, 10, C_CYAN);
            explode(o.x, o.y, 10, o.color);
            playSound(sndHit, 1.2f);
            buzz(22);
            return;
        }

        combo = 0;
        comboTimer = 0f;
        comboPop = 0f;
        softenMultipliersAfterHit();

        lives--;
        shake = 30f;
        flash = 1f;
        invuln = 1.7f;
        explode(px, py, 18, C_CYAN);
        explode(o.x, o.y, 16, o.color);
        playSound(sndHit, 0.9f + rnd.nextFloat() * 0.25f);
        buzz(45);
        if (lives <= 0) {
            if (tryEmergencyPhase()) {
                return;
            }
            gameOver();
        }
    }

    /** Аварийный сдвиг: спасает от смертельного удара 1 раз за забег, очищая зону вокруг сферы. */
    boolean tryEmergencyPhase() {
        if (emergencyPhaseUsed || !progress.hasEmergencyPhase()) {
            return false;
        }
        emergencyPhaseUsed = true;
        lives = 1;
        invuln = progress.emergencyPhaseDuration();
        phaseTimer = invuln;
        float clearR2 = 280f * 280f;
        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obs obs = obstacles.get(i);
            if (!obs.boss && dist2(obs.x, obs.y, px, py) <= clearR2) {
                explode(obs.x, obs.y, 12, C_MAGENTA);
                obstacles.remove(i);
            }
        }
        for (int i = bossBullets.size() - 1; i >= 0; i--) {
            BossBullet b = bossBullets.get(i);
            if (!b.reflected && dist2(b.x, b.y, px, py) <= clearR2) {
                explode(b.x, b.y, 8, C_MAGENTA);
                removeBossBullet(i);
            }
        }
        bombWaveOriginX = px;
        bombWaveOriginY = py;
        bombWaveTimer = BOMB_WAVE_DURATION * 0.75f;
        toast(sEmergencyShiftTriggered);
        playSound(sndPower, 1.4f);
        flash = 0.7f;
        shake = Math.max(shake, 26f);
        return true;
    }

    /** A hit still costs the score multiplier, but keeps half of close-play progress. */
    void softenMultipliersAfterHit() {
        scoreMult = 1f;
        closeMult = 1f + (closeMult - 1f) * 0.5f;
    }

    /**
     * Начисляет базовые очки: на рекорд идёт сумма с полным множителем,
     * в неон — та же сумма с потолком множителя ×3. Возвращает начисленные очки.
     */
    float award(float base) {
        float f = scoreFactor();
        score += base * f;
        neonBase += base * GameRules.neonMult(f);
        return base * f;
    }

    void collect(Pickup p) {
        switch (p.kind) {
            case P_HEART:
                if (lives < maxLives) {
                    lives++;
                    playSound(sndPower, 1f);
                } else {
                    float points = award(60f);
                    addScorePop(p.x, p.y - 40f, "+" + fmt((int) points), C_GOLD);
                    playSound(sndCoin, 1.25f);
                }
                explode(p.x, p.y, 16, C_RED);
                buzz(18);
                break;

            case P_SHIELD:
                shieldCharges = Math.min(shieldCharges + 1, progress.maxShieldCharges());
                float shieldPoints = award(25f);
                addScorePop(p.x, p.y - 40f, "+" + fmt((int) shieldPoints), C_MINT);
                explode(p.x, p.y, 18, C_MINT);
                playSound(sndPower, 1.05f);
                buzz(20);
                toast(shieldCharges > 1 ? sShieldActive + " x" + shieldCharges : sShieldActive);
                if (!hintShieldShown) {
                    hintShieldShown = true;
                    prefs.edit().putBoolean("hint_shield", true).apply();
                    toast(sHintShield);
                }
                break;

            case P_MAGNET:
                magnetTimer = magnetDuration();
                float magnetPoints = award(30f);
                addScorePop(p.x, p.y - 40f, "+" + fmt((int) magnetPoints), C_MAGENTA);
                explode(p.x, p.y, 18, C_MAGENTA);
                playSound(sndPower, 1.15f);
                buzz(20);
                toast(sMagnetActive);
                break;

            case P_SLOW:
                slowTimer = slowDuration();
                float slowPoints = award(30f);
                addScorePop(p.x, p.y - 40f, "+" + fmt((int) slowPoints), C_ICE);
                explode(p.x, p.y, 18, C_ICE);
                playSound(sndPower, 0.85f);
                buzz(20);
                toast(sSlowActive);
                break;

            case P_BOMB:
                bombWaveOriginX = p.x;
                bombWaveOriginY = p.y;
                bombWaveTimer = BOMB_WAVE_DURATION;
                resolveBomb(p.x, p.y);
                toast(sBombActive);
                if (!hintBossBombShown) {
                    hintBossBombShown = true;
                    prefs.edit().putBoolean("hint_boss_bomb", true).apply();
                    toast(sBossHintBomb);
                }
                buzz(28);
                break;

            case P_PHASE:
                phaseTimer = phaseDuration();
                float phasePoints = award(35f);
                addScorePop(p.x, p.y - 40f, "+" + fmt((int) phasePoints), C_VIOLET);
                explode(p.x, p.y, 18, C_VIOLET);
                playSound(sndPower, 1.25f);
                toast(sPhaseActive);
                break;

            case P_DOUBLE:
                doubleTimer = doubleDuration();
                float doublePoints = award(35f);
                addScorePop(p.x, p.y - 40f, "+" + fmt((int) doublePoints), C_GOLD);
                explode(p.x, p.y, 18, C_GOLD);
                playSound(sndPower, 1.4f);
                toast(sDoubleActive);
                break;

            default:
                bumpMultiplier();
                float starPoints = award(50f);
                addScorePop(p.x, p.y - 40f, "+" + fmt((int) starPoints), C_GOLD);
                runStars++;
                if (countsPersistentProgress()) {
                    progress.stars++;
                }
                explode(p.x, p.y, 12, C_GOLD);
                playSound(sndCoin, 0.95f + rnd.nextFloat() * 0.25f);
                if (!hintStarShown) {
                    hintStarShown = true;
                    prefs.edit().putBoolean("hint_star", true).apply();
                    toast(sHintStar);
                }
                break;
        }
        checkProgress();
    }

    void gameOver() {
        // Keep the run alive on the result screen until the player decides
        // whether to spend the one rewarded revive available for this run.
        if (!reviveUsed && !revivePending && !zenMode) {
            holdGameOverForRevive();
            return;
        }
        finishGameOver();
    }

    void holdGameOverForRevive() {
        setKeepScreenOn(false);
        bossPending = false;
        bossQueueTimer = 0f;
        cleanBossState();
        bossSys.stage = 0;
        runPrevBest = progress.bestForMode(mode);
        newRecord = (int) score > runPrevBest;
        revivePending = true;
        state = ST_OVER;
        overTime = 0f;
        explode(px, py, 70, C_CYAN);
        explode(px, py, 24, 0xFFFFFFFF);
        shake = 42f;
        buzz(180);
        playSound(sndHit, 0.6f);
    }

    /** Permanently records the run after revive was declined or used. */
    void finishGameOver() {
        setKeepScreenOn(false);
        bossPending = false;
        bossQueueTimer = 0f;
        cleanBossState();
        bossSys.stage = 0;
        if (!scoreBanked) {
            runPrevBest = progress.bestForMode(mode);
            newRecord = (int) score > runPrevBest;
            bankScore();
            progress.saveStats();
            checkProgress();
            collectRunEvents();
        }
        revivePending = false;
        state = ST_OVER;
        if (onRunChanged != null) onRunChanged.accept(false);
        overTime = 0f;
        explode(px, py, 70, C_CYAN);
        explode(px, py, 24, 0xFFFFFFFF);
        shake = 42f;
        buzz(180);
        playSound(sndHit, 0.6f);
    }

    void finishPendingRun() {
        if (revivePending) {
            finishGameOver();
        }
    }

    /** Called by the rewarded-ad callback; the reward itself is the proof of viewing. */
    void reviveAfterReward() {
        if (!revivePending || reviveUsed) {
            return;
        }
        revivePending = false;
        reviveUsed = true;
        state = ST_PLAY;
        setKeepScreenOn(true);
        lives = 1;
        invuln = 2.4f;
        phaseTimer = 0f;
        hitStop = 0f;
        flash = 0f;
        shake = 0f;
        overTime = 0f;
        inputLock = 0.20f;
        resumeTimer = RESUME_TIME;
        pressedId = B_NONE;
        toast(sReviveWithAd);
        playSound(sndPower, 1.25f);
        buzz(25);
    }

    void showAdLoadingMessage() {
        toast(sAdLoading);
    }


    /** Битовая маска открытых скинов: сферы в младших битах, шлейфы выше. */
    int skinMask() {
        int mask = 0;
        for (int i = 0; i < Progress.SPHERE_COUNT; i++) {
            if (progress.sphereUnlocked(i)) {
                mask |= 1 << i;
            }
        }
        for (int i = 0; i < Progress.TRAIL_COUNT; i++) {
            if (progress.trailUnlocked(i)) {
                mask |= 1 << (16 + i);
            }
        }
        return mask;
    }

    /** Новые скины и ранг за забег — в ленту наград итога. */
    void collectRunEvents() {
        runNeonGained = Math.max(0L, progress.neonEarned - runNeonBefore);
        int fresh = skinMask() & ~runSkinMask;
        for (int i = 0; i < Progress.SPHERE_COUNT; i++) {
            if ((fresh & (1 << i)) != 0) {
                runEvents.add(new RunEvent(RunEvent.SKIN,
                        String.format(sSkinUnlocked, sSphereName[i]), ""));
            }
        }
        for (int i = 0; i < Progress.TRAIL_COUNT; i++) {
            if ((fresh & (1 << (16 + i))) != 0) {
                runEvents.add(new RunEvent(RunEvent.SKIN,
                        String.format(sSkinUnlocked, sTrailName[i]), ""));
            }
        }
        int rank = progress.rank();
        if (rank > runRankBefore) {
            runEvents.add(0, new RunEvent(RunEvent.RANK,
                    String.format(sRankReached, rank), sRankTitle[rankTitleIndex(rank)]));
        }
    }

    static int rankTitleIndex(int rank) {
        return GameRules.titleIndexForRank(rank);
    }

    // Keep the viewport fixed through pause, help and the revive offer.
    java.util.function.Consumer<Boolean> onRunChanged;

    void startGame() {
        if (onRunChanged != null) onRunChanged.accept(true);
        setKeepScreenOn(true);
        // Чередуем два лупа между забегами, чтобы длинная сессия не звучала одинаково.
        musicTrack = (musicTrack + 1) & 1;
        if (musicPlayer != null) {
            releaseMusic();
            initMusic();
        }
        mode = progress.mode;
        hardcoreMode = mode == Progress.MODE_HARDCORE;
        zenMode = mode == Progress.MODE_ZEN;
        maxLives = hardcoreMode ? 1 : MAX_LIVES;
        gameRnd = new Random();
        pickupRnd = new Random();

        obstacles.clear();
        pickups.clear();
        particles.clear();
        scorePops.clear();
        runEvents.clear();
        runNeonBefore = progress.neonEarned;
        runNeonGained = 0L;
        runRankBefore = progress.rank();
        runSkinMask = skinMask();

        elapsed = 0f;
        difficulty = 0f;
        latePressure = 0f;
        score = 0f;
        neonBase = 0f;
        lives = maxLives;
        invuln = 1.0f;
        shake = 0f;
        flash = 0f;
        overTime = 0f;
        newRecord = false;
        shownScore = -1;
        combo = 0;
        comboTimer = 0f;
        comboPop = 0f;
        lastLevel = 0;
        announceTimer = 0f;

        runStars = 0;
        runDodged = 0;
        runMaxCombo = 0;
        scoreMult = 1f;
        closeMult = 1f;
        runMaxOverallMult = 1f;
        bossMult = 1f;
        levelMult = progress.startMultiplier();
        emergencyPhaseUsed = false;
        scoreBanked = false;
        revivePending = false;
        reviveUsed = false;
        shieldCharges = hardcoreMode ? 0 : progress.startingShieldCharges();
        magnetTimer = 0f;
        slowTimer = 0f;
        phaseTimer = 0f;
        doubleTimer = 0f;
        spawnPauseTimer = 0f;
        nextBossAt = BOSS_INTERVAL;
        runBossSeed = progress.bossesDefeated == 0 ? 0
                : Math.abs(progress.runs + progress.bossesDefeated) % 4;
        bossPending = false;
        bossQueueTimer = 0f;
        cleanBossState();
        bossSys.stage = 0;
        toastTimer = 0f;
        toastText = "";
        resumeTimer = 0f;
        exitArmed = 0f;
        pressedId = B_NONE;

        if (countsPersistentProgress()) {
            progress.runs++;
            progress.saveStats();
        }

        px = W / 2f;
        targetX = px;
        py = groundY();
        targetY = py;

        spawnTimer = 0.85f;
        coinTimer = 1.6f;
        heartTimer = 18f;
        trailTimer = 0f;
        specialTimer = 11f + gameRnd.nextFloat() * 5f;
        runEventKind = RE_NONE;
        runEventSeq = 1 + gameRnd.nextInt(RE_COUNT - 1);
        runEventLeft = 0f;
        runEventTimer = 0f;
        runEventWaveTimer = 0f;
        flareWarnTimer = 0f;
        flareFireTimer = 0f;
        flareCooldown = 0f;
        checkTimer = 0f;
        saveTimer = 5f;

        state = ST_PLAY;
        playSound(sndPower, 1.35f);
        if (countsPersistentProgress()) {
            int fresh = progress.refreshAchievements();
            toastAchievement(fresh);
        }
    }

    void resetMenu() {
        finishPendingRun();
        setKeepScreenOn(false);
        boolean finishedRun = !scoreBanked && score > 0f;
        if (finishedRun) {
            bankScore();
            progress.saveStats();
        }
        mode = progress.mode;
        state = ST_MENU;
        if (onRunChanged != null) onRunChanged.accept(false);
        resumeTimer = 0f;
        exitArmed = 0f;
        pressedId = B_NONE;
        scrollY = 0f;
        scrollVel = 0f;
        obstacles.clear();
        pickups.clear();
        particles.clear();
        scorePops.clear();
        elapsed = 0f;
        difficulty = 0f;
        latePressure = 0f;
        score = 0f;
        neonBase = 0f;
        lives = maxLives;
        invuln = 0f;
        shake = 0f;
        flash = 0f;
        inputLock = 0.15f;
        overTime = 0f;
        revivePending = false;
        reviveUsed = false;
        newRecord = false;
        combo = 0;
        comboTimer = 0f;
        comboPop = 0f;
        scoreMult = 1f;
        closeMult = 1f;
        runMaxOverallMult = 1f;
        bossMult = 1f;
        levelMult = progress.startMultiplier();
        emergencyPhaseUsed = false;
        announceTimer = 0f;
        shieldCharges = 0;
        magnetTimer = 0f;
        slowTimer = 0f;
        phaseTimer = 0f;
        doubleTimer = 0f;
        spawnPauseTimer = 0f;
        nextBossAt = BOSS_INTERVAL;
        bossPending = false;
        bossQueueTimer = 0f;
        cleanBossState();
        bossSys.stage = 0;
        runEventKind = RE_NONE;
        runEventLeft = 0f;
        runEventTimer = 0f;
        runEventWaveTimer = 0f;
        flareWarnTimer = 0f;
        flareFireTimer = 0f;
        flareCooldown = 0f;
        toastTimer = 0f;
        px = W / 2f;
        targetX = px;
        py = groundY();
        targetY = py;
        if (finishedRun) {
            checkProgress();
        }
    }

    void bankScore() {
        if (scoreBanked) {
            return;
        }
        scoreBanked = true;
        int finalScore = score >= Integer.MAX_VALUE
                ? Integer.MAX_VALUE : Math.max(0, (int) score);
        progress.recordScore(mode, finalScore);
        // «Дзен» — тренировка: рекорд обновляется, но неон за очки не даётся.
        // Неон считается от базы забега: множители очков влияют на него только
        // до потолка ×3, а «Хардкор» даёт фиксированный бонус +50%.
        if (!zenMode) {
            long gained = Math.round(neonBase * (hardcoreMode ? 1.5f : 1f));
            progress.addNeon((int) Math.min(Integer.MAX_VALUE, gained));
        }
        if (countsPersistentProgress()) {
            progress.addRun(mode, finalScore, Math.max(1, (int) elapsed));
        }
    }

    void bumpMultiplier() {
        scoreMult += progress.starMultiplierStep();
    }

    void resetMultiplier() {
        scoreMult = 1f;
    }

    void resetMultipliers() {
        scoreMult = 1f;
        closeMult = 1f;
    }

    String fmtMult(float m) {
        if (Math.abs(m - Math.round(m * 10f) / 10f) < 0.005f) {
            return String.format(java.util.Locale.getDefault(), "%.1f", m);
        }
        return String.format(java.util.Locale.getDefault(), "%.2f", m);
    }

    void checkProgress() {
        if (countsPersistentProgress() && combo > progress.bestCombo) {
            progress.bestCombo = combo;
        }
        if (countsPersistentProgress() && (int) elapsed > progress.bestTime) {
            progress.bestTime = (int) elapsed;
        }
        if (countsPersistentProgress()) {
            int fresh = progress.refreshAchievements();
            toastAchievement(fresh);
        }
    }

    void toastAchievement(int fresh) {
        if (fresh == 0) {
            return;
        }
        boolean toasted = false;
        for (int i = 0; i < Progress.ACH_COUNT; i++) {
            if ((fresh & (1 << i)) != 0) {
                if (!toasted) {
                    toast(sAchievementUnlocked + " · " + sAchName[i]);
                    toasted = true;
                }
                runEvents.add(new RunEvent(RunEvent.ACHIEVEMENT,
                        sAchievementUnlocked + " · " + sAchName[i], ""));
            }
        }
    }

    void toast(String text) {
        toastText = text;
        toastTimer = 2.2f;
    }

    void addParticle(float x, float y, float vx, float vy,
                     float life, float size, int color, float grav) {
        addParticle(x, y, vx, vy, life, size, color, grav, 0);
    }

    void addParticle(float x, float y, float vx, float vy,
                     float life, float size, int color, float grav, int style) {
        if (particles.size() > 420) {
            particles.remove(0);
        }
        Particle p = new Particle();
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.life = life;
        p.maxLife = life;
        p.size = size;
        p.color = color;
        p.grav = grav;
        p.style = style;
        particles.add(p);
    }

    void explode(float x, float y, int count, int color) {
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble() * Math.PI * 2.0;
            float sp = 70f + rnd.nextFloat() * 640f;
            addParticle(x, y,
                    (float) Math.cos(a) * sp,
                    (float) Math.sin(a) * sp,
                    0.35f + rnd.nextFloat() * 0.75f,
                    2.5f + rnd.nextFloat() * 8f,
                    color, 240f);
        }
    }

    void addScorePop(float x, float y, String text, int color) {
        if (scorePops.size() >= 28) {
            scorePops.remove(0);
        }
        ScorePop pop = new ScorePop();
        pop.x = x;
        pop.y = y;
        pop.text = text;
        pop.color = color;
        pop.life = 0.95f;
        pop.maxLife = pop.life;
        scorePops.add(pop);
    }

    void updateScorePops(float dt) {
        for (int i = scorePops.size() - 1; i >= 0; i--) {
            ScorePop pop = scorePops.get(i);
            pop.life -= dt;
            pop.y -= 58f * dt;
            if (pop.life <= 0f) {
                scorePops.remove(i);
            }
        }
    }

    void drawScorePops(Canvas c) {
        for (int i = 0; i < scorePops.size(); i++) {
            ScorePop pop = scorePops.get(i);
            float a = clamp(pop.life / pop.maxLife, 0f, 1f);
            text(c, pop.text, pop.x, pop.y, 28f,
                    Color.argb((int) (255f * a), Color.red(pop.color),
                            Color.green(pop.color), Color.blue(pop.color)),
                    tfBlack, Paint.Align.CENTER);
        }
    }
    void resolveBomb(float bx, float by) {
        int cleared = 0;
        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obs o = obstacles.get(i);
            if (o.boss) {
                // Бомба оглушает босса, бьёт дугой перегрузки и сбивает текущую атаку
                o.bounceFlash = 1f;
                conduitArcX = bx;
                conduitArcY = by;
                conduitArcTimer = 0.55f;
                bossSys.addOverload(BossRules.bombOverload());
                bossSys.stun = Math.max(bossSys.stun, 0.7f);
                bossSys.recoil = Math.max(bossSys.recoil, 0.35f);
                o.bossShotTimer = Math.max(o.bossShotTimer, 2.0f);
                bossLaserAimTimer = 0f;
                bossLaserFireTimer = 0f;
                bossDashWarnTimer = 0f;
                bossDashTimer = 0f;
                continue;
            }
            explode(o.x, o.y, 12, o.color);
            cleared++;
            obstacles.remove(i);
        }
        clearBossBullets();
        spawnPauseTimer = 1.1f;
        flash = 0.40f;
        shake = 26f;
        explode(bx, by, 40, C_ORANGE);
        for (int k = 0; k < 12; k++) {
            float ang = k * 30f;
            float spd = 260f + gameRnd.nextFloat() * 320f;
            addParticle(bx, by, (float) Math.cos(Math.toRadians(ang)) * spd,
                    (float) Math.sin(Math.toRadians(ang)) * spd, 0.50f, 9f, C_ORANGE, 0f, 2);
        }
        float points = award(150f + cleared * 90f);
        addScorePop(bx, by - 40f, "+" + fmt((int) points), C_ORANGE);
        playSound(sndHit, 0.7f);
    }
}
