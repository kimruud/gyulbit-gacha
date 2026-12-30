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
 * 귤빛은행 프리미엄 UI (클래식 골드·에메랄드 로열 뱅크 테마 · 화면 내 직접 입력 · 60fps 애니메이션)
 * - 입금 / 출금 / 송금 / 적금 / 대출을 채팅 입력 없이 전부 화면 안에서 원클릭 처리
 */
public class BankScreen extends Screen {
    private static final Identifier TEX_BG = GyulUiKit.tex("bg_gyulbit_bank.png");

    private record BankTab(String id, String label, int rgb) {}

    private static final List<BankTab> TABS = List.of(
            new BankTab("tx", "💳 입금 · 출금", 0xFF10B981),
            new BankTab("send", "💸 계좌 송금", 0xFF38BDF8),
            new BankTab("save", "📈 귤빛 적금", 0xFFF59E0B),
            new BankTab("loan", "🏦 귤빛 대출", 0xFFF43F5E)
    );

    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> burstParticles = new ArrayList<>();

    private String activeTab = "tx";
    private int savDays = 7;
    private EditBox amountBox;
    private EditBox targetBox;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double dispMoney = GyulbitGachaMod.playerMoney;
    private double dispBank = GyulbitGachaMod.bankBal;
    private double dispSav = GyulbitGachaMod.bankSavBal;
    private double dispLoan = GyulbitGachaMod.bankLoanBal;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public BankScreen(String initTab) {
        super(Component.literal("귤빛은행"));
        if (initTab != null && !initTab.isEmpty()) this.activeTab = initTab;
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 2800;
    }

    public void triggerSuccessFx() {
        int[] pal = {0xFDE047, 0x34D399, 0xFBBF24, 0xFFFFFF};
        GyulUiKit.spawnBurst(burstParticles, this.width / 2f, this.height * 0.52f, 52, pal);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int frameW = Math.min(this.width - 28, 460);
        int frameH = Math.min(this.height - 24, 286);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2;

        int boxW = Math.min(220, frameW - 64);
        int boxX = fx + (frameW - boxW) / 2;

        this.targetBox = new EditBox(this.font, boxX, fy + 132, boxW, 18, Component.literal("받는 사람 닉네임"));
        this.targetBox.setMaxLength(24);
        this.addRenderableWidget(this.targetBox);

        this.amountBox = new EditBox(this.font, boxX, fy + 168, boxW, 18, Component.literal("금액 입력"));
        this.amountBox.setMaxLength(12);
        this.amountBox.setValue("10000");
        this.addRenderableWidget(this.amountBox);

        syncBoxVisibility();
    }

    private void syncBoxVisibility() {
        if (targetBox != null) {
            targetBox.setVisible("send".equals(activeTab));
        }
        if (amountBox != null) {
            amountBox.setVisible(true);
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (GyulbitGachaMod.activeBankScreen == this) {
            GyulbitGachaMod.activeBankScreen = null;
        }
    }

    private long parseAmount() {
        if (amountBox == null) return 0;
        String cleaned = amountBox.getValue().replaceAll("[^0-9]", "");
        if (cleaned.isEmpty()) return 0;
        try {
            return Long.parseLong(cleaned);
        } catch (Exception e) {
            return 0;
        }
    }

    private void addAmount(long delta) {
        long cur = parseAmount();
        long next = Math.max(0, cur + delta);
        if (amountBox != null) amountBox.setValue(String.valueOf(next));
    }

    private void setAmount(long v) {
        if (amountBox != null) amountBox.setValue(String.valueOf(Math.max(0, v)));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x66061A14, 0xAA04110D);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE047, 0x34D399, 0xFBBF24, 44);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        float openProg = GyulUiKit.easeOutCubic((now - openMs) / 260f);
        int yOff = (int) ((1f - openProg) * 14f);

        dispMoney += (GyulbitGachaMod.playerMoney - dispMoney) * Math.min(1.0, dt * 10.0);
        dispBank += (GyulbitGachaMod.bankBal - dispBank) * Math.min(1.0, dt * 10.0);
        dispSav += (GyulbitGachaMod.bankSavBal - dispSav) * Math.min(1.0, dt * 10.0);
        dispLoan += (GyulbitGachaMod.bankLoanBal - dispLoan) * Math.min(1.0, dt * 10.0);

        int frameW = Math.min(this.width - 28, 460);
        int frameH = Math.min(this.height - 24, 286);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2 + yOff;

