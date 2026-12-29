package kr.gyulbit.gacha;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * 귤빛마을 네온 오락실 60fps 풀 그래픽 아케이드
 * 4대 미니게임: 스네이크 / 두더지 잡기 / 가위바위보 / 핑퐁 랠리 (서버 보상·최고기록 실시간 연동)
 */
public class ArcadeScreen extends Screen {
    private static final Identifier TEX_BG = GyulUiKit.tex("bg_arcade.png");
    private static final Random RNG = new Random();

    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private int bestSnake, bestMole, bestRps, bestPong;
    private String mode = "hub"; // hub | snake | mole | rps | pong

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    // --- [1] 스네이크 상태 (12x12 보드) ---
    private static final int SN_GRID = 12;
    private final Deque<int[]> snakeBody = new ArrayDeque<>();
    private int snDx = 1, snDy = 0, snNextDx = 1, snNextDy = 0;
    private int snAppleX = 8, snAppleY = 5;
    private int snScore = 0;
    private float snTimer = 0f;
    private boolean snOver = false;

    // --- [2] 두더지 잡기 상태 (3x3 구멍, 30초) ---
    private int moleActiveIdx = -1;
    private boolean moleGolden = false;
    private float molePopAnim = 0f;
    private float moleRemain = 30.0f;
    private float moleSpawnTimer = 0f;
    private int moleScore = 0;
    private int moleCombo = 0;
    private boolean moleOver = false;

    // --- [3] 가위바위보 상태 ---
    private int rpsStreak = 0;
    private String rpsPlayerPick = "";
    private String rpsCpuPick = "";
    private String rpsResultText = "아래에서 가위 · 바위 · 보를 선택하세요!";
    private int rpsResultCol = 0xFFE2E8F0;
    private float rpsAnim = 0f;

    // --- [4] 핑퐁 랠리 상태 (정규화 0..1 코트) ---
    private float pgPy = 0.5f, pgCy = 0.5f;
    private float pgBx = 0.5f, pgBy = 0.5f;
    private float pgVx = 0.55f, pgVy = 0.28f;
    private int pgPScore = 0, pgCScore = 0;
    private boolean pgOver = false;
    private boolean pgWon = false;
    private final List<float[]> pgTrail = new ArrayList<>();

    public ArcadeScreen(int bSnake, int bMole, int bRps, int bPong) {
        super(Component.literal("귤빛 네온 오락실"));
        this.bestSnake = bSnake;
        this.bestMole = bMole;
        this.bestRps = bRps;
        this.bestPong = bPong;
    }

    public void syncBest(int bSnake, int bMole, int bRps, int bPong, String toast, boolean isErr, boolean celebrate) {
        this.bestSnake = bSnake;
        this.bestMole = bMole;
        this.bestRps = bRps;
        this.bestPong = bPong;
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celebrate) {
            int[] pal = {0x38BDF8, 0xF472B6, 0xFDE047, 0x4ADE80, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 52, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.8f, 1.35f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3600L;
    }

    // ================= 게임 시작 헬퍼 =================
    private void startSnake() {
        mode = "snake";
        snakeBody.clear();
        snakeBody.addFirst(new int[]{4, 6});
        snakeBody.addLast(new int[]{3, 6});
        snakeBody.addLast(new int[]{2, 6});
        snDx = 1; snDy = 0; snNextDx = 1; snNextDy = 0;
        snScore = 0; snTimer = 0f; snOver = false;
        spawnSnakeApple();
        GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.7f, 1.4f);
    }

    private void spawnSnakeApple() {
        for (int tries = 0; tries < 80; tries++) {
            int rx = RNG.nextInt(SN_GRID);
            int ry = RNG.nextInt(SN_GRID);
            boolean hit = false;
            for (int[] s : snakeBody) if (s[0] == rx && s[1] == ry) { hit = true; break; }
            if (!hit) { snAppleX = rx; snAppleY = ry; return; }
        }
    }

