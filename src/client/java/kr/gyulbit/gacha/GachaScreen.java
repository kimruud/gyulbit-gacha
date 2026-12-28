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
import java.util.Random;

public class GachaScreen extends Screen {
    // 초고화질 배경·배너·컷인 텍스처
    private static final Identifier TEX_BG = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/bg_gacha.png");
    private static final Identifier TEX_BANNER_GOLD = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/banner_gold.png");
    private static final Identifier TEX_BANNER_CASH = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/banner_cash.png");
    private static final Identifier TEX_CUTIN_BG = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/legend_cutin_bg.png");

    // 등급별 닫힌/열린 보물상자 텍스처 8종
    private static final Identifier TEX_CHEST_CL_COMMON = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/chest_closed_common.png");
    private static final Identifier TEX_CHEST_CL_RARE   = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/chest_closed_rare.png");
    private static final Identifier TEX_CHEST_CL_EPIC   = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/chest_closed_epic.png");
    private static final Identifier TEX_CHEST_CL_LEGEND = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/chest_closed_legend.png");

    private static final Identifier TEX_CHEST_OP_COMMON = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/chest_open_common.png");
    private static final Identifier TEX_CHEST_OP_RARE   = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/chest_open_rare.png");
    private static final Identifier TEX_CHEST_OP_EPIC   = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/chest_open_epic.png");
    private static final Identifier TEX_CHEST_OP_LEGEND = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/chest_open_legend.png");

    // 등급별 보석 금장 카드 프레임 4종
    private static final Identifier TEX_CARD_LEGEND = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_frame_legend.png");
    private static final Identifier TEX_CARD_EPIC   = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_frame_epic.png");
    private static final Identifier TEX_CARD_RARE   = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_frame_rare.png");
    private static final Identifier TEX_CARD_COMMON = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/card_frame_common.png");

    private enum State { LOBBY, CHEST_ANIM, LEGEND_CUTIN, SUMMARY }

    private State state = State.LOBBY;
    private String banner; // "gold" or "cash"
    private boolean showRates = false;
    private boolean showExchange = false;

    private final List<GyulbitGachaMod.PullItem> results = new ArrayList<>();
    private final List<Integer> legendQueue = new ArrayList<>();
    private String bestTier = "COMMON";
    private int currentLegendIdx = -1;
    private long cutinStartMs = 0L;

    // 60fps+ 상자 폭발 물리 애니메이션 상태
    private long animStartMs = 0L;
    private long openAtMs = 1000L;
    private boolean fakeoutSoundPlayed = false;
    private boolean burstSoundPlayed = false;
    private final List<BurstParticle> burstParticles = new ArrayList<>();
    private final List<Boolean> itemPopSoundPlayed = new ArrayList<>();
    private final List<Boolean> itemLandSoundPlayed = new ArrayList<>();
    private final Random rng = new Random();

    private final long openMs;
    private long stateStartMs;
    private String toastMsg = "";
    private long toastUntilMs = 0L;

    private static class BurstParticle {
        final float vx, vy;
        final float gravity;
        final int size;
        final int rgb;
        final float delayMs;
        final float lifeMs;
        final boolean isPetal;

        BurstParticle(float vx, float vy, float gravity, int size, int rgb, float delayMs, float lifeMs, boolean isPetal) {
            this.vx = vx;
            this.vy = vy;
            this.gravity = gravity;
            this.size = size;
            this.rgb = rgb;
            this.delayMs = delayMs;
            this.lifeMs = lifeMs;
            this.isPetal = isPetal;
        }
    }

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
        super(Component.literal("귤빛마을 프리미엄 소환"));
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

    private static int tierRank(String t) {
        return switch (t) {
            case "LEGEND" -> 3;
            case "EPIC"   -> 2;
            case "RARE"   -> 1;
            default       -> 0;
        };
    }

    private static int tierPrimaryColor(String t) {
        return switch (t) {
            case "LEGEND" -> 0xFDE047;
            case "EPIC"   -> 0xD946EF;
            case "RARE"   -> 0x38BDF8;
            default       -> 0xCBD5E1;
        };
    }

    private static int tierSecondaryColor(String t) {
        return switch (t) {
            case "LEGEND" -> 0xF59E0B;
            case "EPIC"   -> 0xA855F7;
            case "RARE"   -> 0x0284C7;
            default       -> 0x94A3B8;
        };
    }

    private static Identifier chestClosedTex(String t) {
        return switch (t) {
            case "LEGEND" -> TEX_CHEST_CL_LEGEND;
            case "EPIC"   -> TEX_CHEST_CL_EPIC;
            case "RARE"   -> TEX_CHEST_CL_RARE;
            default       -> TEX_CHEST_CL_COMMON;
        };
    }

    private static Identifier chestOpenTex(String t) {
        return switch (t) {
            case "LEGEND" -> TEX_CHEST_OP_LEGEND;
            case "EPIC"   -> TEX_CHEST_OP_EPIC;
            case "RARE"   -> TEX_CHEST_OP_RARE;
            default       -> TEX_CHEST_OP_COMMON;
        };
    }