        // 메인 로열 에메랄드·골드 프레임
        GyulUiKit.drawGlassPanel(g, fx, fy, frameW, frameH, 0xE60B221B, 0xF0071511, 0xFFEAB308, 0xFFFDE047);

        // 헤더
        g.text(this.font, "§6§l🏛 §f§l귤빛 중앙은행", fx + 14, fy + 10, 0xFFFFFFFF, true);
        g.text(this.font, "§7안전한 자산 보관 · 수수료 없는 송금 · 적금 · 대출", fx + 14, fy + 22, 0xFFA7F3D0, false);

        int closeX = fx + frameW - 26;
        int closeY = fy + 9;
        boolean closeH = mouseX >= closeX && mouseX <= closeX + 18 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 18, 18, "✕", 0xDD991B1B, 0xDD5B1010, 0xFFFCA5A5, closeH, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 18, 18, this::onClose));

        // 4개 자산 요약 카드
        int cardY = fy + 36;
        int gap = 6;
        int cardW = (frameW - 24 - gap * 3) / 4;
        drawStatCard(g, fx + 12, cardY, cardW, "내 소지금", GyulUiKit.fmtCardWon((long) dispMoney), 0xFFFDE047);
        drawStatCard(g, fx + 12 + (cardW + gap), cardY, cardW, "은행 잔고", GyulUiKit.fmtCardWon((long) dispBank), 0xFF34D399);
        drawStatCard(g, fx + 12 + (cardW + gap) * 2, cardY, cardW, "적금 잔액", GyulUiKit.fmtCardWon((long) dispSav), 0xFFFB923C);
        drawStatCard(g, fx + 12 + (cardW + gap) * 3, cardY, cardW, "대출 잔액", GyulUiKit.fmtCardWon((long) dispLoan),
                GyulbitGachaMod.bankLoanOverdue ? 0xFFF43F5E : 0xFFFCA5A5);

        // 4개 탭
        int tabY = cardY + 38;
        int tabW = (frameW - 24 - gap * 3) / 4;
        for (int i = 0; i < TABS.size(); i++) {
            BankTab bt = TABS.get(i);
            int tx = fx + 12 + i * (tabW + gap);
            boolean sel = bt.id().equals(activeTab);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + 22;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tabW, 22, bt.label(), bt.rgb(), sel, hov);
            hits.add(new GyulUiKit.HitRect(tx, tabY, tabW, 22, () -> {
                activeTab = bt.id();
                syncBoxVisibility();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.55f, 1.25f);
            }));
        }

        // 본문 카드
        int bodyY = tabY + 28;
        int bodyH = frameH - (bodyY - fy) - 12;
        GyulUiKit.drawGlassPanel(g, fx + 12, bodyY, frameW - 24, bodyH, 0xAA0A1D17, 0xCC06120E, 0x77EAB308, 0);

        int boxW = Math.min(220, frameW - 64);
        int boxX = fx + (frameW - boxW) / 2;

        if ("tx".equals(activeTab)) {
            g.centeredText(this.font, "§a§l입금 · 출금할 금액을 입력하거나 아래 빠른 버튼을 누르세요", fx + frameW / 2, bodyY + 12, 0xFFFFFFFF);
            g.text(this.font, "§e금액 (원)", boxX, fy + 157, 0xFFFDE68A, false);
        } else if ("send".equals(activeTab)) {
            g.centeredText(this.font, "§b§l받는 사람 닉네임과 송금 금액을 화면에서 바로 입력하세요", fx + frameW / 2, bodyY + 10, 0xFFFFFFFF);
            g.text(this.font, "§b받는 사람 닉네임 (한글·영문 모두 가능)", boxX, fy + 121, 0xFF7DD3FC, false);
            g.text(this.font, "§e송금 금액 (원)", boxX, fy + 157, 0xFFFDE68A, false);
        } else if ("save".equals(activeTab)) {
            String rateStr = switch (savDays) {
                case 1 -> "0.6%";
                case 3 -> "0.8%";
                case 7 -> "1.0%";
                case 14 -> "1.6%";
                default -> "2.5%";
            };
            g.centeredText(this.font, "§6§l귤빛 정기 적금 §7(현재: §e" + GyulUiKit.fmtCardWon(GyulbitGachaMod.bankSavBal) + " §8| §f" + GyulbitGachaMod.bankSavDue + "§7)",
                    fx + frameW / 2, bodyY + 9, 0xFFFFFFFF);
            // 적금 기간 선택 (1일 / 3일 / 7일 / 14일 / 30일)
            int[] dayOpts = {1, 3, 7, 14, 30};
            String[] dayLabels = {"1일", "3일", "7일", "14일", "30일"};
            int dY = fy + 132;
            int dGap = 4;
            int dW = (boxW - dGap * 4) / 5;
            for (int i = 0; i < 5; i++) {
                int dx = boxX + i * (dW + dGap);
                int dv = dayOpts[i];
                boolean dSel = (savDays == dv);
                boolean dHov = mouseX >= dx && mouseX <= dx + dW && mouseY >= dY && mouseY <= dY + 18;
                GyulUiKit.drawPillButton(g, this.font, dx, dY, dW, 18, dayLabels[i],
                        dSel ? 0xEED97706 : 0xCC133A2E, dSel ? 0xEE92400E : 0xCC0A221B,
                        dSel ? 0xFFFDE047 : 0x8834D399, dHov, true);
                hits.add(new GyulUiKit.HitRect(dx, dY, dW, 18, () -> {
                    savDays = dv;
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.5f, 1.3f);
                }));
            }
            String savAmtLbl = (GyulbitGachaMod.bankSavBal > 0)
                    ? "§e추가 납입 금액 (원) §7(이미 가입 중)"
                    : ("§e적금 가입 금액 (원) §8· §a" + savDays + "일 / 매일 " + rateStr);
            g.text(this.font, savAmtLbl, boxX, fy + 157, 0xFFFDE68A, false);
        } else {
            String warn = GyulbitGachaMod.bankLoanOverdue ? "§c§l[연체 중!] " : "";
            g.centeredText(this.font, warn + "§f현재 대출금: §c" + GyulUiKit.fmtWon(GyulbitGachaMod.bankLoanBal) + " §8| §7만기: §f" + GyulbitGachaMod.bankLoanDue,
                    fx + frameW / 2, bodyY + 14, 0xFFFFFFFF);
            g.centeredText(this.font, "§7대출 신청 또는 상환할 금액을 입력하고 아래 버튼을 누르세요", fx + frameW / 2, bodyY + 28, 0xFFCBD5E1);
            g.text(this.font, "§e대출 / 상환 금액 (원)", boxX, fy + 157, 0xFFFDE68A, false);
        }

        // 빠른 금액 추가 버튼 (+1만 / +10만 / +100만 / 전액 / 초기화)
        int qY = fy + 193;
        int qGap = 4;
        int qW = (boxW - qGap * 4) / 5;
        String[] qLabels = {"+1만", "+10만", "+100만", "전액", "C"};
        long[] qVals = {10000L, 100000L, 1000000L, -1L, -2L};
        for (int i = 0; i < 5; i++) {
            int qx = boxX + i * (qW + qGap);
            long qv = qVals[i];
            boolean qh = mouseX >= qx && mouseX <= qx + qW && mouseY >= qY && mouseY <= qY + 17;
            GyulUiKit.drawPillButton(g, this.font, qx, qY, qW, 17, qLabels[i], 0xCC133A2E, 0xCC0A221B, 0x8834D399, qh, true);
            hits.add(new GyulUiKit.HitRect(qx, qY, qW, 17, () -> {
                if (qv == -2L) setAmount(0);
                else if (qv == -1L) {
                    if ("loan".equals(activeTab) && GyulbitGachaMod.bankLoanBal > 0) setAmount(GyulbitGachaMod.bankLoanBal);
                    else setAmount(Math.max(GyulbitGachaMod.playerMoney, GyulbitGachaMod.bankBal));
                } else addAmount(qv);
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.45f, 1.35f);
            }));
        }

        // 하단 실행 버튼
        int actY = fy + frameH - 44;
        int halfW = (boxW - 8) / 2;
        if ("tx".equals(activeTab)) {
            boolean depH = mouseX >= boxX && mouseX <= boxX + halfW && mouseY >= actY && mouseY <= actY + 24;
            boolean witH = mouseX >= boxX + halfW + 8 && mouseX <= boxX + boxW && mouseY >= actY && mouseY <= actY + 24;
            GyulUiKit.drawPillButton(g, this.font, boxX, actY, halfW, 24, "⬇ 은행 입금", 0xEE059669, 0xEE065F46, 0xFF6EE7B7, depH, true);
            GyulUiKit.drawPillButton(g, this.font, boxX + halfW + 8, actY, halfW, 24, "⬆ 은행 출금", 0xEED97706, 0xEE92400E, 0xFFFDE047, witH, true);
            hits.add(new GyulUiKit.HitRect(boxX, actY, halfW, 24, () ->
                    GyulbitGachaMod.sendServerCommand("gyul_bank_act deposit " + parseAmount())));
            hits.add(new GyulUiKit.HitRect(boxX + halfW + 8, actY, halfW, 24, () ->
                    GyulbitGachaMod.sendServerCommand("gyul_bank_act withdraw " + parseAmount())));
        } else if ("send".equals(activeTab)) {
            boolean sndH = mouseX >= boxX && mouseX <= boxX + boxW && mouseY >= actY && mouseY <= actY + 24;
            GyulUiKit.drawPillButton(g, this.font, boxX, actY, boxW, 24, "💸 즉시 송금하기", 0xEE0284C7, 0xEE075985, 0xFF7DD3FC, sndH, true);
            hits.add(new GyulUiKit.HitRect(boxX, actY, boxW, 24, () -> {
                String tgt = (targetBox != null) ? targetBox.getValue().trim() : "";
                if (tgt.isEmpty()) {
                    showToast("받는 사람 닉네임을 입력해 주세요!", true);
                    GyulbitGachaMod.playSound(SoundEvents.VILLAGER_NO, 0.7f, 1.0f);
                    return;
                }
                GyulbitGachaMod.sendServerCommand("gyul_bank_act send " + tgt + " " + parseAmount());
            }));
        } else if ("save".equals(activeTab)) {
            boolean joinH = mouseX >= boxX && mouseX <= boxX + halfW && mouseY >= actY && mouseY <= actY + 24;
            boolean endH = mouseX >= boxX + halfW + 8 && mouseX <= boxX + boxW && mouseY >= actY && mouseY <= actY + 24;
            String joinLbl = (GyulbitGachaMod.bankSavBal > 0) ? "📈 추가 납입" : ("📈 " + savDays + "일 적금 가입");
            GyulUiKit.drawPillButton(g, this.font, boxX, actY, halfW, 24, joinLbl, 0xEED97706, 0xEE92400E, 0xFFFDE047, joinH, true);
            GyulUiKit.drawPillButton(g, this.font, boxX + halfW + 8, actY, halfW, 24, "🔓 적금 수령·해지", 0xEE059669, 0xEE065F46, 0xFF6EE7B7, endH, GyulbitGachaMod.bankSavBal > 0);
            hits.add(new GyulUiKit.HitRect(boxX, actY, halfW, 24, () ->
                    GyulbitGachaMod.sendServerCommand("gyul_bank_act save_join " + parseAmount() + " " + savDays)));
            if (GyulbitGachaMod.bankSavBal > 0) {
                hits.add(new GyulUiKit.HitRect(boxX + halfW + 8, actY, halfW, 24, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_bank_act save_claim 0")));
            }
        } else {
            boolean borrowH = mouseX >= boxX && mouseX <= boxX + halfW && mouseY >= actY && mouseY <= actY + 24;
            boolean repayH = mouseX >= boxX + halfW + 8 && mouseX <= boxX + boxW && mouseY >= actY && mouseY <= actY + 24;
            GyulUiKit.drawPillButton(g, this.font, boxX, actY, halfW, 24, "🏦 대출 신청", 0xEEBE123C, 0xEE881337, 0xFFFDA4AF, borrowH, true);
            GyulUiKit.drawPillButton(g, this.font, boxX + halfW + 8, actY, halfW, 24, "✅ 대출 상환", 0xEE059669, 0xEE065F46, 0xFF6EE7B7, repayH, GyulbitGachaMod.bankLoanBal > 0);
            hits.add(new GyulUiKit.HitRect(boxX, actY, halfW, 24, () ->
                    GyulbitGachaMod.sendServerCommand("gyul_bank_act loan_borrow " + parseAmount())));
            if (GyulbitGachaMod.bankLoanBal > 0) {
                hits.add(new GyulUiKit.HitRect(boxX + halfW + 8, actY, halfW, 24, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_bank_act loan_repay " + parseAmount())));
            }
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, burstParticles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawStatCard(GuiGraphicsExtractor g, int x, int y, int w, String label, String val, int valCol) {
        GyulUiKit.fillRounded(g, x, y, w, 32, 0xCC102E24, 0xDD091C16);
        GyulUiKit.drawRoundedBorder(g, x, y, w, 32, 0x66FBBF24);
        g.centeredText(this.font, "§7" + label, x + w / 2, y + 5, 0xFFCBD5E1);
        g.centeredText(this.font, GyulUiKit.trimFit(this.font, val, w - 8), x + w / 2, y + 18, valCol);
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
