package kr.gyulbit.gacha;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 귤빛마을 모험가 퀘스트 도감 UI (인디 RPG 양피지·황동 저널 스타일 · 60fps 애니메이션)
 * - 좌측 카테고리 탭 & 퀘스트 목록 / 우측 상세 목표, 진행 게이지, 보상 수령 버튼
 */
public class QuestScreen extends Screen {
    public record QuestEntry(
            String id,
            String cat,
            String name,
            int have,
            int need,
            long money,
            int xp,
            String status, // avail | active | ready | cool
            String coolText
    ) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_quest_journal.png");

    private final List<QuestEntry> allQuests = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> burstParticles = new ArrayList<>();

    private String activeCat = "전체";
    private String selectedId = "";
    private int page = 0;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public QuestScreen(List<QuestEntry> items) {
        super(Component.literal("귤빛마을 퀘스트 도감"));
        if (items != null) this.allQuests.addAll(items);
        ensureSelection();
    }

    public void updateQuests(List<QuestEntry> items) {
        this.allQuests.clear();
        if (items != null) this.allQuests.addAll(items);
        ensureSelection();
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 2600;
    }

    public void triggerRewardBurst() {
        int[] pal = {0xFDE047, 0x34D399, 0x38BDF8, 0xFFFFFF};
        GyulUiKit.spawnBurst(burstParticles, this.width * 0.68f, this.height * 0.56f, 56, pal);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        if (GyulbitGachaMod.activeQuestScreen == this) {
            GyulbitGachaMod.activeQuestScreen = null;
        }
    }

    private List<String> getCategories() {
        Set<String> set = new LinkedHashSet<>();
        set.add("전체");
        for (QuestEntry q : allQuests) {
            if (q.cat() != null && !q.cat().isEmpty()) set.add(q.cat());
        }
        return new ArrayList<>(set);
    }

    private List<QuestEntry> getFiltered() {
        List<QuestEntry> out = new ArrayList<>();
        for (QuestEntry q : allQuests) {
            if ("전체".equals(activeCat) || activeCat.equals(q.cat())) {
                out.add(q);
            }
        }
        return out;
    }

    private void ensureSelection() {
        List<QuestEntry> list = getFiltered();
        if (list.isEmpty()) {
            selectedId = "";
            return;
        }
        for (QuestEntry q : list) {
            if (q.id().equals(selectedId)) return;
        }
        selectedId = list.get(0).id();
    }

