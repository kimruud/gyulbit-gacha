package kr.gyulbit.gacha;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * 귤빛마을 전용 60fps 초고퀄 모던 RPG / 로블록스 스타일 공용 UI 엔진
 * - 네모난 마인크래프트 기본 UI를 완전히 탈피한 라운드 글래스 패널, 필 버튼, 슬라이딩 탭, 60fps 이징·파티클 제공
 */
public final class GyulUiKit {
    private GyulUiKit() {}

    public record HitRect(int x, int y, int w, int h, Runnable action) {
        public boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    public static final class BurstParticle {
        public float x, y, vx, vy, size, life, maxLife;
        public int col;
    }

    public static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath("gyulbitgacha", "textures/gui/" + name);
    }

    public static void drawFullTex(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0 || tex == null) return;
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0f, 0.0f, w, h, 256, 256, 256, 256);
    }

    public static float easeOutCubic(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        float inv = 1f - c;
        return 1f - inv * inv * inv;
    }

    public static float easeOutBack(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float p = c - 1f;
        return 1f + c3 * p * p * p + c1 * p * p;
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * Math.max(0f, Math.min(1f, t));
    }

    public static String fmt(long v) {
        return NumberFormat.getNumberInstance(Locale.KOREA).format(v);
    }

    public static String trimFit(Font font, String s, int maxW) {
        if (s == null) return "";
        if (font.width(s) <= maxW) return s;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            sb.append(s.charAt(i));
            if (font.width(sb + "..") > maxW) {
                if (sb.length() > 1) sb.setLength(sb.length() - 1);
                break;
            }
        }
        return sb + "..";
    }

    public static int withAlpha(int rgb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }

    /**
     * 부드러운 라운드 코너 직사각형 채우기 (r=2~4px 계단 라운드)
     */
    public static void fillRounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int topCol, int botCol) {
        if (w <= 4 || h <= 4) {
            g.fill(x, y, x + w, y + h, topCol);
            return;
        }
        // 상단 2줄 라운드 컷
        g.fill(x + 2, y, x + w - 2, y + 1, topCol);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, topCol);
        // 본체 그라데이션
        g.fillGradient(x, y + 2, x + w, y + h - 2, topCol, botCol);
        // 하단 2줄 라운드 컷
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, botCol);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, botCol);
    }

    /**
     * 라운드 외곽선 테두리
     */
    public static void drawRoundedBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int col) {
        if (w <= 4 || h <= 4) return;
        g.fill(x + 2, y, x + w - 2, y + 1, col);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, col);
        g.fill(x, y + 2, x + 1, y + h - 2, col);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, col);
        // 4모서리 대각 도트
        g.fill(x + 1, y + 1, x + 2, y + 2, col);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, col);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, col);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, col);
    }

    /**
     * 프리미엄 글래스모피즘 패널 (드롭 섀도우 + 라운드 그라데이션 + 테두리 + 상단 글로우 하이라이트)
     */
    public static void drawGlassPanel(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                      int bgTop, int bgBot, int borderCol, int accentCol) {
        // 부드러운 외곽 그림자
        fillRounded(g, x + 2, y + 3, w, h, 0x55000000, 0x55000000);
        // 본체
        fillRounded(g, x, y, w, h, bgTop, bgBot);
        // 상단 미세 글래스 하이라이트
        g.fill(x + 4, y + 1, x + w - 4, y + 2, withAlpha(0xFFFFFF, 34));
        // 테두리
        drawRoundedBorder(g, x, y, w, h, borderCol);
        // 상단 중앙 포인트 광선
        if (accentCol != 0) {
            int aw = Math.max(24, w / 3);
            int ax = x + (w - aw) / 2;
            g.fill(ax, y, ax + aw, y + 2, accentCol);
        }
    }

    /**
     * 로블록스/RPG 스타일 라운드 필 버튼 (호버 시 미세 부양 + 광택)
     */
    public static void drawPillButton(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
                                      String label, int topCol, int botCol, int borderCol,
                                      boolean hovered, boolean enabled) {
        int dy = (hovered && enabled) ? -1 : 0;
        int cTop = enabled ? topCol : 0xCC2A2E39;
        int cBot = enabled ? botCol : 0xCC1B1E26;
        int cBdr = enabled ? (hovered ? 0xFFFDE68A : borderCol) : 0x66525866;

        // 버튼 그림자
        fillRounded(g, x + 1, y + 2, w, h, 0x66000000, 0x66000000);
        // 버튼 본체
        fillRounded(g, x, y + dy, w, h, cTop, cBot);
        // 상단 글로시 하이라이트
        if (enabled) {
            g.fill(x + 4, y + dy + 1, x + w - 4, y + dy + 2, withAlpha(0xFFFFFF, hovered ? 85 : 45));
        }
        drawRoundedBorder(g, x, y + dy, w, h, cBdr);

        int textCol = enabled ? 0xFFFFFFFF : 0xFF94A3B8;
        g.centeredText(font, trimFit(font, label, w - 8), x + w / 2, y + dy + (h - 8) / 2, textCol);
    }

    /**
     * 모던 필 탭 버튼 (선택 시 하단 글로우 바 + 강조색)
     */
    public static void drawTabPill(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
                                   String label, int accentRgb, boolean selected, boolean hovered) {
        int topCol = selected ? withAlpha(accentRgb, 215) : (hovered ? 0xCC283248 : 0xAA161C2C);
        int botCol = selected ? withAlpha(darken(accentRgb, 0.55f), 235) : (hovered ? 0xCC1E2638 : 0xAA101522);
        int bdrCol = selected ? 0xFFFDE68A : (hovered ? withAlpha(accentRgb, 190) : 0x6664748B);

        fillRounded(g, x, y, w, h, topCol, botCol);
        drawRoundedBorder(g, x, y, w, h, bdrCol);
        if (selected) {
            g.fill(x + 5, y + h - 2, x + w - 5, y + h, 0xFFFFE57F);
        }
        String txt = selected ? "§f§l" + label : (hovered ? "§f" + label : "§7" + label);
        g.centeredText(font, trimFit(font, txt, w - 6), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    /**
     * 라운드 진행 게이지 바
     */
    public static void drawProgressBar(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                       float ratio, int fillLeft, int fillRight, int bgCol) {
        float r = Math.max(0f, Math.min(1f, ratio));
        fillRounded(g, x, y, w, h, bgCol, bgCol);
        int fw = (int) (w * r);
        if (fw >= 4) {
            fillRounded(g, x, y, fw, h, fillLeft, fillRight);
            g.fill(x + 2, y + 1, x + fw - 2, y + 2, 0x55FFFFFF);
        } else if (fw > 0) {
            g.fill(x + 1, y + 1, x + fw + 1, y + h - 1, fillLeft);
        }
        drawRoundedBorder(g, x, y, w, h, 0x66FFFFFF);
    }

    /**
     * 60fps 상승 보케 & 별빛 파티클 배경 연출
     */
    public static void drawAmbientParticles(GuiGraphicsExtractor g, int width, int height,
                                            long openMs, int rgb1, int rgb2, int rgb3, int count) {
        long t = Util.getMillis() - openMs;
        for (int i = 0; i < count; i++) {
            int seed = i * 113 + 31;
            float speed = 0.011f + (i % 6) * 0.0042f;
            float sway = (float) Math.sin(t * 0.0017 + i * 0.87) * 14f;
            int px = (int) ((seed * 37 + sway + width) % (width + 20)) - 10;
            int py = height - (int) ((seed * 23 + t * speed) % (height + 24)) + 10;
            int alpha = 75 + (int) (Math.sin(t * 0.0038 + i * 1.25) * 65);
            alpha = Math.max(18, Math.min(210, alpha));
            int rgb = (i % 3 == 0) ? rgb1 : (i % 3 == 1 ? rgb2 : rgb3);
            int col = withAlpha(rgb, alpha);
            if (i % 4 == 0) {
                g.fill(px, py - 2, px + 1, py + 3, col);
                g.fill(px - 2, py, px + 3, py + 1, col);
            } else {
                int sz = (i % 2 == 0) ? 2 : 3;
                g.fill(px, py, px + sz, py + sz, col);
            }
        }
    }

    /**
     * 60fps 축하 폭죽 파티클 생성
     */
    public static void spawnBurst(List<BurstParticle> list, float cx, float cy, int count, int[] palette) {
        Random rng = new Random();
        for (int i = 0; i < count; i++) {
            BurstParticle p = new BurstParticle();
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float spd = 50f + rng.nextFloat() * 190f;
            p.x = cx + (rng.nextFloat() - 0.5f) * 20f;
            p.y = cy + (rng.nextFloat() - 0.5f) * 14f;
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd - 65f;
            p.size = 2f + rng.nextFloat() * 3f;
            p.col = palette[i % palette.length];
            p.maxLife = 0.65f + rng.nextFloat() * 0.75f;
            p.life = p.maxLife;
            list.add(p);
        }
    }

    public static void updateAndDrawBurst(GuiGraphicsExtractor g, List<BurstParticle> list, float dt) {
        if (list.isEmpty()) return;
        List<BurstParticle> alive = new ArrayList<>(list.size());
        for (BurstParticle p : list) {
            p.life -= dt;
            if (p.life <= 0f) continue;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vy += 210f * dt;
            p.vx *= 0.985f;
            float ratio = p.life / p.maxLife;
            int alpha = (int) (255 * Math.min(1f, ratio * 1.3f));
            int sz = Math.max(1, (int) (p.size * (0.4f + 0.6f * ratio)));
            g.fill((int) p.x, (int) p.y, (int) p.x + sz, (int) p.y + sz, withAlpha(p.col, alpha));
            alive.add(p);
        }
        list.clear();
        list.addAll(alive);
    }

    public static void drawToast(GuiGraphicsExtractor g, Font font, int screenW, String msg, boolean isErr, long untilMs) {
        long rem = untilMs - Util.getMillis();
        if (msg == null || msg.isEmpty() || rem <= 0) return;
        float alpha = rem < 450 ? (rem / 450f) : 1f;
        int tw = Math.min(screenW - 36, Math.max(170, font.width(msg) + 32));
        int tx = (screenW - tw) / 2;
        int ty = 12;
        int bgTop = isErr ? withAlpha(0x7F1D1D, (int) (235 * alpha)) : withAlpha(0x064E3B, (int) (235 * alpha));
        int bgBot = isErr ? withAlpha(0x450A0A, (int) (245 * alpha)) : withAlpha(0x022C22, (int) (245 * alpha));
        int bdr = isErr ? withAlpha(0xFCA5A5, (int) (240 * alpha)) : withAlpha(0x6EE7B7, (int) (240 * alpha));
        fillRounded(g, tx, ty, tw, 24, bgTop, bgBot);
        drawRoundedBorder(g, tx, ty, tw, 24, bdr);
        g.centeredText(font, msg, screenW / 2, ty + 8, withAlpha(0xFFFFFF, (int) (255 * alpha)));
    }

    public static int darken(int rgb, float factor) {
        int r = (int) (((rgb >> 16) & 0xFF) * factor);
        int gr = (int) (((rgb >> 8) & 0xFF) * factor);
        int b = (int) ((rgb & 0xFF) * factor);
        return (r << 16) | (gr << 8) | b;
    }
}
