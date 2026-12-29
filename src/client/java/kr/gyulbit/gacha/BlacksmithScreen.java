package kr.gyulbit.gacha;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 귤빛마을 AAA RPG 대장간 · 마력 강화 UI (고퀄 모루/망치/마법진/폭발 스프라이트 + 실제 아이템 3.5배 연출)
 */
public class BlacksmithScreen extends Screen {
    public record GearEntry(
            int slot,
            String name,
            boolean canRepair,
            int curDur,
            int maxDur,
            String tierLabel,
            long cost30,
            long cost60,
            long cost100,
            boolean canEnhance,
            String enhCat,
            int enhLevel,
            int enhRate,
            int enhDownRate,
            int enhBreakRate,
            long enhCost
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_blacksmith.png");
    private static final Identifier FX_ANVIL = GyulUiKit.tex("fx_forge_anvil.png");
    private static final Identifier FX_HAMMER = GyulUiKit.tex("fx_forge_hammer.png");
    private static final Identifier FX_MAGIC = GyulUiKit.tex("fx_magic_circle.png");
    private static final Identifier FX_BLAST = GyulUiKit.tex("fx_tnt_blast.png");

    private final List<GearEntry> gearList = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private String activeTab = "repair"; // repair | enhance
    private int selectedSlot = -1;
    private int invPage = 0;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    // 진행 중 애니메이션 (수리 2.6초 / 강화 2.8초)
    private String animMode = ""; // "" | "repair" | "enhance"
    private int animSlot = -1;
    private int animRepairTier = 3;
    private long animStartMs = 0;
    private int animStrikes = 0;
    private float shakePower = 0f;

    // 결과 연출 (1=폭죽 성공, 2=폭발 실패/하락, 3=대폭발 파괴)
    private int resultFxType = 0;
    private long resultFxStartMs = 0;
    private int fireworkWave = 0;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public BlacksmithScreen(String initTab, List<GearEntry> list) {
        super(Component.literal("귤빛 RPG 대장간"));
        if ("enhance".equals(initTab)) this.activeTab = "enhance";
        if (list != null) this.gearList.addAll(list);
        ensureSelection();
    }

    public void syncInventory(List<GearEntry> list, String toast, boolean isErr, int resultCode) {
        this.gearList.clear();
        if (list != null) this.gearList.addAll(list);
        ensureSelection();

        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);

        if (resultCode == 1) {
            resultFxType = 1;
            resultFxStartMs = Util.getMillis();
            fireworkWave = 0;
            shakePower = 4.5f;
            int[] pal1 = {0xFDE047, 0x38BDF8, 0xF472B6, 0x4ADE80, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.34f, 88, pal1);
            GyulbitGachaMod.playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.9f, 1.05f);
            GyulbitGachaMod.playSound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.85f, 1.2f);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.35f);
        } else if (resultCode == 2 || resultCode == 3) {
            resultFxType = resultCode;
            resultFxStartMs = Util.getMillis();
            shakePower = (resultCode == 3) ? 15f : 10f;
            int[] blastPal = {0xEF4444, 0xF97316, 0xFACC15, 0x64748B, 0x1E293B};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.36f, resultCode == 3 ? 115 : 75, blastPal);
            GyulbitGachaMod.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.9f, resultCode == 3 ? 0.75f : 1.0f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3800L;
    }

    private List<GearEntry> getFiltered() {
        List<GearEntry> out = new ArrayList<>();
        for (GearEntry e : gearList) {
            if ("enhance".equals(activeTab)) {
                // 무기·도구·방어구 등 실제 강화 가능 장비만 표시
                if (e.canEnhance() || e.enhLevel() > 0) out.add(e);
            } else {
                if (e.canRepair() || e.maxDur() > 0) out.add(e);
            }
        }
        return out;
    }

    private void ensureSelection() {
        List<GearEntry> list = getFiltered();
        if (list.isEmpty()) {
            selectedSlot = -1;
            invPage = 0;
            return;
        }
        for (GearEntry e : list) {
            if (e.slot() == selectedSlot) return;
        }
        selectedSlot = list.get(0).slot();
        invPage = 0;
    }

    private GearEntry getSelected() {
        List<GearEntry> list = getFiltered();
        for (GearEntry e : list) {
            if (e.slot() == selectedSlot) return e;
        }
        return list.isEmpty() ? null : list.get(0);
    }

    private ItemStack getStackForSlot(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || slot < 0 || slot >= 36) return ItemStack.EMPTY;
        return mc.player.getInventory().getItem(slot);
    }

    private void startRepairAnim(int slot, int tier) {
        if (!animMode.isEmpty() || slot < 0) return;
        animMode = "repair";
        animSlot = slot;
        animRepairTier = tier;
        animStartMs = Util.getMillis();
        animStrikes = 0;
        resultFxType = 0;
        GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.1f);
    }

    private void startEnhanceAnim(int slot) {
        if (!animMode.isEmpty() || slot < 0) return;
        animMode = "enhance";
        animSlot = slot;
        animStartMs = Util.getMillis();
        animStrikes = 0;
        resultFxType = 0;
        GyulbitGachaMod.playSound(SoundEvents.BEACON_ACTIVATE, 0.7f, 1.3f);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000.0f));
        lastFrameMs = now;
        float t = (now - openMs) / 1000.0f;

        displayedMoney += (GyulbitGachaMod.playerMoney - displayedMoney) * Math.min(1.0, dt * 10.0);
        if (shakePower > 0.1f) shakePower *= Math.pow(0.03, dt);
        else shakePower = 0f;

        // 폭죽 연속 웨이브
        if (resultFxType == 1) {
            long elapsed = now - resultFxStartMs;
            if (fireworkWave == 0 && elapsed > 300) {
                fireworkWave = 1;
                int[] pal2 = {0x38BDF8, 0xA855F7, 0xFDE047, 0xFFFFFF};
                GyulUiKit.spawnBurst(particles, this.width * 0.35f, this.height * 0.27f, 60, pal2);
                GyulbitGachaMod.playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.75f, 1.25f);
            } else if (fireworkWave == 1 && elapsed > 640) {
                fireworkWave = 2;
                int[] pal3 = {0x4ADE80, 0xFB923C, 0xF472B6, 0xFEF08A};
                GyulUiKit.spawnBurst(particles, this.width * 0.65f, this.height * 0.28f, 65, pal3);
                GyulbitGachaMod.playSound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.8f, 1.35f);
            }
            if (elapsed > 2200) resultFxType = 0;
        } else if ((resultFxType == 2 || resultFxType == 3) && (now - resultFxStartMs) > 1600) {
            resultFxType = 0;
        }

        // 진행 중 애니메이션
        float animProg = 0f;
        if ("repair".equals(animMode)) {
            animProg = Math.min(1f, (now - animStartMs) / 2600f);
            int expectedStrikes = animProg >= 0.82f ? 3 : (animProg >= 0.50f ? 2 : (animProg >= 0.18f ? 1 : 0));
            if (expectedStrikes > animStrikes) {
                animStrikes = expectedStrikes;
                shakePower = 7.5f;
                int[] spark = {0xFEF08A, 0xFDE047, 0xFB923C, 0xF97316, 0xFFFFFF};
                GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.36f, 44, spark);
                GyulbitGachaMod.playSound(SoundEvents.ANVIL_USE, 0.88f, 0.95f + animStrikes * 0.12f);
            }
            if (animProg >= 1f) {
                int sl = animSlot;
                int tr = animRepairTier;
                animMode = "";
                GyulbitGachaMod.sendServerCommand("gyul_bs_repair " + sl + " " + tr);
            }
        } else if ("enhance".equals(animMode)) {
            animProg = Math.min(1f, (now - animStartMs) / 2800f);
            if ((now - animStartMs) / 95 > animStrikes) {
                animStrikes = (int) ((now - animStartMs) / 95);
                int[] magic = {0xC084FC, 0x38BDF8, 0xF472B6, 0xFDE047};
                GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.35f, 10, magic);
                if (animStrikes % 4 == 0) {
                    GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.55f, 0.95f + animProg * 0.75f);
                }
            }
            if (animProg >= 1f) {
                int sl = animSlot;
                animMode = "";
                GyulbitGachaMod.sendServerCommand("gyul_bs_enhance " + sl);
            }
        }

        hits.clear();
        int ox = shakePower > 0.2f ? (int) (Math.sin(now * 0.19) * shakePower) : 0;
        int oy = shakePower > 0.2f ? (int) (Math.cos(now * 0.23) * shakePower) : 0;

        // 1. 용광로 다크 판타지 배경
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x8A0E090C);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFB923C, 0xC084FC, 0xFDE047, 26);

        int m = Math.max(12, this.width / 34);
        int panelW = Math.min(780, this.width - m * 2);
        int panelH = Math.min(448, this.height - 52);
        int px = (this.width - panelW) / 2 + ox;
        int py = (this.height - panelH) / 2 + 12 + oy;

        // 2. 상단 헤더 바
        boolean isEnh = "enhance".equals(activeTab);
        int hdrAccent = isEnh ? 0xFFA855F7 : 0xFFF97316;
        GyulUiKit.drawGlassPanel(g, px, py - 38, panelW, 32, 0xDD1A1118, 0xDD110B10, hdrAccent, hdrAccent);
        g.text(this.font, "⚒ 귤빛마을 RPG 대장간 · 마력 강화소", px + 14, py - 26, 0xFFFDE68A, true);

        String moneyStr = "보유 소지금: " + GyulUiKit.fmtWon((long) Math.round(displayedMoney));
        int mw = this.font.width(moneyStr);
        GyulUiKit.fillRoundedR(g, px + panelW - mw - 60, py - 32, mw + 16, 20, 10, 0xBB140B10, 0xBB0B0609);
        GyulUiKit.drawRoundedBorderR(g, px + panelW - mw - 60, py - 32, mw + 16, 20, 10, hdrAccent);
        g.text(this.font, moneyStr, px + panelW - mw - 52, py - 26, 0xFFFDE047, true);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py - 32 && mouseY <= py - 12;
        GyulUiKit.drawPillButton(g, this.font, closeX, py - 32, 24, 20, "✕", 0xFF991B1B, 0xFF7F1D1D, 0xFFEF4444, closeHov, animMode.isEmpty());
        if (animMode.isEmpty()) hits.add(new GyulUiKit.HitRect(closeX, py - 32, 24, 20, this::onClose));

        // 3. 상단 2개 탭
        int tabY = py + 2;
        int tabW = (panelW - 12) / 2;
        boolean hRep = mouseX >= px && mouseX <= px + tabW && mouseY >= tabY && mouseY <= tabY + 26;
        boolean hEnh = mouseX >= px + tabW + 12 && mouseX <= px + panelW && mouseY >= tabY && mouseY <= tabY + 26;
        GyulUiKit.drawTabPill(g, this.font, px, tabY, tabW, 26, "🔨 대장간 장비 수리", 0xF97316, !isEnh, hRep);
        GyulUiKit.drawTabPill(g, this.font, px + tabW + 12, tabY, tabW, 26, "⚡ 마력 장비 강화", 0xA855F7, isEnh, hEnh);
        if (animMode.isEmpty()) {
            hits.add(new GyulUiKit.HitRect(px, tabY, tabW, 26, () -> {
                activeTab = "repair";
                ensureSelection();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
            }));
            hits.add(new GyulUiKit.HitRect(px + tabW + 12, tabY, tabW, 26, () -> {
                activeTab = "enhance";
                ensureSelection();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.25f);
            }));
        }

        // 4. 메인 스테이지 패널 + 하단 인벤토리 선택 바
        int stageY = py + 34;
        int invBarH = 92;
        int stageH = panelH - 34 - invBarH - 8;
        GyulUiKit.drawGlassPanel(g, px, stageY, panelW, stageH, 0xD8150D14, 0xD80C070B, hdrAccent, hdrAccent);

        GearEntry sel = getSelected();
        int centerX = px + panelW / 2;
        int centerY = stageY + 76;

        // 5. AAA RPG 중앙 스테이지 연출
        drawCenterStage(g, sel, centerX, centerY, t, animProg, now);

        if (sel != null) {
            g.centeredText(this.font, "✦ " + sel.name() + " ✦", centerX, stageY + 136, 0xFFFDE68A);

            if (!animMode.isEmpty()) {
                int barW = Math.min(460, panelW - 80);
                int barX = centerX - barW / 2;
                int barY = stageY + 180;
                String msg = "repair".equals(animMode)
                        ? "🔨 모루 위에서 망치로 장비를 벼리는 중... (" + animStrikes + "/3 깡!)"
                        : "⚡ 고대 마법진의 마력을 장비에 주입하는 중...";
                g.centeredText(this.font, msg, centerX, stageY + 160, "repair".equals(animMode) ? 0xFFFDBA74 : 0xFFE879F9);
                GyulUiKit.drawProgressBar(g, barX, barY, barW, 14, animProg,
                        "repair".equals(animMode) ? 0xFFF97316 : 0xFFA855F7, 0xFFFDE047, 0xAA0B070C);
                g.centeredText(this.font, (int) (animProg * 100) + "%", centerX, barY + 3, 0xFFFFFFFF);
            } else if (!isEnh) {
                String durLine = sel.maxDur() > 0
                        ? "등급: " + sel.tierLabel() + "  |  내구도: " + sel.curDur() + " / " + sel.maxDur()
                        : "수리할 수 없는 장비입니다";
                g.centeredText(this.font, durLine, centerX, stageY + 150, 0xFFE2E8F0);
                if (sel.maxDur() > 0) {
                    float dRatio = Math.min(1f, (float) sel.curDur() / (float) sel.maxDur());
                    GyulUiKit.drawProgressBar(g, centerX - 160, stageY + 166, 320, 8, dRatio, 0xFFEF4444, 0xFF4ADE80, 0xAA0B070C);
                }

                int bw = 164;
                int gap = 12;
                int startX = centerX - (bw * 3 + gap * 2) / 2;
                int by = stageY + 190;
                String[] lbls = {
                        "30% 수리 (" + GyulUiKit.fmtCardWon(sel.cost30()) + ")",
                        "60% 수리 (" + GyulUiKit.fmtCardWon(sel.cost60()) + ")",
                        "100% 완수리 (" + GyulUiKit.fmtCardWon(sel.cost100()) + ")"
                };
                int[] topCols = {0xFF047857, 0xFFD97706, 0xFFEA580C};
                int[] botCols = {0xFF065F46, 0xFFB45309, 0xFFC2410C};
                int[] brdCols = {0xFF34D399, 0xFFFBBF24, 0xFFFB923C};
                for (int i = 0; i < 3; i++) {
                    int bx = startX + i * (bw + gap);
                    boolean hv = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + 32;
                    GyulUiKit.drawPillButton(g, this.font, bx, by, bw, 32, lbls[i], topCols[i], botCols[i], brdCols[i], hv, sel.canRepair());
                    if (sel.canRepair()) {
                        final int tier = i + 1;
                        final int sl = sel.slot();
                        hits.add(new GyulUiKit.HitRect(bx, by, bw, 32, () -> startRepairAnim(sl, tier)));
                    }
                }
            } else {
                String catLine = "분류: " + sel.enhCat() + "  |  현재 강화: +" + sel.enhLevel()
                        + (sel.enhLevel() < 10 ? " → +" + (sel.enhLevel() + 1) : " (최대 강화)");
                g.centeredText(this.font, catLine, centerX, stageY + 150, 0xFFE879F9);

                String rateLine = "성공 " + sel.enhRate() + "%  |  하락 " + sel.enhDownRate()
                        + "%  |  파괴 " + sel.enhBreakRate() + "%  |  비용 " + GyulUiKit.fmtWon(sel.enhCost());
                int rateCol = sel.enhBreakRate() > 0 ? 0xFFFCA5A5 : 0xFF86EFAC;
                g.centeredText(this.font, rateLine, centerX, stageY + 166, rateCol);

                int bw = 290;
                int bx = centerX - bw / 2;
                int by = stageY + 190;
                String btnLbl = sel.canEnhance()
                        ? "⚡ +" + (sel.enhLevel() + 1) + " 마력 강화 도전 (" + GyulUiKit.fmtCardWon(sel.enhCost()) + ")"
                        : (sel.enhLevel() >= 10 ? "✦ 최대 강화(+10) 달성 ✦" : "강화 불가능한 장비");
                boolean hv = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + 34;
                GyulUiKit.drawPillButton(g, this.font, bx, by, bw, 34, btnLbl, 0xFF7E22CE, 0xFF581C87, 0xFFC084FC, hv, sel.canEnhance());
                if (sel.canEnhance()) {
                    final int sl = sel.slot();
                    hits.add(new GyulUiKit.HitRect(bx, by, bw, 34, () -> startEnhanceAnim(sl)));
                }
            }
        } else {
            g.centeredText(this.font, isEnh ? "인벤토리에 강화 가능한 무기·도구·방어구가 없습니다." : "인벤토리에 수리 가능한 장비가 없습니다.",
                    centerX, stageY + 148, 0xFF94A3B8);
            g.centeredText(this.font, "검·곡괭이·도끼·삽·갑옷·활 등을 인벤토리에 넣고 다시 열어주세요!",
                    centerX, stageY + 166, 0xFFFDE68A);
        }

        // 6. 하단 인벤토리 가능 장비 선택 바
        int invY = stageY + stageH + 8;
        GyulUiKit.drawGlassPanel(g, px, invY, panelW, invBarH, 0xD2120B12, 0xD209060A, 0x88FBBF24, 0xFFFBBF24);
        List<GearEntry> filtered = getFiltered();
        g.text(this.font, isEnh ? "🎒 인벤토리 강화 가능 장비 (" + filtered.size() + "개) — 클릭해서 선택"
                : "🎒 인벤토리 수리 가능 장비 (" + filtered.size() + "개) — 클릭해서 선택", px + 14, invY + 8, 0xFFFDE68A, true);

        int slotSz = 42;
        int slotGap = 8;
        int maxSlots = Math.max(1, (panelW - 110) / (slotSz + slotGap));
        int totalPages = Math.max(1, (filtered.size() + maxSlots - 1) / maxSlots);
        if (invPage >= totalPages) invPage = totalPages - 1;
        if (invPage < 0) invPage = 0;

        int rowY = invY + 26;
        int startIdx = invPage * maxSlots;
        int endIdx = Math.min(filtered.size(), startIdx + maxSlots);
        int rowX = px + 48;

        for (int i = startIdx; i < endIdx; i++) {
            GearEntry ge = filtered.get(i);
            int idx = i - startIdx;
            int sx = rowX + idx * (slotSz + slotGap);
            boolean isSel = (ge.slot() == selectedSlot);
            boolean hv = mouseX >= sx && mouseX <= sx + slotSz && mouseY >= rowY && mouseY <= rowY + slotSz;

            GyulUiKit.fillRoundedR(g, sx, rowY, slotSz, slotSz, 9,
                    isSel ? 0xDD3B1D4E : (hv ? 0xCC26162E : 0xAA140D17),
                    isSel ? 0xDD241030 : (hv ? 0xCC180E1F : 0xAA0C070E));
            GyulUiKit.drawRoundedBorderR(g, sx, rowY, slotSz, slotSz, 9,
                    isSel ? 0xFFFACC15 : (hv ? hdrAccent : 0x55FFFFFF));

            ItemStack st = getStackForSlot(ge.slot());
            if (!st.isEmpty()) {
                g.pose().pushMatrix();
                g.pose().translate(sx + 9f, rowY + 6f);
                g.pose().scale(1.5f, 1.5f);
                g.item(st, 0, 0);
                g.pose().popMatrix();
            }

            String mini = isEnh ? ("+" + ge.enhLevel()) : (ge.maxDur() > 0 ? ((ge.curDur() * 100 / Math.max(1, ge.maxDur())) + "%") : "");
            if (!mini.isEmpty()) {
                g.centeredText(this.font, mini, sx + slotSz / 2, rowY + slotSz - 10, isSel ? 0xFFFDE047 : 0xFFCBD5E1);
            }

            if (animMode.isEmpty()) {
                final int sl = ge.slot();
                hits.add(new GyulUiKit.HitRect(sx, rowY, slotSz, slotSz, () -> {
                    selectedSlot = sl;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.3f);
                }));
            }
        }

        boolean pHov = mouseX >= px + 10 && mouseX <= px + 38 && mouseY >= rowY + 8 && mouseY <= rowY + 34;
        boolean nHov = mouseX >= px + panelW - 38 && mouseX <= px + panelW - 10 && mouseY >= rowY + 8 && mouseY <= rowY + 34;
        GyulUiKit.drawPillButton(g, this.font, px + 10, rowY + 8, 28, 26, "◀", 0xFF1F2937, 0xFF111827, 0xFF64748B, pHov, invPage > 0);
        GyulUiKit.drawPillButton(g, this.font, px + panelW - 38, rowY + 8, 28, 26, "▶", 0xFF1F2937, 0xFF111827, 0xFF64748B, nHov, invPage < totalPages - 1);
        if (invPage > 0) hits.add(new GyulUiKit.HitRect(px + 10, rowY + 8, 28, 26, () -> invPage--));
        if (invPage < totalPages - 1) hits.add(new GyulUiKit.HitRect(px + panelW - 38, rowY + 8, 28, 26, () -> invPage++));

        if (sel != null) {
            g.centeredText(this.font, "선택됨: " + sel.name() + " (슬롯 #" + (sel.slot() + 1) + ")", centerX, invY + invBarH - 14, 0xFF94A3B8);
        }

        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawCenterStage(GuiGraphicsExtractor g, GearEntry sel, int cx, int cy, float t, float animProg, long now) {
        boolean isEnh = "enhance".equals(activeTab);

        // 1) 실패/파괴 시 고퀄 RPG 화염 폭발 스프라이트 연출!
        if (resultFxType == 2 || resultFxType == 3) {
            float fx = Math.min(1f, (now - resultFxStartMs) / 1400f);
            float scale = 0.55f + fx * (resultFxType == 3 ? 1.55f : 1.15f);
            int sz = (int) (136 * scale);
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate(fx * 0.45f);
            GyulUiKit.drawFullTex(g, FX_BLAST, -sz / 2, -sz / 2, sz, sz);
            g.pose().popMatrix();
            g.centeredText(this.font, resultFxType == 3 ? "💥 펑!! 장비 파괴!!" : "💥 펑!! 강화 실패!", cx, cy - 4, 0xFFFFFFFF);
            return;
        }

        // 2) 강화 탭: AAA RPG 회전 마법진 + 마력 광채
        if (isEnh || "enhance".equals(animMode)) {
            float speed = "enhance".equals(animMode) ? (0.8f + animProg * 5.2f) : 0.45f;
            float scale = "enhance".equals(animMode) ? (1.0f + animProg * 0.25f) : (0.96f + 0.04f * (float) Math.sin(t * 2.2f));
            int msz = (int) (142 * scale);

            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate(t * speed);
            GyulUiKit.drawFullTex(g, FX_MAGIC, -msz / 2, -msz / 2, msz, msz);
            g.pose().popMatrix();

            // 실제 선택된 아이템 3.5배 중앙 부유
            ItemStack stack = (sel != null) ? getStackForSlot(sel.slot()) : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
                float isc = 3.5f;
                float bob = (float) Math.sin(t * ("enhance".equals(animMode) ? 12f : 2.6f)) * ("enhance".equals(animMode) ? 3.5f : 2.0f);
                g.pose().pushMatrix();
                g.pose().translate(cx - 8f * isc, cy - 8f * isc + bob);
                g.pose().scale(isc, isc);
                g.item(stack, 0, 0);
                g.pose().popMatrix();
            }
            return;
        }

        // 3) 수리 탭: 실제 고퀄 모루 위에 장비가 올라가 있고, 고퀄 대장장이 망치가 깡! 깡! 깡! 내리침!
        // 3-a) 하단 용광로 불빛 + 고퀄 모루 스프라이트
        GyulUiKit.fillEllipseHalo(g, cx, cy + 28, 66, 20, 0x55F97316);
        GyulUiKit.drawFullTex(g, FX_ANVIL, cx - 58, cy - 16, 116, 92);

        // 3-b) 모루 상판 위에 실제 선택된 장비 3.2배로 올려놓기!
        ItemStack stack = (sel != null) ? getStackForSlot(sel.slot()) : ItemStack.EMPTY;
        if (!stack.isEmpty()) {
            float isc = 3.2f;
            float hitSquash = 0f;
            if ("repair".equals(animMode)) {
                float sp = (animProg * 3f) % 1f;
                if (sp >= 0.68f && sp <= 0.84f) hitSquash = 3.5f;
            }
            g.pose().pushMatrix();
            g.pose().translate(cx - 8f * isc, cy - 30f - 8f * isc + hitSquash);
            g.pose().scale(isc, isc);
            g.item(stack, 0, 0);
            g.pose().popMatrix();
        }

        // 3-c) 수리 중 고퀄 대장장이 망치 스윙 내려치기 애니메이션!
        if ("repair".equals(animMode)) {
            float sp = (animProg * 3f) % 1f;
            float angleDeg;
            if (sp < 0.50f) {
                // 힘껏 들어올림
                angleDeg = 48f * (sp / 0.50f);
            } else if (sp < 0.74f) {
                // 빠르게 강타!
                float p = (sp - 0.50f) / 0.24f;
                angleDeg = 48f - 106f * p * p;
            } else {
                // 타격 반동
                float p = (sp - 0.74f) / 0.26f;
                angleDeg = -58f * (1f - p);
            }
            g.pose().pushMatrix();
            g.pose().translate(cx + 46f, cy - 10f);
            g.pose().rotate((float) Math.toRadians(angleDeg));
            GyulUiKit.drawFullTex(g, FX_HAMMER, -62, -62, 86, 86);
            g.pose().popMatrix();
        }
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

    @Override
    public void onClose() {
        if (GyulbitGachaMod.activeBlacksmithScreen == this) {
            GyulbitGachaMod.activeBlacksmithScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
