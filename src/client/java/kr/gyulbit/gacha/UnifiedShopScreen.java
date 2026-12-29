package kr.gyulbit.gacha;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 귤빛마을 통합 상점 (힐링 마인팜 마켓 테마 · 2단 카테고리 · 실시간 검색 · 수량 입력 · 60fps 애니메이션)
 * - 치장품을 제외한 모든 서버 상점을 NPC 1명 + 하나의 깔끔한 화면으로 통합
 */
public class UnifiedShopScreen extends Screen {
    public record ShopItemEntry(
            String id,
            String cat,
            String subCat,
            String name,
            long buyPrice,
            long sellPrice,
            String shopKey,
            String slotKey,
            String desc
    ) {}

    private record MainCat(String id, String label, int accentRgb) {}

    private static final List<MainCat> MAIN_CATS = List.of(
            new MainCat("farm", "🌾 농사", 0xFF22C55E),
            new MainCat("mine", "⛏ 광물·채굴", 0xFF38BDF8),
            new MainCat("weapon", "⚔ 무기·장비", 0xFFF43F5E),
            new MainCat("build", "🧱 건축·블록", 0xFFF59E0B),
            new MainCat("cook", "🍳 요리·재료", 0xFFFB923C),
            new MainCat("util", "✨ 편의·기타", 0xFFA855F7)
    );

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_unified_shop.png");

    private final List<ShopItemEntry> allItems = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> burstParticles = new ArrayList<>();

    private String activeMainCat = "farm";
    private String activeSubCat = "전체";
    private String selectedId = "";
    private int page = 0;

    private EditBox searchBox;
    private EditBox qtyBox;
    private String lastSearch = "";

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public UnifiedShopScreen(List<ShopItemEntry> items, String initCat) {
        super(Component.literal("귤빛마을 통합 상점"));
        if (items != null) this.allItems.addAll(items);
        if (initCat != null && !initCat.isEmpty()) this.activeMainCat = initCat;
        ensureSelection();
    }

    public void updateItems(List<ShopItemEntry> items) {
        this.allItems.clear();
        if (items != null) this.allItems.addAll(items);
        ensureSelection();
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 2600;
    }

    public void triggerTradeBurst() {
        int[] pal = {0xFDE047, 0x34D399, 0xFBBF24, 0xFFFFFF};
        GyulUiKit.spawnBurst(burstParticles, this.width * 0.68f, this.height * 0.56f, 44, pal);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int frameW = Math.min(this.width - 24, 520);
        int frameH = Math.min(this.height - 20, 310);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2;

        // 상단 검색창
        int searchW = Math.min(138, Math.max(90, frameW / 4));
        this.searchBox = new EditBox(this.font, fx + frameW - searchW - 34, fy + 10, searchW, 18, Component.literal("검색"));
        this.searchBox.setMaxLength(32);
        this.searchBox.setValue(lastSearch);
        this.addRenderableWidget(this.searchBox);

        // 우측 수량 입력칸
        int leftW = (int) (frameW * 0.56);
        int rightX = fx + 12 + leftW + 8;
        int rightW = frameW - 24 - leftW - 8;
        int qtyY = fy + frameH - 84;
        this.qtyBox = new EditBox(this.font, rightX + 12, qtyY, Math.max(54, rightW - 24), 18, Component.literal("수량"));
        this.qtyBox.setMaxLength(5);
        this.qtyBox.setValue("1");
        this.addRenderableWidget(this.qtyBox);
    }

    @Override
    public void removed() {
        super.removed();
        if (GyulbitGachaMod.activeShopScreen == this) {
            GyulbitGachaMod.activeShopScreen = null;
        }
    }

    private List<String> getSubCategories(String mainCat) {
        Set<String> set = new LinkedHashSet<>();
        set.add("전체");
        if ("farm".equals(mainCat)) {
            set.add("일반 농작물");
            set.add("커스텀 작물");
            set.add("화분·스프링클러");
            set.add("농기계·연료");
        }
        for (ShopItemEntry it : allItems) {
            if (mainCat.equals(it.cat()) && it.subCat() != null && !it.subCat().isEmpty()) {
                set.add(it.subCat());
            }
        }
        return new ArrayList<>(set);
    }

