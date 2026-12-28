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
import java.util.Map;
import java.util.Random;

/**
 * 귤빛마을 로열 캐시 부티크 v2 (초고퀄 일러스트 + 판타지 곡선 프레임 풀 애니메이션)
 * - 13종 전용 고해상도 일러스트 아이콘 & 대형 부유 쇼케이스 페데스탈
 * - 날개 달린 사파이어·골드 판타지 메인 프레임 + 곡선 유리 카드 + 곡선 필 버튼 (네모 UI 완전 제거)
 * - 4개 카테고리 탭(슬라이딩 인디케이터 + 카드 스태거 등장 + 호버 부양/확대)
 * - 2단계 오클릭 방지 구매 버튼 + 구매 성공 시 96파티클 황금/다이아 축하 폭죽 & 이중 충격파 링
 * - 닉네임 8색 팔레트 즉시 적용 / 오라·현질러 칭호 즉시 ON·OFF
 */
public class CashShopScreen extends Screen {
    private static final String STORE_URL = "https://gyulbitvillage.tebex.io";

    // 배경 및 고급 판타지 곡선 UI 텍스처
    private static final Identifier TEX_BG = tex("bg_cashshop.png");
    private static final Identifier TEX_FRAME = tex("ui_cash_frame.png");
    private static final Identifier TEX_CARD = tex("ui_cash_card.png");
    private static final Identifier TEX_CARD_SEL = tex("ui_cash_card_sel.png");
    private static final Identifier TEX_SHOWCASE = tex("ui_cash_showcase.png");
    private static final Identifier TEX_TAB = tex("ui_cash_tab.png");
    private static final Identifier TEX_TAB_SEL = tex("ui_cash_tab_sel.png");
    private static final Identifier TEX_BTN_BUY = tex("ui_cash_btn_buy.png");
    private static final Identifier TEX_BTN_GOLD = tex("ui_cash_btn_gold.png");
    private static final Identifier TEX_BTN_GREEN = tex("ui_cash_btn_green.png");
    private static final Identifier TEX_BTN_RED = tex("ui_cash_btn_red.png");

