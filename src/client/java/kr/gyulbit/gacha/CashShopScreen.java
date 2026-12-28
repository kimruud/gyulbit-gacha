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

/**
 * 귤빛마을 프리미엄 캐시 부티크 상점 (60fps+ 풀 애니메이션)
 * - 뽑기가 아닌 직구매 전용 럭셔리 부티크 UI
 * - 4개 카테고리 탭(슬라이딩 인디케이터 + 카드 스태거 등장)
 * - 카드 호버 부양 + 대각선 광택 스위프 + 우측 3D풍 쇼케이스 페데스탈(부유 + 이중 회전 오라 링)
 * - 2단계 오클릭 방지 구매 버튼 + 구매 성공 시 90파티클 황금/다이아 축하 폭죽 & 충격파 링
 * - 닉네임 8색 팔레트 즉시 적용 / 오라·현질러 칭호 즉시 ON·OFF
 */
public class CashShopScreen extends Screen {
    private static final Identifier TEX_BG = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/bg_cashshop.png");
    private static final Identifier TEX_BANNER = Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/banner_cashshop.png");

    private enum Category {
        FARM("🌾 로열 농사", 0xFFF59E0B, 0xFF78350F),
        WEAPON("⚔ 전설 무기", 0xFFF43F5E, 0xFF881337),
        COSMETIC("👑 치장·꾸미기", 0xFFC084FC, 0xFF581C87),
        UTILITY("📦 편의·이용권", 0xFF38BDF8, 0xFF0C4A6E);

        final String label;
        final int accent;
        final int dark;

        Category(String label, int accent, int dark) {
            this.label = label;
            this.accent = accent;
            this.dark = dark;
        }
    }

    private record ShopProduct(
            String key,
            Category cat,
            String iconGlyph,
            String name,
            String tag,
            long price,
            int accentCol,
            int bgTop,
            int bgBot,
            String subtitle,
            String[] perks
    ) {}

    private record ColorSwatch(String id, String name, int rgb, String chatCode) {}

    private static final List<ColorSwatch> NICK_COLORS = List.of(
            new ColorSwatch("gold", "황금빛", 0xFFFFAA00, "§6"),
            new ColorSwatch("pink", "벚꽃 핑크", 0xFFFF77CC, "§d"),
            new ColorSwatch("aqua", "하늘 민트", 0xFF55FFFF, "§b"),
            new ColorSwatch("purple", "라벤더", 0xFFAA55FF, "§5"),
            new ColorSwatch("red", "코랄 레드", 0xFFFF5555, "§c"),
            new ColorSwatch("green", "에메랄드", 0xFF55FF55, "§a"),
            new ColorSwatch("yellow", "레몬 옐로", 0xFFFFFF55, "§e"),
            new ColorSwatch("reset", "기본색", 0xFFE2E8F0, "§f")
    );

