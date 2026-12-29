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
 * 귤빛마을 생활 스킬 도감 UI (햇살 온실 길드 도감 테마 · 6대 생활 숙련도 & 패시브 버프)
 */
public class LifeSkillScreen extends Screen {
    public record SkillEntry(
            String key,       // mining | wood | farming | fishing | cooking | craft
            String name,
            int level,
            long xp,
            long needXp,
            String buffName,
            String buffDesc,
            String nextMilestone
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_lifeskill.png");
    private static final Identifier ICON_MINE = GyulUiKit.tex("icon_skill_mine.png");
    private static final Identifier ICON_WOOD = GyulUiKit.tex("icon_skill_wood.png");
    private static final Identifier ICON_FARM = GyulUiKit.tex("icon_skill_farm.png");
    private static final Identifier ICON_FISH = GyulUiKit.tex("icon_skill_fish.png");
    private static final Identifier ICON_COOK = GyulUiKit.tex("icon_skill_cook.png");
    private static final Identifier ICON_CRAFT = GyulUiKit.tex("icon_skill_craft.png");

    private final List<SkillEntry> skills = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String selectedKey = "mining";
    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private float animatedPct = 0f;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public LifeSkillScreen(List<SkillEntry> list) {
        super(Component.literal("귤빛 생활 스킬 도감"));
        if (list != null) this.skills.addAll(list);
        if (!this.skills.isEmpty()) this.selectedKey = this.skills.get(0).key();
    }

    public void syncSkills(List<SkillEntry> list, String toast, boolean isErr, boolean celebrate) {
        if (list != null && !list.isEmpty()) {
            this.skills.clear();
            this.skills.addAll(list);
        }
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celebrate) {
            int[] pal = {0x34D399, 0xFBBF24, 0x38BDF8, 0xFEF08A, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.70f, this.height * 0.45f, 56, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.35f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3600L;
    }

    private SkillEntry getSelected() {
        for (SkillEntry s : skills) {
            if (s.key().equals(selectedKey)) return s;
        }
        return skills.isEmpty() ? null : skills.get(0);
    }

    private Identifier iconFor(String key) {
        return switch (key) {
            case "wood" -> ICON_WOOD;
            case "farming" -> ICON_FARM;
            case "fishing" -> ICON_FISH;
            case "cooking" -> ICON_COOK;
            case "craft" -> ICON_CRAFT;
            default -> ICON_MINE;
        };
    }

    private int accentFor(String key) {
        return switch (key) {
            case "wood" -> 0xFF4ADE80;
            case "farming" -> 0xFFFACC15;
            case "fishing" -> 0xFF38BDF8;
            case "cooking" -> 0xFFFB923C;
            case "craft" -> 0xFFF472B6;
            default -> 0xFF60A5FA;
        };
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000.0f));
        lastFrameMs = now;
        float t = (now - openMs) / 1000.0f;
        hits.clear();

        // 1. 햇살 온실 길드 도감 배경
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x7A0C1B15);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x86EFAC, 0xFDE047, 0x38BDF8, 24);

        int m = Math.max(12, this.width / 34);
        int panelW = Math.min(820, this.width - m * 2);
        int panelH = Math.min(448, this.height - 52);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2 + 12;

        // 2. 헤더 바
        int totalLv = 0;
        for (SkillEntry s : skills) totalLv += s.level();
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD0F241B, 0xDD081711, 0xAA4ADE80, 0xFF4ADE80);
        g.text(this.font, "🌿 귤빛마을 생활 스킬 도감", px + 14, py - 26, 0xFFFEF08A, true);

        String sumBadge = "총 생활 레벨 Lv." + totalLv;
        int sw = this.font.width(sumBadge);
        GyulUiKit.fillRoundedR(g, px + panelW - sw - 60, py - 32, sw + 16, 20, 10, 0xBB0A1B14, 0xBB06110C);
        GyulUiKit.drawRoundedBorderR(g, px + panelW - sw - 60, py - 32, sw + 16, 20, 10, 0xFF4ADE80);
        g.text(this.font, sumBadge, px + panelW - sw - 52, py - 26, 0xFF86EFAC, true);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF991B1B, 0xFF7F1D1D, 0xFFEF4444, closeHov, true);
        { final String _act = "close"; hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, () -> handleAction(_act))); }

        // 3. 좌측 2x3 엠블럼 그리드 / 우측 상세 도감
        int leftW = (int) (panelW * 0.56f);
        int rightX = px + leftW + 12;
        int rightW = panelW - leftW - 12;

        GyulUiKit.drawGlassPanel(g, px, py, leftW, panelH, 0xCC0D1E17, 0xCC07130E, 0xAA4ADE80, 0xFF4ADE80);
        GyulUiKit.drawGlassPanel(g, rightX, py, rightW, panelH, 0xD810231B, 0xD8091711, 0xAAFACC15, 0xFFFACC15);

        int cols = 2;
        int rows = 3;
        int pad = 12;
        int gap = 10;
        int cardW = (leftW - pad * 2 - gap * (cols - 1)) / cols;
        int cardH = (panelH - pad * 2 - gap * (rows - 1)) / rows;

        for (int i = 0; i < skills.size() && i < 6; i++) {
            SkillEntry s = skills.get(i);
            int col = i % cols;
            int row = i / cols;
            int cx = px + pad + col * (cardW + gap);
            int cy = py + pad + row * (cardH + gap);
            boolean sel = s.key().equals(selectedKey);
            boolean hov = mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH;
            int acc = accentFor(s.key());

            int topC = sel ? 0xDD17402F : (hov ? 0xCC133226 : 0xAA0C1E17);
            int botC = sel ? 0xDD0F2C20 : (hov ? 0xCC0C2219 : 0xAA07130E);
            GyulUiKit.fillRoundedR(g, cx, cy, cardW, cardH, 12, topC, botC);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, cardW, cardH, 12, sel ? 0xFFFACC15 : (hov ? acc : (0x55000000 | (acc & 0xFFFFFF))));

            // 원형 엠블럼 아이콘
            int iconSz = Math.min(46, cardH - 36);
            int icx = cx + 10 + iconSz / 2;
            int icy = cy + 12 + iconSz / 2;
            GyulUiKit.fillEllipseHalo(g, icx, icy, iconSz / 2 + 5, iconSz / 2 + 5, (sel ? 0x55000000 : 0x2A000000) | (acc & 0xFFFFFF));
            GyulUiKit.drawFullTex(g, iconFor(s.key()), cx + 10, cy + 12, iconSz, iconSz);

            int tx = cx + iconSz + 18;
            g.text(this.font, s.name(), tx, cy + 14, sel ? 0xFFFEF08A : 0xFFF8FAFC, true);
            g.text(this.font, "Lv." + s.level(), tx, cy + 29, acc, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, s.buffName(), cardW - iconSz - 24), tx, cy + 43, 0xFFCBD5E1, false);

            // 하단 XP 바
            float pct = s.needXp() > 0 ? Math.min(1f, (float) s.xp() / (float) s.needXp()) : 1f;
            int barY = cy + cardH - 22;
            GyulUiKit.drawProgressBar(g, cx + 10, barY, cardW - 20, 8, pct, acc, 0xFFFEF08A, 0x9906120D);
            String xpTxt = GyulUiKit.fmt(s.xp()) + " / " + GyulUiKit.fmt(s.needXp()) + " XP";
            g.text(this.font, xpTxt, cx + 10, barY - 10, 0xFF94A3B8, false);

            { final String _act = "sel:" + s.key(); hits.add(new GyulUiKit.HitRect(cx, cy, cardW, cardH, () -> handleAction(_act))); }
        }

        // 4. 우측 상세 도감 패널
        SkillEntry sel = getSelected();
        if (sel != null) {
            int acc = accentFor(sel.key());
            float targetPct = sel.needXp() > 0 ? Math.min(1f, (float) sel.xp() / (float) sel.needXp()) : 1f;
            animatedPct += (targetPct - animatedPct) * Math.min(1f, dt * 8f);

            int cx = rightX + rightW / 2;
            int iconCy = py + 64;
            float pulse = 0.88f + 0.12f * (float) Math.sin(t * 2.4);
            GyulUiKit.fillEllipseHalo(g, cx, iconCy, (int) (54 * pulse), (int) (48 * pulse), 0x44000000 | (acc & 0xFFFFFF));
            GyulUiKit.fillEllipseHalo(g, cx, iconCy, 42, 42, 0xAA0C221A);
            GyulUiKit.drawFullTex(g, iconFor(sel.key()), cx - 34, iconCy - 34, 68, 68);

            g.centeredText(this.font, "✦ " + sel.name() + " 숙련도 ✦", cx, py + 116, 0xFFFEF08A);
            g.centeredText(this.font, "현재 등급: Lv." + sel.level(), cx, py + 131, acc);

            // XP 게이지 카드
            int xpBoxY = py + 150;
            GyulUiKit.fillRoundedR(g, rightX + 14, xpBoxY, rightW - 28, 46, 10, 0xAA0A1B14, 0xAA06110C);
            GyulUiKit.drawRoundedBorderR(g, rightX + 14, xpBoxY, rightW - 28, 46, 10, 0x66000000 | (acc & 0xFFFFFF));
            int pctInt = (int) Math.round(targetPct * 100.0);
            g.text(this.font, "숙련 경험치 (" + pctInt + "%)", rightX + 24, xpBoxY + 9, 0xFFE2E8F0, true);
            String xpRight = GyulUiKit.fmt(sel.xp()) + " / " + GyulUiKit.fmt(sel.needXp());
            g.text(this.font, xpRight, rightX + rightW - 24 - this.font.width(xpRight), xpBoxY + 9, 0xFFFEF08A, false);
            GyulUiKit.drawProgressBar(g, rightX + 24, xpBoxY + 26, rightW - 48, 10, animatedPct, acc, 0xFFFEF08A, 0x9906120D);

            // 패시브 버프 카드
            int buffY = xpBoxY + 58;
            GyulUiKit.fillRoundedR(g, rightX + 14, buffY, rightW - 28, 92, 10, 0xAA0D231B, 0xAA071611);
            GyulUiKit.drawRoundedBorderR(g, rightX + 14, buffY, rightW - 28, 92, 10, 0x884ADE80);
            g.text(this.font, "✨ 활성화 패시브 버프", rightX + 24, buffY + 10, 0xFF86EFAC, true);
            g.text(this.font, sel.buffName(), rightX + 24, buffY + 26, 0xFFFEF08A, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, sel.buffDesc(), rightW - 48), rightX + 24, buffY + 44, 0xFFE2E8F0, false);
            g.text(this.font, "다음 성장 목표:", rightX + 24, buffY + 62, 0xFF94A3B8, false);
            g.text(this.font, GyulUiKit.trimFit(this.font, sel.nextMilestone(), rightW - 48), rightX + 24, buffY + 75, 0xFF93C5FD, false);

            // 하단 액션 버튼
            int btnY = py + panelH - 86;
            int bw = rightW - 28;
            boolean h1 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= btnY && mouseY <= btnY + 32;
            GyulUiKit.drawPillButton(g, this.font, rightX + 14, btnY, bw, 32, "✨ 생활 패시브 버프 즉시 적용", 0xFF059669, 0xFF047857, 0xFF4ADE80, h1, true);
            { final String _act = "buff:" + sel.key(); hits.add(new GyulUiKit.HitRect(rightX + 14, btnY, bw, 32, () -> handleAction(_act))); }

            int btnY2 = btnY + 40;
            String quickLabel = "cooking".equals(sel.key()) ? "🍲 특제 요리 주방 바로 열기"
                    : ("craft".equals(sel.key()) ? "⚒ RPG 대장간 바로 열기" : "🔄 숙련도 현황 새로고침");
            String quickAct = "cooking".equals(sel.key()) ? "open:cook"
                    : ("craft".equals(sel.key()) ? "open:bs" : "refresh");
            boolean h2 = mouseX >= rightX + 14 && mouseX <= rightX + 14 + bw && mouseY >= btnY2 && mouseY <= btnY2 + 28;
            GyulUiKit.drawPillButton(g, this.font, rightX + 14, btnY2, bw, 28, quickLabel, 0xFF2563EB, 0xFF1E3A8A, 0xFF60A5FA, h2, true);
            { final String _act = quickAct; hits.add(new GyulUiKit.HitRect(rightX + 14, btnY2, bw, 28, () -> handleAction(_act))); }
        }

        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        for (GyulUiKit.HitRect h : hits) {
            if (h.contains(mx, my)) {
                h.action().run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void handleAction(String action) {
        if ("close".equals(action)) {
            this.onClose();
            return;
        }
        if (action.startsWith("sel:")) {
            selectedKey = action.substring(4);
            animatedPct = 0f;
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.25f);
            return;
        }
        if (action.startsWith("buff:")) {
            String key = action.substring(5);
            GyulbitGachaMod.sendServerCommand("gyul_skill_buff " + key);
            GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.3f);
            return;
        }
        if ("open:cook".equals(action)) {
            GyulbitGachaMod.sendServerCommand("gyul_cook_open");
            return;
        }
        if ("open:bs".equals(action)) {
            GyulbitGachaMod.sendServerCommand("gyul_bs_open repair");
            return;
        }
        if ("refresh".equals(action)) {
            GyulbitGachaMod.sendServerCommand("gyul_skill_open");
        }
    }

    @Override
    public void onClose() {
        if (GyulbitGachaMod.activeLifeSkillScreen == this) {
            GyulbitGachaMod.activeLifeSkillScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
