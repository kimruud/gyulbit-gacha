package kr.gyulbit.gacha;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * 귤빛마을 RPG 대장간 UI (용광로·모루 다크 판타지 RPG 테마 · 60fps 수리 망치질 & 장비 강화 애니메이션)
 */
public class BlacksmithScreen extends Screen {
    private static final Identifier TEX_BG = GyulUiKit.tex("bg_blacksmith.png");
    private static final Identifier ICON_ANVIL = GyulUiKit.tex("icon_p2_anvil.png");
    private static final Identifier ICON_CRYSTAL = GyulUiKit.tex("icon_p2_crystal.png");

    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "repair"; // repair | enhance
    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    // 서버 동기화 데이터
    private String itemName = "장비를 손에 들어주세요";
    private boolean canRepair = false;
    private int curDur = 0;
    private int maxDur = 0;
    private String tierLabel = "-";
    private long cost30 = 0;
    private long cost60 = 0;
    private long cost100 = 0;

    private boolean canEnhance = false;
    private String enhCat = "-";
    private int enhLevel = 0;
    private int enhRate = 0;
    private long enhCost = 0;

    // 애니메이션 상태 (수리 2.8초 / 강화 3.0초)
    private String animMode = ""; // "" | "repair" | "enhance"
    private int animRepairTier = 3;
    private long animStartMs = 0;
    private int animStrikes = 0;
    private float shakePower = 0f;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public BlacksmithScreen(String initTab) {
        super(Component.literal("귤빛 RPG 대장간"));
        if ("enhance".equals(initTab)) this.activeTab = "enhance";
    }

    public void syncState(String itemName, boolean canRepair, int curDur, int maxDur, String tierLabel,
                          long c30, long c60, long c100, boolean canEnhance, String enhCat,
                          int enhLevel, int enhRate, long enhCost, String toast, boolean isErr, int resultCode) {
        this.itemName = itemName;
        this.canRepair = canRepair;
        this.curDur = curDur;
        this.maxDur = maxDur;
        this.tierLabel = tierLabel;
        this.cost30 = c30;
        this.cost60 = c60;
        this.cost100 = c100;
        this.canEnhance = canEnhance;
        this.enhCat = enhCat;
        this.enhLevel = enhLevel;
        this.enhRate = enhRate;
        this.enhCost = enhCost;

        if (toast != null && !toast.isEmpty()) {
            showToast(toast, isErr);
        }
        if (resultCode == 1) {
            // 수리/강화 성공 대폭발
            int[] goldPal = {0xFDE047, 0xFB923C, 0x38BDF8, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.44f, 72, goldPal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.75f, 1.3f);
            shakePower = 4f;
        } else if (resultCode == 2) {
            // 강화 실패 붉은 불꽃 연기
            int[] failPal = {0xEF4444, 0x991B1B, 0x64748B, 0xF97316};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.44f, 48, failPal);
            GyulbitGachaMod.playSound(SoundEvents.ANVIL_LAND, 0.65f, 0.7f);
            shakePower = 6f;
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3000;
    }

