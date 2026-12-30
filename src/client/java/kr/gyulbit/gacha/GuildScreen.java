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
 * 귤빛마을 길드 통합 관리 60fps UI (길드.sk 100% 연동 · 길드 정보/금고/버프/레벨업/길드원 머리/초대/채팅)
 */
public class GuildScreen extends Screen {
    public record GuildMember(String name, String role, boolean online) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_guild.png");

    private final List<GuildMember> members = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private boolean inGuild = false;
    private boolean isLeader = false;
    private boolean isOfficer = false;
    private String guildName = "";
    private int guildLevel = 1;
    private int maxMembers = 10;
    private long guildBank = 0;
    private long nextLvCost = 0;
    private String buffDesc = "";
    private String pendingGuild = "";

    private String activeTab = "info"; // info | members | invite
    private EditBox textBox;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public GuildScreen(boolean inGuild, boolean isLeader, boolean isOfficer, String guildName,
                       int guildLevel, int maxMembers, long guildBank, long nextLvCost,
                       String buffDesc, String pendingGuild, List<GuildMember> list) {
        super(Component.literal("귤빛 길드"));
        syncState(inGuild, isLeader, isOfficer, guildName, guildLevel, maxMembers, guildBank, nextLvCost, buffDesc, pendingGuild, list, "", false, false);
    }

