package kr.gyulbit.gacha;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
 * 귤빛마을 AAA 로열 명예의 칭호 전당 60fps UI (칭호.sk 100% 연동)
 * - 황금 날개 크레스트 헤더 + 핸드페인팅 로열 필리그리 쇼케이스 프레임 + 실시간 머리 위 칭호 미리보기
 */
public class GyulTitleScreen extends Screen {
    public record TitleEntry(String id, String tag, String category, String desc, boolean unlocked, boolean equipped) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_title.png");
    private static final Identifier TEX_BANNER = GyulUiKit.tex("ui_crest_banner.png");
    private static final Identifier TEX_CARD_GOLD = GyulUiKit.tex("bp_card_gold.png");

    private final List<TitleEntry> titles = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String equippedId = "";
    private String equippedTag = "없음";
    private int page = 0;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public GyulTitleScreen(String equippedId, String equippedTag, List<TitleEntry> list) {
        super(Component.literal("귤빛 칭호 도감"));
        syncState(equippedId, equippedTag, list, "", false, false);
    }

    public void syncState(String equippedId, String equippedTag, List<TitleEntry> list,
                          String toast, boolean isErr, boolean celeb) {
        this.equippedId = (equippedId != null) ? equippedId : "";
        this.equippedTag = (equippedTag != null && !equippedTag.isEmpty()) ? equippedTag : "장착 중인 칭호 없음";
        if (list != null) {
            this.titles.clear();
            this.titles.addAll(list);
        }
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celeb) {
            int[] pal = {0xFDE047, 0xF97316, 0xF43F5E, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.32f, this.height * 0.45f, 48, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.75f, 1.3f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    private void drawSelfHead(GuiGraphicsExtractor g, int cx, int y, int sz) {
        Minecraft mc = Minecraft.getInstance();
        String selfName = (mc != null && mc.player != null) ? mc.player.getName().getString() : "플레이어";
        PlayerInfo matched = null;
        if (mc != null && mc.getConnection() != null) {
            for (PlayerInfo pi : mc.getConnection().getOnlinePlayers()) {
                if (pi.getProfile() != null && selfName.equalsIgnoreCase(pi.getProfile().name())) {
                    matched = pi;
                    break;
                }
            }
        }
        int x = cx - sz / 2;
        GyulUiKit.fillRoundedR(g, x - 4, y - 4, sz + 8, sz + 8, 9, 0xFF3A220D, 0xFF170B06);
        GyulUiKit.drawRoundedBorderR(g, x - 4, y - 4, sz + 8, sz + 8, 9, 0xFFFDE68A);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, sz);
        } else {
            g.centeredText(this.font, selfName.substring(0, 1).toUpperCase(), cx, y + sz / 2 - 4, 0xFFFDE68A);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        float elapsed = (now - openMs) / 1000.0f;
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x6C0F060A, 0xAE090407);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE68A, 0xF43F5E, 0xFB923C, 30);

        int panelW = Math.min(760, this.width - 28);
        int panelH = Math.min(420, this.height - 24);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 황금 날개 크레스트 로열 헤더
        int unlockedCnt = 0;
        for (TitleEntry t : titles) if (t.unlocked()) unlockedCnt++;
        int banW = Math.min(this.width - 8, panelW + 74);
        GyulUiKit.drawFullTex(g, TEX_BANNER, (this.width - banW) / 2, py - 8, banW, 80);

        g.centeredText(this.font, "👑  귤빛마을 로열 명예의 칭호 전당  👑", this.width / 2, py + 16, 0xFFFDE68A);
        g.centeredText(this.font, "해금한 칭호  " + unlockedCnt + " / " + titles.size() + "개   ·   장착 시 머리 위 & 채팅에 실시간 반영!",
                this.width / 2, py + 31, 0xFFFECDD3);

