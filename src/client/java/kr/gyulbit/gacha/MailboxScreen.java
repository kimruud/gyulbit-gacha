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
 * 귤빛마을 우편함 60fps UI (받은 우편 + 발신자 실제 머리 + 모두 수령 + 새 우편 발송)
 */
public class MailboxScreen extends Screen {
    public record MailEntry(
            String id,
            String sender,
            String itemName,
            int itemAmt,
            long money,
            String timeStr
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_mailbox.png");

    private final List<MailEntry> mails = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "inbox"; // inbox | send
    private int page = 0;

    private EditBox toBox;
    private EditBox moneyBox;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public MailboxScreen(List<MailEntry> list, String initTab) {
        super(Component.literal("귤빛 우편함"));
        if (list != null) this.mails.addAll(list);
        if ("send".equals(initTab)) this.activeTab = "send";
    }

    public void updateMails(List<MailEntry> list, String toast, boolean isErr, boolean celebrate) {
        if (list != null) {
            this.mails.clear();
            this.mails.addAll(list);
        }
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celebrate) {
            int[] pal = {0x38BDF8, 0xFBBF24, 0xA7F3D0, 0xFEF08A, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 44, pal);
            GyulbitGachaMod.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.85f, 1.3f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3500L;
    }

    @Override
    protected void init() {
        int panelW = Math.min(680, this.width - 32);
        int panelH = Math.min(384, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;
        int cx = px + panelW / 2;

        this.toBox = new EditBox(this.font, cx - 120, py + 190, 240, 22, Component.literal("받는 사람 닉네임"));
        this.toBox.setMaxLength(24);
        this.toBox.setHint(Component.literal("받는 사람 닉네임 (오프라인 가능)"));
        this.addRenderableWidget(this.toBox);

        this.moneyBox = new EditBox(this.font, cx - 120, py + 234, 240, 22, Component.literal("동봉 금액(선택)"));
        this.moneyBox.setMaxLength(12);
        this.moneyBox.setHint(Component.literal("동봉할 금액 (비우면 0원)"));
        this.addRenderableWidget(this.moneyBox);

        updateWidgetVis();
    }

    private void updateWidgetVis() {
        boolean show = "send".equals(activeTab);
        if (toBox != null) { toBox.visible = show; toBox.active = show; }
        if (moneyBox != null) { moneyBox.visible = show; moneyBox.active = show; }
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
        GyulUiKit.fillRoundedR(g, x - 2, y - 2, sz + 4, sz + 4, 5, 0xFF152538, 0xFF0B1420);
        GyulUiKit.drawRoundedBorderR(g, x - 2, y - 2, sz + 4, sz + 4, 5, 0xFF38BDF8);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, sz);
        } else {
            g.fill(x, y, x + sz, y + sz, 0xFF1B2B40);
            String init = (name != null && !name.isEmpty()) ? name.substring(0, 1).toUpperCase() : "?";
            g.centeredText(this.font, init, x + sz / 2, y + (sz - 8) / 2, 0xFF7DD3FC);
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
        g.fill(0, 0, this.width, this.height, 0x84080E18);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x38BDF8, 0xFBBF24, 0xBAE6FD, 22);

        int panelW = Math.min(680, this.width - 32);
        int panelH = Math.min(384, this.height - 54);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 상단 헤더
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD101C2C, 0xDD0A121E, 0xFF38BDF8, 0xFFFBBF24);
        g.text(this.font, "📬 귤빛마을 마법 우편함", px + 14, py - 26, 0xFFFDE68A, true);
        String moneyStr = "보유 소지금: " + GyulUiKit.fmtWon(Math.round(displayedMoney));
        g.text(this.font, moneyStr, px + panelW - this.font.width(moneyStr) - 44, py - 26, 0xFF6EE7B7, true);

        int closeX = px + panelW - 30;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF7F1D1D, 0xFF450A0A, 0xFFEF4444, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        // 탭 바
        int tabY = py + 2;
        int tabH = 26;
        boolean sIn = "inbox".equals(activeTab);
        boolean sSe = "send".equals(activeTab);
        boolean hIn = mouseX >= px + 4 && mouseX <= px + 184 && mouseY >= tabY && mouseY <= tabY + tabH;
        boolean hSe = mouseX >= px + 192 && mouseX <= px + 362 && mouseY >= tabY && mouseY <= tabY + tabH;
        GyulUiKit.drawTabPill(g, this.font, px + 4, tabY, 180, tabH, "📥 받은 우편함 (" + mails.size() + "건)", 0x38BDF8, sIn, hIn);
        GyulUiKit.drawTabPill(g, this.font, px + 192, tabY, 170, tabH, "✉ 새 우편 보내기", 0xFBBF24, sSe, hSe);
        hits.add(new GyulUiKit.HitRect(px + 4, tabY, 180, tabH, () -> {
            activeTab = "inbox";
            updateWidgetVis();
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
        }));
        hits.add(new GyulUiKit.HitRect(px + 192, tabY, 170, tabH, () -> {
            activeTab = "send";
            updateWidgetVis();
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
        }));