    private static final List<ShopProduct> PRODUCTS = List.of(
            // [1] 로열 농사
            new ShopProduct(
                    "rcomb", Category.FARM, "🚜",
                    "로열 메가 콤바인", "3D 초대형", 10000,
                    0xFFFBBF24, 0xFF451A03, 0xFF1C0A02,
                    "일반 대형보다 4.2배 거대한 초대형 11×11 3D 콤바인",
                    new String[]{
                            "§6✦ §f일반 바닐라 + 커스텀 화분 작물 동시 11×11 수확",
                            "§e✦ §f초대용량 연료탱크 2,000 (기름통 주유 · 효율 2/초)",
                            "§a✦ §f바닥 우클릭 소환 탑승 / Shift+좌클릭 회수(연료 유지)"
                    }
            ),
            new ShopProduct(
                    "rseed", Category.FARM, "🌱",
                    "로열 메가 파종기", "3D 초대형", 10000,
                    0xFFE879F9, 0xFF4A044E, 0xFF1E0524,
                    "일반 경작지 + 커스텀 빈 화분 동시 11×11 자동 파종",
                    new String[]{
                            "§d✦ §f4.2배 초대형 3D 로열 파종기 탈것",
                            "§e✦ §f초대용량 연료탱크 2,000 (기름통 주유 · 효율 2/초)",
                            "§a✦ §f바닥 우클릭 소환 탑승 / Shift+좌클릭 회수(연료 유지)"
                    }
            ),
            new ShopProduct(
                    "sprinkler", Category.FARM, "💧",
                    "로열 스프링클러", "21×21 광역", 8000,
                    0xFF38BDF8, 0xFF082F49, 0xFF041422,
                    "전용 로열 3D 회전 모델 · 사방 10칸(21×21) 자동 급수",
                    new String[]{
                            "§b✦ §f물 급수 3배 + 커스텀 작물 성장 보너스 +30%",
                            "§e✦ §f최상급 ★★★ 황금 작물 확률 +2% 영구 보너스",
                            "§a✦ §f일반 바닐라 작물 성장 촉진 +18% 보너스 포함"
                    }
            ),

            // [2] 전설 무기
            new ShopProduct(
                    "darkspear", Category.WEAPON, "⚔",
                    "다크 스피어", "3D 스킬창", 15000,
                    0xFFFB7185, 0xFF4C0519, 0xFF1D020A,
                    "심연의 불꽃으로 벼려낸 3D 전설 스킬 창",
                    new String[]{
                            "§c✦ 좌클릭§7: 엄브럴 슬라이스 (4연타 암흑 참격)",
                            "§c✦ 우클릭§7: 릴렌틀리스 쓰러스트 (고속 관통 돌진)",
                            "§4✦ Shift+우클릭§7: 엄브럴 매서커 (광역 필살기)"
                    }
            ),
            new ShopProduct(
                    "soulsiphon", Category.WEAPON, "🪄",
                    "소울 사이펀", "3D 지팡이", 15000,
                    0xFFD946EF, 0xFF3B0764, 0xFF160429,
                    "심연의 마력과 화염 코어를 품은 3D 전설 지팡이",
                    new String[]{
                            "§d✦ 좌클릭 / 우클릭§7: 플럭스 볼트 콤보 & 특이점 폭발",
                            "§5✦ Shift+우 / 좌클릭§7: 차원 충전 & 수정 연쇄 폭발",
                            "§6✦ Q키§7: 베이퍼 배라지 (용암 코어 집중 포격)"
                    }
            ),

            // [3] 치장 · 꾸미기
            new ShopProduct(
                    "crown", Category.COSMETIC, "👑",
                    "로열 크리스탈 왕관", "3D 한정", 3000,
                    0xFFFDE047, 0xFF422006, 0xFF1A0D02,
                    "손에 들고 우클릭하면 머리에 착용되는 3D 황금 왕관",
                    new String[]{
                            "§e✦ §f캐시 부티크 한정 전용 3D 크리스탈 왕관 모델",
                            "§f✦ §f손에 들고 우클릭만으로 간편하게 즉시 착용",
                            "§b✦ §f마을 스폰·섬 어디서나 빛나는 로열 포인트"
                    }
            ),
            new ShopProduct(
                    "aura", Category.COSMETIC, "✨",
                    "귤빛 오라 링 이펙트", "영구 코스메틱", 4000,
                    0xFFC084FC, 0xFF3B0764, 0xFF150424,
                    "발밑에 황금빛·아쿠아 이중 원형 오라가 회전하는 이펙트",
                    new String[]{
                            "§d✦ §f1회 구매로 영구 소장 · 언제든 ON / OFF 전환",
                            "§e✦ §f황금빛과 아쿠아 빛이 어우러진 귤빛마을 한정 오라",
                            "§a✦ §f구매 후 이 화면에서 바로 켜고 끌 수 있어요!"
                    }
            ),
            new ShopProduct(
                    "nickcolor", Category.COSMETIC, "🎨",
                    "닉네임 색상 변경권", "영구 해금", 2500,
                    0xFFF472B6, 0xFF500724, 0xFF1F0410,
                    "채팅과 탭(TAB) 목록의 닉네임 색상을 7가지 색으로 변경",
                    new String[]{
                            "§d✦ §f1회 영구 해금으로 7가지 프리미엄 색상 무제한 전환",
                            "§b✦ §f황금·벚꽃·민트·라벤더·코랄·에메랄드·레몬 지원",
                            "§a✦ §f해금 후 이 화면 오른쪽 팔레트에서 원클릭 즉시 적용!"
                    }
            ),
            new ShopProduct(
                    "whale", Category.COSMETIC, "🏆",
                    "[👑현질러] 특별 칭호", "누적 5만 보상", 0,
                    0xFFF59E0B, 0xFF451A03, 0xFF1B0A02,
                    "누적 충전 50,000 캐시 달성 시 자동 해금되는 명예 칭호",
                    new String[]{
                            "§6✦ §f채팅과 탭(TAB) 목록 앞에 §6§l[👑현질러] §f칭호 표시",
                            "§e✦ §f별도 구매 불필요 · 누적 50,000 캐시 달성 시 자동 지급",
                            "§a✦ §f해금 후 이 화면에서 언제든 착용 / 해제 가능!"
                    }
            ),

            // [4] 편의 · 이용권
            new ShopProduct(
                    "vault2", Category.UTILITY, "📦",
                    "2번 개인 창고 즉시 해금", "54칸 영구", 3000,
                    0xFF34D399, 0xFF064E3B, 0xFF022019,
                    "인게임 100,000원 없이 2번 개인 창고(54칸)를 즉시 오픈",
                    new String[]{
                            "§a✦ §f구매 즉시 /창고 2 (54칸 대형 창고) 영구 해금",
                            "§7✦ §f어디서나 Shift+F 또는 /창고로 안전하게 보관",
                            "§e✦ §f이미 해금한 경우 중복 구매가 자동으로 차단됩니다"
                    }
            ),
            new ShopProduct(
                    "vault3", Category.UTILITY, "🌌",
                    "3번 개인 창고 즉시 해금", "54칸 영구", 6000,
                    0xFF818CF8, 0xFF1E1B4B, 0xFF0D0B24,
                    "인게임 300,000원 없이 3번 개인 창고(54칸)를 즉시 오픈",
                    new String[]{
                            "§d✦ §f구매 즉시 /창고 3 (54칸 대형 창고) 영구 해금",
                            "§7✦ §f최대 162칸까지 넉넉하게 아이템 수납 가능",
                            "§e✦ §f이미 해금한 경우 중복 구매가 자동으로 차단됩니다"
                    }
            ),
            new ShopProduct(
                    "rename", Category.UTILITY, "🏷",
                    "아이템 이름 염색권 (1회)", "장비 커스텀", 1000,
                    0xFF60A5FA, 0xFF172554, 0xFF091029,
                    "손에 든 장비·아이템 이름을 색코드(&)로 자유롭게 꾸미기",
                    new String[]{
                            "§b✦ §f구매 시 이용권 +1회 누적 · /아이템이름 <이름> 사용",
                            "§e✦ §f&6&l나만의 검 처럼 색상·굵기 자유롭게 커스텀",
                            "§7✦ §f인챈트·강화 수치·커스텀 모델은 그대로 유지됩니다"
                    }
            ),
            new ShopProduct(
                    "nickticket", Category.UTILITY, "🪪",
                    "이름 변경권", "표시 닉네임", 1000,
                    0xFF2DD4BF, 0xFF134E4A, 0xFF062120,
                    "서버 내 표시 이름(한글/영문 닉네임)을 원하는 이름으로 변경",
                    new String[]{
                            "§b✦ §f손에 들고 우클릭하여 이름 변경 신청서 오픈",
                            "§f✦ §f한글 2~8자 / 영문 3~16자 (중복·특수문자 불가)",
                            "§a✦ §f채팅·탭·스코어보드·칭호에 새 닉네임 즉시 반영"
                    }
            )
    );

