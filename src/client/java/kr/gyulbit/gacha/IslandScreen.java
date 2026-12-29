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
 * 귤빛마을 하늘섬 통합 관리 60fps UI (SuperiorSkyblock2 + 섬.sk 100% 연동)
 */
public class IslandScreen extends Screen {
    private static final Identifier TEX_BG = GyulUiKit.tex("bg_island.png");

    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "main"; // main | social | danger
    private int socialPage = 0;
    private boolean confirmDelete = false;

    private EditBox nameBox;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public IslandScreen(String initTab) {
        super(Component.literal("귤빛 하늘섬 관리"));
        if ("social".equals(initTab) || "danger".equals(initTab)) this.activeTab = initTab;
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    @Override
    protected void init() {
        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(390, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        this.nameBox = new EditBox(this.font, px + 18, py + panelH - 42, 220, 22, Component.literal("섬 이름 입력"));
        this.nameBox.setMaxLength(20);
        this.nameBox.setHint(Component.literal("새 섬 이름 입력 (예: 귤빛낙원)"));
        this.addRenderableWidget(this.nameBox);
        updateWidgetVis();
    }

    private void updateWidgetVis() {
        if (nameBox != null) {
            boolean show = "main".equals(activeTab);
            nameBox.visible = show;
            nameBox.active = show;
        }
    }

    private void runAndClose(String cmd, String toast) {
        GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.25f);
        GyulbitGachaMod.sendServerCommand(cmd);
        if (toast != null && !toast.isEmpty()) showToast(toast, false);
        this.onClose();
    }

    private void runStay(String cmd, String toast) {
        GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.3f);
        GyulbitGachaMod.sendServerCommand(cmd);
        int[] pal = {0x34D399, 0x38BDF8, 0xFDE047};
        GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 30, pal);
        if (toast != null && !toast.isEmpty()) showToast(toast, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;

        hits.clear();
        updateWidgetVis();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x7E0A1420);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x38BDF8, 0x34D399, 0xFDE047, 24);

        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(390, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 헤더
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD0E222E, 0xDD08151E, 0xFF38BDF8, 0xFF34D399);
        g.text(this.font, "🏝 귤빛마을 하늘섬 통합 관리 센터", px + 14, py - 26, 0xFFFDE68A, true);

        int closeX = px + panelW - 30;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF7F1D1D, 0xFF450A0A, 0xFFEF4444, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        // 탭 바
        int tabY = py + 2;
        int tabH = 26;
        String[][] tabs = {
                {"main", "🏝 내 섬 관리 · 이동"},
                {"social", "👥 친구 초대 · 섬 방문"},
                {"danger", "⚠ 섬 탈퇴 · 안전 삭제"}
        };
        int tabW = 180;
        for (int i = 0; i < tabs.length; i++) {
            int tx = px + 4 + i * (tabW + 8);
            boolean sel = tabs[i][0].equals(activeTab);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            int acc = "danger".equals(tabs[i][0]) ? 0xEF4444 : 0x34D399;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tabW, tabH, tabs[i][1], acc, sel, hov);
            final String k = tabs[i][0];
            hits.add(new GyulUiKit.HitRect(tx, tabY, tabW, tabH, () -> {
                activeTab = k;
                confirmDelete = false;
                updateWidgetVis();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
            }));
        }

        int bodyY = py + 36;
        int bodyH = panelH - 40;

        if ("social".equals(activeTab)) {
            drawSocialTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else if ("danger".equals(activeTab)) {
            drawDangerTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else {
            drawMainTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawMainTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC0C1D28, 0xCC07121A, 0x8838BDF8, 0xFF34D399);

        // 3x3 원클릭 하늘섬 컨트롤 카드
        Object[][] cards = {
                {"✨ 내 섬 생성", "나만의 하늘섬을 즉시 생성!", 0xFF059669, 0xFF34D399, (Runnable) () -> runAndClose("is create", "내 섬 생성 중...")},
                {"🚀 내 섬 이동", "내가 속한 섬으로 즉시 워프!", 0xFF0284C7, 0xFF38BDF8, (Runnable) () -> runAndClose("is go", "내 섬으로 이동!")},
                {"📋 섬 관리 패널", "전체 섬 상세 관리 열기", 0xFFD97706, 0xFFFBBF24, (Runnable) () -> runAndClose("is panel", "")},
                {"📍 스폰 위치 설정", "현재 위치를 섬 도착지로 지정", 0xFF0891B2, 0xFF22D3EE, (Runnable) () -> runStay("is setteleport", "섬 스폰 위치가 설정되었습니다!")},
                {"⚙ 섬 환경 설정", "날씨·몹스폰·기본 규칙 변경", 0xFF7C3AED, 0xFFA78BFA, (Runnable) () -> runAndClose("is settings", "")},
                {"🛡 멤버 권한 설정", "섬원·방문객 건축/상자 권한", 0xFF2563EB, 0xFF60A5FA, (Runnable) () -> runAndClose("is permissions", "")},
                {"💎 섬 업그레이드", "섬 크기·최대 인원 확장", 0xFF10B981, 0xFF6EE7B7, (Runnable) () -> runAndClose("is upgrade", "")},
                {"🏆 섬 랭킹 보기", "귤빛마을 인기 하늘섬 순위", 0xFFEAB308, 0xFFFDE047, (Runnable) () -> runAndClose("is top", "")},
                {"💌 초대 수락 / 거절", "받은 섬 초대 즉시 수락!", 0xFFEC4899, 0xFFF472B6, (Runnable) () -> runStay("is accept", "받은 섬 초대를 수락했습니다!")}
        };

        int cols = 3, pad = 14, gap = 10;
        int cw = (panelW - pad * 2 - gap * (cols - 1)) / cols;
        int ch = 74;

        for (int i = 0; i < cards.length; i++) {
            int col = i % cols;
            int row = i / cols;
            int cx = px + pad + col * (cw + gap);
            int cy = bodyY + 12 + row * (ch + gap);
            String title = (String) cards[i][0];
            String desc = (String) cards[i][1];
            int btnCol = (Integer) cards[i][2];
            int bdrCol = (Integer) cards[i][3];
            Runnable act = (Runnable) cards[i][4];

            boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + ch;
            GyulUiKit.fillRoundedR(g, cx, cy, cw, ch, 10, hov ? 0xDD153244 : 0xCC0F2533, hov ? 0xDD0D202C : 0xCC091822);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, ch, 10, hov ? 0xFFFDE047 : bdrCol);
            g.text(this.font, title, cx + 10, cy + 10, 0xFFF8FAFC, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, desc, cw - 20), cx + 10, cy + 28, 0xFFCBD5E1, false);

            GyulUiKit.drawPillButton(g, this.font, cx + 10, cy + ch - 24, cw - 20, 18, "실행하기 ▶", btnCol, 0xFF111827, bdrCol, hov, true);
            hits.add(new GyulUiKit.HitRect(cx, cy, cw, ch, act));
        }

        // 하단 바: 섬 이름 변경 + 초대 거절
        int footY = bodyY + bodyH - 42;
        int rnX = px + 246;
        boolean rnH = mouseX >= rnX && mouseX <= rnX + 110 && mouseY >= footY && mouseY <= footY + 22;
        GyulUiKit.drawPillButton(g, this.font, rnX, footY, 110, 22, "✏ 섬 이름 변경", 0xFF059669, 0xFF047857, 0xFF34D399, rnH, true);
        hits.add(new GyulUiKit.HitRect(rnX, footY, 110, 22, () -> {
            String nm = (nameBox != null) ? nameBox.getValue().trim() : "";
            if (nm.isEmpty()) { showToast("새 섬 이름을 먼저 입력해주세요!", true); return; }
            runStay("is name " + nm, "섬 이름을 '" + nm + "'(으)로 변경 요청했습니다!");
            if (nameBox != null) nameBox.setValue("");
        }));

        int denX = px + panelW - 140;
        boolean denH = mouseX >= denX && mouseX <= denX + 126 && mouseY >= footY && mouseY <= footY + 22;
        GyulUiKit.drawPillButton(g, this.font, denX, footY, 126, 22, "✕ 받은 초대 거절", 0xFF991B1B, 0xFF7F1D1D, 0xFFEF4444, denH, true);
        hits.add(new GyulUiKit.HitRect(denX, footY, 126, 22, () -> runStay("is deny", "받은 섬 초대를 거절했습니다.")));
    }

    private void drawSocialTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD20C1D28, 0xD207121A, 0xAA34D399, 0xFF38BDF8);

        Minecraft mc = Minecraft.getInstance();
        String selfName = (mc != null && mc.player != null) ? mc.player.getName().getString() : "";
        List<PlayerInfo> others = new ArrayList<>();
        if (mc != null && mc.getConnection() != null) {
            for (PlayerInfo pi : mc.getConnection().getOnlinePlayers()) {
                if (pi.getProfile() != null && !selfName.equalsIgnoreCase(pi.getProfile().name())) {
                    others.add(pi);
                }
            }
        }

        g.text(this.font, "👥 접속 중인 귤빛마을 유저 (" + others.size() + "명) — 원클릭 섬 초대 / 방문", px + 16, bodyY + 12, 0xFFFDE68A, true);

        if (others.isEmpty()) {
            g.centeredText(this.font, "현재 접속 중인 다른 유저가 없습니다.", px + panelW / 2, bodyY + bodyH / 2, 0xFF94A3B8);
            return;
        }

        int cols = 2, rows = 4, perPage = cols * rows;
        int totalPages = Math.max(1, (others.size() + perPage - 1) / perPage);
        if (socialPage >= totalPages) socialPage = totalPages - 1;
        if (socialPage < 0) socialPage = 0;

        int pad = 14, gap = 10;
        int cw = (panelW - pad * 2 - gap) / cols;
        int ch = (bodyH - 72 - gap * (rows - 1)) / rows;
        int start = socialPage * perPage;
        int end = Math.min(others.size(), start + perPage);

        for (int i = start; i < end; i++) {
            PlayerInfo pi = others.get(i);
            String pname = pi.getProfile().name();
            int idx = i - start;
            int col = idx % cols;
            int row = idx / cols;
            int cx = px + pad + col * (cw + gap);
            int cy = bodyY + 34 + row * (ch + gap);

            GyulUiKit.fillRoundedR(g, cx, cy, cw, ch, 10, 0xCC112A38, 0xCC0A1A24);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, ch, 10, 0x6638BDF8);

            int hsz = Math.min(30, ch - 12);
            PlayerFaceExtractor.extractRenderState(g, pi.getSkin(), cx + 10, cy + (ch - hsz) / 2, hsz);
            g.text(this.font, pname, cx + hsz + 20, cy + (ch - 8) / 2, 0xFFF8FAFC, true);

            int visX = cx + cw - 58;
            int invX = visX - 58;
            int by = cy + (ch - 22) / 2;
            boolean hInv = mouseX >= invX && mouseX <= invX + 52 && mouseY >= by && mouseY <= by + 22;
            boolean hVis = mouseX >= visX && mouseX <= visX + 52 && mouseY >= by && mouseY <= by + 22;
            GyulUiKit.drawPillButton(g, this.font, invX, by, 52, 22, "초대", 0xFF059669, 0xFF047857, 0xFF34D399, hInv, true);
            GyulUiKit.drawPillButton(g, this.font, visX, by, 52, 22, "방문", 0xFF0284C7, 0xFF0369A1, 0xFF38BDF8, hVis, true);
            hits.add(new GyulUiKit.HitRect(invX, by, 52, 22, () -> runStay("is invite " + pname, pname + "님에게 섬 초대를 보냈습니다!")));
            hits.add(new GyulUiKit.HitRect(visX, by, 52, 22, () -> runAndClose("is visit " + pname, pname + "님의 섬으로 이동!")));
        }

        int navY = bodyY + bodyH - 30;
        boolean ph = mouseX >= px + 14 && mouseX <= px + 74 && mouseY >= navY && mouseY <= navY + 22;
        boolean nh = mouseX >= px + panelW - 74 && mouseX <= px + panelW - 14 && mouseY >= navY && mouseY <= navY + 22;
        GyulUiKit.drawPillButton(g, this.font, px + 14, navY, 60, 22, "◀ 이전", 0xFF1F2937, 0xFF111827, 0xFF475569, ph, socialPage > 0);
        GyulUiKit.drawPillButton(g, this.font, px + panelW - 74, navY, 60, 22, "다음 ▶", 0xFF1F2937, 0xFF111827, 0xFF475569, nh, socialPage < totalPages - 1);
        if (socialPage > 0) hits.add(new GyulUiKit.HitRect(px + 14, navY, 60, 22, () -> socialPage--));
        if (socialPage < totalPages - 1) hits.add(new GyulUiKit.HitRect(px + panelW - 74, navY, 60, 22, () -> socialPage++));
        g.centeredText(this.font, (socialPage + 1) + " / " + totalPages, px + panelW / 2, navY + 7, 0xFFE2E8F0);
    }

    private void drawDangerTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD8221014, 0xD814090B, 0xAAEF4444, 0xFFEF4444);
        int cx = px + panelW / 2;

        g.centeredText(this.font, "⚠ 섬 탈퇴 및 완전 삭제 안전 관리 구역 ⚠", cx, bodyY + 28, 0xFFFCA5A5);
        g.centeredText(this.font, "삭제된 섬의 건축물과 상자는 복구할 수 없습니다! (내 인벤토리는 안전하게 유지)", cx, bodyY + 50, 0xFFCBD5E1);

        int bw = 240;
        int by1 = bodyY + 110;
        boolean hLeave = mouseX >= cx - bw / 2 && mouseX <= cx + bw / 2 && mouseY >= by1 && mouseY <= by1 + 36;
        GyulUiKit.drawPillButton(g, this.font, cx - bw / 2, by1, bw, 36, "🚪 현재 소속 섬에서 탈퇴하기", 0xFFD97706, 0xFFB45309, 0xFFFBBF24, hLeave, true);
        hits.add(new GyulUiKit.HitRect(cx - bw / 2, by1, bw, 36, () -> runAndClose("is leave", "섬에서 탈퇴했습니다.")));

        int by2 = by1 + 58;
        if (!confirmDelete) {
            boolean hDel = mouseX >= cx - bw / 2 && mouseX <= cx + bw / 2 && mouseY >= by2 && mouseY <= by2 + 36;
            GyulUiKit.drawPillButton(g, this.font, cx - bw / 2, by2, bw, 36, "🗑 내 섬 완전 삭제 (2단계 확인)", 0xFFB91C1C, 0xFF7F1D1D, 0xFFEF4444, hDel, true);
            hits.add(new GyulUiKit.HitRect(cx - bw / 2, by2, bw, 36, () -> {
                confirmDelete = true;
                GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.8f, 0.8f);
            }));
        } else {
            g.centeredText(this.font, "정말로 내 섬을 영구 삭제하시겠습니까?", cx, by2 - 14, 0xFFFDE047);
            boolean hYes = mouseX >= cx - 145 && mouseX <= cx - 5 && mouseY >= by2 + 6 && mouseY <= by2 + 42;
            boolean hNo = mouseX >= cx + 5 && mouseX <= cx + 145 && mouseY >= by2 + 6 && mouseY <= by2 + 42;
            GyulUiKit.drawPillButton(g, this.font, cx - 145, by2 + 6, 140, 36, "✔ 네, 삭제합니다", 0xFFDC2626, 0xFF991B1B, 0xFFF87171, hYes, true);
            GyulUiKit.drawPillButton(g, this.font, cx + 5, by2 + 6, 140, 36, "✕ 취소", 0xFF059669, 0xFF047857, 0xFF34D399, hNo, true);
            hits.add(new GyulUiKit.HitRect(cx - 145, by2 + 6, 140, 36, () -> runAndClose("is disband", "섬 삭제를 요청했습니다.")));
            hits.add(new GyulUiKit.HitRect(cx + 5, by2 + 6, 140, 36, () -> confirmDelete = false));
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
        if (GyulbitGachaMod.activeIslandScreen == this) {
            GyulbitGachaMod.activeIslandScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