        if (sIn && !mails.isEmpty()) {
            int allX = px + panelW - 142;
            boolean hAll = mouseX >= allX && mouseX <= allX + 138 && mouseY >= tabY && mouseY <= tabY + tabH;
            GyulUiKit.drawPillButton(g, this.font, allX, tabY, 138, tabH, "✨ 모두 한 번에 수령", 0xFF059669, 0xFF047857, 0xFF34D399, hAll, true);
            hits.add(new GyulUiKit.HitRect(allX, tabY, 138, tabH, () -> {
                GyulbitGachaMod.sendServerCommand("gyul_mail_claim all");
            }));
        }

        int bodyY = py + 36;
        int bodyH = panelH - 40;

        if (sSe) {
            drawSendTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        } else {
            drawInboxTab(g, px, bodyY, panelW, bodyH, mouseX, mouseY);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawInboxTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD20F1B2B, 0xD209111C, 0xAA38BDF8, 0xFF38BDF8);

        if (mails.isEmpty()) {
            g.centeredText(this.font, "도착한 우편이 없습니다.", px + panelW / 2, bodyY + bodyH / 2 - 8, 0xFF94A3B8);
            g.centeredText(this.font, "친구에게 아이템이나 돈을 보내고 싶다면 [새 우편 보내기] 탭을 눌러보세요!", px + panelW / 2, bodyY + bodyH / 2 + 8, 0xFF7DD3FC);
            return;
        }

        int perPage = 5;
        int totalPages = Math.max(1, (mails.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        int start = page * perPage;
        int end = Math.min(mails.size(), start + perPage);
        int cardH = (bodyH - 54) / perPage;

        for (int i = start; i < end; i++) {
            MailEntry m = mails.get(i);
            int idx = i - start;
            int cx = px + 14;
            int cy = bodyY + 12 + idx * (cardH + 5);
            int cw = panelW - 28;

            GyulUiKit.fillRoundedR(g, cx, cy, cw, cardH, 10, 0xCC16263A, 0xCC0D1826);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, cardH, 10, 0x6638BDF8);

            int hsz = Math.min(32, cardH - 12);
            drawPlayerAvatar(g, m.sender(), cx + 10, cy + (cardH - hsz) / 2, hsz);

            int tx = cx + hsz + 22;
            String head = "보낸 사람: " + m.sender() + "  (" + m.timeStr() + ")";
            g.text(this.font, head, tx, cy + 9, 0xFF7DD3FC, true);

            StringBuilder content = new StringBuilder();
            if (!m.itemName().isEmpty()) {
                content.append("🎁 ").append(koItemName(m.itemName()));
                if (m.itemAmt() > 1) content.append(" x").append(m.itemAmt());
            }
            if (m.money() > 0) {
                if (content.length() > 0) content.append("  +  ");
                content.append("💰 ").append(GyulUiKit.fmtWon(m.money()));
            }
            g.text(this.font, GyulUiKit.trimFit(this.font, content.toString(), cw - hsz - 140), tx, cy + cardH - 18, 0xFFFDE68A, false);

            int btnW = 84;
            int btnX = cx + cw - btnW - 10;
            int btnY = cy + (cardH - 24) / 2;
            boolean hov = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + 24;
            GyulUiKit.drawPillButton(g, this.font, btnX, btnY, btnW, 24, "✔ 수령하기", 0xFF059669, 0xFF047857, 0xFF34D399, hov, true);
            final String mid = m.id();
            hits.add(new GyulUiKit.HitRect(btnX, btnY, btnW, 24, () -> {
                GyulbitGachaMod.sendServerCommand("gyul_mail_claim " + mid);
            }));
        }

        int navY = bodyY + bodyH - 30;
        boolean ph = mouseX >= px + 14 && mouseX <= px + 74 && mouseY >= navY && mouseY <= navY + 22;
        boolean nh = mouseX >= px + panelW - 74 && mouseX <= px + panelW - 14 && mouseY >= navY && mouseY <= navY + 22;
        GyulUiKit.drawPillButton(g, this.font, px + 14, navY, 60, 22, "◀ 이전", 0xFF1F2937, 0xFF111827, 0xFF475569, ph, page > 0);
        GyulUiKit.drawPillButton(g, this.font, px + panelW - 74, navY, 60, 22, "다음 ▶", 0xFF1F2937, 0xFF111827, 0xFF475569, nh, page < totalPages - 1);
        if (page > 0) hits.add(new GyulUiKit.HitRect(px + 14, navY, 60, 22, () -> page--));
        if (page < totalPages - 1) hits.add(new GyulUiKit.HitRect(px + panelW - 74, navY, 60, 22, () -> page++));
        g.centeredText(this.font, (page + 1) + " / " + totalPages, px + panelW / 2, navY + 7, 0xFFE2E8F0);
    }

