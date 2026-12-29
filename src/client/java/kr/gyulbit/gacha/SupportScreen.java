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
 * 귤빛마을 1:1 문의 접수 & 관리자 답변 센터 60fps UI (문의.sk 100% 연동)
 */
public class SupportScreen extends Screen {
    public record TicketEntry(
            String id,
            String author,
            String timeStr,
            String message
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_support.png");

    private final List<TicketEntry> tickets = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private boolean isAdmin = false;
    private String activeTab = "write"; // write | admin
    private String selectedId = "";
    private int page = 0;

    private EditBox inputBox;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public SupportScreen(boolean isAdmin, List<TicketEntry> list, String initTab) {
        super(Component.literal("귤빛 고객센터"));
        this.isAdmin = isAdmin;
        if (list != null) this.tickets.addAll(list);
        if (isAdmin && "admin".equals(initTab)) this.activeTab = "admin";
        ensureSelection();
    }

    public void updateTickets(boolean isAdmin, List<TicketEntry> list, String toast, boolean isErr, boolean celebrate) {
        this.isAdmin = isAdmin;
        if (list != null) {
            this.tickets.clear();
            this.tickets.addAll(list);
        }
        ensureSelection();
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celebrate) {
            int[] pal = {0x38BDF8, 0x34D399, 0xFDE047, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 42, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.75f, 1.3f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3600L;
    }

    private void ensureSelection() {
        if (tickets.isEmpty()) { selectedId = ""; page = 0; return; }
        for (TicketEntry t : tickets) if (t.id().equals(selectedId)) return;
        selectedId = tickets.get(0).id();
    }

    private TicketEntry getSelected() {
        for (TicketEntry t : tickets) if (t.id().equals(selectedId)) return t;
        return null;
    }

    @Override
    protected void init() {
        this.inputBox = new EditBox(this.font, 0, 0, 260, 24, Component.literal("내용 입력"));
        this.inputBox.setMaxLength(140);
        this.addRenderableWidget(this.inputBox);
        positionInputBox();
    }

    private void positionInputBox() {
        if (inputBox == null) return;
        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(388, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;
        int bodyY = py + 36;

        if ("write".equals(activeTab)) {
            inputBox.setX(px + 60);
            inputBox.setY(bodyY + 136);
            inputBox.setWidth(panelW - 120);
            inputBox.setHint(Component.literal("버그 제보, 신고, 건의사항을 편하게 적어주세요..."));
            inputBox.visible = true;
            inputBox.active = true;
        } else {
            int leftW = (int) (panelW * 0.50f);
            int rightX = px + leftW + 12;
            int rightW = panelW - leftW - 12;
            boolean hasSel = getSelected() != null;
            inputBox.setX(rightX + 14);
            inputBox.setY(bodyY + 218);
            inputBox.setWidth(rightW - 28);
            inputBox.setHint(Component.literal("유저에게 보낼 답변 입력..."));
            inputBox.visible = hasSel;
            inputBox.active = hasSel;
        }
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
        GyulUiKit.fillRoundedR(g, x - 2, y - 2, sz + 4, sz + 4, 5, 0xFF132636, 0xFF0A141E);
        GyulUiKit.drawRoundedBorderR(g, x - 2, y - 2, sz + 4, sz + 4, 5, 0xFF22D3EE);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, sz);
        } else {
            g.fill(x, y, x + sz, y + sz, 0xFF192B3D);
            String init = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "?";
            g.centeredText(this.font, init, x + sz / 2, y + (sz - 8) / 2, 0xFF67E8F9);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;

        hits.clear();
        positionInputBox();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x820B131E);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x22D3EE, 0xFBBF24, 0xA5F3FC, 20);

        int panelW = Math.min(700, this.width - 32);
        int panelH = Math.min(388, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD111F2D, 0xDD0A131C, 0xFF22D3EE, 0xFFFBBF24);
        g.text(this.font, "💬 귤빛마을 1:1 문의 & 고객센터", px + 14, py - 26, 0xFFFDE68A, true);

        int closeX = px + panelW - 30;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF7F1D1D, 0xFF450A0A, 0xFFEF4444, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        // 탭 바
        int tabY = py + 2;
        int tabH = 26;
        boolean sWr = "write".equals(activeTab);
        boolean hWr = mouseX >= px + 4 && mouseX <= px + 184 && mouseY >= tabY && mouseY <= tabY + tabH;
        GyulUiKit.drawTabPill(g, this.font, px + 4, tabY, 180, tabH, "✉ 새 문의 접수", 0x22D3EE, sWr, hWr);
        hits.add(new GyulUiKit.HitRect(px + 4, tabY, 180, tabH, () -> {
            activeTab = "write";
            if (inputBox != null) inputBox.setValue("");
            positionInputBox();
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
        }));

        if (isAdmin) {
            boolean sAd = "admin".equals(activeTab);
            boolean hAd = mouseX >= px + 192 && mouseX <= px + 412 && mouseY >= tabY && mouseY <= tabY + tabH;
            GyulUiKit.drawTabPill(g, this.font, px + 192, tabY, 220, tabH, "🛡 관리자 문의함 (" + tickets.size() + "건 대기)", 0xFBBF24, sAd, hAd);
            hits.add(new GyulUiKit.HitRect(px + 192, tabY, 220, tabH, () -> {
                activeTab = "admin";
                if (inputBox != null) inputBox.setValue("");
                positionInputBox();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
            }));
        }

        int bodyY = py + 36;
        int bodyH = panelH - 40;

        if ("admin".equals(activeTab) && isAdmin) {
            drawAdminTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else {
            drawWriteTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawWriteTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD4101D2B, 0xD409121C, 0xAA22D3EE, 0xFF22D3EE);
        int cx = px + panelW / 2;

        g.centeredText(this.font, "✦ 관리자에게 1:1 문의·신고·건의사항을 바로 전달합니다 ✦", cx, bodyY + 26, 0xFFFDE68A);
        g.centeredText(this.font, "오프라인 상태여도 관리자가 답변하면 다음 접속 시 자동으로 도착해요!", cx, bodyY + 46, 0xFF94A3B8);

        // 빠른 카테고리 태그 버튼
        String[] tags = {"[버그 제보]", "[유저 신고]", "[결제/보상]", "[건의사항]"};
        int tw = 110, gap = 10;
        int sx = cx - (tw * 4 + gap * 3) / 2;
        int ty = bodyY + 84;
        for (int i = 0; i < tags.length; i++) {
            int bx = sx + i * (tw + gap);
            boolean hov = mouseX >= bx && mouseX <= bx + tw && mouseY >= ty && mouseY <= ty + 24;
            GyulUiKit.drawPillButton(g, this.font, bx, ty, tw, 24, tags[i], 0xFF1E3A5F, 0xFF13253D, 0xFF38BDF8, hov, true);
            final String tg = tags[i];
            hits.add(new GyulUiKit.HitRect(bx, ty, tw, 24, () -> {
                if (inputBox != null) {
                    String cur = inputBox.getValue();
                    if (!cur.startsWith(tg)) inputBox.setValue(tg + " " + cur);
                }
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.3f);
            }));
        }

        g.text(this.font, "문의 내용 (최대 140자)", px + 60, bodyY + 122, 0xFF67E8F9, true);

        int bw = 220;
        int by = bodyY + 188;
        boolean hov = mouseX >= cx - bw / 2 && mouseX <= cx + bw / 2 && mouseY >= by && mouseY <= by + 36;
        GyulUiKit.drawPillButton(g, this.font, cx - bw / 2, by, bw, 36, "📨 관리자에게 문의 접수하기",
                0xFF0284C7, 0xFF0369A1, 0xFF38BDF8, hov, true);
        hits.add(new GyulUiKit.HitRect(cx - bw / 2, by, bw, 36, () -> {
            String msg = (inputBox != null) ? inputBox.getValue().trim() : "";
            if (msg.isEmpty()) {
                showToast("문의할 내용을 먼저 입력해주세요!", true);
                GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                return;
            }
            GyulbitGachaMod.sendServerCommand("gyul_ticket_submit " + msg);
            if (inputBox != null) inputBox.setValue("");
        }));
    }

