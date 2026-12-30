package kr.gyulbit.gacha;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * 귤빛마을 AAA 미니 펫 동반자 성소 60fps UI (펫.sk 100% 연동)
 * - 5종 전용 고퀄리티 투명 일러스트(아기 늑대·귤빛 여우·치즈 고양이·귤빛 앵무새·반짝이 알레이)
 * - 마법 제단 위 숨쉬기/부유 60fps 애니메이션 + 공전하는 황금 별빛 + 입양/소환/소환해제/이름변경
 */
public class PetScreen extends Screen {
    public record PetEntry(String type, String name, String buffDesc, long cost, boolean unlocked, boolean active) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_pet.png");
    private static final Identifier TEX_WOLF = GyulUiKit.tex("pet_wolf.png");
    private static final Identifier TEX_FOX = GyulUiKit.tex("pet_fox.png");
    private static final Identifier TEX_CAT = GyulUiKit.tex("pet_cat.png");
    private static final Identifier TEX_PARROT = GyulUiKit.tex("pet_parrot.png");
    private static final Identifier TEX_ALLAY = GyulUiKit.tex("pet_allay.png");

    private final List<PetEntry> pets = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String selectedType = "fox";
    private String customName = "";
    private long playerMoney = 0;

    private EditBox nameBox;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public PetScreen(long playerMoney, String customName, List<PetEntry> list) {
        super(Component.literal("귤빛 펫 성소"));
        syncState(playerMoney, customName, list, "", false, false);
    }

    public void syncState(long playerMoney, String customName, List<PetEntry> list,
                          String toast, boolean isErr, boolean celeb) {
        this.playerMoney = playerMoney;
        this.customName = (customName != null) ? customName : "";
        if (list != null && !list.isEmpty()) {
            this.pets.clear();
            this.pets.addAll(list);
            // 현재 소환 중인 펫이 있으면 자동 포커스
            for (PetEntry pe : list) {
                if (pe.active()) {
                    this.selectedType = pe.type();
                    break;
                }
            }
        }
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celeb) {
            int[] pal = {0xFDE047, 0x34D399, 0xF472B6, 0x38BDF8, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.36f, this.height * 0.48f, 52, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.75f, 1.35f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    @Override
    protected void init() {
        int panelW = Math.min(750, this.width - 24);
        int panelH = Math.min(410, this.height - 34);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;
        int leftW = (int) (panelW * 0.56f);

        this.nameBox = new EditBox(this.font, px + 18, py + panelH - 38, leftW - 110, 22, Component.literal("펫 이름"));
        this.nameBox.setMaxLength(16);
        this.nameBox.setHint(Component.literal("펫 애칭 입력 (예: 귤둥이)"));
        if (!customName.isEmpty()) this.nameBox.setValue(customName);
        this.addRenderableWidget(this.nameBox);
    }

    private Identifier petTex(String type) {
        return switch (type) {
            case "wolf" -> TEX_WOLF;
            case "fox" -> TEX_FOX;
            case "cat" -> TEX_CAT;
            case "parrot" -> TEX_PARROT;
            case "allay" -> TEX_ALLAY;
            default -> TEX_FOX;
        };
    }

    private int petAccent(String type) {
        return switch (type) {
            case "wolf" -> 0xFF93C5FD;
            case "fox" -> 0xFFFB923C;
            case "cat" -> 0xFFFDE047;
            case "parrot" -> 0xFF34D399;
            case "allay" -> 0xFF38BDF8;
            default -> 0xFFFDE047;
        };
    }

    private PetEntry selectedPet() {
        for (PetEntry pe : pets) {
            if (pe.type().equals(selectedType)) return pe;
        }
        return pets.isEmpty() ? null : pets.get(0);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        float elapsed = (now - openMs) / 1000.0f;
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x7A071014);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xF472B6, 0xFDE047, 0x34D399, 28);

        int panelW = Math.min(750, this.width - 24);
        int panelH = Math.min(410, this.height - 34);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 헤더
        GyulUiKit.drawGlassPanel(g, px, py, panelW, 44, 0xDD111F1B, 0xDD091210, 0xAAF472B6, 0xFFF472B6);
        g.text(this.font, "🐾 귤빛마을 미니 펫 성소", px + 16, py + 10, 0xFFF9A8D4, true);
        g.text(this.font, "보유 소지금: " + GyulUiKit.fmtWon(playerMoney) + "  ·  함께 다니며 전용 버프를 주는 귀여운 동반자!",
                px + 16, py + 25, 0xFFE2E8F0, false);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py + 10 && mouseY <= py + 34;
        GyulUiKit.drawPillButton(g, this.font, closeX, py + 10, 24, 24, "✕",
                0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py + 10, 24, 24, this::onClose));

