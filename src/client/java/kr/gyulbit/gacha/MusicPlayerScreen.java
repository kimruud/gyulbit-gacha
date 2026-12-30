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
 * 귤빛마을 스트리밍 뮤직 앱 스타일 60fps 플레이리스트 UI (시네마틱.sk BGM 100% 실시간 연동)
 * - 회전하는 네온 LP 바이닐 디스크 + 24밴드 실시간 이퀄라이저 스펙트럼 + 재생/이전/다음/정지/반복·셔플/볼륨 컨트롤
 */
public class MusicPlayerScreen extends Screen {
    public record TrackEntry(int id, String title, String credit, int durationSec) {}

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_music.png");

    private final List<TrackEntry> tracks = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();

    private int playingId = 0; // 0 = 정지
    private String mode = "repeat_all"; // repeat_all | repeat_one | shuffle | single
    private int volume = 70;
    private long playStartMs = Util.getMillis();

    private final long openMs = Util.getMillis();
    private String toastMsg = "";
    private long toastUntilMs = 0;

    private static final int[] TRACK_ACCENTS = {
            0xFFF97316, 0xFF38BDF8, 0xFFA855F7, 0xFF10B981, 0xFFEC4899, 0xFFF59E0B, 0xFF6366F1
    };

    public MusicPlayerScreen(int playingId, String mode, int volume, List<TrackEntry> list) {
        super(Component.literal("귤빛 뮤직 플레이어"));
        syncState(playingId, mode, volume, list, "");
    }

    public void syncState(int playingId, String mode, int volume, List<TrackEntry> list, String toast) {
        if (this.playingId != playingId && playingId > 0) {
            this.playStartMs = Util.getMillis();
        }
        this.playingId = playingId;
        if (mode != null && !mode.isEmpty()) this.mode = mode;
        this.volume = Math.max(0, Math.min(100, volume));
        if (list != null && !list.isEmpty()) {
            this.tracks.clear();
            this.tracks.addAll(list);
        }
        if (toast != null && !toast.isEmpty()) {
            this.toastMsg = toast;
            this.toastUntilMs = Util.getMillis() + 3000L;
        }
    }

    private TrackEntry currentTrack() {
        for (TrackEntry t : tracks) {
            if (t.id() == playingId) return t;
        }
        return null;
    }

