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
 * 귤빛마을 통합 레벨 & 내 정보 60fps UI (통합레벨.sk 100% 연동)
 */
public class LevelScreen extends Screen {
    public record LevelRankEntry(int pos, String name, int level, long xp, boolean isSelf) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_level.png");

    private final List<LevelRankEntry> topList = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();

    private String activeTab = "profile"; // profile | rank
    private int level = 1;
    private int maxLevel = 100;
    private long xp = 0;
    private long reqXp = 100;
    private long nextReward = 1000;
    private long money = 0;
    private long bankBal = 0;
    private long cash = 0;
    private String guildName = "없음";
    private int passTier = 0;
    private int myRank = 0;

    private final long openMs = Util.getMillis();

    public LevelScreen(int level, int maxLevel, long xp, long reqXp, long nextReward,
                       long money, long bankBal, long cash, String guildName, int passTier,
                       int myRank, List<LevelRankEntry> topList) {
        super(Component.literal("귤빛 통합 레벨"));
        updateData(level, maxLevel, xp, reqXp, nextReward, money, bankBal, cash, guildName, passTier, myRank, topList);
    }

    public void updateData(int level, int maxLevel, long xp, long reqXp, long nextReward,
                           long money, long bankBal, long cash, String guildName, int passTier,
                           int myRank, List<LevelRankEntry> list) {
        this.level = Math.max(1, level);
        this.maxLevel = Math.max(1, maxLevel);
        this.xp = Math.max(0, xp);
        this.reqXp = Math.max(1, reqXp);
        this.nextReward = Math.max(0, nextReward);
        this.money = money;
        this.bankBal = bankBal;
        this.cash = cash;
        this.guildName = (guildName != null && !guildName.isEmpty()) ? guildName : "미가입";
        this.passTier = passTier;
        this.myRank = myRank;
        if (list != null) {
            this.topList.clear();
            this.topList.addAll(list);
        }
    }

