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

import java.util.ArrayList;
import java.util.List;

/**
 * 귤빛마을 부동산 통합 관리 UI (보유땅 / 일세·주세 매물 / 집 초대 / 건물 작업 권한 / 건물 방문자 실제 머리)
 */
public class RealEstateScreen extends Screen {
    public record PlotEntry(
            String id,
            String kind,       // owned | listing
            String cat,        // house | shop | farm
            String rentType,   // sale | rent | week | both
            String name,
            String subInfo,
            long price,
            long weekPrice,
            int area,
            String status,
            String members,
            boolean overdue,
            long debt
    ) {}

    public record BuildingPermEntry(
            String uuid,
            String name,
            boolean canWork
    ) {}

    public record VisitorEntry(
            String name,
            String role,
            String info,
            boolean onlineNow
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_realestate.png");
    private static final Identifier ICON_HOUSE = GyulUiKit.tex("icon_p2_house.png");
    private static final Identifier ICON_SHOP = GyulUiKit.tex("icon_p2_shop.png");
    private static final Identifier ICON_FARM = GyulUiKit.tex("icon_p2_farm.png");

    private final List<PlotEntry> allEntries = new ArrayList<>();
    private final List<BuildingPermEntry> bpermEntries = new ArrayList<>();
    private final List<VisitorEntry> visitorEntries = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "owned"; // owned | market | invite | bperm | visitors
    private String selectedId = "";
    private int page = 0;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    private EditBox nickBox;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public RealEstateScreen(List<PlotEntry> list, List<BuildingPermEntry> bperms, List<VisitorEntry> visitors, String initTab) {
        super(Component.literal("귤빛 부동산"));
        if (list != null) this.allEntries.addAll(list);
        if (bperms != null) this.bpermEntries.addAll(bperms);
        if (visitors != null) this.visitorEntries.addAll(visitors);
        if ("market".equals(initTab) || "invite".equals(initTab) || "bperm".equals(initTab) || "visitors".equals(initTab)) {
            this.activeTab = initTab;
        }
        ensureSelection();
    }

    public void updateAll(List<PlotEntry> list, List<BuildingPermEntry> bperms, List<VisitorEntry> visitors,
                          String toast, boolean isErr, boolean celebrate) {
        if (list != null) { this.allEntries.clear(); this.allEntries.addAll(list); }
        if (bperms != null) { this.bpermEntries.clear(); this.bpermEntries.addAll(bperms); }
        if (visitors != null) { this.visitorEntries.clear(); this.visitorEntries.addAll(visitors); }
        ensureSelection();
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celebrate) {
            int[] pal = {0x34D399, 0xFBBF24, 0xA7F3D0, 0xFEF08A, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.65f, this.height * 0.45f, 52, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.3f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3600L;
    }

    private List<PlotEntry> getFilteredPlots() {
        List<PlotEntry> out = new ArrayList<>();
        String wantKind = "market".equals(activeTab) ? "listing" : "owned";
        for (PlotEntry e : allEntries) {
            if (wantKind.equals(e.kind())) out.add(e);
        }
        return out;
    }

    private void ensureSelection() {
        List<PlotEntry> list = getFilteredPlots();
        if (list.isEmpty()) { selectedId = ""; page = 0; return; }
        for (PlotEntry e : list) {
            if (e.id().equals(selectedId)) return;
        }
        selectedId = list.get(0).id();
        page = 0;
    }

    private PlotEntry getSelected() {
        List<PlotEntry> list = getFilteredPlots();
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

    private void drawPlayerAvatar(GuiGraphicsExtractor g, String playerName, int x, int y, int size, boolean onlineHighlight) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo matched = null;
        if (mc.getConnection() != null && playerName != null && !playerName.isEmpty()) {
            for (PlayerInfo pi : mc.getConnection().getOnlinePlayers()) {
                if (pi.getProfile().name().equalsIgnoreCase(playerName)) {
                    matched = pi;
                    break;
                }
            }
        }
        GyulUiKit.fillRoundedR(g, x - 2, y - 2, size + 4, size + 4, 6, 0xCC0A1915, 0xCC06110E);
        GyulUiKit.drawRoundedBorderR(g, x - 2, y - 2, size + 4, size + 4, 6, onlineHighlight ? 0xFF4ADE80 : 0x8894A3B8);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, size);
        } else {
            // 오프라인 유저: 깔끔한 아바타 이니셜 뱃지
            GyulUiKit.fillRoundedR(g, x, y, size, size, 4, 0xFF1E3A5F, 0xFF0F233C);
            String initial = (playerName != null && !playerName.isEmpty()) ? playerName.substring(0, 1).toUpperCase() : "?";
            g.centeredText(this.font, initial, x + size / 2, y + (size - 8) / 2, 0xFFE2E8F0);
        }
    }