    private String fmtTime(int sec) {
        int s = Math.max(0, sec);
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private String modeLabel() {
        return switch (mode) {
            case "repeat_all" -> "🔁 전체 반복";
            case "repeat_one" -> "🔂 한 곡 반복";
            case "shuffle" -> "🔀 랜덤 재생";
            default -> "➡ 1회 재생";
        };
    }

    private int currentAccent() {
        if (playingId >= 1 && playingId <= TRACK_ACCENTS.length) {
            return TRACK_ACCENTS[playingId - 1];
        }
        return 0xFFF97316;
    }

    /**
     * 60fps 회전하는 네온 바이닐 레코드(LP) 렌더링
     */
    private void drawVinylDisc(GuiGraphicsExtractor g, int cx, int cy, int r, float t, boolean playing, int accent) {
        // 외곽 네온 글로우
        GyulUiKit.fillEllipseHalo(g, cx, cy, r + 14, r + 14, GyulUiKit.withAlpha(accent, playing ? 0x44 : 0x1E));
        // 검은 LP 판
        GyulUiKit.fillEllipseHalo(g, cx, cy, r, r, 0xFF0E1018);
        // LP 그루브 링
        GyulUiKit.fillEllipseHalo(g, cx, cy, r - 6, r - 6, 0xFF171B28);
        GyulUiKit.fillEllipseHalo(g, cx, cy, r - 12, r - 12, 0xFF0F121C);
        GyulUiKit.fillEllipseHalo(g, cx, cy, r - 18, r - 18, 0xFF191F2E);
        // 회전하는 빛 반사 점 (LP 회전감!)
        float angle = playing ? (t * 2.2f) : 0.6f;
        for (int i = 0; i < 6; i++) {
            float a = angle + i * 1.0472f;
            int dx = (int) (Math.cos(a) * (r - 12));
            int dy = (int) (Math.sin(a) * (r - 12));
            g.fill(cx + dx - 2, cy + dy - 2, cx + dx + 2, cy + dy + 2,
                    GyulUiKit.withAlpha(accent, playing ? 0xCC : 0x55));
        }
        // 중앙 앨범 라벨
        GyulUiKit.fillEllipseHalo(g, cx, cy, r / 2 - 2, r / 2 - 2, accent);
        GyulUiKit.fillEllipseHalo(g, cx, cy, r / 2 - 8, r / 2 - 8, GyulUiKit.darken(accent, 0.55f));
        // 스핀들 홀
        GyulUiKit.fillEllipseHalo(g, cx, cy, 5, 5, 0xFF0B0E17);
        g.centeredText(this.font, playing ? "♪" : "⏸", cx, cy - 4, 0xFFFFFFFF);
    }

    /**
     * 60fps 24밴드 네온 오디오 이퀄라이저 스펙트럼
     */
    private void drawEqualizer(GuiGraphicsExtractor g, int x, int y, int w, int h, float t, boolean playing, int accent) {
        int bars = 24;
        int gap = 3;
        int bw = Math.max(3, (w - (bars - 1) * gap) / bars);
        int startX = x + (w - (bars * bw + (bars - 1) * gap)) / 2;
        for (int i = 0; i < bars; i++) {
            float wave;
            if (playing) {
                wave = (float) (0.22
                        + 0.38 * Math.abs(Math.sin(t * 4.8 + i * 0.55))
                        + 0.30 * Math.abs(Math.cos(t * 7.2 - i * 0.85)));
                // 중앙 쪽이 살짝 더 높게 (실제 음악 스펙트럼 느낌)
                float centerBias = 1.0f - Math.abs(i - bars / 2.0f) / (bars * 0.7f);
                wave = Math.min(1.0f, wave * (0.65f + 0.5f * centerBias));
            } else {
                wave = 0.10f;
            }
            int bh = Math.max(3, (int) (h * wave));
            int bx = startX + i * (bw + gap);
            int by = y + h - bh;
            int colTop = playing ? 0xFFFDE047 : 0xFF475569;
            int colBot = playing ? accent : 0xFF1E293B;
            g.fillGradient(bx, by, bx + bw, y + h, colTop, colBot);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float elapsed = (now - openMs) / 1000.0f;
        hits.clear();

        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x92060812);
        int accent = currentAccent();
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, accent & 0xFFFFFF, 0xEC4899, 0x38BDF8, 20);

        int panelW = Math.min(730, this.width - 28);
        int panelH = Math.min(410, this.height - 38);
        int px = (this.width - panelW) / 2;
        int py = (this.height - panelH) / 2;

        // 상단 뮤직 앱 헤더
        GyulUiKit.drawGlassPanel(g, px, py, panelW, 42, 0xDD111320, 0xDD090B14, GyulUiKit.withAlpha(accent, 0xAA), accent);
        g.text(this.font, "♪ 귤빛 뮤직 (GYULBIT MUSIC)", px + 16, py + 10, 0xFFFFFFFF, true);
        g.text(this.font, "감귤댕의 아지트 · 김루드 오리지널 OST 플레이리스트", px + 16, py + 24, 0xFFCBD5E1, false);

        int closeX = px + panelW - 34;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 24 && mouseY >= py + 9 && mouseY <= py + 33;
        GyulUiKit.drawPillButton(g, this.font, closeX, py + 9, 24, 24, "✕",
                0xFF991B1B, 0xFF7F1D1D, 0xFFF87171, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, py + 9, 24, 24, this::onClose));

        int bodyY = py + 50;
        int bodyH = panelH - 50;
        int leftW = (int) (panelW * 0.48f);
        int rightW = panelW - leftW - 10;
        int rx = px + leftW + 10;

        // ================= 왼쪽: Now Playing 플레이어 카드 =================
        GyulUiKit.drawGlassPanel(g, px, bodyY, leftW, bodyH, 0xD8121422, 0xD8080A13, GyulUiKit.withAlpha(accent, 0x99), accent);

        TrackEntry cur = currentTrack();
        boolean playing = (cur != null);

        // 회전 바이닐 LP
        int discCx = px + leftW / 2;
        int discCy = bodyY + 72;
        drawVinylDisc(g, discCx, discCy, 48, elapsed, playing, accent);

        // 곡 제목 & 아티스트 크레딧
        String title = playing ? cur.title() : "재생 중인 곡 없음";
        String sub = playing ? cur.credit() : "오른쪽 플레이리스트에서 곡을 선택하세요!";
        g.centeredText(this.font, GyulUiKit.trimFit(this.font, title, leftW - 24), discCx, bodyY + 132, 0xFFFFFFFF);
        g.centeredText(this.font, GyulUiKit.trimFit(this.font, sub, leftW - 24), discCx, bodyY + 148, 0xFF94A3B8);