    private Category activeCat = Category.FARM;
    private String selectedKey = "rcomb";

    // 부드러운 애니메이션 상태
    private final long openMs;
    private long tabSwitchMs;
    private float tabIndicatorX = -1f;
    private float tabIndicatorW = -1f;
    private final float[] cardHoverAnim = new float[8];
    private double displayedCash;
    private long lastFrameMs;

    // 2단계 구매 확인 상태
    private String confirmKey = null;
    private long confirmUntilMs = 0L;

    // 구매 축하 폭죽 & 충격파 애니메이션
    private final List<CelebParticle> celebParticles = new ArrayList<>();
    private long celebStartMs = 0L;
    private String celebItemName = "";
    private int celebAccent = 0xFFFDE047;
    private final Random rng = new Random();

    // 토스트 알림
    private String toastMsg = "";
    private boolean toastError = false;
    private long toastUntilMs = 0L;
    private long shakeUntilMs = 0L;

    private final List<HitRect> hits = new ArrayList<>();

    private record HitRect(int x, int y, int w, int h, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static class CelebParticle {
        float x, y, vx, vy, size;
        int col;
        float life, maxLife;
    }

    public CashShopScreen() {
        super(Component.literal("귤빛마을 프리미엄 캐시 부티크"));
        this.openMs = Util.getMillis();
        this.tabSwitchMs = this.openMs;
        this.lastFrameMs = this.openMs;
        this.displayedCash = GyulbitGachaMod.playerCash;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        GyulbitGachaMod.activeCashScreen = null;
        super.onClose();
    }

    public void showToast(String msg, boolean isError) {
        this.toastMsg = msg;
        this.toastError = isError;
        this.toastUntilMs = Util.getMillis() + 3400L;
        if (isError) {
            this.shakeUntilMs = Util.getMillis() + 380L;
            this.confirmKey = null;
        }
    }

    public void triggerPurchaseCelebration(String itemName) {
        this.confirmKey = null;
        this.celebStartMs = Util.getMillis();
        this.celebItemName = itemName;
        ShopProduct cur = getSelectedProduct();
        this.celebAccent = (cur != null) ? cur.accentCol() : 0xFFFDE047;

        int cx = (int) (this.width * 0.72f);
        int cy = (int) (this.height * 0.44f);
        int[] palette = {0xFFFDE047, 0xFF38BDF8, 0xFFE879F9, 0xFFFFFFFF, this.celebAccent};

        celebParticles.clear();
        for (int i = 0; i < 90; i++) {
            CelebParticle p = new CelebParticle();
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float spd = 55f + rng.nextFloat() * 210f;
            p.x = cx + (rng.nextFloat() - 0.5f) * 26f;
            p.y = cy + (rng.nextFloat() - 0.5f) * 20f;
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd - 65f;
            p.size = 2f + rng.nextFloat() * 3.5f;
            p.col = palette[i % palette.length];
            p.maxLife = 0.75f + rng.nextFloat() * 0.85f;
            p.life = p.maxLife;
            celebParticles.add(p);
        }
    }

    private List<ShopProduct> getProductsInCategory(Category cat) {
        List<ShopProduct> out = new ArrayList<>();
        for (ShopProduct p : PRODUCTS) {
            if (p.cat() == cat) out.add(p);
        }
        return out;
    }

    private ShopProduct getSelectedProduct() {
        for (ShopProduct p : PRODUCTS) {
            if (p.key().equals(selectedKey)) return p;
        }
        List<ShopProduct> list = getProductsInCategory(activeCat);
        return list.isEmpty() ? PRODUCTS.get(0) : list.get(0);
    }

    private void drawFullTex(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0f, 0.0f, w, h, 256, 256, 256, 256);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        // 고급 사파이어 다크 비네팅
        g.fillGradient(0, 0, this.width, this.height, 0x66060818, 0x99060818);

        // 60fps 상승하는 다이아몬드/골드 보케 & 별빛 파티클 52개
        long t = Util.getMillis() - openMs;
        for (int i = 0; i < 52; i++) {
            int seed = i * 113 + 31;
            float speed = 0.014f + (i % 6) * 0.005f;
            float sway = (float) Math.sin(t * 0.0018 + i * 0.9) * 16f;
            int px = (int) ((seed * 37 + sway + this.width) % (this.width + 20)) - 10;
            int py = this.height - (int) ((seed * 23 + t * speed) % (this.height + 24)) + 10;
            int alpha = 85 + (int) (Math.sin(t * 0.004 + i * 1.3) * 70);
            alpha = Math.max(20, Math.min(220, alpha));
            int rgb = (i % 3 == 0) ? 0x38BDF8 : (i % 3 == 1 ? 0xFDE047 : 0xE879F9);
            int col = (alpha << 24) | rgb;
            if (i % 4 == 0) {
                // 마름모 다이아몬드 스파클
                g.fill(px, py - 2, px + 1, py + 3, col);
                g.fill(px - 2, py, px + 3, py + 1, col);
            } else {
                int sz = (i % 2 == 0) ? 2 : 3;
                g.fill(px, py, px + sz, py + sz, col);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        // 보유 캐시 숫자 부드럽게 롤링 보간
        double targetCash = GyulbitGachaMod.playerCash;
        displayedCash += (targetCash - displayedCash) * Math.min(1.0, dt * 10.0);
        if (Math.abs(targetCash - displayedCash) < 1.0) displayedCash = targetCash;

        // 2단계 확인 만료 체크
        if (confirmKey != null && now > confirmUntilMs) {
            confirmKey = null;
        }

        super.extractRenderState(g, mouseX, mouseY, delta);

        // 메인 부티크 프레임 좌표
        int frameW = Math.min(this.width - 24, 520);
        int frameH = Math.min(this.height - 18, 326);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2;

        // 프레임 외곽 은은한 골드 글로우 + 반투명 유리 패널
        g.fill(fx - 2, fy - 2, fx + frameW + 2, fy + frameH + 2, 0x55FDE047);
        g.fillGradient(fx, fy, fx + frameW, fy + frameH, 0xDD0B1026, 0xEE070A1A);
        drawBorder(g, fx, fy, frameW, frameH, 0xCC94A3B8);
        drawGoldCorners(g, fx, fy, frameW, frameH);

        // ==================== 1. 상단 럭셔리 배너 헤더 ====================
        int hdrH = 44;
        drawFullTex(g, TEX_BANNER, fx + 2, fy + 2, frameW - 4, hdrH);
        g.fillGradient(fx + 2, fy + 2, fx + frameW - 2, fy + 2 + hdrH, 0x9906091A, 0xBB090D24);

        // 배너 위를 3.8초마다 가로지르는 황금빛 광택 스위프
        float sweepPhase = ((now - openMs) % 3800L) / 3800f;
        if (sweepPhase < 0.35f) {
            float p = sweepPhase / 0.35f;
            int sx = fx + 2 + (int) ((frameW + 60) * p) - 40;
            int x1 = Math.max(fx + 2, sx);
            int x2 = Math.min(fx + frameW - 2, sx + 34);
            if (x2 > x1) {
                g.fillGradient(x1, fy + 2, x2, fy + 2 + hdrH, 0x22FFFFFF, 0x05FDE047);
            }
        }
        g.fill(fx + 2, fy + 2 + hdrH, fx + frameW - 2, fy + 3 + hdrH, 0x88FDE047);

        // 좌측 타이틀
        g.text(this.font, "§6§l✦ §f§l귤빛마을 프리미엄 캐시 부티크", fx + 12, fy + 9, 0xFFFFFFFF, true);
        g.text(this.font, "§7로열 3D 농기계 · 전설 스킬 무기 · 한정 치장 · 편의 해금", fx + 12, fy + 22, 0xFFCBD5E1, false);

        // 우측 상단 지갑 + 충전 버튼 + 닫기 버튼
        int closeW = 20;
        int closeX = fx + frameW - closeW - 8;
        int topBtnY = fy + 11;
        drawGlossyButton(g, closeX, topBtnY, closeW, 20, "§c✖", 0xFF7F1D1D, 0xFF450A0A, 0xFFF87171, mouseX, mouseY, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 0.9f);
            this.onClose();
        });

        int chargeW = 66;
        int chargeX = closeX - chargeW - 6;
        drawGlossyButton(g, chargeX, topBtnY, chargeW, 20, "§a§l+ 캐시충전", 0xFF15803D, 0xFF14532D, 0xFF4ADE80, mouseX, mouseY, () -> {
            GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.25f);
            GyulbitGachaMod.sendServerCommand("캐시 충전");
            showToast("§a채팅창에 웹 충전 링크를 보냈습니다!", false);
        });

