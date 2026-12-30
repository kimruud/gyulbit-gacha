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
 * 귤빛마을 AAA 로열 펫 동반자 성소 60fps UI (펫.sk 100% 연동)
 * - 황금 날개 크레스트 헤더 + 핸드페인팅 로열 필리그리 제단 프레임 + 5종 투명 펫 60fps 부유 연출
 */
public class PetScreen extends Screen {
    public record PetEntry(String type, String name, String buffDesc, long cost, boolean unlocked, boolean active) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_pet.png");
    private static final Identifier TEX_BANNER = GyulUiKit.tex("ui_crest_banner.png");
    private static final Identifier TEX_CARD_GOLD = GyulUiKit.tex("bp_card_gold.png");
    private static final Identifier TEX_CARD_CLAIMED = GyulUiKit.tex("bp_card_claimed.png");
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
        int panelW = Math.min(760, this.width - 28);
        int panelH = Math.min(420, this.height - 24);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;
        int leftW = (int) (panelW * 0.54f);

        this.nameBox = new EditBox(this.font, px + 34, py + panelH - 54, leftW - 146, 20, Component.literal("펫 이름"));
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
        g.fillGradient(0, 0, this.width, this.height, 0x62060E12, 0xA8040A0D);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE68A, 0xF472B6, 0x34D399, 30);

        int panelW = Math.min(760, this.width - 28);
        int panelH = Math.min(420, this.height - 24);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 황금 날개 크레스트 로열 헤더
        int banW = Math.min(this.width - 8, panelW + 74);
        GyulUiKit.drawFullTex(g, TEX_BANNER, (this.width - banW) / 2, py - 8, banW, 80);

        g.centeredText(this.font, "🐾  귤빛마을 로열 미니 펫 성소  🐾", this.width / 2, py + 16, 0xFFFDE68A);
        g.centeredText(this.font, "보유 소지금  " + GyulUiKit.fmtWon(playerMoney) + "   ·   소환 시 전용 패시브 버프가 상시 적용됩니다!",
                this.width / 2, py + 31, 0xFFE2E8F0);

        int closeX = px + panelW - 28;
        int closeY = py + 18;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= closeY && mouseY <= closeY + 24;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 24, 24, "✕",
                0xFF7F1D1D, 0xFF450A0A, 0xFFFCA5A5, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 24, 24, this::onClose));

        int bodyY = py + 76;
        int bodyH = panelH - 76;
        int leftW = (int) (panelW * 0.54f);
        int rightW = panelW - leftW - 14;
        int rx = px + leftW + 14;

        // ================= 왼쪽: 핸드페인팅 로열 필리그리 펫 마법 제단 =================
        PetEntry sel = selectedPet();
        int accent = (sel != null) ? petAccent(sel.type()) : 0xFFFB923C;
        boolean isAct = sel != null && sel.active();
        GyulUiKit.drawFullTex(g, isAct ? TEX_CARD_CLAIMED : TEX_CARD_GOLD,
                px - 8, bodyY - 8, leftW + 16, bodyH + 14);

        if (sel != null) {
            int scx = px + leftW / 2;
            int scy = bodyY + 112;

            // 마법 제단 바닥 오오라 + 공전 황금 별빛
            GyulUiKit.fillEllipseHalo(g, scx, scy + 48, 86, 20, GyulUiKit.withAlpha(accent, 0x48));
            GyulUiKit.fillEllipseHalo(g, scx, scy + 48, 56, 13, 0x38FFFBEB);
            GyulUiKit.fillEllipseHalo(g, scx, scy, 72, 72, GyulUiKit.withAlpha(accent, 0x26));

            for (int i = 0; i < 6; i++) {
                double ang = elapsed * 1.9 + i * 1.0472;
                int ox = scx + (int) (Math.cos(ang) * 78);
                int oy = scy + 14 + (int) (Math.sin(ang) * 26);
                g.fill(ox - 2, oy - 2, ox + 2, oy + 2, (i % 2 == 0) ? 0xFFFDE68A : accent);
            }

            // 60fps 숨쉬기 + 부유 애니메이션 투명 펫 일러스트!
            int bob = (int) Math.round(Math.sin(elapsed * 2.9) * 5.0);
            int breathe = (int) Math.round(Math.sin(elapsed * 5.8) * 2.0);
            int imgSz = 120 + breathe;
            GyulUiKit.drawFullTex(g, petTex(sel.type()), scx - imgSz / 2, scy - imgSz / 2 - 4 + bob, imgSz, imgSz);

            // 펫 이름 + 버프 안내
            String titleStr = sel.name() + (sel.active() ? "  ★ 동행 중" : (sel.unlocked() ? "  (보유 중)" : "  (미입양)"));
            g.centeredText(this.font, titleStr, scx, bodyY + 184, sel.active() ? 0xFF6EE7B7 : 0xFFFDE68A);
            g.centeredText(this.font, "✦ " + sel.buffDesc(), scx, bodyY + 200, 0xFFE2E8F0);

            // 메인 액션 버튼 (입양 / 소환 / 소환 해제)
            int actY = bodyY + 220;
            int actW = leftW - 72;
            int actX = scx - actW / 2;
            boolean actHov = mouseX >= actX && mouseX <= actX + actW && mouseY >= actY && mouseY <= actY + 26;
            if (!sel.unlocked()) {
                boolean afford = playerMoney >= sel.cost();
                GyulUiKit.drawPillButton(g, this.font, actX, actY, actW, 26,
                        "💎 " + GyulUiKit.fmtCardWon(sel.cost()) + " 으로 입양하기",
                        afford ? 0xFFD97706 : 0xFF334155, afford ? 0xFF92400E : 0xFF1E293B,
                        afford ? 0xFFFDE68A : 0xFF64748B, actHov && afford, afford);
                if (afford) {
                    final String t = sel.type();
                    hits.add(new GyulUiKit.HitRect(actX, actY, actW, 26, () -> GyulbitGachaMod.sendServerCommand("gyul_pet_action buy " + t)));
                }
            } else if (sel.active()) {
                GyulUiKit.drawPillButton(g, this.font, actX, actY, actW, 26, "🌙 펫 소환 해제하기",
                        0xFF7F1D1D, 0xFF450A0A, 0xFFFCA5A5, actHov, true);
                hits.add(new GyulUiKit.HitRect(actX, actY, actW, 26, () -> GyulbitGachaMod.sendServerCommand("gyul_pet_action despawn")));
            } else {
                GyulUiKit.drawPillButton(g, this.font, actX, actY, actW, 26, "✨ 이 펫 소환하기",
                        0xFF047857, 0xFF064E3B, 0xFF6EE7B7, actHov, true);
                final String t = sel.type();
                hits.add(new GyulUiKit.HitRect(actX, actY, actW, 26, () -> GyulbitGachaMod.sendServerCommand("gyul_pet_action spawn " + t)));
            }

            // 애칭 변경 버튼 (EditBox 우측)
            int renX = px + leftW - 104;
            int renY = py + panelH - 55;
            boolean renHov = mouseX >= renX && mouseX <= renX + 70 && mouseY >= renY && mouseY <= renY + 22;
            GyulUiKit.drawPillButton(g, this.font, renX, renY, 70, 22, "애칭 변경",
                    0xFF6D28D9, 0xFF4C1D95, 0xFFE9D5FF, renHov, true);
            hits.add(new GyulUiKit.HitRect(renX, renY, 70, 22, () -> {
                String val = (nameBox != null) ? nameBox.getValue().trim() : "";
                if (val.isEmpty()) {
                    showToast("변경할 펫 애칭을 입력해줘!", true);
                    return;
                }
                GyulbitGachaMod.sendServerCommand("gyul_pet_action rename " + val);
            }));
        }

        // ================= 오른쪽: 로열 벨벳 5종 펫 선택 목록 =================
        GyulUiKit.drawGlassPanel(g, rx, bodyY, rightW, bodyH, 0xD40D151B, 0xD4070C10, 0xAAFDE68A, 0xFFFDE047);
        g.centeredText(this.font, "✦ 동반자 펫 도감 (5종) ✦", rx + rightW / 2, bodyY + 12, 0xFFFDE68A);

        int rowH = (bodyH - 40) / Math.max(1, pets.size());
        for (int i = 0; i < pets.size(); i++) {
            PetEntry pe = pets.get(i);
            int cy = bodyY + 30 + i * rowH;
            int ch = rowH - 6;
            boolean isSel = pe.type().equals(selectedType);
            boolean hov = mouseX >= rx + 10 && mouseX <= rx + rightW - 10 && mouseY >= cy && mouseY <= cy + ch;
            int acc = petAccent(pe.type());
            int lift = hov ? -2 : 0;

            int topC = isSel ? 0xDD2A2010 : (pe.active() ? 0xCC0D2920 : 0xBB141A24);
            int botC = isSel ? 0xDD171008 : (pe.active() ? 0xCC071812 : 0xBB0A0E16);
            int bdr = isSel ? 0xFFFDE68A : (pe.active() ? 0xFF34D399 : (hov ? acc : 0x44475569));
            GyulUiKit.fillRoundedR(g, rx + 10, cy + lift, rightW - 20, ch, 8, topC, botC);
            GyulUiKit.drawRoundedBorderR(g, rx + 10, cy + lift, rightW - 20, ch, 8, bdr);
            GyulUiKit.drawRoundedBorderR(g, rx + 12, cy + lift + 2, rightW - 24, ch - 4, 6, GyulUiKit.withAlpha(bdr, 0x30));

            int thumb = Math.min(42, ch - 8);
            GyulUiKit.drawFullTex(g, petTex(pe.type()), rx + 16, cy + lift + (ch - thumb) / 2, thumb, thumb);

            int tx = rx + 22 + thumb;
            g.text(this.font, pe.name(), tx, cy + lift + 8, isSel ? 0xFFFDE68A : 0xFFFFFFFF, true);
            g.text(this.font, GyulUiKit.trimFit(this.font, pe.buffDesc(), rightW - thumb - 44), tx, cy + lift + 22, 0xFFCBD5E1, false);

            String tag = pe.active() ? "★ 동행 중" : (pe.unlocked() ? "✔ 보유" : GyulUiKit.fmtCardWon(pe.cost()));
            int tagCol = pe.active() ? 0xFF6EE7B7 : (pe.unlocked() ? 0xFF93C5FD : 0xFFFDE68A);
            g.text(this.font, tag, rx + rightW - 18 - this.font.width(tag), cy + lift + 8, tagCol, true);

            final String t = pe.type();
            hits.add(new GyulUiKit.HitRect(rx + 10, cy, rightW - 20, ch, () -> {
                selectedType = t;
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.25f);
            }));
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
