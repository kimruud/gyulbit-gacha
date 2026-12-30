package kr.gyulbit.gacha;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 귤빛마을 AAA 왕립 대도감 60fps UI (도감.sk 100% 연동)
 * - 황금 날개 크레스트 헤더 + 실제 아이템/블록 텍스처 아이콘 자동 렌더링 + 이중 골드 벨벳 슬롯
 */
public class CodexScreen extends Screen {
    public record DexEntry(String key, boolean owned) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_codex.png");
    private static final Identifier TEX_BANNER = GyulUiKit.tex("ui_crest_banner.png");
    private static final Identifier TEX_NONE = Identifier.fromNamespaceAndPath("gyulbitgacha", "none");

    private final List<DexEntry> entries = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> particles = new ArrayList<>();
    private final Map<String, Identifier> iconCache = new HashMap<>();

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
            GyulUiKit.spawnBurst(particles, this.width * 0.5f, this.height * 0.45f, 48, pal);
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

    private Identifier resolveItemTex(String rawKey) {
        if (rawKey == null || rawKey.isEmpty()) return null;
        String norm = rawKey.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        Identifier cached = iconCache.get(norm);
        if (cached != null) return cached.equals(TEX_NONE) ? null : cached;

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getResourceManager() != null) {
            Identifier itemId = Identifier.fromNamespaceAndPath("minecraft", "textures/item/" + norm + ".png");
            if (mc.getResourceManager().getResource(itemId).isPresent()) {
                iconCache.put(norm, itemId);
                return itemId;
            }
            Identifier blockId = Identifier.fromNamespaceAndPath("minecraft", "textures/block/" + norm + ".png");
            if (mc.getResourceManager().getResource(blockId).isPresent()) {
                iconCache.put(norm, blockId);
                return blockId;
            }
        }
        iconCache.put(norm, TEX_NONE);
        return null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        float elapsed = (now - openMs) / 1000.0f;
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x6E040C10, 0xB003080C);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0x34D399, 0xFDE68A, 0x38BDF8, 28);

        int panelW = Math.min(760, this.width - 28);
        int panelH = Math.min(420, this.height - 24);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 황금 날개 크레스트 헤더
        int banW = Math.min(this.width - 8, panelW + 74);
        GyulUiKit.drawFullTex(g, TEX_BANNER, (this.width - banW) / 2, py - 8, banW, 80);

        float pct = Math.min(100.0f, (ownedCount * 100.0f) / (float) totalCount);
        g.centeredText(this.font, "✦  귤빛마을 왕립 대도감  ·  수집률 " + String.format("%.1f%%", pct) + "  ✦",
                this.width / 2, py + 15, 0xFFFDE68A);
        g.centeredText(this.font, "수집 완료  " + String.format("%,d", ownedCount) + " / " + String.format("%,d", totalCount) + "종   ·   마일스톤 50 / 100 / 250 / 500 / 1,000종",
                this.width / 2, py + 29, 0xFFD1FAE5);
        int barW = Math.min(420, panelW - 220);
        GyulUiKit.drawProgressBar(g, (this.width - barW) / 2, py + 44, barW, 8, pct / 100.0f, 0xFF10B981, 0xFFFDE047, 0xCC061014);

        int closeX = px + panelW - 28;
        int closeY = py + 18;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= closeY && mouseY <= closeY + 24;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 24, 24, "✕",
                0xFF7F1D1D, 0xFF450A0A, 0xFFFCA5A5, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 24, 24, this::onClose));

        // 필터 탭 + 원클릭 일괄 등록
        int tabY = py + 76;
        String[][] filters = {{"all", "📚 전체 보기"}, {"done", "✦ 등록 완료"}, {"todo", "◈ 미등록만"}};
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

        int scanX = px + panelW - 188;
        boolean scanHov = mouseX >= scanX && mouseX <= scanX + 188 && mouseY >= tabY && mouseY <= tabY + 26;
        GyulUiKit.drawPillButton(g, this.font, scanX, tabY, 188, 26, "✨ 인벤토리 원클릭 일괄 등록",
                0xFFD97706, 0xFF92400E, 0xFFFDE68A, scanHov, true);
        hits.add(new GyulUiKit.HitRect(scanX, tabY, 188, 26, () -> GyulbitGachaMod.sendServerCommand("gyul_dex_scan")));

        // 럭셔리 벨벳 도감 패널 (4열 × 6행 = 24슬롯, 실제 아이템 아이콘 포함)
        int bodyY = tabY + 34;
        int bodyH = panelH - (bodyY - py);
        GyulUiKit.drawGlassPanel(g, px, bodyY, panelW, bodyH, 0xD4091519, 0xD4050C0F, 0xAAFDE68A, 0xFFFDE047);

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
                boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + ch;

                int bg1 = e.owned() ? 0xDD0F2B23 : 0xCC121622;
                int bg2 = e.owned() ? 0xDD081914 : 0xCC0A0D16;
                int bdr = e.owned() ? (hov ? 0xFFFDE68A : 0xBB34D399) : (hov ? 0x8894A3B8 : 0x44475569);
                GyulUiKit.fillRoundedR(g, cx, cy, cw, ch, 7, bg1, bg2);
                GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, ch, 7, bdr);

                // 좌측 아이템 보석 받침 + 실제 마인크래프트 아이콘!
                int iconBox = Math.min(ch - 8, 22);
                int ix = cx + 6;
                int iy = cy + (ch - iconBox) / 2;
                GyulUiKit.fillRoundedR(g, ix, iy, iconBox, iconBox, 5,
                        e.owned() ? 0xCC133A2E : 0xAA0C101A, 0xCC06090F);
                GyulUiKit.drawRoundedBorderR(g, ix, iy, iconBox, iconBox, 5,
                        e.owned() ? 0x99FDE68A : 0x44475569);

                Identifier tex = resolveItemTex(e.key());
                if (tex != null) {
                    int pad = Math.max(2, (iconBox - 16) / 2);
                    GyulUiKit.drawFullTex(g, tex, ix + pad, iy + pad, iconBox - pad * 2, iconBox - pad * 2);
                } else {
                    g.centeredText(this.font, e.owned() ? "✦" : "?", ix + iconBox / 2, iy + iconBox / 2 - 4,
                            e.owned() ? 0xFFFDE68A : 0xFF64748B);
                }

                // 아이템 한글명 + 상태 뱃지
                String name = koName(e.key());
                int textX = ix + iconBox + 7;
                int maxTextW = cw - (iconBox + 28);
                g.text(this.font, GyulUiKit.trimFit(this.font, name, maxTextW),
                        textX, cy + (ch - 8) / 2, e.owned() ? 0xFFF8FAFC : 0xFF94A3B8, e.owned());
                String st = e.owned() ? "✔" : "·";
                g.text(this.font, st, cx + cw - 12, cy + (ch - 8) / 2, e.owned() ? 0xFF34D399 : 0xFF475569, e.owned());
            }
        }

        // 하단 페이지네이션
        int navY = bodyY + bodyH - 32;
        int midX = px + panelW / 2;
        boolean prevHov = mouseX >= midX - 110 && mouseX <= midX - 42 && mouseY >= navY && mouseY <= navY + 24;
        boolean nextHov = mouseX >= midX + 42 && mouseX <= midX + 110 && mouseY >= navY && mouseY <= navY + 24;
        GyulUiKit.drawPillButton(g, this.font, midX - 110, navY, 68, 24, "◀ 이전",
                0xCC131C26, 0xCC090F16, 0xFFFDE68A, prevHov && page > 1, page > 1);
        GyulUiKit.drawPillButton(g, this.font, midX + 42, navY, 68, 24, "다음 ▶",
                0xCC131C26, 0xCC090F16, 0xFFFDE68A, nextHov && page < maxPage, page < maxPage);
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