    private void drawHead(GuiGraphicsExtractor g, String name, int x, int y, int sz, int borderCol) {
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
        GyulUiKit.fillRoundedR(g, x - 2, y - 2, sz + 4, sz + 4, 6, 0xFF1E293B, 0xFF0F172A);
        GyulUiKit.drawRoundedBorderR(g, x - 2, y - 2, sz + 4, sz + 4, 6, borderCol);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, sz);
        } else {
            String initial = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "?";
            g.centeredText(this.font, initial, x + sz / 2, y + sz / 2 - 4, 0xFFFDE68A);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float elapsed = (now - openMs) / 1000.0f;
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x8C060914);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFBBF24, 0x38BDF8, 0xFDE047, 22);

        int panelW = Math.min(720, this.width - 28);
        int panelH = Math.min(400, this.height - 40);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 상단 헤더
        GyulUiKit.drawGlassPanel(g, px, py, panelW, 44, 0xDD14182B, 0xDD0B0E1A, 0xAAFB923C, 0xFFFBBF24);
        g.text(this.font, "★ 귤빛마을 통합 레벨 & 내 정보", px + 16, py + 11, 0xFFFDE047, true);
        g.text(this.font, "모든 생활·전투·접속 활동이 하나의 성장으로!", px + 16, py + 26, 0xFFCBD5E1, false);

        // 닫기 버튼
        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py + 10 && mouseY <= py + 34;
        GyulUiKit.drawPillButton(g, this.font, closeX, py + 10, 24, 24, "✕",
                0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py + 10, 24, 24, this::onClose));

        // 탭 바
        int tabY = py + 52;
        boolean t1 = "profile".equals(activeTab);
        boolean t2 = "rank".equals(activeTab);
        boolean h1 = mouseX >= px && mouseX <= px + 168 && mouseY >= tabY && mouseY <= tabY + 28;
        boolean h2 = mouseX >= px + 176 && mouseX <= px + 360 && mouseY >= tabY && mouseY <= tabY + 28;
        GyulUiKit.drawTabPill(g, this.font, px, tabY, 168, 28, "🌟 내 통합 레벨 현황", 0xF59E0B, t1, h1);
        GyulUiKit.drawTabPill(g, this.font, px + 176, tabY, 184, 28, "🏆 통합 레벨 TOP 10", 0x38BDF8, t2, h2);
        hits.add(new GyulUiKit.HitRect(px, tabY, 168, 28, () -> {
            activeTab = "profile";
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.2f);
        }));
        hits.add(new GyulUiKit.HitRect(px + 176, tabY, 184, 28, () -> {
            activeTab = "rank";
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.25f);
        }));

        // 바로가기: 서버 전체 랭킹
        int rkBtnX = px + panelW - 148;
        boolean rkHov = mouseX >= rkBtnX && mouseX <= rkBtnX + 148 && mouseY >= tabY && mouseY <= tabY + 28;
        GyulUiKit.drawPillButton(g, this.font, rkBtnX, tabY, 148, 28, "📊 전체 명예의 전당",
                0xFF1E3A5F, 0xFF0F233D, 0xFF38BDF8, rkHov, true);
        hits.add(new GyulUiKit.HitRect(rkBtnX, tabY, 148, 28, () -> {
            GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
            GyulbitGachaMod.sendServerCommand("gyul_rank_open money");
        }));

        int bodyY = tabY + 36;
        int bodyH = panelH - (bodyY - py);
        if ("profile".equals(activeTab)) {
            drawProfileTab(g, px, bodyY, panelW, bodyH, elapsed);
        } else {
            drawRankTab(g, px, bodyY, panelW, bodyH);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawProfileTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, float elapsed) {
        int leftW = (int) (panelW * 0.54f);
        int rightW = panelW - leftW - 10;
        int rx = px + leftW + 10;

        // 왼쪽: 내 프로필 + 통합 레벨 핵심 카드
        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xD2111629, 0xD2090D18, 0x99FBBF24, 0xFFFDE047);

        Minecraft mc = Minecraft.getInstance();
        String selfName = (mc != null && mc.player != null) ? mc.player.getName().getString() : "플레이어";

        drawHead(g, selfName, px + 18, bodyY + 18, 48, 0xFFFDE047);
        g.text(this.font, selfName + " 님의 성장 기록", px + 78, bodyY + 20, 0xFFFFFFFF, true);
        String rankTxt = (myRank > 0) ? ("서버 통합 레벨 #" + myRank + "위") : "순위 집계 중";
        g.text(this.font, "★ Lv." + level + " / Lv." + maxLevel + "   ·   " + rankTxt, px + 78, bodyY + 37, 0xFFFDE68A, true);
        g.text(this.font, "소속 길드: " + guildName + "  |  배틀패스 Lv." + passTier + "/10", px + 78, bodyY + 53, 0xFF93C5FD, false);

        // 대형 XP 진행 바
        float ratio = Math.min(1.0f, (float) xp / (float) reqXp);
        int pct = Math.min(100, (int) Math.floor(ratio * 100.0f));
        long remain = Math.max(0, reqXp - xp);

        int barX = px + 18;
        int barY = bodyY + 84;
        int barW = leftW - 36;
        g.text(this.font, "경험치 진행도  " + String.format("%,d", xp) + " / " + String.format("%,d", reqXp) + " XP (" + pct + "%)",
                barX, barY, 0xFFE2E8F0, true);
        GyulUiKit.drawProgressBar(g, barX, barY + 14, barW, 14, ratio, 0xFFF59E0B, 0xFFFDE047, 0xAA0F172A);

        // 다음 레벨 보상 배너
        int rewY = barY + 38;
        GyulUiKit.fillRoundedR(g, barX, rewY, barW, 44, 8, 0xCC2A1E0A, 0xCC181105);
        GyulUiKit.drawRoundedBorderR(g, barX, rewY, barW, 44, 8, 0xAAF59E0B);
        g.text(this.font, "🎁 다음 레벨업(Lv." + (level + 1) + ")까지 " + String.format("%,d", remain) + " XP 남음",
                barX + 12, rewY + 9, 0xFFFDE68A, true);
        g.text(this.font, "보상: " + GyulUiKit.fmtWon(nextReward) + " 즉시 지급 + 체력/포만감 완전 회복!",
                barX + 12, rewY + 25, 0xFF86EFAC, false);

        // 내 자산 요약 3칸 카드
        int statY = rewY + 56;
        int sw = (barW - 12) / 3;
        int sh = bodyH - (statY - bodyY) - 16;
        String[][] stats = {
                {"💰 보유 소지금", GyulUiKit.fmtCardWon(money), "0xFF4ADE80"},
                {"🏦 은행 잔액", GyulUiKit.fmtCardWon(bankBal), "0xFFFDE047"},
                {"💎 보유 캐시", String.format("%,d 캐시", cash), "0xFF38BDF8"}
        };
        int[] cols = {0xFF4ADE80, 0xFFFDE047, 0xFF38BDF8};
        for (int i = 0; i < 3; i++) {
            int sx = barX + i * (sw + 6);
            GyulUiKit.fillRoundedR(g, sx, statY, sw, Math.max(54, sh), 8, 0xBB0F172A, 0xBB090E1A);
            GyulUiKit.drawRoundedBorderR(g, sx, statY, sw, Math.max(54, sh), 8, GyulUiKit.withAlpha(cols[i], 0x88));
            g.centeredText(this.font, stats[i][0], sx + sw / 2, statY + 11, 0xFFCBD5E1);
            g.centeredText(this.font, GyulUiKit.trimFit(this.font, stats[i][1], sw - 8), sx + sw / 2, statY + 30, cols[i]);
        }

        // 오른쪽: 경험치 획득처 가이드
        GyulUiKit.drawGlassPanel(g, rx, bodyY, rightW, bodyH, 0xD20F172A, 0xD2080D18, 0x8838BDF8, 0xFF38BDF8);
        g.text(this.font, "⚡ 통합 경험치 획득 방법", rx + 14, bodyY + 14, 0xFF67E8F9, true);

        String[][] guides = {
                {"⛏ 광물 채광", "+1 ~ +12 XP", "광물 희귀도에 따라 추가 지급"},
                {"🪓 원목 벌목", "+3 XP", "나무 원목 채굴 시 획득"},
                {"🌾 작물 수확", "+4 XP", "다 자란 농작물 수확 시 획득"},
                {"🎣 낚시 성공", "+10 XP", "물고기·보물 낚시 성공 시"},
                {"⚔ 몬스터 사냥", "+8 XP", "보스 몬스터 처치 시 +100 XP!"},
                {"🕒 서버 접속 유지", "+15 XP", "접속 10분마다 자동 지급"}
        };
        int gy = bodyY + 36;
        int rowH = Math.max(38, (bodyH - 48) / 6);
        for (String[] gd : guides) {
            GyulUiKit.fillRoundedR(g, rx + 12, gy, rightW - 24, rowH - 5, 7, 0xAA162036, 0xAA0C1322);
            g.text(this.font, gd[0], rx + 20, gy + 6, 0xFFF8FAFC, true);
            int valW = this.font.width(gd[1]);
            g.text(this.font, gd[1], rx + rightW - 22 - valW, gy + 6, 0xFFFDE047, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, gd[2], rightW - 40), rx + 20, gy + 20, 0xFF94A3B8, false);
            gy += rowH;
        }
    }

    private void drawRankTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD2101628, 0xD2080C17, 0x88FBBF24, 0xFFFBBF24);
        g.text(this.font, "🏆 귤빛마을 통합 레벨 명예의 TOP 10", px + 16, bodyY + 13, 0xFFFDE047, true);

        if (topList.isEmpty()) {
            g.centeredText(this.font, "집계된 통합 레벨 기록이 없습니다.", px + panelW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
            return;
        }

        int colW = (panelW - 42) / 2;
        int rowH = Math.max(42, (bodyH - 52) / 5);
        for (int i = 0; i < Math.min(10, topList.size()); i++) {
            LevelRankEntry e = topList.get(i);
            int col = i / 5;
            int row = i % 5;
            int cx = px + 16 + col * (colW + 10);
            int cy = bodyY + 34 + row * rowH;

            int bCol = e.pos() == 1 ? 0xFFFDE047 : (e.pos() == 2 ? 0xFFE2E8F0 : (e.pos() == 3 ? 0xFFFB923C : (e.isSelf() ? 0xFF38BDF8 : 0x55334155)));
            GyulUiKit.fillRoundedR(g, cx, cy, colW, rowH - 6, 8,
                    e.isSelf() ? 0xCC1E3A5F : 0xBB141B2D, e.isSelf() ? 0xCC0F223B : 0xBB0B101E);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, colW, rowH - 6, 8, bCol);

            String medal = e.pos() == 1 ? "🥇" : (e.pos() == 2 ? "🥈" : (e.pos() == 3 ? "🥉" : "#" + e.pos()));
            g.text(this.font, medal, cx + 10, cy + (rowH - 6) / 2 - 4, bCol, true);
            drawHead(g, e.name(), cx + 38, cy + (rowH - 6 - 22) / 2, 22, bCol);
            g.text(this.font, e.name() + (e.isSelf() ? " (나)" : ""), cx + 68, cy + 7, 0xFFF8FAFC, true);
            g.text(this.font, "XP " + String.format("%,d", e.xp()), cx + 68, cy + 20, 0xFF94A3B8, false);

            String lvStr = "Lv." + e.level();
            int lw = this.font.width(lvStr);
            g.text(this.font, lvStr, cx + colW - lw - 12, cy + (rowH - 6) / 2 - 4, 0xFFFDE047, true);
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
        if (GyulbitGachaMod.activeLevelScreen == this) {
            GyulbitGachaMod.activeLevelScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