    private void drawAdminTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        int leftW = (int) (panelW * 0.50f);
        int rightX = px + leftW + 12;
        int rightW = panelW - leftW - 12;

        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xCC101D2B, 0xCC09121C, 0x8822D3EE, 0xFF22D3EE);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xD8142131, 0xD80A121C, 0xAAFBBF24, 0xFFFBBF24);

        if (tickets.isEmpty()) {
            g.centeredText(this.font, "대기 중인 문의가 없습니다! 완벽해요 ✨", px + leftW / 2, bodyY + bodyH / 2, 0xFF6EE7B7);
        } else {
            int perPage = 5;
            int totalPages = Math.max(1, (tickets.size() + perPage - 1) / perPage);
            if (page >= totalPages) page = totalPages - 1;
            if (page < 0) page = 0;
            int start = page * perPage;
            int end = Math.min(tickets.size(), start + perPage);
            int cardH = (bodyH - 52) / perPage;

            for (int i = start; i < end; i++) {
                TicketEntry t = tickets.get(i);
                int idx = i - start;
                int cx = px + 10;
                int cy = bodyY + 10 + idx * (cardH + 5);
                int cw = leftW - 20;
                boolean sel = t.id().equals(selectedId);
                boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + cardH;

                GyulUiKit.fillRoundedR(g, cx, cy, cw, cardH, 9, sel ? 0xDD1A3A52 : (hov ? 0xCC152B3D : 0xAA0E1E2C),
                        sel ? 0xDD102636 : 0xAA09141E);
                GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, cardH, 9, sel ? 0xFFFDE047 : 0x5522D3EE);

                int hsz = Math.min(28, cardH - 12);
                drawPlayerAvatar(g, t.author(), cx + 8, cy + (cardH - hsz) / 2, hsz);

                int tx = cx + hsz + 16;
                g.text(this.font, "#" + t.id() + " " + t.author() + " (" + t.timeStr() + ")", tx, cy + 8, 0xFFFDE68A, true);
                g.text(this.font, GyulUiKit.trimFit(this.font, t.message(), cw - hsz - 24), tx, cy + cardH - 16, 0xFFE2E8F0, false);

                final String tid = t.id();
                hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> {
                    selectedId = tid;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 1.3f);
                }));
            }
        }

        TicketEntry sel = getSelected();
        if (sel != null) {
            int cx = rightX + rightW / 2;
            drawPlayerAvatar(g, sel.author(), cx - 22, bodyY + 18, 44);
            g.centeredText(this.font, "문의 #" + sel.id() + " — " + sel.author(), cx, bodyY + 72, 0xFFFDE68A);
            g.centeredText(this.font, "접수 시각: " + sel.timeStr(), cx, bodyY + 86, 0xFF94A3B8);

            // 문의 본문 박스 (자동 3줄 줄바꿈)
            int msgY = bodyY + 104;
            GyulUiKit.fillRoundedR(g, rightX + 14, msgY, rightW - 28, 86, 9, 0xAA0B1622, 0xAA070E16);
            GyulUiKit.drawRoundedBorderR(g, rightX + 14, msgY, rightW - 28, 86, 9, 0x6622D3EE);
            List<String> wrapped = wrapText(sel.message(), rightW - 44);
            for (int i = 0; i < Math.min(5, wrapped.size()); i++) {
                g.text(this.font, wrapped.get(i), rightX + 22, msgY + 10 + i * 14, 0xFFF8FAFC, false);
            }

            g.text(this.font, "답변 내용 입력", rightX + 16, bodyY + 204, 0xFF6EE7B7, true);

            int by = bodyY + 256;
            int bw = rightW - 28;
            int halfW = (bw - 8) / 2;
            boolean hRep = mouseX >= rightX + 14 && mouseX <= rightX + 14 + halfW && mouseY >= by && mouseY <= by + 32;
            boolean hDel = mouseX >= rightX + 22 + halfW && mouseX <= rightX + 22 + halfW * 2 && mouseY >= by && mouseY <= by + 32;
            GyulUiKit.drawPillButton(g, this.font, rightX + 14, by, halfW, 32, "✔ 답변 전송", 0xFF059669, 0xFF047857, 0xFF34D399, hRep, true);
            GyulUiKit.drawPillButton(g, this.font, rightX + 22 + halfW, by, halfW, 32, "🗑 완료 삭제", 0xFFB91C1C, 0xFF991B1B, 0xFFEF4444, hDel, true);

            final String tid = sel.id();
            hits.add(new GyulUiKit.HitRect(rightX + 14, by, halfW, 32, () -> {
                String ans = (inputBox != null) ? inputBox.getValue().trim() : "";
                if (ans.isEmpty()) { showToast("답변 내용을 입력해주세요!", true); return; }
                GyulbitGachaMod.sendServerCommand("gyul_ticket_reply " + tid + " " + ans);
                if (inputBox != null) inputBox.setValue("");
            }));
            hits.add(new GyulUiKit.HitRect(rightX + 22 + halfW, by, halfW, 32, () -> {
                GyulbitGachaMod.sendServerCommand("gyul_ticket_close " + tid);
            }));
        } else {
            g.centeredText(this.font, "좌측에서 확인할 문의를 선택하세요", rightX + rightW / 2, bodyY + bodyH / 2, 0xFF94A3B8);
        }
    }

    private List<String> wrapText(String s, int maxW) {
        List<String> lines = new ArrayList<>();
        if (s == null || s.isEmpty()) return lines;
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            cur.append(c);
            if (this.font.width(cur.toString()) >= maxW) {
                lines.add(cur.toString());
                cur.setLength(0);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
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
        if (GyulbitGachaMod.activeSupportScreen == this) {
            GyulbitGachaMod.activeSupportScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
