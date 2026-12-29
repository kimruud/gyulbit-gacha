package kr.gyulbit.gacha;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 귤빛마을 유저 경매장 60fps UI (전체 매물 / 내 등록 목록 / 손에 든 아이템 등록 + 판매자 실제 머리)
 */
public class AuctionScreen extends Screen {
    public record AuctionEntry(
            String id,
            String itemName,
            int amount,
            long price,
            String sellerName,
            String timeStr,
            boolean isMine,
            String extraInfo
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_auction.png");

    private final List<AuctionEntry> entries = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "browse"; // browse | mine | sell
    private String selectedId = "";
    private int page = 0;

    private EditBox priceBox;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public AuctionScreen(List<AuctionEntry> list, String initTab) {
        super(Component.literal("귤빛 유저 경매장"));
        if (list != null) this.entries.addAll(list);
        if ("mine".equals(initTab) || "sell".equals(initTab)) this.activeTab = initTab;
        ensureSelection();
    }

    public void updateEntries(List<AuctionEntry> list, String toast, boolean isErr, boolean celebrate) {
        if (list != null) {
            this.entries.clear();
            this.entries.addAll(list);
        }
        ensureSelection();
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celebrate) {
            int[] pal = {0xFBBF24, 0xF59E0B, 0xFEF08A, 0xFB7185, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.62f, this.height * 0.45f, 48, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.75f, 1.3f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3500L;
    }

    private List<AuctionEntry> filtered() {
        List<AuctionEntry> out = new ArrayList<>();
        for (AuctionEntry e : entries) {
            if ("mine".equals(activeTab)) {
                if (e.isMine()) out.add(e);
            } else {
                out.add(e);
            }
        }
        return out;
    }

    private int myListingCount() {
        int c = 0;
        for (AuctionEntry e : entries) if (e.isMine()) c++;
        return c;
    }

    private void ensureSelection() {
        List<AuctionEntry> list = filtered();
        if (list.isEmpty()) { selectedId = ""; page = 0; return; }
        for (AuctionEntry e : list) if (e.id().equals(selectedId)) return;
        selectedId = list.get(0).id();
    }

    private AuctionEntry getSelected() {
        for (AuctionEntry e : filtered()) if (e.id().equals(selectedId)) return e;
        return null;
    }

    @Override
    protected void init() {
        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(390, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        this.priceBox = new EditBox(this.font, px + panelW / 2 - 110, py + 236, 220, 22, Component.literal("판매 가격(원)"));
        this.priceBox.setMaxLength(12);
        this.priceBox.setHint(Component.literal("판매할 가격 입력 (예: 50000)"));
        this.addRenderableWidget(this.priceBox);
        updateWidgetVis();
    }

    private void updateWidgetVis() {
        if (priceBox != null) {
            boolean show = "sell".equals(activeTab);
            priceBox.visible = show;
            priceBox.active = show;
        }
    }

    private static String koItemName(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String t = raw.trim();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch >= 0xAC00 && ch <= 0xD7A3) return t;
        }
        String key = t.toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
        net.minecraft.locale.Language lang = net.minecraft.locale.Language.getInstance();
        if (lang.has("item.minecraft." + key)) return lang.getOrDefault("item.minecraft." + key);
        if (lang.has("block.minecraft." + key)) return lang.getOrDefault("block.minecraft." + key);
        if (key.endsWith("s")) {
            String sing = key.substring(0, key.length() - 1);
            if (lang.has("item.minecraft." + sing)) return lang.getOrDefault("item.minecraft." + sing);
            if (lang.has("block.minecraft." + sing)) return lang.getOrDefault("block.minecraft." + sing);
        }
        return t;
    }

    private void drawPlayerAvatar(GuiGraphicsExtractor g, String name, int x, int y, int sz) {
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
        GyulUiKit.fillRoundedR(g, x - 2, y - 2, sz + 4, sz + 4, 5, 0xFF3A1A1F, 0xFF1F0C10);
        GyulUiKit.drawRoundedBorderR(g, x - 2, y - 2, sz + 4, sz + 4, 5, 0xFFFBBF24);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, sz);
        } else {
            g.fill(x, y, x + sz, y + sz, 0xFF2E1A22);
            String init = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "?";
            g.centeredText(this.font, init, x + sz / 2, y + (sz - 8) / 2, 0xFFFDE68A);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        displayedMoney += (GyulbitGachaMod.playerMoney - displayedMoney) * Math.min(1.0, dt * 10.0);

        hits.clear();
        updateWidgetVis();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x8612090C);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFBBF24, 0xFB7185, 0xFDE68A, 22);

        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(390, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 상단 헤더
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD241118, 0xDD160A0E, 0xFFFBBF24, 0xFFF59E0B);
        g.text(this.font, "🏛 귤빛마을 로얄 유저 경매장", px + 14, py - 26, 0xFFFDE68A, true);
        String moneyStr = "보유 소지금: " + GyulUiKit.fmtWon(Math.round(displayedMoney));
        g.text(this.font, moneyStr, px + panelW - this.font.width(moneyStr) - 44, py - 26, 0xFF6EE7B7, true);

        int closeX = px + panelW - 30;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF7F1D1D, 0xFF450A0A, 0xFFEF4444, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        // 탭 바
        int tabY = py + 2;
        int tabH = 26;
        String[][] tabs = {
                {"browse", "🏛 전체 매물 (" + entries.size() + ")"},
                {"mine", "📦 내 등록 (" + myListingCount() + "/5)"},
                {"sell", "➕ 손에 든 아이템 등록"}
        };
        int tabW = 165;
        for (int i = 0; i < tabs.length; i++) {
            int tx = px + 4 + i * (tabW + 8);
            boolean sel = tabs[i][0].equals(activeTab);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tabW, tabH, tabs[i][1], 0xFBBF24, sel, hov);
            final String k = tabs[i][0];
            hits.add(new GyulUiKit.HitRect(tx, tabY, tabW, tabH, () -> {
                activeTab = k;
                page = 0;
                ensureSelection();
                updateWidgetVis();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
            }));
        }

        int refX = px + panelW - 82;
        boolean refHov = mouseX >= refX && mouseX <= refX + 78 && mouseY >= tabY && mouseY <= tabY + tabH;
        GyulUiKit.drawPillButton(g, this.font, refX, tabY, 78, tabH, "🔄 갱신", 0xFF1F2937, 0xFF111827, 0xFF64748B, refHov, true);
        hits.add(new GyulUiKit.HitRect(refX, tabY, 78, tabH, () -> {
            GyulbitGachaMod.sendServerCommand("gyul_ah_open " + activeTab);
        }));

        int bodyY = py + 36;
        int bodyH = panelH - 40;

        if ("sell".equals(activeTab)) {
            drawSellTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else {
            drawBrowseTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawSellTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD8211017, 0xD813090D, 0xAAFBBF24, 0xFFFBBF24);
        int cx = px + panelW / 2;

        g.centeredText(this.font, "✦ 손에 들고 있는 아이템을 경매장에 등록하세요 ✦", cx, bodyY + 18, 0xFFFDE68A);

        Minecraft mc = Minecraft.getInstance();
        ItemStack hand = (mc != null && mc.player != null) ? mc.player.getMainHandItem() : ItemStack.EMPTY;
        boolean hasItem = hand != null && !hand.isEmpty();

        // 아이템 전시대
        int pedCy = bodyY + 96;
        GyulUiKit.fillEllipseHalo(g, cx, pedCy, 56, 46, hasItem ? 0x44FBBF24 : 0x2264748B);
        GyulUiKit.fillRoundedR(g, cx - 36, pedCy - 36, 72, 72, 14, 0xCC2C1620, 0xCC180B11);
        GyulUiKit.drawRoundedBorderR(g, cx - 36, pedCy - 36, 72, 72, 14, hasItem ? 0xFFFBBF24 : 0x5564748B);

        if (hasItem) {
            g.pose().pushMatrix();
            g.pose().translate(cx, pedCy);
            g.pose().scale(3.0f, 3.0f);
            g.item(hand, -8, -8);
            g.pose().popMatrix();
            String nm = hand.getHoverName().getString() + " x" + hand.getCount();
            g.centeredText(this.font, nm, cx, bodyY + 146, 0xFFF8FAFC);
        } else {
            g.centeredText(this.font, "손에 아이템 없음", cx, pedCy - 4, 0xFF94A3B8);
            g.centeredText(this.font, "등록할 아이템을 오른손에 들고 열어주세요!", cx, bodyY + 146, 0xFFFCA5A5);
        }

        // 가격 입력 안내 + 수수료 계산
        g.centeredText(this.font, "희망 판매 가격 (수수료 5% · 1인 최대 5개 등록 가능)", cx, bodyY + 182, 0xFFCBD5E1);
        long parsedPrice = 0;
        if (priceBox != null) {
            try { parsedPrice = Long.parseLong(priceBox.getValue().trim()); } catch (Exception ignored) {}
        }
        if (parsedPrice > 0) {
            long fee = (long) Math.floor(parsedPrice * 0.05);
            long net = parsedPrice - fee;
            g.centeredText(this.font, "판매 시 예상 수령액: " + GyulUiKit.fmtWon(net) + " (수수료 " + String.format("%,d", fee) + "원)",
                    cx, bodyY + 230, 0xFF6EE7B7);
        }

        int btnW = 220;
        int btnY = bodyY + 258;
        boolean canPost = hasItem && parsedPrice > 0 && myListingCount() < 5;
        boolean hov = mouseX >= cx - btnW / 2 && mouseX <= cx + btnW / 2 && mouseY >= btnY && mouseY <= btnY + 34;
        GyulUiKit.drawPillButton(g, this.font, cx - btnW / 2, btnY, btnW, 34, "🔨 경매장에 즉시 등록하기",
                0xFFD97706, 0xFFB45309, 0xFFFDE047, hov, canPost);
        final long fp = parsedPrice;
        if (canPost) {
            hits.add(new GyulUiKit.HitRect(cx - btnW / 2, btnY, btnW, 34, () -> {
                GyulbitGachaMod.sendServerCommand("gyul_ah_sell " + fp);
                if (priceBox != null) priceBox.setValue("");
            }));
        }
    }

    private void drawBrowseTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        int leftW = (int) (panelW * 0.56f);
        int rightX = px + leftW + 12;
        int rightW = panelW - leftW - 12;

        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xCC1E1016, 0xCC12090D, 0x88FBBF24, 0xFFFBBF24);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xD824121A, 0xD8140A0E, 0xAAFBBF24, 0xFFF59E0B);

        List<AuctionEntry> list = filtered();
        int perPage = 5;
        int totalPages = Math.max(1, (list.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        if (list.isEmpty()) {
            String msg = "mine".equals(activeTab) ? "내가 등록한 경매 물품이 없습니다." : "현재 경매장에 등록된 물품이 없습니다.";
            g.centeredText(this.font, msg, px + leftW / 2, bodyY + bodyH / 2 - 6, 0xFF94A3B8);
            g.centeredText(this.font, "상단 [손에 든 아이템 등록] 탭에서 첫 매물을 올려보세요!", px + leftW / 2, bodyY + bodyH / 2 + 10, 0xFFFDE68A);
        } else {
            int start = page * perPage;
            int end = Math.min(list.size(), start + perPage);
            int cardH = (bodyH - 52) / perPage;
            for (int i = start; i < end; i++) {
                AuctionEntry e = list.get(i);
                int idx = i - start;
                int cx = px + 10;
                int cy = bodyY + 10 + idx * (cardH + 5);
                int cw = leftW - 20;
                boolean sel = e.id().equals(selectedId);
                boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + cardH;

                int bgT = sel ? 0xDD3F1E28 : (hov ? 0xCC2E161E : 0xAA1B0E14);
                int bgB = sel ? 0xDD271118 : (hov ? 0xCC1E0E14 : 0xAA12080C);
                GyulUiKit.fillRoundedR(g, cx, cy, cw, cardH, 9, bgT, bgB);
                GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, cardH, 9, sel ? 0xFFFDE047 : 0x55FBBF24);

                int hsz = Math.min(28, cardH - 12);
                drawPlayerAvatar(g, e.sellerName(), cx + 8, cy + (cardH - hsz) / 2, hsz);

                int tx = cx + hsz + 18;
                String title = koItemName(e.itemName()) + (e.amount() > 1 ? " x" + e.amount() : "");
                g.text(this.font, GyulUiKit.trimFit(this.font, title, cw - hsz - 110), tx, cy + 8, 0xFFF8FAFC, true);
                g.text(this.font, "판매자: " + e.sellerName() + " · " + e.timeStr(), tx, cy + cardH - 15, 0xFFCBD5E1, false);

                String pStr = String.format("%,d", e.price()) + "원";
                g.text(this.font, pStr, cx + cw - this.font.width(pStr) - 10, cy + (cardH - 8) / 2, 0xFFFDE047, true);

                final String eid = e.id();
                hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> {
                    selectedId = eid;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.3f);
                }));
            }

            int navY = bodyY + bodyH - 30;
            boolean ph = mouseX >= px + 14 && mouseX <= px + 74 && mouseY >= navY && mouseY <= navY + 22;
            boolean nh = mouseX >= px + leftW - 74 && mouseX <= px + leftW - 14 && mouseY >= navY && mouseY <= navY + 22;
            GyulUiKit.drawPillButton(g, this.font, px + 14, navY, 60, 22, "◀ 이전", 0xFF1F2937, 0xFF111827, 0xFF475569, ph, page > 0);
            GyulUiKit.drawPillButton(g, this.font, px + leftW - 74, navY, 60, 22, "다음 ▶", 0xFF1F2937, 0xFF111827, 0xFF475569, nh, page < totalPages - 1);
            if (page > 0) hits.add(new GyulUiKit.HitRect(px + 14, navY, 60, 22, () -> page--));
            if (page < totalPages - 1) hits.add(new GyulUiKit.HitRect(px + leftW - 74, navY, 60, 22, () -> page++));
            g.centeredText(this.font, (page + 1) + " / " + totalPages, px + leftW / 2, navY + 7, 0xFFE2E8F0);
        }

        // 우측 상세 패널
        AuctionEntry sel = getSelected();
        if (sel != null) {
            int cx = rightX + rightW / 2;
            drawPlayerAvatar(g, sel.sellerName(), cx - 24, bodyY + 24, 48);
            g.centeredText(this.font, "✦ " + GyulUiKit.trimFit(this.font, koItemName(sel.itemName()), rightW - 24) + " ✦", cx, bodyY + 86, 0xFFFDE68A);
            g.centeredText(this.font, "수량: " + sel.amount() + "개  |  판매자: " + sel.sellerName(), cx, bodyY + 104, 0xFFCBD5E1);

            int infoY = bodyY + 124;
            GyulUiKit.fillRoundedR(g, rightX + 14, infoY, rightW - 28, 86, 10, 0xAA170A0F, 0xAA0E0609);
            GyulUiKit.drawRoundedBorderR(g, rightX + 14, infoY, rightW - 28, 86, 10, 0x66FBBF24);
            g.text(this.font, "💰 즉시 구매가: " + GyulUiKit.fmtWon(sel.price()), rightX + 24, infoY + 12, 0xFFFDE047, true);
            g.text(this.font, "🕒 등록 일시: " + sel.timeStr(), rightX + 24, infoY + 32, 0xFFCBD5E1, false);
            String ex = sel.extraInfo().isEmpty() ? "안전 거래 · 즉시 인벤토리 지급" : sel.extraInfo();
            g.text(this.font, GyulUiKit.trimFit(this.font, "📌 " + ex, rightW - 48), rightX + 24, infoY + 52, 0xFF93C5FD, false);

            int by = bodyY + 230;
            int bw = rightW - 28;
            boolean hov = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by && mouseY <= by + 36;
            final String eid = sel.id();
            if (sel.isMine()) {
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 36, "↩ 등록 취소 및 물품 회수",
                        0xFFB91C1C, 0xFF991B1B, 0xFFEF4444, hov, true);
                hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 36, () -> {
                    GyulbitGachaMod.sendServerCommand("gyul_ah_cancel " + eid);
                }));
            } else {
                boolean afford = GyulbitGachaMod.playerMoney >= sel.price();
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 36,
                        afford ? "🛒 즉시 구매하기 (" + String.format("%,d", sel.price()) + "원)" : "잔액 부족",
                        0xFF059669, 0xFF047857, 0xFF34D399, hov, afford);
                if (afford) {
                    hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 36, () -> {
                        GyulbitGachaMod.sendServerCommand("gyul_ah_buy " + eid);
                    }));
                }
            }
        } else {
            g.centeredText(this.font, "좌측 목록에서 물품을 선택하세요", rightX + rightW / 2, bodyY + bodyH / 2, 0xFF94A3B8);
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
        if (GyulbitGachaMod.activeAuctionScreen == this) {
            GyulbitGachaMod.activeAuctionScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
