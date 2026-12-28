package kr.gyulbit.gacha;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GachaScreen extends Screen {
    private enum State {
        LOBBY, DEAL, LEGEND_CUTIN, SUMMARY
    }

    private State state = State.LOBBY;
    private String banner; // "gold" or "cash"
    private boolean showExchange = false;
    private boolean showRates = false;

    private final long openMs;
    private long stateStartMs;
    private String toastMsg = "";
    private long toastUntilMs = 0;

    private List<GyulbitGachaMod.PullItem> results = new ArrayList<>();
    private boolean[] revealed = new boolean[0];
    private long[] flipStartMs = new long[0];
    private boolean openingAll = false;
    private long openAllStartMs = 0;
    private int openAllNextIdx = 0;

    private final List<Integer> legendIndices = new ArrayList<>();
    private int currentLegendPos = 0;
    private long legendCutinStartMs = 0;

    private record HitRect(int x, int y, int w, int h, Runnable action) {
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
        this.toastUntilMs = Util.getMillis() + 2600L;
    }

    public void startRevealSequence(String resBanner, List<GyulbitGachaMod.PullItem> items) {
        this.banner = "cash".equalsIgnoreCase(resBanner) ? "cash" : "gold";
        this.showExchange = false;
        this.showRates = false;
        this.results = new ArrayList<>(items);
        int n = items.size();
        this.revealed = new boolean[n];
        this.flipStartMs = new long[n];
        this.openingAll = false;
        this.openAllNextIdx = 0;
        this.legendIndices.clear();
        for (int i = 0; i < n; i++) {
            if ("LEGEND".equalsIgnoreCase(items.get(i).tier())) {
                this.legendIndices.add(i);
            }
        }
        this.state = State.DEAL;
        this.stateStartMs = Util.getMillis();
        GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_PLACE, 0.7f, 1.2f);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // 풀스크린 밤하늘 + 벚꽃/귤빛 그라데이션 배경
        boolean isCash = "cash".equals(banner);
        int topCol = isCash ? 0xFF140A26 : 0xFF1A102B;
        int midCol = isCash ? 0xFF2B123F : 0xFF3A1D3D;
        int botCol = isCash ? 0xFF1B0C29 : 0xFF28162E;
        int halfH = this.height / 2;
        fillVerticalGradient(g, 0, 0, this.width, halfH, topCol, midCol);
        fillVerticalGradient(g, 0, halfH, this.width, this.height - halfH, midCol, botCol);

        // 은은한 별빛 & 꽃잎 파티클 애니메이션
        long t = Util.getMillis() - openMs;
        for (int i = 0; i < 36; i++) {
            float seed = i * 37.13f;
            int px = (int) (((seed * 91.7f + t * (0.015f + (i % 4) * 0.006f)) % (this.width + 40)) - 20);
            int py = (int) (((seed * 53.3f + t * (0.01f + (i % 3) * 0.005f)) % (this.height + 40)) - 20);
            float pulse = 0.45f + 0.55f * (float) Math.sin(t * 0.003 + i);
            int alpha = Math.max(30, Math.min(220, (int) (pulse * 180)));
            int rgb = (i % 3 == 0) ? 0xFDE68A : (isCash ? 0xE879F9 : 0xF9A8D4);
            int col = (alpha << 24) | rgb;
            int sz = (i % 5 == 0) ? 3 : 2;
            g.fill(px, py, px + sz, py + sz, col);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        this.hits.clear();
        extractBackground(g, mouseX, mouseY, delta);

        // 자동 모두 열기 틱 처리
        if (state == State.DEAL && openingAll) {
            long elapsed = Util.getMillis() - openAllStartMs;
            int targetCount = (int) (elapsed / 95L) + 1;
            while (openAllNextIdx < results.size() && openAllNextIdx < targetCount) {
                revealCard(openAllNextIdx, true);
                openAllNextIdx++;
            }
            if (openAllNextIdx >= results.size() && elapsed > results.size() * 95L + 380L) {
                openingAll = false;
                proceedAfterDeal();
            }
        }

        switch (state) {
            case LOBBY -> renderLobby(g, mouseX, mouseY);
            case DEAL -> renderDeal(g, mouseX, mouseY);
            case LEGEND_CUTIN -> renderLegendCutin(g, mouseX, mouseY);
            case SUMMARY -> renderSummary(g, mouseX, mouseY);
        }

        // 토스트 알림 배너
        if (!toastMsg.isEmpty() && Util.getMillis() < toastUntilMs) {
            int tw = Math.max(180, this.font.width(toastMsg) + 32);
            int tx = (this.width - tw) / 2;
            int ty = 42;
            drawRoundedPanel(g, tx, ty, tw, 24, 0xE61F102E, 0xFFF59E0B);
            g.centeredText(this.font, toastMsg, this.width / 2, ty + 8, 0xFFFDE68A);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    // ==================== 1. 메인 소환 로비 ====================
    private void renderLobby(GuiGraphicsExtractor g, int mx, int my) {
        boolean isCash = "cash".equals(banner);

        // 상단 바
        g.fill(0, 0, this.width, 36, 0x99120820);
        g.fill(0, 35, this.width, 36, 0x88F59E0B);
        g.text(this.font, "§6§l✦ 귤빛마을 소환", 16, 14, 0xFFFDE68A, true);

        // 우측 상단 재화 칩
        String moneyStr = "§e소지금 §f" + NF.format(GyulbitGachaMod.playerMoney) + "원";
        String cashStr = "§b캐시 §f" + NF.format(GyulbitGachaMod.playerCash);
        String tokStr = "§d증표 §f" + NF.format(GyulbitGachaMod.playerTokens) + "개";

        int rx = this.width - 14;
        // 닫기 버튼
        int closeW = 24;
        rx -= closeW;
        drawButton(g, rx, 8, closeW, 20, "§cX", 0xFF4C1D24, 0xFFEF4444, mx, my, this::onClose);
        rx -= 8;

        int tokW = this.font.width(tokStr) + 16;
        rx -= tokW;
        drawRoundedPanel(g, rx, 8, tokW, 20, 0xBB2E1047, 0xFFC084FC);
        g.centeredText(this.font, tokStr, rx + tokW / 2, 14, 0xFFFFFFFF);
        rx -= 6;

        int cashW = this.font.width(cashStr) + 16;
        rx -= cashW;
        drawRoundedPanel(g, rx, 8, cashW, 20, 0xBB0F2942, 0xFF38BDF8);
        g.centeredText(this.font, cashStr, rx + cashW / 2, 14, 0xFFFFFFFF);
        rx -= 6;

        int monW = this.font.width(moneyStr) + 16;
        rx -= monW;
        drawRoundedPanel(g, rx, 8, monW, 20, 0xBB3B2608, 0xFFF59E0B);
        g.centeredText(this.font, moneyStr, rx + monW / 2, 14, 0xFFFFFFFF);

        // 중앙 배너 카드
        int panelW = Math.min(440, this.width - 36);
        int panelH = Math.min(205, this.height - 102);
        int px = (this.width - panelW) / 2;
        int py = 48;

        int pTop = isCash ? 0xDD2E1049 : 0xDD3B1C3E;
        int pBot = isCash ? 0xDD170826 : 0xDD1E0F29;
        int border = isCash ? 0xFFE879F9 : 0xFFF59E0B;
        drawGradientPanel(g, px, py, panelW, panelH, pTop, pBot, border);

        // 배너 탭 (소지금 뽑기 vs 캐시 뽑기)
        int tabW = (panelW - 36) / 2;
        int ty = py + 12;
        drawButton(g, px + 14, ty, tabW, 24,
                !isCash ? "§6§l✦ 소지금 뽑기 (펫·아이템)" : "§7소지금 뽑기 (펫·아이템)",
                !isCash ? 0xFF78350F : 0xFF271738,
                !isCash ? 0xFFFBBF24 : 0xFF6B21A8, mx, my, () -> {
                    banner = "gold";
                    showExchange = false;
                    showRates = false;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.15f);
                });
        drawButton(g, px + 22 + tabW, ty, tabW, 24,
                isCash ? "§d§l✦ 캐시 뽑기 (한정 장신구·무기)" : "§7캐시 뽑기 (한정 장신구·무기)",
                isCash ? 0xFF581C87 : 0xFF271738,
                isCash ? 0xFFE879F9 : 0xFF6B21A8, mx, my, () -> {
                    banner = "cash";
                    showExchange = false;
                    showRates = false;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.25f);
                });

        int contentY = py + 48;
        if (showExchange) {
            renderExchangeOverlay(g, px + 14, contentY, panelW - 28, panelH - 58, mx, my);
        } else if (showRates) {
            renderRatesOverlay(g, px + 14, contentY, panelW - 28, panelH - 58, mx, my, isCash);
        } else {
            // 배너 타이틀 & 설명
            String title = isCash ? "§d§l✨ 심연과 별빛의 프리미엄 소환" : "§6§l🌸 귤빛 벚꽃 펫 & 보물 소환";
            String sub = isCash
                    ? "§7전설 3D 스킬 무기(다크 스피어·소울 사이펀) · 로열 치장품 등장!"
                    : "§7귀여운 귤빛 미니 펫 5종 · 네더라이트 · 행운의 칭호 등장!";
            g.centeredText(this.font, title, this.width / 2, contentY + 6, 0xFFFFFFFF);
            g.centeredText(this.font, sub, this.width / 2, contentY + 22, 0xFFE2E8F0);

            // 주요 픽업 카드 3개 미리보기
            int cardW = Math.min(118, (panelW - 56) / 3);
            int cardH = 58;
            int startX = this.width / 2 - (cardW * 3 + 16) / 2;
            int cy = contentY + 42;
            if (!isCash) {
                drawPreviewChip(g, startX, cy, cardW, cardH, "전설", "반짝이 알레이 펫", "이속2·재생·저항", 0xFFF59E0B);
                drawPreviewChip(g, startX + cardW + 8, cy, cardW, cardH, "전설", "귤빛 앵무새 펫", "점프2·느린낙하", 0xFFF59E0B);
                drawPreviewChip(g, startX + (cardW + 8) * 2, cy, cardW, cardH, "영웅", "여우 / 고양이 펫", "성급함2 / 행운2", 0xFFC084FC);
            } else {
                drawPreviewChip(g, startX, cy, cardW, cardH, "전설", "다크 스피어", "3D 핏빛 스킬 창", 0xFFF59E0B);
                drawPreviewChip(g, startX + cardW + 8, cy, cardW, cardH, "전설", "소울 사이펀", "3D 5스킬 지팡이", 0xFFF59E0B);
                drawPreviewChip(g, startX + (cardW + 8) * 2, cy, cardW, cardH, "영웅", "로열 왕관 · 오라", "한정 3D 치장품", 0xFFC084FC);
            }

            // 확률 바 + 보조 버튼
            int rateY = cy + cardH + 12;
            String rateLine = isCash
                    ? "§7등장 확률  §f일반 55%  §8|  §b희귀 32%  §8|  §d영웅 11%  §8|  §6§l전설 2%"
                    : "§7등장 확률  §f일반 60%  §8|  §b희귀 30%  §8|  §d영웅 9%  §8|  §6§l전설 1%";
            g.centeredText(this.font, rateLine, this.width / 2, rateY, 0xFFFFFFFF);

            int btnY = rateY + 16;
            drawButton(g, this.width / 2 - 122, btnY, 116, 20, "§e상세 확률·보상 보기", 0xFF2D1B4E, 0xFFA855F7, mx, my, () -> {
                showRates = true;
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.1f);
            });
            drawButton(g, this.width / 2 + 6, btnY, 116, 20, "§d★ 증표 천장 교환소", 0xFF3B1D5E, 0xFFE879F9, mx, my, () -> {
                showExchange = true;
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.2f);
            });
        }

        // 하단 소환 버튼 2개 (1회 소환 / 10회 소환)
        int botY = py + panelH + 12;
        int bW = Math.min(185, (panelW - 14) / 2);
        int bx1 = this.width / 2 - bW - 7;
        int bx2 = this.width / 2 + 7;

        String cost1 = isCash ? "§b500 캐시" : "§e10,000원";
        String cost10 = isCash ? "§b4,500 캐시 §a(-10%)" : "§e95,000원 §a(-5%)";

        drawButton(g, bx1, botY, bW, 34, "§f§l1회 소환  " + cost1, 0xFF312E81, 0xFF818CF8, mx, my, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.0f);
            GyulbitGachaMod.sendServerCommand("뽑기실행 " + banner + " 1");
        });
        drawButton(g, bx2, botY, bW, 34, "§6§l10회 소환  " + cost10, 0xFF78350F, 0xFFFBBF24, mx, my, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.8f, 1.2f);
            GyulbitGachaMod.sendServerCommand("뽑기실행 " + banner + " 10");
        });
    }

    private void renderRatesOverlay(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my, boolean isCash) {
        g.centeredText(this.font, isCash ? "§d§l[캐시 뽑기 상세 확률표]" : "§6§l[소지금 뽑기 상세 확률표]", x + w / 2, y + 2, 0xFFFFFFFF);
        if (!isCash) {
            g.text(this.font, "§6[전설 1%] §f알레이 펫 · 앵무새 펫 · 네더의 별+15만원 · [행운의 주인공] 칭호", x + 8, y + 22, 0xFFFFFFFF, false);
            g.text(this.font, "§d[영웅 9%] §f귤빛 여우 펫 · 치즈 고양이 펫 · 네더라이트 파편2 · 인챈트 황금사과", x + 8, y + 38, 0xFFFFFFFF, false);
            g.text(this.font, "§b[희귀 30%] §f아기 늑대 펫 · 다이아 6개 · 에메랄드 10개 · 황금사과 3개", x + 8, y + 54, 0xFFFFFFFF, false);
            g.text(this.font, "§7[일반 60%] §f경험치 병 24개 · 황금 당근 16개 · 철 주괴 12개 · 페이백 3,000원", x + 8, y + 70, 0xFFFFFFFF, false);
            g.text(this.font, "§e* 1회당 소환의 증표 +1 적립 / 이미 보유한 펫은 골드+증표로 자동 환급!", x + 8, y + 90, 0xFFFDE68A, false);
        } else {
            g.text(this.font, "§6[전설 2%] §f다크 스피어 · 소울 사이펀 · 로열 스프링클러 · 로열 메가 콤바인", x + 8, y + 22, 0xFFFFFFFF, false);
            g.text(this.font, "§d[영웅 11%] §f로열 크리스탈 왕관 · 닉네임 색상 변경권 · 귤빛 오라 링 이펙트", x + 8, y + 38, 0xFFFFFFFF, false);
            g.text(this.font, "§b[희귀 32%] §f이름 변경권 1장 · 소환의 증표 8개 · 60,000원 보너스", x + 8, y + 54, 0xFFFFFFFF, false);
            g.text(this.font, "§7[일반 55%] §f소환의 증표 3개 · 아이템 이름 염색권 1회 · 20,000원 보너스", x + 8, y + 70, 0xFFFFFFFF, false);
            g.text(this.font, "§e* 1회당 소환의 증표 +1 적립 / 중복 영웅(+25)·전설(+60) 증표 환급!", x + 8, y + 90, 0xFFFDE68A, false);
        }
        drawButton(g, x + w / 2 - 45, y + h - 24, 90, 20, "§f닫기", 0xFF334155, 0xFF94A3B8, mx, my, () -> showRates = false);
    }

    private void renderExchangeOverlay(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        g.centeredText(this.font, "§d§l★ 소환의 증표 천장 교환소 §7(보유: §d" + GyulbitGachaMod.playerTokens + "개§7)", x + w / 2, y + 2, 0xFFFFFFFF);
        int bw = (w - 16) / 2;
        drawButton(g, x + 4, y + 22, bw, 24, "§b알레이 펫 확정 §7(증표 80)", 0xFF1E3A5F, 0xFF38BDF8, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 allay"));
        drawButton(g, x + 12 + bw, y + 22, bw, 24, "§e로열 왕관 확정 §7(증표 60)", 0xFF5C3A09, 0xFFFBBF24, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 crown"));
        drawButton(g, x + 4, y + 54, bw, 24, "§4다크 스피어 확정 §7(증표 120)", 0xFF59141C, 0xFFEF4444, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 darkspear"));
        drawButton(g, x + 12 + bw, y + 54, bw, 24, "§d소울 사이펀 확정 §7(증표 120)", 0xFF4A1366, 0xFFE879F9, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 soulsiphon"));

        drawButton(g, x + w / 2 - 45, y + h - 24, 90, 20, "§f돌아가기", 0xFF334155, 0xFF94A3B8, mx, my, () -> showExchange = false);
    }

    // ==================== 2. 카드 뒷면 배치 & 하나씩/모두 열기 ====================
    private void renderDeal(GuiGraphicsExtractor g, int mx, int my) {
        g.centeredText(this.font, "§f§l소환 결과", this.width / 2, 16, 0xFFFFFFFF);

        int count = results.size();
        int cols = (count == 1) ? 1 : 5;
        int rows = (count == 1) ? 1 : 2;
        int cardW = (count == 1) ? 94 : Math.min(76, (this.width - 64) / 5 - 8);
        int cardH = (count == 1) ? 124 : Math.min(92, (this.height - 108) / 2 - 8);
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

            // 순차 딜링 슬라이드 애니메이션
            long dealElapsed = now - stateStartMs - (i * 45L);
            if (dealElapsed < 0) {
                allDone = false;
                continue;
            }
            float slide = Math.min(1.0f, dealElapsed / 180.0f);
            float ease = 1.0f - (1.0f - slide) * (1.0f - slide);
            int drawY = (int) (cy + (1.0f - ease) * 26);

            if (!revealed[i]) {
                allDone = false;
                drawCardBack(g, cx, drawY, cardW, cardH, now, i);
                final int idx = i;
                hits.add(new HitRect(cx, drawY, cardW, cardH, () -> {
                    revealCard(idx, false);
                    checkAllManuallyRevealed();
                }));
            } else {
                float flipProg = Math.min(1.0f, (now - flipStartMs[i]) / 220.0f);
                drawCardFront(g, cx, drawY, cardW, cardH, results.get(i), flipProg);
            }
        }

        int botY = startY + totalH + 14;
        if (!allDone && !openingAll) {
            g.centeredText(this.font, "§7카드를 하나씩 눌러도 돼요", this.width / 2, botY - 11, 0xFFCBD5E1);
            drawButton(g, this.width / 2 - 58, botY + 2, 116, 24, "§6§l모두 열기", 0xFF92400E, 0xFFFDE047, mx, my, () -> {
                openingAll = true;
                openAllStartMs = Util.getMillis();
                openAllNextIdx = 0;
                GyulbitGachaMod.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.7f, 1.3f);
            });
        } else if (allDone && !openingAll) {
            drawButton(g, this.width / 2 - 58, botY + 2, 116, 24, "§e§l결과 보기", 0xFF78350F, 0xFFFBBF24, mx, my, this::proceedAfterDeal);
        }
    }

    private void revealCard(int idx, boolean fromOpenAll) {
        if (idx < 0 || idx >= revealed.length || revealed[idx]) return;
        revealed[idx] = true;
        flipStartMs[idx] = Util.getMillis();
        String tier = results.get(idx).tier();
        if ("LEGEND".equalsIgnoreCase(tier)) {
            GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.75f, 1.1f);
        } else if ("EPIC".equalsIgnoreCase(tier)) {
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.65f, 1.35f);
        } else if ("RARE".equalsIgnoreCase(tier)) {
            GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 1.25f);
        } else {
            GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_STEP, 0.55f, 1.15f);
        }
    }

    private void checkAllManuallyRevealed() {
        for (boolean b : revealed) {
            if (!b) return;
        }
        proceedAfterDeal();
    }

    private void proceedAfterDeal() {
        if (!legendIndices.isEmpty()) {
            this.currentLegendPos = 0;
            this.legendCutinStartMs = Util.getMillis();
            this.state = State.LEGEND_CUTIN;
            GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
        } else {
            this.state = State.SUMMARY;
            this.stateStartMs = Util.getMillis();
        }
    }

    // ==================== 3. 전설(LEGENDARY) 풀스크린 컷인 ====================
    private void renderLegendCutin(GuiGraphicsExtractor g, int mx, int my) {
        if (currentLegendPos >= legendIndices.size()) {
            state = State.SUMMARY;
            return;
        }
        GyulbitGachaMod.PullItem item = results.get(legendIndices.get(currentLegendPos));
        long elapsed = Util.getMillis() - legendCutinStartMs;

        // 황금빛 벚꽃 석양 컷인 배경
        fillVerticalGradient(g, 0, 0, this.width, this.height, 0xEE1F1135, 0xEE4A2511);

        // 초반 황금 플래시 효과
        if (elapsed < 380) {
            int flashAlpha = (int) ((1.0f - elapsed / 380.0f) * 210);
            g.fill(0, 0, this.width, this.height, (flashAlpha << 24) | 0xFFFDE68A);
        }

        // 상단 "✦ 전설 1/2 ✦"
        String counter = "✦  전설 " + (currentLegendPos + 1) + "/" + legendIndices.size() + "  ✦";
        g.centeredText(this.font, counter, this.width / 2, 16, 0xFFFDE68A);

        // 우측 황금 후광(Halo) + 대형 전설 엠블럼
        int hx = (int) (this.width * 0.68);
        int hy = this.height / 2;
        float breathe = 1.0f + 0.06f * (float) Math.sin(elapsed * 0.005);
        int rOuter = (int) (58 * breathe);
        int rInner = (int) (36 * breathe);
        drawCircle(g, hx, hy, rOuter, 0x33FDE047);
        drawCircle(g, hx, hy, rInner, 0x66FBBF24);
        drawRoundedPanel(g, hx - 32, hy - 32, 64, 64, 0xEE451A03, 0xFFFDE047);
        g.centeredText(this.font, "§6§l★", hx, hy - 14, 0xFFFDE047);
        g.centeredText(this.font, "§f§l" + trimStr(item.badge(), 8), hx, hy + 4, 0xFFFFFFFF);

        // 좌측 타이틀 + 타자기 대사
        int lx = Math.max(28, (int) (this.width * 0.14));
        int ly = this.height / 2 - 44;
        g.text(this.font, "§6✦  L E G E N D A R Y  ✦", lx, ly, 0xFFFDE047, true);
        g.fill(lx, ly + 13, lx + 150, ly + 14, 0xAAFBBF24);
        g.text(this.font, "§6§l" + item.name(), lx, ly + 24, 0xFFFFFBEB, true);
        g.text(this.font, "§e전설 등급", lx, ly + 39, 0xFFFCD34D, false);

        // 타자기(Typewriter) 대사 출력
        String fullQuote = "\"" + item.quote() + "\"";
        int shownChars = (int) Math.min(fullQuote.length(), Math.max(0, (elapsed - 220) / 38L));
        String typed = fullQuote.substring(0, shownChars);
        g.text(this.font, "§f" + typed, lx, ly + 62, 0xFFF8FAFC, true);

        // 화면 클릭 시 다음 컷인
        hits.add(new HitRect(0, 0, this.width, this.height, () -> {
            if (elapsed < 350) return;
            advanceLegendCutin();
        }));

        // 우측 하단 [건너뛰기 >]
        drawButton(g, this.width - 96, this.height - 34, 80, 22, "§f건너뛰기 >", 0xCC1E1B4B, 0xFFFBBF24, mx, my, () -> {
            state = State.SUMMARY;
            stateStartMs = Util.getMillis();
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.1f);
        });
    }

    private void advanceLegendCutin() {
        currentLegendPos++;
        if (currentLegendPos < legendIndices.size()) {
            legendCutinStartMs = Util.getMillis();
            GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.15f);
        } else {
            state = State.SUMMARY;
            stateStartMs = Util.getMillis();
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.2f);
        }
    }

    // ==================== 4. 최종 10장 결과 요약 보드 ====================
    private void renderSummary(GuiGraphicsExtractor g, int mx, int my) {
        g.centeredText(this.font, "§6§l✦ 소환 결과 ✦", this.width / 2, 16, 0xFFFDE68A);

        int count = results.size();
        int cols = (count == 1) ? 1 : 5;
        int rows = (count == 1) ? 1 : 2;
        int cardW = (count == 1) ? 104 : Math.min(78, (this.width - 64) / 5 - 8);
        int cardH = (count == 1) ? 124 : Math.min(92, (this.height - 104) / 2 - 8);
        int gapX = 10;
        int gapY = 10;

        int totalW = cols * cardW + (cols - 1) * gapX;
        int totalH = rows * cardH + (rows - 1) * gapY;
        int startX = (this.width - totalW) / 2;
        int startY = (this.height - totalH) / 2 - 10;

        for (int i = 0; i < count; i++) {
            int r = i / cols;
            int c = i % cols;
            int cx = startX + c * (cardW + gapX);
            int cy = startY + r * (cardH + gapY);
            drawCardFront(g, cx, cy, cardW, cardH, results.get(i), 1.0f);
        }

        int botY = startY + totalH + 14;
        drawButton(g, this.width / 2 - 58, botY, 116, 24, "§6§l확인", 0xFF92400E, 0xFFFDE047, mx, my, () -> {
            state = State.LOBBY;
            stateStartMs = Util.getMillis();
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.0f);
        });
    }

    // ==================== 카드 & 도형 렌더 헬퍼 ====================
    private void drawCardBack(GuiGraphicsExtractor g, int x, int y, int w, int h, long now, int idx) {
        drawGradientPanel(g, x, y, w, h, 0xEE3B2466, 0xEE22123F, 0xFFD9B26F);
        // 내부 장식 테두리
        g.fill(x + 4, y + 4, x + w - 4, y + 5, 0x88FDE68A);
        g.fill(x + 4, y + h - 5, x + w - 4, y + h - 4, 0x88FDE68A);
        g.fill(x + 4, y + 4, x + 5, y + h - 4, 0x88FDE68A);
        g.fill(x + w - 5, y + 4, x + w - 4, y + h - 4, 0x88FDE68A);
        // 중앙 황금 로제트 별빛
        int cx = x + w / 2;
        int cy = y + h / 2;
        float glow = 0.5f + 0.5f * (float) Math.sin(now * 0.005 + idx);
        int a = (int) (90 + glow * 110);
        drawCircle(g, cx, cy, Math.min(w, h) / 4, (a << 24) | 0xFDE047);
        g.centeredText(this.font, "§6✦", cx, cy - 4, 0xFFFFFBEB);
    }

    private void drawCardFront(GuiGraphicsExtractor g, int x, int y, int w, int h, GyulbitGachaMod.PullItem item, float flipProg) {
        int drawW = Math.max(6, (int) (w * Math.max(0.15f, flipProg)));
        int drawX = x + (w - drawW) / 2;

        String tier = item.tier();
        int topCol, botCol, borderCol, labelCol;
        String tierKr;
        if ("LEGEND".equalsIgnoreCase(tier)) {
            topCol = 0xEE78350F; botCol = 0xEE3B1A06; borderCol = 0xFFFDE047; labelCol = 0xFFFDE047; tierKr = "전설";
        } else if ("EPIC".equalsIgnoreCase(tier)) {
            topCol = 0xEE581C87; botCol = 0xEE2E1065; borderCol = 0xFFE879F9; labelCol = 0xFFE879F9; tierKr = "영웅";
        } else if ("RARE".equalsIgnoreCase(tier)) {
            topCol = 0xEE1E3A8A; botCol = 0xEE0F172A; borderCol = 0xFF38BDF8; labelCol = 0xFF38BDF8; tierKr = "희귀";
        } else {
            topCol = 0xEE334155; botCol = 0xEE1E293B; borderCol = 0xFF94A3B8; labelCol = 0xFFCBD5E1; tierKr = "일반";
        }

        drawGradientPanel(g, drawX, y, drawW, h, topCol, botCol, borderCol);
        if (flipProg < 0.55f) return;

        // 우측 상단 NEW / 중복 배지
        String tag = item.isNew() ? "NEW" : "중복";
        int tagBg = item.isNew() ? 0xFF9333EA : 0xFF475569;
        int tw = this.font.width(tag) + 6;
        g.fill(x + w - tw - 3, y + 3, x + w - 3, y + 13, tagBg);
        g.text(this.font, tag, x + w - tw, y + 4, 0xFFFFFFFF, false);

        // 중앙 아이콘 엠블럼
        int cx = x + w / 2;
        int cy = y + h / 2 - 12;
        drawCircle(g, cx, cy, Math.min(18, w / 4), 0x44FFFFFF);
        g.centeredText(this.font, "§l" + trimStr(item.badge(), 4), cx, cy - 4, labelCol);

        // 하단 이름 & 등급
        g.fill(x + 2, y + h - 26, x + w - 2, y + h - 2, 0x99090910);
        g.centeredText(this.font, trimStr(item.name(), Math.max(6, w / 9)), cx, y + h - 23, 0xFFFFFFFF);
        g.centeredText(this.font, tierKr, cx, y + h - 12, labelCol);
    }

    private void drawPreviewChip(GuiGraphicsExtractor g, int x, int y, int w, int h, String tier, String name, String desc, int accent) {
        drawRoundedPanel(g, x, y, w, h, 0xCC1E1033, accent);
        g.centeredText(this.font, tier, x + w / 2, y + 8, accent);
        g.centeredText(this.font, "§f§l" + name, x + w / 2, y + 22, 0xFFFFFFFF);
        g.centeredText(this.font, "§7" + desc, x + w / 2, y + 38, 0xFFCBD5E1);
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int bg, int border, int mx, int my, Runnable action) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int fillCol = hover ? brighten(bg, 28) : bg;
        drawRoundedPanel(g, x, y, w, h, fillCol, hover ? 0xFFFFFFFF : border);
        g.centeredText(this.font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new HitRect(x, y, w, h, action));
    }

    private void drawRoundedPanel(GuiGraphicsExtractor g, int x, int y, int w, int h, int bg, int border) {
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
    }

    private void drawGradientPanel(GuiGraphicsExtractor g, int x, int y, int w, int h, int topCol, int botCol, int border) {
        fillVerticalGradient(g, x, y, w, h, topCol, botCol);
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
    }

    private void fillVerticalGradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int topCol, int botCol) {
        int steps = Math.max(1, Math.min(h, 48));
        for (int i = 0; i < steps; i++) {
            float t = (float) i / steps;
            int y1 = y + (i * h) / steps;
            int y2 = y + ((i + 1) * h) / steps;
            g.fill(x, y1, x + w, y2, lerpColor(topCol, botCol, t));
        }
    }

    private void drawCircle(GuiGraphicsExtractor g, int cx, int cy, int r, int col) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(r * r - dy * dy);
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, col);
        }
    }

    private static int lerpColor(int c1, int c2, float t) {
        int a = (int) (((c1 >>> 24) & 0xFF) * (1 - t) + ((c2 >>> 24) & 0xFF) * t);
        int r = (int) (((c1 >>> 16) & 0xFF) * (1 - t) + ((c2 >>> 16) & 0xFF) * t);
        int g = (int) (((c1 >>> 8) & 0xFF) * (1 - t) + ((c2 >>> 8) & 0xFF) * t);
        int b = (int) ((c1 & 0xFF) * (1 - t) + (c2 & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int brighten(int col, int add) {
        int a = (col >>> 24) & 0xFF;
        int r = Math.min(255, ((col >>> 16) & 0xFF) + add);
        int g = Math.min(255, ((col >>> 8) & 0xFF) + add);
        int b = Math.min(255, (col & 0xFF) + add);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static String trimStr(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, Math.max(1, max - 1)) + "…";
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x();
        double my = event.y();
        for (int i = hits.size() - 1; i >= 0; i--) {
            HitRect r = hits.get(i);
            if (r.contains(mx, my)) {
                r.action().run();
                return true;
            }
        }
        return false;
    }
}