        // 보유 캐시 지갑 필
        String cashText = "§b§l💎 " + fmt((long) Math.round(displayedCash)) + " 캐시";
        int pillW = Math.max(88, this.font.width(cashText) + 16);
        int pillX = chargeX - pillW - 6;
        g.fillGradient(pillX, topBtnY, pillX + pillW, topBtnY + 20, 0xCC0F172A, 0xEE082F49);
        drawBorder(g, pillX, topBtnY, pillW, 20, 0xCC38BDF8);
        g.centeredText(this.font, cashText, pillX + pillW / 2, topBtnY + 6, 0xFFFFFFFF);

        // ==================== 2. 카테고리 탭 바 (슬라이딩 인디케이터) ====================
        int tabY = fy + hdrH + 8;
        int tabH = 22;
        int tabGap = 6;
        int tabAreaW = frameW - 20;
        int tabW = (tabAreaW - tabGap * 3) / 4;
        Category[] cats = Category.values();

        int activeIdx = activeCat.ordinal();
        float targetIndX = fx + 10 + activeIdx * (tabW + tabGap);
        if (tabIndicatorX < 0) {
            tabIndicatorX = targetIndX;
            tabIndicatorW = tabW;
        } else {
            tabIndicatorX += (targetIndX - tabIndicatorX) * Math.min(1f, dt * 16f);
            tabIndicatorW += (tabW - tabIndicatorW) * Math.min(1f, dt * 16f);
        }

        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            int tx = fx + 10 + i * (tabW + tabGap);
            boolean sel = (c == activeCat);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            int topC = sel ? c.dark : (hov ? 0xCC1E293B : 0x990F172A);
            int botC = sel ? 0xEE090D1F : 0xAA090D1F;
            g.fillGradient(tx, tabY, tx + tabW, tabY + tabH, topC, botC);
            drawBorder(g, tx, tabY, tabW, tabH, sel ? c.accent : (hov ? 0xAA94A3B8 : 0x55475569));
            g.centeredText(this.font, (sel ? "§f§l" : "§7") + c.label, tx + tabW / 2, tabY + 7, 0xFFFFFFFF);