    public void syncState(boolean inGuild, boolean isLeader, boolean isOfficer, String guildName,
                          int guildLevel, int maxMembers, long guildBank, long nextLvCost,
                          String buffDesc, String pendingGuild, List<GuildMember> list,
                          String toast, boolean isErr, boolean celeb) {
        this.inGuild = inGuild;
        this.isLeader = isLeader;
        this.isOfficer = isOfficer;
        this.guildName = (guildName != null) ? guildName : "";
        this.guildLevel = Math.max(1, guildLevel);
        this.maxMembers = Math.max(1, maxMembers);
        this.guildBank = Math.max(0, guildBank);
        this.nextLvCost = Math.max(0, nextLvCost);
        this.buffDesc = (buffDesc != null) ? buffDesc : "";
        this.pendingGuild = (pendingGuild != null) ? pendingGuild : "";
        if (list != null) {
            this.members.clear();
            this.members.addAll(list);
        }
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celeb) {
            int[] pal = {0xFDE047, 0x38BDF8, 0xA855F7, 0x4ADE80};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 38, pal);
            GyulbitGachaMod.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.15f);
        }
        updateWidgetVis();
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    @Override
    protected void init() {
        int panelW = Math.min(720, this.width - 28);
        int panelH = Math.min(400, this.height - 40);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        this.textBox = new EditBox(this.font, px + 24, py + panelH - 42, 260, 22, Component.literal("입력"));
        this.textBox.setMaxLength(40);
        this.addRenderableWidget(this.textBox);
        updateWidgetVis();
    }

    private void updateWidgetVis() {
        if (textBox != null) {
            boolean show = !inGuild || "info".equals(activeTab);
            textBox.visible = show;
            textBox.active = show;
            textBox.setHint(Component.literal(inGuild ? "길드 채팅 메시지 입력..." : "새 길드 이름 입력 (창설)..."));
        }
    }

    private void drawHead(GuiGraphicsExtractor g, String name, int x, int y, int sz, int borderCol) {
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
        GyulUiKit.fillRoundedR(g, x - 2, y - 2, sz + 4, sz + 4, 5, 0xFF1E293B, 0xFF0F172A);
        GyulUiKit.drawRoundedBorderR(g, x - 2, y - 2, sz + 4, sz + 4, 5, borderCol);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, sz);
        } else {
            String initial = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "?";
            g.centeredText(this.font, initial, x + sz / 2, y + sz / 2 - 4, 0xFFFDE68A);
        }
    }

    private boolean isAlreadyMember(String pname) {
        for (GuildMember m : members) {
            if (m.name().equalsIgnoreCase(pname)) return true;
        }
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        float elapsed = (now - openMs) / 1000.0f;
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, this.width, this.height, 0xFFFFFFFF);
        g.fill(0, 0, this.width, this.height, 0x8C070A16);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, elapsed, 20, 0xFFFBBF24, 0xFF38BDF8);

        int panelW = Math.min(720, this.width - 28);
        int panelH = Math.min(400, this.height - 40);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 헤더
        GyulUiKit.drawGlassPanel(g, px, py, panelW, 44, 0xDD151A2E, 0xDD0A0D1A, 0xAAFBBF24, 0xFFFBBF24);
        String title = inGuild ? ("🏰 길드 <" + guildName + ">  Lv." + guildLevel) : "🏰 귤빛마을 길드 본부";
        g.text(this.font, title, px + 16, py + 10, 0xFFFDE047, true);
        String sub = inGuild
                ? ("길드원 " + members.size() + "/" + maxMembers + "명  ·  금고 " + GyulUiKit.fmtWon(guildBank))
                : "동료들과 길드를 창설하고 전용 버프와 금고를 함께 성장시키세요!";
        g.text(this.font, sub, px + 16, py + 25, 0xFFCBD5E1, false);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py + 10 && mouseY <= py + 34;
        GyulUiKit.drawPillButton(g, this.font, closeX, py + 10, 24, 24, "✕",
                0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py + 10, 24, 24, this::onClose));

        if (!inGuild) {
            drawNoGuild(g, px, py + 54, panelW, panelH - 54, mouseX, mouseY);
        } else {
            int tabY = py + 52;
            String[][] tabs = {{"info", "🏰 길드 본부·금고"}, {"members", "👥 길드원 (" + members.size() + ")"}, {"invite", "💌 유저 초대"}};
            for (int i = 0; i < tabs.length; i++) {
                int tx = px + i * 144;
                boolean act = tabs[i][0].equals(activeTab);
                boolean hov = mouseX >= tx && mouseX <= tx + 136 && mouseY >= tabY && mouseY <= tabY + 26;
                GyulUiKit.drawTabPill(g, this.font, tx, tabY, 136, 26, tabs[i][1], act, hov, 0xFFF59E0B);
                final String tk = tabs[i][0];
                hits.add(new GyulUiKit.HitRect(tx, tabY, 136, 26, () -> {
                    activeTab = tk;
                    updateWidgetVis();
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.2f);
                }));
            }

            // 우측 상단 탈퇴/해산
            int outX = px + panelW - 92;
            boolean outHov = mouseX >= outX && mouseX <= outX + 92 && mouseY >= tabY && mouseY <= tabY + 26;
            GyulUiKit.drawPillButton(g, this.font, outX, tabY, 92, 26, isLeader ? "길드 해산" : "길드 탈퇴",
                    0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, outHov, true);
            hits.add(new GyulUiKit.HitRect(outX, tabY, 92, 26, () -> {
                GyulbitGachaMod.sendServerCommand(isLeader ? "gyul_guild_action disband" : "gyul_guild_action leave");
            }));

            int bodyY = tabY + 34;
            int bodyH = panelH - (bodyY - py);
            if ("info".equals(activeTab)) drawInfoTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
            else if ("members".equals(activeTab)) drawMembersTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
            else drawInviteTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        }

        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        if (now < toastUntilMs && !toastMsg.isEmpty()) {
            GyulUiKit.drawToast(g, this.font, this.width / 2, py + panelH - 18, toastMsg, toastErr);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawNoGuild(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD20F172A, 0xD2090E1A, 0x88FBBF24, 0xFFFBBF24);
        int cx = px + panelW / 2;
        g.centeredText(this.font, "소속된 길드가 없습니다", cx, bodyY + 46, 0xFFFFFFFF);
        g.centeredText(this.font, "아래에 원하는 길드 이름을 입력하고 나만의 길드를 창설해보세요!", cx, bodyY + 66, 0xFFCBD5E1);

        if (!pendingGuild.isEmpty()) {
            int iy = bodyY + 108;
            GyulUiKit.fillRoundedR(g, cx - 190, iy, 380, 84, 10, 0xCC1E293B, 0xCC0F172A);
            GyulUiKit.drawRoundedBorderR(g, cx - 190, iy, 380, 84, 10, 0xFFFDE047);
            g.centeredText(this.font, "💌 <" + pendingGuild + "> 길드에서 초대가 도착했습니다!", cx, iy + 14, 0xFFFDE047);
            boolean aH = mouseX >= cx - 110 && mouseX <= cx - 6 && mouseY >= iy + 40 && mouseY <= iy + 70;
            boolean dH = mouseX >= cx + 6 && mouseX <= cx + 110 && mouseY >= iy + 40 && mouseY <= iy + 70;
            GyulUiKit.drawPillButton(g, this.font, cx - 110, iy + 40, 104, 30, "✔ 가입 수락",
                    0xFF059669, 0xFF047857, 0xFF34D399, aH, true);
            GyulUiKit.drawPillButton(g, this.font, cx + 6, iy + 40, 104, 30, "✕ 거절",
                    0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, dH, true);
            hits.add(new GyulUiKit.HitRect(cx - 110, iy + 40, 104, 30, () -> GyulbitGachaMod.sendServerCommand("gyul_guild_action accept")));
            hits.add(new GyulUiKit.HitRect(cx + 6, iy + 40, 104, 30, () -> GyulbitGachaMod.sendServerCommand("gyul_guild_action decline")));
        }

        // 하단 창설 버튼
        int btnX = px + 294;
        int btnY = bodyY + bodyH - 42;
        boolean cHov = mouseX >= btnX && mouseX <= btnX + 124 && mouseY >= btnY && mouseY <= btnY + 22;
        GyulUiKit.drawPillButton(g, this.font, btnX, btnY, 124, 22, "✨ 길드 창설하기",
                0xFFD97706, 0xFFB45309, 0xFFFDE047, cHov, true);
        hits.add(new GyulUiKit.HitRect(btnX, btnY, 124, 22, () -> {
            if (textBox != null) {
                String nm = textBox.getValue().trim();
                if (nm.isEmpty()) showToast("길드 이름을 입력해주세요!", true);
                else {
                    GyulbitGachaMod.sendServerCommand("gyul_guild_action create " + nm);
                    textBox.setValue("");
                }
            }
        }));
    }

    private void drawInfoTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD20F172A, 0xD2090E1A, 0x88FBBF24, 0xFFFBBF24);

        // 상단 3개 상태 카드 (레벨 / 금고 / 버프)
        int cw = (panelW - 44) / 3;
        int cy = bodyY + 14;
        GyulUiKit.fillRoundedR(g, px + 14, cy, cw, 74, 9, 0xCC1E293B, 0xCC0F172A);
        GyulUiKit.drawRoundedBorderR(g, px + 14, cy, cw, 74, 9, 0x88FBBF24);
        g.text(this.font, "⭐ 길드 등급", px + 24, cy + 10, 0xFFFDE68A, true);
        g.text(this.font, "Lv." + guildLevel + "  (최대 " + maxMembers + "명)", px + 24, cy + 30, 0xFFFFFFFF, true);
        g.text(this.font, nextLvCost > 0 ? ("다음 승급: " + GyulUiKit.fmtCardWon(nextLvCost)) : "최고 레벨 달성!", px + 24, cy + 50, 0xFF94A3B8, false);

        int c2x = px + 22 + cw;
        GyulUiKit.fillRoundedR(g, c2x, cy, cw, 74, 9, 0xCC1E293B, 0xCC0F172A);
        GyulUiKit.drawRoundedBorderR(g, c2x, cy, cw, 74, 9, 0x884ADE80);
        g.text(this.font, "💰 길드 공동 금고", c2x + 10, cy + 10, 0xFF86EFAC, true);
        g.text(this.font, GyulUiKit.fmtWon(guildBank), c2x + 10, cy + 30, 0xFFFFFFFF, true);
        g.text(this.font, "길드원 기부금으로 성장!", c2x + 10, cy + 50, 0xFF94A3B8, false);

        int c3x = px + 30 + cw * 2;
        GyulUiKit.fillRoundedR(g, c3x, cy, cw, 74, 9, 0xCC1E293B, 0xCC0F172A);
        GyulUiKit.drawRoundedBorderR(g, c3x, cy, cw, 74, 9, 0x8838BDF8);
        g.text(this.font, "⚡ 길드 전용 버프", c3x + 10, cy + 10, 0xFF67E8F9, true);
        g.text(this.font, GyulUiKit.trimFit(this.font, buffDesc.isEmpty() ? "Lv.1 기본 버프" : buffDesc, cw - 20), c3x + 10, cy + 32, 0xFFFFFFFF, false);

        // 액션 버튼 줄: 버프 받기 / 1만원 기부 / 5만원 기부 / 10만원 기부 / 길드 레벨업
        int ay = cy + 92;
        g.text(this.font, "⚡ 길드 원클릭 활동", px + 16, ay, 0xFFFDE68A, true);
        String[][] acts = {
                {"buff", "✨ 길드 버프 받기", "0xFF0284C7"},
                {"donate 10000", "💵 1만원 기부", "0xFF059669"},
                {"donate 50000", "💵 5만원 기부", "0xFF059669"},
                {"donate 100000", "💰 10만원 기부", "0xFF047857"},
                {"levelup", "⬆ 길드 레벨업", "0xFFD97706"}
        };
        int bw = (panelW - 52) / 5;
        for (int i = 0; i < acts.length; i++) {
            int bx = px + 14 + i * (bw + 6);
            boolean hov = mouseX >= bx && mouseX <= bx + bw && mouseY >= ay + 18 && mouseY <= ay + 52;
            int col = i == 0 ? 0xFF0284C7 : (i == 4 ? 0xFFD97706 : 0xFF059669);
            GyulUiKit.drawPillButton(g, this.font, bx, ay + 18, bw, 34, acts[i][1],
                    col, GyulUiKit.darken(col, 0.72f), 0xFFF8FAFC, hov, true);
            final String cmd = acts[i][0];
            hits.add(new GyulUiKit.HitRect(bx, ay + 18, bw, 34, () -> GyulbitGachaMod.sendServerCommand("gyul_guild_action " + cmd)));
        }

        // 하단 길드 채팅 전송
        int sendX = px + 294;
        int sendY = bodyY + bodyH - 42;
        boolean sHov = mouseX >= sendX && mouseX <= sendX + 92 && mouseY >= sendY && mouseY <= sendY + 22;
        GyulUiKit.drawPillButton(g, this.font, sendX, sendY, 92, 22, "💬 길챗 전송",
                0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, sHov, true);
        hits.add(new GyulUiKit.HitRect(sendX, sendY, 92, 22, () -> {
            if (textBox != null) {
                String txt = textBox.getValue().trim();
                if (!txt.isEmpty()) {
                    GyulbitGachaMod.sendServerCommand("길챗 " + txt);
                    textBox.setValue("");
                    showToast("길드 채팅을 보냈습니다!", false);
                }
            }
        }));
    }

    private void drawMembersTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD20F172A, 0xD2090E1A, 0x8838BDF8, 0xFF38BDF8);
        int colW = (panelW - 42) / 2;
        int rowH = 44;
        for (int i = 0; i < Math.min(12, members.size()); i++) {
            GuildMember m = members.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = px + 14 + col * (colW + 14);
            int cy = bodyY + 14 + row * rowH;

            GyulUiKit.fillRoundedR(g, cx, cy, colW, rowH - 6, 8, 0xBB162036, 0xBB0C1322);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, colW, rowH - 6, 8, m.online() ? 0x8834D399 : 0x44475569);
            drawHead(g, m.name(), cx + 8, cy + 7, 24, m.online() ? 0xFF34D399 : 0xFF64748B);
            g.text(this.font, m.name(), cx + 40, cy + 6, 0xFFF8FAFC, true);
            g.text(this.font, m.role() + " · " + (m.online() ? "접속 중" : "오프라인"), cx + 40, cy + 20, m.online() ? 0xFF86EFAC : 0xFF94A3B8, false);
        }
    }

    private void drawInviteTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD20F172A, 0xD2090E1A, 0x8838BDF8, 0xFF38BDF8);
        Minecraft mc = Minecraft.getInstance();
        String selfName = (mc != null && mc.player != null) ? mc.player.getName().getString() : "";
        List<PlayerInfo> online = new ArrayList<>();
        if (mc != null && mc.getConnection() != null) {
            for (PlayerInfo pi : mc.getConnection().getOnlinePlayers()) {
                if (pi.getProfile() == null) continue;
                String nm = pi.getProfile().name();
                if (nm == null || nm.isEmpty() || nm.equalsIgnoreCase(selfName) || isAlreadyMember(nm)) continue;
                online.add(pi);
            }
        }
        if (online.isEmpty()) {
            g.centeredText(this.font, "초대할 수 있는 접속 중인 유저가 없습니다.", px + panelW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
            return;
        }
        int colW = (panelW - 42) / 2;
        for (int i = 0; i < Math.min(10, online.size()); i++) {
            PlayerInfo pi = online.get(i);
            String nm = pi.getProfile().name();
            int col = i % 2;
            int row = i / 2;
            int cx = px + 14 + col * (colW + 14);
            int cy = bodyY + 14 + row * 48;
            GyulUiKit.fillRoundedR(g, cx, cy, colW, 42, 8, 0xBB162036, 0xBB0C1322);
            PlayerFaceExtractor.extractRenderState(g, pi.getSkin(), cx + 8, cy + 9, 24);
            g.text(this.font, nm, cx + 40, cy + 16, 0xFFF8FAFC, true);

            int ix = cx + colW - 64;
            boolean iHov = mouseX >= ix && mouseX <= ix + 56 && mouseY >= cy + 10 && mouseY <= cy + 32;
            GyulUiKit.drawPillButton(g, this.font, ix, cy + 10, 56, 22, "초대",
                    isOfficer ? 0xFF0284C7 : 0xFF334155, isOfficer ? 0xFF0369A1 : 0xFF1E293B,
                    isOfficer ? 0xFF38BDF8 : 0xFF64748B, iHov && isOfficer, isOfficer);
            if (isOfficer) {
                hits.add(new GyulUiKit.HitRect(ix, cy + 10, 56, 22, () -> GyulbitGachaMod.sendServerCommand("gyul_guild_action invite " + nm)));
            }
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
        if (GyulbitGachaMod.activeGuildScreen == this) {
            GyulbitGachaMod.activeGuildScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