    public void startRevealSequence(String resBanner, List<GyulbitGachaMod.PullItem> items) {
        this.banner = "cash".equalsIgnoreCase(resBanner) ? "cash" : "gold";
        this.showExchange = false;
        this.showRates = false;
        this.results.clear();
        this.legendQueue.clear();
        this.itemPopSoundPlayed.clear();
        this.itemLandSoundPlayed.clear();
        this.results.addAll(items);

        int maxR = 0;
        for (int i = 0; i < items.size(); i++) {
            this.itemPopSoundPlayed.add(false);
            this.itemLandSoundPlayed.add(false);
            String t = items.get(i).tier();
            int r = tierRank(t);
            if (r > maxR) maxR = r;
            if ("LEGEND".equals(t)) {
                this.legendQueue.add(i);
            }
        }
        this.bestTier = switch (maxR) {
            case 3 -> "LEGEND";
            case 2 -> "EPIC";
            case 1 -> "RARE";
            default -> "COMMON";
        };

        // 등급별 오픈 타이밍 차별화 (전설은 페이크아웃 각성 포함!)
        this.openAtMs = switch (this.bestTier) {
            case "LEGEND" -> 1850L;
            case "EPIC"   -> 1350L;
            case "RARE"   -> 1100L;
            default       -> 880L;
        };

        this.fakeoutSoundPlayed = false;
        this.burstSoundPlayed = false;
        this.animStartMs = Util.getMillis();
        this.stateStartMs = this.animStartMs;
        this.state = State.CHEST_ANIM;

        initBurstParticles(this.bestTier);
        GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_PLACE, 0.8f, 0.95f);
    }

    private void initBurstParticles(String tier) {
        burstParticles.clear();
        int count = switch (tier) {
            case "LEGEND" -> 130;
            case "EPIC"   -> 78;
            case "RARE"   -> 48;
            default       -> 28;
        };
        int[] palette = switch (tier) {
            case "LEGEND" -> new int[]{0xFFFBEB, 0xFDE047, 0xF59E0B, 0xF472B6, 0x38BDF8, 0xC084FC, 0x4ADE80};
            case "EPIC"   -> new int[]{0xF5D0FE, 0xE879F9, 0xC084FC, 0xA855F7, 0xF472B6};
            case "RARE"   -> new int[]{0xE0F2FE, 0x38BDF8, 0x0EA5E9, 0x60A5FA, 0xA5F3FC};
            default       -> new int[]{0xF8FAFC, 0xCBD5E1, 0xFDE68A, 0xE2E8F0};
        };

        for (int i = 0; i < count; i++) {
            // 상자 입구에서 부채꼴 위로 솟구치는 60fps 분수 물리 벡터
            double angle = -Math.PI / 2.0 + (rng.nextDouble() - 0.5) * (tier.equals("LEGEND") ? 2.55 : 2.15);
            float speed = (float) (150.0 + rng.nextDouble() * (tier.equals("LEGEND") ? 360.0 : 250.0));
            float vx = (float) (Math.cos(angle) * speed);
            float vy = (float) (Math.sin(angle) * speed) - 65f;
            float grav = 380f + rng.nextFloat() * 260f;
            int sz = (tier.equals("LEGEND") && i % 4 == 0) ? 5 : (2 + rng.nextInt(3));
            int col = palette[rng.nextInt(palette.length)];
            float delay = rng.nextFloat() * 240f;
            float life = 950f + rng.nextFloat() * 900f;
            boolean petal = (i % 5 == 0);
            burstParticles.add(new BurstParticle(vx, vy, grav, sz, col, delay, life, petal));
        }
    }

    private void drawFullTex(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0f, 0.0f, w, h, 256, 256, 256, 256);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        // 깊이감을 살리는 은은한 다크 로얄 비네팅
        g.fillGradient(0, 0, this.width, this.height, 0x44080416, 0x7A080416);

        // 60fps 흩날리는 벚꽃잎 & 황금 별빛 파티클
        long t = Util.getMillis() - openMs;
        for (int i = 0; i < 36; i++) {
            int seed = i * 97 + 19;
            float speed = 0.018f + (i % 5) * 0.006f;
            int px = (int) ((seed * 41 + t * speed * 1.18f + Math.sin(t * 0.0022 + i) * 18) % (this.width + 40)) - 20;
            int py = (int) ((seed * 29 + t * speed * 0.88f) % (this.height + 30)) - 15;
            boolean isPetal = (i % 2 == 0);
            int alpha = 115 + (int) (Math.sin(t * 0.0045 + i) * 75);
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
            case CHEST_ANIM -> renderChestBurstAnim(g, mouseX, mouseY);
            case LEGEND_CUTIN -> renderLegendCutin(g, mouseX, mouseY);
            case SUMMARY -> renderSummary(g, mouseX, mouseY);
        }

        // 토스트 알림 배너
        long now = Util.getMillis();
        if (!toastMsg.isEmpty() && now < toastUntilMs) {
            int tw = Math.max(220, this.font.width(toastMsg) + 38);
            int tx = (this.width - tw) / 2;
            int ty = this.height - 46;
            g.fill(tx - 2, ty - 2, tx + tw + 2, ty + 24, 0xCC000000);
            g.fillGradient(tx, ty, tx + tw, ty + 22, 0xF02B1B4D, 0xF0150E2A);
            drawBorder(g, tx, ty, tw, 22, 0xFFF59E0B);
            g.centeredText(this.font, "§e✦ §f" + toastMsg, this.width / 2, ty + 7, 0xFFFFFFFF);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    // ==================== 1. 로비 (초고화질 배너 아트 + 소환 버튼) ====================
    private void renderLobby(GuiGraphicsExtractor g, int mx, int my) {
        // 상단 글래스 헤더 바
        g.fillGradient(0, 0, this.width, 36, 0xD8120926, 0xA8120926);
        g.fill(0, 35, this.width, 36, 0xCCEAB308);
        g.text(this.font, "§6§l✦ 귤빛마을 프리미엄 보물 소환", 14, 14, 0xFFFFFFFF, true);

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

        // 중앙 메인 스테이지
        int panelW = Math.min(476, this.width - 32);
        int panelH = Math.min(262, this.height - 102);
        int px = (this.width - panelW) / 2;
        int py = 45;

        boolean isCash = "cash".equals(banner);
        int frameAccent = isCash ? 0xFFE879F9 : 0xFFFBBF24;
        g.fill(px - 4, py - 4, px + panelW + 4, py + panelH + 4, 0x66000000);
        drawBorder(g, px - 1, py - 1, panelW + 2, panelH + 2, frameAccent);
        g.fill(px, py, px + panelW, py + panelH, 0xE6140D26);

        // 상단 배너 탭 2개
        int tabW = (panelW - 18) / 2;
        int tabY = py + 7;
        drawGlossyButton(g, px + 6, tabY, tabW, 22,
                !isCash ? "§6§l✦ 소지금 소환 §e(플라이·펫·강화)" : "§7소지금 소환 (플라이·펫·강화)",
                !isCash ? 0xFF854D0E : 0xFF23183A,
                !isCash ? 0xFF422006 : 0xFF160E26,
                !isCash ? 0xFFFDE047 : 0xFF6B5B95,
                mx, my, () -> {
                    banner = "gold"; showRates = false; showExchange = false;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.15f);
                });

        drawGlossyButton(g, px + 12 + tabW, tabY, tabW, 22,
                isCash ? "§d§l✦ 캐시 프리미엄 소환 §f(신화곡괭이·플라이)" : "§7캐시 프리미엄 소환 (신화곡괭이·플라이)",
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
            // 초고화질 배너 풀 렌더링
            Identifier bannerTex = isCash ? TEX_BANNER_CASH : TEX_BANNER_GOLD;
            drawFullTex(g, bannerTex, bodyX, bodyY, bodyW, bodyH);
            drawBorder(g, bodyX, bodyY, bodyW, bodyH, isCash ? 0xCCF0ABFC : 0xCCFDE047);

            // 상단 배너 타이틀 리본
            g.fillGradient(bodyX + 1, bodyY + 1, bodyX + bodyW - 1, bodyY + 35, 0xD80D071B, 0x100D071B);
            String title = isCash ? "§d§l✦ 천상의 신화 곡괭이 & 플라이 소환 ✦" : "§6§l✦ 귤빛 보물상자 · 플라이 & 펫 소환 ✦";
            String sub = isCash
                    ? "§f신화 귤빛 별빛 곡괭이 · §e천상 플라이 30분 · 성좌 자수정 곡괭이 · 한정 칭호"
                    : "§f뽑기 전용 §b플라이 이용권(30초~30분) §f· 귀여운 펫 5종 · 전설 강화 보호권";
            g.centeredText(this.font, title, bodyX + bodyW / 2, bodyY + 6, 0xFFFFFFFF);
            g.centeredText(this.font, sub, bodyX + bodyW / 2, bodyY + 19, 0xFFE5E7EB);

            // 하단 확률 & 보조 버튼 바
            int barH = 44;
            int barY = bodyY + bodyH - barH;
            g.fillGradient(bodyX + 1, barY - 14, bodyX + bodyW - 1, bodyY + bodyH - 1, 0x000D071B, 0xEE0D071B);

            String rateLine = isCash
                    ? "§7확률  §f일반 65%  §8|  §b희귀 29%  §8|  §d영웅 5.8%  §8|  §6§l전설 0.2%"
                    : "§7확률  §f일반 70%  §8|  §b희귀 25%  §8|  §d영웅 4.9%  §8|  §6§l전설 0.1%";
            g.centeredText(this.font, rateLine, bodyX + bodyW / 2, barY + 2, 0xFFFFFFFF);

            int btnY = barY + 16;
            int subBtnW = Math.min(130, (bodyW - 24) / 3);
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
            drawGlossyButton(g, sx + (subBtnW + 6) * 2, btnY, subBtnW, 20, "§b✨ 내 플라이 확인", 0xFF155E75, 0xFF083344, 0xFF38BDF8, mx, my, () -> {
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.25f);
                this.onClose();
                GyulbitGachaMod.sendServerCommand("플라이 상태");
            });
        }

        // 하단 메인 소환 버튼 2개
        int botY = py + panelH + 10;
        int bW = Math.min(206, (panelW - 14) / 2);
        int bx1 = this.width / 2 - bW - 7;
        int bx2 = this.width / 2 + 7;

        String cost1 = isCash ? "§b500 캐시" : "§e10,000원";
        String cost10 = isCash ? "§b4,500 캐시 §a(-10%)" : "§e95,000원 §a(-5%)";

        drawGlossyButton(g, bx1, botY, bW, 34, "§f§l1회 상자 열기  " + cost1,
                0xFF3730A3, 0xFF1E1B4B, 0xFF818CF8, mx, my, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.0f);
                    GyulbitGachaMod.sendServerCommand("뽑기실행 " + banner + " 1");
                });
        drawGlossyButton(g, bx2, botY, bW, 34, "§6§l✦ 10회 대방출  " + cost10,
                0xFFB45309, 0xFF78350F, 0xFFFDE047, mx, my, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.2f);
                    GyulbitGachaMod.sendServerCommand("뽑기실행 " + banner + " 10");
                });
    }

    private void renderRatesOverlay(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my, boolean isCash) {
        g.fill(x, y, x + w, y + h, 0xEE150E2A);
        drawBorder(g, x, y, w, h, 0xFF8B5CF6);
        g.centeredText(this.font, isCash ? "§d§l[캐시 프리미엄 소환 상세 확률표]" : "§6§l[소지금 보물 소환 상세 확률표]", x + w / 2, y + 8, 0xFFFFFFFF);
        if (!isCash) {
            g.text(this.font, "§6[전설 0.1%] §f천상 플라이(30분) · 알레이/앵무새 펫 · 전설 보호권 · [성좌] 칭호", x + 10, y + 30, 0xFFFFFFFF, false);
            g.text(this.font, "§d[영웅 4.9%] §f황금 플라이(10분) · 여우/고양이 펫 · 고급 보호권 · 2배 버프권", x + 10, y + 48, 0xFFFFFFFF, false);
            g.text(this.font, "§b[희귀 25%] §f은빛 플라이(3분) · 늑대 펫 · 강화+10% 주문서 · 채광·농사 가속권", x + 10, y + 66, 0xFFFFFFFF, false);
            g.text(this.font, "§7[일반 70%] §f하늘깃털 플라이(30초) · 경험치병24 · 황금당근16 · 페이백 3,500원", x + 10, y + 84, 0xFFFFFFFF, false);
            g.text(this.font, "§b* 플라이는 오직 뽑기 전용! (내 건물·내 섬·주세/일세 농장 구역에서만 비행)", x + 10, y + 108, 0xFF7DD3FC, false);
        } else {
            g.text(this.font, "§6[전설 0.2%] §f[신화] 귤빛 별빛 곡괭이 · 천상 플라이(30분) · [천상의 주인] 칭호", x + 10, y + 30, 0xFFFFFFFF, false);
            g.text(this.font, "§d[영웅 5.8%] §f[영웅] 성좌 자수정 곡괭이 · 황금 플라이(10분) · 전설 보호권 · 칭호", x + 10, y + 48, 0xFFFFFFFF, false);
            g.text(this.font, "§b[희귀 29%] §f은빛 플라이(3분) · 소환의 증표 8개 · 2배 버프권(30분) · 칭호", x + 10, y + 66, 0xFFFFFFFF, false);
            g.text(this.font, "§7[일반 65%] §f하늘깃털 플라이(30초) · 소환의 증표 3개 · 가속권 · 보너스 2.5만원", x + 10, y + 84, 0xFFFFFFFF, false);
            g.text(this.font, "§e* 신화·영웅 곡괭이는 내구도 무제한/최상급 인챈트 + 채굴 성급함 버프!", x + 10, y + 108, 0xFFFDE68A, false);
        }
        drawGlossyButton(g, x + w / 2 - 48, y + h - 28, 96, 20, "§f닫기", 0xFF475569, 0xFF1E293B, 0xFF94A3B8, mx, my, () -> showRates = false);
    }

    private void renderExchangeOverlay(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        g.fill(x, y, x + w, y + h, 0xEE150E2A);
        drawBorder(g, x, y, w, h, 0xFFE879F9);
        g.centeredText(this.font, "§d§l★ 소환의 증표 천장 교환소 §7(보유: §d" + GyulbitGachaMod.playerTokens + "개§7)", x + w / 2, y + 8, 0xFFFFFFFF);
        int bw = (w - 24) / 2;
        drawGlossyButton(g, x + 8, y + 30, bw, 28, "§6[신화] 귤빛 별빛 곡괭이 §7(증표 120)", 0xFFB45309, 0xFF78350F, 0xFFFDE047, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 mythic_pickaxe"));
        drawGlossyButton(g, x + 16 + bw, y + 30, bw, 28, "§d[영웅] 성좌 자수정 곡괭이 §7(증표 70)", 0xFF7E22CE, 0xFF3B0764, 0xFFE879F9, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 amethyst_pickaxe"));
        drawGlossyButton(g, x + 8, y + 66, bw, 28, "§b천상의 플라이권 (30분) §7(증표 50)", 0xFF0369A1, 0xFF0C4A6E, 0xFF38BDF8, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 fly_30m"));
        drawGlossyButton(g, x + 16 + bw, y + 66, bw, 28, "§e알레이 펫 확정 해금 §7(증표 80)", 0xFF15803D, 0xFF14532D, 0xFF4ADE80, mx, my,
                () -> GyulbitGachaMod.sendServerCommand("뽑기교환 allay"));

        g.centeredText(this.font, "§7* 뽑기 1회당 소환의 증표 +1 적립! 천장으로 확정 획득 가능!", x + w / 2, y + 106, 0xFFD1D5DB);
        drawGlossyButton(g, x + w / 2 - 48, y + h - 28, 96, 20, "§f돌아가기", 0xFF475569, 0xFF1E293B, 0xFF94A3B8, mx, my, () -> showExchange = false);
    }

    // ==================== 2. 60fps+ 등급별 보물상자 폭발 & 아이템 우르르 분수 연출 ====================
    private void renderChestBurstAnim(GuiGraphicsExtractor g, int mx, int my) {
        long now = Util.getMillis();
        long dt = now - animStartMs;
        boolean isLegend = "LEGEND".equals(bestTier);
        boolean isEpic   = "EPIC".equals(bestTier);
        boolean isRare   = "RARE".equals(bestTier);

        // 현재 보여줄 상자 등급 (전설은 초반 650ms 동안 보라 상자로 페이크아웃 후 황금 각성!)
        String visualTier = bestTier;
        boolean legendAwakened = false;
        if (isLegend) {
            if (dt < 650L) {
                visualTier = "EPIC";
            } else {
                visualTier = "LEGEND";
                legendAwakened = true;
                if (!fakeoutSoundPlayed) {
                    fakeoutSoundPlayed = true;
                    GyulbitGachaMod.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.9f, 0.85f);
                    GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.55f);
                }
            }
        }

        int pCol = tierPrimaryColor(visualTier);
        int sCol = tierSecondaryColor(visualTier);

        // 화면 쉐이크 계산 (전설 각성 & 오픈 폭발 순간 강한 카메라 진동)
        int camX = 0, camY = 0;
        if (dt < openAtMs) {
            if (legendAwakened) {
                float inten = 4.5f + ((dt - 650f) / 1200f) * 6.5f;
                camX = (int) (Math.sin(dt * 0.085) * inten);
                camY = (int) (Math.cos(dt * 0.11) * inten * 0.7f);
            } else if (isEpic && dt > 500) {
                float inten = 2.2f + ((dt - 500f) / 850f) * 3.0f;
                camX = (int) (Math.sin(dt * 0.07) * inten);
            }
        } else {
            long bdt = dt - openAtMs;
            if (bdt < 380L) {
                float decay = 1f - (bdt / 380f);
                float amp = (isLegend ? 12f : isEpic ? 7f : isRare ? 4f : 2f) * decay;
                camX = (int) (Math.sin(bdt * 0.14) * amp);
                camY = (int) (Math.cos(bdt * 0.17) * amp);
            }
        }

        // 배경 어둡게 + 등급 오라 비네팅
        int bgDark = isLegend && legendAwakened ? 0xB806020F : (isEpic ? 0x99090418 : 0x77080514);
        g.fill(0, 0, this.width, this.height, bgDark);

        int chestCx = this.width / 2 + camX;
        int chestBaseCy = (dt < openAtMs) ? (this.height / 2 + 12) : (int) (this.height * 0.76f);
        if (dt >= openAtMs) {
            // 오픈 후 상자가 아래쪽 중앙 무대로 부드럽게 슬라이드 다운하며 아이템 쇼케이스 공간 확보
            float slideT = Math.min(1f, (dt - openAtMs) / 420f);
            float ease = 1f - (1f - slideT) * (1f - slideT) * (1f - slideT);
            chestBaseCy = (int) ((this.height / 2 + 12) * (1f - ease) + (this.height - 62) * ease);
        }
        int chestCy = chestBaseCy + camY;

        // 1) 상자 뒤 회전 마법진 / 광채 링 (등급별 개수·색·속도 완전 차별화!)
        drawMagicRings(g, chestCx, chestCy, dt, visualTier, dt >= openAtMs);

        if (dt < openAtMs) {
            // ==================== PHASE A: 상자 강림 & 진동·에너지 응축 ====================
            float p = (float) dt / (float) openAtMs;
            // 위에서 떨어지며 탄성 바운스 (0 ~ 280ms)
            float dropP = Math.min(1f, dt / 280f);
            float bounceY = (dropP < 1f) ? (float) (-140.0 * Math.pow(1.0 - dropP, 2.2)) : 0f;

            // 등급별 추가 모션 (일반: 가벼운 통통 / 희귀: 2단 점프 / 영웅: 공중 부양 / 전설: 고공 부양 + 격렬 진동)
            float liftY = 0f;
            float shakeX = 0f;
            float squashX = 1f;
            float squashY = 1f;
            if (isLegend && legendAwakened) {
                float ap = (dt - 650f) / (openAtMs - 650f);
                liftY = -26f * ap + (float) Math.sin(dt * 0.025) * 4f;
                shakeX = (float) Math.sin(dt * 0.095) * (3f + 9f * ap);
                squashX = 1f + (float) Math.sin(dt * 0.06) * 0.09f * ap;
                squashY = 1f - (float) Math.sin(dt * 0.06) * 0.09f * ap;
            } else if (isEpic) {
                liftY = -14f * p;
                shakeX = (float) Math.sin(dt * 0.075) * (2f + 6f * p);
                squashX = 1f + (float) Math.sin(dt * 0.05) * 0.06f * p;
                squashY = 1f - (float) Math.sin(dt * 0.05) * 0.06f * p;
            } else if (isRare) {
                liftY = (float) -Math.abs(Math.sin(p * Math.PI * 2.0)) * 18f;
                shakeX = (float) Math.sin(dt * 0.055) * (1.5f + 4f * p);
            } else {
                liftY = (float) -Math.abs(Math.sin(p * Math.PI)) * 10f;
                shakeX = (float) Math.sin(dt * 0.045) * (1f + 2.5f * p);
            }

            // 흡입 에너지 파티클 (바깥에서 상자 중심으로 빨려 들어감)
            int suckCnt = isLegend && legendAwakened ? 44 : (isEpic ? 28 : (isRare ? 18 : 10));
            for (int i = 0; i < suckCnt; i++) {
                float prog = ((dt * 0.0014f + i / (float) suckCnt) % 1f);
                float dist = (1f - prog) * (isLegend ? 165f : 115f);
                double ang = i * 2.39996 + dt * (isLegend ? 0.005 : 0.003);
                int sx = (int) (chestCx + Math.cos(ang) * dist);
                int sy = (int) (chestCy + liftY + Math.sin(ang) * dist * 0.72);
                int al = (int) (Math.sin(prog * Math.PI) * 230);
                int col = (al << 24) | ((isLegend && i % 3 == 0) ? 0xF472B6 : pCol);
                g.fill(sx - 1, sy - 1, sx + 2, sy + 2, col);
            }

            int baseSz = isLegend && legendAwakened ? 156 : 138;
            int cw = (int) (baseSz * squashX);
            int ch = (int) (baseSz * squashY);
            int dx = (int) (chestCx + shakeX - cw / 2f);
            int dy = (int) (chestCy + bounceY + liftY - ch / 2f);

            // 상자 뒤 강렬한 오라 글로우
            int glowA = (int) (75 + p * 135);
            g.fill(dx - 10, dy - 10, dx + cw + 10, dy + ch + 10, ((glowA / 3) << 24) | sCol);
            drawFullTex(g, chestClosedTex(visualTier), dx, dy, cw, ch);

            // 전설 페이크아웃 각성 순간 (650ms ~ 950ms) 번개 섬광!
            if (isLegend && dt >= 650L && dt < 980L) {
                float fp = 1f - (dt - 650f) / 330f;
                int fa = (int) (fp * 225);
                g.fill(0, 0, this.width, this.height, (fa << 24) | 0xFFFBEB);
                g.centeredText(this.font, "§6§l⚡ ✦ 전설의 기운이 깨어난다!! ✦ ⚡", this.width / 2, chestCy - 92, 0xFFFDE047);
            } else {
                String msg = switch (visualTier) {
                    case "LEGEND" -> "§6§l★★★★★ 황금 보물상자 공명 중... ★★★★★";
                    case "EPIC"   -> "§d§l✦ 보랏빛 마력이 응축되고 있습니다... ✦";
                    case "RARE"   -> "§b§l✧ 푸른 보물상자가 열리려 합니다... ✧";
                    default       -> "§f보물상자를 여는 중...";
                };
                g.centeredText(this.font, msg, this.width / 2, chestCy + 84, 0xFFFFFFFF);
            }
        } else {
            // ==================== PHASE B: 쾅!! 상자 폭발 & 아이템 우르르 분수!! ====================
            long bdt = dt - openAtMs;
            if (!burstSoundPlayed) {
                burstSoundPlayed = true;
                if (isLegend) {
                    GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.95f, 1.0f);
                    GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.85f, 0.8f);
                } else if (isEpic) {
                    GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.85f, 1.15f);
                    GyulbitGachaMod.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8f, 1.2f);
                } else if (isRare) {
                    GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.35f);
                } else {
                    GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.75f, 1.1f);
                }
            }

            // 1) 상자에서 하늘로 치솟는 거대 빛기둥
            if (bdt < 1300L) {
                float beamA = Math.max(0f, 1f - bdt / 1300f);
                int bw = (int) ((isLegend ? 150 : isEpic ? 100 : isRare ? 70 : 44) * (0.6f + 0.5f * beamA));
                int al = (int) (beamA * (isLegend ? 170 : 120));
                g.fillGradient(chestCx - bw / 2, 0, chestCx + bw / 2, chestCy, (al << 24) | pCol, 0x00000000);
                g.fillGradient(chestCx - bw / 4, 0, chestCx + bw / 4, chestCy, (Math.min(255, al + 50) << 24) | 0xFFFFFF, 0x00000000);
            }

            // 2) 열린 보물상자 렌더링 (오픈 순간 탄성 팽창!)
            float popScale = (bdt < 260L) ? (1.28f - 0.28f * (bdt / 260f)) : 1.0f;
            float shrinkScale = Math.max(0.68f, 1.0f - (bdt / 600f) * 0.32f);
            int oSz = (int) (142 * popScale * shrinkScale);
            drawFullTex(g, chestOpenTex(bestTier), chestCx - oSz / 2, chestCy - oSz / 2, oSz, oSz);

            // 3) 확산하는 충격파 링 (일반 1겹, 희귀 2겹, 영웅 2겹, 전설 3겹 무지개!)
            int ringCount = isLegend ? 3 : (isEpic || isRare ? 2 : 1);
            for (int r = 0; r < ringCount; r++) {
                long rdt = bdt - r * 95L;
                if (rdt > 0 && rdt < 750L) {
                    float rp = rdt / 750f;
                    float rad = 24f + rp * (isLegend ? 280f : 195f);
                    int al = (int) ((1f - rp) * 210);
                    int rCol = (isLegend && r == 1) ? 0xF472B6 : ((isLegend && r == 2) ? 0x38BDF8 : pCol);
                    drawCircleOutline(g, chestCx, chestCy - 10, rad, (al << 24) | rCol, 48);
                }
            }

            // 4) 상자에서 우르르 터져 나오는 60fps 분수 파티클!
            for (BurstParticle bp : burstParticles) {
                float pt = bdt - bp.delayMs;
                if (pt <= 0f || pt > bp.lifeMs) continue;
                float sec = pt / 1000f;
                float px = chestCx + bp.vx * sec;
                float py = (chestCy - 16) + bp.vy * sec + 0.5f * bp.gravity * sec * sec;
                float alphaF = Math.max(0f, 1f - (pt / bp.lifeMs));
                int al = (int) (alphaF * 245);
                int col = (al << 24) | bp.rgb;
                int ix = (int) px;
                int iy = (int) py;
                if (bp.isPetal) {
                    g.fill(ix, iy, ix + bp.size + 1, iy + bp.size - 1, col);
                    g.fill(ix + 1, iy + bp.size - 1, ix + bp.size, iy + bp.size + 1, col);
                } else {
                    g.fill(ix, iy, ix + bp.size, iy + bp.size, col);
                }
            }

            // 5) ★ 핵심!! 상자 안에서 뽑기 아이템들이 우르르 포물선으로 튀어나와 그리드에 착지!! ★
            int count = results.size();
            int cols = (count == 1) ? 1 : 5;
            int rows = (count == 1) ? 1 : 2;
            int cardW = (count == 1) ? 104 : Math.min(82, (this.width - 56) / 5 - 8);
            int cardH = (count == 1) ? 148 : Math.min(112, (this.height - 130) / 2 - 6);
            int gapX = 10, gapY = 8;
            int totalW = cols * cardW + (cols - 1) * gapX;
            int totalH = rows * cardH + (rows - 1) * gapY;
            int startX = (this.width - totalW) / 2;
            int startY = Math.max(28, (this.height - totalH) / 2 - 36);

            long launchStep = (count == 1) ? 0L : 65L; // 65ms 간격으로 다다다다닥 우르르 발사!
            long flightDur = 620L;
            boolean allLanded = true;

            for (int i = 0; i < count; i++) {
                long launchAt = i * launchStep;
                if (bdt < launchAt) {
                    allLanded = false;
                    continue;
                }
                if (!itemPopSoundPlayed.get(i)) {
                    itemPopSoundPlayed.set(i, true);
                    GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_STEP, 0.45f, 1.0f + i * 0.06f);
                }

                int row = i / cols;
                int colIdx = i % cols;
                float targetCx = startX + colIdx * (cardW + gapX) + cardW / 2f;
                float targetCy = startY + row * (cardH + gapY) + cardH / 2f;
                float originCx = chestCx;
                float originCy = chestCy - 18f;

                float fp = Math.min(1f, (bdt - launchAt) / (float) flightDur);
                if (fp < 1f) allLanded = false;

                // Cubic Ease-Out + 높은 포물선 아크 (상자에서 하늘로 솟구쳤다 꽂힘!)
                float ease = 1f - (1f - fp) * (1f - fp) * (1f - fp);
                float arcHeight = (count == 1) ? 135f : (95f + (i % 3) * 28f);
                float curCx = originCx + (targetCx - originCx) * ease;
                float curCy = originCy + (targetCy - originCy) * ease - (float) (Math.sin(fp * Math.PI) * arcHeight);

                // 크기 탄성 확대 (0.18x → 1.12x → 1.0x)
                float sc = (fp < 0.78f)
                        ? (0.18f + (fp / 0.78f) * 0.94f)
                        : (1.12f - ((fp - 0.78f) / 0.22f) * 0.12f);

                GyulbitGachaMod.PullItem item = results.get(i);
                int itemRgb = tierPrimaryColor(item.tier());

                // 비행 중 등급별 꼬리 잔상 트레일 (4단계 잔상!)
                if (fp < 0.96f) {
                    for (int tr = 1; tr <= 4; tr++) {
                        float tfp = Math.max(0f, fp - tr * 0.045f);
                        float te = 1f - (1f - tfp) * (1f - tfp) * (1f - tfp);
                        int tx = (int) (originCx + (targetCx - originCx) * te);
                        int ty = (int) (originCy + (targetCy - originCy) * te - Math.sin(tfp * Math.PI) * arcHeight);
                        int tal = (5 - tr) * 38;
                        int tsz = Math.max(3, (6 - tr) * 2);
                        g.fill(tx - tsz, ty - tsz, tx + tsz, ty + tsz, (tal << 24) | itemRgb);
                    }
                }

                int dw = Math.max(8, (int) (cardW * sc));
                int dh = Math.max(12, (int) (cardH * sc));
                int dx = (int) (curCx - dw / 2f);
                int dy = (int) (curCy - dh / 2f);

                drawCardFront(g, item, dx, dy, dw, dh, fp >= 0.72f);

                // 착지 순간 스파크 + 등급별 사운드!
                if (fp >= 1f && !itemLandSoundPlayed.get(i)) {
                    itemLandSoundPlayed.set(i, true);
                    if ("LEGEND".equals(item.tier())) {
                        GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.85f, 1.15f);
                    } else if ("EPIC".equals(item.tier())) {
                        GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.6f, 1.4f);
                    } else if ("RARE".equals(item.tier())) {
                        GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.55f, 1.3f);
                    }
                }
                long landDt = (bdt - launchAt) - flightDur;
                if (landDt >= 0 && landDt < 260L) {
                    int flashA = (int) ((1f - landDt / 260f) * 170);
                    g.fill(dx - 3, dy - 3, dx + dw + 3, dy + dh + 3, (flashA << 24) | itemRgb);
                }
            }

            // 오픈 직후 전체 화면 플래시 페이드아웃
            long flashDur = isLegend ? 520L : (isEpic ? 360L : 240L);
            if (bdt < flashDur) {
                int fa = (int) ((1f - bdt / (float) flashDur) * (isLegend ? 235 : 165));
                int fCol = isLegend ? 0xFFFBEB : pCol;
                g.fill(0, 0, this.width, this.height, (fa << 24) | fCol);
            }

            // 모든 아이템 착지 후 0.75초 뒤 자동으로 컷인 또는 요약 보드 전환
            long finishAt = (count - 1) * launchStep + flightDur + 750L;
            if (allLanded && bdt >= finishAt) {
                finishChestAnim();
                return;
            }
        }

        // 우측 상단 건너뛰기 버튼
        drawGlossyButton(g, this.width - 96, 12, 82, 22, "§f건너뛰기 ▸", 0xFF475569, 0xFF1E293B, 0xFFFBBF24, mx, my, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.15f);
            finishChestAnim();
        });
    }

    private void finishChestAnim() {
        if (!legendQueue.isEmpty()) {
            startNextLegendCutin();
        } else {
            state = State.SUMMARY;
            stateStartMs = Util.getMillis();
        }
    }

    private void drawMagicRings(GuiGraphicsExtractor g, int cx, int cy, long dt, String tier, boolean opened) {
        int rings = switch (tier) {
            case "LEGEND" -> 3;
            case "EPIC"   -> 2;
            case "RARE"   -> 1;
            default       -> 0;
        };
        if (rings == 0) return;

        int pCol = tierPrimaryColor(tier);
        int sCol = tierSecondaryColor(tier);
        float mult = opened ? 0.75f : 1.0f;

        for (int r = 0; r < rings; r++) {
            float rad = (76f + r * 32f) * mult;
            double rot = dt * (r % 2 == 0 ? 0.0022 : -0.0018) * (tier.equals("LEGEND") ? 1.45 : 1.0);
            int segs = 28 + r * 8;
            int col = (r == 0) ? pCol : ((tier.equals("LEGEND") && r == 2) ? 0xF472B6 : sCol);
            int alpha = opened ? 110 : 185;
            int argb = (alpha << 24) | col;

            for (int i = 0; i < segs; i++) {
                double a = rot + (i * Math.PI * 2.0 / segs);
                int x = (int) (cx + Math.cos(a) * rad);
                int y = (int) (cy + Math.sin(a) * rad * 0.62); // 원근 타원 마법진
                int sz = (i % 4 == 0) ? 3 : 2;
                g.fill(x, y, x + sz, y + sz, argb);
            }
        }
    }

    private void drawCircleOutline(GuiGraphicsExtractor g, int cx, int cy, float rad, int argb, int segs) {
        for (int i = 0; i < segs; i++) {
            double a = i * Math.PI * 2.0 / segs;
            int x = (int) (cx + Math.cos(a) * rad);
            int y = (int) (cy + Math.sin(a) * rad);
            g.fill(x - 1, y - 1, x + 2, y + 2, argb);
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
        GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.95f, 1.05f);
    }

    // ==================== 3. 전설 전용 풀스크린 초신성 컷인 ====================
    private void renderLegendCutin(GuiGraphicsExtractor g, int mx, int my) {
        if (currentLegendIdx < 0 || currentLegendIdx >= results.size()) {
            state = State.SUMMARY;
            return;
        }
        GyulbitGachaMod.PullItem item = results.get(currentLegendIdx);
        long dt = Util.getMillis() - cutinStartMs;

        drawFullTex(g, TEX_CUTIN_BG, 0, 0, this.width, this.height);

        // 초반 황금빛 초신성 섬광
        if (dt < 550) {
            int flashA = (int) ((1f - dt / 550f) * 235);
            g.fill(0, 0, this.width, this.height, (flashA << 24) | 0xFFFBEB);
        }

        // 중앙 대형 전설 카드 (탄성 줌인 바운스)
        float t = Math.min(1f, dt / 360f);
        float scale = 0.55f + 0.45f * (1f - (1f - t) * (1f - t) * (1f - t));
        int cw = (int) (116 * scale);
        int ch = (int) (172 * scale);
        int cx = (this.width - cw) / 2;
        int cy = (this.height - ch) / 2 - 22;

        int pulse = 150 + (int) (Math.sin(dt * 0.01) * 70);
        g.fill(cx - 6, cy - 6, cx + cw + 6, cy + ch + 6, (pulse << 24) | 0xFDE047);
        drawCardFront(g, item, cx, cy, cw, ch, true);

        g.centeredText(this.font, "§6§l★★★★★   LEGENDARY   ★★★★★", this.width / 2, cy - 20, 0xFFFDE047);

        // 하단 타자기 대사 박스
        int boxW = Math.min(390, this.width - 40);
        int boxX = (this.width - boxW) / 2;
        int boxY = cy + ch + 14;
        g.fillGradient(boxX, boxY, boxX + boxW, boxY + 50, 0xE6180C2E, 0xE60B0617);
        drawBorder(g, boxX, boxY, boxW, 50, 0xFFFBBF24);

        String badge = item.isNew() ? "§e§l[NEW!] " : "§7[중복 환급] ";
        g.centeredText(this.font, badge + "§6§l" + item.name(), this.width / 2, boxY + 8, 0xFFFFFFFF);

        String fullQuote = item.quote();
        int chars = Math.min(fullQuote.length(), (int) (dt / 30L));
        String shownQuote = "§f\"" + fullQuote.substring(0, chars) + "\"";
        g.centeredText(this.font, shownQuote, this.width / 2, boxY + 26, 0xFFFDE68A);

        drawGlossyButton(g, this.width - 96, 12, 82, 22, "§f건너뛰기 ▸", 0xFF475569, 0xFF1E293B, 0xFFFBBF24, mx, my, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.1f);
            if (!legendQueue.isEmpty()) startNextLegendCutin();
            else { state = State.SUMMARY; stateStartMs = Util.getMillis(); }
        });

        if (dt > 550) {
            hits.add(new HitRect(0, 42, this.width, this.height - 42, () -> {
                if (!legendQueue.isEmpty()) {
                    startNextLegendCutin();
                } else {
                    state = State.SUMMARY;
                    stateStartMs = Util.getMillis();
                    GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.2f);
                }
            }));
        }
    }

    // ==================== 4. 최종 5x2 결과 보드 (호버 확대 + 상세 툴팁) ====================
    private void renderSummary(GuiGraphicsExtractor g, int mx, int my) {
        g.centeredText(this.font, "§6§l✦ 보물상자 소환 최종 결과 ✦", this.width / 2, 14, 0xFFFFFFFF);

        int count = results.size();
        int cols = (count == 1) ? 1 : 5;
        int rows = (count == 1) ? 1 : 2;
        int cardW = (count == 1) ? 108 : Math.min(84, (this.width - 56) / 5 - 8);
        int cardH = (count == 1) ? 158 : Math.min(118, (this.height - 102) / 2 - 8);
        int gapX = 10;
        int gapY = 10;

        int totalW = cols * cardW + (cols - 1) * gapX;
        int totalH = rows * cardH + (rows - 1) * gapY;
        int startX = (this.width - totalW) / 2;
        int startY = (this.height - totalH) / 2 - 12;

        GyulbitGachaMod.PullItem hoveredItem = null;

        for (int i = 0; i < count; i++) {
            int r = i / cols;
            int c = i % cols;
            int cx = startX + c * (cardW + gapX);
            int cy = startY + r * (cardH + gapY);
            GyulbitGachaMod.PullItem item = results.get(i);
            boolean hover = mx >= cx && mx <= cx + cardW && my >= cy && my <= cy + cardH;
            int lift = hover ? -5 : 0;
            if (hover) hoveredItem = item;

            drawCardFront(g, item, cx, cy + lift, cardW, cardH, true);

            if (item.isNew()) {
                g.fill(cx + cardW - 28, cy + lift + 4, cx + cardW - 4, cy + lift + 15, 0xFFE11D48);
                g.centeredText(this.font, "§f§lNEW", cx + cardW - 16, cy + lift + 6, 0xFFFFFFFF);
            } else {
                g.fill(cx + cardW - 28, cy + lift + 4, cx + cardW - 4, cy + lift + 15, 0xCC334155);
                g.centeredText(this.font, "§7중복", cx + cardW - 16, cy + lift + 6, 0xFFFFFFFF);
            }
        }

        // 호버된 카드의 상세 대사 한 줄 표시
        if (hoveredItem != null) {
            String tip = "§e✦ " + hoveredItem.name() + " §7— §f\"" + hoveredItem.quote() + "\"";
            g.centeredText(this.font, tip, this.width / 2, startY - 14, 0xFFFFFFFF);
        }

        int btnY = startY + totalH + 12;
        int bW = 122;
        drawGlossyButton(g, this.width / 2 - bW - 6, btnY, bW, 26, "§f§l확인 (로비로)",
                0xFF334155, 0xFF1E293B, 0xFF94A3B8, mx, my, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.0f);
                    state = State.LOBBY;
                });
        drawGlossyButton(g, this.width / 2 + 6, btnY, bW, 26, "§6§l✦ " + count + "회 다시 열기",
                0xFFB45309, 0xFF78350F, 0xFFFDE047, mx, my, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.2f);
                    GyulbitGachaMod.sendServerCommand("뽑기실행 " + banner + " " + count);
                });
    }

    // ==================== 카드 앞면 렌더링 ====================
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

        if ("LEGEND".equals(item.tier()) && drawText) {
            int pulse = 135 + (int) (Math.sin((Util.getMillis() - openMs) * 0.009) * 65);
            g.fill(x - 2, y - 2, x + w + 2, y + h + 2, (pulse << 24) | 0xFBBF24);
        } else if ("EPIC".equals(item.tier()) && drawText) {
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x99C084FC);
        }

        drawFullTex(g, frameTex, x, y, w, h);
        if (!drawText || w < 52) return;

        g.fill(x + 6, y + 6, x + w - 6, y + 18, 0x990A0618);
        g.centeredText(this.font, stars, x + w / 2, y + 8, 0xFFFFFFFF);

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

    private void drawGlossyButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label,
                                  int topCol, int botCol, int borderCol, int mx, int my, Runnable onClick) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int tCol = hover ? brighten(topCol, 28) : topCol;
        int bCol = hover ? brighten(botCol, 22) : botCol;
        int brd = hover ? 0xFFFFFFFF : borderCol;

        g.fill(x, y + 2, x + w, y + h + 2, 0x66000000);
        g.fillGradient(x, y, x + w, y + h, tCol, bCol);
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
