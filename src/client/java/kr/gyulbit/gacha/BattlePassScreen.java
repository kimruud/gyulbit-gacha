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
 * 귤빛마을 AAA 로열 배틀패스 60fps UI (배틀패스.sk 100% 연동)
 * - 핸드페인팅 황금/에메랄드/옵시디언 필리그리 카드 프레임 + 보물상자/제국왕관 60fps 부유 연출 + 황금 날개 크레스트 헤더
 */
public class BattlePassScreen extends Screen {
    public record TierEntry(int tier, long money, String itemDesc, boolean unlocked, boolean claimed) {}
    public record MissionEntry(String key, String title, int cur, int goal, boolean done) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_battlepass.png");
    private static final Identifier TEX_BANNER = GyulUiKit.tex("ui_crest_banner.png");
    private static final Identifier TEX_CARD_GOLD = GyulUiKit.tex("bp_card_gold.png");
    private static final Identifier TEX_CARD_CLAIMED = GyulUiKit.tex("bp_card_claimed.png");
    private static final Identifier TEX_CARD_LOCKED = GyulUiKit.tex("bp_card_locked.png");
    private static final Identifier TEX_CHEST = GyulUiKit.tex("bp_reward_chest.png");
    private static final Identifier TEX_CROWN = GyulUiKit.tex("bp_reward_crown.png");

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
            int[] pal = {0xFDE047, 0xF59E0B, 0xA855F7, 0x38BDF8, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 54, pal);
            GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.75f, 1.2f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    private void drawLuxuryDivider(GuiGraphicsExtractor g, int cx, int y, int halfW, int col) {
        g.fill(cx - halfW, y, cx - 8, y + 1, GyulUiKit.withAlpha(col, 0x55));
        g.fill(cx + 8, y, cx + halfW, y + 1, GyulUiKit.withAlpha(col, 0x55));
        g.fill(cx - 2, y - 1, cx + 2, y + 2, GyulUiKit.withAlpha(col, 0xDD));
    }

