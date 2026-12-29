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
 * 귤빛마을 힐링 출석체크 캘린더 UI (햇살 귤빛 과수원 정원 테마 · 60fps 도장 & 폭죽 연출)
 * - 로딩 화면이 완전히 끝난 뒤에만 자동 오픈됨
 */
public class AttendanceScreen extends Screen {
    private static final Identifier TEX_BG = GyulUiKit.tex("bg_attendance.png");

    private static final String[] DAY_MONEY = {
            "5,000원", "7,000원", "10,000원", "12,000원", "15,000원", "20,000원", "35,000원"
    };
    private static final String[] DAY_BONUS = {
            "철 8개", "금 6개", "다이아 2개", "에메랄드 4개", "다이아 4개", "네더라이트 파편 1", "★ 특별 대보상!"
    };

    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> burstParticles = new ArrayList<>();

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public AttendanceScreen() {
        super(Component.literal("귤빛마을 출석체크"));
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 2800;
    }

    public void triggerClaimCelebration() {
        int[] pal = {0xFDE047, 0xFB923C, 0x86EFAC, 0xFFFFFF, 0xF472B6};
        GyulUiKit.spawnBurst(burstParticles, this.width / 2f, this.height * 0.56f, 72, pal);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        if (GyulbitGachaMod.activeAttendScreen == this) {
            GyulbitGachaMod.activeAttendScreen = null;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x5518140C, 0x99120E08);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFFF7ED, 0xFDE047, 0xFB923C, 46);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        float openProg = GyulUiKit.easeOutCubic((now - openMs) / 260f);
        int yOff = (int) ((1f - openProg) * 16f);

        int frameW = Math.min(this.width - 28, 470);
        int frameH = Math.min(this.height - 24, 266);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2 + yOff;

        // 따뜻한 힐링 귤빛 크림·우드 글래스 프레임
        GyulUiKit.drawGlassPanel(g, fx, fy, frameW, frameH, 0xE6261B10, 0xF018110A, 0xFFFBBF24, 0xFFFB923C);

        // 헤더
        g.text(this.font, "§6§l🍊 §f§l귤빛마을 출석체크", fx + 14, fy + 10, 0xFFFFFFFF, true);
        String sub = "§e연속 출석 §f" + GyulbitGachaMod.attendDayCount + "일차 §8| §a누적 출석 §f" + GyulbitGachaMod.attendTotalCount + "일";
        if (!GyulbitGachaMod.attendTodayDate.isEmpty()) sub += " §8(" + GyulbitGachaMod.attendTodayDate + ")";
        g.text(this.font, sub, fx + 14, fy + 23, 0xFFFDE68A, false);