    private void startMole() {
        mode = "mole";
        moleActiveIdx = -1;
        moleGolden = false;
        molePopAnim = 0f;
        moleRemain = 30.0f;
        moleSpawnTimer = 0.25f;
        moleScore = 0;
        moleCombo = 0;
        moleOver = false;
        GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.7f, 1.4f);
    }

    private void startRps() {
        mode = "rps";
        rpsStreak = 0;
        rpsPlayerPick = "";
        rpsCpuPick = "";
        rpsResultText = "아래에서 가위 · 바위 · 보를 선택하세요!";
        rpsResultCol = 0xFFE2E8F0;
        rpsAnim = 0f;
        GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.7f, 1.4f);
    }

    private void startPong() {
        mode = "pong";
        pgPy = 0.5f; pgCy = 0.5f;
        pgPScore = 0; pgCScore = 0;
        pgOver = false; pgWon = false;
        pgTrail.clear();
        resetPongBall(true);
        GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.7f, 1.4f);
    }

    private void resetPongBall(boolean towardCpu) {
        pgBx = 0.5f; pgBy = 0.5f;
        pgVx = (towardCpu ? 0.58f : -0.58f);
        pgVy = (RNG.nextFloat() - 0.5f) * 0.65f;
        pgTrail.clear();
    }

    // ================= 프레임 업데이트 =================
    private void updateGame(float dt, int mouseY, int boardY, int boardH) {
        if ("snake".equals(mode) && !snOver) {
            float stepInterval = Math.max(0.085f, 0.17f - snScore * 0.004f);
            snTimer += dt;
            if (snTimer >= stepInterval) {
                snTimer -= stepInterval;
                snDx = snNextDx; snDy = snNextDy;
                int[] head = snakeBody.peekFirst();
                int nx = head[0] + snDx;
                int ny = head[1] + snDy;
                boolean dead = nx < 0 || nx >= SN_GRID || ny < 0 || ny >= SN_GRID;
                if (!dead) {
                    for (int[] s : snakeBody) {
                        if (s[0] == nx && s[1] == ny) { dead = true; break; }
                    }
                }
                if (dead) {
                    snOver = true;
                    GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.8f, 0.85f);
                    if (snScore > 0) {
                        GyulbitGachaMod.sendServerCommand("gyul_arc_finish snake " + snScore);
                    }
                } else {
                    snakeBody.addFirst(new int[]{nx, ny});
                    if (nx == snAppleX && ny == snAppleY) {
                        snScore++;
                        GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.75f, 1.45f);
                        int[] pal = {0x4ADE80, 0xFDE047, 0xFB7185};
                        GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.5f, 18, pal);
                        spawnSnakeApple();
                    } else {
                        snakeBody.removeLast();
                    }
                }
            }
        } else if ("mole".equals(mode) && !moleOver) {
            moleRemain -= dt;
            if (moleRemain <= 0f) {
                moleRemain = 0f;
                moleOver = true;
                moleActiveIdx = -1;
                GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.75f, 1.25f);
                if (moleScore > 0) {
                    GyulbitGachaMod.sendServerCommand("gyul_arc_finish mole " + moleScore);
                }
                return;
            }
            moleSpawnTimer -= dt;
            if (moleActiveIdx >= 0) {
                molePopAnim = Math.min(1f, molePopAnim + dt * 7f);
            }
            if (moleSpawnTimer <= 0f) {
                if (moleActiveIdx >= 0) moleCombo = 0; // 놓침
                moleActiveIdx = RNG.nextInt(9);
                moleGolden = RNG.nextFloat() < 0.16f;
                molePopAnim = 0f;
                moleSpawnTimer = Math.max(0.55f, 1.15f - (30f - moleRemain) * 0.015f);
            }
        } else if ("rps".equals(mode)) {
            if (rpsAnim > 0f) rpsAnim = Math.max(0f, rpsAnim - dt * 2.5f);
        } else if ("pong".equals(mode) && !pgOver) {
            // 마우스로 플레이어 패들 부드럽게 조작
            float targetY = Math.max(0.12f, Math.min(0.88f, (mouseY - boardY) / (float) Math.max(1, boardH)));
            pgPy += (targetY - pgPy) * Math.min(1f, dt * 16f);

            // CPU 패들 AI
            float cpuSpd = 0.62f;
            if (pgCy < pgBy - 0.03f) pgCy = Math.min(0.88f, pgCy + cpuSpd * dt);
            else if (pgCy > pgBy + 0.03f) pgCy = Math.max(0.12f, pgCy - cpuSpd * dt);

            pgBx += pgVx * dt;
            pgBy += pgVy * dt;
            pgTrail.add(new float[]{pgBx, pgBy});
            if (pgTrail.size() > 10) pgTrail.remove(0);

            if (pgBy <= 0.04f) { pgBy = 0.04f; pgVy = Math.abs(pgVy); GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.4f, 1.5f); }
            if (pgBy >= 0.96f) { pgBy = 0.96f; pgVy = -Math.abs(pgVy); GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.4f, 1.5f); }

            // 플레이어 패들 충돌 (x ≈ 0.07)
            if (pgBx <= 0.085f && pgVx < 0 && Math.abs(pgBy - pgPy) < 0.14f) {
                pgBx = 0.086f;
                pgVx = Math.min(1.15f, Math.abs(pgVx) * 1.06f);
                pgVy += (pgBy - pgPy) * 2.2f;
                GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.6f, 1.6f);
            }
            // CPU 패들 충돌 (x ≈ 0.93)
            if (pgBx >= 0.915f && pgVx > 0 && Math.abs(pgBy - pgCy) < 0.14f) {
                pgBx = 0.914f;
                pgVx = -Math.min(1.15f, Math.abs(pgVx) * 1.05f);
                pgVy += (pgBy - pgCy) * 2.0f;
                GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.6f, 1.15f);
            }

            if (pgBx < 0f) {
                pgCScore++;
                GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 0.9f);
                if (pgCScore >= 5) {
                    pgOver = true; pgWon = false;
                    GyulbitGachaMod.sendServerCommand("gyul_arc_finish pong 0");
                } else resetPongBall(true);
            } else if (pgBx > 1f) {
                pgPScore++;
                GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
                if (pgPScore >= 5) {
                    pgOver = true; pgWon = true;
                    GyulbitGachaMod.sendServerCommand("gyul_arc_finish pong 1");
                } else resetPongBall(false);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        displayedMoney += (GyulbitGachaMod.playerMoney - displayedMoney) * Math.min(1.0, dt * 10.0);

        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x880B0718);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x38BDF8, 0xF472B6, 0xFDE047, 26);

        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(392, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 상단 헤더
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD1A1030, 0xDD100A20, 0xFFF472B6, 0xFF38BDF8);
        g.text(this.font, "🕹 귤빛마을 네온 아케이드 오락실", px + 14, py - 26, 0xFFFDE047, true);
        String moneyStr = "보유 소지금: " + GyulUiKit.fmtWon(Math.round(displayedMoney));
        g.text(this.font, moneyStr, px + panelW - this.font.width(moneyStr) - 44, py - 26, 0xFF6EE7B7, true);

        int closeX = px + panelW - 30;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF7F1D1D, 0xFF450A0A, 0xFFEF4444, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        if (!"hub".equals(mode)) {
            int bkX = px + 6;
            boolean bkH = mouseX >= bkX && mouseX <= bkX + 94 && mouseY >= py + 4 && mouseY <= py + 26;
            GyulUiKit.drawPillButton(g, this.font, bkX, py + 4, 94, 22, "◀ 오락실 로비", 0xFF312E81, 0xFF1E1B4B, 0xFF818CF8, bkH, true);
            hits.add(new GyulUiKit.HitRect(bkX, py + 4, 94, 22, () -> {
                mode = "hub";
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.1f);
            }));
        }

        int bodyY = py + ("hub".equals(mode) ? 4 : 32);
        int bodyH = panelH - (bodyY - py);

        updateGame(dt, mouseY, bodyY + 34, bodyH - 48);

        if ("hub".equals(mode)) {
            drawHub(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else if ("snake".equals(mode)) {
            drawSnake(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else if ("mole".equals(mode)) {
            drawMole(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else if ("rps".equals(mode)) {
            drawRps(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else {
            drawPong(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawHub(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC160E28, 0xCC0D081A, 0x8838BDF8, 0xFFF472B6);
        g.centeredText(this.font, "✦ 60fps 풀 그래픽 미니게임 — 플레이하면 소지금 & 통합레벨 XP 즉시 지급! ✦",
                px + panelW / 2, bodyY + 14, 0xFFFDE68A);

        int pad = 16;
        int gap = 14;
        int cw = (panelW - pad * 2 - gap) / 2;
        int ch = (bodyH - 54 - gap) / 2;

        drawCabinet(g, px + pad, bodyY + 36, cw, ch, "🐍 스네이크 (SNAKE)",
                "WASD / 방향키로 사과 먹기!", "최고기록: " + bestSnake + "점 · 사과당 8원+2XP",
                0xFF4ADE80, 0xFF059669, mouseX, mouseY, this::startSnake);

        drawCabinet(g, px + pad + cw + gap, bodyY + 36, cw, ch, "🔨 두더지 잡기 (WHACK-A-MOLE)",
                "30초 타임어택! 황금 두더지는 3배!", "최고기록: " + bestMole + "점 · 점수당 6원+2XP",
                0xFFFBBF24, 0xFFD97706, mouseX, mouseY, this::startMole);

        drawCabinet(g, px + pad, bodyY + 36 + ch + gap, cw, ch, "✊ 가위바위보 (RPS BATTLE)",
                "CPU와 짜릿한 연승 대결!", "최고연승: " + bestRps + "연승 · 승리 시 15~50원",
                0xFFF472B6, 0xFFDB2777, mouseX, mouseY, this::startRps);

        drawCabinet(g, px + pad + cw + gap, bodyY + 36 + ch + gap, cw, ch, "🏓 핑퐁 랠리 (NEON PONG)",
                "마우스로 패들 조작! 5점 선취승!", "총 승리: " + bestPong + "승 · 승리 60원 / 참가 10원",
                0xFF38BDF8, 0xFF0284C7, mouseX, mouseY, this::startPong);
    }

    private void drawCabinet(GuiGraphicsExtractor g, int x, int y, int w, int h, String title, String desc, String stat,
                             int borderCol, int btnCol, int mouseX, int mouseY, Runnable onPlay) {
        boolean hov = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        GyulUiKit.fillRoundedR(g, x, y, w, h, 12, hov ? 0xDD251842 : 0xCC1B1130, hov ? 0xDD170E2B : 0xCC110B20);
        GyulUiKit.drawRoundedBorderR(g, x, y, w, h, 12, hov ? 0xFFFDE047 : borderCol);
        g.text(this.font, title, x + 14, y + 14, 0xFFF8FAFC, true);
        g.text(this.font, desc, x + 14, y + 34, 0xFFCBD5E1, false);
        g.text(this.font, stat, x + 14, y + 52, 0xFFFDE68A, false);

        int bw = 110;
        int bx = x + w - bw - 14;
        int by = y + h - 34;
        GyulUiKit.drawPillButton(g, this.font, bx, by, bw, 24, "▶ PLAY", btnCol, 0xFF111827, borderCol, hov, true);
        hits.add(new GyulUiKit.HitRect(x, y, w, h, onPlay));
    }

    private void drawSnake(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD4101B22, 0xD4081016, 0xAA4ADE80, 0xFF4ADE80);
        g.centeredText(this.font, "🐍 SNAKE  |  점수: " + snScore + "점  |  최고: " + Math.max(bestSnake, snScore) + "점  |  WASD/방향키",
                px + panelW / 2, bodyY + 10, 0xFF86EFAC);

        int cell = Math.min(22, (bodyH - 48) / SN_GRID);
        int boardPx = cell * SN_GRID;
        int bx = px + (panelW - boardPx) / 2;
        int by = bodyY + 30;

        GyulUiKit.fillRoundedR(g, bx - 4, by - 4, boardPx + 8, boardPx + 8, 8, 0xFF0A141C, 0xFF060C12);
        GyulUiKit.drawRoundedBorderR(g, bx - 4, by - 4, boardPx + 8, boardPx + 8, 8, 0xFF4ADE80);

        for (int r = 0; r < SN_GRID; r++) {
            for (int c = 0; c < SN_GRID; c++) {
                int col = ((r + c) % 2 == 0) ? 0xFF0F2028 : 0xFF0C1A22;
                g.fill(bx + c * cell, by + r * cell, bx + (c + 1) * cell, by + (r + 1) * cell, col);
            }
        }

        // 사과
        int ax = bx + snAppleX * cell;
        int ay = by + snAppleY * cell;
        GyulUiKit.fillRoundedR(g, ax + 3, ay + 3, cell - 6, cell - 6, 5, 0xFFEF4444, 0xFFB91C1C);

        // 뱀 몸통
        int idx = 0;
        for (int[] s : snakeBody) {
            int sx = bx + s[0] * cell;
            int sy = by + s[1] * cell;
            int cTop = (idx == 0) ? 0xFF38BDF8 : 0xFF34D399;
            int cBot = (idx == 0) ? 0xFF0284C7 : 0xFF059669;
            GyulUiKit.fillRoundedR(g, sx + 2, sy + 2, cell - 4, cell - 4, 4, cTop, cBot);
            idx++;
        }

        if (snOver) {
            g.fill(bx, by, bx + boardPx, by + boardPx, 0xAA000000);
            g.centeredText(this.font, "GAME OVER! 최종 점수: " + snScore + "점", bx + boardPx / 2, by + boardPx / 2 - 22, 0xFFFDE047);
            int rbx = bx + boardPx / 2 - 60;
            int rby = by + boardPx / 2 + 2;
            boolean hov = mouseX >= rbx && mouseX <= rbx + 120 && mouseY >= rby && mouseY <= rby + 28;
            GyulUiKit.drawPillButton(g, this.font, rbx, rby, 120, 28, "🔄 다시 도전", 0xFF059669, 0xFF047857, 0xFF4ADE80, hov, true);
            hits.add(new GyulUiKit.HitRect(rbx, rby, 120, 28, this::startSnake));
        }
    }

    private void drawMole(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD421170E, 0xD4140D08, 0xAAFBBF24, 0xFFFBBF24);
        g.centeredText(this.font, "🔨 두더지 잡기  |  점수: " + moleScore + "점  |  콤보: x" + Math.max(1, moleCombo)
                + "  |  남은 시간: " + String.format("%.1f초", moleRemain), px + panelW / 2, bodyY + 10, 0xFFFDE047);

        int holeW = 104, holeH = 72, gap = 14;
        int gridW = holeW * 3 + gap * 2;
        int gridH = holeH * 3 + gap * 2;
        int gx = px + (panelW - gridW) / 2;
        int gy = bodyY + 36 + Math.max(0, (bodyH - 46 - gridH) / 2);

        for (int i = 0; i < 9; i++) {
            int col = i % 3;
            int row = i / 3;
            int hx = gx + col * (holeW + gap);
            int hy = gy + row * (holeH + gap);
            boolean active = (i == moleActiveIdx) && !moleOver;
            boolean hov = mouseX >= hx && mouseX <= hx + holeW && mouseY >= hy && mouseY <= hy + holeH;

            GyulUiKit.fillRoundedR(g, hx, hy, holeW, holeH, 12, 0xCC2A1E14, 0xCC18100A);
            GyulUiKit.drawRoundedBorderR(g, hx, hy, holeW, holeH, 12, active ? (moleGolden ? 0xFFFDE047 : 0xFFFB923C) : 0x5578716C);
            GyulUiKit.fillEllipseHalo(g, hx + holeW / 2, hy + holeH - 16, 36, 10, 0xDD0A0705);

            if (active) {
                int popH = (int) (36 * molePopAnim);
                int my = hy + holeH - 16 - popH;
                int mTop = moleGolden ? 0xFFFDE047 : 0xFFD97706;
                int mBot = moleGolden ? 0xFFD97706 : 0xFF92400E;
                GyulUiKit.fillRoundedR(g, hx + holeW / 2 - 22, my, 44, popH + 6, 14, mTop, mBot);
                g.centeredText(this.font, moleGolden ? "★^▽^★" : "•ᴥ•", hx + holeW / 2, my + 8, 0xFF1C1917);
                final int idxCopy = i;
                hits.add(new GyulUiKit.HitRect(hx, hy, holeW, holeH, () -> {
                    if (moleActiveIdx == idxCopy && !moleOver) {
                        moleCombo++;
                        int pts = (moleGolden ? 3 : 1) * (1 + moleCombo / 4);
                        moleScore += pts;
                        moleActiveIdx = -1;
                        moleSpawnTimer = 0.12f;
                        int[] pal = moleGolden ? new int[]{0xFDE047, 0xF59E0B, 0xFFFFFF} : new int[]{0xFB923C, 0xFBBF24};
                        GyulUiKit.spawnBurst(particles, hx + holeW / 2f, hy + holeH / 2f, 22, pal);
                        GyulbitGachaMod.playSound(SoundEvents.ANVIL_LAND, 0.45f, moleGolden ? 1.6f : 1.25f);
                    }
                }));
            } else if (hov && !moleOver) {
                GyulUiKit.drawRoundedBorderR(g, hx, hy, holeW, holeH, 12, 0x88FDE68A);
            }
        }

        if (moleOver) {
            g.fill(gx - 10, gy - 10, gx + gridW + 10, gy + gridH + 10, 0xBB000000);
            g.centeredText(this.font, "타임 오버! 최종 점수: " + moleScore + "점", px + panelW / 2, gy + gridH / 2 - 22, 0xFFFDE047);
            int rbx = px + panelW / 2 - 60;
            int rby = gy + gridH / 2 + 2;
            boolean hov = mouseX >= rbx && mouseX <= rbx + 120 && mouseY >= rby && mouseY <= rby + 28;
            GyulUiKit.drawPillButton(g, this.font, rbx, rby, 120, 28, "🔄 다시 도전", 0xFFD97706, 0xFFB45309, 0xFFFDE047, hov, true);
            hits.add(new GyulUiKit.HitRect(rbx, rby, 120, 28, this::startMole));
        }
    }

    private void drawRps(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD4231028, 0xD4140918, 0xAAF472B6, 0xFFF472B6);
        int cx = px + panelW / 2;
        g.centeredText(this.font, "✊ 가위바위보 네온 배틀  |  현재 연승: 🔥 " + rpsStreak + "연승  |  최고: " + Math.max(bestRps, rpsStreak) + "연승",
                cx, bodyY + 14, 0xFFF9A8D4);

        // 대결 스테이지
        int stY = bodyY + 46;
        GyulUiKit.fillRoundedR(g, cx - 220, stY, 170, 110, 14, 0xCC1E1B4B, 0xCC0F172A);
        GyulUiKit.drawRoundedBorderR(g, cx - 220, stY, 170, 110, 14, 0xFF38BDF8);
        g.centeredText(this.font, "MY PICK", cx - 135, stY + 14, 0xFF7DD3FC);
        g.centeredText(this.font, rpsPlayerPick.isEmpty() ? "?" : rpsPlayerPick, cx - 135, stY + 54, 0xFFF8FAFC);

        g.centeredText(this.font, "VS", cx, stY + 50, 0xFFFDE047);

        GyulUiKit.fillRoundedR(g, cx + 50, stY, 170, 110, 14, 0xCC3B0764, 0xCC1E0A2E);
        GyulUiKit.drawRoundedBorderR(g, cx + 50, stY, 170, 110, 14, 0xFFF472B6);
        g.centeredText(this.font, "CPU PICK", cx + 135, stY + 14, 0xFFF9A8D4);
        g.centeredText(this.font, rpsCpuPick.isEmpty() ? "?" : rpsCpuPick, cx + 135, stY + 54, 0xFFF8FAFC);

        g.centeredText(this.font, rpsResultText, cx, stY + 130, rpsResultCol);

        // 3개 선택 버튼
        String[] picks = {"✌ 가위", "✊ 바위", "✋ 보"};
        int bw = 136, gap = 16;
        int sx = cx - (bw * 3 + gap * 2) / 2;
        int by = stY + 164;
        for (int i = 0; i < 3; i++) {
            int bx = sx + i * (bw + gap);
            boolean hov = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + 40;
            GyulUiKit.drawPillButton(g, this.font, bx, by, bw, 40, picks[i], 0xFF9333EA, 0xFF6B21A8, 0xFFF472B6, hov, true);
            final int pIdx = i;
            hits.add(new GyulUiKit.HitRect(bx, by, bw, 40, () -> playRpsRound(pIdx, picks)));
        }
    }

    private void playRpsRound(int pIdx, String[] picks) {
        int cIdx = RNG.nextInt(3);
        rpsPlayerPick = picks[pIdx];
        rpsCpuPick = picks[cIdx];
        rpsAnim = 1.0f;
        if (pIdx == cIdx) {
            rpsResultText = "무승부! 연승은 유지됩니다!";
            rpsResultCol = 0xFFFDE68A;
            GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.7f, 1.0f);
        } else if ((pIdx == 0 && cIdx == 2) || (pIdx == 1 && cIdx == 0) || (pIdx == 2 && cIdx == 1)) {
            rpsStreak++;
            rpsResultText = "승리!! 🔥 " + rpsStreak + "연승 달성! (즉시 보상 지급)";
            rpsResultCol = 0xFF4ADE80;
            int[] pal = {0x4ADE80, 0xFDE047, 0xF472B6};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.48f, 34, pal);
            GyulbitGachaMod.sendServerCommand("gyul_arc_finish rps " + rpsStreak);
        } else {
            rpsResultText = "패배... 연승이 초기화되었습니다! 다시 도전!";
            rpsResultCol = 0xFFF87171;
            rpsStreak = 0;
            GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.75f, 0.9f);
        }
    }

    private void drawPong(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD40A1626, 0xD4060D18, 0xAA38BDF8, 0xFF38BDF8);
        g.centeredText(this.font, "🏓 NEON PONG  |  나 " + pgPScore + "  :  " + pgCScore + " CPU  (마우스 위·아래 이동 · 5점 선취승)",
                px + panelW / 2, bodyY + 10, 0xFF7DD3FC);

        int bx = px + 24;
        int by = bodyY + 34;
        int bw = panelW - 48;
        int bh = bodyH - 48;

        GyulUiKit.fillRoundedR(g, bx, by, bw, bh, 10, 0xFF060E1A, 0xFF040912);
        GyulUiKit.drawRoundedBorderR(g, bx, by, bw, bh, 10, 0xFF38BDF8);

        // 중앙 점선
        for (int yy = by + 8; yy < by + bh - 8; yy += 14) {
            g.fill(bx + bw / 2 - 1, yy, bx + bw / 2 + 1, yy + 7, 0x4438BDF8);
        }

        // 공 잔상 + 공
        for (int i = 0; i < pgTrail.size(); i++) {
            float[] tp = pgTrail.get(i);
            int tx = bx + (int) (tp[0] * bw);
            int ty = by + (int) (tp[1] * bh);
            int a = (int) (180 * (i + 1) / (float) pgTrail.size());
            g.fill(tx - 3, ty - 3, tx + 3, ty + 3, (a << 24) | 0x38BDF8);
        }
        int ballX = bx + (int) (pgBx * bw);
        int ballY = by + (int) (pgBy * bh);
        GyulUiKit.fillRoundedR(g, ballX - 5, ballY - 5, 10, 10, 5, 0xFFFFFFFF, 0xFFFDE047);

        // 플레이어(좌) / CPU(우) 패들
        int padH = (int) (bh * 0.24f);
        int pTop = by + (int) (pgPy * bh) - padH / 2;
        int cTop = by + (int) (pgCy * bh) - padH / 2;
        GyulUiKit.fillRoundedR(g, bx + (int) (bw * 0.06f), pTop, 9, padH, 4, 0xFF38BDF8, 0xFF0284C7);
        GyulUiKit.fillRoundedR(g, bx + (int) (bw * 0.94f) - 9, cTop, 9, padH, 4, 0xFFF472B6, 0xFFDB2777);

        if (pgOver) {
            g.fill(bx, by, bx + bw, by + bh, 0xBB000000);
            g.centeredText(this.font, pgWon ? "🏆 승리!! (60원 + 15XP 지급)" : "아쉬운 패배! (참가상 10원 지급)",
                    bx + bw / 2, by + bh / 2 - 22, pgWon ? 0xFFFDE047 : 0xFFFCA5A5);
            int rbx = bx + bw / 2 - 60;
            int rby = by + bh / 2 + 2;
            boolean hov = mouseX >= rbx && mouseX <= rbx + 120 && mouseY >= rby && mouseY <= rby + 28;
            GyulUiKit.drawPillButton(g, this.font, rbx, rby, 120, 28, "🔄 다시 대결", 0xFF0284C7, 0xFF0369A1, 0xFF38BDF8, hov, true);
            hits.add(new GyulUiKit.HitRect(rbx, rby, 120, 28, this::startPong));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ("snake".equals(mode) && !snOver) {
            Minecraft mc = Minecraft.getInstance();
            int k = event.key();
            int kc = event.keycode();
            boolean up = event.isUp() || k == 87 || kc == 87 || (mc != null && mc.options.keyUp.matches(event));
            boolean dn = event.isDown() || k == 83 || kc == 83 || (mc != null && mc.options.keyDown.matches(event));
            boolean lt = event.isLeft() || k == 65 || kc == 65 || (mc != null && mc.options.keyLeft.matches(event));
            boolean rt = event.isRight() || k == 68 || kc == 68 || (mc != null && mc.options.keyRight.matches(event));
            if (up && snDy != 1) { snNextDx = 0; snNextDy = -1; return true; }
            if (dn && snDy != -1) { snNextDx = 0; snNextDy = 1; return true; }
            if (lt && snDx != 1) { snNextDx = -1; snNextDy = 0; return true; }
            if (rt && snDx != -1) { snNextDx = 1; snNextDy = 0; return true; }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x();
        double my = event.y();
        for (GyulUiKit.HitRect h : hits) {
            if (h.contains(mx, my)) {
                h.action().run();
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        if (GyulbitGachaMod.activeArcadeScreen == this) {
            GyulbitGachaMod.activeArcadeScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