    private void drawShimmerProgress(GuiGraphicsExtractor g, int x, int y, int w, int h, float ratio, int c1, int c2, float elapsed) {
        GyulUiKit.drawProgressBar(g, x, y, w, h, ratio, c1, c2, 0xCC090B16);
        int fillW = Math.max(0, (int) (w * Math.max(0f, Math.min(1f, ratio))));
        if (fillW > 14) {
            float sweep = (elapsed * 0.55f) % 1.4f - 0.2f;
            int sx = x + (int) (fillW * sweep);
            int sw = Math.min(26, fillW / 3);
            int lx = Math.max(x + 2, sx);
            int rx = Math.min(x + fillW - 2, sx + sw);
            if (rx > lx) {
                g.fill(lx, y + 1, rx, y + h - 1, 0x55FFFFFF);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        float elapsed = (now - openMs) / 1000.0f;
        hits.clear();

        // 1. 시네마틱 천공 신전 배경 + 은은한 비네트 + 부유 황금 별빛
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x66060816, 0xAA050610);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE68A, 0xF59E0B, 0xC084FC, 34);

        int panelW = Math.min(760, this.width - 28);
        int panelH = Math.min(420, this.height - 24);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 2. 황금 날개 크레스트 로열 헤더 배너
        int banW = Math.min(this.width - 8, panelW + 74);
        int banH = 80;
        int banX = (this.width - banW) / 2;
        int banY = py - 8;
        GyulUiKit.drawFullTex(g, TEX_BANNER, banX, banY, banW, banH);

        g.centeredText(this.font, "✦  귤빛마을 로열 배틀패스  ·  SEASON " + season + "  ✦",
                this.width / 2, py + 15, 0xFFFDE68A);
        String sub = "현재 티어  Lv." + curTier + " / 10    ·    시즌 경험치  " + String.format("%,d", curXp) + " / " + String.format("%,d", maxXp) + " XP";
        g.centeredText(this.font, sub, this.width / 2, py + 29, 0xFFE2E8F0);

        float ratio = Math.min(1.0f, (float) curXp / (float) maxXp);
        int xpW = Math.min(420, panelW - 220);
        drawShimmerProgress(g, (this.width - xpW) / 2, py + 44, xpW, 8, ratio, 0xFFD97706, 0xFFFDE047, elapsed);

        // 우상단 닫기 버튼
        int closeX = px + panelW - 28;
        int closeY = py + 18;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= closeY && mouseY <= closeY + 24;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 24, 24, "✕",
                0xFF7F1D1D, 0xFF450A0A, 0xFFFCA5A5, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 24, 24, this::onClose));

        // 3. 상단 컨트롤 바 (탭 + 페이지 전환 + 일괄 수령)
        int tabY = py + 76;
        boolean t1 = "tiers".equals(activeTab);
        boolean t2 = "missions".equals(activeTab);
        boolean h1 = mouseX >= px && mouseX <= px + 148 && mouseY >= tabY && mouseY <= tabY + 26;
        boolean h2 = mouseX >= px + 156 && mouseX <= px + 308 && mouseY >= tabY && mouseY <= tabY + 26;
        GyulUiKit.drawTabPill(g, this.font, px, tabY, 148, 26, "✦ 시즌 보상 트랙", 0xF59E0B, t1, h1);
        GyulUiKit.drawTabPill(g, this.font, px + 156, tabY, 152, 26, "⚔ 주간 미션 · XP", 0xA855F7, t2, h2);
        hits.add(new GyulUiKit.HitRect(px, tabY, 148, 26, () -> {
            activeTab = "tiers";
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.2f);
        }));
        hits.add(new GyulUiKit.HitRect(px + 156, tabY, 152, 26, () -> {
            activeTab = "missions";
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.25f);
        }));

        if (t1) {
            int p1X = px + 324;
            int p2X = px + 422;
            boolean p1Hov = mouseX >= p1X && mouseX <= p1X + 92 && mouseY >= tabY && mouseY <= tabY + 26;
            boolean p2Hov = mouseX >= p2X && mouseX <= p2X + 96 && mouseY >= tabY && mouseY <= tabY + 26;
            GyulUiKit.drawPillButton(g, this.font, p1X, tabY, 92, 26, "티어 1 ~ 5",
                    tierPage == 0 ? 0xFFB45309 : 0xCC13172A, tierPage == 0 ? 0xFF78350F : 0xCC0A0D18,
                    tierPage == 0 ? 0xFFFDE68A : 0x6694A3B8, p1Hov, true);
            GyulUiKit.drawPillButton(g, this.font, p2X, tabY, 96, 26, "👑 티어 6 ~ 10",
                    tierPage == 1 ? 0xFF6D28D9 : 0xCC13172A, tierPage == 1 ? 0xFF4C1D95 : 0xCC0A0D18,
                    tierPage == 1 ? 0xFFE9D5FF : 0x6694A3B8, p2Hov, true);
            hits.add(new GyulUiKit.HitRect(p1X, tabY, 92, 26, () -> {
                tierPage = 0;
                GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.6f, 1.15f);
            }));
            hits.add(new GyulUiKit.HitRect(p2X, tabY, 96, 26, () -> {
                tierPage = 1;
                GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.6f, 1.25f);
            }));
        }

        int claimable = 0;
        for (TierEntry te : tiers) {
            if (te.unlocked() && !te.claimed()) claimable++;
        }
        int allX = px + panelW - 154;
        boolean allHov = mouseX >= allX && mouseX <= allX + 154 && mouseY >= tabY && mouseY <= tabY + 26;
        GyulUiKit.drawPillButton(g, this.font, allX, tabY, 154, 26,
                claimable > 0 ? ("✨ 일괄 수령 (" + claimable + ")") : "✔ 모두 수령 완료",
                claimable > 0 ? 0xFFD97706 : 0xBB111827, claimable > 0 ? 0xFF92400E : 0xBB090D16,
                claimable > 0 ? 0xFFFDE68A : 0x5564748B, allHov && claimable > 0, claimable > 0);
        if (claimable > 0) {
            hits.add(new GyulUiKit.HitRect(allX, tabY, 154, 26, () -> GyulbitGachaMod.sendServerCommand("gyul_pass_action claimall")));
        }

        // 4. 본문 영역
        int bodyY = tabY + 34;
        int bodyH = panelH - (bodyY - py);
        if (t1) {
            drawTiersTrack(g, px, bodyY, panelW, bodyH, mouseX, mouseY, elapsed);
        } else {
            drawMissionsTab(g, px, bodyY, panelW, bodyH, elapsed);
        }

        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        if (now < toastUntilMs && !toastMsg.isEmpty()) {
            GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawTiersTrack(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY, float elapsed) {
        int startIdx = tierPage * 5;
        int cardGap = 10;
        int cardW = (panelW - cardGap * 4) / 5;
        int cardH = Math.min(286, bodyH - 8);
        int baseY = bodyY + Math.max(4, (bodyH - cardH) / 2);

        // 뒤편 황금 성좌 연결 레일
        int railY = baseY + cardH / 2;
        g.fill(px + 24, railY - 1, px + panelW - 24, railY + 2, 0x44FDE68A);
        g.fill(px + 24, railY, px + panelW - 24, railY + 1, 0x88F59E0B);

        for (int i = 0; i < 5; i++) {
            int idx = startIdx + i;
            if (idx >= tiers.size()) break;
            TierEntry te = tiers.get(idx);
            int cx = px + i * (cardW + cardGap);
            boolean canClaim = te.unlocked() && !te.claimed();
            boolean isFinal = te.tier() == 10;
            boolean hov = mouseX >= cx && mouseX <= cx + cardW && mouseY >= baseY && mouseY <= baseY + cardH;

            // 호버 시 부드럽게 떠오르는 로열 카드
            int lift = hov ? -4 : 0;
            int cy = baseY + lift;
            int midX = cx + cardW / 2;

            // 수령 가능 / 최종 티어 / 호버 발광 아우라
            if (canClaim || isFinal || hov) {
                int auraCol = canClaim ? 0xFFFDE047 : (te.claimed() ? 0xFF34D399 : (isFinal ? 0xFFC084FC : 0xFF94A3B8));
                int pulse = (int) (Math.sin(elapsed * 4.0 + i) * 4.0);
                GyulUiKit.fillEllipseHalo(g, midX, cy + cardH / 2, cardW / 2 + 8 + pulse, cardH / 2 + 6 + pulse,
                        GyulUiKit.withAlpha(auraCol, canClaim ? 0x38 : 0x22));
            }

            // 핸드페인팅 로열 필리그리 카드 프레임 렌더링!
            Identifier frameTex = (canClaim || (isFinal && !te.claimed()))
                    ? TEX_CARD_GOLD
                    : (te.claimed() ? TEX_CARD_CLAIMED : TEX_CARD_LOCKED);
            GyulUiKit.drawFullTex(g, frameTex, cx - 4, cy - 6, cardW + 8, cardH + 12);

            // 상단 티어 타이틀 (크레스트 보석 바로 아래)
            int titleCol = (canClaim || isFinal) ? 0xFFFDE68A : (te.claimed() ? 0xFF6EE7B7 : 0xFF94A3B8);
            String tierLabel = isFinal ? "👑 FINAL 10" : ("TIER " + te.tier());
            g.centeredText(this.font, tierLabel, midX, cy + 44, titleCol);

            // 중앙 60fps 부유 보물상자 / 제국 왕관 일러스트!
            int iconCy = cy + 96;
            int bob = (int) Math.round(Math.sin(elapsed * 2.8 + i * 0.9) * 3.0);
            int iconSz = isFinal ? 68 : 62;
            int haloCol = isFinal ? 0xFFC084FC : (canClaim ? 0xFFFDE047 : (te.claimed() ? 0xFF34D399 : 0xFF64748B));
            GyulUiKit.fillEllipseHalo(g, midX, iconCy + 2, 34, 34, GyulUiKit.withAlpha(haloCol, canClaim || isFinal ? 0x44 : 0x22));
            GyulUiKit.drawFullTex(g, isFinal ? TEX_CROWN : TEX_CHEST,
                    midX - iconSz / 2, iconCy - iconSz / 2 + bob, iconSz, iconSz);

            // 골드 보상 금액
            g.centeredText(this.font, "+" + GyulUiKit.fmtCardWon(te.money()), midX, cy + 138, 0xFFFDE68A);

            // 오너먼트 황금 구분선
            drawLuxuryDivider(g, midX, cy + 154, cardW / 2 - 22, titleCol);

            // 추가 아이템 보상 (최대 2줄 깔끔하게 표시)
            String itemDesc = te.itemDesc().isEmpty() ? "시즌 특별 보상" : te.itemDesc();
            String[] parts = itemDesc.split(" \\+ ");
            if (parts.length >= 2) {
                g.centeredText(this.font, GyulUiKit.trimFit(this.font, parts[0].trim(), cardW - 28), midX, cy + 165, 0xFFF8FAFC);
                g.centeredText(this.font, GyulUiKit.trimFit(this.font, "+ " + parts[1].trim(), cardW - 28), midX, cy + 179, 0xFFCBD5E1);
            } else {
                g.centeredText(this.font, GyulUiKit.trimFit(this.font, itemDesc, cardW - 28), midX, cy + 172, 0xFFF8FAFC);
            }

            // 하단 로열 액션 버튼 (하단 필리그리 장식 위쪽에 딱 맞게)
            int btnW = cardW - 34;
            int btnY = cy + cardH - 54;
            String btnLbl = te.claimed() ? "✔ 수령 완료" : (te.unlocked() ? "✦ 보상 받기" : "🔒 잠김");
            int b1 = canClaim ? 0xFFD97706 : (te.claimed() ? 0xFF047857 : 0xBB1E293B);
            int b2 = canClaim ? 0xFF92400E : (te.claimed() ? 0xFF064E3B : 0xBB0F172A);
            int bb = canClaim ? 0xFFFDE68A : (te.claimed() ? 0xFF6EE7B7 : 0x6664748B);
            GyulUiKit.drawPillButton(g, this.font, midX - btnW / 2, btnY, btnW, 22, btnLbl,
                    b1, b2, bb, hov && canClaim, canClaim);

            if (canClaim) {
                final int tierNum = te.tier();
                hits.add(new GyulUiKit.HitRect(cx, cy, cardW, cardH, () -> {
                    GyulbitGachaMod.sendServerCommand("gyul_pass_action claim " + tierNum);
                }));
            }
        }
    }

    private void drawMissionsTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, float elapsed) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD8120F24, 0xD8090714, 0xBBFDE68A, 0xFFFDE047);
        g.centeredText(this.font, "✦  주간 로열 미션  (완료 시 +150 XP  ·  전체 완료 보너스 +200 XP)  ✦",
                px + panelW / 2, bodyY + 13, 0xFFFDE68A);
        drawLuxuryDivider(g, px + panelW / 2, bodyY + 28, panelW / 2 - 40, 0xFFFDE68A);

        int colW = (panelW - 44) / 2;
        int rowH = Math.max(66, (bodyH - 52) / 3);
        for (int i = 0; i < Math.min(6, missions.size()); i++) {
            MissionEntry m = missions.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = px + 16 + col * (colW + 12);
            int cy = bodyY + 38 + row * rowH;
            int ch = rowH - 10;

            int bg1 = m.done() ? 0xDD0B241B : 0xDD1A1530;
            int bg2 = m.done() ? 0xDD061610 : 0xDD0E0B1C;
            int bdr = m.done() ? 0xFF34D399 : 0xAAFDE68A;
            GyulUiKit.fillRoundedR(g, cx, cy, colW, ch, 8, bg1, bg2);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, colW, ch, 8, bdr);
            // 내부 미세 골드 트리밍
            GyulUiKit.drawRoundedBorderR(g, cx + 2, cy + 2, colW - 4, ch - 4, 6, GyulUiKit.withAlpha(bdr, 0x3A));

            g.text(this.font, (m.done() ? "✦ " : "◈ ") + m.title(), cx + 14, cy + 11, m.done() ? 0xFF6EE7B7 : 0xFFF8FAFC, true);
            String progStr = m.done() ? "완료!" : (m.cur() + " / " + m.goal());
            g.text(this.font, progStr, cx + colW - 14 - this.font.width(progStr), cy + 11, m.done() ? 0xFF34D399 : 0xFFFDE68A, true);

            float r = Math.min(1.0f, (float) m.cur() / (float) Math.max(1, m.goal()));
            drawShimmerProgress(g, cx + 14, cy + 31, colW - 28, 10, r,
                    m.done() ? 0xFF059669 : 0xFF9333EA, m.done() ? 0xFF34D399 : 0xFFFDE047, elapsed);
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
