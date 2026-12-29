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
 * 귤빛마을 비주얼 가이드북 / 튜토리얼 매뉴얼 UI (한 장씩 넘기는 60fps 슬라이드 북)
 * - 기존 복잡한 튜토리얼 대신 깔끔하게 한 장씩 넘기며 서버 핵심 시스템을 익히는 매뉴얼
 */
public class ManualScreen extends Screen {
    private static final Identifier TEX_BG = GyulUiKit.tex("bg_manual_book.png");

    private record GuidePage(String badge, String title, String subtitle, int accentRgb, String[] bullets, String tip) {}

    private static final List<GuidePage> PAGES = List.of(
            new GuidePage(
                    "CHAPTER 01", "🍊 귤빛마을에 오신 걸 환영해요!",
                    "힐링 농사 · 부동산 · RPG · 생활 콘텐츠가 어우러진 귤빛마을", 0xFFFB923C,
                    new String[]{
                            "§6✦ §f언제 어디서나 §eShift + F §f키로 서버 통합 메뉴를 열 수 있어요.",
                            "§a✦ §f매일 접속하면 §e출석체크 캘린더§f에서 소지금과 광물 보상을 받아요.",
                            "§b✦ §f초반엔 §e퀘스트 도감(/퀘스트)§f을 따라가면 돈과 경험치가 쑥쑥 쌓여요.",
                            "§d✦ §f궁금한 점이나 버그는 언제든 §e문의 시스템§f으로 바로 남겨주세요!"
                    },
                    "TIP · 다음 버튼을 눌러 귤빛마을 핵심 가이드 6장을 30초 만에 확인해보세요!"
            ),
            new GuidePage(
                    "CHAPTER 02", "🌾 농사 · 커스텀 화분 · 3D 농기계",
                    "일반 작물부터 고수익 커스텀 작물, 자동 스프링클러 & 대형 농기계까지!", 0xFF22C55E,
                    new String[]{
                            "§a✦ §f통합 상점의 §e[농사 → 커스텀 작물/화분]§f에서 재배 화분과 씨앗을 구매하세요.",
                            "§b✦ §f스프링클러를 설치하면 주변 화분과 밭에 §e자동 급수 + 성장 촉진§f이 적용돼요.",
                            "§6✦ §f트랙터·콤바인·파종기 같은 §e3D 농기계§f로 넓은 농장을 한 번에 작업할 수 있어요.",
                            "§e✦ §f수확한 작물은 §e시세판§f을 확인하고 비쌀 때 팔면 수익이 크게 올라가요!"
                    },
                    "TIP · 화분 회수는 Shift + 좌클릭! 농기계 연료는 기름통으로 채워주세요."
            ),
            new GuidePage(
                    "CHAPTER 03", "🛒 통합 상점 & 🏛 귤빛 중앙은행",
                    "NPC 한 곳에서 모든 쇼핑을, 화면 입력으로 간편하게 은행 업무를!", 0xFFF59E0B,
                    new String[]{
                            "§e✦ §f광장 상점 NPC를 우클릭하면 §e2단 카테고리 통합 상점§f이 열려요.",
                            "§a✦ §f상단 검색창으로 원하는 아이템을 바로 찾고, 수량을 입력해 구매/판매하세요.",
                            "§6✦ §f§e귤빛은행(/은행 또는 은행 NPC)§f에서 입금·출금·송금·적금·대출을 한 번에!",
                            "§b✦ §f은행 계좌에 돈을 넣어두면 집·농장 임대 연장 시 자동으로 안전하게 출금돼요."
                    },
                    "TIP · 채팅창에 명령어를 치지 않아도 화면 입력칸에서 바로 금액을 적을 수 있어요!"
            ),
            new GuidePage(
                    "CHAPTER 04", "🏠 내 집 · 건물 · 부동산 시스템",
                    "나만의 땅을 분양·임대하고 꾸미며, 건물주가 되어 수익을 올려보세요!", 0xFF38BDF8,
                    new String[]{
                            "§b✦ §f부동산 구역에 들어가면 §e일세·주세·매매 가격§f이 자동으로 안내돼요.",
                            "§a✦ §f계약한 집은 원하는 스타일로 자유롭게 건축하고, 친구를 초대할 수 있어요.",
                            "§e✦ §f§e/집티피 · /농장티피 · /건물티피§f로 언제든 내 공간으로 순간이동!",
                            "§c✦ §f주의! 일세·주세 유예기간이 끝나면 자동 철거되니 디코 알림을 켜두세요."
                    },
                    "TIP · 디스코드 계정을 연동하면 계약 만료/대출 알림을 오프라인 DM으로 받아볼 수 있어요!"
            ),
            new GuidePage(
                    "CHAPTER 05", "⚔ 대장간 · 특제 요리 · 오락실 · 뽑기",
                    "농사만 지으면 심심하니까! RPG 강화, 5초 요리, 보물 소환까지!", 0xFFF43F5E,
                    new String[]{
                            "§c✦ §f§e대장간§f에서 장비를 수리하거나 더 강력한 등급으로 강화할 수 있어요.",
                            "§6✦ §f§e특제 요리§f로 다양한 버프 요리를 직접 제작해 생활 효율을 높이세요.",
                            "§d✦ §f§e보물 소환(뽑기)§f에서는 플라이 이용권, 귀여운 펫, 신화 곡괭이가 등장해요.",
                            "§b✦ §f여유가 생기면 §e오락실 & 귤빛 주크박스§f에서 친구들과 신나게 놀아보세요!"
                    },
                    "TIP · 뽑기 1회마다 쌓이는 '소환의 증표'로 천장 확정 보상도 교환할 수 있어요!"
            ),
            new GuidePage(
                    "CHAPTER 06", "✨ 단축키 & 필수 명령어 요약",
                    "이것만 알면 귤빛마을 적응 100% 완료! 이제 모험을 시작해볼까요?", 0xFFA855F7,
                    new String[]{
                            "§e✦ §f§lShift + F §7: 통합 메인 메뉴 (은행·부동산·워프·퀘스트 등)",
                            "§a✦ §f§l/상점  /은행  /퀘스트  /출석 §7: 주요 UI 즉시 열기",
                            "§b✦ §f§l/집티피  /농장티피  /건물티피 §7: 내 부동산으로 빠른 이동",
                            "§d✦ §f§l/매뉴얼 §7: 이 가이드북을 언제든지 다시 펼쳐보기"
                    },
                    "준비되셨나요? 아래 [귤빛마을 시작하기!] 버튼을 눌러 여정을 시작하세요!"
            )
    );

    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> burstParticles = new ArrayList<>();