    private List<ShopItemEntry> getFilteredItems() {
        String q = (searchBox != null) ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        List<ShopItemEntry> out = new ArrayList<>();
        for (ShopItemEntry it : allItems) {
            if (!q.isEmpty()) {
                if (it.name().toLowerCase(Locale.ROOT).contains(q)
                        || it.subCat().toLowerCase(Locale.ROOT).contains(q)
                        || it.desc().toLowerCase(Locale.ROOT).contains(q)) {
                    out.add(it);
                }
            } else {
                if (!activeMainCat.equals(it.cat())) continue;
                if (!"전체".equals(activeSubCat) && !activeSubCat.equals(it.subCat())) continue;
                out.add(it);
            }
        }
        return out;
    }

    private void ensureSelection() {
        List<ShopItemEntry> list = getFilteredItems();
        if (list.isEmpty()) {
            selectedId = "";
            return;
        }
        for (ShopItemEntry it : list) {
            if (it.id().equals(selectedId)) return;
        }
        selectedId = list.get(0).id();
    }

    private ShopItemEntry getSelectedItem(List<ShopItemEntry> list) {
        for (ShopItemEntry it : list) {
            if (it.id().equals(selectedId)) return it;
        }
        return list.isEmpty() ? null : list.get(0);
    }

    private int getQty() {
        if (qtyBox == null) return 1;
        try {
            int q = Integer.parseInt(qtyBox.getValue().trim());
            return Math.max(1, Math.min(2304, q));
        } catch (Exception e) {
            return 1;
        }
    }

