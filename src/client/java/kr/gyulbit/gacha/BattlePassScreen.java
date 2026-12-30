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
 * 귤빛마을 AAA 시즌 배틀패스 60fps UI (배틀패스.sk 100% 연동)
 * - 10티어 보상 트랙(페이지 1~5 / 6~10) + 주간 미션 6종 실시간 진행도 + 원클릭 보상 수령 & 축하 폭죽
 */
public class BattlePassScreen extends Screen {
    public record TierEntry(int tier, long money, String itemDesc, boolean unlocked, boolean claimed) {}
    public record MissionEntry(String key, String title, int cur, int goal, boolean done) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_battlepass.png");

    private final List<TierEntry> tiers = new ArrayList<>();
    private final List<MissionEntry> missions = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private int season = 1;
    private int curTier = 0;
    private int curXp = 0;
    private int maxXp = 1000;
    private String activeTab = "tiers"; // tiers | missions
    private int tierPage = 0; // 0 = 1~5, 1 = 6~10

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public BattlePassScreen(int season, int curTier, int curXp, int maxXp,
                            List<TierEntry> tiers, List<MissionEntry> missions) {
        super(Component.literal("귤빛 배틀패스"));
        syncState(season, curTier, curXp, maxXp, tiers, missions, "", false, false);
    }

