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
 * 귤빛마을 파티 관리 60fps UI (파티.sk 100% 연동 · 실제 유저 머리 + 원클릭 초대/추방/위임/파티채팅)
 */
public class PartyScreen extends Screen {
    public record PartyMember(String name, boolean isLeader, boolean online, String worldName, int hp) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_party.png");

    private final List<PartyMember> members = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private boolean inParty = false;
    private boolean amLeader = false;
    private int maxMembers = 6;
    private String pendingInviter = "";
    private int onlinePage = 0;

    private EditBox chatBox;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public PartyScreen(boolean inParty, boolean amLeader, int maxMembers, String pendingInviter, List<PartyMember> list) {
        super(Component.literal("귤빛 파티"));
        syncState(inParty, amLeader, maxMembers, pendingInviter, list, "", false, false);
    }

    public void syncState(boolean inParty, boolean amLeader, int maxMembers, String pendingInviter,
                          List<PartyMember> list, String toast, boolean isErr, boolean celeb) {
        this.inParty = inParty;
        this.amLeader = amLeader;
        this.maxMembers = Math.max(2, maxMembers);
        this.pendingInviter = (pendingInviter != null) ? pendingInviter : "";
        if (list != null) {
            this.members.clear();
            this.members.addAll(list);
        }
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celeb) {
            int[] pal = {0x34D399, 0xFDE047, 0x38BDF8};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 32, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.3f);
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
        int leftW = (int) (panelW * 0.54f);

