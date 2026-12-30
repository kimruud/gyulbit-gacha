package kr.gyulbit.gacha;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 귤빛마을 AAA 전 아이템 도감 60fps UI (도감.sk 100% 연동)
 * - 자동 한국어 아이템 번역 + 마일스톤(50/100/250/500/1000종) 진행도 + 필터(전체/등록완료/미등록) + 인벤토리 원클릭 일괄 등록
 */
public class CodexScreen extends Screen {
    public record DexEntry(String key, boolean owned) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_codex.png");

    private final List<DexEntry> entries = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();

    private int ownedCount = 0;
    private int totalCount = 1;
    private int page = 1;
    private int maxPage = 1;
    private String filter = "all"; // all | done | todo

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public CodexScreen(int ownedCount, int totalCount, int page, int maxPage, String filter, List<DexEntry> list) {
        super(Component.literal("귤빛 전 아이템 도감"));
        syncState(ownedCount, totalCount, page, maxPage, filter, list, "", false, false);
    }

    public void syncState(int ownedCount, int totalCount, int page, int maxPage, String filter,
                          List<DexEntry> list, String toast, boolean isErr, boolean celeb) {
        this.ownedCount = Math.max(0, ownedCount);
        this.totalCount = Math.max(1, totalCount);
        this.page = Math.max(1, page);
        this.maxPage = Math.max(1, maxPage);
        if (filter != null && !filter.isEmpty()) this.filter = filter;
        if (list != null) {
            this.entries.clear();
            this.entries.addAll(list);
        }
        if (toast != null && !toast.isEmpty()) showToast(toast, isErr);
        if (celeb) {
            int[] pal = {0x34D399, 0xFDE047, 0x38BDF8, 0xFFFFFF};
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 44, pal);
            GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.75f, 1.3f);
        }
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 3400L;
    }

    private static String koName(String rawKey) {
        if (rawKey == null || rawKey.isEmpty()) return "";
        String norm = rawKey.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        Language lang = Language.getInstance();
        String ik = "item.minecraft." + norm;
        if (lang.has(ik)) return lang.getOrDefault(ik);
        String bk = "block.minecraft." + norm;
        if (lang.has(bk)) return lang.getOrDefault(bk);
        return rawKey.replace('_', ' ');
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x8C060D12);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x34D399, 0xFDE047, 0x38BDF8, 24);

        int panelW = Math.min(750, this.width - 24);
        int panelH = Math.min(410, this.height - 34);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 상단 도감 헤더
        GyulUiKit.drawGlassPanel(g, px, py, panelW, 56, 0xDD0D1E22, 0xDD071216, 0xAA34D399, 0xFF34D399);
        float pct = Math.min(100.0f, (ownedCount * 100.0f) / (float) totalCount);
        g.text(this.font, "📖 귤빛마을 대도감 (수집률 " + String.format("%.1f%%", pct) + ")", px + 16, py + 10, 0xFF6EE7B7, true);
        g.text(this.font, "수집 완료: " + String.format("%,d", ownedCount) + " / " + String.format("%,d", totalCount) + "종  ·  마일스톤 50 / 100 / 250 / 500 / 1,000종 보상!",
                px + 16, py + 24, 0xFFCBD5E1, false);
        GyulUiKit.drawProgressBar(g, px + 16, py + 39, panelW - 150, 9, pct / 100.0f, 0xFF10B981, 0xFFFDE047, 0xAA0A1018);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py + 10 && mouseY <= py + 34;
        GyulUiKit.drawPillButton(g, this.font, closeX, py + 10, 24, 24, "✕",
                0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py + 10, 24, 24, this::onClose));

        // 필터 탭 + 인벤토리 일괄 스캔 버튼
        int tabY = py + 64;
        String[][] filters = {{"all", "📚 전체 보기"}, {"done", "✔ 등록 완료"}, {"todo", "❓ 미등록만"}};
        for (int i = 0; i < filters.length; i++) {
            int fx = px + i * 116;
            boolean sel = filters[i][0].equals(filter);
            boolean hov = mouseX >= fx && mouseX <= fx + 108 && mouseY >= tabY && mouseY <= tabY + 26;
            GyulUiKit.drawTabPill(g, this.font, fx, tabY, 108, 26, filters[i][1], 0x10B981, sel, hov);
            final String fk = filters[i][0];
            hits.add(new GyulUiKit.HitRect(fx, tabY, 108, 26, () -> {
                GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.7f, 1.2f);
                GyulbitGachaMod.sendServerCommand("gyul_dex_open 1 " + fk);
            }));
        }

        // 인벤토리 일괄 등록 버튼
        int scanX = px + panelW - 184;
        boolean scanHov = mouseX >= scanX && mouseX <= scanX + 184 && mouseY >= tabY && mouseY <= tabY + 26;
        GyulUiKit.drawPillButton(g, this.font, scanX, tabY, 184, 26, "✨ 인벤토리 원클릭 일괄 등록",
                0xFFD97706, 0xFFB45309, 0xFFFDE047, scanHov, true);
        hits.add(new GyulUiKit.HitRect(scanX, tabY, 184, 26, () -> {
            GyulbitGachaMod.sendServerCommand("gyul_dex_scan");
        }));

        // 도감 그리드 (4열 × 6행 = 24개/페이지)
        int bodyY = tabY + 34;
        int bodyH = panelH - (bodyY - py);
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xCC0B1519, 0xCC060D11, 0x8834D399, 0xFF34D399);

        if (entries.isEmpty()) {
            g.centeredText(this.font, "표시할 도감 항목이 없습니다.", px + panelW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
        } else {
            int cols = 4;
            int rows = 6;
            int gapX = 8;
            int gapY = 6;
            int cw = (panelW - 28 - gapX * (cols - 1)) / cols;
            int ch = (bodyH - 54 - gapY * (rows - 1)) / rows;
            for (int i = 0; i < Math.min(24, entries.size()); i++) {
                DexEntry e = entries.get(i);
                int col = i % cols;
                int row = i / cols;
                int cx = px + 14 + col * (cw + gapX);
                int cy = bodyY + 12 + row * (ch + gapY);

                GyulUiKit.fillRoundedR(g, cx, cy, cw, ch, 7,
                        e.owned() ? 0xCC112A22 : 0xAA141923, e.owned() ? 0xCC0A1A15 : 0xAA0C1018);
                GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, ch, 7, e.owned() ? 0xAA34D399 : 0x44475569);

                String badge = e.owned() ? "✔ " : "❓ ";
                String label = badge + koName(e.key());
                g.text(this.font, GyulUiKit.trimFit(this.font, label, cw - 14),
                        cx + 8, cy + (ch - 8) / 2, e.owned() ? 0xFF86EFAC : 0xFF94A3B8, e.owned());
            }
        }

        // 하단 페이지네이션
        int navY = bodyY + bodyH - 32;
        int midX = px + panelW / 2;
        boolean prevHov = mouseX >= midX - 110 && mouseX <= midX - 42 && mouseY >= navY && mouseY <= navY + 24;
        boolean nextHov = mouseX >= midX + 42 && mouseX <= midX + 110 && mouseY >= navY && mouseY <= navY + 24;
        GyulUiKit.drawPillButton(g, this.font, midX - 110, navY, 68, 24, "◀ 이전",
                0xFF1E293B, 0xFF0F172A, 0xFF34D399, prevHov && page > 1, page > 1);
        GyulUiKit.drawPillButton(g, this.font, midX + 42, navY, 68, 24, "다음 ▶",
                0xFF1E293B, 0xFF0F172A, 0xFF34D399, nextHov && page < maxPage, page < maxPage);
        g.centeredText(this.font, page + " / " + maxPage, midX, navY + 8, 0xFFFDE68A);

        if (page > 1) {
            hits.add(new GyulUiKit.HitRect(midX - 110, navY, 68, 24, () -> {
                GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.7f, 1.1f);
                GyulbitGachaMod.sendServerCommand("gyul_dex_open " + (page - 1) + " " + filter);
            }));
        }
        if (page < maxPage) {
            hits.add(new GyulUiKit.HitRect(midX + 42, navY, 68, 24, () -> {
                GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.7f, 1.25f);
                GyulbitGachaMod.sendServerCommand("gyul_dex_open " + (page + 1) + " " + filter);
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
        if (GyulbitGachaMod.activeCodexScreen == this) {
            GyulbitGachaMod.activeCodexScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