            final Category targetCat = c;
            hits.add(new HitRect(tx, tabY, tabW, tabH, () -> {
                if (activeCat != targetCat) {
                    activeCat = targetCat;
                    tabSwitchMs = Util.getMillis();
                    confirmKey = null;
                    List<ShopProduct> list = getProductsInCategory(targetCat);
                    if (!list.isEmpty()) selectedKey = list.get(0).key();
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 1.25f);
                }
            }));
        }
        // 슬라이딩 네온 언더라인 인디케이터
        g.fill((int) tabIndicatorX + 4, tabY + tabH - 2, (int) (tabIndicatorX + tabIndicatorW) - 4, tabY + tabH, activeCat.accent);

        // ==================== 3. 본문: 좌측 상품 카드 목록 + 우측 쇼케이스 페데스탈 ====================
        int bodyY = tabY + tabH + 8;
        int bodyH = frameH - (bodyY - fy) - 24;
        int leftW = (int) ((frameW - 28) * 0.53f);
        int rightW = (frameW - 28) - leftW - 8;
        int leftX = fx + 10;
        int rightX = leftX + leftW + 8;

        renderProductList(g, leftX, bodyY, leftW, bodyH, mouseX, mouseY, now, dt);
        renderShowcasePanel(g, rightX, bodyY, rightW, bodyH, mouseX, mouseY, now);

        // ==================== 4. 하단 VIP 누적 진행률 바 ====================
        int footY = fy + frameH - 19;
        long tot = GyulbitGachaMod.cashTotal;
        long goal = Math.max(1L, GyulbitGachaMod.cashWhaleGoal);
        float prog = Math.min(1f, (float) tot / (float) goal);
        int barX = fx + 12;
        int barW = frameW - 24;
        g.fill(barX, footY + 3, barX + barW, footY + 12, 0xCC0F172A);
        int fillW = (int) (barW * prog);
        if (fillW > 0) {
            g.fillGradient(barX, footY + 3, barX + fillW, footY + 12, 0xFFF59E0B, 0xFFFDE047);
        }
        drawBorder(g, barX, footY + 3, barW, 9, 0x88FDE047);
        String vipTxt = GyulbitGachaMod.cashWhaleUnlocked
                ? "§6§l👑 [현질러] VIP 달성 완료! §7(누적 " + fmt(tot) + " 캐시)"
                : "§e👑 [현질러] 칭호까지 §f" + fmt(Math.max(0, goal - tot)) + " 캐시 §7(" + fmt(tot) + " / " + fmt(goal) + ")";
        g.centeredText(this.font, vipTxt, fx + frameW / 2, footY + 4, 0xFFFFFFFF);

        // ==================== 5. 구매 축하 폭죽 & 충격파 오버레이 ====================
        renderCelebrationOverlay(g, now, dt);

        // ==================== 6. 상단 토스트 알림 ====================
        if (now < toastUntilMs && !toastMsg.isEmpty()) {
            float rem = (toastUntilMs - now) / 3400f;
            int slideY = (rem > 0.9f) ? (int) ((1f - (rem - 0.9f) / 0.1f) * 14) : 14;
            int tw = Math.min(this.width - 40, this.font.width(toastMsg) + 32);
            int tx = (this.width - tw) / 2;
            int ty = fy + slideY - 6;
            int brd = toastError ? 0xFFF87171 : 0xFF4ADE80;
            int bgT = toastError ? 0xEE450A0A : 0xEE052E16;
            g.fillGradient(tx, ty, tx + tw, ty + 22, bgT, 0xEE090D1F);
            drawBorder(g, tx, ty, tw, 22, brd);
            g.centeredText(this.font, toastMsg, this.width / 2, ty + 7, 0xFFFFFFFF);
        }
    }

    private void renderProductList(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my, long now, float dt) {
        List<ShopProduct> list = getProductsInCategory(activeCat);
        int count = list.size();
        int gap = 6;
        int cardH = Math.min(54, Math.max(40, (h - gap * Math.max(0, count - 1)) / Math.max(1, count)));

        for (int i = 0; i < count; i++) {
            ShopProduct p = list.get(i);
            // 탭 전환 시 스태거 슬라이드-인 등장 애니메이션
            long elapsed = now - tabSwitchMs - (i * 55L);
            float enter = Math.max(0f, Math.min(1f, elapsed / 220f));
            float ease = 1f - (1f - enter) * (1f - enter) * (1f - enter);
            int enterOffY = (int) ((1f - ease) * 14f);

            int baseCy = y + i * (cardH + gap) + enterOffY;
            boolean sel = p.key().equals(selectedKey);
            boolean hov = mx >= x && mx <= x + w && my >= baseCy && my <= baseCy + cardH;

            // 부드러운 호버 부양 보간
            float targetHov = (hov || sel) ? 1f : 0f;
            if (i < cardHoverAnim.length) {
                cardHoverAnim[i] += (targetHov - cardHoverAnim[i]) * Math.min(1f, dt * 14f);
            }
            float ha = (i < cardHoverAnim.length) ? cardHoverAnim[i] : targetHov;
            int cy = baseCy - (int) (ha * 2.2f);

            // 선택/호버 외곽 글로우
            if (sel) {
                int pulse = 110 + (int) (Math.sin((now - openMs) * 0.007) * 55);
                g.fill(x - 2, cy - 2, x + w + 2, cy + cardH + 2, (pulse << 24) | (p.accentCol() & 0xFFFFFF));
            } else if (hov) {
                g.fill(x - 1, cy - 1, x + w + 1, cy + cardH + 1, 0x55FFFFFF);
            }

            // 카드 배경 그라데이션
            g.fillGradient(x, cy, x + w, cy + cardH, sel ? brighten(p.bgTop(), 18) : p.bgTop(), p.bgBot());
            drawBorder(g, x, cy, w, cardH, sel ? 0xFFFFFFFF : (hov ? p.accentCol() : (0x88000000 | (p.accentCol() & 0xFFFFFF))));

            // 호버/선택 시 카드 위를 흐르는 광택 스위프
            if (hov || sel) {
                float sp = ((now + i * 310L) % 2400L) / 2400f;
                if (sp < 0.45f) {
                    float f = sp / 0.45f;
                    int sx = x + 1 + (int) ((w + 30) * f) - 24;
                    int x1 = Math.max(x + 1, sx);
                    int x2 = Math.min(x + w - 1, sx + 22);
                    if (x2 > x1) {
                        g.fill(x1, cy + 1, x2, cy + cardH - 1, 0x1EFFFFFF);
                    }
                }
            }

            // 좌측 아이콘 엠블럼 박스
            int icoSz = cardH - 12;
            int icoX = x + 7;
            int icoY = cy + 6;
            g.fillGradient(icoX, icoY, icoX + icoSz, icoY + icoSz, 0xCC0F172A, 0xEE050814);
            drawBorder(g, icoX, icoY, icoSz, icoSz, p.accentCol());
            g.centeredText(this.font, p.iconGlyph(), icoX + icoSz / 2, icoY + (icoSz - 8) / 2, 0xFFFFFFFF);

            // 상품명 + 태그 배지
            int textX = icoX + icoSz + 8;
            String titleStr = "§f§l" + trimFit(p.name(), w - icoSz - 74);
            g.text(this.font, titleStr, textX, cy + 8, 0xFFFFFFFF, true);

            // 태그 배지 (우측 상단)
            String tagStr = "§e" + p.tag();
            int tagW = this.font.width(tagStr) + 8;
            int tagX = x + w - tagW - 6;
            g.fill(tagX, cy + 6, tagX + tagW, cy + 17, 0xBB090D1F);
            drawBorder(g, tagX, cy + 6, tagW, 11, 0x88FDE047);
            g.centeredText(this.font, tagStr, tagX + tagW / 2, cy + 8, 0xFFFFFFFF);

            // 하단 가격 / 상태 표시
            String statusStr = getProductCardStatus(p);
            g.text(this.font, statusStr, textX, cy + cardH - 15, 0xFFFFFFFF, false);

            final String key = p.key();
            hits.add(new HitRect(x, cy, w, cardH, () -> {
                if (!selectedKey.equals(key)) {
                    selectedKey = key;
                    confirmKey = null;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.65f, 1.3f);
                }
            }));
        }
    }

    private String getProductCardStatus(ShopProduct p) {
        return switch (p.key()) {
            case "nickcolor" -> GyulbitGachaMod.cashNickOwned
                    ? "§a✔ 보유 중 §7(색상: " + GyulbitGachaMod.cashNickColor + ")"
                    : "§b💎 " + fmt(p.price()) + " 캐시";
            case "aura" -> GyulbitGachaMod.cashAuraOwned
                    ? (GyulbitGachaMod.cashAuraOn ? "§a✔ 보유 중 · ON" : "§7✔ 보유 중 · OFF")
                    : "§b💎 " + fmt(p.price()) + " 캐시";
            case "whale" -> GyulbitGachaMod.cashWhaleUnlocked
                    ? (GyulbitGachaMod.cashWhaleActive ? "§6★ 해금 완료 · 착용 중" : "§e★ 해금 완료 · 미착용")
                    : "§7🔒 누적 50,000 캐시 달성 보상";
            case "vault2" -> GyulbitGachaMod.cashVault2
                    ? "§a✔ 해금 완료"
                    : "§b💎 " + fmt(p.price()) + " 캐시";
            case "vault3" -> GyulbitGachaMod.cashVault3
                    ? "§a✔ 해금 완료"
                    : "§b💎 " + fmt(p.price()) + " 캐시";
            case "rename" -> "§b💎 " + fmt(p.price()) + " 캐시  §7(보유 " + GyulbitGachaMod.cashRenameCnt + "회)";
            default -> "§b💎 " + fmt(p.price()) + " 캐시";
        };
    }

    private void renderShowcasePanel(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my, long now) {
        ShopProduct p = getSelectedProduct();
        g.fillGradient(x, y, x + w, y + h, 0xCC111834, 0xEE080B1C);
        drawBorder(g, x, y, w, h, p.accentCol());

        // ==================== 상단 3D풍 부유 쇼케이스 페데스탈 ====================
        int pedH = 82;
        g.fillGradient(x + 2, y + 2, x + w - 2, y + pedH, p.bgTop(), 0x22080B1C);
        int cx = x + w / 2;
        int cy = y + 40;
        double t = (now - openMs) / 1000.0;

        // 회전하는 이중 마법 오라 링 (외곽 링 + 역회전 내곽 링)
        drawRotatingMagicRing(g, cx, cy, 30, t * 0.9, p.accentCol(), 14);
        drawRotatingMagicRing(g, cx, cy, 20, -t * 1.4, 0xFFFDE047, 10);

        // 페데스탈 하단 타원형 빛 반사
        int glowW = 34 + (int) (Math.sin(t * 3.0) * 4);
        g.fill(cx - glowW, y + pedH - 12, cx + glowW, y + pedH - 8, 0x44000000 | (p.accentCol() & 0xFFFFFF));
        g.fill(cx - glowW / 2, y + pedH - 11, cx + glowW / 2, y + pedH - 9, 0x99FFFFFF);

        // 중앙 부유하는 대형 엠블럼 박스
        int bobY = (int) (Math.sin(t * 2.8) * 4.0);
        int boxSz = 30;
        int bx = cx - boxSz / 2;
        int by = cy - boxSz / 2 + bobY;
        g.fill(bx - 2, by - 2, bx + boxSz + 2, by + boxSz + 2, 0x55000000 | (p.accentCol() & 0xFFFFFF));
        g.fillGradient(bx, by, bx + boxSz, by + boxSz, 0xEE1E293B, 0xEE090D1F);
        drawBorder(g, bx, by, boxSz, boxSz, 0xFFFFFFFF);
        g.centeredText(this.font, p.iconGlyph(), cx, by + 11, 0xFFFFFFFF);

        // ==================== 상품 상세 설명 ====================
        int infoY = y + pedH + 4;
        g.centeredText(this.font, "§f§l" + p.name(), cx, infoY, 0xFFFFFFFF);
        g.centeredText(this.font, "§e" + trimFit(p.subtitle(), w - 14), cx, infoY + 12, 0xFFFDE68A);
        g.fill(x + 12, infoY + 25, x + w - 12, infoY + 26, 0x55FFFFFF);

        int perkY = infoY + 31;
        for (String line : p.perks()) {
            g.text(this.font, trimFit(line, w - 18), x + 10, perkY, 0xFFE2E8F0, false);
            perkY += 12;
        }

        // ==================== 하단 인터랙션 액션 영역 ====================
        int actY = y + h - 42;
        int actW = w - 20;
        int actX = x + 10;

        // 1) 닉네임 색상 보유 중 -> 8색 원클릭 컬러 팔레트!
        if ("nickcolor".equals(p.key()) && GyulbitGachaMod.cashNickOwned) {
            g.centeredText(this.font, "§d§l🎨 클릭해서 닉네임 색상 즉시 변경!", cx, actY - 12, 0xFFFFFFFF);
            int swGap = 4;
            int swW = (actW - swGap * 3) / 4;
            int swH = 16;
            for (int i = 0; i < NICK_COLORS.size(); i++) {
                ColorSwatch sw = NICK_COLORS.get(i);
                int row = i / 4;
                int col = i % 4;
                int sx = actX + col * (swW + swGap);
                int sy = actY + row * (swH + 4);
                boolean isCur = sw.name().equals(GyulbitGachaMod.cashNickColor) || (sw.id().equals("reset") && "기본".equals(GyulbitGachaMod.cashNickColor));
                boolean hov = mx >= sx && mx <= sx + swW && my >= sy && my <= sy + swH;
                g.fill(sx, sy, sx + swW, sy + swH, hov ? 0xDD1E293B : 0xBB0F172A);
                g.fill(sx + 2, sy + 2, sx + 7, sy + swH - 2, 0xFF000000 | sw.rgb());
                drawBorder(g, sx, sy, swW, swH, isCur ? 0xFFFFFFFF : (hov ? (0xFF000000 | sw.rgb()) : 0x6664748B));
                g.text(this.font, sw.chatCode() + trimFit(sw.name(), swW - 11), sx + 9, sy + 4, 0xFFFFFFFF, false);

                final String cid = sw.id();
                hits.add(new HitRect(sx, sy, swW, swH, () -> {
                    GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.35f);
                    GyulbitGachaMod.sendServerCommand("캐시색상 " + cid);
                }));
            }
            return;
        }

        // 2) 오라 보유 중 -> ON/OFF 토글 버튼
        if ("aura".equals(p.key()) && GyulbitGachaMod.cashAuraOwned) {
            boolean on = GyulbitGachaMod.cashAuraOn;
            drawGlossyButton(g, actX, actY + 4, actW, 28,
                    on ? "§a§l✨ 귤빛 오라 링 [ON]  §7(클릭하여 끄기)" : "§7§l✨ 귤빛 오라 링 [OFF]  §a(클릭하여 켜기)",
                    on ? 0xFF15803D : 0xFF334155, on ? 0xFF14532D : 0xFF1E293B,
                    on ? 0xFF4ADE80 : 0xFF94A3B8, mx, my, () -> {
                        GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, on ? 0.9f : 1.3f);
                        GyulbitGachaMod.sendServerCommand("캐시토글 aura");
                    });
            return;
        }

        // 3) [👑현질러] 특별 칭호
        if ("whale".equals(p.key())) {
            if (GyulbitGachaMod.cashWhaleUnlocked) {
                boolean active = GyulbitGachaMod.cashWhaleActive;
                drawGlossyButton(g, actX, actY + 4, actW, 28,
                        active ? "§6§l👑 [현질러] 칭호 착용 중  §7(클릭 해제)" : "§e§l👑 [현질러] 칭호 장착하기",
                        active ? 0xFFB45309 : 0xFF334155, active ? 0xFF78350F : 0xFF1E293B,
                        0xFFFDE047, mx, my, () -> {
                            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.75f, 1.2f);
                            GyulbitGachaMod.sendServerCommand("캐시토글 whale");
                        });
            } else {
                drawGlossyButton(g, actX, actY + 4, actW, 28,
                        "§7🔒 누적 50,000 캐시 달성 시 자동 해금",
                        0xFF1E293B, 0xFF0F172A, 0xFF475569, mx, my, () -> {
                            GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                            showToast("§e누적 50,000 캐시 충전 시 자동으로 해금됩니다!", false);
                        });
            }
            return;
        }

        // 4) 이미 해금된 2/3번 창고
        if (("vault2".equals(p.key()) && GyulbitGachaMod.cashVault2) || ("vault3".equals(p.key()) && GyulbitGachaMod.cashVault3)) {
            drawGlossyButton(g, actX, actY + 4, actW, 28,
                    "§a§l✔ 이미 해금 완료된 창고입니다",
                    0xFF14532D, 0xFF052E16, 0xFF4ADE80, mx, my, () -> {
                        GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.6f, 1.1f);
                    });
            return;
        }

        // 5) 일반 직구매 버튼 (2단계 안전 확인 모핑 + 잔액 부족 시 흔들림)
        boolean canAfford = GyulbitGachaMod.playerCash >= p.price();
        boolean confirming = p.key().equals(confirmKey) && now <= confirmUntilMs;
        int shakeX = (now < shakeUntilMs) ? (int) (Math.sin(now * 0.08) * 5) : 0;

        String btnLabel;
        int topC, botC, brdC;
        if (!canAfford) {
            btnLabel = "§c캐시 부족  §7(필요: " + fmt(p.price()) + " 캐시)";
            topC = 0xFF450A0A;
            botC = 0xFF220505;
            brdC = 0xFFF87171;
        } else if (confirming) {
            btnLabel = "§e§l✔ 정말 구매할까요? (" + fmt(p.price()) + " 캐시 확정)";
            topC = 0xFFD97706;
            botC = 0xFF78350F;
            brdC = 0xFFFDE047;
        } else {
            btnLabel = "§f§l💎 " + fmt(p.price()) + " 캐시로 즉시 구매";
            topC = 0xFF0284C7;
            botC = 0xFF075985;
            brdC = 0xFF38BDF8;
        }

        final ShopProduct targetProd = p;
        drawGlossyButton(g, actX + shakeX, actY + 4, actW, 28, btnLabel, topC, botC, brdC, mx, my, () -> {
            if (GyulbitGachaMod.playerCash < targetProd.price()) {
                GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                showToast("§c캐시가 부족합니다! 우측 상단 [+ 캐시충전]을 이용해 주세요.", true);
                return;
            }
            if (targetProd.key().equals(confirmKey) && Util.getMillis() <= confirmUntilMs) {
                confirmKey = null;
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.8f, 1.3f);
                GyulbitGachaMod.sendServerCommand("캐시구매 " + targetProd.key());
            } else {
                confirmKey = targetProd.key();
                confirmUntilMs = Util.getMillis() + 4500L;
                GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
            }
        });
    }

    private void drawRotatingMagicRing(GuiGraphicsExtractor g, int cx, int cy, int r, double angleOffset, int rgb, int dots) {
        for (int i = 0; i < dots; i++) {
            double a = angleOffset + (Math.PI * 2.0 * i / dots);
            int px = cx + (int) (Math.cos(a) * r);
            int py = cy + (int) (Math.sin(a) * r * 0.58);
            int alpha = 110 + (int) ((Math.sin(a * 2.0) + 1.0) * 60);
            int col = (Math.min(255, alpha) << 24) | (rgb & 0xFFFFFF);
            int sz = (i % 3 == 0) ? 3 : 2;
            g.fill(px, py, px + sz, py + sz, col);
        }
    }

    private void renderCelebrationOverlay(GuiGraphicsExtractor g, long now, float dt) {
        long elapsed = now - celebStartMs;
        if (celebStartMs <= 0L || elapsed > 2200L) return;

        int cx = (int) (this.width * 0.72f);
        int cy = (int) (this.height * 0.44f);

        // 확장하는 황금/다이아 충격파 링 2겹
        if (elapsed < 750L) {
            float p = elapsed / 750f;
            int r = (int) (18 + p * 125);
            int alpha = (int) ((1f - p) * 200);
            drawRotatingMagicRing(g, cx, cy, r, p * 2.0, (alpha << 24) | (celebAccent & 0xFFFFFF), 28);
            if (elapsed > 120L) {
                float p2 = (elapsed - 120L) / 630f;
                int r2 = (int) (12 + p2 * 95);
                int a2 = (int) ((1f - p2) * 180);
                drawRotatingMagicRing(g, cx, cy, r2, -p2 * 2.5, (a2 << 24) | 0xFFFFFF, 22);
            }
        }

        // 90개 축하 폭죽 파티클 물리 업데이트 & 렌더
        for (CelebParticle p : celebParticles) {
            if (p.life <= 0f) continue;
            p.life -= dt;
            p.vy += 260f * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            float ratio = Math.max(0f, p.life / p.maxLife);
            int alpha = (int) (ratio * 255);
            int col = (alpha << 24) | (p.col & 0xFFFFFF);
            int sz = Math.max(1, (int) (p.size * (0.5f + 0.5f * ratio)));
            g.fill((int) p.x, (int) p.y, (int) p.x + sz, (int) p.y + sz, col);
        }

        // 중앙 하단 축하 리본 배너
        if (elapsed < 1900L && !celebItemName.isEmpty()) {
            float fade = (elapsed > 1400L) ? Math.max(0f, 1f - (elapsed - 1400L) / 500f) : Math.min(1f, elapsed / 180f);
            int alpha = (int) (fade * 230);
            String msg = "§6§l✦ 구매 완료! §f§l" + celebItemName + " §e지급됨 ✦";
            int bw = this.font.width(msg) + 34;
            int bx = (this.width - bw) / 2;
            int by = this.height - 50 - (int) ((1f - fade) * 8);
            g.fill(bx, by, bx + bw, by + 24, (alpha << 24) | 0x0B1026);
            drawBorder(g, bx, by, bw, 24, (alpha << 24) | 0xFDE047);
            g.centeredText(this.font, msg, this.width / 2, by + 8, (alpha << 24) | 0xFFFFFF);
        }
    }

    private void drawGlossyButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label,
                                  int topCol, int botCol, int borderCol, int mx, int my, Runnable onClick) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int tCol = hover ? brighten(topCol, 28) : topCol;
        int bCol = hover ? brighten(botCol, 22) : botCol;
        int brd = hover ? 0xFFFFFFFF : borderCol;

        g.fill(x, y + 2, x + w, y + h + 2, 0x66000000);
        g.fillGradient(x, y, x + w, y + h, tCol, bCol);
        g.fill(x + 1, y + 1, x + w - 1, y + h / 2, 0x1EFFFFFF);
        drawBorder(g, x, y, w, h, brd);
        g.centeredText(this.font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new HitRect(x, y, w, h, onClick));
    }

    private void drawBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int col) {
        g.fill(x, y, x + w, y + 1, col);
        g.fill(x, y + h - 1, x + w, y + h, col);
        g.fill(x, y, x + 1, y + h, col);
        g.fill(x + w - 1, y, x + w, y + h, col);
    }

    private void drawGoldCorners(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int c = 0xFFFDE047;
        int len = 10;
        g.fill(x, y, x + len, y + 2, c);
        g.fill(x, y, x + 2, y + len, c);
        g.fill(x + w - len, y, x + w, y + 2, c);
        g.fill(x + w - 2, y, x + w, y + len, c);
        g.fill(x, y + h - 2, x + len, y + h, c);
        g.fill(x, y + h - len, x + 2, y + h, c);
        g.fill(x + w - len, y + h - 2, x + w, y + h, c);
        g.fill(x + w - 2, y + h - len, x + w, y + h, c);
    }

    private static int brighten(int argb, int amt) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + amt);
        int gr = Math.min(255, ((argb >>> 8) & 0xFF) + amt);
        int b = Math.min(255, (argb & 0xFF) + amt);
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }

    private String trimFit(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        String out = s;
        while (out.length() > 1 && this.font.width(out + "..") > maxW) {
            out = out.substring(0, out.length() - 1);
        }
        return out + "..";
    }

    private static String fmt(long v) {
        return NumberFormat.getNumberInstance(Locale.KOREA).format(v);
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