    private QuestEntry getSelected(List<QuestEntry> list) {
        for (QuestEntry q : list) {
            if (q.id().equals(selectedId)) return q;
        }
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x66120E0A, 0xAA0A0806);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFBBF24, 0xFDE68A, 0xFB923C, 36);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        float openProg = GyulUiKit.easeOutCubic((now - openMs) / 260f);
        int yOff = (int) ((1f - openProg) * 14f);

        int frameW = Math.min(this.width - 28, 500);
        int frameH = Math.min(this.height - 24, 296);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2 + yOff;

        // 인디 RPG 황동·다크우드 저널 프레임 (SECOND: THE TIME SLAVE 감성)
        GyulUiKit.drawGlassPanel(g, fx, fy, frameW, frameH, 0xEC1E1712, 0xF2120E0B, 0xFFC8A055, 0xFFF59E0B);

        // 상단 헤더
        g.text(this.font, "§6§l📜 §f§l귤빛마을 퀘스트", fx + 14, fy + 10, 0xFFFFFFFF, true);
        g.text(this.font, "§7진행 중 §e" + GyulbitGachaMod.questActiveCount + "개 §8| §a누적 완료 §f" + GyulbitGachaMod.questTotalCleared + "회",
                fx + 14, fy + 22, 0xFFD6C3A3, false);

        // 우상단 일괄 수락 / 일괄 완료 / 닫기 버튼
        int closeX = fx + frameW - 26;
        int closeY = fy + 9;
        boolean closeH = mouseX >= closeX && mouseX <= closeX + 18 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 18, 18, "✕", 0xDD991B1B, 0xDD5B1010, 0xFFFCA5A5, closeH, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 18, 18, this::onClose));

        int bAllX = closeX - 66;
        boolean bAllH = mouseX >= bAllX && mouseX <= bAllX + 60 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, bAllX, closeY, 60, 18, "✔ 일괄완료", 0xEE15803D, 0xEE14532D, 0xFF86EFAC, bAllH, true);
        hits.add(new GyulUiKit.HitRect(bAllX, closeY, 60, 18, () ->
                GyulbitGachaMod.sendServerCommand("gyul_quest_act submitall " + activeCat)));

        int aAllX = bAllX - 64;
        boolean aAllH = mouseX >= aAllX && mouseX <= aAllX + 60 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, aAllX, closeY, 60, 18, "+ 일괄수락", 0xEEB45309, 0xEE78350F, 0xFFFDE047, aAllH, true);
        hits.add(new GyulUiKit.HitRect(aAllX, closeY, 60, 18, () ->
                GyulbitGachaMod.sendServerCommand("gyul_quest_act acceptall " + activeCat)));

        // 카테고리 탭
        List<String> cats = getCategories();
        int tabY = fy + 36;
        int tx = fx + 12;
        for (String cat : cats) {
            int tw = Math.min(82, Math.max(48, this.font.width(cat) + 18));
            if (tx + tw > fx + frameW - 12) break;
            boolean sel = cat.equals(activeCat);
            boolean hov = mouseX >= tx && mouseX <= tx + tw && mouseY >= tabY && mouseY <= tabY + 19;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tw, 19, cat, 0xFFC8A055, sel, hov);
            int curX = tx;
            hits.add(new GyulUiKit.HitRect(curX, tabY, tw, 19, () -> {
                activeCat = cat;
                page = 0;
                ensureSelection();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.5f, 1.25f);
            }));
            tx += tw + 4;
        }

        // 좌측 퀘스트 목록 / 우측 상세 양피지 패널
        int bodyY = tabY + 24;
        int bodyH = frameH - (bodyY - fy) - 10;
        int leftW = (int) (frameW * 0.46);
        int leftX = fx + 12;
        int rightX = leftX + leftW + 8;
        int rightW = frameW - 24 - leftW - 8;

        GyulUiKit.drawGlassPanel(g, leftX, bodyY, leftW, bodyH, 0xBB191410, 0xCC110D0A, 0x77C8A055, 0);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xCC1D1813, 0xDD13100C, 0xAAC8A055, 0xFFF59E0B);

        List<QuestEntry> list = getFiltered();
        int cardH = 30;
        int gap = 4;
        int perPage = Math.max(1, (bodyH - 28) / (cardH + gap));
        int maxPage = Math.max(0, (list.size() - 1) / perPage);
        if (page > maxPage) page = maxPage;

        if (list.isEmpty()) {
            g.centeredText(this.font, "§7등록된 퀘스트가 없습니다.", leftX + leftW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
        } else {
            int start = page * perPage;
            int end = Math.min(list.size(), start + perPage);
            for (int i = start; i < end; i++) {
                QuestEntry q = list.get(i);
                int cy = bodyY + 6 + (i - start) * (cardH + gap);
                int cx = leftX + 6;
                int cw = leftW - 12;
                boolean sel = q.id().equals(selectedId);
                boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + cardH;
                int lift = hov ? -1 : 0;

                int cTop = sel ? 0xDD44331A : (hov ? 0xCC2E2417 : 0xAA1C1611);
                int cBot = sel ? 0xEE2B1F10 : (hov ? 0xCC211A11 : 0xBB14100C);
                int cBdr = "ready".equals(q.status()) ? 0xFF34D399 : (sel ? 0xFFFDE047 : 0x5578716C);

                GyulUiKit.fillRounded(g, cx, cy + lift, cw, cardH, cTop, cBot);
                GyulUiKit.drawRoundedBorder(g, cx, cy + lift, cw, cardH, cBdr);

                String tag = statusBadge(q.status());
                g.text(this.font, GyulUiKit.trimFit(this.font, "§f§l" + q.name(), cw - 58), cx + 7, cy + lift + 5, 0xFFFFFFFF, true);
                g.text(this.font, tag, cx + cw - this.font.width(tag) - 6, cy + lift + 5, 0xFFFFFFFF, false);
                g.text(this.font, "§7진행: §e" + q.have() + " §7/ §f" + q.need(), cx + 7, cy + lift + 17, 0xFFCBD5E1, false);

                hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> {
                    selectedId = q.id();
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.5f, 1.3f);
                }));
            }
        }

        // 페이지 컨트롤
        int pgY = bodyY + bodyH - 20;
        boolean prevEn = page > 0;
        boolean nextEn = page < maxPage;
        GyulUiKit.drawPillButton(g, this.font, leftX + 6, pgY, 44, 15, "◀", 0xCC332618, 0xCC1E160E, 0xAAC8A055,
                mouseX >= leftX + 6 && mouseX <= leftX + 50 && mouseY >= pgY && mouseY <= pgY + 15, prevEn);
        GyulUiKit.drawPillButton(g, this.font, leftX + leftW - 50, pgY, 44, 15, "▶", 0xCC332618, 0xCC1E160E, 0xAAC8A055,
                mouseX >= leftX + leftW - 50 && mouseX <= leftX + leftW - 6 && mouseY >= pgY && mouseY <= pgY + 15, nextEn);
        g.centeredText(this.font, "§e" + (page + 1) + " §7/ §f" + (maxPage + 1), leftX + leftW / 2, pgY + 3, 0xFFFFFFFF);
        if (prevEn) hits.add(new GyulUiKit.HitRect(leftX + 6, pgY, 44, 15, () -> { page--; GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.2f); }));
        if (nextEn) hits.add(new GyulUiKit.HitRect(leftX + leftW - 50, pgY, 44, 15, () -> { page++; GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.2f); }));

        // 우측 상세 정보 패널
        QuestEntry sel = getSelected(list);
        if (sel != null) {
            g.text(this.font, GyulUiKit.trimFit(this.font, "§6§l" + sel.name(), rightW - 20), rightX + 12, bodyY + 12, 0xFFFFFFFF, true);
            g.text(this.font, "§7카테고리: §e" + sel.cat() + "  §8|  " + statusBadge(sel.status()), rightX + 12, bodyY + 26, 0xFFCBD5E1, false);
            g.fill(rightX + 12, bodyY + 40, rightX + rightW - 12, bodyY + 41, 0x55C8A055);

            g.text(this.font, "§f■ 퀘스트 목표", rightX + 12, bodyY + 49, 0xFFFFFFFF, true);
            g.text(this.font, "§7인벤토리 보유 수량: §e" + sel.have() + " §7/ §f" + sel.need() + "개", rightX + 16, bodyY + 63, 0xFFE2E8F0, false);

            float ratio = sel.need() > 0 ? Math.min(1f, (float) sel.have() / sel.need()) : 1f;
            GyulUiKit.drawProgressBar(g, rightX + 14, bodyY + 78, rightW - 28, 12, ratio, 0xFF10B981, 0xFF34D399, 0xAA1F1A14);
            g.centeredText(this.font, "§f" + (int) (ratio * 100) + "%", rightX + rightW / 2, bodyY + 80, 0xFFFFFFFF);

            // 보상 박스
            int rewY = bodyY + 102;
            GyulUiKit.fillRounded(g, rightX + 12, rewY, rightW - 24, 48, 0xBB251D15, 0xCC18120D);
            GyulUiKit.drawRoundedBorder(g, rightX + 12, rewY, rightW - 24, 48, 0x77F59E0B);
            g.text(this.font, "§6✦ 완료 보상", rightX + 20, rewY + 7, 0xFFFDE047, true);
            g.text(this.font, "§e• 소지금: §f+" + GyulUiKit.fmt(sel.money()) + "원", rightX + 20, rewY + 21, 0xFFFFFFFF, false);
            g.text(this.font, "§b• 통합 경험치: §f+" + sel.xp() + " XP", rightX + 20, rewY + 34, 0xFFFFFFFF, false);

            // 하단 액션 버튼
            int btnY = bodyY + bodyH - 34;
            int btnW = rightW - 24;
            boolean btnH = mouseX >= rightX + 12 && mouseX <= rightX + 12 + btnW && mouseY >= btnY && mouseY <= btnY + 24;

            if ("ready".equals(sel.status())) {
                GyulUiKit.drawPillButton(g, this.font, rightX + 12, btnY, btnW, 24, "🎁 퀘스트 완료 & 보상 수령!", 0xEE059669, 0xEE065F46, 0xFF6EE7B7, btnH, true);
                hits.add(new GyulUiKit.HitRect(rightX + 12, btnY, btnW, 24, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_quest_act submit " + sel.id())));
            } else if ("active".equals(sel.status())) {
                GyulUiKit.drawPillButton(g, this.font, rightX + 12, btnY, btnW, 24, "⏳ 진행 중 (재료가 부족합니다)", 0xCC334155, 0xCC1E293B, 0x8894A3B8, btnH, false);
            } else if ("cool".equals(sel.status())) {
                String cTxt = sel.coolText().isEmpty() ? "재도전 대기 중" : "재도전까지 " + sel.coolText();
                GyulUiKit.drawPillButton(g, this.font, rightX + 12, btnY, btnW, 24, "🕒 " + cTxt, 0xCC27272A, 0xCC18181B, 0x6671717A, btnH, false);
            } else {
                GyulUiKit.drawPillButton(g, this.font, rightX + 12, btnY, btnW, 24, "📜 퀘스트 수락하기", 0xEED97706, 0xEE92400E, 0xFFFDE047, btnH, true);
                hits.add(new GyulUiKit.HitRect(rightX + 12, btnY, btnW, 24, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_quest_act accept " + sel.id())));
            }
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, burstParticles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    private String statusBadge(String st) {
        return switch (st) {
            case "ready" -> "§a§l완료가능";
            case "active" -> "§e진행중";
            case "cool" -> "§8쿨타임";
            default -> "§b수락가능";
        };
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY > 0 && page > 0) { page--; return true; }
        if (scrollY < 0) { page++; return true; }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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
