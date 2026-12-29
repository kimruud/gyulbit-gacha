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
 * 귤빛마을 실시간 시세판 60fps UI (일반 14종 + 커스텀 작물 12종 + 실시간 카운트다운 + 즉시 판매)
 */
public class MarketBoardScreen extends Screen {
    public record MarketEntry(
            String id,
            String kind,       // normal | crop
            String name,
            long basePrice,
            long curPrice,
            long star2Price,
            long star3Price,
            int mult,
            int prevMult,
            int haveCount,
            boolean isHot,
            boolean isCold
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_market.png");

    private final List<MarketEntry> entries = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "normal"; // normal | crop
    private long remainSecAtSync = 0;
    private long syncAtMs = Util.getMillis();
    private String lastUpdate = "-";
    private String topNormalInfo = "";
    private String topCropInfo = "";

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public MarketBoardScreen(List<MarketEntry> list, long remainSec, String lastUpd, String topNormal, String topCrop) {
        super(Component.literal("귤빛 실시간 시세판"));
        if (list != null) this.entries.addAll(list);
        this.remainSecAtSync = Math.max(0, remainSec);
        this.syncAtMs = Util.getMillis();
        this.lastUpdate = (lastUpd == null || lastUpd.isEmpty()) ? "-" : lastUpd;
        this.topNormalInfo = (topNormal == null) ? "" : topNormal;
        this.topCropInfo = (topCrop == null) ? "" : topCrop;
    }

    public void updateBoard(List<MarketEntry> list, long remainSec, String lastUpd, String topNormal, String topCrop,
                            String toast, boolean isErr, boolean celebrate) {
        if (list != null) {
            this.entries.clear();
            this.entries.addAll(list);
        }
        this.remainSecAtSync = Math.max(0, remainSec);
        this.syncAtMs = Util.getMillis();
        if (lastUpd != null && !lastUpd.isEmpty()) this.lastUpdate = lastUpd;
        if (topNormal != null) this.topNormalInfo = topNormal;
        if (topCrop != null) this.topCropInfo = topCrop;
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celebrate) {
            int[] pal = {0x34D399, 0xFBBF24, 0x6EE7B7, 0xFEF08A, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 44, pal);
            GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.35f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    private String formatRemain() {
        long elapsed = (Util.getMillis() - syncAtMs) / 1000L;
        long rem = Math.max(0L, remainSecAtSync - elapsed);
        long h = rem / 3600L;
        long m = (rem % 3600L) / 60L;
        long s = rem % 60L;
        if (h > 0) return h + "시간 " + m + "분 " + s + "초";
        if (m > 0) return m + "분 " + s + "초";
        return s + "초";
    }

    private List<MarketEntry> filtered() {
        List<MarketEntry> out = new ArrayList<>();
        for (MarketEntry e : entries) {
            if (activeTab.equals(e.kind())) out.add(e);
        }
        return out;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        displayedMoney += (GyulbitGachaMod.playerMoney - displayedMoney) * Math.min(1.0, dt * 10.0);

        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x8807120E);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x34D399, 0xFBBF24, 0x6EE7B7, 24);

        int panelW = Math.min(720, this.width - 28);
        int panelH = Math.min(410, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 상단 헤더 바
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD0B211A, 0xDD071510, 0xFF34D399, 0xFFFBBF24);
        g.text(this.font, "📊 귤빛마을 실시간 시세판", px + 14, py - 26, 0xFFFDE68A, true);
        String moneyStr = "보유 소지금: " + GyulUiKit.fmtWon(Math.round(displayedMoney));
        g.text(this.font, moneyStr, px + panelW - this.font.width(moneyStr) - 44, py - 26, 0xFF6EE7B7, true);

        int closeX = px + panelW - 30;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF7F1D1D, 0xFF450A0A, 0xFFEF4444, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        // 실시간 시세 요약 배너 + 카운트다운
        int banH = 44;
        GyulUiKit.drawGlassPanel(g, px, py, panelW, banH, 0xDD0E2820, 0xDD081813, 0xAAFBBF24, 0xFFFBBF24);
        String remStr = "⏱ 다음 시세 변동: " + formatRemain() + "  (최근 갱신 " + lastUpdate + ")";
        g.text(this.font, remStr, px + 14, py + 8, 0xFFFDE047, true);
        String hotLine = "🔥 일반 떡상: " + (topNormalInfo.isEmpty() ? "-" : topNormalInfo)
                + "   |   🍊 커스텀 대박: " + (topCropInfo.isEmpty() ? "-" : topCropInfo);
        g.text(this.font, GyulUiKit.trimFit(this.font, hotLine, panelW - 110), px + 14, py + 24, 0xFF86EFAC, false);

        int refX = px + panelW - 88;
        boolean refHov = mouseX >= refX && mouseX <= refX + 76 && mouseY >= py + 10 && mouseY <= py + 34;
        GyulUiKit.drawPillButton(g, this.font, refX, py + 10, 76, 24, "🔄 새로고침", 0xFF059669, 0xFF047857, 0xFF34D399, refHov, true);
        hits.add(new GyulUiKit.HitRect(refX, py + 10, 76, 24, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.25f);
            GyulbitGachaMod.sendServerCommand("gyul_mkt_open");
        }));

        // 탭 바
        int tabY = py + banH + 6;
        int tabH = 26;
        boolean selNorm = "normal".equals(activeTab);
        boolean selCrop = "crop".equals(activeTab);
        boolean hovNorm = mouseX >= px + 4 && mouseX <= px + 184 && mouseY >= tabY && mouseY <= tabY + tabH;
        boolean hovCrop = mouseX >= px + 192 && mouseX <= px + 392 && mouseY >= tabY && mouseY <= tabY + tabH;
        GyulUiKit.drawTabPill(g, this.font, px + 4, tabY, 180, tabH, "📦 일반 시세 (14종)", 0x34D399, selNorm, hovNorm);
        GyulUiKit.drawTabPill(g, this.font, px + 192, tabY, 200, tabH, "🍊 커스텀 작물 시세 (12종)", 0xFB923C, selCrop, hovCrop);
        hits.add(new GyulUiKit.HitRect(px + 4, tabY, 180, tabH, () -> {
            activeTab = "normal";
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
        }));
        hits.add(new GyulUiKit.HitRect(px + 192, tabY, 200, tabH, () -> {
            activeTab = "crop";
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
        }));

        g.text(this.font, "※ 3시간마다 자동 변동 · 일반 품목은 바로 판매 가능!", px + 404, tabY + 9, 0xFF94A3B8, false);

        // 시세 카드 그리드
        int bodyY = tabY + tabH + 6;
        int bodyH = panelH - (bodyY - py);
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC0A1C17, 0xCC06120E, 0x8834D399, 0);

        List<MarketEntry> list = filtered();
        if (list.isEmpty()) {
            g.centeredText(this.font, "시세 정보를 불러오는 중입니다...", px + panelW / 2, bodyY + bodyH / 2, 0xFF94A3B8);
        } else {
            int cols = selNorm ? 4 : 3;
            int rows = (list.size() + cols - 1) / cols;
            int pad = 10;
            int gap = 8;
            int cardW = (panelW - pad * 2 - gap * (cols - 1)) / cols;
            int cardH = Math.min(76, (bodyH - pad * 2 - gap * (rows - 1)) / Math.max(1, rows));

            for (int i = 0; i < list.size(); i++) {
                MarketEntry e = list.get(i);
                int col = i % cols;
                int row = i / cols;
                int cx = px + pad + col * (cardW + gap);
                int cy = bodyY + pad + row * (cardH + gap);

                boolean up = e.mult() > e.prevMult();
                boolean down = e.mult() < e.prevMult();
                int border = e.isHot() ? 0xFFFACC15 : (up ? 0xFF34D399 : (down ? 0xFFF87171 : 0x5564748B));
                int bgTop = e.isHot() ? 0xDD2B220B : (up ? 0xCC0D2920 : (down ? 0xCC261215 : 0xCC111C24));
                int bgBot = e.isHot() ? 0xDD1A1406 : (up ? 0xCC081A14 : (down ? 0xCC180B0D : 0xCC0B1319));

                GyulUiKit.fillRoundedR(g, cx, cy, cardW, cardH, 8, bgTop, bgBot);
                GyulUiKit.drawRoundedBorderR(g, cx, cy, cardW, cardH, 8, border);

                String prefix = e.isHot() ? "⚡ " : (e.isCold() ? "❄ " : "");
                g.text(this.font, GyulUiKit.trimFit(this.font, prefix + e.name(), cardW - 56), cx + 8, cy + 7,
                        e.isHot() ? 0xFFFDE047 : 0xFFF8FAFC, true);

                String trendStr = (up ? "▲" : (down ? "▼" : "•")) + e.mult() + "%";
                int trendCol = e.isHot() ? 0xFFFDE047 : (up ? 0xFF4ADE80 : (down ? 0xFFF87171 : 0xFFCBD5E1));
                g.text(this.font, trendStr, cx + cardW - this.font.width(trendStr) - 8, cy + 7, trendCol, true);

                // 시세 게이지 바 (80% ~ 135%)
                float ratio = Math.max(0.05f, Math.min(1.0f, (e.mult() - 70.0f) / 70.0f));
                int barL = e.isHot() ? 0xFFF59E0B : (up ? 0xFF10B981 : 0xFFEF4444);
                int barR = e.isHot() ? 0xFFFDE047 : (up ? 0xFF6EE7B7 : 0xFFFCA5A5);
                GyulUiKit.drawProgressBar(g, cx + 8, cy + 20, cardW - 16, 5, ratio, barL, barR, 0xFF0A1412);

                if (selNorm) {
                    g.text(this.font, String.format("%,d", e.curPrice()) + "원", cx + 8, cy + 30, 0xFFFDE68A, true);
                    String ownStr = "보유 " + e.haveCount() + "개";
                    g.text(this.font, ownStr, cx + cardW - this.font.width(ownStr) - 8, cy + 30,
                            e.haveCount() > 0 ? 0xFF6EE7B7 : 0xFF64748B, false);

                    // 1개 / 전체 판매 미니 버튼
                    int btnY = cy + cardH - 22;
                    int halfW = (cardW - 20) / 2;
                    boolean canSell = e.haveCount() > 0;
                    boolean h1 = mouseX >= cx + 8 && mouseX <= cx + 8 + halfW && mouseY >= btnY && mouseY <= btnY + 16;
                    boolean h2 = mouseX >= cx + 12 + halfW && mouseX <= cx + 12 + halfW * 2 && mouseY >= btnY && mouseY <= btnY + 16;
                    GyulUiKit.drawPillButton(g, this.font, cx + 8, btnY, halfW, 16, "1개 판매", 0xFF059669, 0xFF047857, 0xFF34D399, h1, canSell);
                    GyulUiKit.drawPillButton(g, this.font, cx + 12 + halfW, btnY, halfW, 16, "전체 판매", 0xFFD97706, 0xFFB45309, 0xFFFBBF24, h2, canSell);
                    if (canSell) {
                        final String eid = e.id();
                        hits.add(new GyulUiKit.HitRect(cx + 8, btnY, halfW, 16, () -> {
                            GyulbitGachaMod.sendServerCommand("gyul_mkt_sell " + eid + " 1");
                        }));
                        hits.add(new GyulUiKit.HitRect(cx + 12 + halfW, btnY, halfW, 16, () -> {
                            GyulbitGachaMod.sendServerCommand("gyul_mkt_sell " + eid + " all");
                        }));
                    }
                } else {
                    g.text(this.font, "★ " + String.format("%,d", e.curPrice()) + "원", cx + 8, cy + 31, 0xFFE2E8F0, false);
                    g.text(this.font, "★★ " + String.format("%,d", e.star2Price()) + "원", cx + cardW / 2 - 4, cy + 31, 0xFF93C5FD, false);
                    g.text(this.font, "★★★ " + String.format("%,d", e.star3Price()) + "원", cx + 8, cy + 47, 0xFFFDE047, true);
                    String badge = e.isHot() ? "대박 시세!" : (e.isCold() ? "저점 매수" : "기준 " + e.basePrice() + "원");
                    g.text(this.font, badge, cx + cardW - this.font.width(badge) - 8, cy + 47,
                            e.isHot() ? 0xFFFDE047 : 0xFF94A3B8, false);
                }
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
        if (GyulbitGachaMod.activeMarketScreen == this) {
            GyulbitGachaMod.activeMarketScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