        // 실시간 24밴드 이퀄라이저
        drawEqualizer(g, px + 24, bodyY + 168, leftW - 48, 36, elapsed, playing, accent);

        // 재생 진행 바
        int barX = px + 22;
        int barW = leftW - 44;
        int barY = bodyY + 214;
        int dur = playing ? Math.max(1, cur.durationSec()) : 0;
        int curSec = playing ? (int) (((now - playStartMs) / 1000L) % dur) : 0;
        float prog = playing ? Math.min(1.0f, (float) curSec / (float) dur) : 0f;

        GyulUiKit.drawProgressBar(g, barX, barY, barW, 6, prog, accent, 0xFFFDE047, 0xAA0F172A);
        g.text(this.font, fmtTime(curSec), barX, barY + 10, 0xFFCBD5E1, false);
        String durStr = fmtTime(dur);
        g.text(this.font, durStr, barX + barW - this.font.width(durStr), barY + 10, 0xFF94A3B8, false);

        // 메인 트랜스포트 컨트롤 (⏮  ▶/⏹  ⏭)
        int ctrlY = barY + 28;
        int mainBtnW = 76;
        int sideBtnW = 54;
        int totalCtrlW = sideBtnW * 2 + mainBtnW + 16;
        int ctrlX = discCx - totalCtrlW / 2;