        int bodyY = py + 52;
        int bodyH = panelH - 52;
        int leftW = (int) (panelW * 0.56f);
        int rightW = panelW - leftW - 10;
        int rx = px + leftW + 10;

        // ================= 왼쪽: AAA 펫 마법 제단 쇼케이스 =================
        PetEntry sel = selectedPet();
        int accent = (sel != null) ? petAccent(sel.type()) : 0xFFFB923C;
        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xC80D161E, 0xC8070D14, GyulUiKit.withAlpha(accent, 0xAA), accent);

        if (sel != null) {
            int scx = px + leftW / 2;
            int scy = bodyY + 108;

            // 마법 제단 바닥 오오라 + 공전 별빛
            GyulUiKit.fillEllipseHalo(g, scx, scy + 52, 92, 24, GyulUiKit.withAlpha(accent, 0x44));
            GyulUiKit.fillEllipseHalo(g, scx, scy + 52, 62, 15, GyulUiKit.withAlpha(0xFFFFFFFF, 0x33));
            GyulUiKit.fillEllipseHalo(g, scx, scy, 78, 78, GyulUiKit.withAlpha(accent, 0x24));

            for (int i = 0; i < 6; i++) {
                double ang = elapsed * 1.9 + i * 1.0472;
                int ox = scx + (int) (Math.cos(ang) * 84);
                int oy = scy + 18 + (int) (Math.sin(ang) * 30);
                g.fill(ox - 2, oy - 2, ox + 2, oy + 2, (i % 2 == 0) ? 0xFFFDE047 : accent);
            }

            // 60fps 숨쉬기/부유 애니메이션으로 고퀄리티 투명 펫 일러스트 렌더링!
            int bobY = (int) Math.round(Math.sin(elapsed * 2.8) * 5.0);
            int sprSz = 148;
            GyulUiKit.drawFullTex(g, petTex(sel.type()), scx - sprSz / 2, scy - sprSz / 2 - 8 + bobY, sprSz, sprSz);

            // 펫 이름 & 상태 배지
            String statusTag = sel.active() ? "  ★ 현재 동행 중" : (sel.unlocked() ? "  ✔ 보유 중" : "  🔒 미입양");
            g.centeredText(this.font, sel.name() + statusTag, scx, bodyY + 184, accent);
            g.centeredText(this.font, "⚡ 패시브 버프: " + sel.buffDesc(), scx, bodyY + 201, 0xFF86EFAC);

            // 메인 액션 버튼 (입양 / 소환 / 소환 해제)
            int actY = bodyY + 224;
            int actW = 220;
            String btnText;
            int bTop, bBot, bBdr;
            boolean enabled = true;
            if (!sel.unlocked()) {
                boolean afford = playerMoney >= sel.cost();
                btnText = afford ? ("✨ 입양하기 (" + GyulUiKit.fmtWon(sel.cost()) + ")") : ("잔액 부족 (" + GyulUiKit.fmtWon(sel.cost()) + ")");
                bTop = afford ? 0xFFD97706 : 0xFF334155;
                bBot = afford ? 0xFFB45309 : 0xFF1E293B;
                bBdr = afford ? 0xFFFDE047 : 0xFF64748B;
                enabled = afford;
            } else if (sel.active()) {
                btnText = "🌙 펫 쉬게 하기 (소환 해제)";
                bTop = 0xFF991B1B;
                bBot = 0xFF7F1D1D;
                bBdr = 0xFFF87171;
            } else {
                btnText = "✨ 펫 소환하기 (함께 모험!)";
                bTop = 0xFF059669;
                bBot = 0xFF047857;
                bBdr = 0xFF34D399;
            }

            boolean aHov = mouseX >= scx - actW / 2 && mouseX <= scx + actW / 2 && mouseY >= actY && mouseY <= actY + 34;
            GyulUiKit.drawPillButton(g, this.font, scx - actW / 2, actY, actW, 34, btnText,
                    bTop, bBot, bBdr, aHov && enabled, enabled);
            if (enabled) {
                final String pType = sel.type();
                final boolean isUnl = sel.unlocked();
                final boolean isAct = sel.active();
                hits.add(new GyulUiKit.HitRect(scx - actW / 2, actY, actW, 34, () -> {
                    if (!isUnl) GyulbitGachaMod.sendServerCommand("gyul_pet_action buy " + pType);
                    else if (isAct) GyulbitGachaMod.sendServerCommand("gyul_pet_action despawn");
                    else GyulbitGachaMod.sendServerCommand("gyul_pet_action spawn " + pType);
                }));
            }

            // 하단 애칭 변경 버튼
            int renX = px + leftW - 86;
            int renY = py + panelH - 38;
            boolean rHov = mouseX >= renX && mouseX <= renX + 70 && mouseY >= renY && mouseY <= renY + 22;
            GyulUiKit.drawPillButton(g, this.font, renX, renY, 70, 22, "이름 변경",
                    0xFF2563EB, 0xFF1D4ED8, 0xFF60A5FA, rHov, true);
            hits.add(new GyulUiKit.HitRect(renX, renY, 70, 22, () -> {
                if (nameBox != null) {
                    String nm = nameBox.getValue().trim();
                    if (!nm.isEmpty()) GyulbitGachaMod.sendServerCommand("gyul_pet_action rename " + nm);
                    else showToast("새 펫 이름을 입력해주세요!", true);
                }
            }));
        }

        // ================= 오른쪽: 5종 펫 도감 선택 리스트 =================
        GyulUiKit.drawGlassPanel(g, rx, bodyY, rightW, bodyH, 0xD20C141E, 0xD2070B12, 0x8838BDF8, 0xFF38BDF8);
        g.text(this.font, "🌟 동반자 펫 목록 (5종)", rx + 14, bodyY + 12, 0xFFFDE68A, true);

        int ry = bodyY + 34;
        int rowH = Math.max(58, (bodyH - 44) / Math.max(1, pets.size()));
        for (PetEntry pe : pets) {
            boolean isSel = pe.type().equals(selectedType);
            boolean hov = mouseX >= rx + 10 && mouseX <= rx + rightW - 10 && mouseY >= ry && mouseY <= ry + rowH - 6;
            int pCol = petAccent(pe.type());

            GyulUiKit.fillRoundedR(g, rx + 10, ry, rightW - 20, rowH - 6, 9,
                    isSel ? 0xCC1E293B : (hov ? 0xBB162032 : 0xAA0E1522),
                    isSel ? 0xCC111827 : 0xAA090E18);
            GyulUiKit.drawRoundedBorderR(g, rx + 10, ry, rightW - 20, rowH - 6, 9,
                    pe.active() ? 0xFF34D399 : (isSel ? pCol : 0x44475569));

            // 미니 투명 펫 일러스트 썸네일
            GyulUiKit.drawFullTex(g, petTex(pe.type()), rx + 16, ry + (rowH - 6 - 42) / 2, 42, 42);

            g.text(this.font, pe.name(), rx + 66, ry + 9, isSel ? 0xFFFDE047 : 0xFFFFFFFF, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, pe.buffDesc(), rightW - 92), rx + 66, ry + 24, 0xFF94A3B8, false);

            String tag = pe.active() ? "★ 소환 중" : (pe.unlocked() ? "✔ 보유" : GyulUiKit.fmtCardWon(pe.cost()));
            int tCol = pe.active() ? 0xFF34D399 : (pe.unlocked() ? 0xFF38BDF8 : 0xFFFDE047);
            g.text(this.font, tag, rx + 66, ry + 38, tCol, true);

            final String tp = pe.type();
            hits.add(new GyulUiKit.HitRect(rx + 10, ry, rightW - 20, rowH - 6, () -> {
                selectedType = tp;
                GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.65f, 1.35f);
            }));

            ry += rowH;
        }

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
        if (GyulbitGachaMod.activePetScreen == this) {
            GyulbitGachaMod.activePetScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