    private void drawSendTab(GuiGraphicsExtractor g, int px, int bodyY, int panelW, int bodyH, int mouseX, int mouseY) {
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD8121E2E, 0xD80A121C, 0xAAFBBF24, 0xFFFBBF24);
        int cx = px + panelW / 2;

        g.centeredText(this.font, "✦ 오프라인 유저에게도 아이템과 돈을 안전하게 보낼 수 있어요 ✦", cx, bodyY + 14, 0xFFFDE68A);

        Minecraft mc = Minecraft.getInstance();
        ItemStack hand = (mc != null && mc.player != null) ? mc.player.getMainHandItem() : ItemStack.EMPTY;
        boolean hasItem = hand != null && !hand.isEmpty();

        int pedCy = bodyY + 74;
        GyulUiKit.fillRoundedR(g, cx - 30, pedCy - 30, 60, 60, 12, 0xCC1B2B42, 0xCC0F1A2A);
        GyulUiKit.drawRoundedBorderR(g, cx - 30, pedCy - 30, 60, 60, 12, hasItem ? 0xFFFBBF24 : 0x5564748B);
        if (hasItem) {
            g.pose().pushMatrix();
            g.pose().translate(cx, pedCy);
            g.pose().scale(2.6f, 2.6f);
            g.item(hand, -8, -8);
            g.pose().popMatrix();
            g.centeredText(this.font, "동봉될 아이템: " + hand.getHoverName().getString() + " x" + hand.getCount(), cx, bodyY + 114, 0xFF6EE7B7);
        } else {
            g.centeredText(this.font, "아이템 없음", cx, pedCy - 4, 0xFF94A3B8);
            g.centeredText(this.font, "손이 비어 있으면 금액만 송금 우편으로 발송됩니다", cx, bodyY + 114, 0xFF94A3B8);
        }

        g.text(this.font, "받는 사람 닉네임", cx - 120, bodyY + 140, 0xFF7DD3FC, true);
        g.text(this.font, "동봉할 금액 (선택)", cx - 120, bodyY + 184, 0xFFFDE68A, true);

        int btnW = 240;
        int btnY = bodyY + 236;
        boolean hov = mouseX >= cx - btnW / 2 && mouseX <= cx + btnW / 2 && mouseY >= btnY && mouseY <= btnY + 34;
        GyulUiKit.drawPillButton(g, this.font, cx - btnW / 2, btnY, btnW, 34, "✉ 우편 발송하기",
                0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, hov, true);
        hits.add(new GyulUiKit.HitRect(cx - btnW / 2, btnY, btnW, 34, () -> {
            String target = (toBox != null) ? toBox.getValue().trim() : "";
            String amtRaw = (moneyBox != null) ? moneyBox.getValue().trim() : "";
            if (target.isEmpty()) {
                showToast("받는 사람 닉네임을 입력해주세요!", true);
                GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                return;
            }
            long amt = 0;
            if (!amtRaw.isEmpty()) {
                try { amt = Long.parseLong(amtRaw); } catch (Exception e) {
                    showToast("금액은 숫자로 입력해주세요!", true);
                    return;
                }
            }
            GyulbitGachaMod.sendServerCommand("gyul_mail_send " + target + " " + amt);
            if (toBox != null) toBox.setValue("");
            if (moneyBox != null) moneyBox.setValue("");
        }));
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
        if (GyulbitGachaMod.activeMailboxScreen == this) {
            GyulbitGachaMod.activeMailboxScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