    @Override
    protected void init() {
        super.init();
        int m = Math.max(12, this.width / 34);
        int panelW = Math.min(840, this.width - m * 2);
        int panelH = Math.min(460, this.height - 52);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;
        int leftW = (int) (panelW * 0.54f);
        int rightX = px + leftW + 12;
        int rightW = panelW - leftW - 12;

        String prev = (nickBox != null) ? nickBox.getValue() : "";
        nickBox = new EditBox(this.font, rightX + 18, py + 270, rightW - 36, 22, Component.literal("닉네임"));
        nickBox.setMaxLength(32);
        nickBox.setValue(prev);
        nickBox.setHint(Component.literal("한글/영문 닉네임 입력 (예: 김루드)"));
        this.addRenderableWidget(nickBox);
        updateWidgetVisibility();
    }

    private void updateWidgetVisibility() {
        boolean show = ("invite".equals(activeTab) && getSelected() != null) || "bperm".equals(activeTab);
        if (nickBox != null) {
            nickBox.visible = show;
            nickBox.active = show;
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

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x820D1A16);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xA7F3D0, 0xFDE68A, 0x34D399, 22);

        int m = Math.max(12, this.width / 34);
        int panelW = Math.min(840, this.width - m * 2);
        int panelH = Math.min(460, this.height - 52);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 헤더 바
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
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, () -> handleAction("close")));

        // 상단 5개 탭
        int tabY = py + 2;
        int tabH = 26;
        String[][] tabs = {
                {"owned", "🏠 내 보유땅"},
                {"market", "📋 매물 시장"},
                {"invite", "🔑 집 초대"},
                {"bperm", "🛡 건물 권한"},
                {"visitors", "👥 방문자"}
        };
        int tabW = Math.min(132, (panelW - 96) / tabs.length - 6);
        for (int i = 0; i < tabs.length; i++) {
            int tx = px + 4 + i * (tabW + 6);
            boolean sel = tabs[i][0].equals(activeTab);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tabW, tabH, tabs[i][1], 0x34D399, sel, hov);
            final String act = "tab:" + tabs[i][0];
            hits.add(new GyulUiKit.HitRect(tx, tabY, tabW, tabH, () -> handleAction(act)));
        }

        int refX = px + panelW - 78;
        boolean refHov = mouseX >= refX && mouseX <= refX + 74 && mouseY >= tabY && mouseY <= tabY + tabH;
        GyulUiKit.drawPillButton(g, this.font, refX, tabY, 74, tabH, "🔄 갱신", 0xFF1F2937, 0xFF111827, 0xFF64748B, refHov, true);
        hits.add(new GyulUiKit.HitRect(refX, tabY, 74, tabH, () -> handleAction("refresh")));

        int bodyY = py + 36;
        int bodyH = panelH - 42;

        if ("visitors".equals(activeTab)) {
            drawVisitorsTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else if ("bperm".equals(activeTab)) {
            drawBpermTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else {
            drawPlotsTabs(g, px, bodyY, panelW, bodyH, mouseX, mouseY, t);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawVisitorsTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD20D1F1B, 0xD2081512, 0xAA38BDF8, 0xFF38BDF8);
        int liveCnt = 0;
        for (VisitorEntry v : visitorEntries) if (v.onlineNow()) liveCnt++;

        g.text(this.font, "👥 내 건물 방문자 현황  |  🟢 현재 체류 중: " + liveCnt + "명  ·  전체 기록: " + visitorEntries.size() + "건",
                px + 16, bodyY + 12, 0xFFFDE68A, true);

        if (visitorEntries.isEmpty()) {
            g.centeredText(this.font, "아직 내 건물에 방문한 유저 기록이 없습니다.", px + panelW / 2, bodyY + bodyH / 2 - 6, 0xFF94A3B8);
            return;
        }

        int cols = 3;
        int rows = 4;
        int perPage = cols * rows;
        int totalPages = Math.max(1, (visitorEntries.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        int pad = 14;
        int gap = 10;
        int cardW = (panelW - pad * 2 - gap * (cols - 1)) / cols;
        int cardH = (bodyH - 74 - gap * (rows - 1)) / rows;
        int start = page * perPage;
        int end = Math.min(visitorEntries.size(), start + perPage);

        for (int i = start; i < end; i++) {
            VisitorEntry v = visitorEntries.get(i);
            int idx = i - start;
            int col = idx % cols;
            int row = idx / cols;
            int cx = px + pad + col * (cardW + gap);
            int cy = bodyY + 34 + row * (cardH + gap);

            GyulUiKit.fillRoundedR(g, cx, cy, cardW, cardH, 10,
                    v.onlineNow() ? 0xDD11382C : 0xAA0C1D18,
                    v.onlineNow() ? 0xDD0B241C : 0xAA081410);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, cardW, cardH, 10, v.onlineNow() ? 0xFF4ADE80 : 0x5538BDF8);

            // 실제 유저 마인크래프트 머리(스킨 얼굴) 렌더링!
            int headSz = Math.min(34, cardH - 16);
            drawPlayerAvatar(g, v.name(), cx + 10, cy + (cardH - headSz) / 2, headSz, v.onlineNow());

            int tx = cx + headSz + 20;
            String title = (v.onlineNow() ? "🟢 " : "🕒 ") + v.name();
            g.text(this.font, GyulUiKit.trimFit(this.font, title, cardW - headSz - 28), tx, cy + 10,
                    v.onlineNow() ? 0xFF86EFAC : 0xFFF8FAFC, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, v.role(), cardW - headSz - 28), tx, cy + 24, 0xFFFDE68A, false);
            g.text(this.font, GyulUiKit.trimFit(this.font, v.info(), cardW - headSz - 28), tx, cy + 38, 0xFF94A3B8, false);
        }

        int navY = bodyY + bodyH - 30;
        boolean pHov = mouseX >= px + 14 && mouseX <= px + 74 && mouseY >= navY && mouseY <= navY + 22;
        boolean nHov = mouseX >= px + panelW - 74 && mouseX <= px + panelW - 14 && mouseY >= navY && mouseY <= navY + 22;
        GyulUiKit.drawPillButton(g, this.font, px + 14, navY, 60, 22, "◀ 이전", 0xFF1F2937, 0xFF111827, 0xFF475569, pHov, page > 0);
        GyulUiKit.drawPillButton(g, this.font, px + panelW - 74, navY, 60, 22, "다음 ▶", 0xFF1F2937, 0xFF111827, 0xFF475569, nHov, page < totalPages - 1);
        if (page > 0) hits.add(new GyulUiKit.HitRect(px + 14, navY, 60, 22, () -> handleAction("page:prev")));
        if (page < totalPages - 1) hits.add(new GyulUiKit.HitRect(px + panelW - 74, navY, 60, 22, () -> handleAction("page:next")));
        g.centeredText(this.font, (page + 1) + " / " + totalPages, px + panelW / 2, navY + 7, 0xFFE2E8F0);
    }

    private void drawBpermTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        int leftW = (int) (panelW * 0.54f);
        int rightX = px + leftW + 12;
        int rightW = panelW - leftW - 12;

        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xCC0D1F1B, 0xCC081512, 0xAA34D399, 0xFF34D399);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xD80F221D, 0xD8091713, 0xAAFBBF24, 0xFFFBBF24);

        g.text(this.font, "🛡 내 메인 건물 작업 권한 보유자 (" + bpermEntries.size() + "명)", px + 14, bodyY + 12, 0xFFFDE68A, true);

        if (bpermEntries.isEmpty()) {
            g.centeredText(this.font, "등록된 건물 작업 권한 유저가 없습니다.", px + leftW / 2, bodyY + bodyH / 2 - 6, 0xFF94A3B8);
            g.centeredText(this.font, "우측에서 친구 닉네임을 입력해 권한을 부여해보세요!", px + leftW / 2, bodyY + bodyH / 2 + 10, 0xFF6EE7B7);
        } else {
            int perPage = 5;
            int totalPages = Math.max(1, (bpermEntries.size() + perPage - 1) / perPage);
            if (page >= totalPages) page = totalPages - 1;
            if (page < 0) page = 0;
            int start = page * perPage;
            int end = Math.min(bpermEntries.size(), start + perPage);
            int cardH = (bodyH - 72) / perPage;

            for (int i = start; i < end; i++) {
                BuildingPermEntry bp = bpermEntries.get(i);
                int idx = i - start;
                int cx = px + 12;
                int cy = bodyY + 32 + idx * (cardH + 5);
                int cw = leftW - 24;

                GyulUiKit.fillRoundedR(g, cx, cy, cw, cardH, 10, 0xCC112A22, 0xCC0A1B16);
                GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, cardH, 10, bp.canWork() ? 0xFF4ADE80 : 0xFF60A5FA);

                int hsz = Math.min(30, cardH - 12);
                drawPlayerAvatar(g, bp.name(), cx + 8, cy + (cardH - hsz) / 2, hsz, bp.canWork());

                int tx = cx + hsz + 18;
                g.text(this.font, bp.name(), tx, cy + 9, 0xFFF8FAFC, true);
                g.text(this.font, bp.canWork() ? "✔ 메인 건물 작업 권한 ON" : "👤 출입만 허용 (작업 OFF)",
                        tx, cy + cardH - 16, bp.canWork() ? 0xFF86EFAC : 0xFF93C5FD, false);

                // 토글 & 제거 버튼
                int delX = cx + cw - 52;
                int togX = delX - 72;
                int btnY = cy + (cardH - 22) / 2;
                boolean hTog = mouseX >= togX && mouseX <= togX + 66 && mouseY >= btnY && mouseY <= btnY + 22;
                boolean hDel = mouseX >= delX && mouseX <= delX + 46 && mouseY >= btnY && mouseY <= btnY + 22;
                GyulUiKit.drawPillButton(g, this.font, togX, btnY, 66, 22, bp.canWork() ? "권한 끄기" : "작업 허용",
                        bp.canWork() ? 0xFFD97706 : 0xFF059669, bp.canWork() ? 0xFFB45309 : 0xFF047857, 0xFFFBBF24, hTog, true);
                GyulUiKit.drawPillButton(g, this.font, delX, btnY, 46, 22, "제거", 0xFFB91C1C, 0xFF991B1B, 0xFFEF4444, hDel, true);

                final String u = bp.uuid();
                hits.add(new GyulUiKit.HitRect(togX, btnY, 66, 22, () -> GyulbitGachaMod.sendServerCommand("gyul_re_action bperm_toggle " + u)));
                hits.add(new GyulUiKit.HitRect(delX, btnY, 46, 22, () -> GyulbitGachaMod.sendServerCommand("gyul_re_action bperm_del " + u)));
            }
        }

        // 우측: 건물 작업 권한 부여 패널
        int cx = rightX + rightW / 2;
        GyulUiKit.fillEllipseHalo(g, cx, bodyY + 62, 42, 42, 0x4434D399);
        GyulUiKit.drawFullTex(g, ICON_HOUSE, cx - 30, bodyY + 32, 60, 60);
        g.centeredText(this.font, "✦ 메인 건물 작업 권한 관리 ✦", cx, bodyY + 104, 0xFFFDE68A);
        g.centeredText(this.font, "복도·엘리베이터는 누구나 출입 가능하며,", cx, bodyY + 124, 0xFFCBD5E1);
        g.centeredText(this.font, "권한 없는 유저는 블록 파괴·물·용암·TNT가 차단됩니다.", cx, bodyY + 138, 0xFFCBD5E1);
        g.centeredText(this.font, "신뢰할 수 있는 친구에게 작업 권한을 주세요!", cx, bodyY + 156, 0xFF6EE7B7);

        g.text(this.font, "권한을 부여할 친구 닉네임 (한글/영문 가능)", rightX + 18, bodyY + 216, 0xFF6EE7B7, true);
        int by = bodyY + 266;
        int bw = rightW - 28;
        boolean hAdd = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by && mouseY <= by + 32;
        GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 32, "➕ 건물 작업 권한 부여하기", 0xFF059669, 0xFF047857, 0xFF34D399, hAdd, true);
        hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 32, () -> {
            String nk = (nickBox != null) ? nickBox.getValue().trim() : "";
            if (nk.isEmpty()) {
                showToast("닉네임을 먼저 입력해주세요!", true);
                GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                return;
            }
            GyulbitGachaMod.sendServerCommand("gyul_re_action bperm_add 0 " + nk);
            if (nickBox != null) nickBox.setValue("");
        }));
    }

    private void drawPlotsTabs(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY, float t) {
        int leftW = (int) (panelW * 0.54f);
        int rightX = px + leftW + 12;
        int rightW = panelW - leftW - 12;

        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xCC0D1F1B, 0xCC081512, 0xAA34D399, 0xFF34D399);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xD80F221D, 0xD8091713, 0xAAFBBF24, 0xFFFBBF24);

        List<PlotEntry> filtered = getFilteredPlots();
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

                String priceTag;
                if (e.overdue()) {
                    priceTag = "⚠ 연체 " + GyulUiKit.fmtCardWon(e.debt());
                } else if ("both".equals(e.rentType())) {
                    priceTag = "일세 " + GyulUiKit.fmtCardWon(e.price()) + " / 주세 " + GyulUiKit.fmtCardWon(e.weekPrice());
                } else if ("week".equals(e.rentType())) {
                    priceTag = "주세 " + GyulUiKit.fmtCardWon(e.weekPrice() > 0 ? e.weekPrice() : e.price()) + "/주";
                } else if ("rent".equals(e.rentType())) {
                    priceTag = "일세 " + GyulUiKit.fmtCardWon(e.price()) + "/일";
                } else {
                    priceTag = "매매 " + GyulUiKit.fmtCardWon(e.price());
                }
                String line2 = priceTag + " · " + e.area() + "칸";
                g.text(this.font, GyulUiKit.trimFit(this.font, line2, cw - iconSize - 26), tx, cy + cardH - 17,
                        e.overdue() ? 0xFFFCA5A5 : 0xFFA7F3D0, false);

                final String act = "sel:" + e.id();
                hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> handleAction(act)));
            }

            int navY = bodyY + bodyH - 30;
            boolean prevHov = mouseX >= px + 14 && mouseX <= px + 74 && mouseY >= navY && mouseY <= navY + 22;
            boolean nextHov = mouseX >= px + leftW - 74 && mouseX <= px + leftW - 14 && mouseY >= navY && mouseY <= navY + 22;
            GyulUiKit.drawPillButton(g, this.font, px + 14, navY, 60, 22, "◀ 이전", 0xFF1F2937, 0xFF111827, 0xFF475569, prevHov, page > 0);
            GyulUiKit.drawPillButton(g, this.font, px + leftW - 74, navY, 60, 22, "다음 ▶", 0xFF1F2937, 0xFF111827, 0xFF475569, nextHov, page < totalPages - 1);
            if (page > 0) hits.add(new GyulUiKit.HitRect(px + 14, navY, 60, 22, () -> handleAction("page:prev")));
            if (page < totalPages - 1) hits.add(new GyulUiKit.HitRect(px + leftW - 74, navY, 60, 22, () -> handleAction("page:next")));
            g.centeredText(this.font, (page + 1) + " / " + totalPages + " (" + filtered.size() + "건)", px + leftW / 2, navY + 7, 0xFFE2E8F0);
        }

        PlotEntry sel = getSelected();
        if (sel != null) {
            int cx = rightX + rightW / 2;
            int iconR = 36;
            int iconCy = bodyY + 52;
            float pulse = 0.88f + 0.12f * (float) Math.sin(t * 2.2);
            GyulUiKit.fillEllipseHalo(g, cx, iconCy, (int) (iconR * 1.35f * pulse), (int) (iconR * 1.15f * pulse), 0x44FBBF24);
            GyulUiKit.fillEllipseHalo(g, cx, iconCy, iconR + 4, iconR + 4, 0xAA0F2E26);
            GyulUiKit.drawFullTex(g, iconFor(sel.cat()), cx - 30, iconCy - 30, 60, 60);

            g.centeredText(this.font, "✦ " + sel.name() + " ✦", cx, bodyY + 98, 0xFFFDE68A);
            g.centeredText(this.font, badgeFor(sel.cat()) + " · 면적 " + sel.area() + "블록 · " + sel.subInfo(), cx, bodyY + 112, 0xFFCBD5E1);

            int infoY = bodyY + 128;
            GyulUiKit.fillRoundedR(g, rightX + 14, infoY, rightW - 28, 80, 10, 0xAA0A1B16, 0xAA06120E);
            GyulUiKit.drawRoundedBorderR(g, rightX + 14, infoY, rightW - 28, 80, 10, sel.overdue() ? 0xFFEF4444 : 0x6634D399);

            if ("both".equals(sel.rentType())) {
                g.text(this.font, "📅 일세 (1일): " + GyulUiKit.fmtWon(sel.price()), rightX + 24, infoY + 10, 0xFF67E8F9, true);
                g.text(this.font, "📜 주세 (7일·35%↓): " + GyulUiKit.fmtWon(sel.weekPrice()), rightX + 24, infoY + 26, 0xFFFDE047, true);
            } else if ("week".equals(sel.rentType())) {
                long wp = sel.weekPrice() > 0 ? sel.weekPrice() : sel.price();
                g.text(this.font, "📜 주세 (7일 단위): " + GyulUiKit.fmtWon(wp), rightX + 24, infoY + 10, 0xFFFDE047, true);
                g.text(this.font, "무보증금 7일 연장 계약", rightX + 24, infoY + 26, 0xFFCBD5E1, false);
            } else if ("rent".equals(sel.rentType())) {
                g.text(this.font, "📅 일세 (1일 단위): " + GyulUiKit.fmtWon(sel.price()), rightX + 24, infoY + 10, 0xFF67E8F9, true);
                g.text(this.font, "무보증금 단기 일세 계약", rightX + 24, infoY + 26, 0xFFCBD5E1, false);
            } else {
                g.text(this.font, "🏡 영구 분양가: " + GyulUiKit.fmtWon(sel.price()), rightX + 24, infoY + 10, 0xFF6EE7B7, true);
                g.text(this.font, "1회 구매 시 영구 소유", rightX + 24, infoY + 26, 0xFFFDE68A, false);
            }

            g.text(this.font, "상태: " + sel.status(), rightX + 24, infoY + 44, sel.overdue() ? 0xFFFCA5A5 : 0xFFE2E8F0, false);
            if (sel.overdue() && sel.debt() > 0) {
                g.text(this.font, "미납 연체금: " + GyulUiKit.fmtWon(sel.debt()), rightX + 24, infoY + 60, 0xFFF87171, true);
            } else {
                String mem = sel.members().isEmpty() ? "없음" : sel.members();
                g.text(this.font, GyulUiKit.trimFit(this.font, "초대 멤버: " + mem, rightW - 48), rightX + 24, infoY + 60, 0xFF93C5FD, false);
            }

            if ("owned".equals(activeTab)) {
                int by = bodyY + 220;
                int bw = rightW - 28;
                boolean h1 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by && mouseY <= by + 30;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 30, "✨ 구역 경계선 빛기둥 표시", 0xFF059669, 0xFF047857, 0xFF34D399, h1, true);
                final String a1 = "act:highlight:" + sel.id();
                hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 30, () -> handleAction(a1)));

                int by2 = by + 38;
                String extLabel = sel.overdue() ? "💰 연체금 납부 및 즉시 연장"
                        : ("week".equals(sel.rentType()) ? "📜 주세 1주(7일) 연장하기" : "⏳ 일세 1일 연장하기");
                boolean canExt = sel.overdue() || !"sale".equals(sel.rentType());
                boolean h2 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by2 && mouseY <= by2 + 30;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by2, bw, 30, extLabel, 0xFFD97706, 0xFFB45309, 0xFFFBBF24, h2, canExt);
                if (canExt) {
                    final String a2 = "act:extend:" + sel.id();
                    hits.add(new GyulUiKit.HitRect(rightX + 14, by2, bw, 30, () -> handleAction(a2)));
                }

                int by3 = by2 + 38;
                int halfW = (bw - 8) / 2;
                boolean h3 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + halfW && mouseY >= by3 && mouseY <= by3 + 28;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by3, halfW, 28, "🔑 초대 관리", 0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, h3, true);
                hits.add(new GyulUiKit.HitRect(rightX + 14, by3, halfW, 28, () -> handleAction("tab:invite")));

                int bx4 = rightX + 14 + halfW + 8;
                boolean h4 = mouseX >= bx4 && mouseX <= bx4 + halfW && mouseY >= by3 && mouseY <= by3 + 28;
                GyulUiKit.drawPillButton(g, this.font, bx4, by3, halfW, 28, "📄 해지/반납", 0xFFB91C1C, 0xFF991B1B, 0xFFEF4444, h4, true);
                final String a4 = "act:sell:" + sel.id();
                hits.add(new GyulUiKit.HitRect(bx4, by3, halfW, 28, () -> handleAction(a4)));
            } else if ("market".equals(activeTab)) {
                int by = bodyY + 222;
                int bw = rightW - 28;
                if ("both".equals(sel.rentType())) {
                    int halfW = (bw - 8) / 2;
                    boolean hd = mouseX >= rightX + 14 && mouseX <= rightX + 14 + halfW && mouseY >= by && mouseY <= by + 34;
                    GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, halfW, 34, "📅 일세 계약 (1일)", 0xFF0284C7, 0xFF0369A1, 0xFF38BDF8, hd, true);
                    final String ad = "act:buy_day:" + sel.id();
                    hits.add(new GyulUiKit.HitRect(rightX + 14, by, halfW, 34, () -> handleAction(ad)));

                    int bx2 = rightX + 14 + halfW + 8;
                    boolean hw = mouseX >= bx2 && mouseX <= bx2 + halfW && mouseY >= by && mouseY <= by + 34;
                    GyulUiKit.drawPillButton(g, this.font, bx2, by, halfW, 34, "📜 주세 계약 (7일)", 0xFFD97706, 0xFFB45309, 0xFFFACC15, hw, true);
                    final String aw = "act:buy_week:" + sel.id();
                    hits.add(new GyulUiKit.HitRect(bx2, by, halfW, 34, () -> handleAction(aw)));
                } else if ("week".equals(sel.rentType())) {
                    boolean hw = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by && mouseY <= by + 34;
                    GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 34, "📜 주세 계약하기 (7일 · 무보증금)", 0xFFD97706, 0xFFB45309, 0xFFFACC15, hw, true);
                    final String aw = "act:buy_week:" + sel.id();
                    hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 34, () -> handleAction(aw)));
                } else if ("rent".equals(sel.rentType())) {
                    boolean hd = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by && mouseY <= by + 34;
                    GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 34, "📅 일세 계약하기 (1일 · 무보증금)", 0xFF0284C7, 0xFF0369A1, 0xFF38BDF8, hd, true);
                    final String ad = "act:buy_day:" + sel.id();
                    hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 34, () -> handleAction(ad)));
                } else {
                    boolean hs = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by && mouseY <= by + 34;
                    GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, bw, 34, "🏡 이 부지 즉시 영구 분양하기", 0xFF059669, 0xFF047857, 0xFF34D399, hs, true);
                    final String as = "act:buy:" + sel.id();
                    hits.add(new GyulUiKit.HitRect(rightX + 14, by, bw, 34, () -> handleAction(as)));
                }

                int by2 = by + 44;
                boolean h2 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= by2 && mouseY <= by2 + 30;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by2, bw, 30, "📍 매물 현장으로 구경가기", 0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, h2, true);
                final String atp = "act:tp:" + sel.id();
                hits.add(new GyulUiKit.HitRect(rightX + 14, by2, bw, 30, () -> handleAction(atp)));
            } else {
                g.text(this.font, "이 부지(농장·집)에 초대·권한 설정할 친구 닉네임", rightX + 18, bodyY + 218, 0xFF6EE7B7, true);
                int by = bodyY + 260;
                int bw = rightW - 28;
                int halfW = (bw - 8) / 2;
                int bx2 = rightX + 14 + halfW + 8;

                // 1줄: 출입만 초대 / 농사·작업 권한 포함 초대
                boolean h1 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + halfW && mouseY >= by && mouseY <= by + 26;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, halfW, 26, "➕ 출입만 초대", 0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, h1, true);
                final String ai = "act:invite:" + sel.id();
                hits.add(new GyulUiKit.HitRect(rightX + 14, by, halfW, 26, () -> handleAction(ai)));

                boolean hp = mouseX >= bx2 && mouseX <= bx2 + halfW && mouseY >= by && mouseY <= by + 26;
                GyulUiKit.drawPillButton(g, this.font, bx2, by, halfW, 26, "🌾 초대+작업권한", 0xFF059669, 0xFF047857, 0xFF34D399, hp, true);
                final String aip = "act:invite_perm:" + sel.id();
                hits.add(new GyulUiKit.HitRect(bx2, by, halfW, 26, () -> handleAction(aip)));

                // 2줄: 이 부지 작업권한 ON/OFF / 추방
                int by2 = by + 32;
                boolean ht = mouseX >= rightX + 14 && mouseX <= rightX + 14 + halfW && mouseY >= by2 && mouseY <= by2 + 24;
                GyulUiKit.drawPillButton(g, this.font, rightX + 14, by2, halfW, 24, "🔄 작업권한 ON/OFF", 0xFFD97706, 0xFFB45309, 0xFFFBBF24, ht, true);
                final String at = "act:pperm_toggle:" + sel.id();
                hits.add(new GyulUiKit.HitRect(rightX + 14, by2, halfW, 24, () -> handleAction(at)));

                boolean h2 = mouseX >= bx2 && mouseX <= bx2 + halfW && mouseY >= by2 && mouseY <= by2 + 24;
                GyulUiKit.drawPillButton(g, this.font, bx2, by2, halfW, 24, "➖ 부지 추방", 0xFFB91C1C, 0xFF991B1B, 0xFFEF4444, h2, true);
                final String ak = "act:kick:" + sel.id();
                hits.add(new GyulUiKit.HitRect(bx2, by2, halfW, 24, () -> handleAction(ak)));
            }
        } else {
            g.centeredText(this.font, "좌측 목록에서 부지를 선택하세요", rightX + rightW / 2, bodyY + bodyH / 2, 0xFF94A3B8);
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

    private void handleAction(String action) {
        if ("close".equals(action)) { this.onClose(); return; }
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
            if ("invite".equals(op) || "invite_perm".equals(op) || "pperm_toggle".equals(op) || "kick".equals(op)) {
                String nick = (nickBox != null) ? nickBox.getValue().trim() : "";
                if (nick.isEmpty()) {
                    showToast("닉네임을 먼저 입력해주세요!", true);
                    GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                    return;
                }
                GyulbitGachaMod.sendServerCommand("gyul_re_action " + op + " " + pid + " " + nick);
                if (nickBox != null) nickBox.setValue("");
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
