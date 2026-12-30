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
 * 귤빛마을 AAA 명예의 칭호 도감 60fps UI (칭호.sk 100% 연동)
 * - 실제 내 마인크래프트 머리 위 실시간 칭호 미리보기 배너 + 원클릭 장착/해제 + 황금 파티클
 */
public class GyulTitleScreen extends Screen {
    public record TitleEntry(String id, String tag, String category, String desc, boolean unlocked, boolean equipped) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_title.png");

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
            GyulUiKit.spawnBurst(particles, this.width * 0.35f, this.height * 0.45f, 44, pal);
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
        GyulUiKit.fillRoundedR(g, x - 3, y - 3, sz + 6, sz + 6, 8, 0xFF2A1810, 0xFF160B08);
        GyulUiKit.drawRoundedBorderR(g, x - 3, y - 3, sz + 6, sz + 6, 8, 0xFFFDE047);
        if (matched != null) {
            PlayerFaceExtractor.extractRenderState(g, matched.getSkin(), x, y, sz);
        } else {
            g.centeredText(this.font, selfName.substring(0, 1).toUpperCase(), cx, y + sz / 2 - 4, 0xFFFDE047);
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
        g.fill(0, 0, this.width, this.height, 0x8610080C);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE047, 0xF43F5E, 0xFB923C, 26);