    private int pageIdx = 0;
    private long pageSwitchMs = Util.getMillis();
    private int slideDir = 1;

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;

    public ManualScreen() {
        super(Component.literal("귤빛마을 가이드북"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        if (GyulbitGachaMod.activeManualScreen == this) {
            GyulbitGachaMod.activeManualScreen = null;
        }
    }

    private void goPage(int next) {
        if (next < 0 || next >= PAGES.size() || next == pageIdx) return;
        slideDir = (next > pageIdx) ? 1 : -1;
        pageIdx = next;
        pageSwitchMs = Util.getMillis();
        GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.85f, 1.15f);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x55140C08, 0xAA0C0806);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE047, 0xFB923C, 0xFFFFFF, 44);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        float openProg = GyulUiKit.easeOutCubic((now - openMs) / 280f);
        float slideProg = GyulUiKit.easeOutCubic((now - pageSwitchMs) / 220f);
        int yOff = (int) ((1f - openProg) * 16f);
        int slideX = (int) ((1f - slideProg) * 22f * slideDir);

        int frameW = Math.min(this.width - 32, 468);
        int frameH = Math.min(this.height - 28, 268);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2 + yOff;

        GuidePage p = PAGES.get(pageIdx);

        // 메인 스토리북 프레임
        GyulUiKit.drawGlassPanel(g, fx, fy, frameW, frameH, 0xEC1B1511, 0xF4110D0A, GyulUiKit.withAlpha(p.accentRgb(), 220), p.accentRgb());

        // 상단 챕터 뱃지 + 닫기
        GyulUiKit.fillRounded(g, fx + 16, fy + 12, 82, 16, GyulUiKit.withAlpha(p.accentRgb(), 210), GyulUiKit.withAlpha(GyulUiKit.darken(p.accentRgb(), 0.6f), 220));
        g.centeredText(this.font, "§f§l" + p.badge(), fx + 57, fy + 16, 0xFFFFFFFF);
        g.text(this.font, "§7귤빛마을 공식 가이드북", fx + 106, fy + 16, 0xFFCBD5E1, false);

