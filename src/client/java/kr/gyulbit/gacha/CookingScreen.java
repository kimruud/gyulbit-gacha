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
 * 귤빛마을 특제 요리 UI (아늑한 힐링 시골 주방 테마 · 60fps 5초 5-4-3-2-1 요리 애니메이션)
 */
public class CookingScreen extends Screen {
    public record RecipeEntry(
            int id,
            String name,
            String effect,
            String ingredients,
            boolean canCraft
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_cooking.png");
    private static final Identifier ICON_CAULDRON = GyulUiKit.tex("icon_p2_cauldron.png");
    private static final Identifier ICON_COOK_BADGE = GyulUiKit.tex("icon_skill_cook.png");

    private final List<RecipeEntry> recipes = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private int selectedId = 1;
    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;

    // 5초 (5000ms) 실시간 요리 애니메이션 상태
    private boolean cooking = false;
    private int cookingRecipeId = -1;
    private String cookingRecipeName = "";
    private long cookStartMs = 0;
    private int lastCountdownSec = 6;
    private long lastSteamMs = 0;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public CookingScreen(List<RecipeEntry> list) {
        super(Component.literal("귤빛 특제 요리"));
        if (list != null) this.recipes.addAll(list);
        if (!this.recipes.isEmpty()) this.selectedId = this.recipes.get(0).id();
    }

    public void syncRecipes(List<RecipeEntry> list, String toast, boolean isErr, boolean celebrate) {
        if (list != null && !list.isEmpty()) {
            this.recipes.clear();
            this.recipes.addAll(list);
        }
        if (toast != null && !toast.isEmpty()) {
            showToast(toast, isErr);
        }
        if (celebrate) {
            int[] pal = {0xFDE047, 0xFB923C, 0xF97316, 0xFEF08A, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.68f, this.height * 0.44f, 68, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.35f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 2800;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        if (GyulbitGachaMod.activeCookingScreen == this) {
            GyulbitGachaMod.activeCookingScreen = null;
        }
    }

    private RecipeEntry getSelected() {
        for (RecipeEntry r : recipes) {
            if (r.id() == selectedId) return r;
        }
        return recipes.isEmpty() ? null : recipes.get(0);
    }

    private void startCooking(RecipeEntry r) {
        if (cooking || r == null || !r.canCraft()) return;
        cooking = true;
        cookingRecipeId = r.id();
        cookingRecipeName = r.name();
        cookStartMs = Util.getMillis();
        lastCountdownSec = 6;
        lastSteamMs = cookStartMs;
        GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.65f, 1.15f);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x55180E08, 0xAA0E0906);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFB923C, 0xFDE047, 0xFDBA74, 34);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        float openProg = GyulUiKit.easeOutCubic((now - openMs) / 240f);
        int yOff = (int) ((1f - openProg) * 12f);

        int frameW = Math.min(this.width - 20, 536);
        int frameH = Math.min(this.height - 16, 316);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2 + yOff;

        // 5초 카운트다운 요리 애니메이션 업데이트
        float cookProg = 0f;
        int secLeft = 0;
        if (cooking) {
            long elapsed = now - cookStartMs;
            cookProg = Math.min(1f, elapsed / 5000f);
            secLeft = Math.max(1, (int) Math.ceil((5000L - elapsed) / 1000.0));
            if (secLeft < lastCountdownSec && elapsed < 5000L) {
                lastCountdownSec = secLeft;
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.55f, 1.0f + (5 - secLeft) * 0.12f);
                int[] sparks = {0xFB923C, 0xFDE047, 0xF97316, 0xFFFFFF};
                GyulUiKit.spawnBurst(particles, fx + frameW * 0.72f, fy + frameH * 0.44f, 16, sparks);
            }
            if (now - lastSteamMs > 120) {
                lastSteamMs = now;
                int[] steam = {0xFEF3C7, 0xFDBA74, 0xFDE68A};
                GyulUiKit.spawnBurst(particles, fx + frameW * 0.72f, fy + frameH * 0.40f, 4, steam);
            }
            if (elapsed >= 5000L) {
                cooking = false;
                int doneId = cookingRecipeId;
                cookingRecipeId = -1;
                GyulbitGachaMod.sendServerCommand("gyul_cook_craft " + doneId);
            }
        }

