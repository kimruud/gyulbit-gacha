package kr.gyulbit.gacha;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * 귤빛마을 명예의 전당 서버 랭킹 60fps UI (부자 / 퀘스트 / 출석 / 생활스킬 + TOP 3 시상대 + 실제 유저 머리)
 */
public class RankingScreen extends Screen {
    public record RankEntry(
            int pos,
            String name,
            long value,
            String extra,
            boolean isSelf
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_ranking.png");

    private final List<RankEntry> entries = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();

    private String activeCat = "money"; // money | quest | attend | skill
    private int myRank = 0;
    private long myValue = 0;

    private final long openMs = Util.getMillis();

    public RankingScreen(String cat, int myRank, long myVal, List<RankEntry> list) {
        super(Component.literal("귤빛 명예의 전당"));
        if (cat != null && !cat.isEmpty()) this.activeCat = cat;
        this.myRank = myRank;
        this.myValue = myVal;
        if (list != null) this.entries.addAll(list);
    }

    public void updateRank(String cat, int myRank, long myVal, List<RankEntry> list) {
        if (cat != null && !cat.isEmpty()) this.activeCat = cat;
        this.myRank = myRank;
        this.myValue = myVal;
        if (list != null) {
            this.entries.clear();
            this.entries.addAll(list);
        }
    }

    private String unit() {
        return switch (activeCat) {
            case "money" -> "원";
            case "quest" -> "회";
            case "attend" -> "일";
            case "skill" -> "Lv";
            default -> "";
        };
    }

    private void drawPlayerAvatar(GuiGraphicsExtractor g, String name, int x, int y, int sz, int borderCol) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo matched = null;
        if (mc != null && mc.getConnection() != null && name != null) {
            for (PlayerInfo pi : mc.getConnection().getOnlinePlayers()) {
                if (pi.getProfile() != null && name.equalsIgnoreCase(pi.getProfile().name())) {
                    matched = pi;
                    break;
                }
            }
        }
        GyulUiKit.fillRoundedR(g, x - 2, y - 2, sz + 4, sz + 4, 6, 0xFF1A2238, 0xFF0E1322);
        GyulUiKit.drawRoundedBorderR(g, x - 2, y - 2, sz + 4, sz + 4, 6, borderCol);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, sz);
        } else {
            g.fill(x, y, x + sz, y + sz, 0xFF1E293B);
            String init = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "?";
            g.centeredText(this.font, init, x + sz / 2, y + (sz - 8) / 2, 0xFFFDE68A);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x82090D1A);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFBBF24, 0xFDE047, 0x60A5FA, 24);

        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(394, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 상단 헤더
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD131B30, 0xDD0B101E, 0xFFFBBF24, 0xFFFDE047);
        g.text(this.font, "🏆 귤빛마을 명예의 전당 — 서버 TOP 10 랭킹", px + 14, py - 26, 0xFFFDE047, true);

        int closeX = px + panelW - 30;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF7F1D1D, 0xFF450A0A, 0xFFEF4444, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        // 4개 카테고리 탭
        int tabY = py + 2;
        int tabH = 26;
        String[][] tabs = {
                {"money", "💰 부자 랭킹"},
                {"quest", "📜 퀘스트 랭킹"},
                {"attend", "📅 출석 랭킹"},
                {"skill", "⛏ 생활스킬 랭킹"}
        };
        int tabW = (panelW - 28) / 4;
        for (int i = 0; i < tabs.length; i++) {
            int tx = px + 4 + i * (tabW + 6);
            boolean sel = tabs[i][0].equals(activeCat);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tabW, tabH, tabs[i][1], 0xFBBF24, sel, hov);
            final String c = tabs[i][0];
            hits.add(new GyulUiKit.HitRect(tx, tabY, tabW, tabH, () -> {
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.25f);
                GyulbitGachaMod.sendServerCommand("gyul_rank_open " + c);
            }));
        }

        int bodyY = py + 36;
        int bodyH = panelH - 40;
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC0F1629, 0xCC090E1B, 0x88FBBF24, 0xFFFDE047);

        // TOP 3 시상대 (2위 - 1위 - 3위)
        int podY = bodyY + 12;
        int podH = 112;
        int podW = (panelW - 48) / 3;
        RankEntry r1 = entries.size() >= 1 ? entries.get(0) : null;
        RankEntry r2 = entries.size() >= 2 ? entries.get(1) : null;
        RankEntry r3 = entries.size() >= 3 ? entries.get(2) : null;

        drawPodium(g, px + 14, podY + 12, podW, podH - 12, r2, "🥈 2위", 0xFFE2E8F0, 0xCC1E293B);
        drawPodium(g, px + 24 + podW, podY, podW, podH, r1, "🥇 1위", 0xFFFDE047, 0xDD382A0D);
        drawPodium(g, px + 34 + podW * 2, podY + 16, podW, podH - 16, r3, "🥉 3위", 0xFFFB923C, 0xCC2E1A12);

        // 4위 ~ 10위 리스트 (2열 그리드)
        int listY = podY + podH + 10;
        int listH = bodyH - (listY - bodyY) - 42;
        int colW = (panelW - 38) / 2;
        int rowH = Math.max(24, listH / 4 - 4);

        for (int i = 3; i < Math.min(10, entries.size()); i++) {
            RankEntry e = entries.get(i);
            int idx = i - 3;
            int col = idx / 4;
            int row = idx % 4;
            int rx = px + 14 + col * (colW + 10);
            int ry = listY + row * (rowH + 4);

            GyulUiKit.fillRoundedR(g, rx, ry, colW, rowH, 7,
                    e.isSelf() ? 0xDD133A2E : 0xAA131D33, e.isSelf() ? 0xDD0B241C : 0xAA0C1322);
            GyulUiKit.drawRoundedBorderR(g, rx, ry, colW, rowH, 7, e.isSelf() ? 0xFF4ADE80 : 0x4460A5FA);

            g.text(this.font, e.pos() + "위", rx + 10, ry + (rowH - 8) / 2, 0xFFFDE68A, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, e.name(), colW - 140), rx + 42, ry + (rowH - 8) / 2,
                    e.isSelf() ? 0xFF86EFAC : 0xFFF8FAFC, e.isSelf());
            String vStr = String.format("%,d", e.value()) + unit();
            g.text(this.font, vStr, rx + colW - this.font.width(vStr) - 10, ry + (rowH - 8) / 2, 0xFF7DD3FC, true);
        }

        // 하단 내 순위 배너
        int myY = bodyY + bodyH - 34;
        GyulUiKit.fillRoundedR(g, px + 14, myY, panelW - 28, 26, 8, 0xDD123026, 0xDD0A1D17);
        GyulUiKit.drawRoundedBorderR(g, px + 14, myY, panelW - 28, 26, 8, 0xFF34D399);
        String myRankStr = myRank > 0 ? (myRank + "위") : "순위권 밖";
        String myTxt = "★ 내 현재 순위: " + myRankStr + "   |   내 기록: " + String.format("%,d", myValue) + unit();
        g.centeredText(this.font, myTxt, px + panelW / 2, myY + 9, 0xFF6EE7B7);

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawPodium(GuiGraphicsExtractor g, int x, int y, int w, int h, RankEntry e, String medal, int col, int bgTop) {
        GyulUiKit.fillRoundedR(g, x, y, w, h, 10, bgTop, 0xCC0C111E);
        GyulUiKit.drawRoundedBorderR(g, x, y, w, h, 10, col);
        int cx = x + w / 2;
        g.centeredText(this.font, medal, cx, y + 7, col);
        if (e == null) {
            g.centeredText(this.font, "기록 없음", cx, y + h / 2, 0xFF64748B);
            return;
        }
        int hsz = 28;
        drawPlayerAvatar(g, e.name(), cx - hsz / 2, y + 22, hsz, col);
        g.centeredText(this.font, GyulUiKit.trimFit(this.font, e.name(), w - 16), cx, y + 56, 0xFFF8FAFC);
        g.centeredText(this.font, String.format("%,d", e.value()) + unit(), cx, y + 72, col);
        if (!e.extra().isEmpty()) {
            g.centeredText(this.font, GyulUiKit.trimFit(this.font, e.extra(), w - 12), cx, y + 86, 0xFF94A3B8);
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
        if (GyulbitGachaMod.activeRankingScreen == this) {
            GyulbitGachaMod.activeRankingScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
