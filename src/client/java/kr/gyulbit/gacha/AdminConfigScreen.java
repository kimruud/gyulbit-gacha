package kr.gyulbit.gacha;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * 귤빛마을 관리자 통합 설정 콘솔 60fps UI (관리자설정.sk 100% 실시간 연동 · OP 전용)
 */
public class AdminConfigScreen extends Screen {
    public record ToggleEntry(
            String key,
            String title,
            String desc,
            boolean enabled
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_admin.png");

    private final List<ToggleEntry> toggles = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "rules"; // rules | tools
    private String worldName = "world";
    private String weatherLabel = "자연";
    private String timeLabel = "자연";

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public AdminConfigScreen(List<ToggleEntry> list, String worldName, String weatherLbl, String timeLbl) {
        super(Component.literal("귤빛 관리자 콘솔"));
        if (list != null) this.toggles.addAll(list);
        if (worldName != null && !worldName.isEmpty()) this.worldName = worldName;
        if (weatherLbl != null && !weatherLbl.isEmpty()) this.weatherLabel = weatherLbl;
        if (timeLbl != null && !timeLbl.isEmpty()) this.timeLabel = timeLbl;
    }

    public void syncState(List<ToggleEntry> list, String worldName, String weatherLbl, String timeLbl, String toast, boolean isErr) {
        if (list != null) {
            this.toggles.clear();
            this.toggles.addAll(list);
        }
        if (worldName != null && !worldName.isEmpty()) this.worldName = worldName;
        if (weatherLbl != null && !weatherLbl.isEmpty()) this.weatherLabel = weatherLbl;
        if (timeLbl != null && !timeLbl.isEmpty()) this.timeLabel = timeLbl;
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        int[] pal = {0x22D3EE, 0xFBBF24, 0x4ADE80};
        GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 24, pal);
        GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7f, 1.35f);
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;

        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x82070B14);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x22D3EE, 0xFBBF24, 0x818CF8, 22);

        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(390, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 헤더
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD0D1624, 0xDD070C14, 0xFF22D3EE, 0xFFFBBF24);
        g.text(this.font, "⚙ 귤빛마을 관리자 통합 설정 콘솔  [" + worldName + "]", px + 14, py - 26, 0xFF67E8F9, true);

        int closeX = px + panelW - 30;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF7F1D1D, 0xFF450A0A, 0xFFEF4444, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        // 탭 바
        int tabY = py + 2;
        int tabH = 26;
        boolean sRu = "rules".equals(activeTab);
        boolean sTo = "tools".equals(activeTab);
        boolean hRu = mouseX >= px + 4 && mouseX <= px + 214 && mouseY >= tabY && mouseY <= tabY + tabH;
        boolean hTo = mouseX >= px + 222 && mouseX <= px + 432 && mouseY >= tabY && mouseY <= tabY + tabH;
        GyulUiKit.drawTabPill(g, this.font, px + 4, tabY, 210, tabH, "🎛 전 월드 규칙 · ON/OFF 제어", 0x22D3EE, sRu, hRu);
        GyulUiKit.drawTabPill(g, this.font, px + 222, tabY, 210, tabH, "🛠 유지보수 · 날씨/시간 고정", 0xFBBF24, sTo, hTo);
        hits.add(new GyulUiKit.HitRect(px + 4, tabY, 210, tabH, () -> activeTab = "rules"));
        hits.add(new GyulUiKit.HitRect(px + 222, tabY, 210, tabH, () -> activeTab = "tools"));

        int bodyY = py + 36;
        int bodyH = panelH - 40;

        if (sTo) {
            drawToolsTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else {
            drawRulesTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawRulesTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC0C1422, 0xCC070C16, 0x8822D3EE, 0xFF22D3EE);
        int cols = 3, pad = 14, gap = 10;
        int cw = (panelW - pad * 2 - gap * (cols - 1)) / cols;
        int ch = 96;

        for (int i = 0; i < toggles.size(); i++) {
            ToggleEntry te = toggles.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = px + pad + col * (cw + gap);
            int cy = bodyY + 14 + row * (ch + gap);
            boolean on = te.enabled();
            boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + ch;

            GyulUiKit.fillRoundedR(g, cx, cy, cw, ch, 10,
                    on ? 0xDD0F2E26 : 0xCC241218, on ? 0xDD081C17 : 0xCC160B0F);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, ch, 10, hov ? 0xFFFDE047 : (on ? 0xFF34D399 : 0xFFEF4444));

            g.text(this.font, te.title(), cx + 10, cy + 12, 0xFFF8FAFC, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, te.desc(), cw - 20), cx + 10, cy + 30, 0xFFCBD5E1, false);

            String badge = on ? "● ON (활성화됨)" : "○ OFF (꺼짐)";
            GyulUiKit.drawPillButton(g, this.font, cx + 10, cy + ch - 28, cw - 20, 20, badge,
                    on ? 0xFF059669 : 0xFF991B1B, on ? 0xFF047857 : 0xFF7F1D1D,
                    on ? 0xFF4ADE80 : 0xFFF87171, hov, true);

            final String k = te.key();
            hits.add(new GyulUiKit.HitRect(cx, cy, cw, ch, () -> {
                GyulbitGachaMod.sendServerCommand("gyul_admin_toggle " + k);
            }));
        }
    }

    private void drawToolsTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC0C1422, 0xCC070C16, 0x88FBBF24, 0xFFFBBF24);

        g.text(this.font, "⚡ 원클릭 서버 유지보수 · 진단", px + 16, bodyY + 14, 0xFFFDE68A, true);
        String[][] tools = {
                {"clean_chat", "🧹 전체 채팅 청소", "채팅창을 깔끔하게 비웁니다"},
                {"clean_drop", "🗑 바닥 아이템 청소", "바닥의 잡템을 즉시 정리합니다"},
                {"optimize", "🚀 서버 최적화", "메모리·엔티티 최적화 실행"},
                {"diagnose", "🔍 월드·포탈 진단", "전 월드 규칙 및 엔드포탈 진단"}
        };
        int bw = (panelW - 44) / 2;
        for (int i = 0; i < tools.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int bx = px + 16 + col * (bw + 12);
            int by = bodyY + 34 + row * 48;
            boolean hov = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + 38;
            GyulUiKit.drawPillButton(g, this.font, bx, by, bw, 38, tools[i][1] + "  (" + tools[i][2] + ")",
                    0xFF1E3A5F, 0xFF13253D, 0xFF38BDF8, hov, true);
            final String k = tools[i][0];
            hits.add(new GyulUiKit.HitRect(bx, by, bw, 38, () -> GyulbitGachaMod.sendServerCommand("gyul_admin_tool " + k)));
        }

        // 날씨 고정
        int wy = bodyY + 146;
        g.text(this.font, "🌦 현재 월드 날씨 고정 [" + worldName + "]: " + weatherLabel, px + 16, wy, 0xFF67E8F9, true);
        String[][] wBtns = {{"weather_clear", "☀ 맑음 고정"}, {"weather_rain", "🌧 비 고정"}, {"weather_off", "🔓 날씨 고정 해제"}};
        int ww = (panelW - 48) / 3;
        for (int i = 0; i < wBtns.length; i++) {
            int bx = px + 16 + i * (ww + 8);
            boolean hov = mouseX >= bx && mouseX <= bx + ww && mouseY >= wy + 18 && mouseY <= wy + 48;
            GyulUiKit.drawPillButton(g, this.font, bx, wy + 18, ww, 30, wBtns[i][1], 0xFF0284C7, 0xFF0369A1, 0xFF38BDF8, hov, true);
            final String k = wBtns[i][0];
            hits.add(new GyulUiKit.HitRect(bx, wy + 18, ww, 30, () -> GyulbitGachaMod.sendServerCommand("gyul_admin_tool " + k)));
        }

        // 시간 고정
        int ty = bodyY + 216;
        g.text(this.font, "🕒 현재 월드 시간 고정 [" + worldName + "]: " + timeLabel, px + 16, ty, 0xFFFDE68A, true);
        String[][] tBtns = {{"time_day", "🌅 아침(1000)"}, {"time_noon", "☀ 정오(6000)"}, {"time_sunset", "🌇 노을(12500)"}, {"time_night", "🌙 밤(13000)"}, {"time_off", "🔓 해제"}};
        int tw = (panelW - 64) / 5;
        for (int i = 0; i < tBtns.length; i++) {
            int bx = px + 16 + i * (tw + 8);
            boolean hov = mouseX >= bx && mouseX <= bx + tw && mouseY >= ty + 18 && mouseY <= ty + 48;
            GyulUiKit.drawPillButton(g, this.font, bx, ty + 18, tw, 30, tBtns[i][1], 0xFFD97706, 0xFFB45309, 0xFFFBBF24, hov, true);
            final String k = tBtns[i][0];
            hits.add(new GyulUiKit.HitRect(bx, ty + 18, tw, 30, () -> GyulbitGachaMod.sendServerCommand("gyul_admin_tool " + k)));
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
        if (GyulbitGachaMod.activeAdminScreen == this) {
            GyulbitGachaMod.activeAdminScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