        int closeX = px + panelW - 28;
        int closeY = py + 18;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= closeY && mouseY <= closeY + 24;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 24, 24, "✕",
                0xFF7F1D1D, 0xFF450A0A, 0xFFFCA5A5, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 24, 24, this::onClose));

        int bodyY = py + 76;
        int bodyH = panelH - 76;
        int leftW = (int) (panelW * 0.34f);
        int rightW = panelW - leftW - 14;
        int rx = px + leftW + 14;

        // ================= 왼쪽: 핸드페인팅 로열 황금 필리그리 칭호 쇼케이스 =================
        GyulUiKit.drawFullTex(g, TEX_CARD_GOLD, px - 6, bodyY - 8, leftW + 12, bodyH + 14);
        int lcx = px + leftW / 2;
        g.centeredText(this.font, "✦ 실시간 착용 미리보기 ✦", lcx, bodyY + 42, 0xFFFDE68A);

        int bob = (int) Math.round(Math.sin(elapsed * 3.0) * 3.0);
        int headY = bodyY + 116;
        GyulUiKit.fillEllipseHalo(g, lcx, headY + 32, 62, 62, 0x36FDE047);
        GyulUiKit.fillEllipseHalo(g, lcx, headY + 32, 44, 44, 0x24F43F5E);

        // 공전 황금 별빛
        for (int i = 0; i < 4; i++) {
            double ang = elapsed * 1.8 + i * 1.5708;
            int ox = lcx + (int) (Math.cos(ang) * 56);
            int oy = headY + 32 + (int) (Math.sin(ang) * 22);
            g.fill(ox - 2, oy - 2, ox + 2, oy + 2, (i % 2 == 0) ? 0xFFFDE68A : 0xFFFDA4AF);
        }

        // 부유 칭호 명판
        int banInW = leftW - 44;
        int banInY = bodyY + 66 + bob;
        GyulUiKit.fillRoundedR(g, lcx - banInW / 2, banInY, banInW, 28, 7, 0xDD3D1E0B, 0xDD1C0C05);
        GyulUiKit.drawRoundedBorderR(g, lcx - banInW / 2, banInY, banInW, 28, 7, 0xFFFDE68A);
        g.centeredText(this.font, GyulUiKit.trimFit(this.font, equippedTag, banInW - 14), lcx, banInY + 10, 0xFFFDE68A);

        drawSelfHead(g, lcx, headY, 62);
        Minecraft mc = Minecraft.getInstance();
        String selfName = (mc != null && mc.player != null) ? mc.player.getName().getString() : "플레이어";
        g.centeredText(this.font, selfName, lcx, headY + 72, 0xFFFFFFFF);

        float ratio = titles.isEmpty() ? 0f : (float) unlockedCnt / (float) titles.size();
        g.centeredText(this.font, "칭호 수집률 " + (int) (ratio * 100) + "%", lcx, headY + 94, 0xFFE2E8F0);
        GyulUiKit.drawProgressBar(g, px + 28, headY + 108, leftW - 56, 8, ratio, 0xFFD97706, 0xFFFDE047, 0xAA0C080C);

        int unBtnY = bodyY + bodyH - 52;
        boolean hasEq = !equippedId.isEmpty();
        boolean uHov = mouseX >= px + 28 && mouseX <= px + leftW - 28 && mouseY >= unBtnY && mouseY <= unBtnY + 24;
        GyulUiKit.drawPillButton(g, this.font, px + 28, unBtnY, leftW - 56, 24, "칭호 장착 해제",
                hasEq ? 0xFF7F1D1D : 0xBB1E293B, hasEq ? 0xFF450A0A : 0xBB0F172A,
                hasEq ? 0xFFFCA5A5 : 0x5564748B, uHov && hasEq, hasEq);
        if (hasEq) {
            hits.add(new GyulUiKit.HitRect(px + 28, unBtnY, leftW - 56, 24, () -> GyulbitGachaMod.sendServerCommand("gyul_title_action unequip")));
        }

        // ================= 오른쪽: 로열 벨벳 칭호 목록 =================
        GyulUiKit.drawGlassPanel(g, rx, bodyY, rightW, bodyH, 0xD4140B12, 0xD40A050A, 0xAAFDE68A, 0xFFFDE047);

        int perPage = 8;
        int maxPage = Math.max(0, (titles.size() - 1) / perPage);
        if (page > maxPage) page = maxPage;
        int start = page * perPage;
        int end = Math.min(titles.size(), start + perPage);

        int cw = (rightW - 34) / 2;
        int ch = (bodyH - 56) / 4;
        for (int i = start; i < end; i++) {
            TitleEntry te = titles.get(i);
            int local = i - start;
            int col = local % 2;
            int row = local / 2;
            int cx = rx + 12 + col * (cw + 10);
            int cy = bodyY + 12 + row * ch;
            int cardH = ch - 6;
            boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + cardH;
            int lift = (hov && te.unlocked()) ? -2 : 0;

            int topC = te.equipped() ? 0xDD3F2408 : (te.unlocked() ? 0xCC1E1428 : 0xAA110F18);
            int botC = te.equipped() ? 0xDD1F1104 : (te.unlocked() ? 0xCC110B1A : 0xAA09080E);
            int bdrC = te.equipped() ? 0xFFFDE68A : (te.unlocked() ? (hov ? 0xFFFFFFFF : 0xAAF59E0B) : 0x44475569);

            GyulUiKit.fillRoundedR(g, cx, cy + lift, cw, cardH, 8, topC, botC);
            GyulUiKit.drawRoundedBorderR(g, cx, cy + lift, cw, cardH, 8, bdrC);
            GyulUiKit.drawRoundedBorderR(g, cx + 2, cy + lift + 2, cw - 4, cardH - 4, 6, GyulUiKit.withAlpha(bdrC, 0x35));

            String status = te.equipped() ? "★ 장착 중" : (te.unlocked() ? "✦ 장착 가능" : "🔒 미해금");
            int stCol = te.equipped() ? 0xFFFDE68A : (te.unlocked() ? 0xFF6EE7B7 : 0xFF64748B);
            g.text(this.font, GyulUiKit.trimFit(this.font, te.tag(), cw - 72), cx + 11, cy + lift + 9, te.unlocked() ? 0xFFFFFFFF : 0xFF94A3B8, true);
            g.text(this.font, status, cx + cw - 11 - this.font.width(status), cy + lift + 9, stCol, true);

            g.text(this.font, "[" + te.category() + "]", cx + 11, cy + lift + 23, 0xFFFDA4AF, false);
            g.text(this.font, GyulUiKit.trimFit(this.font, te.desc(), cw - 22), cx + 11, cy + lift + 36, 0xFFCBD5E1, false);

            if (te.unlocked()) {
                final String tid = te.id();
                final boolean isEq = te.equipped();
                hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> {
                    GyulbitGachaMod.sendServerCommand(isEq ? "gyul_title_action unequip" : ("gyul_title_action equip " + tid));
                }));
            }
        }

        int navY = bodyY + bodyH - 32;
        int rmid = rx + rightW / 2;
        boolean pHov = mouseX >= rmid - 100 && mouseX <= rmid - 36 && mouseY >= navY && mouseY <= navY + 22;
        boolean nHov = mouseX >= rmid + 36 && mouseX <= rmid + 100 && mouseY >= navY && mouseY <= navY + 22;
        GyulUiKit.drawPillButton(g, this.font, rmid - 100, navY, 64, 22, "◀ 이전",
                0xCC1E1420, 0xCC0E0910, 0xFFFDE68A, pHov && page > 0, page > 0);
        GyulUiKit.drawPillButton(g, this.font, rmid + 36, navY, 64, 22, "다음 ▶",
                0xCC1E1420, 0xCC0E0910, 0xFFFDE68A, nHov && page < maxPage, page < maxPage);
        g.centeredText(this.font, (page + 1) + " / " + (maxPage + 1), rmid, navY + 7, 0xFFFDE68A);
        if (page > 0) hits.add(new GyulUiKit.HitRect(rmid - 100, navY, 64, 22, () -> page--));
        if (page < maxPage) hits.add(new GyulUiKit.HitRect(rmid + 36, navY, 64, 22, () -> page++));

        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        if (now < toastUntilMs && !toastMsg.isEmpty()) {
            GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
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
        if (GyulbitGachaMod.activeTitleScreen == this) {
            GyulbitGachaMod.activeTitleScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