        int panelW = Math.min(750, this.width - 24);
        int panelH = Math.min(410, this.height - 34);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 헤더
        int unlockedCnt = 0;
        for (TitleEntry t : titles) if (t.unlocked()) unlockedCnt++;
        GyulUiKit.drawGlassPanel(g, px, py, panelW, 44, 0xDD220E14, 0xDD13080B, 0xBBFDE047, 0xFFFDE047);
        g.text(this.font, "👑 귤빛마을 명예의 칭호 전당", px + 16, py + 10, 0xFFFDE047, true);
        g.text(this.font, "해금한 칭호: " + unlockedCnt + " / " + titles.size() + "개  ·  장착 시 머리 위 & 채팅에 실시간 표시!",
                px + 16, py + 25, 0xFFFECDD3, false);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py + 10 && mouseY <= py + 34;
        GyulUiKit.drawPillButton(g, this.font, closeX, py + 10, 24, 24, "✕",
                0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py + 10, 24, 24, this::onClose));

        int bodyY = py + 52;
        int bodyH = panelH - 52;
        int leftW = (int) (panelW * 0.34f);
        int rightW = panelW - leftW - 10;
        int rx = px + leftW + 10;

        // ================= 왼쪽: 실시간 칭호 착용 미리보기 =================
        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xD41B0D12, 0xD40F070A, 0xAAFDE047, 0xFFFDE047);
        int lcx = px + leftW / 2;
        g.centeredText(this.font, "✨ 실시간 머리 위 미리보기", lcx, bodyY + 14, 0xFFFDE68A);

        // 황금 후광 + 부유 애니메이션 칭호 배너
        int bob = (int) Math.round(Math.sin(elapsed * 3.0) * 3.0);
        int headY = bodyY + 114;
        GyulUiKit.fillEllipseHalo(g, lcx, headY + 34, 62, 62, 0x33FDE047);
        GyulUiKit.fillEllipseHalo(g, lcx, headY + 34, 46, 46, 0x22F43F5E);

        // 칭호 배너 박스
        int banW = leftW - 28;
        int banY = bodyY + 54 + bob;
        GyulUiKit.fillRoundedR(g, lcx - banW / 2, banY, banW, 30, 8, 0xDD3A1A0C, 0xDD1F0E06);
        GyulUiKit.drawRoundedBorderR(g, lcx - banW / 2, banY, banW, 30, 8, 0xFFFDE047);
        g.centeredText(this.font, GyulUiKit.trimFit(this.font, equippedTag, banW - 14), lcx, banY + 11, 0xFFFDE047);

        drawSelfHead(g, lcx, headY, 68);
        Minecraft mc = Minecraft.getInstance();
        String selfName = (mc != null && mc.player != null) ? mc.player.getName().getString() : "플레이어";
        g.centeredText(this.font, selfName, lcx, headY + 78, 0xFFFFFFFF);

        // 진행도 바
        float ratio = titles.isEmpty() ? 0f : (float) unlockedCnt / (float) titles.size();
        g.centeredText(this.font, "칭호 수집률 " + (int) (ratio * 100) + "%", lcx, headY + 104, 0xFFCBD5E1);
        GyulUiKit.drawProgressBar(g, px + 18, headY + 118, leftW - 36, 9, ratio, 0xFFF59E0B, 0xFFFDE047, 0xAA0F0A0C);

        // 칭호 해제 버튼
        int unBtnY = bodyY + bodyH - 42;
        boolean hasEq = !equippedId.isEmpty();
        boolean uHov = mouseX >= px + 18 && mouseX <= px + leftW - 18 && mouseY >= unBtnY && mouseY <= unBtnY + 28;
        GyulUiKit.drawPillButton(g, this.font, px + 18, unBtnY, leftW - 36, 28, "칭호 장착 해제",
                hasEq ? 0xFF991B1B : 0xFF1E293B, hasEq ? 0xFF7F1D1D : 0xFF0F172A,
                hasEq ? 0xFFF87171 : 0xFF64748B, uHov && hasEq, hasEq);
        if (hasEq) {
            hits.add(new GyulUiKit.HitRect(px + 18, unBtnY, leftW - 36, 28, () -> GyulbitGachaMod.sendServerCommand("gyul_title_action unequip")));
        }

        // ================= 오른쪽: 전체 칭호 목록 =================
        GyulUiKit.drawGlassPanel(g, rx, bodyY, rightW, bodyH, 0xD0140C14, 0xD00A060B, 0x88F43F5E, 0xFFF43F5E);

        int perPage = 8; // 2열 × 4행
        int maxPage = Math.max(0, (titles.size() - 1) / perPage);
        if (page > maxPage) page = maxPage;
        int start = page * perPage;
        int end = Math.min(titles.size(), start + perPage);

        int cw = (rightW - 34) / 2;
        int ch = (bodyH - 58) / 4;
        for (int i = start; i < end; i++) {
            TitleEntry te = titles.get(i);
            int local = i - start;
            int col = local % 2;
            int row = local / 2;
            int cx = rx + 12 + col * (cw + 10);
            int cy = bodyY + 12 + row * ch;
            boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + ch - 6;

            int topC = te.equipped() ? 0xDD3B2308 : (te.unlocked() ? 0xCC1E1528 : 0xAA121018);
            int botC = te.equipped() ? 0xDD1F1204 : (te.unlocked() ? 0xCC120D1A : 0xAA0A090E);
            int bdrC = te.equipped() ? 0xFFFDE047 : (te.unlocked() ? (hov ? 0xFFFFFFFF : 0xAAFB923C) : 0x44475569);

            GyulUiKit.fillRoundedR(g, cx, cy, cw, ch - 6, 8, topC, botC);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, ch - 6, 8, bdrC);

            String status = te.equipped() ? "★ 장착 중" : (te.unlocked() ? "해금됨" : "🔒 미해금");
            int stCol = te.equipped() ? 0xFFFDE047 : (te.unlocked() ? 0xFF86EFAC : 0xFF64748B);
            g.text(this.font, GyulUiKit.trimFit(this.font, te.tag(), cw - 68), cx + 10, cy + 8, te.unlocked() ? 0xFFFFFFFF : 0xFF94A3B8, true);
            g.text(this.font, status, cx + cw - 10 - this.font.width(status), cy + 8, stCol, true);

            g.text(this.font, "[" + te.category() + "]", cx + 10, cy + 23, 0xFFFDA4AF, false);
            g.text(this.font, GyulUiKit.trimFit(this.font, te.desc(), cw - 20), cx + 10, cy + 37, 0xFFCBD5E1, false);

            if (te.unlocked()) {
                final String tid = te.id();
                final boolean isEq = te.equipped();
                hits.add(new GyulUiKit.HitRect(cx, cy, cw, ch - 6, () -> {
                    GyulbitGachaMod.sendServerCommand(isEq ? "gyul_title_action unequip" : ("gyul_title_action equip " + tid));
                }));
            }
        }

        // 페이지 이동
        int navY = bodyY + bodyH - 32;
        int rmid = rx + rightW / 2;
        boolean pHov = mouseX >= rmid - 100 && mouseX <= rmid - 36 && mouseY >= navY && mouseY <= navY + 22;
        boolean nHov = mouseX >= rmid + 36 && mouseX <= rmid + 100 && mouseY >= navY && mouseY <= navY + 22;
        GyulUiKit.drawPillButton(g, this.font, rmid - 100, navY, 64, 22, "◀ 이전",
                0xFF1E293B, 0xFF0F172A, 0xFFFDE047, pHov && page > 0, page > 0);
        GyulUiKit.drawPillButton(g, this.font, rmid + 36, navY, 64, 22, "다음 ▶",
                0xFF1E293B, 0xFF0F172A, 0xFFFDE047, nHov && page < maxPage, page < maxPage);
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