    public void syncState(int season, int curTier, int curXp, int maxXp,
                          List<TierEntry> tList, List<MissionEntry> mList,
                          String toast, boolean isErr, boolean celeb) {
        this.season = Math.max(1, season);
        this.curTier = Math.max(0, curTier);
        this.curXp = Math.max(0, curXp);
        this.maxXp = Math.max(100, maxXp);
        if (tList != null) {
            this.tiers.clear();
            this.tiers.addAll(tList);
        }
        if (mList != null) {
            this.missions.clear();
            this.missions.addAll(mList);
        }
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celeb) {
            int[] pal = {0xFDE047, 0xA855F7, 0x38BDF8, 0xF97316, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 48, pal);
            GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.75f, 1.2f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        float elapsed = (now - openMs) / 1000.0f;
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x88070918);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE047, 0xA855F7, 0x38BDF8, 28);

        int panelW = Math.min(750, this.width - 24);
        int panelH = Math.min(410, this.height - 34);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 상단 시즌 배너 헤더
        GyulUiKit.drawGlassPanel(g, px, py, panelW, 56, 0xDD171330, 0xDD0A081A, 0xBBFDE047, 0xFFFDE047);
        g.text(this.font, "✦ 귤빛마을 배틀패스  SEASON " + season + " ✦", px + 16, py + 10, 0xFFFDE047, true);
        g.text(this.font, "현재 티어: Lv." + curTier + " / 10   ·   시즌 경험치: " + String.format("%,d", curXp) + " / " + String.format("%,d", maxXp) + " XP",
                px + 16, py + 24, 0xFFE2E8F0, false);

        float ratio = Math.min(1.0f, (float) curXp / (float) maxXp);
        GyulUiKit.drawProgressBar(g, px + 16, py + 39, panelW - 150, 9, ratio, 0xFFA855F7, 0xFFFDE047, 0xAA0F172A);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py + 10 && mouseY <= py + 34;
        GyulUiKit.drawPillButton(g, this.font, closeX, py + 10, 24, 24, "✕",
                0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py + 10, 24, 24, this::onClose));

        // 탭 바
        int tabY = py + 64;
        boolean t1 = "tiers".equals(activeTab);
        boolean t2 = "missions".equals(activeTab);
        boolean h1 = mouseX >= px && mouseX <= px + 164 && mouseY >= tabY && mouseY <= tabY + 28;
        boolean h2 = mouseX >= px + 172 && mouseX <= px + 344 && mouseY >= tabY && mouseY <= tabY + 28;
        GyulUiKit.drawTabPill(g, this.font, px, tabY, 164, 28, "🎁 시즌 보상 트랙 (1~10)", 0xF59E0B, t1, h1);
        GyulUiKit.drawTabPill(g, this.font, px + 172, tabY, 172, 28, "⚔ 주간 미션 & 경험치", 0xA855F7, t2, h2);
        hits.add(new GyulUiKit.HitRect(px, tabY, 164, 28, () -> {
            activeTab = "tiers";
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.2f);
        }));
        hits.add(new GyulUiKit.HitRect(px + 172, tabY, 172, 28, () -> {
            activeTab = "missions";
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.25f);
        }));

        // 우측: 수령 가능 보상 일괄 수령 버튼
        int claimable = 0;
        for (TierEntry te : tiers) {
            if (te.unlocked() && !te.claimed()) claimable++;
        }
        int allX = px + panelW - 156;
        boolean allHov = mouseX >= allX && mouseX <= allX + 156 && mouseY >= tabY && mouseY <= tabY + 28;
        GyulUiKit.drawPillButton(g, this.font, allX, tabY, 156, 28,
                claimable > 0 ? ("✨ 보상 일괄 수령 (" + claimable + ")") : "✔ 수령 가능 보상 없음",
                claimable > 0 ? 0xFFD97706 : 0xFF1E293B, claimable > 0 ? 0xFFB45309 : 0xFF0F172A,
                claimable > 0 ? 0xFFFDE047 : 0xFF64748B, allHov && claimable > 0, claimable > 0);
        if (claimable > 0) {
            hits.add(new GyulUiKit.HitRect(allX, tabY, 156, 28, () -> GyulbitGachaMod.sendServerCommand("gyul_pass_action claimall")));
        }

        int bodyY = tabY + 36;
        int bodyH = panelH - (bodyY - py);
        if ("tiers".equals(activeTab)) {
            drawTiersTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY, elapsed);
        } else {
            drawMissionsTab(g, px, bodyY, panelW, bodyH);
        }

        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        if (now < toastUntilMs && !toastMsg.isEmpty()) {
            GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawTiersTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY, float elapsed) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC110F24, 0xCC090814, 0x99FBBF24, 0xFFFBBF24);

        // 페이지 전환 버튼 (Tier 1~5 / Tier 6~10)
        int p1X = px + 14;
        int p2X = px + 126;
        int pyTop = bodyY + 10;
        boolean p1Hov = mouseX >= p1X && mouseX <= p1X + 104 && mouseY >= pyTop && mouseY <= pyTop + 22;
        boolean p2Hov = mouseX >= p2X && mouseX <= p2X + 104 && mouseY >= pyTop && mouseY <= pyTop + 22;
        GyulUiKit.drawPillButton(g, this.font, p1X, pyTop, 104, 22, "★ 티어 1 ~ 5",
                tierPage == 0 ? 0xFFD97706 : 0xFF1E293B, tierPage == 0 ? 0xFFB45309 : 0xFF0F172A,
                tierPage == 0 ? 0xFFFDE047 : 0xFF64748B, p1Hov, true);
        GyulUiKit.drawPillButton(g, this.font, p2X, pyTop, 104, 22, "👑 티어 6 ~ 10",
                tierPage == 1 ? 0xFF7C3AED : 0xFF1E293B, tierPage == 1 ? 0xFF5B21B6 : 0xFF0F172A,
                tierPage == 1 ? 0xFFE879F9 : 0xFF64748B, p2Hov, true);
        hits.add(new GyulUiKit.HitRect(p1X, pyTop, 104, 22, () -> tierPage = 0));
        hits.add(new GyulUiKit.HitRect(p2X, pyTop, 104, 22, () -> tierPage = 1));

        // 5개 세로 보상 카드 (배틀패스 레인)
        int startIdx = tierPage * 5;
        int cardGap = 8;
        int cardW = (panelW - 28 - cardGap * 4) / 5;
        int cardY = bodyY + 42;
        int cardH = bodyH - 54;

        // 중앙 연결 광선 바
        g.fill(px + 20, cardY + 28, px + panelW - 20, cardY + 32, 0x55A855F7);

        for (int i = 0; i < 5; i++) {
            int idx = startIdx + i;
            if (idx >= tiers.size()) break;
            TierEntry te = tiers.get(idx);
            int cx = px + 14 + i * (cardW + cardGap);
            boolean canClaim = te.unlocked() && !te.claimed();
            boolean hov = mouseX >= cx && mouseX <= cx + cardW && mouseY >= cardY && mouseY <= cardY + cardH;

            int topCol = canClaim ? 0xDD3B250A : (te.claimed() ? 0xCC0D241C : 0xCC14182C);
            int botCol = canClaim ? 0xDD1F1205 : (te.claimed() ? 0xCC081611 : 0xCC0B0E1A);
            int borderCol = canClaim ? 0xFFFDE047 : (te.claimed() ? 0xFF34D399 : (te.tier() == 10 ? 0xFFA855F7 : 0x55475569));

            GyulUiKit.fillRoundedR(g, cx, cardY, cardW, cardH, 10, topCol, botCol);
            GyulUiKit.drawRoundedBorderR(g, cx, cardY, cardW, cardH, 10, hov && canClaim ? 0xFFFFFFFF : borderCol);

            // 상단 티어 원형 뱃지
            int badgeCx = cx + cardW / 2;
            int badgeCy = cardY + 28;
            float pulse = canClaim ? (float) (Math.sin(elapsed * 5.0 + i) * 3.0) : 0f;
            GyulUiKit.fillEllipseHalo(g, badgeCx, badgeCy, 20 + (int) pulse, 20 + (int) pulse,
                    GyulUiKit.withAlpha(borderCol, canClaim ? 0x55 : 0x26));
            GyulUiKit.fillEllipseHalo(g, badgeCx, badgeCy, 15, 15,
                    canClaim ? 0xFFF59E0B : (te.claimed() ? 0xFF059669 : 0xFF1E293B));
            g.centeredText(this.font, "T" + te.tier(), badgeCx, badgeCy - 4, 0xFFFFFFFF);

            // 보상 금액 + 아이템 설명
            g.centeredText(this.font, te.tier() == 10 ? "👑 최종 보상" : ("티어 " + te.tier()), badgeCx, cardY + 56, borderCol);
            g.centeredText(this.font, "+" + GyulUiKit.fmtCardWon(te.money()), badgeCx, cardY + 76, 0xFF86EFAC);

            String itemDesc = te.itemDesc().isEmpty() ? "특별 보상" : te.itemDesc();
            GyulUiKit.fillRoundedR(g, cx + 6, cardY + 96, cardW - 12, 54, 7, 0x880B0F1A, 0x88060810);
            g.centeredText(this.font, "🎁 추가 아이템", badgeCx, cardY + 104, 0xFFFDE68A);
            g.centeredText(this.font, GyulUiKit.trimFit(this.font, itemDesc, cardW - 18), badgeCx, cardY + 122, 0xFFE2E8F0);

            // 하단 상태 / 수령 버튼
            int btnY = cardY + cardH - 32;
            String btnLbl = te.claimed() ? "✔ 수령 완료" : (te.unlocked() ? "✨ 보상 받기" : "🔒 잠김");
            int b1 = canClaim ? 0xFFF59E0B : (te.claimed() ? 0xFF065F46 : 0xFF1E293B);
            int b2 = canClaim ? 0xFFD97706 : (te.claimed() ? 0xFF064E3B : 0xFF0F172A);
            GyulUiKit.drawPillButton(g, this.font, cx + 8, btnY, cardW - 16, 24, btnLbl,
                    b1, b2, canClaim ? 0xFFFDE047 : 0xFF64748B, hov && canClaim, canClaim);

            if (canClaim) {
                final int tierNum = te.tier();
                hits.add(new GyulUiKit.HitRect(cx, cardY, cardW, cardH, () -> {
                    GyulbitGachaMod.sendServerCommand("gyul_pass_action claim " + tierNum);
                }));
            }
        }
    }

    private void drawMissionsTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC110F24, 0xCC090814, 0x99A855F7, 0xFFA855F7);
        g.text(this.font, "⚔ 주간 배틀패스 미션 (완료 시 +150 XP · 전체 완료 보너스 +200 XP!)", px + 16, bodyY + 14, 0xFFE879F9, true);

        int colW = (panelW - 44) / 2;
        int rowH = Math.max(66, (bodyH - 54) / 3);
        for (int i = 0; i < Math.min(6, missions.size()); i++) {
            MissionEntry m = missions.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = px + 16 + col * (colW + 12);
            int cy = bodyY + 38 + row * rowH;

            GyulUiKit.fillRoundedR(g, cx, cy, colW, rowH - 10, 9,
                    m.done() ? 0xCC0D281E : 0xCC18162E, m.done() ? 0xCC081A13 : 0xCC0E0D1D);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, colW, rowH - 10, 9, m.done() ? 0xFF34D399 : 0x77A855F7);

            g.text(this.font, (m.done() ? "✔ " : "▶ ") + m.title(), cx + 12, cy + 10, m.done() ? 0xFF86EFAC : 0xFFF8FAFC, true);
            String progStr = m.cur() + " / " + m.goal();
            g.text(this.font, progStr, cx + colW - 12 - this.font.width(progStr), cy + 10, m.done() ? 0xFF34D399 : 0xFFFDE047, true);

            float r = Math.min(1.0f, (float) m.cur() / (float) Math.max(1, m.goal()));
            GyulUiKit.drawProgressBar(g, cx + 12, cy + 30, colW - 24, 10, r,
                    m.done() ? 0xFF10B981 : 0xFFA855F7, m.done() ? 0xFF34D399 : 0xFF38BDF8, 0xAA0B0F1A);
        }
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
        if (GyulbitGachaMod.activeBattlePassScreen == this) {
            GyulbitGachaMod.activeBattlePassScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
