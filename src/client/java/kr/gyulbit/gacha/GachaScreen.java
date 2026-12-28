package kr.gyulbit.gacha;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GachaScreen extends Screen {
    private static final Identifier TEX_BG = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/bg_gacha.png");
    private static final Identifier TEX_BANNER_GOLD = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/banner_gold.png");
    private static final Identifier TEX_BANNER_CASH = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/banner_cash.png");
    private static final Identifier TEX_CUTIN_BG = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/legend_cutin_bg.png");
    private static final Identifier TEX_CARD_BACK = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_back.png");
    private static final Identifier TEX_CARD_LEGEND = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_frame_legend.png");
    private static final Identifier TEX_CARD_EPIC = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_frame_epic.png");
    private static final Identifier TEX_CARD_RARE = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_frame_rare.png");
    private static final Identifier TEX_CARD_COMMON = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_frame_common.png");

    private enum State { LOBBY, DEAL, LEGEND_CUTIN, SUMMARY }

    private State state = State.LOBBY;
    private String banner; // "gold" or "cash"
    private boolean showRates = false;
    private boolean showExchange = false;

    private final List<GyulbitGachaMod.PullItem> results = new ArrayList<>();
    private final List<Boolean> revealed = new ArrayList<>();
    private final List<Long> flipStartMs = new ArrayList<>();

    private final List<Integer> legendQueue = new ArrayList<>();
    private int currentLegendIdx = -1;
    private long cutinStartMs = 0L;

    private final long openMs;
    private long stateStartMs;
    private String toastMsg = "";
    private long toastUntilMs = 0L;

    private static class HitRect {
        final int x, y, w, h;
        final Runnable action;
        HitRect(int x, int y, int w, int h, Runnable action) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.action = action;
        }
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<HitRect> hits = new ArrayList<>();
    private static final NumberFormat NF = NumberFormat.getNumberInstance(Locale.US);

    public GachaScreen(String initialBanner) {
        super(Component.literal("귤빛마을 소환"));
        this.banner = "cash".equalsIgnoreCase(initialBanner) ? "cash" : "gold";
        this.openMs = Util.getMillis();
        this.stateStartMs = this.openMs;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (GyulbitGachaMod.activeScreen == this) {
            GyulbitGachaMod.activeScreen = null;
        }
        super.onClose();
    }

    @Override
    public void removed() {
        if (GyulbitGachaMod.activeScreen == this) {
            GyulbitGachaMod.activeScreen = null;
        }
        super.removed();
    }

    public void showToast(String msg) {
        this.toastMsg = msg;
        this.toastUntilMs = Util.getMillis() + 2800L;
    }

    public void startRevealSequence(String resBanner, List<GyulbitGachaMod.PullItem> items) {
        this.banner = "cash".equalsIgnoreCase(resBanner) ? "cash" : "gold";
        this.showExchange = false;
        this.showRates = false;
        this.results.clear();
        this.revealed.clear();
        this.flipStartMs.clear();
        this.legendQueue.clear();
        this.results.addAll(items);
        for (int i = 0; i < items.size(); i++) {
            this.revealed.add(false);
            this.flipStartMs.add(0L);
        }
        this.state = State.DEAL;
        this.stateStartMs = Util.getMillis();
        GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_PLACE, 0.7f, 1.2f);
    }

    private void drawFullTex(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0f, 0.0f, w, h, 256, 256, 256, 256);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        // 가독성을 위한 은은한 다크 비네팅 오버레이
        g.fillGradient(0, 0, this.width, this.height, 0x55080514, 0x88080514);

        // 흩날리는 벚꽃 잎사귀 & 별빛 파티클
        long t = Util.getMillis() - openMs;
        for (int i = 0; i < 32; i++) {
            int seed = i * 97 + 19;
            float speed = 0.016f + (i % 5) * 0.005f;
            int px = (int) ((seed * 41 + t * speed * 1.15f + Math.sin(t * 0.002 + i) * 14) % (this.width + 40)) - 20;
            int py = (int) ((seed * 29 + t * speed * 0.85f) % (this.height + 30)) - 15;
            boolean isPetal = (i % 2 == 0);
            int alpha = 110 + (int) (Math.sin(t * 0.004 + i) * 70);
            if (isPetal) {
                int col = (alpha << 24) | 0xFFB7D5;
                g.fill(px, py, px + 4, py + 2, col);
                g.fill(px + 1, py + 2, px + 3, py + 3, col);
            } else {
                int col = (alpha << 24) | 0xFDE68A;
                g.fill(px, py, px + 2, py + 2, col);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        extractBackground(g, mouseX, mouseY, delta);

        switch (state) {
            case LOBBY -> renderLobby(g, mouseX, mouseY);
            case DEAL -> renderDeal(g, mouseX, mouseY);
            case LEGEND_CUTIN -> renderLegendCutin(g, mouseX, mouseY);
            case SUMMARY -> renderSummary(g, mouseX, mouseY);
        }

        // 토스트 알림 배너
        long now = Util.getMillis();
        if (!toastMsg.isEmpty() && now < toastUntilMs) {
            int tw = Math.max(210, this.font.width(toastMsg) + 36);
            int tx = (this.width - tw) / 2;
            int ty = this.height - 46;
            g.fill(tx - 2, ty - 2, tx + tw + 2, ty + 24, 0xCC000000);
            g.fillGradient(tx, ty, tx + tw, ty + 22, 0xF02B1B4D, 0xF0150E2A);
            drawBorder(g, tx, ty, tw, 22, 0xFFF59E0B);
            g.centeredText(this.font, "§e✦ §f" + toastMsg, this.width / 2, ty + 7, 0xFFFFFFFF);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    // ==================== 1. 로비 (배너 아트 + 소환 버튼) ====================
    private void renderLobby(GuiGraphicsExtractor g, int mx, int my) {
        // 상단 반투명 유리 헤더 바
        g.fillGradient(0, 0, this.width, 36, 0xCC120A24, 0x99120A24);
        g.fill(0, 35, this.width, 36, 0xAAEAB308);
        g.text(this.font, "§6§l✦ 귤빛마을 프리미엄 소환", 14, 14, 0xFFFFFFFF, true);

        // 우측 상단 재화 칩 + 닫기
        int rx = this.width - 12;
        int closeW = 24;
        rx -= closeW;
        drawGlossyButton(g, rx, 7, closeW, 22, "§c✕", 0xFF6B1422, 0xFF3E0B14, 0xFFF87171, mx, my, this::onClose);

        String tokStr = "§d★ 증표 " + NF.format(GyulbitGachaMod.playerTokens) + "개";
        int tokW = this.font.width(tokStr) + 18;
        rx -= (tokW + 6);
        drawPill(g, rx, 7, tokW, 22, 0xDD2E154A, 0xFFC084FC, tokStr);

        String cashStr = "§b◈ 캐시 " + NF.format(GyulbitGachaMod.playerCash);
        int cashW = this.font.width(cashStr) + 18;
        rx -= (cashW + 6);
        drawPill(g, rx, 7, cashW, 22, 0xDD102B4A, 0xFF38BDF8, cashStr);

        String moneyStr = "§e● " + NF.format(GyulbitGachaMod.playerMoney) + "원";
        int moneyW = this.font.width(moneyStr) + 18;
        rx -= (moneyW + 6);
        drawPill(g, rx, 7, moneyW, 22, 0xDD3D2808, 0xFFFBBF24, moneyStr);

        // 중앙 메인 스테이지 크기 계산
        int panelW = Math.min(460, this.width - 36);
        int panelH = Math.min(254, this.height - 102);
        int px = (this.width - panelW) / 2;
        int py = 46;

        // 외곽 황금빛 글로우 그림자 + 패널 프레임
        boolean isCash = "cash".equals(banner);
        int frameAccent = isCash ? 0xFFE879F9 : 0xFFFBBF24;
        g.fill(px - 3, py - 3, px + panelW + 3, py + panelH + 3, 0x66000000);
        drawBorder(g, px - 1, py - 1, panelW + 2, panelH + 2, frameAccent);
        g.fill(px, py, px + panelW, py + panelH, 0xE6140D26);

        // 상단 배너 탭 2개 (소지금 / 캐시)
        int tabW = (panelW - 18) / 2;
        int tabY = py + 7;
        drawGlossyButton(g, px + 6, tabY, tabW, 22,
                !isCash ? "§6§l✦ 소지금 소환 §e(펫·강화·버프)" : "§7소지금 소환 (펫·강화·버프)",
                !isCash ? 0xFF854D0E : 0xFF23183A,
                !isCash ? 0xFF422006 : 0xFF160E26,
                !isCash ? 0xFFFDE047 : 0xFF6B5B95,
                mx, my, () -> {
                    banner = "gold"; showRates = false; showExchange = false;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.15f);
                });

        drawGlossyButton(g, px + 12 + tabW, tabY, tabW, 22,
                isCash ? "§d§l✦ 캐시 한정 소환 §f(상점 미판매)" : "§7캐시 한정 소환 (상점 미판매)",
                isCash ? 0xFF701A75 : 0xFF23183A,
                isCash ? 0xFF3B0764 : 0xFF160E26,
                isCash ? 0xFFF0ABFC : 0xFF6B5B95,
                mx, my, () -> {
                    banner = "cash"; showRates = false; showExchange = false;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.25f);
                });

        int bodyX = px + 8;
        int bodyY = tabY + 27;
        int bodyW = panelW - 16;
        int bodyH = panelH - 42;

        if (showRates) {
            renderRatesOverlay(g, bodyX, bodyY, bodyW, bodyH, mx, my, isCash);
        } else if (showExchange) {
            renderExchangeOverlay(g, bodyX, bodyY, bodyW, bodyH, mx, my);
        } else {
            // ★★★ 핵심! 고화질 배너 일러스트 풀 렌더링 ★★★
            Identifier bannerTex = isCash ? TEX_BANNER_CASH : TEX_BANNER_GOLD;
            drawFullTex(g, bannerTex, bodyX, bodyY, bodyW, bodyH);
            drawBorder(g, bodyX, bodyY, bodyW, bodyH, isCash ? 0xCCF0ABFC : 0xCCFDE047);

            // 상단 배너 타이틀 그라데이션 리본
            g.fillGradient(bodyX + 1, bodyY + 1, bodyX + bodyW - 1, bodyY + 34, 0xCC0D071B, 0x100D071B);
            String title = isCash ? "§d§l✦ 천상의 한정 코스메틱 소환 ✦" : "§6§l✦ 귤빛 벚꽃 펫 & 강화 보물 소환 ✦";
            String sub = isCash
                    ? "§f상점 미판매! §e천사 날개 · 벚꽃 폭풍 오라 · 은하수 궤적 · 신화 칭호"
                    : "§f귀여운 미니 펫 5종 · §e전설 강화 보호권 · 2배 버프권 · 한정 칭호";
            g.centeredText(this.font, title, bodyX + bodyW / 2, bodyY + 6, 0xFFFFFFFF);
            g.centeredText(this.font, sub, bodyX + bodyW / 2, bodyY + 19, 0xFFE5E7EB);

            // 하단 확률 & 보조 버튼 반투명 유리 바
            int barH = 44;
            int barY = bodyY + bodyH - barH;
            g.fillGradient(bodyX + 1, barY - 12, bodyX + bodyW - 1, bodyY + bodyH - 1, 0x000D071B, 0xE60D071B);

            String rateLine = isCash
                    ? "§7확률  §f일반 55%  §8|  §b희귀 32%  §8|  §d영웅 11%  §8|  §6§l전설 2%"
                    : "§7확률  §f일반 60%  §8|  §b희귀 30%  §8|  §d영웅 9%  §8|  §6§l전설 1%";
            g.centeredText(this.font, rateLine, bodyX + bodyW / 2, barY + 2, 0xFFFFFFFF);

            int btnY = barY + 16;
            int subBtnW = Math.min(126, (bodyW - 24) / 3);
            int totalSubW = subBtnW * 3 + 12;
            int sx = bodyX + (bodyW - totalSubW) / 2;

            drawGlossyButton(g, sx, btnY, subBtnW, 20, "§e상세 확률·보상", 0xFF31215A, 0xFF1C1236, 0xFFA855F7, mx, my, () -> {
                showRates = true;
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.1f);
            });
            drawGlossyButton(g, sx + subBtnW + 6, btnY, subBtnW, 20, "§d★ 증표 천장 교환", 0xFF581C87, 0xFF2E1065, 0xFFE879F9, mx, my, () -> {
                showExchange = true;
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.2f);
            });
            drawGlossyButton(g, sx + (subBtnW + 6) * 2, btnY, subBtnW, 20, "§b✨ 한정 이펙트 장착", 0xFF155E75, 0xFF083344, 0xFF38BDF8, mx, my, () -> {
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.25f);
                this.onClose();
                GyulbitGachaMod.sendServerCommand("뽑기이펙트");
            });
        }

        // 하단 메인 소환 버튼 2개 (입체 RPG 스타일)
        int botY = py + panelH + 10;
        int bW = Math.min(200, (panelW - 14) / 2);
        int bx1 = this.width / 2 - bW - 7;
        int bx2 = this.width / 2 + 7;

        String cost1 = isCash ? "§b500 캐시" : "§e10,000원";
        String cost10 = isCash ? "§b4,500 캐시 §a(-10%)" : "§e95,000원 §a(-5%)";

        drawGlossyButton(g, bx1, botY, bW, 34, "§f§l1회 소환  " + cost1,
                0xFF3730A3, 0xFF1E1B4B, 0xFF818CF8, mx, my, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.0f);
                    GyulbitGachaMod.sendServerCommand("뽑기실행 " + banner + " 1");
                });
        drawGlossyButton(g, bx2, botY, bW, 34, "§6§l✦ 10회 소환  " + cost10,
                0xFFB45309, 0xFF78350F, 0xFFFDE047, mx, my, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.2f);
                    GyulbitGachaMod.sendServerCommand("뽑기실행 " + banner + " 10");
                });
    }

    private void renderRatesOverlay(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my, boolean isCash) {
        g.fill(x, y, x + w, y + h, 0xE6150E2A);
        drawBorder(g, x, y, w, h, 0xFF8B5CF6);
        g.centeredText(this.font, isCash ? "§d§l[캐시 한정 소환 상세 확률표 - 상점 미판매]" : "§6§l[소지금 소환 상세 확률표]", x + w / 2, y + 8, 0xFFFFFFFF);
        if (!isCash) {
            g.text(this.font, "§6[전설 1%] §f알레이 펫 · 앵무새 펫 · 전설 강화 보호권 · [성좌의 축복] 칭호", x + 10, y + 30, 0xFFFFFFFF, false);
            g.text(this.font, "§d[영웅 9%] §f귤빛 여우 펫 · 치즈 고양이 펫 · 고급 강화 보호권 · 2배 버프권(30분)", x + 10, y + 48, 0xFFFFFFFF, false);
            g.text(this.font, "§b[희귀 30%] §f아기 늑대 펫 · 강화 +10% 주문서 · 채광·농사 가속권 · 다이아8", x + 10, y + 66, 0xFFFFFFFF, false);
            g.text(this.font, "§7[일반 60%] §f경험치 병 24 · 황금 당근 16 · 에메랄드 8 · 페이백 3,500원", x + 10, y + 84, 0xFFFFFFFF, false);
            g.text(this.font, "§e* 1회당 소환의 증표 +1 적립 / 중복 펫·칭호는 골드+증표 자동 환급!", x + 10, y + 108, 0xFFFDE68A, false);
        } else {
            g.text(this.font, "§6[전설 2%] §f천사의 황금 날개 · 벚꽃 폭풍 오라 · 은하수 궤적 · [천상의 주인] 칭호", x + 10, y + 30, 0xFFFFFFFF, false);
            g.text(this.font, "§d[영웅 11%] §f불사조 발자국 · 얼음 결정 오라 · [별빛 수호자] 칭호 · 전설 보호권", x + 10, y + 48, 0xFFFFFFFF, false);
            g.text(this.font, "§b[희귀 32%] §f[벚꽃 여행자] 칭호 · 소환의 증표 8개 · 2배 버프권(30분)", x + 10, y + 66, 0xFFFFFFFF, false);
            g.text(this.font, "§7[일반 55%] §f소환의 증표 3개 · 채광·농사 가속권(15분) · 보너스 25,000원", x + 10, y + 84, 0xFFFFFFFF, false);
            g.text(this.font, "§e* 100% 상점 미판매 한정품! 중복 영웅(+25)·전설(+50) 증표 환급!", x + 10, y + 108, 0xFFFDE68A, false);
        }
        drawGlossyButton(g, x + w / 2 - 48, y + h - 28, 96, 20, "§f닫기", 0xFF475569, 0xFF1E293B, 0xFF94A3B8, mx, my, () -> showRates = false);
    }

    private void renderExchangeOverlay(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        g.fill(x, y, x + w, y + h, 0xE6150E2A);
        drawBorder(g, x, y, w, h, 0xFFE879F9);
        g.centeredText(this.font, "§d§l★ 소환의 증표 천장 교환소 §7(보유: §d" + GyulbitGachaMod.playerTokens + "개§7)", x + w / 2, y + 8, 0xFFFFFFFF);
        int bw = (w - 24) / 2;
        drawGlossyButton(g, x + 8, y + 30, bw, 28, "§b알레이 펫 확정 §7(증표 80)", 0xFF0369A1, 0xFF0C4A6E, 0xFF38BDF8, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 allay"));
        drawGlossyButton(g, x + 16 + bw, y + 30, bw, 28, "§d[한정] 벚꽃 폭풍 오라 §7(증표 90)", 0xFF9D174D, 0xFF500724, 0xFFF472B6, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 sakura_storm"));
        drawGlossyButton(g, x + 8, y + 66, bw, 28, "§6[한정] 천사의 황금 날개 §7(증표 120)", 0xFFB45309, 0xFF78350F, 0xFFFDE047, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 angel_wings"));
        drawGlossyButton(g, x + 16 + bw, y + 66, bw, 28, "§5[한정] 은하수 별빛 궤적 §7(증표 120)", 0xFF6B21A8, 0xFF3B0764, 0xFFC084FC, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 galaxy_halo"));

        g.centeredText(this.font, "§7* 획득한 한정 이펙트는 §b/뽑기이펙트§7에서 언제든 ON/OFF 가능!", x + w / 2, y + 106, 0xFFD1D5DB);
        drawGlossyButton(g, x + w / 2 - 48, y + h - 28, 96, 20, "§f돌아가기", 0xFF475569, 0xFF1E293B, 0xFF94A3B8, mx, my, () -> showExchange = false);
    }

    // ==================== 2. 카드 뒷면 배치 & 하나씩 / 모두 열기 ====================
    private void renderDeal(GuiGraphicsExtractor g, int mx, int my) {
        g.centeredText(this.font, "§6§l✦ 소환 결과 §7(카드를 클릭하거나 모두 열기)", this.width / 2, 14, 0xFFFFFFFF);

        int count = results.size();
        int cols = (count == 1) ? 1 : 5;
        int rows = (count == 1) ? 1 : 2;
        int cardW = (count == 1) ? 104 : Math.min(82, (this.width - 56) / 5 - 8);
        int cardH = (count == 1) ? 156 : Math.min(118, (this.height - 96) / 2 - 8);
        int gapX = 10;
        int gapY = 10;

        int totalW = cols * cardW + (cols - 1) * gapX;
        int totalH = rows * cardH + (rows - 1) * gapY;
        int startX = (this.width - totalW) / 2;
        int startY = (this.height - totalH) / 2 - 12;

        long now = Util.getMillis();
        boolean allDone = true;

        for (int i = 0; i < count; i++) {
            int r = i / cols;
            int c = i % cols;
            int cx = startX + c * (cardW + gapX);
            int cy = startY + r * (cardH + gapY);

            // 순차 딜링 슬라이드-인 애니메이션
            long appearMs = stateStartMs + i * 55L;
            float slide = Math.min(1f, Math.max(0f, (now - appearMs) / 210f));
            float ease = 1f - (1f - slide) * (1f - slide);
            int drawY = (int) (cy + (1f - ease) * 34);

            boolean isRev = revealed.get(i);
            long fStart = flipStartMs.get(i);
            if (!isRev) {
                allDone = false;
                boolean hover = mx >= cx && mx <= cx + cardW && my >= drawY && my <= drawY + cardH;
                int hoverLift = hover ? -4 : 0;
                if (hover) {
                    g.fill(cx - 3, drawY + hoverLift - 3, cx + cardW + 3, drawY + hoverLift + cardH + 3, 0x99FDE047);
                }
                drawFullTex(g, TEX_CARD_BACK, cx, drawY + hoverLift, cardW, cardH);
                final int idx = i;
                hits.add(new HitRect(cx, drawY + hoverLift, cardW, cardH, () -> flipSingleCard(idx)));
            } else {
                float p = Math.min(1f, (now - fStart) / 340f);
                if (p < 1f) allDone = false;
                double cos = Math.cos(p * Math.PI);
                int curW = Math.max(4, (int) Math.abs(cardW * cos));
                int drawX = cx + (cardW - curW) / 2;
                if (p < 0.5f) {
                    drawFullTex(g, TEX_CARD_BACK, drawX, drawY, curW, cardH);
                } else {
                    drawCardFront(g, results.get(i), drawX, drawY, curW, cardH, curW >= cardW * 0.72f);
                }
            }
        }

        // 하단 버튼: 모두 열기 / 결과 보드 보기
        int btnW = 136;
        int btnX = (this.width - btnW) / 2;
        int btnY = startY + totalH + 12;

        if (!allDone) {
            drawGlossyButton(g, btnX, btnY, btnW, 28, "§6§l✦ 모두 열기", 0xFFB45309, 0xFF78350F, 0xFFFDE047, mx, my, this::openAllCards);
        } else {
            drawGlossyButton(g, btnX, btnY, btnW, 28, "§a§l결과 한눈에 보기 ▶", 0xFF15803D, 0xFF14532D, 0xFF4ADE80, mx, my, () -> {
                if (!legendQueue.isEmpty()) {
                    startNextLegendCutin();
                } else {
                    state = State.SUMMARY;
                    stateStartMs = Util.getMillis();
                }
                GyulbitGachaMod.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.7f, 1.3f);
            });
        }
    }

    private void flipSingleCard(int idx) {
        if (revealed.get(idx)) return;
        revealed.set(idx, true);
        flipStartMs.set(idx, Util.getMillis());
        GyulbitGachaMod.PullItem item = results.get(idx);

        if ("LEGEND".equals(item.tier())) {
            GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
            if (!legendQueue.contains(idx)) legendQueue.add(idx);
        } else if ("EPIC".equals(item.tier())) {
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.65f, 1.35f);
        } else if ("RARE".equals(item.tier())) {
            GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 1.25f);
        } else {
            GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_STEP, 0.55f, 1.15f);
        }
    }

    private void openAllCards() {
        long now = Util.getMillis();
        boolean hasLegend = false;
        for (int i = 0; i < results.size(); i++) {
            if (!revealed.get(i)) {
                revealed.set(i, true);
                flipStartMs.set(i, now + i * 32L);
                if ("LEGEND".equals(results.get(i).tier())) {
                    hasLegend = true;
                    if (!legendQueue.contains(i)) legendQueue.add(i);
                }
            }
        }
        if (hasLegend) {
            GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
            startNextLegendCutin();
        } else {
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.75f, 1.25f);
        }
    }

    private void startNextLegendCutin() {
        if (legendQueue.isEmpty()) {
            state = State.SUMMARY;
            stateStartMs = Util.getMillis();
            return;
        }
        currentLegendIdx = legendQueue.remove(0);
        cutinStartMs = Util.getMillis();
        state = State.LEGEND_CUTIN;
    }

    // ==================== 3. 전설 전용 풀스크린 컷인 ====================
    private void renderLegendCutin(GuiGraphicsExtractor g, int mx, int my) {
        if (currentLegendIdx < 0 || currentLegendIdx >= results.size()) {
            state = State.SUMMARY;
            return;
        }
        GyulbitGachaMod.PullItem item = results.get(currentLegendIdx);
        long dt = Util.getMillis() - cutinStartMs;

        // ★★★ 폭발적 황금·무지개 벚꽃 스타버스트 컷인 배경 ★★★
        drawFullTex(g, TEX_CUTIN_BG, 0, 0, this.width, this.height);

        // 초반 황금빛 섬광 페이드아웃
        if (dt < 550) {
            int flashA = (int) ((1f - dt / 550f) * 235);
            g.fill(0, 0, this.width, this.height, (flashA << 24) | 0xFFFBEB);
        }

        // 중앙 대형 전설 카드 쇼케이스 (줌인 바운스)
        float scale = Math.min(1f, 0.65f + (dt / 320f) * 0.35f);
        int cw = (int) (112 * scale);
        int ch = (int) (168 * scale);
        int cx = (this.width - cw) / 2;
        int cy = (this.height - ch) / 2 - 22;

        // 카드 뒤 황금 후광
        g.fill(cx - 5, cy - 5, cx + cw + 5, cy + ch + 5, 0xAAFDE047);
        drawCardFront(g, item, cx, cy, cw, ch, true);

        // 상단 등급 배지
        g.centeredText(this.font, "§6§l★★★★★  LEGENDARY  ★★★★★", this.width / 2, cy - 20, 0xFFFDE047);

        // 하단 타자기 대사 박스
        int boxW = Math.min(380, this.width - 40);
        int boxX = (this.width - boxW) / 2;
        int boxY = cy + ch + 14;
        g.fillGradient(boxX, boxY, boxX + boxW, boxY + 50, 0xE6180C2E, 0xE60B0617);
        drawBorder(g, boxX, boxY, boxW, 50, 0xFFFBBF24);

        String badge = item.isNew() ? "§e§l[NEW!] " : "§7[중복 환급] ";
        g.centeredText(this.font, badge + "§6§l" + item.name(), this.width / 2, boxY + 8, 0xFFFFFFFF);

        String fullQuote = item.quote();
        int chars = Math.min(fullQuote.length(), (int) (dt / 32L));
        String shownQuote = "§f\"" + fullQuote.substring(0, chars) + "\"";
        g.centeredText(this.font, shownQuote, this.width / 2, boxY + 26, 0xFFFDE68A);

        // 우측 상단 '건너뛰기 >' 버튼
        drawGlossyButton(g, this.width - 96, 12, 82, 22, "§f건너뛰기 ▸", 0xFF475569, 0xFF1E293B, 0xFFFBBF24, mx, my, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.1f);
            if (!legendQueue.isEmpty()) {
                startNextLegendCutin();
            } else {
                state = State.SUMMARY;
                stateStartMs = Util.getMillis();
            }
        });

        // 화면 아무 곳 클릭 시 다음 진행 (0.6초 이후)
        if (dt > 600) {
            hits.add(new HitRect(0, 42, this.width, this.height - 42, () -> {
                if (!legendQueue.isEmpty()) {
                    startNextLegendCutin();
                    GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.15f);
                } else {
                    state = State.SUMMARY;
                    stateStartMs = Util.getMillis();
                    GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.2f);
                }
            }));
        }
    }

    // ==================== 4. 최종 5x2 결과 보드 ====================
    private void renderSummary(GuiGraphicsExtractor g, int mx, int my) {
        g.centeredText(this.font, "§6§l✦ 소환 최종 결과 ✦", this.width / 2, 14, 0xFFFFFFFF);

        int count = results.size();
        int cols = (count == 1) ? 1 : 5;
        int rows = (count == 1) ? 1 : 2;
        int cardW = (count == 1) ? 104 : Math.min(82, (this.width - 56) / 5 - 8);
        int cardH = (count == 1) ? 156 : Math.min(118, (this.height - 102) / 2 - 8);
        int gapX = 10;
        int gapY = 10;

        int totalW = cols * cardW + (cols - 1) * gapX;
        int totalH = rows * cardH + (rows - 1) * gapY;
        int startX = (this.width - totalW) / 2;
        int startY = (this.height - totalH) / 2 - 12;

        for (int i = 0; i < count; i++) {
            int r = i / cols;
            int c = i % cols;
            int cx = startX + c * (cardW + gapX);
            int cy = startY + r * (cardH + gapY);
            GyulbitGachaMod.PullItem item = results.get(i);
            drawCardFront(g, item, cx, cy, cardW, cardH, true);

            // NEW / 중복 배지 (우상단)
            if (item.isNew()) {
                g.fill(cx + cardW - 28, cy + 4, cx + cardW - 4, cy + 15, 0xFFE11D48);
                g.centeredText(this.font, "§f§lNEW", cx + cardW - 16, cy + 6, 0xFFFFFFFF);
            } else {
                g.fill(cx + cardW - 28, cy + 4, cx + cardW - 4, cy + 15, 0xCC334155);
                g.centeredText(this.font, "§7중복", cx + cardW - 16, cy + 6, 0xFFFFFFFF);
            }
        }

        // 하단 확인 + 다시 소환 버튼
        int btnY = startY + totalH + 12;
        int bW = 114;
        drawGlossyButton(g, this.width / 2 - bW - 6, btnY, bW, 26, "§f§l확인 (로비로)",
                0xFF334155, 0xFF1E293B, 0xFF94A3B8, mx, my, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.0f);
                    state = State.LOBBY;
                });
        drawGlossyButton(g, this.width / 2 + 6, btnY, bW, 26, "§6§l✦ " + count + "회 다시 소환",
                0xFFB45309, 0xFF78350F, 0xFFFDE047, mx, my, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.2f);
                    GyulbitGachaMod.sendServerCommand("뽑기실행 " + banner + " " + count);
                });
    }

    // ==================== 카드 앞면 렌더링 (등급별 HD 프레임 PNG) ====================
    private void drawCardFront(GuiGraphicsExtractor g, GyulbitGachaMod.PullItem item, int x, int y, int w, int h, boolean drawText) {
        Identifier frameTex;
        String tierLabel;
        String stars;
        switch (item.tier()) {
            case "LEGEND" -> { frameTex = TEX_CARD_LEGEND; tierLabel = "§6§l전설"; stars = "§e★★★★★"; }
            case "EPIC"   -> { frameTex = TEX_CARD_EPIC;   tierLabel = "§d§l영웅"; stars = "§d★★★★"; }
            case "RARE"   -> { frameTex = TEX_CARD_RARE;   tierLabel = "§b§l희귀"; stars = "§b★★★"; }
            default       -> { frameTex = TEX_CARD_COMMON; tierLabel = "§f일반";   stars = "§7★★"; }
        }

        // 전설·영웅 카드 외곽 맥동 글로우
        if ("LEGEND".equals(item.tier()) && drawText) {
            int pulse = 130 + (int) (Math.sin((Util.getMillis() - openMs) * 0.008) * 60);
            g.fill(x - 2, y - 2, x + w + 2, y + h + 2, (pulse << 24) | 0xFBBF24);
        } else if ("EPIC".equals(item.tier()) && drawText) {
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x88C084FC);
        }

        drawFullTex(g, frameTex, x, y, w, h);

        if (!drawText) return;

        // 상단 등급 별표
        g.fill(x + 6, y + 6, x + w - 6, y + 18, 0x990A0618);
        g.centeredText(this.font, stars, x + w / 2, y + 8, 0xFFFFFFFF);

        // 하단 다크 글라스 네임플레이트 (한글 이름 2줄 자동 줄바꿈 + 뱃지)
        int plateH = Math.min(48, h / 2 - 4);
        int plateY = y + h - plateH - 6;
        g.fillGradient(x + 6, plateY, x + w - 6, y + h - 6, 0xCC0D071D, 0xEE070311);
        g.fill(x + 6, plateY, x + w - 6, plateY + 1, 0x88FFFFFF);

        g.centeredText(this.font, tierLabel, x + w / 2, plateY + 3, 0xFFFFFFFF);

        String name = item.name();
        int maxW = w - 16;
        if (this.font.width(name) <= maxW) {
            g.centeredText(this.font, "§f§l" + name, x + w / 2, plateY + 16, 0xFFFFFFFF);
        } else {
            int mid = name.length() / 2;
            int splitIdx = name.lastIndexOf(' ', mid + 2);
            if (splitIdx <= 1) splitIdx = mid;
            String l1 = trimFit(name.substring(0, splitIdx).trim(), maxW);
            String l2 = trimFit(name.substring(splitIdx).trim(), maxW);
            g.centeredText(this.font, "§f§l" + l1, x + w / 2, plateY + 14, 0xFFFFFFFF);
            g.centeredText(this.font, "§f§l" + l2, x + w / 2, plateY + 24, 0xFFFFFFFF);
        }

        String badgeText = trimFit(item.badge(), maxW);
        g.centeredText(this.font, "§e" + badgeText, x + w / 2, y + h - 16, 0xFFFDE68A);
    }

    private String trimFit(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        String out = s;
        while (out.length() > 1 && this.font.width(out + "..") > maxW) {
            out = out.substring(0, out.length() - 1);
        }
        return out + "..";
    }

    // ==================== 공용 입체 RPG 버튼 / 필 유틸 ====================
    private void drawGlossyButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label,
                                  int topCol, int botCol, int borderCol, int mx, int my, Runnable onClick) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int tCol = hover ? brighten(topCol, 28) : topCol;
        int bCol = hover ? brighten(botCol, 22) : botCol;
        int brd = hover ? 0xFFFFFFFF : borderCol;

        g.fill(x, y + 2, x + w, y + h + 2, 0x66000000); // 드롭 섀도우
        g.fillGradient(x, y, x + w, y + h, tCol, bCol);
        // 상단 광택 하이라이트 라인
        g.fill(x + 2, y + 1, x + w - 2, y + 2, 0x55FFFFFF);
        drawBorder(g, x, y, w, h, brd);
        g.centeredText(this.font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new HitRect(x, y, w, h, onClick));
    }

    private void drawPill(GuiGraphicsExtractor g, int x, int y, int w, int h, int bg, int border, String text) {
        g.fill(x, y, x + w, y + h, bg);
        drawBorder(g, x, y, w, h, border);
        g.centeredText(this.font, text, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    private void drawBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int col) {
        g.fill(x, y, x + w, y + 1, col);
        g.fill(x, y + h - 1, x + w, y + h, col);
        g.fill(x, y, x + 1, y + h, col);
        g.fill(x + w - 1, y, x + w, y + h, col);
    }

    private int brighten(int argb, int amt) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + amt);
        int gr = Math.min(255, ((argb >>> 8) & 0xFF) + amt);
        int b = Math.min(255, (argb & 0xFF) + amt);
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x();
        double my = event.y();
        for (int i = hits.size() - 1; i >= 0; i--) {
            HitRect r = hits.get(i);
            if (r.contains(mx, my)) {
                r.action.run();
                return true;
            }
        }
        return false;
    }
}