        int closeX = fx + frameW - 26;
        int closeY = fy + 9;
        boolean closeH = mouseX >= closeX && mouseX <= closeX + 18 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 18, 18, "✕", 0xDD991B1B, 0xDD5B1010, 0xFFFCA5A5, closeH, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 18, 18, this::onClose));

        // 7일 출석 스탬프 그리드 (상단 4개 + 하단 3개)
        int curDay = GyulbitGachaMod.attendDayCount; // 0..7
        boolean claimed = GyulbitGachaMod.attendClaimedToday;
        int targetDay = claimed ? curDay : Math.min(7, curDay + 1);
        if (targetDay < 1) targetDay = 1;

        int gridTop = fy + 44;
        int gap = 7;
        int cardH = 68;

        // 윗줄 1~4일차
        int row1W = (frameW - 28 - gap * 3) / 4;
        for (int i = 0; i < 4; i++) {
            int day = i + 1;
            int cx = fx + 14 + i * (row1W + gap);
            drawDayCard(g, cx, gridTop, row1W, cardH, day, curDay, targetDay, claimed, mouseX, mouseY, now);
        }

        // 아랫줄 5~7일차 (7일차는 더 넓고 화려한 스페셜 카드!)
        int row2Y = gridTop + cardH + gap;
        int normalW = (frameW - 28 - gap * 2 - 42) / 3;
        int day7W = (frameW - 28 - gap * 2) - normalW * 2;
        drawDayCard(g, fx + 14, row2Y, normalW, cardH, 5, curDay, targetDay, claimed, mouseX, mouseY, now);
        drawDayCard(g, fx + 14 + normalW + gap, row2Y, normalW, cardH, 6, curDay, targetDay, claimed, mouseX, mouseY, now);
        drawDayCard(g, fx + 14 + (normalW + gap) * 2, row2Y, day7W, cardH, 7, curDay, targetDay, claimed, mouseX, mouseY, now);

        // 하단 누적 출석 게이지 + 출석 도장 버튼
        int footY = fy + frameH - 64;
        int barW = frameW - 28;
        float ratio = Math.min(1f, (GyulbitGachaMod.attendDayCount % 7 == 0 && claimed ? 7 : GyulbitGachaMod.attendDayCount % 7) / 7f);
        if (GyulbitGachaMod.attendDayCount >= 7) ratio = 1f;
        g.text(this.font, "§7이번 주 7일 완주 게이지", fx + 14, footY - 2, 0xFFCBD5E1, false);
        GyulUiKit.drawProgressBar(g, fx + 14, footY + 9, barW, 10, ratio, 0xFFF59E0B, 0xFFFDE047, 0xAA1F160D);

        int btnW = Math.min(220, frameW - 60);
        int btnX = fx + (frameW - btnW) / 2;
        int btnY = fy + frameH - 36;
        boolean btnH = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + 24;
        if (!claimed) {
            GyulUiKit.drawPillButton(g, this.font, btnX, btnY, btnW, 24, "🍊 오늘의 출석 도장 찍기!", 0xEEEA580C, 0xEE9A3412, 0xFFFDE047, btnH, true);
            hits.add(new GyulUiKit.HitRect(btnX, btnY, btnW, 24, () ->
                    GyulbitGachaMod.sendServerCommand("gyul_attend_claim")));
        } else {
            GyulUiKit.drawPillButton(g, this.font, btnX, btnY, btnW, 24, "✔ 오늘 출석 완료! (내일 또 만나요)", 0xCC14532D, 0xCC052E16, 0xFF6EE7B7, btnH, false);
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, burstParticles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private void drawDayCard(GuiGraphicsExtractor g, int x, int y, int w, int h,
                             int day, int curDay, int targetDay, boolean claimed,
                             int mouseX, int mouseY, long now) {
        boolean isDone = day <= curDay;
        boolean isToday = !claimed && day == targetDay;
        boolean isSpecial = day == 7;
        boolean hov = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int lift = (isToday && hov) ? -2 : 0;

        int topCol, botCol, bdrCol;
        if (isToday) {
            float pulse = (float) (0.5 + 0.5 * Math.sin(now * 0.006));
            topCol = 0xEE5C330E;
            botCol = 0xEE351B07;
            bdrCol = GyulUiKit.withAlpha(0xFDE047, (int) (185 + 70 * pulse));
        } else if (isDone) {
            topCol = 0xCC123524;
            botCol = 0xDD0A2016;
            bdrCol = 0xAA34D399;
        } else if (isSpecial) {
            topCol = 0xCC3B1D4A;
            botCol = 0xDD220F2C;
            bdrCol = 0xAAF59E0B;
        } else {
            topCol = 0xBB231A12;
            botCol = 0xCC16100B;
            bdrCol = 0x5578716C;
        }

        GyulUiKit.fillRounded(g, x, y + lift, w, h, topCol, botCol);
        GyulUiKit.drawRoundedBorder(g, x, y + lift, w, h, bdrCol);

        String title = isSpecial ? "§6§l★ 7일차 대보상" : "§f§l" + day + "일차";
        g.centeredText(this.font, title, x + w / 2, y + lift + 7, 0xFFFFFFFF);
        g.centeredText(this.font, "§e" + DAY_MONEY[day - 1], x + w / 2, y + lift + 23, 0xFFFDE68A);
        g.centeredText(this.font, GyulUiKit.trimFit(this.font, "§7" + DAY_BONUS[day - 1], w - 8), x + w / 2, y + lift + 36, 0xFFCBD5E1);

        if (isDone) {
            g.centeredText(this.font, "§a§l✔ 수령 완료", x + w / 2, y + lift + h - 15, 0xFF6EE7B7);
        } else if (isToday) {
            g.centeredText(this.font, "§6§l▶ 클릭하여 받기!", x + w / 2, y + lift + h - 15, 0xFFFDE047);
            hits.add(new GyulUiKit.HitRect(x, y, w, h, () ->
                    GyulbitGachaMod.sendServerCommand("gyul_attend_claim")));
        } else {
            g.centeredText(this.font, "§8대기 중", x + w / 2, y + lift + h - 15, 0xFF64748B);
        }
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
