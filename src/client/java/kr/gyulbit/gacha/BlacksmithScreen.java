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
 * 귤빛마을 RPG 대장간 · 마력 강화 UI (인벤토리 자동 필터 선택 + 실제 아이템 3.5배 연출 + 망치질/마법오오라/폭죽/TNT폭발)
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
    private static final Identifier ICON_ANVIL = GyulUiKit.tex("icon_p2_anvil.png");
    private static final Identifier ICON_CRYSTAL = GyulUiKit.tex("icon_p2_crystal.png");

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

    // 결과 연출 (폭죽 / TNT 폭발)
    private int resultFxType = 0; // 0=none, 1=firework(success), 2=tnt_fail, 3=tnt_break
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
            // 성공: 폭죽 대폭발 연출!
            resultFxType = 1;
            resultFxStartMs = Util.getMillis();
            fireworkWave = 0;
            shakePower = 4f;
            int[] pal1 = {0xFDE047, 0x38BDF8, 0xF472B6, 0x4ADE80, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.34f, 80, pal1);
            GyulbitGachaMod.playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.9f, 1.05f);
            GyulbitGachaMod.playSound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.85f, 1.2f);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.35f);
        } else if (resultCode == 2 || resultCode == 3) {
            // 실패/하락/파괴: TNT 폭발 연출!
            resultFxType = resultCode;
            resultFxStartMs = Util.getMillis();
            shakePower = (resultCode == 3) ? 14f : 9f;
            int[] tntPal = {0xEF4444, 0xF97316, 0xFACC15, 0x475569, 0x1E293B};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.36f, resultCode == 3 ? 110 : 70, tntPal);
            GyulbitGachaMod.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.85f, resultCode == 3 ? 0.75f : 1.0f);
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
                if (e.canEnhance() || !"-".equals(e.enhCat())) out.add(e);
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

        // 폭죽 연속 웨이브 연출
        if (resultFxType == 1) {
            long elapsed = now - resultFxStartMs;
            if (fireworkWave == 0 && elapsed > 320) {
                fireworkWave = 1;
                int[] pal2 = {0x38BDF8, 0xA855F7, 0xFDE047, 0xFFFFFF};
                GyulUiKit.spawnBurst(particles, this.width * 0.36f, this.height * 0.28f, 55, pal2);
                GyulbitGachaMod.playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.75f, 1.25f);
            } else if (fireworkWave == 1 && elapsed > 680) {
                fireworkWave = 2;
                int[] pal3 = {0x4ADE80, 0xFB923C, 0xF472B6, 0xFEF08A};
                GyulUiKit.spawnBurst(particles, this.width * 0.64f, this.height * 0.29f, 60, pal3);
                GyulbitGachaMod.playSound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.8f, 1.35f);
            }
            if (elapsed > 2200) resultFxType = 0;
        } else if ((resultFxType == 2 || resultFxType == 3) && (now - resultFxStartMs) > 1600) {
            resultFxType = 0;
        }

        // 진행 중 애니메이션 업데이트
        float animProg = 0f;
        if ("repair".equals(animMode)) {
            animProg = Math.min(1f, (now - animStartMs) / 2600f);
            int expectedStrikes = animProg >= 0.82f ? 3 : (animProg >= 0.50f ? 2 : (animProg >= 0.18f ? 1 : 0));
            if (expectedStrikes > animStrikes) {
                animStrikes = expectedStrikes;
                shakePower = 6.5f;
                int[] spark = {0xFDE047, 0xFB923C, 0xF97316, 0xFFFFFF};
                GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.37f, 36, spark);
                GyulbitGachaMod.playSound(SoundEvents.ANVIL_USE, 0.85f, 0.95f + animStrikes * 0.12f);
            }
            if (animProg >= 1f) {
                int sl = animSlot;
                int tr = animRepairTier;
                animMode = "";
                GyulbitGachaMod.sendServerCommand("gyul_bs_repair " + sl + " " + tr);
            }
        } else if ("enhance".equals(animMode)) {
            animProg = Math.min(1f, (now - animStartMs) / 2800f);
            if ((now - animStartMs) / 110 > animStrikes) {
                animStrikes = (int) ((now - animStartMs) / 110);
                int[] magic = {0xC084FC, 0x38BDF8, 0xF472B6, 0xFDE047};
                GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.36f, 9, magic);
                if (animStrikes % 4 == 0) {
                    GyulbitGachaMod.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.55f, 0.95f + animProg * 0.7f);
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

        // 4. 메인 스테이지 패널 (상단 72%) + 하단 인벤토리 선택 바 (하단 28%)
        int stageY = py + 34;
        int invBarH = 92;
        int stageH = panelH - 34 - invBarH - 8;
        GyulUiKit.drawGlassPanel(g, px, stageY, panelW, stageH, 0xD8150D14, 0xD80C070B, hdrAccent, hdrAccent);

        GearEntry sel = getSelected();
        int centerX = px + panelW / 2;
        int centerY = stageY + 76;

        // 5. 중앙 실제 장비 + 마법 오오라 / 망치질 / TNT 폭발 연출
        drawCenterStage(g, sel, centerX, centerY, t, animProg, now);

        if (sel != null) {
            g.centeredText(this.font, "✦ " + sel.name() + " ✦", centerX, stageY + 132, 0xFFFDE68A);

            if (!animMode.isEmpty()) {
                int barW = Math.min(460, panelW - 80);
                int barX = centerX - barW / 2;
                int barY = stageY + 178;
                String msg = "repair".equals(animMode)
                        ? "🔨 모루 위에서 망치로 장비를 벼리는 중... (" + animStrikes + "/3 깡!)"
                        : "⚡ 고대 마력 오오라를 장비에 주입하는 중...";
                g.centeredText(this.font, msg, centerX, stageY + 158, "repair".equals(animMode) ? 0xFFFDBA74 : 0xFFE879F9);
                GyulUiKit.drawProgressBar(g, barX, barY, barW, 14, animProg,
                        "repair".equals(animMode) ? 0xFFF97316 : 0xFFA855F7, 0xFFFDE047, 0xAA0B070C);
                g.centeredText(this.font, (int) (animProg * 100) + "%", centerX, barY + 3, 0xFFFFFFFF);
            } else if (!isEnh) {
                // 수리 정보 & 3단계 버튼
                String durLine = sel.maxDur() > 0
                        ? "등급: " + sel.tierLabel() + "  |  내구도: " + sel.curDur() + " / " + sel.maxDur()
                        : "수리할 수 없는 장비입니다";
                g.centeredText(this.font, durLine, centerX, stageY + 148, 0xFFE2E8F0);
                if (sel.maxDur() > 0) {
                    float dRatio = Math.min(1f, (float) sel.curDur() / (float) sel.maxDur());
                    GyulUiKit.drawProgressBar(g, centerX - 160, stageY + 164, 320, 8, dRatio, 0xFFEF4444, 0xFF4ADE80, 0xAA0B070C);
                }

                int bw = 164;
                int gap = 12;
                int startX = centerX - (bw * 3 + gap * 2) / 2;
                int by = stageY + 188;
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
                // 강화 정보 (성공/하락/파괴 확률) & 도전 버튼
                String catLine = "분류: " + sel.enhCat() + "  |  현재 강화: +" + sel.enhLevel()
                        + (sel.enhLevel() < 10 ? " → +" + (sel.enhLevel() + 1) : " (최대 강화)");
                g.centeredText(this.font, catLine, centerX, stageY + 148, 0xFFE879F9);

                String rateLine = "성공 " + sel.enhRate() + "%  |  하락 " + sel.enhDownRate()
                        + "%  |  파괴 " + sel.enhBreakRate() + "%  |  비용 " + GyulUiKit.fmtWon(sel.enhCost());
                int rateCol = sel.enhBreakRate() > 0 ? 0xFFFCA5A5 : 0xFF86EFAC;
                g.centeredText(this.font, rateLine, centerX, stageY + 164, rateCol);

                int bw = 290;
                int bx = centerX - bw / 2;
                int by = stageY + 188;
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
            g.centeredText(this.font, isEnh ? "인벤토리에 강화 가능한 장비가 없습니다." : "인벤토리에 수리 가능한 장비가 없습니다.",
                    centerX, stageY + 146, 0xFF94A3B8);
            g.centeredText(this.font, "검·곡괭이·도끼·삽·갑옷·활 등을 인벤토리에 넣고 다시 열어주세요!",
                    centerX, stageY + 164, 0xFFFDE68A);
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

            // 실제 인벤토리 아이템 아이콘 (1.5배 크기)
            ItemStack st = getStackForSlot(ge.slot());
            if (!st.isEmpty()) {
                g.pose().pushMatrix();
                g.pose().translate(sx + 9f, rowY + 6f);
                g.pose().scale(1.5f, 1.5f);
                g.item(st, 0, 0);
                g.pose().popMatrix();
            }

            // 하단 +강화 또는 내구도 미니 라벨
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

        // 좌우 페이지 화살표
        boolean pHov = mouseX >= px + 10 && mouseX <= px + 38 && mouseY >= rowY + 8 && mouseY <= rowY + 34;
        boolean nHov = mouseX >= px + panelW - 38 && mouseX <= px + panelW - 10 && mouseY >= rowY + 8 && mouseY <= rowY + 34;
        GyulUiKit.drawPillButton(g, this.font, px + 10, rowY + 8, 28, 26, "◀", 0xFF1F2937, 0xFF111827, 0xFF64748B, pHov, invPage > 0);
        GyulUiKit.drawPillButton(g, this.font, px + panelW - 38, rowY + 8, 28, 26, "▶", 0xFF1F2937, 0xFF111827, 0xFF64748B, nHov, invPage < totalPages - 1);
        if (invPage > 0) hits.add(new GyulUiKit.HitRect(px + 10, rowY + 8, 28, 26, () -> invPage--));
        if (invPage < totalPages - 1) hits.add(new GyulUiKit.HitRect(px + panelW - 38, rowY + 8, 28, 26, () -> invPage++));

        // 선택된 아이템 이름 미니 안내
        if (sel != null) {
            g.centeredText(this.font, "선택됨: " + sel.name() + " (슬롯 #" + (sel.slot() + 1) + ")", centerX, invY + invBarH - 14, 0xFF94A3B8);
        }

        // 7. 파티클 & 토스트
        GyulUiKit.updateAndDrawBurst(g, particles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawCenterStage(GuiGraphicsExtractor g, GearEntry sel, int cx, int cy, float t, float animProg, long now) {
        boolean isEnh = "enhance".equals(activeTab);

        // 1) 마법 오오라 / 용광로 후광
        if (isEnh || "enhance".equals(animMode)) {
            float speed = "enhance".equals(animMode) ? (2.5f + animProg * 8.0f) : 1.4f;
            float pulse = 1.0f + 0.14f * (float) Math.sin(t * speed * 2f);
            int outerR = (int) ((52 + ("enhance".equals(animMode) ? animProg * 18 : 0)) * pulse);
            GyulUiKit.fillEllipseHalo(g, cx, cy, outerR, (int) (outerR * 0.88f), "enhance".equals(animMode) ? 0x66A855F7 : 0x407E22CE);
            GyulUiKit.fillEllipseHalo(g, cx, cy, 42, 38, 0x6638BDF8);

            // 회전하는 마법 룬 오오라 오브 8개
            int orbCount = "enhance".equals(animMode) ? 12 : 8;
            float radius = "enhance".equals(animMode) ? (50f - animProg * 14f) : 48f;
            for (int i = 0; i < orbCount; i++) {
                double ang = t * speed + (Math.PI * 2.0 * i / orbCount);
                int ox = cx + (int) (Math.cos(ang) * radius);
                int oy = cy + (int) (Math.sin(ang) * radius * 0.72f);
                int col = (i % 2 == 0) ? 0xFFE879F9 : 0xFF38BDF8;
                g.fill(ox - 2, oy - 2, ox + 2, oy + 2, col);
                g.fill(ox - 1, oy - 1, ox + 1, oy + 1, 0xFFFFFFFF);
            }
        } else {
            // 대장간 용광로 불빛 후광
            float pulse = 1.0f + 0.10f * (float) Math.sin(t * 3.0f);
            GyulUiKit.fillEllipseHalo(g, cx, cy, (int) (54 * pulse), (int) (44 * pulse), 0x4CF97316);
            GyulUiKit.fillEllipseHalo(g, cx, cy + 20, 46, 14, 0xAA3F1D10);
        }

        // 2) TNT 폭발 실패 애니메이션 (resultFxType == 2 or 3)
        if (resultFxType == 2 || resultFxType == 3) {
            float fx = Math.min(1f, (now - resultFxStartMs) / 1400f);
            if (fx < 0.35f) {
                // 빨강/하양 깜빡이는 TNT 블록!
                boolean flash = ((now / 65) % 2) == 0;
                int sz = 28 + (int) (fx * 22);
                int bodyCol = flash ? 0xFFFFFFFF : 0xFFDC2626;
                int bandCol = flash ? 0xFFFEF08A : 0xFFF8FAFC;
                GyulUiKit.fillRoundedR(g, cx - sz, cy - sz, sz * 2, sz * 2, 6, bodyCol, bodyCol);
                g.fill(cx - sz, cy - 8, cx + sz, cy + 8, bandCol);
                g.centeredText(this.font, "TNT", cx, cy - 4, 0xFF111827);
            } else {
                // 펑! 확장 화염 충격파 링
                float blast = (fx - 0.35f) / 0.65f;
                int r = 24 + (int) (blast * 95);
                int alpha = Math.max(0, (int) ((1f - blast) * 210));
                int ringCol = (alpha << 24) | (resultFxType == 3 ? 0xEF4444 : 0xF97316);
                GyulUiKit.fillEllipseHalo(g, cx, cy, r, (int) (r * 0.85f), ringCol);
                g.centeredText(this.font, resultFxType == 3 ? "💥 펑!! 장비 파괴!!" : "💥 펑!! 강화 실패!", cx, cy - 4, 0xFFFFFFFF);
            }
            return;
        }

        // 3) 중앙 실제 선택된 아이템 3.5배 확대 렌더링!
        ItemStack stack = (sel != null) ? getStackForSlot(sel.slot()) : ItemStack.EMPTY;
        if (!stack.isEmpty()) {
            float scale = 3.5f;
            float bob = "enhance".equals(animMode) ? (float) Math.sin(t * 14f) * 3.5f : 0f;
            g.pose().pushMatrix();
            g.pose().translate(cx - 8f * scale, cy - 8f * scale + bob);
            g.pose().scale(scale, scale);
            g.item(stack, 0, 0);
            g.pose().popMatrix();
        } else {
            GyulUiKit.drawFullTex(g, isEnh ? ICON_CRYSTAL : ICON_ANVIL, cx - 32, cy - 32, 64, 64);
        }

        // 4) 수리 중 망치 깡깡 내려치기 애니메이션!
        if ("repair".equals(animMode)) {
            float strikePhase = (animProg * 3f) % 1f; // 3번 타격 사이클
            // 0~0.55: 망치 들어올림, 0.55~0.78: 빠르게 내리침, 0.78~1.0: 반동
            float angleDeg;
            if (strikePhase < 0.55f) {
                angleDeg = -58f * (strikePhase / 0.55f);
            } else if (strikePhase < 0.78f) {
                float p = (strikePhase - 0.55f) / 0.23f;
                angleDeg = -58f + 78f * p * p;
            } else {
                float p = (strikePhase - 0.78f) / 0.22f;
                angleDeg = 20f * (1f - p);
            }
            g.pose().pushMatrix();
            g.pose().translate(cx + 38f, cy + 8f);
            g.pose().rotate((float) Math.toRadians(angleDeg));
            // 망치 자루 (나무)
            g.fill(-4, -36, 4, 8, 0xFF92400E);
            g.fill(-2, -36, 2, 8, 0xFFB45309);
            // 망치 머리 (강철 + 금빛 테두리)
            g.fill(-18, -48, 18, -32, 0xFF475569);
            g.fill(-16, -46, 16, -34, 0xFF94A3B8);
            g.fill(-18, -48, 18, -46, 0xFFFDE047);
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