        int closeX = fx + frameW - 26;
        int closeY = fy + 10;
        boolean closeH = mouseX >= closeX && mouseX <= closeX + 18 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 18, 18, "✕", 0xDD991B1B, 0xDD5B1010, 0xFFFCA5A5, closeH, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 18, 18, this::onClose));

        // 슬라이드 애니메이션 적용 콘텐츠 영역
        int cx = fx + 16 + slideX;
        int cw = frameW - 32;

        g.text(this.font, "§f§l" + p.title(), cx, fy + 38, 0xFFFFFFFF, true);
        g.text(this.font, GyulUiKit.trimFit(this.font, "§e" + p.subtitle(), cw), cx, fy + 52, 0xFFFDE68A, false);
        g.fill(fx + 16, fy + 66, fx + frameW - 16, fy + 67, GyulUiKit.withAlpha(p.accentRgb(), 120));

        // 4개 본문 카드
        int listY = fy + 74;
        for (int i = 0; i < p.bullets().length; i++) {
            int by = listY + i * 26;
            GyulUiKit.fillRounded(g, cx, by, cw, 22, 0xAA251D17, 0xBB19130F);
            GyulUiKit.drawRoundedBorder(g, cx, by, cw, 22, 0x44FDE68A);
            g.text(this.font, GyulUiKit.trimFit(this.font, p.bullets()[i], cw - 16), cx + 10, by + 7, 0xFFFFFFFF, false);
        }

        // 하단 팁 배너
        int tipY = fy + frameH - 64;
        GyulUiKit.fillRounded(g, fx + 16, tipY, cw, 20, 0xAA2C2014, 0xAA1F160E);
        GyulUiKit.drawRoundedBorder(g, fx + 16, tipY, cw, 20, GyulUiKit.withAlpha(p.accentRgb(), 130));
        g.centeredText(this.font, GyulUiKit.trimFit(this.font, "§f" + p.tip(), cw - 12), fx + frameW / 2, tipY + 6, 0xFFFDE68A);

        // 하단 네비게이션 (이전 / 페이지 도트 / 다음 or 시작하기)
        int navY = fy + frameH - 34;
        boolean hasPrev = pageIdx > 0;
        boolean isLast = pageIdx == PAGES.size() - 1;

        boolean prevH = mouseX >= fx + 16 && mouseX <= fx + 96 && mouseY >= navY && mouseY <= navY + 22;
        GyulUiKit.drawPillButton(g, this.font, fx + 16, navY, 80, 22, "◀ 이전 장", 0xCC33261A, 0xCC1E160F, 0xAAFB923C, prevH, hasPrev);
        if (hasPrev) hits.add(new GyulUiKit.HitRect(fx + 16, navY, 80, 22, () -> goPage(pageIdx - 1)));

        // 페이지 인디케이터 도트 (클릭 이동 지원!)
        int dotGap = 14;
        int totalDotW = (PAGES.size() - 1) * dotGap + 10;
        int dotStartX = fx + (frameW - totalDotW) / 2;
        for (int i = 0; i < PAGES.size(); i++) {
            int dx = dotStartX + i * dotGap;
            int dy = navY + 7;
            boolean active = (i == pageIdx);
            int dCol = active ? p.accentRgb() : 0x6694A3B8;
            int dw = active ? 10 : 6;
            GyulUiKit.fillRounded(g, dx, dy, dw, 6, dCol, dCol);
            int idx = i;
            hits.add(new GyulUiKit.HitRect(dx - 2, dy - 3, dw + 4, 12, () -> goPage(idx)));
        }

        int nextW = isLast ? 124 : 80;
        int nextX = fx + frameW - 16 - nextW;
        boolean nextH = mouseX >= nextX && mouseX <= nextX + nextW && mouseY >= navY && mouseY <= navY + 22;
        if (isLast) {
            GyulUiKit.drawPillButton(g, this.font, nextX, navY, nextW, 22, "🍊 귤빛마을 시작하기!", 0xEE059669, 0xEE065F46, 0xFF6EE7B7, nextH, true);
            hits.add(new GyulUiKit.HitRect(nextX, navY, nextW, 22, () -> {
                GyulbitGachaMod.playSound(SoundEvents.PLAYER_LEVELUP, 0.85f, 1.25f);
                GyulbitGachaMod.sendServerCommand("gyul_manual_done");
                onClose();
            }));
        } else {
            GyulUiKit.drawPillButton(g, this.font, nextX, navY, nextW, 22, "다음 장 ▶", 0xEED97706, 0xEE92400E, 0xFFFDE047, nextH, true);
            hits.add(new GyulUiKit.HitRect(nextX, navY, nextW, 22, () -> goPage(pageIdx + 1)));
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
        GyulUiKit.updateAndDrawBurst(g, burstParticles, dt);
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