    private void startRepairAnim(int tier) {
        if (!animMode.isEmpty() || !canRepair) return;
        animMode = "repair";
        animRepairTier = tier;
        animStartMs = Util.getMillis();
        animStrikes = 0;
        GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.6f, 1.1f);
    }

    private void startEnhanceAnim() {
        if (!animMode.isEmpty() || !canEnhance) return;
        animMode = "enhance";
        animStartMs = Util.getMillis();
        animStrikes = 0;
        GyulbitGachaMod.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 0.7f, 1.0f);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        if (GyulbitGachaMod.activeBlacksmithScreen == this) {
            GyulbitGachaMod.activeBlacksmithScreen = null;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x55120808, 0xAA0A0606);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xF97316, 0xEF4444, 0xFDE047, 46);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        double targetMoney = GyulbitGachaMod.playerMoney;
        displayedMoney += (targetMoney - displayedMoney) * Math.min(1.0, dt * 11.0);
        if (Math.abs(targetMoney - displayedMoney) < 1.0) displayedMoney = targetMoney;

        shakePower = Math.max(0f, shakePower - dt * 18f);

        // 수리 / 강화 애니메이션 진행 로직
        float animProg = 0f;
        if ("repair".equals(animMode)) {
            long el = now - animStartMs;
            animProg = Math.min(1f, el / 2800f);
            int expectedStrikes = (el >= 2100) ? 3 : (el >= 1300 ? 2 : (el >= 500 ? 1 : 0));
            if (expectedStrikes > animStrikes) {
                animStrikes = expectedStrikes;
                shakePower = 5.5f;
                GyulbitGachaMod.playSound(SoundEvents.ANVIL_USE, 0.7f, 0.95f + animStrikes * 0.1f);
                int[] sparks = {0xFDE047, 0xF97316, 0xFB923C, 0xFFFFFF};
                GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.44f, 34, sparks);
            }
            if (el >= 2800L) {
                animMode = "";
                GyulbitGachaMod.sendServerCommand("gyul_bs_repair " + animRepairTier);
            }
        } else if ("enhance".equals(animMode)) {
            long el = now - animStartMs;
            animProg = Math.min(1f, el / 3000f);
            int expectedPulse = (int) (el / 550L);
            if (expectedPulse > animStrikes && el < 2800L) {
                animStrikes = expectedPulse;
                shakePower = 2.5f + animProg * 3.5f;
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.5f, 0.9f + animProg * 0.7f);
                int[] arcane = {0xC084FC, 0xFDE047, 0x38BDF8, 0xFFFFFF};
                GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.44f, 22, arcane);
            }
            if (el >= 3000L) {
                animMode = "";
                GyulbitGachaMod.sendServerCommand("gyul_bs_enhance");
            }
        }

        int sx = (shakePower > 0.2f) ? (int) (Math.sin(now * 0.09) * shakePower) : 0;
        int sy = (shakePower > 0.2f) ? (int) (Math.cos(now * 0.11) * shakePower * 0.7) : 0;

        float openProg = GyulUiKit.easeOutCubic((now - openMs) / 240f);
        int yOff = (int) ((1f - openProg) * 12f);

        int frameW = Math.min(this.width - 24, 480);
        int frameH = Math.min(this.height - 20, 310);
        int fx = (this.width - frameW) / 2 + sx;
        int fy = (this.height - frameH) / 2 + yOff + sy;
        int cx = fx + frameW / 2;

        // RPG 다크 옵시디언 + 용광로 골드 프레임
        int accent = "enhance".equals(activeTab) ? 0xFFA855F7 : 0xFFF97316;
        GyulUiKit.drawGlassPanel(g, fx, fy, frameW, frameH, 0xEA1D1418, 0xF4100B0E, 0xDDF97316, accent);

        // 헤더
        g.text(this.font, "§6§l⚒ §f§l귤빛 대장간 · 마력 강화소", fx + 14, fy + 10, 0xFFFFFFFF, true);
        g.text(this.font, "§e보유 소지금: §f§l" + GyulUiKit.fmtWon((long) displayedMoney), fx + 14, fy + 22, 0xFFFDE68A, false);

        boolean busy = !animMode.isEmpty();
        int closeX = fx + frameW - 26;
        int closeY = fy + 9;
        boolean closeHov = !busy && mouseX >= closeX && mouseX <= closeX + 18 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 18, 18, "✕", 0xDD991B1B, 0xDD5B1010, 0xFFFCA5A5, closeHov, !busy);
        if (!busy) hits.add(new GyulUiKit.HitRect(closeX, closeY, 18, 18, this::onClose));

        // 2개 메인 캡슐 탭
        int tabY = fy + 38;
        int tabW = (frameW - 32) / 2;
        boolean repSel = "repair".equals(activeTab);
        boolean enhSel = "enhance".equals(activeTab);
        boolean repH = !busy && mouseX >= fx + 12 && mouseX <= fx + 12 + tabW && mouseY >= tabY && mouseY <= tabY + 22;
        boolean enhH = !busy && mouseX >= fx + 20 + tabW && mouseX <= fx + 20 + tabW * 2 && mouseY >= tabY && mouseY <= tabY + 22;
        GyulUiKit.drawTabPill(g, this.font, fx + 12, tabY, tabW, 22, "🔨 대장간 장비 수리", 0xFFF97316, repSel, repH);
        GyulUiKit.drawTabPill(g, this.font, fx + 20 + tabW, tabY, tabW, 22, "⚡ 마력 장비 강화", 0xFFA855F7, enhSel, enhH);
        if (!busy) {
            hits.add(new GyulUiKit.HitRect(fx + 12, tabY, tabW, 22, () -> {
                activeTab = "repair";
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.55f, 1.2f);
            }));
            hits.add(new GyulUiKit.HitRect(fx + 20 + tabW, tabY, tabW, 22, () -> {
                activeTab = "enhance";
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.55f, 1.3f);
            }));
        }

        // 중앙 RPG 쇼케이스 제단
        int altarY = tabY + 30;
        int altarH = frameH - 82;
        GyulUiKit.drawGlassPanel(g, fx + 14, altarY, frameW - 28, altarH, 0xBB181014, 0xDD0E090C, 0x88F97316, accent);

        int iconCy = altarY + 46;
        int haloCol = repSel ? 0x44F97316 : 0x44A855F7;
        int haloExtra = busy ? (int) (Math.sin(now * 0.025) * 6) : 0;
        GyulUiKit.fillEllipseHalo(g, cx, iconCy, 42 + haloExtra, 32 + haloExtra / 2, haloCol);
        GyulUiKit.fillEllipseHalo(g, cx, iconCy + 22, 34, 7, repSel ? 0x66F97316 : 0x66C084FC);
        GyulUiKit.drawFullTex(g, repSel ? ICON_ANVIL : ICON_CRYSTAL, cx - 28, iconCy - 28, 56, 56);

        g.centeredText(this.font, "§6§l✦ " + itemName, cx, altarY + 84, 0xFFFFFFFF);

        if (busy) {
            String msg = "repair".equals(animMode)
                    ? "§e§l🔨 모루 위에서 장비를 벼리는 중... (" + animStrikes + "/3 타격)"
                    : "§d§l⚡ 고대 마력 결정으로 장비를 강화하는 중...";
            g.centeredText(this.font, msg, cx, altarY + 106, 0xFFFFFFFF);
            GyulUiKit.drawProgressBar(g, fx + 54, altarY + 126, frameW - 108, 14, animProg,
                    repSel ? 0xFFF97316 : 0xFFA855F7, 0xFFFDE047, 0xCC1B1218);
            g.centeredText(this.font, "§f§l" + (int) (animProg * 100) + "%", cx, altarY + 129, 0xFFFFFFFF);
        } else if (repSel) {
            // 수리 탭 UI
            if (maxDur > 0) {
                float durRatio = (float) curDur / Math.max(1, maxDur);
                g.centeredText(this.font, "§7수리 등급: §f" + tierLabel + " §8| §7내구도: §e" + curDur + " §7/ §f" + maxDur, cx, altarY + 99, 0xFFCBD5E1);
                GyulUiKit.drawProgressBar(g, fx + 64, altarY + 114, frameW - 128, 11, durRatio,
                        durRatio < 0.3f ? 0xFFEF4444 : 0xFF22C55E, 0xFF86EFAC, 0xCC1E1618);
            } else {
                g.centeredText(this.font, "§7수리할 장비(도구·무기·갑옷)를 손에 들고 열어주세요.", cx, altarY + 106, 0xFF94A3B8);
            }

            // 3단계 수리 버튼 (30% / 60% / 100%)
            int btnY = altarY + altarH - 46;
            int bw = (frameW - 60) / 3;
            String[] labels = {
                    "30% 수리 (" + GyulUiKit.fmtCardWon(cost30) + ")",
                    "60% 수리 (" + GyulUiKit.fmtCardWon(cost60) + ")",
                    "✨ 완전 수리 (" + GyulUiKit.fmtCardWon(cost100) + ")"
            };
            int[] tCols = {0xEEB45309, 0xEED97706, 0xEE15803D};
            int[] bCols = {0xEE78350F, 0xEE92400E, 0xEE14532D};
            for (int i = 0; i < 3; i++) {
                int bx = fx + 24 + i * (bw + 6);
                int tier = i + 1;
                boolean en = canRepair && curDur < maxDur;
                boolean hov = en && mouseX >= bx && mouseX <= bx + bw && mouseY >= btnY && mouseY <= btnY + 26;
                GyulUiKit.drawPillButton(g, this.font, bx, btnY, bw, 26, labels[i], tCols[i], bCols[i], 0xFFFDE047, hov, en);
                if (en) {
                    hits.add(new GyulUiKit.HitRect(bx, btnY, bw, 26, () -> startRepairAnim(tier)));
                }
            }
        } else {
            // 강화 탭 UI
            if (canEnhance) {
                g.centeredText(this.font, "§d분류: §f" + enhCat + " §8| §e현재 강화: §6§l+" + enhLevel + " §7→ §a§l+" + (enhLevel + 1), cx, altarY + 99, 0xFFFFFFFF);
                g.centeredText(this.font, "§a성공 확률: §f§l" + enhRate + "% §8| §e비용: §f" + GyulUiKit.fmtWon(enhCost), cx, altarY + 114, 0xFFFDE68A);
                GyulUiKit.drawProgressBar(g, fx + 74, altarY + 130, frameW - 148, 10, enhRate / 100f, 0xFFA855F7, 0xFF38BDF8, 0xCC1E1624);
            } else {
                g.centeredText(this.font, "§7강화 가능한 무기·도구·갑옷을 손에 들고 열어주세요. (최대 +10)", cx, altarY + 106, 0xFF94A3B8);
            }

            int btnY = altarY + altarH - 44;
            int bw = 210;
            int bx = cx - bw / 2;
            boolean hov = canEnhance && mouseX >= bx && mouseX <= bx + bw && mouseY >= btnY && mouseY <= btnY + 26;
            String lbl = canEnhance ? "⚡ +" + (enhLevel + 1) + " 강화 도전 (" + GyulUiKit.fmtCardWon(enhCost) + ")" : "강화 불가 장비";
            GyulUiKit.drawPillButton(g, this.font, bx, btnY, bw, 26, lbl, 0xEE7E22CE, 0xEE4C1D95, 0xFFE9D5FF, hov, canEnhance);
            if (canEnhance) {
                hits.add(new GyulUiKit.HitRect(bx, btnY, bw, 26, this::startEnhanceAnim));
            }
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x();
        double my = event.y();
        for (int i = hits.size() - 1; i >= 0; i--) {
            GyulUiKit.HitRect r = hits.get(i);
            if (r.contains(mx, my)) {
                r.action().run();
                return true;
            }
        }
        return false;
    }
}
