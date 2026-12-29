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
import java.util.List;

/**
 * 귤빛마을 부동산 통합 관리 UI (힐링 마을 부동산 중개소 테마 · 보유 부지/매물/초대 관리)
 */
public class RealEstateScreen extends Screen {
    public record PlotEntry(
            String id,
            String kind,      // owned | listing
            String cat,       // house | shop | farm
            String name,
            String subInfo,
            long price,
            long dailyPrice,
            int area,
            String status,
            String members,
            boolean overdue,
            long debt
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_realestate.png");
    private static final Identifier ICON_HOUSE = GyulUiKit.tex("icon_p2_house.png");
    private static final Identifier ICON_SHOP = GyulUiKit.tex("icon_p2_shop.png");
    private static final Identifier ICON_FARM = GyulUiKit.tex("icon_p2_farm.png");

    private final List<PlotEntry> allEntries = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "owned"; // owned | market | invite
    private String selectedId = "";
    private int page = 0;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    private EditBox inviteNickBox;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public RealEstateScreen(List<PlotEntry> list, String initTab) {
        super(Component.literal("귤빛 부동산"));
        if (list != null) this.allEntries.addAll(list);
        if ("market".equals(initTab) || "invite".equals(initTab)) {
            this.activeTab = initTab;
        }
        ensureSelection();
    }

    public void updateEntries(List<PlotEntry> list, String toast, boolean isErr, boolean celebrate) {
        if (list != null) {
            this.allEntries.clear();
            this.allEntries.addAll(list);
        }
        ensureSelection();
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celebrate) {
            int[] pal = {0x34D399, 0xFBBF24, 0xA7F3D0, 0xFEF08A, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.68f, this.height * 0.45f, 52, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.3f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3600L;
    }

    private List<PlotEntry> getFiltered() {
        List<PlotEntry> out = new ArrayList<>();
        String wantKind = "market".equals(activeTab) ? "listing" : "owned";
        for (PlotEntry e : allEntries) {
            if (wantKind.equals(e.kind())) out.add(e);
        }
        return out;
    }

    private void ensureSelection() {
        List<PlotEntry> list = getFiltered();
        if (list.isEmpty()) {
            selectedId = "";
            page = 0;
            return;
        }
        boolean found = false;
        for (PlotEntry e : list) {
            if (e.id().equals(selectedId)) { found = true; break; }
        }
        if (!found) {
            selectedId = list.get(0).id();
            page = 0;
        }
    }

    private PlotEntry getSelected() {
        List<PlotEntry> list = getFiltered();
        for (PlotEntry e : list) {
            if (e.id().equals(selectedId)) return e;
        }
        return list.isEmpty() ? null : list.get(0);
    }

    private Identifier iconFor(String cat) {
        if ("shop".equals(cat)) return ICON_SHOP;
        if ("farm".equals(cat)) return ICON_FARM;
        return ICON_HOUSE;
    }

    private String badgeFor(String cat) {
        if ("shop".equals(cat)) return "[상가]";
        if ("farm".equals(cat)) return "[농장]";
        return "[주거]";
    }

    @Override
    protected void init() {
        super.init();
        int m = Math.max(12, this.width / 34);
        int panelW = Math.min(820, this.width - m * 2);
        int panelH = Math.min(460, this.height - 52);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;
        int leftW = (int) (panelW * 0.54f);
        int rightX = px + leftW + 12;
        int rightW = panelW - leftW - 12;

        String prev = (inviteNickBox != null) ? inviteNickBox.getValue() : "";
        inviteNickBox = new EditBox(this.font, rightX + 18, py + 270, rightW - 36, 22, Component.literal("초대할 닉네임"));
        inviteNickBox.setMaxLength(32);
        inviteNickBox.setValue(prev);
        inviteNickBox.setHint(Component.literal("한글/영문 닉네임 입력 (예: 김루드)"));
        this.addRenderableWidget(inviteNickBox);
        updateWidgetVisibility();
    }

    private void updateWidgetVisibility() {
        boolean show = "invite".equals(activeTab) && getSelected() != null;
        if (inviteNickBox != null) {
            inviteNickBox.visible = show;
            inviteNickBox.active = show;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000.0f));
        lastFrameMs = now;
        float t = (now - openMs) / 1000.0f;

        displayedMoney += (GyulbitGachaMod.playerMoney - displayedMoney) * Math.min(1.0, dt * 10.0);
        hits.clear();
        updateWidgetVisibility();

        // 1. 힐링 마을 부동산 배경
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x820D1A16);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xA7F3D0, 0xFDE68A, 0x34D399, 22);