    // 13종 초고퀄 일러스트 아이콘 매핑
    private static final Map<String, Identifier> ICON_TEX = Map.ofEntries(
            Map.entry("rcomb", tex("cash_icon_rcomb.png")),
            Map.entry("rseed", tex("cash_icon_rseed.png")),
            Map.entry("sprinkler", tex("cash_icon_sprinkler.png")),
            Map.entry("darkspear", tex("cash_icon_darkspear.png")),
            Map.entry("soulsiphon", tex("cash_icon_soulsiphon.png")),
            Map.entry("crown", tex("cash_icon_crown.png")),
            Map.entry("aura", tex("cash_icon_aura.png")),
            Map.entry("nickcolor", tex("cash_icon_nickcolor.png")),
            Map.entry("whale", tex("cash_icon_whale.png")),
            Map.entry("vault2", tex("cash_icon_vault2.png")),
            Map.entry("vault3", tex("cash_icon_vault3.png")),
            Map.entry("rename", tex("cash_icon_rename.png")),
            Map.entry("nickticket", tex("cash_icon_nickticket.png"))
    );

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/" + name);
    }

    private enum Category {
        FARM("로열 농사", 0xFFF59E0B),
        WEAPON("전설 무기", 0xFFF43F5E),
        COSMETIC("치장 · 꾸미기", 0xFFC084FC),
        UTILITY("편의 · 이용권", 0xFF38BDF8);

        final String label;
        final int accent;

        Category(String label, int accent) {
            this.label = label;
            this.accent = accent;
        }
    }

    private record ShopProduct(
            String key,
            Category cat,
            String name,
            String tag,
            long price,
            int accentCol,
            String subtitle,
            String[] perks
    ) {}

    private record ColorSwatch(String id, String name, int rgb, String chatCode) {}

    private static final List<ColorSwatch> NICK_COLORS = List.of(
            new ColorSwatch("gold", "황금빛", 0xFFFFAA00, "§6"),
            new ColorSwatch("pink", "벚꽃핑크", 0xFFFF77CC, "§d"),
            new ColorSwatch("aqua", "하늘민트", 0xFF55FFFF, "§b"),
            new ColorSwatch("purple", "라벤더", 0xFFAA55FF, "§5"),
            new ColorSwatch("red", "코랄레드", 0xFFFF5555, "§c"),
            new ColorSwatch("green", "에메랄드", 0xFF55FF55, "§a"),
            new ColorSwatch("yellow", "레몬옐로", 0xFFFFFF55, "§e"),
            new ColorSwatch("reset", "기본색", 0xFFE2E8F0, "§f")
    );

    private static final List<ShopProduct> PRODUCTS = List.of(
            // [1] 로열 농사
            new ShopProduct(
                    "rcomb", Category.FARM,
                    "로열 메가 콤바인", "3D 초대형", 10000, 0xFFFBBF24,
                    "일반 대형보다 4.2배 거대한 11×11 3D 콤바인",
                    new String[]{
                            "§6✦ §f바닐라 + 커스텀 화분 작물 동시 11×11 수확",
                            "§e✦ §f초대용량 연료 2,000 (기름통 주유 · 2/초)",
                            "§a✦ §f우클릭 소환 탑승 / Shift+좌클릭 회수(연료 유지)"
                    }
            ),
            new ShopProduct(
                    "rseed", Category.FARM,
                    "로열 메가 파종기", "3D 초대형", 10000, 0xFFE879F9,
                    "경작지 + 커스텀 화분 동시 11×11 자동 파종",
                    new String[]{
                            "§d✦ §f4.2배 초대형 3D 로열 파종기 탈것",
                            "§e✦ §f초대용량 연료 2,000 (기름통 주유 · 2/초)",
                            "§a✦ §f우클릭 소환 탑승 / Shift+좌클릭 회수(연료 유지)"
                    }
            ),
            new ShopProduct(
                    "sprinkler", Category.FARM,
                    "로열 스프링클러", "21×21 광역", 8000, 0xFF38BDF8,
                    "전용 3D 회전 모델 · 사방 10칸(21×21) 급수",
                    new String[]{
                            "§b✦ §f물 급수 3배 + 커스텀 작물 성장 +30%",
                            "§e✦ §f최상급 ★★★ 황금 작물 확률 +2% 영구 증가",
                            "§a✦ §f일반 바닐라 작물 성장 속도 +18% 보너스"
                    }
            ),

            // [2] 전설 무기
            new ShopProduct(
                    "darkspear", Category.WEAPON,
                    "다크 스피어", "3D 스킬창", 15000, 0xFFFB7185,
                    "심연의 불꽃으로 벼려낸 3D 전설 스킬 창",
                    new String[]{
                            "§c✦ 좌클릭§7: 엄브럴 슬라이스 (4연타 암흑 참격)",
                            "§c✦ 우클릭§7: 릴렌틀리스 쓰러스트 (고속 돌진)",
                            "§4✦ Shift+우클릭§7: 엄브럴 매서커 (광역 필살기)"
                    }
            ),
            new ShopProduct(
                    "soulsiphon", Category.WEAPON,
                    "소울 사이펀", "3D 지팡이", 15000, 0xFFD946EF,
                    "심연의 마력과 용암 코어를 품은 3D 지팡이",
                    new String[]{
                            "§d✦ 좌/우클릭§7: 플럭스 볼트 콤보 & 특이점 폭발",
                            "§5✦ Shift+우/좌§7: 차원 충전 & 수정 연쇄 폭발",
                            "§6✦ Q키§7: 베이퍼 배라지 (용암 코어 집중 포격)"
                    }
            ),

            // [3] 치장 · 꾸미기
            new ShopProduct(
                    "crown", Category.COSMETIC,
                    "로열 크리스탈 왕관", "3D 한정", 3000, 0xFFFDE047,
                    "손에 들고 우클릭하면 착용되는 3D 황금 왕관",
                    new String[]{
                            "§e✦ §f캐시 부티크 한정 전용 3D 크리스탈 왕관",
                            "§f✦ §f손에 들고 우클릭만으로 간편하게 즉시 착용",
                            "§b✦ §f스폰 · 섬 어디서나 빛나는 로열 포인트"
                    }
            ),
            new ShopProduct(
                    "aura", Category.COSMETIC,
                    "귤빛 오라 링 이펙트", "영구 치장", 4000, 0xFFC084FC,
                    "발밑에 황금 · 아쿠아 이중 원형 오라 회전",
                    new String[]{
                            "§d✦ §f1회 구매로 영구 소장 · 언제든 ON / OFF",
                            "§e✦ §f황금빛과 아쿠아 빛이 어우러진 한정 오라",
                            "§a✦ §f구매 후 이 화면에서 원클릭으로 제어!"
                    }
            ),
            new ShopProduct(
                    "nickcolor", Category.COSMETIC,
                    "닉네임 색상 변경권", "영구 해금", 2500, 0xFFF472B6,
                    "채팅 · TAB 목록 닉네임을 7가지 색으로 변경",
                    new String[]{
                            "§d✦ §f1회 영구 해금으로 7가지 색상 무제한 전환",
                            "§b✦ §f황금·벚꽃·민트·라벤더·코랄·에메랄드·레몬",
                            "§a✦ §f해금 후 아래 팔레트에서 원클릭 즉시 적용!"
                    }
            ),
            new ShopProduct(
                    "whale", Category.COSMETIC,
                    "[👑현질러] 특별 칭호", "누적 5만", 0, 0xFFF59E0B,
                    "누적 충전 50,000 캐시 달성 시 자동 해금",
                    new String[]{
                            "§6✦ §f채팅 · TAB 목록 앞에 §6§l[👑현질러] §f표시",
                            "§e✦ §f별도 구매 없이 누적 50,000 캐시 자동 지급",
                            "§a✦ §f해금 후 이 화면에서 언제든 착용 / 해제!"
                    }
            ),

            // [4] 편의 · 이용권
            new ShopProduct(
                    "vault2", Category.UTILITY,
                    "2번 개인 창고 해금", "54칸 영구", 3000, 0xFF34D399,
                    "100,000원 없이 2번 개인 창고(54칸) 즉시 오픈",
                    new String[]{
                            "§a✦ §f구매 즉시 /창고 2 (54칸 대형 창고) 해금",
                            "§7✦ §f어디서나 Shift+F 또는 /창고로 안전 보관",
                            "§e✦ §f이미 해금된 경우 중복 구매가 자동 차단됨"
                    }
            ),
            new ShopProduct(
                    "vault3", Category.UTILITY,
                    "3번 개인 창고 해금", "54칸 영구", 6000, 0xFF818CF8,
                    "300,000원 없이 3번 개인 창고(54칸) 즉시 오픈",
                    new String[]{
                            "§d✦ §f구매 즉시 /창고 3 (54칸 대형 창고) 해금",
                            "§7✦ §f최대 162칸까지 넉넉하게 아이템 수납",
                            "§e✦ §f이미 해금된 경우 중복 구매가 자동 차단됨"
                    }
            ),
            new ShopProduct(
                    "rename", Category.UTILITY,
                    "아이템 이름 염색권", "장비 커스텀", 1000, 0xFF60A5FA,
                    "손에 든 장비 이름을 색코드(&)로 자유 커스텀",
                    new String[]{
                            "§b✦ §f구매 시 이용권 +1회 · /아이템이름 <이름>",
                            "§e✦ §f&6&l나만의 검 처럼 색상 · 굵기 자유 설정",
                            "§7✦ §f인챈트 · 강화 수치 · 3D 모델 그대로 유지"
                    }
            ),
            new ShopProduct(
                    "nickticket", Category.UTILITY,
                    "이름 변경권", "표시 닉네임", 1000, 0xFF2DD4BF,
                    "서버 내 표시 닉네임(한글/영문) 자유 변경",
                    new String[]{
                            "§b✦ §f손에 들고 우클릭하여 이름 변경서 오픈",
                            "§f✦ §f한글 2~8자 / 영문 3~16자 (중복 불가)",
                            "§a✦ §f채팅 · 탭 · 스코어보드 · 칭호에 즉시 반영"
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
        super(Component.literal("귤빛마을 로열 캐시 부티크"));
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

        int cx = (int) (this.width * 0.68f);
        int cy = (int) (this.height * 0.42f);
        int[] palette = {0xFFFDE047, 0xFF38BDF8, 0xFFE879F9, 0xFFFFFFFF, this.celebAccent};

        celebParticles.clear();
        for (int i = 0; i < 96; i++) {
            CelebParticle p = new CelebParticle();
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float spd = 55f + rng.nextFloat() * 220f;
            p.x = cx + (rng.nextFloat() - 0.5f) * 28f;
            p.y = cy + (rng.nextFloat() - 0.5f) * 22f;
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd - 68f;
            p.size = 2f + rng.nextFloat() * 3.5f;
            p.col = palette[i % palette.length];
            p.maxLife = 0.78f + rng.nextFloat() * 0.85f;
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
        if (w <= 0 || h <= 0 || tex == null) return;
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0f, 0.0f, w, h, 256, 256, 256, 256);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        // 고급 사파이어 다크 비네팅
        g.fillGradient(0, 0, this.width, this.height, 0x55060818, 0x99060818);

        // 60fps 상승하는 다이아몬드/골드 보케 & 별빛 파티클 54개
        long t = Util.getMillis() - openMs;
        for (int i = 0; i < 54; i++) {
            int seed = i * 113 + 31;
            float speed = 0.013f + (i % 6) * 0.0045f;
            float sway = (float) Math.sin(t * 0.0018 + i * 0.9) * 16f;
            int px = (int) ((seed * 37 + sway + this.width) % (this.width + 20)) - 10;
            int py = this.height - (int) ((seed * 23 + t * speed) % (this.height + 24)) + 10;
            int alpha = 85 + (int) (Math.sin(t * 0.004 + i * 1.3) * 70);
            alpha = Math.max(20, Math.min(220, alpha));
            int rgb = (i % 3 == 0) ? 0x38BDF8 : (i % 3 == 1 ? 0xFDE047 : 0xE879F9);
            int col = (alpha << 24) | rgb;
            if (i % 4 == 0) {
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

        // ==================== 메인 판타지 날개 프레임 ====================
        int frameW = Math.min(this.width - 36, 536);
        int frameH = Math.min(this.height - 32, 324);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2 + 4;

        // 날개 달린 사파이어·골드 오너먼트 윈도우 프레임 (외곽 장식 포함)
        drawFullTex(g, TEX_FRAME, fx - 18, fy - 24, frameW + 36, frameH + 36);

        // ==================== 1. 상단 럭셔리 헤더 ====================
        int hdrH = 38;
        // 상단 헤더를 가로지르는 은은한 황금 광택 스위프
        float sweepPhase = ((now - openMs) % 4200L) / 4200f;
        if (sweepPhase < 0.32f) {
            float p = sweepPhase / 0.32f;
            int sx = fx + 12 + (int) ((frameW + 40) * p) - 34;
            int x1 = Math.max(fx + 12, sx);
            int x2 = Math.min(fx + frameW - 12, sx + 28);
            if (x2 > x1) {
                g.fillGradient(x1, fy + 6, x2, fy + hdrH, 0x1EFFFFFF, 0x04FDE047);
            }
        }

        // 좌측 타이틀
        g.text(this.font, "§6§l✦ §f§l귤빛마을 로열 캐시 부티크", fx + 14, fy + 10, 0xFFFFFFFF, true);
        g.text(this.font, "§7초고퀄 3D 농기계 · 전설 무기 · 한정 치장 · 편의 해금", fx + 14, fy + 22, 0xFFCBD5E1, false);

        // 우측 상단 닫기 / 충전 / 보유 지갑 (모두 곡선 필 버튼 텍스처)
        int topBtnY = fy + 10;
        int closeW = 24;
        int closeX = fx + frameW - closeW - 12;
        drawPillButton(g, TEX_BTN_RED, closeX, topBtnY, closeW, 21, "§f§l✕", mouseX, mouseY, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.7f, 0.9f);
            this.onClose();
        });

        int chargeW = 72;
        int chargeX = closeX - chargeW - 5;
        drawPillButton(g, TEX_BTN_GREEN, chargeX, topBtnY, chargeW, 21, "§f§l+ 캐시충전", mouseX, mouseY, () -> {
            GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.25f);
            openBrowserUrl(STORE_URL);
            if (this.minecraft != null && this.minecraft.keyboardHandler != null) {
                this.minecraft.keyboardHandler.setClipboard(STORE_URL);
            }
            GyulbitGachaMod.sendServerCommand("캐시 충전");
            showToast("§a🌐 브라우저로 캐시 충전 사이트를 열었습니다! (주소 복사됨)", false);
        });

        String cashText = "§b§l💎 §f§l" + fmt((long) Math.round(displayedCash)) + " §b캐시";
        int pillW = Math.max(92, this.font.width(cashText) + 18);
        int pillX = chargeX - pillW - 5;
        drawFullTex(g, TEX_TAB_SEL, pillX, topBtnY, pillW, 21);
        g.centeredText(this.font, cashText, pillX + pillW / 2, topBtnY + 6, 0xFFFFFFFF);

        // 헤더 하단 골드 디바이더
        g.fillGradient(fx + 14, fy + hdrH + 1, fx + frameW - 14, fy + hdrH + 2, 0x99FDE047, 0x2238BDF8);

        // ==================== 2. 곡선 럭셔리 카테고리 탭 바 ====================
        int tabY = fy + hdrH + 6;
        int tabH = 23;
        int tabGap = 6;
        int tabAreaW = frameW - 28;
        int tabW = (tabAreaW - tabGap * 3) / 4;
        Category[] cats = Category.values();

        int activeIdx = activeCat.ordinal();
        float targetIndX = fx + 14 + activeIdx * (tabW + tabGap);
        if (tabIndicatorX < 0) {
            tabIndicatorX = targetIndX;
            tabIndicatorW = tabW;
        } else {
            tabIndicatorX += (targetIndX - tabIndicatorX) * Math.min(1f, dt * 16f);
            tabIndicatorW += (tabW - tabIndicatorW) * Math.min(1f, dt * 16f);
        }

        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            int tx = fx + 14 + i * (tabW + tabGap);
            boolean sel = (c == activeCat);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            int ty = tabY - (hov && !sel ? 1 : 0);

            drawFullTex(g, sel ? TEX_TAB_SEL : TEX_TAB, tx, ty, tabW, tabH);
            String label = (sel ? "§6✦ §f§l" : (hov ? "§f" : "§7")) + c.label;
            g.centeredText(this.font, label, tx + tabW / 2, ty + 7, 0xFFFFFFFF);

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
        // 슬라이딩 빛나는 언더라인
        g.fill((int) tabIndicatorX + 10, tabY + tabH - 2, (int) (tabIndicatorX + tabIndicatorW) - 10, tabY + tabH, activeCat.accent);

        // ==================== 3. 본문: 좌측 일러스트 카드 목록 + 우측 쇼케이스 페데스탈 ====================
        int bodyY = tabY + tabH + 8;
        int bodyH = frameH - (bodyY - fy) - 24;
        int innerW = frameW - 28;
        int leftW = (int) (innerW * 0.48f);
        int rightW = innerW - leftW - 10;
        int leftX = fx + 14;
        int rightX = leftX + leftW + 10;

        renderProductList(g, leftX, bodyY, leftW, bodyH, mouseX, mouseY, now, dt);
        renderShowcasePanel(g, rightX, bodyY, rightW, bodyH, mouseX, mouseY, now);

        // ==================== 4. 하단 VIP 누적 진행률 바 ====================
        int footY = fy + frameH - 18;
        long tot = GyulbitGachaMod.cashTotal;
        long goal = Math.max(1L, GyulbitGachaMod.cashWhaleGoal);
        float prog = Math.min(1f, (float) tot / (float) goal);
        int barX = fx + 18;
        int barW = frameW - 36;
        g.fill(barX, footY + 3, barX + barW, footY + 12, 0xAA070B18);
        int fillW = (int) (barW * prog);
        if (fillW > 0) {
            g.fillGradient(barX, footY + 3, barX + fillW, footY + 12, 0xFFF59E0B, 0xFFFDE047);
        }
        g.fill(barX, footY + 2, barX + barW, footY + 3, 0x66FDE047);
        g.fill(barX, footY + 12, barX + barW, footY + 13, 0x66FDE047);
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
            int tw = Math.min(this.width - 40, this.font.width(toastMsg) + 38);
            int tx = (this.width - tw) / 2;
            int ty = fy + slideY - 12;
            drawFullTex(g, toastError ? TEX_BTN_RED : TEX_BTN_GREEN, tx, ty, tw, 24);
            g.centeredText(this.font, toastMsg, this.width / 2, ty + 8, 0xFFFFFFFF);
        }
    }

    private void renderProductList(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my, long now, float dt) {
        List<ShopProduct> list = getProductsInCategory(activeCat);
        int count = list.size();
        int gap = 6;
        int cardH = Math.min(54, Math.max(44, (h - gap * Math.max(0, count - 1)) / Math.max(1, count)));

        for (int i = 0; i < count; i++) {
            ShopProduct p = list.get(i);
            // 탭 전환 시 스태거 슬라이드-인 등장
            long elapsed = now - tabSwitchMs - (i * 50L);
            float enter = Math.max(0f, Math.min(1f, elapsed / 220f));
            float ease = 1f - (1f - enter) * (1f - enter) * (1f - enter);
            int enterOffY = (int) ((1f - ease) * 14f);

            int baseCy = y + i * (cardH + gap) + enterOffY;
            boolean sel = p.key().equals(selectedKey);
            boolean hov = mx >= x && mx <= x + w && my >= baseCy && my <= baseCy + cardH;

            float targetHov = (hov || sel) ? 1f : 0f;
            if (i < cardHoverAnim.length) {
                cardHoverAnim[i] += (targetHov - cardHoverAnim[i]) * Math.min(1f, dt * 14f);
            }
            float ha = (i < cardHoverAnim.length) ? cardHoverAnim[i] : targetHov;
            int cy = baseCy - (int) (ha * 2.4f);

            // 곡선 유리·골드 카드 플레이트 렌더 (네모 fill 완전 제거)
            drawFullTex(g, sel ? TEX_CARD_SEL : TEX_CARD, x, cy, w, cardH);

            // 호버/선택 시 카드 위 은은한 광택 스위프
            if (hov || sel) {
                float sp = ((now + i * 310L) % 2500L) / 2500f;
                if (sp < 0.42f) {
                    float f = sp / 0.42f;
                    int sx = x + 6 + (int) ((w + 20) * f) - 22;
                    int x1 = Math.max(x + 6, sx);
                    int x2 = Math.min(x + w - 6, sx + 20);
                    if (x2 > x1) {
                        g.fill(x1, cy + 4, x2, cy + cardH - 4, 0x16FFFFFF);
                    }
                }
            }

            // 좌측 초고퀄 풀컬러 투명 일러스트 아이콘 (호버/선택 시 살짝 확대!)
            int baseIco = cardH - 8;
            int extra = (int) (ha * 3.0f);
            int icoSz = baseIco + extra;
            int icoX = x + 8 - extra / 2;
            int icoY = cy + (cardH - icoSz) / 2;
            Identifier iconTex = ICON_TEX.get(p.key());
            drawFullTex(g, iconTex, icoX, icoY, icoSz, icoSz);

            // 상품명 + 우측 태그
            int textX = x + baseIco + 14;
            String tagStr = "§e" + p.tag();
            int tagW = this.font.width(tagStr) + 10;
            int tagX = x + w - tagW - 8;

            String titleStr = "§f§l" + trimFit(p.name(), Math.max(50, tagX - textX - 4));
            g.text(this.font, titleStr, textX, cy + 10, 0xFFFFFFFF, true);

            // 곡선 미니 태그 필
            drawFullTex(g, TEX_TAB, tagX, cy + 7, tagW, 13);
            g.centeredText(this.font, tagStr, tagX + tagW / 2, cy + 9, 0xFFFFFFFF);

            // 하단 가격 / 보유 상태
            String statusStr = getProductCardStatus(p);
            g.text(this.font, statusStr, textX, cy + cardH - 16, 0xFFFFFFFF, false);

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
                    ? "§a✔ 보유 중 §7(" + GyulbitGachaMod.cashNickColor + ")"
                    : "§b💎 " + fmt(p.price()) + " 캐시";
            case "aura" -> GyulbitGachaMod.cashAuraOwned
                    ? (GyulbitGachaMod.cashAuraOn ? "§a✔ 보유 중 · ON" : "§7✔ 보유 중 · OFF")
                    : "§b💎 " + fmt(p.price()) + " 캐시";
            case "whale" -> GyulbitGachaMod.cashWhaleUnlocked
                    ? (GyulbitGachaMod.cashWhaleActive ? "§6★ 해금 완료 · 착용 중" : "§e★ 해금 완료 · 미착용")
                    : "§7🔒 누적 50,000 캐시 보상";
            case "vault2" -> GyulbitGachaMod.cashVault2
                    ? "§a✔ 해금 완료"
                    : "§b💎 " + fmt(p.price()) + " 캐시";
            case "vault3" -> GyulbitGachaMod.cashVault3
                    ? "§a✔ 해금 완료"
                    : "§b💎 " + fmt(p.price()) + " 캐시";
            case "rename" -> "§b💎 " + fmt(p.price()) + " 캐시 §7(보유 " + GyulbitGachaMod.cashRenameCnt + "회)";
            default -> "§b💎 " + fmt(p.price()) + " 캐시";
        };
    }

    private void renderShowcasePanel(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my, long now) {
        ShopProduct p = getSelectedProduct();
        // 곡선 아치형 천체 쇼케이스 패널 텍스처
        drawFullTex(g, TEX_SHOWCASE, x, y, w, h);

        // ==================== 상단 대형 부유 일러스트 쇼케이스 ====================
        int cx = x + w / 2;
        int pedCenterY = y + 48;
        double t = (now - openMs) / 1000.0;

        // 이중 회전 마법 오라 링
        drawRotatingMagicRing(g, cx, pedCenterY + 6, 40, t * 0.85, p.accentCol(), 16);
        drawRotatingMagicRing(g, cx, pedCenterY + 6, 28, -t * 1.35, 0xFFFDE047, 12);

        // 대형 74x74 풀컬러 투명 일러스트 (부드럽게 부유)
        int bobY = (int) (Math.sin(t * 2.6) * 4.2);
        int heroSz = Math.min(76, Math.max(60, h / 3));
        int hx = cx - heroSz / 2;
        int hy = pedCenterY - heroSz / 2 + bobY;
        Identifier heroTex = ICON_TEX.get(p.key());
        drawFullTex(g, heroTex, hx, hy, heroSz, heroSz);

        // ==================== 상품 상세 설명 (줄바꿈 지원 · 절대 잘림 없음) ====================
        int infoY = y + heroSz + 18;
        g.centeredText(this.font, "§f§l" + p.name(), cx, infoY, 0xFFFFFFFF);
        g.centeredText(this.font, "§e" + p.subtitle(), cx, infoY + 12, 0xFFFDE68A);
        g.fillGradient(x + 18, infoY + 24, x + w - 18, infoY + 25, 0x22FDE047, 0x99FDE047);

        int perkY = infoY + 30;
        int maxPerkW = w - 24;
        int maxPerkBottom = y + h - 48;
        for (String line : p.perks()) {
            if (perkY > maxPerkBottom) break;
            perkY = drawWrappedLine(g, line, x + 13, perkY, maxPerkW, 11);
            perkY += 2;
        }

        // ==================== 하단 인터랙션 액션 영역 (곡선 필 버튼) ====================
        int actY = y + h - 40;
        int actW = w - 24;
        int actX = x + 12;

        // 1) 닉네임 색상 보유 중 -> 8색 원클릭 컬러 팔레트
        if ("nickcolor".equals(p.key()) && GyulbitGachaMod.cashNickOwned) {
            g.centeredText(this.font, "§d§l🎨 클릭해서 닉네임 색상 즉시 적용!", cx, actY - 12, 0xFFFFFFFF);
            int swGap = 4;
            int swW = (actW - swGap * 3) / 4;
            int swH = 17;
            for (int i = 0; i < NICK_COLORS.size(); i++) {
                ColorSwatch sw = NICK_COLORS.get(i);
                int row = i / 4;
                int col = i % 4;
                int sx = actX + col * (swW + swGap);
                int sy = actY + row * (swH + 3);
                boolean isCur = sw.name().equals(GyulbitGachaMod.cashNickColor)
                        || sw.id().equals(GyulbitGachaMod.cashNickColor)
                        || (sw.id().equals("reset") && "기본".equals(GyulbitGachaMod.cashNickColor));
                boolean hov = mx >= sx && mx <= sx + swW && my >= sy && my <= sy + swH;
                drawFullTex(g, isCur ? TEX_TAB_SEL : TEX_TAB, sx, sy - (hov ? 1 : 0), swW, swH);
                g.fill(sx + 5, sy + 5, sx + 9, sy + swH - 5, 0xFF000000 | sw.rgb());
                g.text(this.font, sw.chatCode() + trimFit(sw.name(), swW - 14), sx + 12, sy + 5, 0xFFFFFFFF, false);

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
            drawPillButton(g, on ? TEX_BTN_GREEN : TEX_TAB, actX, actY + 4, actW, 28,
                    on ? "§f§l✨ 귤빛 오라 링 [ON] §7(클릭 끄기)" : "§7§l✨ 귤빛 오라 링 [OFF] §a(클릭 켜기)",
                    mx, my, () -> {
                        GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, on ? 0.9f : 1.3f);
                        GyulbitGachaMod.sendServerCommand("캐시토글 aura");
                    });
            return;
        }

        // 3) [👑현질러] 특별 칭호
        if ("whale".equals(p.key())) {
            if (GyulbitGachaMod.cashWhaleUnlocked) {
                boolean active = GyulbitGachaMod.cashWhaleActive;
                drawPillButton(g, active ? TEX_BTN_GOLD : TEX_TAB_SEL, actX, actY + 4, actW, 28,
                        active ? "§f§l👑 [현질러] 착용 중 §7(클릭 해제)" : "§e§l👑 [현질러] 칭호 장착하기",
                        mx, my, () -> {
                            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.75f, 1.2f);
                            GyulbitGachaMod.sendServerCommand("캐시토글 whale");
                        });
            } else {
                drawPillButton(g, TEX_TAB, actX, actY + 4, actW, 28,
                        "§7🔒 누적 50,000 캐시 달성 시 자동 해금",
                        mx, my, () -> {
                            GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                            showToast("§e누적 50,000 캐시 충전 시 자동으로 해금됩니다!", false);
                        });
            }
            return;
        }

        // 4) 이미 해금된 2/3번 창고
        if (("vault2".equals(p.key()) && GyulbitGachaMod.cashVault2) || ("vault3".equals(p.key()) && GyulbitGachaMod.cashVault3)) {
            drawPillButton(g, TEX_BTN_GREEN, actX, actY + 4, actW, 28,
                    "§f§l✔ 이미 해금 완료된 창고입니다",
                    mx, my, () -> GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.6f, 1.1f));
            return;
        }

        // 5) 일반 직구매 버튼 (2단계 안전 확인 모핑 + 잔액 부족 시 흔들림)
        boolean canAfford = GyulbitGachaMod.playerCash >= p.price();
        boolean confirming = p.key().equals(confirmKey) && now <= confirmUntilMs;
        int shakeX = (now < shakeUntilMs) ? (int) (Math.sin(now * 0.08) * 5) : 0;

        String btnLabel;
        Identifier btnTex;
        if (!canAfford) {
            btnLabel = "§f캐시 부족 §7(필요: " + fmt(p.price()) + " 캐시)";
            btnTex = TEX_BTN_RED;
        } else if (confirming) {
            btnLabel = "§f§l✔ 정말 구매할까요? (" + fmt(p.price()) + " 캐시 확정)";
            btnTex = TEX_BTN_GOLD;
        } else {
            btnLabel = "§f§l💎 " + fmt(p.price()) + " 캐시로 즉시 구매";
            btnTex = TEX_BTN_BUY;
        }

        final ShopProduct targetProd = p;
        drawPillButton(g, btnTex, actX + shakeX, actY + 4, actW, 28, btnLabel, mx, my, () -> {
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

    private int drawWrappedLine(GuiGraphicsExtractor g, String text, int x, int y, int maxW, int lineH) {
        if (this.font.width(text) <= maxW) {
            g.text(this.font, text, x, y, 0xFFE2E8F0, false);
            return y + lineH;
        }
        StringBuilder cur = new StringBuilder();
        String lastColor = "§f";
        String[] words = text.split(" ");
        int cy = y;
        for (String w : words) {
            String candidate = cur.isEmpty() ? w : (cur + " " + w);
            if (!cur.isEmpty() && this.font.width(candidate) > maxW) {
                g.text(this.font, cur.toString(), x, cy, 0xFFE2E8F0, false);
                cy += lineH;
                cur = new StringBuilder(lastColor).append("  ").append(w);
            } else {
                if (!cur.isEmpty()) cur.append(" ");
                cur.append(w);
            }
            int idx = w.lastIndexOf('§');
            if (idx >= 0 && idx + 1 < w.length()) {
                lastColor = w.substring(idx, idx + 2);
            }
        }
        if (!cur.isEmpty()) {
            g.text(this.font, cur.toString(), x, cy, 0xFFE2E8F0, false);
            cy += lineH;
        }
        return cy;
    }

    private void drawPillButton(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h,
                                String label, int mx, int my, Runnable onClick) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int dy = hover ? -1 : 0;
        drawFullTex(g, tex, x, y + dy, w, h);
        if (hover) {
            g.fill(x + 8, y + dy + 2, x + w - 8, y + dy + h / 2, 0x1AFFFFFF);
        }
        g.centeredText(this.font, label, x + w / 2, y + dy + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new HitRect(x, y, w, h, onClick));
    }

    private void drawRotatingMagicRing(GuiGraphicsExtractor g, int cx, int cy, int r, double angleOffset, int rgb, int dots) {
        for (int i = 0; i < dots; i++) {
            double a = angleOffset + (Math.PI * 2.0 * i / dots);
            int px = cx + (int) (Math.cos(a) * r);
            int py = cy + (int) (Math.sin(a) * r * 0.48);
            int alpha = 105 + (int) ((Math.sin(a * 2.0) + 1.0) * 65);
            int col = (Math.min(255, alpha) << 24) | (rgb & 0xFFFFFF);
            int sz = (i % 3 == 0) ? 3 : 2;
            g.fill(px, py, px + sz, py + sz, col);
        }
    }

    private void renderCelebrationOverlay(GuiGraphicsExtractor g, long now, float dt) {
        long elapsed = now - celebStartMs;
        if (celebStartMs <= 0L || elapsed > 2200L) return;

        int cx = (int) (this.width * 0.68f);
        int cy = (int) (this.height * 0.42f);

        if (elapsed < 750L) {
            float p = elapsed / 750f;
            int r = (int) (20 + p * 130);
            int alpha = (int) ((1f - p) * 200);
            drawRotatingMagicRing(g, cx, cy, r, p * 2.0, (alpha << 24) | (celebAccent & 0xFFFFFF), 30);
            if (elapsed > 120L) {
                float p2 = (elapsed - 120L) / 630f;
                int r2 = (int) (14 + p2 * 98);
                int a2 = (int) ((1f - p2) * 180);
                drawRotatingMagicRing(g, cx, cy, r2, -p2 * 2.5, (a2 << 24) | 0xFFFFFF, 24);
            }
        }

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

        if (elapsed < 1900L && !celebItemName.isEmpty()) {
            float fade = (elapsed > 1400L) ? Math.max(0f, 1f - (elapsed - 1400L) / 500f) : Math.min(1f, elapsed / 180f);
            String msg = "§6§l✦ 구매 완료! §f§l" + celebItemName + " §e지급됨 ✦";
            int bw = this.font.width(msg) + 42;
            int bx = (this.width - bw) / 2;
            int by = this.height - 52 - (int) ((1f - fade) * 8);
            drawFullTex(g, TEX_BTN_GOLD, bx, by, bw, 25);
            g.centeredText(this.font, msg, this.width / 2, by + 8, 0xFFFFFFFF);
        }
    }

    private String trimFit(String s, int maxW) {
        if (this.font.width(s) <= maxW) return s;
        String out = s;
        while (out.length() > 1 && this.font.width(out + "..") > maxW) {
            out = out.substring(0, out.length() - 1);
        }
        return out + "..";
    }

    private static void openBrowserUrl(String url) {
        try {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (os.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else {
                new ProcessBuilder("xdg-open", url).start();
            }
        } catch (Exception ignored) {}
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