        boolean prevHov = mouseX >= ctrlX && mouseX <= ctrlX + sideBtnW && mouseY >= ctrlY && mouseY <= ctrlY + 32;
        GyulUiKit.drawPillButton(g, this.font, ctrlX, ctrlY, sideBtnW, 32, "⏮ 이전",
                0xFF1E293B, 0xFF0F172A, 0xFF64748B, prevHov, true);
        hits.add(new GyulUiKit.HitRect(ctrlX, ctrlY, sideBtnW, 32, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.15f);
            GyulbitGachaMod.sendServerCommand("gyul_bgm_action prev");
        }));

        int playX = ctrlX + sideBtnW + 8;
        boolean playHov = mouseX >= playX && mouseX <= playX + mainBtnW && mouseY >= ctrlY && mouseY <= ctrlY + 32;
        GyulUiKit.drawPillButton(g, this.font, playX, ctrlY, mainBtnW, 32,
                playing ? "⏹ 정지" : "▶ 재생",
                playing ? 0xFFDC2626 : accent, playing ? 0xFF991B1B : GyulUiKit.darken(accent, 0.7f),
                0xFFFFFFFF, playHov, true);
        hits.add(new GyulUiKit.HitRect(playX, ctrlY, mainBtnW, 32, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.65f, 1.25f);
            GyulbitGachaMod.sendServerCommand(playing ? "gyul_bgm_action stop" : "gyul_bgm_action play 1");
        }));

        int nextX = playX + mainBtnW + 8;
        boolean nextHov = mouseX >= nextX && mouseX <= nextX + sideBtnW && mouseY >= ctrlY && mouseY <= ctrlY + 32;
        GyulUiKit.drawPillButton(g, this.font, nextX, ctrlY, sideBtnW, 32, "다음 ⏭",
                0xFF1E293B, 0xFF0F172A, 0xFF64748B, nextHov, true);
        hits.add(new GyulUiKit.HitRect(nextX, ctrlY, sideBtnW, 32, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.2f);
            GyulbitGachaMod.sendServerCommand("gyul_bgm_action next");
        }));

        // 하단 모드 전환 + 볼륨 조절 바
        int botY = ctrlY + 42;
        int modeW = 114;
        boolean modeHov = mouseX >= barX && mouseX <= barX + modeW && mouseY >= botY && mouseY <= botY + 26;
        GyulUiKit.drawPillButton(g, this.font, barX, botY, modeW, 26, modeLabel(),
                0xFF1E293B, 0xFF0F172A, accent, modeHov, true);
        hits.add(new GyulUiKit.HitRect(barX, botY, modeW, 26, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.3f);
            GyulbitGachaMod.sendServerCommand("gyul_bgm_action mode");
        }));

        // 볼륨 - / 수치 / +
        int volX = barX + modeW + 10;
        int volAreaW = barW - modeW - 10;
        boolean vDownHov = mouseX >= volX && mouseX <= volX + 28 && mouseY >= botY && mouseY <= botY + 26;
        GyulUiKit.drawPillButton(g, this.font, volX, botY, 28, 26, "🔉",
                0xFF1E293B, 0xFF0F172A, 0xFF38BDF8, vDownHov, true);
        hits.add(new GyulUiKit.HitRect(volX, botY, 28, 26, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 0.9f);
            GyulbitGachaMod.sendServerCommand("gyul_bgm_action voldown");
        }));

        int vUpX = volX + volAreaW - 28;
        boolean vUpHov = mouseX >= vUpX && mouseX <= vUpX + 28 && mouseY >= botY && mouseY <= botY + 26;
        GyulUiKit.drawPillButton(g, this.font, vUpX, botY, 28, 26, "🔊",
                0xFF1E293B, 0xFF0F172A, 0xFF38BDF8, vUpHov, true);
        hits.add(new GyulUiKit.HitRect(vUpX, botY, 28, 26, () -> {
            GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, 1.2f);
            GyulbitGachaMod.sendServerCommand("gyul_bgm_action volup");
        }));

        g.centeredText(this.font, "볼륨 " + volume + "%", volX + volAreaW / 2, botY + 9, 0xFFE2E8F0);

        // ================= 오른쪽: 전체 플레이리스트 =================
        GyulUiKit.drawGlassPanel(g, rx, bodyY, rightW, bodyH, 0xD20E121E, 0xD2080B14, 0x7794A3B8, 0xFFCBD5E1);
        g.text(this.font, "🎧 수록곡 플레이리스트 (" + tracks.size() + "곡)", rx + 14, bodyY + 13, 0xFFFDE68A, true);

        int ty = bodyY + 34;
        int rowH = Math.max(40, (bodyH - 44) / Math.max(1, tracks.size()));
        for (int i = 0; i < tracks.size(); i++) {
            TrackEntry tr = tracks.get(i);
            boolean isNow = (tr.id() == playingId);
            boolean hov = mouseX >= rx + 10 && mouseX <= rx + rightW - 10 && mouseY >= ty && mouseY <= ty + rowH - 5;
            int trCol = TRACK_ACCENTS[i % TRACK_ACCENTS.length];

            GyulUiKit.fillRoundedR(g, rx + 10, ty, rightW - 20, rowH - 5, 8,
                    isNow ? 0xCC231838 : (hov ? 0xBB1E293B : 0xAA111827),
                    isNow ? 0xCC140E22 : 0xAA0B0F1A);
            GyulUiKit.drawRoundedBorderR(g, rx + 10, ty, rightW - 20, rowH - 5, 8,
                    isNow ? trCol : (hov ? 0xAA94A3B8 : 0x33334155));

            // 트랙 번호 / 재생 아이콘
            String numBadge = isNow ? "▶" : String.format("%02d", tr.id());
            g.text(this.font, numBadge, rx + 20, ty + (rowH - 5) / 2 - 4, isNow ? trCol : 0xFF64748B, true);

            // 곡 제목 & 크레딧
            g.text(this.font, GyulUiKit.trimFit(this.font, tr.title(), rightW - 105),
                    rx + 42, ty + 6, isNow ? 0xFFFDE047 : 0xFFF8FAFC, isNow);
            g.text(this.font, GyulUiKit.trimFit(this.font, tr.credit(), rightW - 105),
                    rx + 42, ty + 20, 0xFF94A3B8, false);

            // 길이
            String dStr = fmtTime(tr.durationSec());
            int dw = this.font.width(dStr);
            g.text(this.font, dStr, rx + rightW - 20 - dw, ty + (rowH - 5) / 2 - 4,
                    isNow ? 0xFF86EFAC : 0xFF94A3B8, false);

            final int tid = tr.id();
            hits.add(new GyulUiKit.HitRect(rx + 10, ty, rightW - 20, rowH - 5, () -> {
                GyulbitGachaMod.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7f, 1.3f);
                GyulbitGachaMod.sendServerCommand("gyul_bgm_action play " + tid);
            }));

            ty += rowH;
        }

        if (now < toastUntilMs && !toastMsg.isEmpty()) {
            GyulUiKit.drawToast(g, this.font, this.width, toastMsg, false, toastUntilMs);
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
        if (GyulbitGachaMod.activeMusicScreen == this) {
            GyulbitGachaMod.activeMusicScreen = null;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