        int m = Math.max(12, this.width / 34);
        int panelW = Math.min(820, this.width - m * 2);
        int panelH = Math.min(460, this.height - 52);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 2. 상단 헤더 바
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD10241E, 0xDD0A1915, 0xAA34D399, 0xFF34D399);
        g.text(this.font, "🏡 귤빛마을 부동산 중개소", px + 14, py - 26, 0xFFFDE68A, true);

        String moneyStr = "보유 소지금: " + GyulUiKit.fmtWon((long) Math.round(displayedMoney));
        int mw = this.font.width(moneyStr);
        GyulUiKit.fillRoundedR(g, px + panelW - mw - 60, py - 32, mw + 16, 20, 10, 0xBB0A1915, 0xBB06120F);
        GyulUiKit.drawRoundedBorderR(g, px + panelW - mw - 60, py - 32, mw + 16, 20, 10, 0xFF34D399);
        g.text(this.font, moneyStr, px + panelW - mw - 52, py - 26, 0xFF6EE7B7, true);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF991B1B, 0xFF7F1D1D, 0xFFEF4444, closeHov, true);
        { final String _act = "close"; hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, () -> handleAction(_act))); }

        // 3. 상단 3개 탭
        int tabY = py + 2;
        int tabW = 148;
        int tabH = 26;
        String[][] tabs = {
                {"owned", "🏠 내 보유 부동산"},
                {"market", "📋 분양·임대 매물"},
                {"invite", "🔑 초대·권한 관리"}
        };
        for (int i = 0; i < tabs.length; i++) {
            int tx = px + 6 + i * (tabW + 8);
            boolean sel = tabs[i][0].equals(activeTab);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tabW, tabH, tabs[i][1], 0x34D399, sel, hov);
            { final String _act = "tab:" + tabs[i][0]; hits.add(new GyulUiKit.HitRect(tx, tabY, tabW, tabH, () -> handleAction(_act))); }
        }

        // 새로고침 버튼
        int refX = px + panelW - 92;
        boolean refHov = mouseX >= refX && mouseX <= refX + 86 && mouseY >= tabY && mouseY <= tabY + tabH;
        GyulUiKit.drawPillButton(g, this.font, refX, tabY, 86, tabH, "🔄 새로고침", 0xFF1F2937, 0xFF111827, 0xFF64748B, refHov, true);
        { final String _act = "refresh"; hits.add(new GyulUiKit.HitRect(refX, tabY, 86, tabH, () -> handleAction(_act))); }

        // 4. 본문 좌/우 분할
        int bodyY = py + 36;
        int bodyH = panelH - 42;
        int leftW = (int) (panelW * 0.54f);
        int rightX = px + leftW + 12;
        int rightW = panelW - leftW - 12;

        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xCC0D1F1B, 0xCC081512, 0xAA34D399, 0xFF34D399);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xD80F221D, 0xD8091713, 0xAAFBBF24, 0xFFFBBF24);

        // 5. 좌측 매물/보유 목록
        List<PlotEntry> filtered = getFiltered();
        int perPage = 5;
        int totalPages = Math.max(1, (filtered.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        if (filtered.isEmpty()) {
            String emptyMsg = "market".equals(activeTab)
                    ? "현재 등록된 분양·임대 매물이 없습니다."
                    : "현재 보유 중인 집·상가·농장이 없습니다.";
            g.centeredText(this.font, emptyMsg, px + leftW / 2, bodyY + bodyH / 2 - 10, 0xFF94A3B8);
            g.centeredText(this.font, "분양·임대 매물 탭에서 마음에 드는 부지를 구경해보세요!", px + leftW / 2, bodyY + bodyH / 2 + 8, 0xFF6EE7B7);
        } else {
            int start = page * perPage;
            int end = Math.min(filtered.size(), start + perPage);
            int cardH = (bodyH - 52) / perPage;
            for (int i = start; i < end; i++) {
                PlotEntry e = filtered.get(i);
                int idx = i - start;
                int cx = px + 10;
                int cy = bodyY + 10 + idx * (cardH + 5);
                int cw = leftW - 20;
                boolean sel = e.id().equals(selectedId);
                boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + cardH;

                int fillTop = sel ? 0xDD164234 : (hov ? 0xCC133229 : 0xAA0C1E19);
                int fillBot = sel ? 0xDD0F2F25 : (hov ? 0xCC0D231C : 0xAA081411);
                int border = sel ? 0xFFFBBF24 : (e.overdue() ? 0xFFEF4444 : (hov ? 0xFF34D399 : 0x5534D399));
                GyulUiKit.fillRoundedR(g, cx, cy, cw, cardH, 10, fillTop, fillBot);
                GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, cardH, 10, border);

                // 원형 받침 + 아이콘
                int iconSize = Math.min(34, cardH - 12);
                int icx = cx + 8 + iconSize / 2;
                int icy = cy + cardH / 2;
                GyulUiKit.fillEllipseHalo(g, icx, icy, iconSize / 2 + 4, iconSize / 2 + 4, sel ? 0x55FBBF24 : 0x3334D399);
                GyulUiKit.drawFullTex(g, iconFor(e.cat()), cx + 8, cy + (cardH - iconSize) / 2, iconSize, iconSize);

                int tx = cx + iconSize + 18;
                String title = GyulUiKit.trimFit(this.font, e.name(), cw - iconSize - 84);
                g.text(this.font, title, tx, cy + 9, sel ? 0xFFFDE68A : 0xFFF8FAFC, true);

                String bdg = badgeFor(e.cat());
                g.text(this.font, bdg, cx + cw - this.font.width(bdg) - 10, cy + 9, 0xFF93C5FD, true);

                String line2 = e.overdue()
                        ? "⚠ 연체금 " + GyulUiKit.fmtCardWon(e.debt()) + " | " + e.area() + "블록"
                        : GyulUiKit.fmtCardWon(e.price()) + " | " + e.area() + "블록 · " + e.status();
                g.text(this.font, GyulUiKit.trimFit(this.font, line2, cw - iconSize - 26), tx, cy + cardH - 17,
                        e.overdue() ? 0xFFFCA5A5 : 0xFFA7F3D0, false);

                { final String _act = "sel:" + e.id(); hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> handleAction(_act))); }
            }

            // 페이지네이션
            int navY = bodyY + bodyH - 30;
            boolean prevHov = mouseX >= px + 14 && mouseX <= px + 74 && mouseY >= navY && mouseY <= navY + 22;
            boolean nextHov = mouseX >= px + leftW - 74 && mouseX <= px + leftW - 14 && mouseY >= navY && mouseY <= navY + 22;
            GyulUiKit.drawPillButton(g, this.font, px + 14, navY, 60, 22, "◀ 이전", 0xFF1F2937, 0xFF111827, 0xFF475569, prevHov, page > 0);
            GyulUiKit.drawPillButton(g, this.font, px + leftW - 74, navY, 60, 22, "다음 ▶", 0xFF1F2937, 0xFF111827, 0xFF475569, nextHov, page < totalPages - 1);
            if (page > 0) { final String _act = "page:prev"; hits.add(new GyulUiKit.HitRect(px + 14, navY, 60, 22, () -> handleAction(_act))); }
            if (page < totalPages - 1) { final String _act = "page:next"; hits.add(new GyulUiKit.HitRect(px + leftW - 74, navY, 60, 22, () -> handleAction(_act))); }
            g.centeredText(this.font, (page + 1) + " / " + totalPages + " (" + filtered.size() + "건)", px + leftW / 2, navY + 7, 0xFFE2E8F0);
        }

        // 6. 우측 상세 패널
        PlotEntry sel = getSelected();
        if (sel != null) {
            int cx = rightX + rightW / 2;
            int iconR = 38;
            int iconCy = bodyY + 56;
            float pulse = 0.88f + 0.12f * (float) Math.sin(t * 2.2);
            GyulUiKit.fillEllipseHalo(g, cx, iconCy, (int) (iconR * 1.35f * pulse), (int) (iconR * 1.15f * pulse), 0x44FBBF24);
            GyulUiKit.fillEllipseHalo(g, cx, iconCy, iconR + 4, iconR + 4, 0xAA0F2E26);
            GyulUiKit.drawFullTex(g, iconFor(sel.cat()), cx - 32, iconCy - 32, 64, 64);

            g.centeredText(this.font, "✦ " + sel.name() + " ✦", cx, bodyY + 104, 0xFFFDE68A);
            g.centeredText(this.font, badgeFor(sel.cat()) + " · 면적 " + sel.area() + "블록 · " + sel.subInfo(), cx, bodyY + 118, 0xFFCBD5E1);

            // 정보 박스
            int infoY = bodyY + 136;
            GyulUiKit.fillRoundedR(g, rightX + 14, infoY, rightW - 28, 72, 10, 0xAA0A1B16, 0xAA06120E);
            GyulUiKit.drawRoundedBorderR(g, rightX + 14, infoY, rightW - 28, 72, 10, sel.overdue() ? 0xFFEF4444 : 0x6634D399);
            g.text(this.font, "계약 금액: " + GyulUiKit.fmtWon(sel.price()), rightX + 24, infoY + 10, 0xFF6EE7B7, true);
            String dailyLine = sel.dailyPrice() > 0 ? "일일 임대료: " + GyulUiKit.fmtWon(sel.dailyPrice()) : "분양(영구 소유) 부지";
            g.text(this.font, dailyLine, rightX + 24, infoY + 26, 0xFFFDE68A, false);
            g.text(this.font, "상태: " + sel.status(), rightX + 24, infoY + 42, sel.overdue() ? 0xFFFCA5A5 : 0xFFE2E8F0, false);
            if (sel.overdue() && sel.debt() > 0) {
                g.text(this.font, "미납 연체금: " + GyulUiKit.fmtWon(sel.debt()), rightX + 24, infoY + 56, 0xFFF87171, true);
            } else {
                String mem = sel.members().isEmpty() ? "없음" : sel.members();
                g.text(this.font, GyulUiKit.trimFit(this.font, "초대 멤버: " + mem, rightW - 48), rightX + 24, infoY + 56, 0xFF93C5FD, false);
            }

            if ("owned".equals(activeTab)) {
                int by = bodyY + 224;
                int bw = rightW - 28;
                boolean h1 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by && mouseY <= by + 30;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 30, "✨ 구역 경계선 빛기둥 표시", 0xFF059669, 0xFF047857, 0xFF34D399, h1, true);
                { final String _act = "act:highlight:" + sel.id(); hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 30, () -> handleAction(_act))); }

                int by2 = by + 38;
                String extLabel = sel.overdue() ? "💰 연체금 즉시 납부하기" : "⏳ 임대 기간 1일 연장하기";
                boolean canExt = sel.overdue() || sel.dailyPrice() > 0;
                boolean h2 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by2 && mouseY <= by2 + 30;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by2, bw, 30, extLabel, 0xFFD97706, 0xFFB45309, 0xFFFBBF24, h2, canExt);
                if (canExt) { final String _act = "act:extend:" + sel.id(); hits.add(new GyulUiKit.HitRect(rightX + 14, by2, bw, 30, () -> handleAction(_act))); }

                int by3 = by2 + 38;
                int halfW = (bw - 8) / 2;
                boolean h3 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + halfW && mouseY >= by3 && mouseY <= by3 + 28;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by3, halfW, 28, "🔑 초대 관리", 0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, h3, true);
                { final String _act = "tab:invite"; hits.add(new GyulUiKit.HitRect(rightX + 14, by3, halfW, 28, () -> handleAction(_act))); }

                int bx4 = rightX + 14 + halfW + 8;
                boolean h4 = mouseX >= bx4 && mouseX <= bx4 + halfW && mouseY >= by3 && mouseY <= by3 + 28;
                GyulUiKit.drawPillButton(g, this.font, bx4, by3, halfW, 28, "📄 해지/반납", 0xFFB91C1C, 0xFF991B1B, 0xFFEF4444, h4, true);
                { final String _act = "act:sell:" + sel.id(); hits.add(new GyulUiKit.HitRect(bx4, by3, halfW, 28, () -> handleAction(_act))); }
            } else if ("market".equals(activeTab)) {
                int by = bodyY + 234;
                int bw = rightW - 28;
                boolean h1 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by && mouseY <= by + 34;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 34, "🏡 이 부지 즉시 분양 · 계약하기", 0xFF059669, 0xFF047857, 0xFF34D399, h1, true);
                { final String _act = "act:buy:" + sel.id(); hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 34, () -> handleAction(_act))); }

                int by2 = by + 44;
                boolean h2 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by2 && mouseY <= by2 + 30;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by2, bw, 30, "📍 매물 현장으로 구경가기", 0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, h2, true);
                { final String _act = "act:tp:" + sel.id(); hits.add(new GyulUiKit.HitRect(rightX + 14, by2, bw, 30, () -> handleAction(_act))); }
            } else {
                // invite tab
                g.text(this.font, "함께 사용할 친구 닉네임 (한글/영문 모두 가능)", rightX + 18, bodyY + 216, 0xFF6EE7B7, true);
                int by = bodyY + 266;
                int bw = rightW - 28;
                int halfW = (bw - 8) / 2;
                boolean h1 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + halfW && mouseY >= by && mouseY <= by + 30;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, halfW, 30, "➕ 닉네임 초대", 0xFF059669, 0xFF047857, 0xFF34D399, h1, true);
                { final String _act = "act:invite:" + sel.id(); hits.add(new GyulUiKit.HitRect(rightX + 14, by, halfW, 30, () -> handleAction(_act))); }

                int bx2 = rightX + 14 + halfW + 8;
                boolean h2 = mouseX >= bx2 && mouseX <= bx2 + halfW && mouseY >= by && mouseY <= by + 30;
                GyulUiKit.drawPillButton(g, this.font, bx2, by, halfW, 30, "➖ 권한 추방", 0xFFB91C1C, 0xFF991B1B, 0xFFEF4444, h2, true);
                { final String _act = "act:kick:" + sel.id(); hits.add(new GyulUiKit.HitRect(bx2, by, halfW, 30, () -> handleAction(_act))); }
            }
        } else {
            g.centeredText(this.font, "좌측 목록에서 부지를 선택하세요", rightX + rightW / 2, bodyY + bodyH / 2, 0xFF94A3B8);
        }

        // 7. 위젯(EditBox), 파티클, 토스트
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

    private void handleAction(String action) {
        if ("close".equals(action)) {
            this.onClose();
            return;
        }
        if ("refresh".equals(action)) {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
            GyulbitGachaMod.sendServerCommand("gyul_re_open " + activeTab);
            return;
        }
        if (action.startsWith("tab:")) {
            activeTab = action.substring(4);
            page = 0;
            ensureSelection();
            updateWidgetVisibility();
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.25f);
            return;
        }
        if ("page:prev".equals(action)) {
            if (page > 0) page--;
            GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.1f);
            return;
        }
        if ("page:next".equals(action)) {
            page++;
            GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.1f);
            return;
        }
        if (action.startsWith("sel:")) {
            selectedId = action.substring(4);
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.3f);
            return;
        }
        if (action.startsWith("act:")) {
            String[] sp = action.split(":", 3);
            if (sp.length < 3) return;
            String op = sp[1];
            String pid = sp[2];
            if ("invite".equals(op) || "kick".equals(op)) {
                String nick = (inviteNickBox != null) ? inviteNickBox.getValue().trim() : "";
                if (nick.isEmpty()) {
                    showToast("닉네임을 먼저 입력해주세요!", true);
                    GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                    return;
                }
                GyulbitGachaMod.sendServerCommand("gyul_re_action " + op + " " + pid + " " + nick);
                if (inviteNickBox != null) inviteNickBox.setValue("");
            } else {
                GyulbitGachaMod.sendServerCommand("gyul_re_action " + op + " " + pid);
            }
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.2f);
        }
    }

    @Override
    public void onClose() {
        if (GyulbitGachaMod.activeRealEstateScreen == this) {
            GyulbitGachaMod.activeRealEstateScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