        this.chatBox = new EditBox(this.font, px + 16, py + panelH - 36, leftW - 92, 22, Component.literal("파티 채팅"));
        this.chatBox.setMaxLength(80);
        this.chatBox.setHint(Component.literal("파티 채팅 메시지 입력..."));
        this.addRenderableWidget(this.chatBox);
        updateWidgetVis();
    }

    private void updateWidgetVis() {
        if (chatBox != null) {
            chatBox.visible = inParty;
            chatBox.active = inParty;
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
        for (PartyMember m : members) {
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
        g.fill(0, 0, this.width, this.height, 0x8E080B14);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, elapsed, 18, 0xFF34D399, 0xFFFBBF24);

        int panelW = Math.min(720, this.width - 28);
        int panelH = Math.min(400, this.height - 40);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 헤더
        GyulUiKit.drawGlassPanel(g, px, py, panelW, 44, 0xDD131D1A, 0xDD0B110F, 0xAA34D399, 0xFF34D399);
        g.text(this.font, "🛡 귤빛마을 모험가 파티", px + 16, py + 10, 0xFF6EE7B7, true);
        String sub = inParty
                ? ("현재 파티원 " + members.size() + " / " + maxMembers + "명  ·  함께 사냥하고 나침반으로 위치 공유!")
                : "파티를 만들거나 초대를 수락해 함께 모험하세요!";
        g.text(this.font, sub, px + 16, py + 25, 0xFFCBD5E1, false);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py + 10 && mouseY <= py + 34;
        GyulUiKit.drawPillButton(g, this.font, closeX, py + 10, 24, 24, "✕",
                0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py + 10, 24, 24, this::onClose));

        int bodyY = py + 52;
        int bodyH = panelH - 52;
        int leftW = (int) (panelW * 0.54f);
        int rightW = panelW - leftW - 10;
        int rx = px + leftW + 10;

        // ================= 왼쪽: 내 파티 상태 / 파티원 목록 =================
        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xD20F171A, 0xD2090E11, 0x8834D399, 0xFF34D399);

        if (!inParty) {
            // 미가입 상태
            int cx = px + leftW / 2;
            g.centeredText(this.font, "아직 소속된 파티가 없습니다", cx, bodyY + 56, 0xFFF8FAFC);
            g.centeredText(this.font, "새 파티를 생성하거나 받은 초대를 수락해보세요!", cx, bodyY + 74, 0xFF94A3B8);

            int btnW = 190;
            boolean createHov = mouseX >= cx - btnW / 2 && mouseX <= cx + btnW / 2 && mouseY >= bodyY + 108 && mouseY <= bodyY + 144;
            GyulUiKit.drawPillButton(g, this.font, cx - btnW / 2, bodyY + 108, btnW, 36, "✨ 새 파티 생성하기",
                    0xFF059669, 0xFF047857, 0xFF34D399, createHov, true);
            hits.add(new GyulUiKit.HitRect(cx - btnW / 2, bodyY + 108, btnW, 36, () -> {
                GyulbitGachaMod.sendServerCommand("gyul_party_action create");
            }));

            if (!pendingInviter.isEmpty()) {
                int invY = bodyY + 174;
                GyulUiKit.fillRoundedR(g, px + 22, invY, leftW - 44, 88, 10, 0xCC1E293B, 0xCC0F172A);
                GyulUiKit.drawRoundedBorderR(g, px + 22, invY, leftW - 44, 88, 10, 0xFFFDE047);
                g.centeredText(this.font, "💌 " + pendingInviter + " 님의 파티 초대가 도착했습니다!", cx, invY + 16, 0xFFFDE047);
                boolean accHov = mouseX >= cx - 108 && mouseX <= cx - 6 && mouseY >= invY + 42 && mouseY <= invY + 72;
                boolean decHov = mouseX >= cx + 6 && mouseX <= cx + 108 && mouseY >= invY + 42 && mouseY <= invY + 72;
                GyulUiKit.drawPillButton(g, this.font, cx - 108, invY + 42, 102, 30, "✔ 수락",
                        0xFF059669, 0xFF047857, 0xFF34D399, accHov, true);
                GyulUiKit.drawPillButton(g, this.font, cx + 6, invY + 42, 102, 30, "✕ 거절",
                        0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, decHov, true);
                hits.add(new GyulUiKit.HitRect(cx - 108, invY + 42, 102, 30, () -> GyulbitGachaMod.sendServerCommand("gyul_party_action accept")));
                hits.add(new GyulUiKit.HitRect(cx + 6, invY + 42, 102, 30, () -> GyulbitGachaMod.sendServerCommand("gyul_party_action decline")));
            }
        } else {
            // 파티원 카드 목록
            g.text(this.font, "👥 파티원 목록 (" + members.size() + "/" + maxMembers + ")", px + 14, bodyY + 12, 0xFFFDE68A, true);

            // 상단 우측: 파티 탈퇴 / 해산 버튼
            int lvBtnX = px + leftW - 96;
            boolean lvHov = mouseX >= lvBtnX && mouseX <= lvBtnX + 84 && mouseY >= bodyY + 8 && mouseY <= bodyY + 28;
            GyulUiKit.drawPillButton(g, this.font, lvBtnX, bodyY + 8, 84, 20, amLeader ? "파티 해산" : "파티 탈퇴",
                    0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, lvHov, true);
            hits.add(new GyulUiKit.HitRect(lvBtnX, bodyY + 8, 84, 20, () -> {
                GyulbitGachaMod.sendServerCommand(amLeader ? "gyul_party_action disband" : "gyul_party_action leave");
            }));

            Minecraft mc = Minecraft.getInstance();
            String selfName = (mc != null && mc.player != null) ? mc.player.getName().getString() : "";

            int my = bodyY + 34;
            int rowH = 42;
            for (int i = 0; i < Math.min(6, members.size()); i++) {
                PartyMember m = members.get(i);
                GyulUiKit.fillRoundedR(g, px + 12, my, leftW - 24, rowH - 4, 8,
                        m.isLeader() ? 0xCC2A1E0A : 0xBB111827, m.isLeader() ? 0xCC161005 : 0xBB0A0F1A);
                GyulUiKit.drawRoundedBorderR(g, px + 12, my, leftW - 24, rowH - 4, 8,
                        m.isLeader() ? 0xFFFDE047 : (m.online() ? 0x7734D399 : 0x44475569));

                drawHead(g, m.name(), px + 20, my + 7, 24, m.isLeader() ? 0xFFFDE047 : 0xFF34D399);
                String tag = m.isLeader() ? "👑 " : "";
                g.text(this.font, tag + m.name(), px + 52, my + 7, 0xFFF8FAFC, true);
                String info = m.online() ? ("♥ " + m.hp() + "  ·  " + m.worldName()) : "오프라인";
                g.text(this.font, info, px + 52, my + 21, m.online() ? 0xFF86EFAC : 0xFF64748B, false);

                if (amLeader && !m.name().equalsIgnoreCase(selfName)) {
                    int kickX = px + leftW - 60;
                    int leadX = kickX - 52;
                    boolean lHov = mouseX >= leadX && mouseX <= leadX + 48 && mouseY >= my + 8 && mouseY <= my + 28;
                    boolean kHov = mouseX >= kickX && mouseX <= kickX + 44 && mouseY >= my + 8 && mouseY <= my + 28;
                    GyulUiKit.drawPillButton(g, this.font, leadX, my + 8, 48, 20, "위임",
                            0xFFD97706, 0xFFB45309, 0xFFFDE047, lHov, true);
                    GyulUiKit.drawPillButton(g, this.font, kickX, my + 8, 44, 20, "추방",
                            0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, kHov, true);
                    final String target = m.name();
                    hits.add(new GyulUiKit.HitRect(leadX, my + 8, 48, 20, () -> GyulbitGachaMod.sendServerCommand("gyul_party_action transfer " + target)));
                    hits.add(new GyulUiKit.HitRect(kickX, my + 8, 44, 20, () -> GyulbitGachaMod.sendServerCommand("gyul_party_action kick " + target)));
                }
                my += rowH;
            }

            // 하단 파티 채팅 전송 버튼
            int sendX = px + leftW - 70;
            int sendY = py + panelH - 36;
            boolean sHov = mouseX >= sendX && mouseX <= sendX + 56 && mouseY >= sendY && mouseY <= sendY + 22;
            GyulUiKit.drawPillButton(g, this.font, sendX, sendY, 56, 22, "전송",
                    0xFF059669, 0xFF047857, 0xFF34D399, sHov, true);
            hits.add(new GyulUiKit.HitRect(sendX, sendY, 56, 22, () -> {
                if (chatBox != null) {
                    String txt = chatBox.getValue().trim();
                    if (!txt.isEmpty()) {
                        GyulbitGachaMod.sendServerCommand("파티 채팅 " + txt);
                        chatBox.setValue("");
                        showToast("파티 채팅을 보냈습니다!", false);
                    }
                }
            }));
        }

        // ================= 오른쪽: 온라인 유저 원클릭 파티 초대 =================
        GyulUiKit.drawGlassPanel(g, rx, bodyY, rightW, bodyH, 0xD20F172A, 0xD2090E1A, 0x8838BDF8, 0xFF38BDF8);
        g.text(this.font, "🌐 접속 중인 유저 초대", rx + 14, bodyY + 12, 0xFF67E8F9, true);

        Minecraft mc = Minecraft.getInstance();
        String selfName = (mc != null && mc.player != null) ? mc.player.getName().getString() : "";
        List<PlayerInfo> online = new ArrayList<>();
        if (mc != null && mc.getConnection() != null) {
            for (PlayerInfo pi : mc.getConnection().getOnlinePlayers()) {
                if (pi.getProfile() == null) continue;
                String nm = pi.getProfile().name();
                if (nm == null || nm.isEmpty() || nm.equalsIgnoreCase(selfName)) continue;
                if (isAlreadyMember(nm)) continue;
                online.add(pi);
            }
        }

        if (online.isEmpty()) {
            g.centeredText(this.font, "초대할 수 있는 다른 유저가 없습니다.", rx + rightW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
        } else {
            int perPage = 6;
            int maxPage = Math.max(0, (online.size() - 1) / perPage);
            if (onlinePage > maxPage) onlinePage = maxPage;
            int start = onlinePage * perPage;
            int end = Math.min(online.size(), start + perPage);
            int oy = bodyY + 34;
            for (int i = start; i < end; i++) {
                PlayerInfo pi = online.get(i);
                String nm = pi.getProfile().name();
                GyulUiKit.fillRoundedR(g, rx + 12, oy, rightW - 24, 38, 7, 0xBB162036, 0xBB0C1322);
                PlayerFaceExtractor.extractRenderState(g, pi.getSkin(), rx + 20, oy + 7, 24);
                g.text(this.font, GyulUiKit.trimFit(this.font, nm, rightW - 120), rx + 52, oy + 14, 0xFFF8FAFC, true);

                int invX = rx + rightW - 70;
                boolean iHov = mouseX >= invX && mouseX <= invX + 52 && mouseY >= oy + 8 && mouseY <= oy + 30;
                boolean canInv = (!inParty || amLeader);
                GyulUiKit.drawPillButton(g, this.font, invX, oy + 8, 52, 22, "초대",
                        canInv ? 0xFF0284C7 : 0xFF334155, canInv ? 0xFF0369A1 : 0xFF1E293B,
                        canInv ? 0xFF38BDF8 : 0xFF64748B, iHov && canInv, canInv);
                if (canInv) {
                    hits.add(new GyulUiKit.HitRect(invX, oy + 8, 52, 22, () -> {
                        GyulbitGachaMod.sendServerCommand("gyul_party_action invite " + nm);
                    }));
                }
                oy += 44;
            }
        }

        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        if (now < toastUntilMs && !toastMsg.isEmpty()) {
            GyulUiKit.drawToast(g, this.font, this.width / 2, py + panelH - 18, toastMsg, toastErr);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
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
        if (GyulbitGachaMod.activePartyScreen == this) {
            GyulbitGachaMod.activePartyScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