    private void setQty(int q) {
        if (qtyBox != null) qtyBox.setValue(String.valueOf(Math.max(1, q)));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x66120D08, 0xAA0C0A07);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE047, 0xFB923C, 0x86EFAC, 42);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        float openProg = GyulUiKit.easeOutCubic((now - openMs) / 260f);
        int yOff = (int) ((1f - openProg) * 14f);

        double targetMoney = GyulbitGachaMod.playerMoney;
        displayedMoney += (targetMoney - displayedMoney) * Math.min(1.0, dt * 11.0);
        if (Math.abs(targetMoney - displayedMoney) < 1.0) displayedMoney = targetMoney;

        if (searchBox != null && !searchBox.getValue().equals(lastSearch)) {
            lastSearch = searchBox.getValue();
            page = 0;
            ensureSelection();
        }

        int frameW = Math.min(this.width - 24, 520);
        int frameH = Math.min(this.height - 20, 310);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2 + yOff;

        // 메인 힐링 마인팜 우드·크림·글래스 프레임
        GyulUiKit.drawGlassPanel(g, fx, fy, frameW, frameH, 0xE6221912, 0xEE14100C, 0xDDE5B869, 0xFFF59E0B);

        // 상단 헤더
        g.text(this.font, "§6§l🍊 §f§l귤빛마을 통합 상점", fx + 14, fy + 10, 0xFFFFFFFF, true);
        g.text(this.font, "§e보유 소지금: §f§l" + GyulUiKit.fmt((long) displayedMoney) + "원", fx + 14, fy + 22, 0xFFFDE68A, false);

        // 검색 아이콘 라벨 & 닫기 버튼
        int searchW = Math.min(138, Math.max(90, frameW / 4));
        int sx = fx + frameW - searchW - 34;
        g.text(this.font, "§7🔍", sx - 13, fy + 15, 0xFFCBD5E1, false);
        int closeX = fx + frameW - 26;
        int closeY = fy + 9;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 18 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 18, 18, "✕", 0xDD991B1B, 0xDD5B1010, 0xFFFCA5A5, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 18, 18, this::onClose));

        // 1단 대분류 탭 (6개)
        int tabY = fy + 36;
        int tabGap = 4;
        int tabW = (frameW - 24 - tabGap * (MAIN_CATS.size() - 1)) / MAIN_CATS.size();
        for (int i = 0; i < MAIN_CATS.size(); i++) {
            MainCat mc = MAIN_CATS.get(i);
            int tx = fx + 12 + i * (tabW + tabGap);
            boolean sel = mc.id().equals(activeMainCat);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + 21;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tabW, 21, mc.label(), mc.accentRgb(), sel, hov);
            hits.add(new GyulUiKit.HitRect(tx, tabY, tabW, 21, () -> {
                if (!activeMainCat.equals(mc.id())) {
                    activeMainCat = mc.id();
                    activeSubCat = "전체";
                    page = 0;
                    ensureSelection();
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.55f, 1.25f);
                }
            }));
        }

        // 2단 소분류 서브탭
        List<String> subs = getSubCategories(activeMainCat);
        int subY = tabY + 25;
        int subX = fx + 12;
        int maxSubRight = fx + frameW - 12;
        for (String sc : subs) {
            int sw = Math.min(92, Math.max(46, this.font.width(sc) + 16));
            if (subX + sw > maxSubRight) break;
            boolean sel = sc.equals(activeSubCat);
            boolean hov = mouseX >= subX && mouseX <= subX + sw && mouseY >= subY && mouseY <= subY + 17;
            GyulUiKit.drawTabPill(g, this.font, subX, subY, sw, 17, sc, 0xFFF59E0B, sel, hov);
            int cx = subX;
            hits.add(new GyulUiKit.HitRect(cx, subY, sw, 17, () -> {
                activeSubCat = sc;
                page = 0;
                ensureSelection();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.45f, 1.35f);
            }));
            subX += sw + 4;
        }

        // 좌측 아이템 목록 + 우측 상세 패널 영역
        int bodyY = subY + 22;
        int bodyH = frameH - (bodyY - fy) - 10;
        int leftW = (int) (frameW * 0.56);
        int leftX = fx + 12;
        int rightX = leftX + leftW + 8;
        int rightW = frameW - 24 - leftW - 8;

        GyulUiKit.drawGlassPanel(g, leftX, bodyY, leftW, bodyH, 0xAA17120E, 0xCC110D0A, 0x66E5B869, 0);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xBB1C1510, 0xDD120E0A, 0x99F59E0B, 0xFFFBBF24);

        List<ShopItemEntry> filtered = getFilteredItems();
        int cardH = 32;
        int cardGap = 4;
        int perPage = Math.max(1, (bodyH - 30) / (cardH + cardGap));
        int maxPage = Math.max(0, (filtered.size() - 1) / perPage);
        if (page > maxPage) page = maxPage;

        if (filtered.isEmpty()) {
            g.centeredText(this.font, "§7해당 카테고리에 등록된 상품이 없습니다.", leftX + leftW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
        } else {
            int start = page * perPage;
            int end = Math.min(filtered.size(), start + perPage);
            for (int i = start; i < end; i++) {
                ShopItemEntry it = filtered.get(i);
                int idx = i - start;
                int cy = bodyY + 6 + idx * (cardH + cardGap);
                int cx = leftX + 6;
                int cw = leftW - 12;
                boolean sel = it.id().equals(selectedId);
                boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + cardH;
                int lift = hov ? -1 : 0;

                int cTop = sel ? 0xDD4B2E14 : (hov ? 0xCC332316 : 0xAA211811);
                int cBot = sel ? 0xEE2D1B0C : (hov ? 0xCC241810 : 0xBB17110C);
                int cBdr = sel ? 0xFFFDE047 : (hov ? 0xAAF59E0B : 0x5578716C);

                GyulUiKit.fillRounded(g, cx, cy + lift, cw, cardH, cTop, cBot);
                GyulUiKit.drawRoundedBorder(g, cx, cy + lift, cw, cardH, cBdr);

                g.text(this.font, GyulUiKit.trimFit(this.font, "§f§l" + it.name(), cw - 86), cx + 8, cy + lift + 6, 0xFFFFFFFF, true);
                String badge = "§7[" + it.subCat() + "]";
                g.text(this.font, badge, cx + cw - this.font.width(badge) - 8, cy + lift + 6, 0xFFCBD5E1, false);

                String priceLine = "";
                if (it.buyPrice() > 0) priceLine += "§a구매 " + GyulUiKit.fmt(it.buyPrice()) + "원";
                if (it.sellPrice() > 0) {
                    if (!priceLine.isEmpty()) priceLine += " §8| ";
                    priceLine += "§e판매 " + GyulUiKit.fmt(it.sellPrice()) + "원";
                }
                g.text(this.font, GyulUiKit.trimFit(this.font, priceLine, cw - 16), cx + 8, cy + lift + 19, 0xFFFFFFFF, false);

                hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> {
                    selectedId = it.id();
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.5f, 1.3f);
                }));
            }
        }

        // 하단 페이지 컨트롤
        int pgY = bodyY + bodyH - 22;
        boolean prevEn = page > 0;
        boolean nextEn = page < maxPage;
        boolean prevH = mouseX >= leftX + 8 && mouseX <= leftX + 58 && mouseY >= pgY && mouseY <= pgY + 16;
        boolean nextH = mouseX >= leftX + leftW - 58 && mouseX <= leftX + leftW - 8 && mouseY >= pgY && mouseY <= pgY + 16;
        GyulUiKit.drawPillButton(g, this.font, leftX + 8, pgY, 50, 16, "◀ 이전", 0xCC3B2A1A, 0xCC241910, 0xAAFB923C, prevH, prevEn);
        GyulUiKit.drawPillButton(g, this.font, leftX + leftW - 58, pgY, 50, 16, "다음 ▶", 0xCC3B2A1A, 0xCC241910, 0xAAFB923C, nextH, nextEn);
        g.centeredText(this.font, "§e" + (page + 1) + " §7/ §f" + (maxPage + 1) + " §8(" + filtered.size() + "종)", leftX + leftW / 2, pgY + 4, 0xFFFFFFFF);
        if (prevEn) hits.add(new GyulUiKit.HitRect(leftX + 8, pgY, 50, 16, () -> { page--; GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.2f); }));
        if (nextEn) hits.add(new GyulUiKit.HitRect(leftX + leftW - 58, pgY, 50, 16, () -> { page++; GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.2f); }));

        // 우측 상세 & 거래 패널
        ShopItemEntry selItem = getSelectedItem(filtered);
        if (selItem != null) {
            int qty = getQty();
            g.centeredText(this.font, GyulUiKit.trimFit(this.font, "§6§l✦ " + selItem.name(), rightW - 14), rightX + rightW / 2, bodyY + 10, 0xFFFFFFFF);
            g.centeredText(this.font, "§7카테고리: §f" + selItem.subCat(), rightX + rightW / 2, bodyY + 23, 0xFFCBD5E1);

            if (selItem.desc() != null && !selItem.desc().isEmpty()) {
                g.centeredText(this.font, GyulUiKit.trimFit(this.font, "§e" + selItem.desc(), rightW - 16), rightX + rightW / 2, bodyY + 37, 0xFFFDE68A);
            }

            // 단가/총액 카드
            int infoY = bodyY + 52;
            GyulUiKit.fillRounded(g, rightX + 10, infoY, rightW - 20, 42, 0xBB251B12, 0xCC18120C);
            GyulUiKit.drawRoundedBorder(g, rightX + 10, infoY, rightW - 20, 42, 0x66FBBF24);
            String buyTxt = selItem.buyPrice() > 0 ? "§a구매 총액: §f" + GyulUiKit.fmt(selItem.buyPrice() * qty) + "원" : "§8구매 불가 상품";
            String sellTxt = selItem.sellPrice() > 0 ? "§e판매 예상: §f" + GyulUiKit.fmt(selItem.sellPrice() * qty) + "원" : "§8판매 불가 상품";
            g.text(this.font, GyulUiKit.trimFit(this.font, buyTxt, rightW - 32), rightX + 18, infoY + 8, 0xFFFFFFFF, false);
            g.text(this.font, GyulUiKit.trimFit(this.font, sellTxt, rightW - 32), rightX + 18, infoY + 24, 0xFFFFFFFF, false);

            // 수량 빠른 프리셋 버튼 (1 / 16 / 64)
            int preY = fy + frameH - 106;
            int preW = (rightW - 28) / 3;
            int[] presets = {1, 16, 64};
            for (int i = 0; i < 3; i++) {
                int pv = presets[i];
                int px = rightX + 10 + i * (preW + 4);
                boolean ph = mouseX >= px && mouseX <= px + preW && mouseY >= preY && mouseY <= preY + 16;
                GyulUiKit.drawPillButton(g, this.font, px, preY, preW, 16, pv + "개", 0xCC3A2A1A, 0xCC24190F, 0xAAF59E0B, ph, true);
                hits.add(new GyulUiKit.HitRect(px, preY, preW, 16, () -> {
                    setQty(pv);
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.45f, 1.35f);
                }));
            }

            // 구매 / 판매 버튼
            int btnY = fy + frameH - 60;
            int halfW = (rightW - 24) / 2;
            boolean canBuy = selItem.buyPrice() > 0;
            boolean canSell = selItem.sellPrice() > 0;
            boolean buyH = mouseX >= rightX + 10 && mouseX <= rightX + 10 + halfW && mouseY >= btnY && mouseY <= btnY + 22;
            boolean sellH = mouseX >= rightX + 14 + halfW && mouseX <= rightX + 14 + halfW * 2 && mouseY >= btnY && mouseY <= btnY + 22;

            GyulUiKit.drawPillButton(g, this.font, rightX + 10, btnY, halfW, 22, "🛒 구매하기", 0xEE15803D, 0xEE14532D, 0xFF86EFAC, buyH, canBuy);
            GyulUiKit.drawPillButton(g, this.font, rightX + 14 + halfW, btnY, halfW, 22, "💰 판매하기", 0xEEB45309, 0xEE78350F, 0xFFFDE047, sellH, canSell);

            if (canBuy) {
                hits.add(new GyulUiKit.HitRect(rightX + 10, btnY, halfW, 22, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_shop_act buy " + selItem.id() + " " + getQty())));
            }
            if (canSell) {
                hits.add(new GyulUiKit.HitRect(rightX + 14 + halfW, btnY, halfW, 22, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_shop_act sell " + selItem.id() + " " + getQty())));
            }

            // 보유분 전체 판매 버튼
            int allY = fy + frameH - 34;
            boolean allH = mouseX >= rightX + 10 && mouseX <= rightX + rightW - 10 && mouseY >= allY && mouseY <= allY + 20;
            GyulUiKit.drawPillButton(g, this.font, rightX + 10, allY, rightW - 20, 20, "⚡ 보유분 전체 판매", 0xEE7C2D12, 0xEE431407, 0xFFFDBA74, allH, canSell);
            if (canSell) {
                hits.add(new GyulUiKit.HitRect(rightX + 10, allY, rightW - 20, 20, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_shop_act sellall " + selItem.id() + " 1")));
            }
        } else {
            g.centeredText(this.font, "§7왼쪽에서 상품을 선택하세요", rightX + rightW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
        }

        // EditBox 렌더링 (super)
        super.extractRenderState(g, mouseX, mouseY, delta);

        // 축하 파티클 & 토스트
        GyulUiKit.updateAndDrawBurst(g, burstParticles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY > 0 && page > 0) {
            page--;
            return true;
        } else if (scrollY < 0) {
            page++;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x();
        double my = event.y();
        for (int i = hits.size() - 1; i >= 0; i--) {
            GyulUiKit.HitRect r = hits.get(i);
            if (r.contains(mx, my)) {
                r.action().run();
                return true;
            }
        }
        return false;
    }
}