        // 메인 따뜻한 우드·앰버 글래스 프레임
        GyulUiKit.drawGlassPanel(g, fx, fy, frameW, frameH, 0xEA261910, 0xF2160F0A, 0xDDF59E0B, 0xFFFB923C);

        // 헤더
        GyulUiKit.drawFullTex(g, ICON_COOK_BADGE, fx + 12, fy + 7, 22, 22);
        g.text(this.font, "§6§l🍳 §f§l귤빛마을 특제 요리 공방", fx + 38, fy + 9, 0xFFFFFFFF, true);
        g.text(this.font, "§e신선한 재료로 5초간 정성껏 조리해 강력한 버프 요리를 만드세요!", fx + 38, fy + 21, 0xFFFDE68A, false);

        int closeX = fx + frameW - 26;
        int closeY = fy + 9;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 18 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 18, 18, "✕", 0xDD991B1B, 0xDD5B1010, 0xFFFCA5A5, closeHov, !cooking);
        if (!cooking) hits.add(new GyulUiKit.HitRect(closeX, closeY, 18, 18, this::onClose));

        int bodyY = fy + 36;
        int bodyH = frameH - 46;
        int leftW = (int) (frameW * 0.48);
        int leftX = fx + 12;
        int rightX = leftX + leftW + 8;
        int rightW = frameW - 24 - leftW - 8;

        GyulUiKit.drawGlassPanel(g, leftX, bodyY, leftW, bodyH, 0xAA1A120C, 0xCC120C08, 0x66F59E0B, 0);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xBB21160F, 0xDD140D09, 0x99FB923C, 0xFFFDE047);

        // 좌측 레시피 8종 리스트
        int cardH = 30;
        int cardGap = 3;
        for (int i = 0; i < recipes.size() && i < 8; i++) {
            RecipeEntry r = recipes.get(i);
            int cx = leftX + 6;
            int cy = bodyY + 6 + i * (cardH + cardGap);
            int cw = leftW - 12;
            boolean sel = r.id() == selectedId;
            boolean hov = !cooking && mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + cardH;

            int cTop = sel ? 0xDD542D12 : (hov ? 0xCC3B2313 : 0xAA241810);
            int cBot = sel ? 0xEE331A0A : (hov ? 0xCC28180D : 0xBB19110B);
            int cBdr = sel ? 0xFFFDE047 : (r.canCraft() ? 0x9922C55E : 0x5578716C);

            GyulUiKit.fillRoundedR(g, cx, cy, cw, cardH, 7, cTop, cBot);
            GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, cardH, 7, cBdr);

            GyulUiKit.fillEllipseHalo(g, cx + 16, cy + cardH / 2, 11, 11, sel ? 0x55FB923C : 0x3378716C);
            GyulUiKit.drawFullTex(g, ICON_CAULDRON, cx + 6, cy + 5, 20, 20);

            String statusBadge = r.canCraft() ? "§a✔ 가능" : "§c✖ 부족";
            int bw = this.font.width(statusBadge);
            g.text(this.font, GyulUiKit.trimFit(this.font, "§f§l" + r.name(), cw - 40 - bw), cx + 32, cy + 5, 0xFFFFFFFF, true);
            g.text(this.font, statusBadge, cx + cw - bw - 7, cy + 5, 0xFFFFFFFF, false);
            g.text(this.font, GyulUiKit.trimFit(this.font, "§e" + r.effect(), cw - 40), cx + 32, cy + 17, 0xFFFDE68A, false);

            if (!cooking) {
                hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> {
                    selectedId = r.id();
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.5f, 1.3f);
                }));
            }
        }

        // 우측 조리대 / 5초 요리 애니메이션 영역
        int centerX = rightX + rightW / 2;
        if (cooking) {
            // 5초 카운트다운 요리 애니메이션 화면
            int potY = bodyY + 62;
            int pulse = (int) (Math.sin((now - cookStartMs) / 90.0) * 4.0);
            GyulUiKit.fillEllipseHalo(g, centerX, potY, 46 + pulse, 36 + pulse / 2, 0x44FB923C);
            GyulUiKit.fillEllipseHalo(g, centerX, potY, 32, 26, 0x55FDE047);
            GyulUiKit.drawFullTex(g, ICON_CAULDRON, centerX - 30, potY - 30, 60, 60);

            g.centeredText(this.font, "§6§l🔥 " + cookingRecipeName + " 조리 중...", centerX, bodyY + 14, 0xFFFFFFFF);

            // 큰 카운트다운 뱃지 (5 · 4 · 3 · 2 · 1)
            GyulUiKit.fillRoundedR(g, centerX - 42, bodyY + 106, 84, 34, 12, 0xDD7C2D12, 0xEE431407);
            GyulUiKit.drawRoundedBorderR(g, centerX - 42, bodyY + 106, 84, 34, 12, 0xFFFDE047);
            g.centeredText(this.font, "§e§l" + secLeft + "초", centerX, bodyY + 114, 0xFFFFFFFF);
            String stepLabel = switch (secLeft) {
                case 5 -> "§f재료 손질 중...";
                case 4 -> "§f강한 불로 볶는 중...";
                case 3 -> "§f특제 양념 투입!";
                case 2 -> "§f깊은 풍미 숙성 중...";
                default -> "§a마무리 플레이팅!";
            };
            g.centeredText(this.font, stepLabel, centerX, bodyY + 127, 0xFFFDE68A);

            // 60fps 매끄러운 요리 진행 게이지
            int barX = rightX + 18;
            int barW = rightW - 36;
            int barY = bodyY + 154;
            GyulUiKit.drawProgressBar(g, barX, barY, barW, 14, cookProg, 0xFFFB923C, 0xFFFDE047, 0xCC1E140E);
            g.centeredText(this.font, "§f§l" + (int) (cookProg * 100) + "%", centerX, barY + 3, 0xFFFFFFFF);

            g.centeredText(this.font, "§7잠시만 기다리면 따끈한 요리가 완성됩니다!", centerX, bodyY + 178, 0xFFCBD5E1);
        } else {
            RecipeEntry sel = getSelected();
            if (sel != null) {
                int showCy = bodyY + 42;
                GyulUiKit.fillEllipseHalo(g, centerX, showCy, 36, 28, 0x38FB923C);
                GyulUiKit.fillEllipseHalo(g, centerX, showCy + 20, 30, 6, 0x66F59E0B);
                GyulUiKit.drawFullTex(g, ICON_CAULDRON, centerX - 26, showCy - 26, 52, 52);

                g.centeredText(this.font, "§6§l✦ " + sel.name(), centerX, bodyY + 76, 0xFFFFFFFF);
                g.centeredText(this.font, GyulUiKit.trimFit(this.font, "§e효과: " + sel.effect(), rightW - 18), centerX, bodyY + 90, 0xFFFDE68A);

                // 필요 재료 카드
                int ingY = bodyY + 106;
                int ingH = 92;
                GyulUiKit.fillRoundedR(g, rightX + 12, ingY, rightW - 24, ingH, 8, 0xBB251910, 0xCC160F0A);
                GyulUiKit.drawRoundedBorderR(g, rightX + 12, ingY, rightW - 24, ingH, 8, 0x66FBBF24);
                g.text(this.font, "§6§l[필요 재료 현황]", rightX + 20, ingY + 8, 0xFFFDE047, false);

                String[] lines = sel.ingredients().split(";;");
                for (int i = 0; i < lines.length && i < 4; i++) {
                    g.text(this.font, GyulUiKit.trimFit(this.font, lines[i], rightW - 40), rightX + 20, ingY + 23 + i * 16, 0xFFFFFFFF, false);
                }

                // 요리 시작 버튼
                int btnY = bodyY + bodyH - 36;
                boolean can = sel.canCraft();
                boolean btnH = mouseX >= rightX + 16 && mouseX <= rightX + rightW - 16 && mouseY >= btnY && mouseY <= btnY + 24;
                String btnTxt = can ? "🔥 특제 요리 시작 (5초)" : "✖ 재료가 부족합니다";
                GyulUiKit.drawPillButton(g, this.font, rightX + 16, btnY, rightW - 32, 24, btnTxt, 0xEEEA580C, 0xEE9A3412, 0xFFFDE047, btnH, can);
                if (can) {
                    hits.add(new GyulUiKit.HitRect(rightX + 16, btnY, rightW - 32, 24, () -> startCooking(sel)));
                }
            }
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x();
        double my = event.y();
        for (int i = hits.size() - 1; i >= 0; i--) {
            GyulUiKit.HitRect r = hits.get(i);
            if (r.contains(mx, my)) {
                r.action().run();
                return true;
            }
        }
        return false;
    }
}
