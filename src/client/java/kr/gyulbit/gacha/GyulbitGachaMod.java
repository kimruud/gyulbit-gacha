package kr.gyulbit.gacha;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class GyulbitGachaMod implements ClientModInitializer {
    public static GachaScreen activeScreen = null;
    public static CashShopScreen activeCashScreen = null;
    public static UnifiedShopScreen activeShopScreen = null;
    public static BankScreen activeBankScreen = null;
    public static AttendanceScreen activeAttendScreen = null;
    public static QuestScreen activeQuestScreen = null;
    public static ManualScreen activeManualScreen = null;
    public static CookingScreen activeCookingScreen = null;
    public static BlacksmithScreen activeBlacksmithScreen = null;
    public static RealEstateScreen activeRealEstateScreen = null;
    public static LifeSkillScreen activeLifeSkillScreen = null;
    public static MarketBoardScreen activeMarketScreen = null;
    public static AuctionScreen activeAuctionScreen = null;
    public static MailboxScreen activeMailboxScreen = null;
    public static ArcadeScreen activeArcadeScreen = null;
    public static IslandScreen activeIslandScreen = null;
    public static SupportScreen activeSupportScreen = null;
    public static RankingScreen activeRankingScreen = null;
    public static AdminConfigScreen activeAdminScreen = null;
    public static LevelScreen activeLevelScreen = null;
    public static MusicPlayerScreen activeMusicScreen = null;
    public static PartyScreen activePartyScreen = null;
    public static GuildScreen activeGuildScreen = null;
    public static BattlePassScreen activeBattlePassScreen = null;
    public static CodexScreen activeCodexScreen = null;
    public static GyulTitleScreen activeTitleScreen = null;
    public static PetScreen activePetScreen = null;

    public static long playerMoney = 0;
    public static long playerCash = 0;
    public static int playerTokens = 0;
    public static int playerPulls = 0;

    // 캐시 상점 실시간 동기화 상태
    public static long cashTotal = 0;
    public static long cashWhaleGoal = 50000;
    public static boolean cashNickOwned = false;
    public static String cashNickColor = "기본";
    public static boolean cashWhaleUnlocked = false;
    public static boolean cashWhaleActive = false;
    public static boolean cashAuraOwned = false;
    public static boolean cashAuraOn = false;
    public static int cashRenameCnt = 0;
    public static boolean cashVault2 = false;
    public static boolean cashVault3 = false;

    // 귤빛은행 실시간 동기화 상태
    public static long bankBal = 0;
    public static long bankSavBal = 0;
    public static String bankSavDue = "가입 내역 없음";
    public static long bankLoanBal = 0;
    public static String bankLoanDue = "대출 내역 없음";
    public static boolean bankLoanOverdue = false;

    // 출석체크 실시간 동기화 상태
    public static int attendDayCount = 0;
    public static int attendTotalCount = 0;
    public static boolean attendClaimedToday = false;
    public static String attendTodayDate = "";

    // 통합 상점 동적 스트리밍 버퍼
    public static final List<UnifiedShopScreen.ShopItemEntry> shopItemsBuffer = new ArrayList<>();

    // 4단계 동적 스트리밍 버퍼
    private static final List<SupportScreen.TicketEntry> supBuffer = new ArrayList<>();
    private static boolean supIsAdminBuf = false;
    private static String supTabBuf = "write";
    private static final List<RankingScreen.RankEntry> rankBuffer = new ArrayList<>();
    private static String rankCatBuf = "money";
    private static int rankMyRankBuf = 0;
    private static long rankMyValBuf = 0;
    private static final List<AdminConfigScreen.ToggleEntry> admBuffer = new ArrayList<>();

    // 5단계-A 동적 스트리밍 버퍼
    private static final List<LevelScreen.LevelRankEntry> lvTopBuffer = new ArrayList<>();
    private static int lvBufLv = 1, lvBufMax = 100, lvBufPass = 0, lvBufRank = 0;
    private static long lvBufXp = 0, lvBufReq = 100, lvBufRew = 1000, lvBufMon = 0, lvBufBank = 0, lvBufCash = 0;
    private static String lvBufGuild = "미가입";

    private static final List<MusicPlayerScreen.TrackEntry> bgmBuffer = new ArrayList<>();
    private static int bgmPlayingBuf = 0, bgmVolBuf = 70;
    private static String bgmModeBuf = "repeat_all";

    private static final List<PartyScreen.PartyMember> ptyBuffer = new ArrayList<>();
    private static boolean ptyInBuf = false, ptyLeaderBuf = false;
    private static int ptyMaxBuf = 6;
    private static String ptyPendingBuf = "";

    private static final List<GuildScreen.GuildMember> gldBuffer = new ArrayList<>();
    private static boolean gldInBuf = false, gldLeaderBuf = false, gldOfficerBuf = false;
    private static String gldNameBuf = "", gldBuffBuf = "", gldPendingBuf = "";
    private static int gldLvBuf = 1, gldMaxBuf = 10;
    private static long gldBankBuf = 0, gldNextCostBuf = 0;

    // 5단계-B 동적 스트리밍 버퍼
    private static final List<BattlePassScreen.TierEntry> bpTierBuffer = new ArrayList<>();
    private static final List<BattlePassScreen.MissionEntry> bpMisBuffer = new ArrayList<>();
    private static int bpSeasonBuf = 1, bpTierBuf = 0, bpXpBuf = 0, bpMaxXpBuf = 1000;

    private static final List<CodexScreen.DexEntry> dexBuffer = new ArrayList<>();
    private static int dexOwnBuf = 0, dexTotBuf = 1, dexPgBuf = 1, dexMaxPgBuf = 1;
    private static String dexFilterBuf = "all";

    private static final List<GyulTitleScreen.TitleEntry> titBuffer = new ArrayList<>();
    private static String titEqIdBuf = "", titEqTagBuf = "없음";

    private static final List<PetScreen.PetEntry> petBuffer = new ArrayList<>();
    private static long petMonBuf = 0;
    private static String petNameBuf = "";
    private static String admWorldBuf = "world";
    private static String admWeatherBuf = "자연";
    private static String admTimeBuf = "자연";
    public static String pendingShopCat = "farm";

    // 퀘스트 동적 스트리밍 버퍼
    public static final List<QuestScreen.QuestEntry> questItemsBuffer = new ArrayList<>();
    public static int questTotalCleared = 0;
    public static int questActiveCount = 0;

    // 2단계 동적 스트리밍 버퍼 (요리 / 부동산 / 생활 스킬)
    public static final List<CookingScreen.RecipeEntry> cookBuffer = new ArrayList<>();
    public static final List<BlacksmithScreen.GearEntry> bsBuffer = new ArrayList<>();
    public static String pendingBsTab = "repair";
    public static final List<RealEstateScreen.PlotEntry> reBuffer = new ArrayList<>();
    public static final List<RealEstateScreen.BuildingPermEntry> reBpermBuffer = new ArrayList<>();
    public static final List<RealEstateScreen.VisitorEntry> reVisitorBuffer = new ArrayList<>();
    public static String pendingReTab = "owned";
    public static final List<LifeSkillScreen.SkillEntry> skillBuffer = new ArrayList<>();

    // 3단계 동적 스트리밍 버퍼 (실시간 시세판 / 유저 경매장 / 마법 우편함)
    public static final List<MarketBoardScreen.MarketEntry> mktBuffer = new ArrayList<>();
    public static long pendingMktRemain = 0;
    public static String pendingMktUpd = "-";
    public static String pendingMktTopNorm = "";
    public static String pendingMktTopCrop = "";
    public static final List<AuctionScreen.AuctionEntry> ahBuffer = new ArrayList<>();
    public static String pendingAhTab = "browse";
    public static final List<MailboxScreen.MailEntry> mailBuffer = new ArrayList<>();
    public static String pendingMailTab = "inbox";

    // 로딩 화면 종료 전 채팅·팝업 완전 차단 방패 (MC 26.3 안전 틱 카운터 방식)
    private static boolean clientReadySent = false;
    private static int inWorldTicks = 0;

    public record PullItem(String tier, String name, String quote, boolean isNew, String badge) {}

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                activeScreen = null;
                activeCashScreen = null;
                activeShopScreen = null;
                activeBankScreen = null;
                activeAttendScreen = null;
                activeQuestScreen = null;
                activeManualScreen = null;
                activeCookingScreen = null;
                activeBlacksmithScreen = null;
                activeRealEstateScreen = null;
                activeLifeSkillScreen = null;
                activeMarketScreen = null;
                activeAuctionScreen = null;
                activeMailboxScreen = null;
                activeArcadeScreen = null;
                clientReadySent = false;
                inWorldTicks = 0;
                return;
            }

            if (!clientReadySent) {
                inWorldTicks++;
                // 월드 진입 및 로딩 화면 종료 후 약 2.5초(50틱) 안정화 시점에 채팅·출첵 일괄 해제
                if (inWorldTicks >= 50) {
                    clientReadySent = true;
                    sendServerCommand("gyul_client_ready");
                }
            }
        });

        // 서버 <-> 클라이언트 숨김 동기화 프로토콜 + 로딩 중 채팅 완전 차단
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay) return true;
            String raw = message.getString();
            if (raw == null) return true;

            // === 뽑기(가챠) 프로토콜 ===
            if (raw.startsWith("[GYULGACHA_OPEN]|")) { handleOpenPacket(raw); return false; }
            if (raw.startsWith("[GYULGACHA_SYNC]|")) { handleSyncPacket(raw); return false; }
            if (raw.startsWith("[GYULGACHA_RES]|")) { handleResultPacket(raw); return false; }
            if (raw.startsWith("[GYULGACHA_ERR]|")) {
                String err = raw.substring("[GYULGACHA_ERR]|".length());
                Minecraft.getInstance().execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeScreen != null) activeScreen.showToast(err);
                });
                return false;
            }

            // === 프리미엄 캐시 부티크 프로토콜 ===
            if (raw.startsWith("[GYULCASH_OPEN]|")) { handleCashOpenPacket(raw); return false; }
            if (raw.startsWith("[GYULCASH_SYNC]|")) { handleCashSyncPacket(raw); return false; }
            if (raw.startsWith("[GYULCASH_ERR]|")) {
                String err = raw.substring("[GYULCASH_ERR]|".length());
                Minecraft.getInstance().execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeCashScreen != null) activeCashScreen.showToast(err, true);
                });
                return false;
            }

            // === 통합 상점 프로토콜 ===
            if (raw.startsWith("[GYULSHOP_BEGIN]|")) { handleShopBegin(raw); return false; }
            if (raw.startsWith("[GYULSHOP_ITEM]|")) { handleShopItem(raw); return false; }
            if (raw.startsWith("[GYULSHOP_END]")) { handleShopEnd(); return false; }
            if (raw.startsWith("[GYULSHOP_SYNC]|")) { handleShopSync(raw); return false; }
            if (raw.startsWith("[GYULSHOP_ERR]|")) {
                String err = raw.substring("[GYULSHOP_ERR]|".length());
                Minecraft.getInstance().execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeShopScreen != null) activeShopScreen.showToast(err, true);
                });
                return false;
            }

            // === 귤빛은행 프로토콜 ===
            if (raw.startsWith("[GYULBANK_OPEN]|")) { handleBankPacket(raw, true); return false; }
            if (raw.startsWith("[GYULBANK_SYNC]|")) { handleBankPacket(raw, false); return false; }
            if (raw.startsWith("[GYULBANK_ERR]|")) {
                String err = raw.substring("[GYULBANK_ERR]|".length());
                Minecraft.getInstance().execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeBankScreen != null) activeBankScreen.showToast(err, true);
                });
                return false;
            }

            // === 출석체크 프로토콜 ===
            if (raw.startsWith("[GYULATT_OPEN]|")) { handleAttendPacket(raw, true); return false; }
            if (raw.startsWith("[GYULATT_SYNC]|")) { handleAttendPacket(raw, false); return false; }

            // === 퀘스트 도감 프로토콜 ===
            if (raw.startsWith("[GYULQUEST_BEGIN]|")) { handleQuestBegin(raw); return false; }
            if (raw.startsWith("[GYULQUEST_ITEM]|")) { handleQuestItem(raw); return false; }
            if (raw.startsWith("[GYULQUEST_END]")) { handleQuestEnd(); return false; }
            if (raw.startsWith("[GYULQUEST_TOAST]|")) { handleQuestToast(raw); return false; }

            // === 튜토리얼 매뉴얼 프로토콜 ===
            if (raw.startsWith("[GYULMANUAL_OPEN]")) {
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    playSound(SoundEvents.BOOK_PAGE_TURN, 0.85f, 1.1f);
                    ManualScreen sc = new ManualScreen();
                    activeManualScreen = sc;
                    mc.gui.setScreen(sc);
                });
                return false;
            }

            // === 2단계: 특제 요리 프로토콜 ===
            if (raw.startsWith("[GYULCOOK_BEGIN]")) { cookBuffer.clear(); return false; }
            if (raw.startsWith("[GYULCOOK_ITEM]|")) { handleCookItem(raw); return false; }
            if (raw.startsWith("[GYULCOOK_END]|")) { handleCookEnd(raw); return false; }
            if (raw.startsWith("[GYULCOOK_ERR]|")) {
                String err = raw.substring("[GYULCOOK_ERR]|".length());
                Minecraft.getInstance().execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeCookingScreen != null) activeCookingScreen.showToast(err, true);
                });
                return false;
            }

            // === 2단계: RPG 대장간(인벤토리 스캔·수리·강화) 프로토콜 ===
            if (raw.startsWith("[GYULBS_INV_BEGIN]|")) { handleBsBegin(raw); return false; }
            if (raw.startsWith("[GYULBS_INV_ITEM]|")) { handleBsItem(raw); return false; }
            if (raw.startsWith("[GYULBS_INV_END]|")) { handleBsEnd(raw); return false; }
            if (raw.startsWith("[GYULBS_ERR]|")) {
                String err = raw.substring("[GYULBS_ERR]|".length());
                Minecraft.getInstance().execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeBlacksmithScreen != null) activeBlacksmithScreen.showToast(err, true);
                });
                return false;
            }

            // === 2단계: 부동산 통합 관리 프로토콜 ===
            if (raw.startsWith("[GYULRE_BEGIN]|")) { handleReBegin(raw); return false; }
            if (raw.startsWith("[GYULRE_ITEM]|")) { handleReItem(raw); return false; }
            if (raw.startsWith("[GYULRE_BPERM]|")) { handleReBperm(raw); return false; }
            if (raw.startsWith("[GYULRE_VISITOR]|")) { handleReVisitor(raw); return false; }
            if (raw.startsWith("[GYULRE_END]|")) { handleReEnd(raw); return false; }
            if (raw.startsWith("[GYULRE_ERR]|")) {
                String err = raw.substring("[GYULRE_ERR]|".length());
                Minecraft.getInstance().execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeRealEstateScreen != null) activeRealEstateScreen.showToast(err, true);
                });
                return false;
            }

            // === 2단계: 생활 스킬 도감 프로토콜 ===
            if (raw.startsWith("[GYULSKILL_BEGIN]")) { skillBuffer.clear(); return false; }
            if (raw.startsWith("[GYULSKILL_ITEM]|")) { handleSkillItem(raw); return false; }
            if (raw.startsWith("[GYULSKILL_END]|")) { handleSkillEnd(raw); return false; }
            if (raw.startsWith("[GYULSKILL_ERR]|")) {
                String err = raw.substring("[GYULSKILL_ERR]|".length());
                Minecraft.getInstance().execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeLifeSkillScreen != null) activeLifeSkillScreen.showToast(err, true);
                });
                return false;
            }

            // === 3단계: 실시간 시세판 프로토콜 ===
            if (raw.startsWith("[GYULMKT_BEGIN]|")) { handleMktBegin(raw); return false; }
            if (raw.startsWith("[GYULMKT_ITEM]|")) { handleMktItem(raw); return false; }
            if (raw.startsWith("[GYULMKT_END]|")) { handleMktEnd(raw); return false; }

            // === 3단계: 유저 경매장 프로토콜 ===
            if (raw.startsWith("[GYULAH_BEGIN]|")) { handleAhBegin(raw); return false; }
            if (raw.startsWith("[GYULAH_ITEM]|")) { handleAhItem(raw); return false; }
            if (raw.startsWith("[GYULAH_END]|")) { handleAhEnd(raw); return false; }

            // === 3단계: 마법 우편함 프로토콜 ===
            if (raw.startsWith("[GYULMAIL_BEGIN]|")) { handleMailBegin(raw); return false; }
            if (raw.startsWith("[GYULMAIL_ITEM]|")) { handleMailItem(raw); return false; }
            if (raw.startsWith("[GYULMAIL_END]|")) { handleMailEnd(raw); return false; }

            // === 3단계: 네온 오락실 프로토콜 ===
            if (raw.startsWith("[GYULARC_SYNC]|")) { handleArcSync(raw); return false; }

            // === 4단계: 하늘섬 관리 프로토콜 ===
            if (raw.startsWith("[GYULIS_OPEN]|")) { handleIsOpen(raw); return false; }
            if (raw.startsWith("[GYULIS_TOAST]|")) { handleIsToast(raw); return false; }

            // === 4단계: 1:1 고객센터 & 문의 관리 프로토콜 ===
            if (raw.startsWith("[GYULSUP_BEGIN]|")) { handleSupBegin(raw); return false; }
            if (raw.startsWith("[GYULSUP_ITEM]|")) { handleSupItem(raw); return false; }
            if (raw.startsWith("[GYULSUP_END]|")) { handleSupEnd(raw); return false; }

            // === 4단계: 명예의 전당 서버 랭킹 프로토콜 ===
            if (raw.startsWith("[GYULRANK_BEGIN]|")) { handleRankBegin(raw); return false; }
            if (raw.startsWith("[GYULRANK_ITEM]|")) { handleRankItem(raw); return false; }
            if (raw.startsWith("[GYULRANK_END]|")) { handleRankEnd(raw); return false; }

            // === 4단계: 관리자 통합 설정 콘솔 프로토콜 ===
            if (raw.startsWith("[GYULADM_BEGIN]|")) { handleAdmBegin(raw); return false; }
            if (raw.startsWith("[GYULADM_ITEM]|")) { handleAdmItem(raw); return false; }
            if (raw.startsWith("[GYULADM_END]|")) { handleAdmEnd(raw); return false; }

            // === 5단계-A: 통합 레벨 프로토콜 ===
            if (raw.startsWith("[GYULLV_BEGIN]|")) { handleLvBegin(raw); return false; }
            if (raw.startsWith("[GYULLV_TOP]|")) { handleLvTop(raw); return false; }
            if (raw.startsWith("[GYULLV_END]|")) { handleLvEnd(raw); return false; }

            // === 5단계-A: 귤빛 뮤직 플레이어 프로토콜 ===
            if (raw.startsWith("[GYULBGM_BEGIN]|")) { handleBgmBegin(raw); return false; }
            if (raw.startsWith("[GYULBGM_TRACK]|")) { handleBgmTrack(raw); return false; }
            if (raw.startsWith("[GYULBGM_END]|")) { handleBgmEnd(raw); return false; }

            // === 5단계-A: 모험가 파티 프로토콜 ===
            if (raw.startsWith("[GYULPTY_BEGIN]|")) { handlePtyBegin(raw); return false; }
            if (raw.startsWith("[GYULPTY_MEM]|")) { handlePtyMem(raw); return false; }
            if (raw.startsWith("[GYULPTY_END]|")) { handlePtyEnd(raw); return false; }

            // === 5단계-A: 길드 통합 관리 프로토콜 ===
            if (raw.startsWith("[GYULGLD_BEGIN]|")) { handleGldBegin(raw); return false; }
            if (raw.startsWith("[GYULGLD_MEM]|")) { handleGldMem(raw); return false; }
            if (raw.startsWith("[GYULGLD_END]|")) { handleGldEnd(raw); return false; }

            // === 5단계-B: 시즌 배틀패스 프로토콜 ===
            if (raw.startsWith("[GYULBP_BEGIN]|")) { handleBpBegin(raw); return false; }
            if (raw.startsWith("[GYULBP_TIER]|")) { handleBpTier(raw); return false; }
            if (raw.startsWith("[GYULBP_MIS]|")) { handleBpMis(raw); return false; }
            if (raw.startsWith("[GYULBP_END]|")) { handleBpEnd(raw); return false; }

            // === 5단계-B: 전 아이템 도감 프로토콜 ===
            if (raw.startsWith("[GYULDEX_BEGIN]|")) { handleDexBegin(raw); return false; }
            if (raw.startsWith("[GYULDEX_ITEM]|")) { handleDexItem(raw); return false; }
            if (raw.startsWith("[GYULDEX_END]|")) { handleDexEnd(raw); return false; }

            // === 5단계-B: 명예의 칭호 프로토콜 ===
            if (raw.startsWith("[GYULTIT_BEGIN]|")) { handleTitBegin(raw); return false; }
            if (raw.startsWith("[GYULTIT_ITEM]|")) { handleTitItem(raw); return false; }
            if (raw.startsWith("[GYULTIT_END]|")) { handleTitEnd(raw); return false; }

            // === 5단계-B: 미니 펫 성소 프로토콜 ===
            if (raw.startsWith("[GYULPET_BEGIN]|")) { handlePetBegin(raw); return false; }
            if (raw.startsWith("[GYULPET_ITEM]|")) { handlePetItem(raw); return false; }
            if (raw.startsWith("[GYULPET_END]|")) { handlePetEnd(raw); return false; }

            // 로딩 화면 진행 중에는 일반 채팅창 출력 완전 차단 (로딩 완료 후 정상 표시)
            if (!clientReadySent) {
                return false;
            }

            return true;
        });
    }

    // ================= 2단계: 특제 요리 패킷 =================
    private void handleCookItem(String raw) {
        // [GYULCOOK_ITEM]|id|name|effect|ingredients|canCraft
        String[] p = raw.split("\\|", -1);
        if (p.length >= 6) {
            cookBuffer.add(new CookingScreen.RecipeEntry(
                    (int) parseLong(p[1], 1), p[2], p[3], p[4], "1".equals(p[5])
            ));
        }
    }

    private void handleCookEnd(String raw) {
        // [GYULCOOK_END]|openFlag|toast|isErr|celebrate
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<CookingScreen.RecipeEntry> copy = new ArrayList<>(cookBuffer);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeCookingScreen != null) {
                activeCookingScreen.syncRecipes(copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
                CookingScreen sc = new CookingScreen(copy);
                activeCookingScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 2단계: RPG 대장간(인벤토리 스캔·수리·강화) 패킷 =================
    private void handleBsBegin(String raw) {
        // [GYULBS_INV_BEGIN]|money|tab
        String[] p = raw.split("\\|", -1);
        if (p.length >= 2) playerMoney = parseLong(p[1], playerMoney);
        pendingBsTab = (p.length >= 3 && !p[2].isEmpty()) ? p[2] : "repair";
        bsBuffer.clear();
    }

    private void handleBsItem(String raw) {
        // [GYULBS_INV_ITEM]|slot|name|canRep|curDur|maxDur|tier|c30|c60|c100|canEnh|enhCat|enhLv|enhRate|downRate|breakRate|enhCost
        String[] p = raw.split("\\|", -1);
        if (p.length >= 17) {
            bsBuffer.add(new BlacksmithScreen.GearEntry(
                    (int) parseLong(p[1], 0), p[2], "1".equals(p[3]),
                    (int) parseLong(p[4], 0), (int) parseLong(p[5], 0), p[6],
                    parseLong(p[7], 0), parseLong(p[8], 0), parseLong(p[9], 0),
                    "1".equals(p[10]), p[11], (int) parseLong(p[12], 0),
                    (int) parseLong(p[13], 0), (int) parseLong(p[14], 0),
                    (int) parseLong(p[15], 0), parseLong(p[16], 0)
            ));
        }
    }

    private void handleBsEnd(String raw) {
        // [GYULBS_INV_END]|openFlag|toast|isErr|resCode
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        int resCode = (p.length >= 5) ? (int) parseLong(p[4], 0) : 0;
        List<BlacksmithScreen.GearEntry> copy = new ArrayList<>(bsBuffer);
        String tab = pendingBsTab;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeBlacksmithScreen != null) {
                activeBlacksmithScreen.syncInventory(copy, toast, isErr, resCode);
            } else {
                playSound(SoundEvents.ANVIL_PLACE, 0.6f, 1.15f);
                BlacksmithScreen sc = new BlacksmithScreen(tab, copy);
                activeBlacksmithScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 2단계: 부동산 통합 관리 패킷 =================
    private void handleReBegin(String raw) {
        // [GYULRE_BEGIN]|money|tab
        String[] p = raw.split("\\|", -1);
        if (p.length >= 2) playerMoney = parseLong(p[1], playerMoney);
        pendingReTab = (p.length >= 3 && !p[2].isEmpty()) ? p[2] : "owned";
        reBuffer.clear();
        reBpermBuffer.clear();
        reVisitorBuffer.clear();
    }

    private void handleReItem(String raw) {
        // [GYULRE_ITEM]|id|kind|cat|rentType|name|subInfo|price|weekPrice|area|status|members|overdue|debt
        String[] p = raw.split("\\|", -1);
        if (p.length >= 14) {
            reBuffer.add(new RealEstateScreen.PlotEntry(
                    p[1], p[2], p[3], p[4], p[5], p[6],
                    parseLong(p[7], 0), parseLong(p[8], 0), (int) parseLong(p[9], 0),
                    p[10], p[11], "1".equals(p[12]), parseLong(p[13], 0)
            ));
        }
    }

    private void handleReBperm(String raw) {
        // [GYULRE_BPERM]|uuid|name|canWork
        String[] p = raw.split("\\|", -1);
        if (p.length >= 4) {
            reBpermBuffer.add(new RealEstateScreen.BuildingPermEntry(
                    p[1], p[2], "1".equals(p[3])
            ));
        }
    }

    private void handleReVisitor(String raw) {
        // [GYULRE_VISITOR]|name|role|info|onlineNow
        String[] p = raw.split("\\|", -1);
        if (p.length >= 5) {
            reVisitorBuffer.add(new RealEstateScreen.VisitorEntry(
                    p[1], p[2], p[3], "1".equals(p[4])
            ));
        }
    }

    private void handleReEnd(String raw) {
        // [GYULRE_END]|openFlag|toast|isErr|celebrate
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<RealEstateScreen.PlotEntry> copy = new ArrayList<>(reBuffer);
        List<RealEstateScreen.BuildingPermEntry> bpCopy = new ArrayList<>(reBpermBuffer);
        List<RealEstateScreen.VisitorEntry> visCopy = new ArrayList<>(reVisitorBuffer);
        String tab = pendingReTab;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeRealEstateScreen != null) {
                activeRealEstateScreen.updateAll(copy, bpCopy, visCopy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
                RealEstateScreen sc = new RealEstateScreen(copy, bpCopy, visCopy, tab);
                activeRealEstateScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 2단계: 생활 스킬 도감 패킷 =================
    private void handleSkillItem(String raw) {
        // [GYULSKILL_ITEM]|key|name|level|xp|needXp|buffName|buffDesc|nextMilestone
        String[] p = raw.split("\\|", -1);
        if (p.length >= 9) {
            skillBuffer.add(new LifeSkillScreen.SkillEntry(
                    p[1], p[2], (int) parseLong(p[3], 1),
                    parseLong(p[4], 0), parseLong(p[5], 100),
                    p[6], p[7], p[8]
            ));
        }
    }

    private void handleSkillEnd(String raw) {
        // [GYULSKILL_END]|openFlag|toast|isErr|celebrate
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<LifeSkillScreen.SkillEntry> copy = new ArrayList<>(skillBuffer);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeLifeSkillScreen != null) {
                activeLifeSkillScreen.syncSkills(copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.BOOK_PAGE_TURN, 0.8f, 1.15f);
                LifeSkillScreen sc = new LifeSkillScreen(copy);
                activeLifeSkillScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 통합 상점 패킷 =================
    private void handleShopBegin(String raw) {
        // [GYULSHOP_BEGIN]|money|initCat
        String[] p = raw.split("\\|", -1);
        if (p.length >= 2) playerMoney = parseLong(p[1], playerMoney);
        pendingShopCat = (p.length >= 3 && !p[2].isEmpty()) ? p[2] : "farm";
        shopItemsBuffer.clear();
    }

    private void handleShopItem(String raw) {
        // [GYULSHOP_ITEM]|id|cat|subCat|name|buyPrice|sellPrice|shopKey|slotKey|desc
        String[] p = raw.split("\\|", -1);
        if (p.length >= 9) {
            shopItemsBuffer.add(new UnifiedShopScreen.ShopItemEntry(
                    p[1], p[2], p[3], p[4],
                    parseLong(p[5], 0), parseLong(p[6], 0),
                    p[7], p[8], (p.length >= 10 ? p[9] : "")
            ));
        }
    }

    private void handleShopEnd() {
        List<UnifiedShopScreen.ShopItemEntry> copy = new ArrayList<>(shopItemsBuffer);
        String cat = pendingShopCat;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeShopScreen != null) {
                activeShopScreen.updateItems(copy);
            } else {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.25f);
                UnifiedShopScreen sc = new UnifiedShopScreen(copy, cat);
                activeShopScreen = sc;
                mc.gui.setScreen(sc);
            }
        });
    }

    private void handleShopSync(String raw) {
        // [GYULSHOP_SYNC]|money|toast|isSuccess
        String[] p = raw.split("\\|", -1);
        if (p.length >= 2) playerMoney = parseLong(p[1], playerMoney);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean ok = (p.length < 4) || !"0".equals(p[3]);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeShopScreen != null) {
                if (ok) {
                    playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.3f);
                    activeShopScreen.triggerTradeBurst();
                } else {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                }
                if (!toast.isEmpty()) activeShopScreen.showToast(toast, !ok);
            }
        });
    }

    // ================= 귤빛은행 패킷 =================
    private void handleBankPacket(String raw, boolean open) {
        // [TAG]|money|bankBal|savBal|savDue|loanBal|loanDue|loanOverdue|toast|initTab
        String[] p = raw.split("\\|", -1);
        if (p.length >= 8) {
            playerMoney = parseLong(p[1], playerMoney);
            bankBal = parseLong(p[2], bankBal);
            bankSavBal = parseLong(p[3], bankSavBal);
            bankSavDue = p[4].isEmpty() ? "가입 내역 없음" : p[4];
            bankLoanBal = parseLong(p[5], bankLoanBal);
            bankLoanDue = p[6].isEmpty() ? "대출 내역 없음" : p[6];
            bankLoanOverdue = "1".equals(p[7]);
        }
        String toast = (p.length >= 9) ? p[8] : "";
        String tab = (p.length >= 10) ? p[9] : "tx";
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (open) {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, 1.15f);
                BankScreen sc = new BankScreen(tab);
                activeBankScreen = sc;
                mc.gui.setScreen(sc);
            } else if (activeBankScreen != null) {
                playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.25f);
                activeBankScreen.triggerSuccessFx();
                if (!toast.isEmpty()) activeBankScreen.showToast(toast, false);
            }
        });
    }

    // ================= 출석체크 패킷 =================
    private void handleAttendPacket(String raw, boolean open) {
        // [TAG]|dayCount|totalCount|claimedToday|todayDate|toast|celebrate
        String[] p = raw.split("\\|", -1);
        if (p.length >= 5) {
            attendDayCount = (int) parseLong(p[1], 0);
            attendTotalCount = (int) parseLong(p[2], 0);
            attendClaimedToday = "1".equals(p[3]);
            attendTodayDate = p[4];
        }
        String toast = (p.length >= 6) ? p[5] : "";
        boolean celeb = (p.length >= 7) && "1".equals(p[6]);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (open) {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.3f);
                AttendanceScreen sc = new AttendanceScreen();
                activeAttendScreen = sc;
                mc.gui.setScreen(sc);
            } else if (activeAttendScreen != null) {
                if (celeb) {
                    playSound(SoundEvents.PLAYER_LEVELUP, 0.85f, 1.3f);
                    activeAttendScreen.triggerClaimCelebration();
                }
                if (!toast.isEmpty()) activeAttendScreen.showToast(toast, !celeb);
            }
        });
    }

    // ================= 퀘스트 도감 패킷 =================
    private void handleQuestBegin(String raw) {
        // [GYULQUEST_BEGIN]|cleared|activeCnt
        String[] p = raw.split("\\|", -1);
        if (p.length >= 3) {
            questTotalCleared = (int) parseLong(p[1], 0);
            questActiveCount = (int) parseLong(p[2], 0);
        }
        questItemsBuffer.clear();
    }

    private void handleQuestItem(String raw) {
        // [GYULQUEST_ITEM]|id|cat|name|have|need|money|xp|status|coolText
        String[] p = raw.split("\\|", -1);
        if (p.length >= 9) {
            questItemsBuffer.add(new QuestScreen.QuestEntry(
                    p[1], p[2], p[3],
                    (int) parseLong(p[4], 0), (int) parseLong(p[5], 1),
                    parseLong(p[6], 0), (int) parseLong(p[7], 0),
                    p[8], (p.length >= 10 ? p[9] : "")
            ));
        }
    }

    private void handleQuestEnd() {
        List<QuestScreen.QuestEntry> copy = new ArrayList<>(questItemsBuffer);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeQuestScreen != null) {
                activeQuestScreen.updateQuests(copy);
            } else {
                playSound(SoundEvents.BOOK_PAGE_TURN, 0.85f, 1.15f);
                QuestScreen sc = new QuestScreen(copy);
                activeQuestScreen = sc;
                mc.gui.setScreen(sc);
            }
        });
    }

    private void handleQuestToast(String raw) {
        // [GYULQUEST_TOAST]|ok|msg
        String[] p = raw.split("\\|", -1);
        boolean ok = (p.length >= 2) && "1".equals(p[1]);
        String msg = (p.length >= 3) ? p[2] : "";
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeQuestScreen != null) {
                if (ok) {
                    playSound(SoundEvents.PLAYER_LEVELUP, 0.8f, 1.3f);
                    activeQuestScreen.triggerRewardBurst();
                } else {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                }
                if (!msg.isEmpty()) activeQuestScreen.showToast(msg, !ok);
            }
        });
    }

    // ================= 기존 캐시·뽑기 패킷 =================
    private void applyCashFields(String[] p) {
        if (p.length >= 13) {
            playerCash = parseLong(p[1], playerCash);
            cashTotal = parseLong(p[2], cashTotal);
            cashWhaleGoal = parseLong(p[3], 50000);
            cashNickOwned = "1".equals(p[4]);
            cashNickColor = p[5].isEmpty() ? "기본" : p[5];
            cashWhaleUnlocked = "1".equals(p[6]);
            cashWhaleActive = "1".equals(p[7]);
            cashAuraOwned = "1".equals(p[8]);
            cashAuraOn = "1".equals(p[9]);
            cashRenameCnt = (int) parseLong(p[10], 0);
            cashVault2 = "1".equals(p[11]);
            cashVault3 = "1".equals(p[12]);
        }
    }

    private void handleCashOpenPacket(String raw) {
        String[] p = raw.split("\\|", -1);
        applyCashFields(p);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, 1.2f);
            CashShopScreen screen = new CashShopScreen();
            activeCashScreen = screen;
            mc.gui.setScreen(screen);
        });
    }

    private void handleCashSyncPacket(String raw) {
        String[] p = raw.split("\\|", -1);
        applyCashFields(p);
        String toast = (p.length >= 14) ? p[13] : "";
        String boughtItem = (p.length >= 15) ? p[14] : "";
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeCashScreen != null) {
                if (!boughtItem.isEmpty()) {
                    playSound(SoundEvents.PLAYER_LEVELUP, 0.85f, 1.25f);
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.4f);
                    activeCashScreen.triggerPurchaseCelebration(boughtItem);
                } else if (!toast.isEmpty()) {
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.25f);
                }
                if (!toast.isEmpty()) activeCashScreen.showToast(toast, false);
            }
        });
    }

    private void handleOpenPacket(String raw) {
        String[] p = raw.split("\\|");
        if (p.length >= 5) {
            playerMoney = parseLong(p[1], 0);
            playerCash = parseLong(p[2], 0);
            playerTokens = (int) parseLong(p[3], 0);
            playerPulls = (int) parseLong(p[4], 0);
        }
        String tab = (p.length >= 6) ? p[5] : "gold";
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.15f);
            GachaScreen screen = new GachaScreen(tab);
            activeScreen = screen;
            mc.gui.setScreen(screen);
        });
    }

    private void handleSyncPacket(String raw) {
        String[] p = raw.split("\\|");
        if (p.length >= 5) {
            playerMoney = parseLong(p[1], playerMoney);
            playerCash = parseLong(p[2], playerCash);
            playerTokens = (int) parseLong(p[3], playerTokens);
            playerPulls = (int) parseLong(p[4], playerPulls);
        }
        String toast = (p.length >= 6) ? p[5] : "";
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!toast.isEmpty() && activeScreen != null) {
                activeScreen.showToast(toast);
                playSound(SoundEvents.PLAYER_LEVELUP, 0.7f, 1.2f);
            }
        });
    }

    private void handleResultPacket(String raw) {
        String[] p = raw.split("\\|");
        if (p.length < 7) return;
        String banner = p[1];
        playerMoney = parseLong(p[2], playerMoney);
        playerCash = parseLong(p[3], playerCash);
        playerTokens = (int) parseLong(p[4], playerTokens);
        playerPulls = (int) parseLong(p[5], playerPulls);

        List<PullItem> items = new ArrayList<>();
        for (int i = 6; i < p.length; i++) {
            String[] f = p[i].split(";");
            if (f.length >= 5) {
                items.add(new PullItem(f[0], f[1], f[2], "1".equals(f[3]), f[4]));
            }
        }
        if (items.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeScreen != null) {
                activeScreen.startRevealSequence(banner, items);
            } else {
                GachaScreen gs = new GachaScreen(banner);
                activeScreen = gs;
                mc.gui.setScreen(gs);
                gs.startRevealSequence(banner, items);
            }
        });
    }

    // ================= 3단계: 실시간 시세판 패킷 =================
    private void handleMktBegin(String raw) {
        // [GYULMKT_BEGIN]|money|remainSec|lastUpd|topNorm|topCrop
        String[] p = raw.split("\\|", -1);
        if (p.length >= 2) playerMoney = parseLong(p[1], playerMoney);
        pendingMktRemain = (p.length >= 3) ? parseLong(p[2], 0) : 0;
        pendingMktUpd = (p.length >= 4) ? p[3] : "-";
        pendingMktTopNorm = (p.length >= 5) ? p[4] : "";
        pendingMktTopCrop = (p.length >= 6) ? p[5] : "";
        mktBuffer.clear();
    }

    private void handleMktItem(String raw) {
        // [GYULMKT_ITEM]|id|kind|name|base|cur|s2|s3|mult|prev|have|hot|cold
        String[] p = raw.split("\\|", -1);
        if (p.length >= 13) {
            mktBuffer.add(new MarketBoardScreen.MarketEntry(
                    p[1], p[2], p[3],
                    parseLong(p[4], 1), parseLong(p[5], 1), parseLong(p[6], 0), parseLong(p[7], 0),
                    (int) parseLong(p[8], 100), (int) parseLong(p[9], 100),
                    (int) parseLong(p[10], 0), "1".equals(p[11]), "1".equals(p[12])
            ));
        }
    }

    private void handleMktEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<MarketBoardScreen.MarketEntry> copy = new ArrayList<>(mktBuffer);
        long rem = pendingMktRemain;
        String upd = pendingMktUpd;
        String tn = pendingMktTopNorm;
        String tc = pendingMktTopCrop;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeMarketScreen != null) {
                activeMarketScreen.updateBoard(copy, rem, upd, tn, tc, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.25f);
                MarketBoardScreen sc = new MarketBoardScreen(copy, rem, upd, tn, tc);
                activeMarketScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 3단계: 유저 경매장 패킷 =================
    private void handleAhBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 2) playerMoney = parseLong(p[1], playerMoney);
        pendingAhTab = (p.length >= 3 && !p[2].isEmpty()) ? p[2] : "browse";
        ahBuffer.clear();
    }

    private void handleAhItem(String raw) {
        // [GYULAH_ITEM]|id|itemName|amount|price|seller|time|isMine|extra
        String[] p = raw.split("\\|", -1);
        if (p.length >= 9) {
            ahBuffer.add(new AuctionScreen.AuctionEntry(
                    p[1], p[2], (int) parseLong(p[3], 1), parseLong(p[4], 0),
                    p[5], p[6], "1".equals(p[7]), p[8]
            ));
        }
    }

    private void handleAhEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<AuctionScreen.AuctionEntry> copy = new ArrayList<>(ahBuffer);
        String tab = pendingAhTab;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeAuctionScreen != null) {
                activeAuctionScreen.updateEntries(copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, 1.2f);
                AuctionScreen sc = new AuctionScreen(copy, tab);
                activeAuctionScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 3단계: 마법 우편함 패킷 =================
    private void handleMailBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 2) playerMoney = parseLong(p[1], playerMoney);
        pendingMailTab = (p.length >= 3 && !p[2].isEmpty()) ? p[2] : "inbox";
        mailBuffer.clear();
    }

    private void handleMailItem(String raw) {
        // [GYULMAIL_ITEM]|id|sender|itemName|itemAmt|money|time
        String[] p = raw.split("\\|", -1);
        if (p.length >= 7) {
            mailBuffer.add(new MailboxScreen.MailEntry(
                    p[1], p[2], p[3], (int) parseLong(p[4], 0), parseLong(p[5], 0), p[6]
            ));
        }
    }

    private void handleMailEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<MailboxScreen.MailEntry> copy = new ArrayList<>(mailBuffer);
        String tab = pendingMailTab;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeMailboxScreen != null) {
                activeMailboxScreen.updateMails(copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.BOOK_PAGE_TURN, 0.8f, 1.2f);
                MailboxScreen sc = new MailboxScreen(copy, tab);
                activeMailboxScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 3단계: 네온 오락실 패킷 =================
    private void handleArcSync(String raw) {
        // [GYULARC_SYNC]|money|bSnake|bMole|bRps|bPong|openFlag|toast|isErr|celeb
        String[] p = raw.split("\\|", -1);
        if (p.length >= 6) {
            playerMoney = parseLong(p[1], playerMoney);
        }
        int b1 = (p.length >= 3) ? (int) parseLong(p[2], 0) : 0;
        int b2 = (p.length >= 4) ? (int) parseLong(p[3], 0) : 0;
        int b3 = (p.length >= 5) ? (int) parseLong(p[4], 0) : 0;
        int b4 = (p.length >= 6) ? (int) parseLong(p[5], 0) : 0;
        boolean open = (p.length >= 7) && "1".equals(p[6]);
        String toast = (p.length >= 8) ? p[7] : "";
        boolean isErr = (p.length >= 9) && "1".equals(p[8]);
        boolean celeb = (p.length >= 10) && "1".equals(p[9]);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeArcadeScreen != null) {
                activeArcadeScreen.syncBest(b1, b2, b3, b4, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.75f, 1.35f);
                ArcadeScreen sc = new ArcadeScreen(b1, b2, b3, b4);
                activeArcadeScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 4단계: 하늘섬 패킷 =================
    private void handleIsOpen(String raw) {
        String[] p = raw.split("\\|", -1);
        String tab = (p.length >= 2) ? p[1] : "main";
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.25f);
            IslandScreen sc = new IslandScreen(tab);
            activeIslandScreen = sc;
            mc.gui.setScreen(sc);
        });
    }

    private void handleIsToast(String raw) {
        String[] p = raw.split("\\|", -1);
        String msg = (p.length >= 2) ? p[1] : "";
        boolean isErr = (p.length >= 3) && "1".equals(p[2]);
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeIslandScreen != null && !msg.isEmpty()) {
                activeIslandScreen.showToast(msg, isErr);
            }
        });
    }

    // ================= 4단계: 1:1 고객센터 패킷 =================
    private void handleSupBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        supBuffer.clear();
        supIsAdminBuf = (p.length >= 2) && "1".equals(p[1]);
        supTabBuf = (p.length >= 3 && !p[2].isEmpty()) ? p[2] : "write";
    }

    private void handleSupItem(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 5) {
            supBuffer.add(new SupportScreen.TicketEntry(p[1], p[2], p[3], p[4]));
        }
    }

    private void handleSupEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<SupportScreen.TicketEntry> copy = new ArrayList<>(supBuffer);
        boolean isAdm = supIsAdminBuf;
        String tab = supTabBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeSupportScreen != null) {
                activeSupportScreen.updateTickets(isAdm, copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.BOOK_PAGE_TURN, 0.8f, 1.15f);
                SupportScreen sc = new SupportScreen(isAdm, copy, tab);
                activeSupportScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 4단계: 명예의 전당 랭킹 패킷 =================
    private void handleRankBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        rankBuffer.clear();
        rankCatBuf = (p.length >= 2 && !p[1].isEmpty()) ? p[1] : "money";
        rankMyRankBuf = (p.length >= 3) ? (int) parseLong(p[2], 0) : 0;
        rankMyValBuf = (p.length >= 4) ? parseLong(p[3], 0) : 0;
    }

    private void handleRankItem(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 6) {
            rankBuffer.add(new RankingScreen.RankEntry(
                    (int) parseLong(p[1], 1),
                    p[2],
                    parseLong(p[3], 0),
                    p[4],
                    "1".equals(p[5])
            ));
        }
    }

    private void handleRankEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        List<RankingScreen.RankEntry> copy = new ArrayList<>(rankBuffer);
        String cat = rankCatBuf;
        int mr = rankMyRankBuf;
        long mv = rankMyValBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeRankingScreen != null) {
                activeRankingScreen.updateRank(cat, mr, mv, copy);
            } else if (open) {
                playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.35f);
                RankingScreen sc = new RankingScreen(cat, mr, mv, copy);
                activeRankingScreen = sc;
                mc.gui.setScreen(sc);
            }
        });
    }

    // ================= 4단계: 관리자 콘솔 패킷 =================
    private void handleAdmBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        admBuffer.clear();
        admWorldBuf = (p.length >= 2 && !p[1].isEmpty()) ? p[1] : "world";
        admWeatherBuf = (p.length >= 3 && !p[2].isEmpty()) ? p[2] : "자연";
        admTimeBuf = (p.length >= 4 && !p[3].isEmpty()) ? p[3] : "자연";
    }

    private void handleAdmItem(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 5) {
            admBuffer.add(new AdminConfigScreen.ToggleEntry(
                    p[1], p[2], p[3], "1".equals(p[4])
            ));
        }
    }

    private void handleAdmEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        List<AdminConfigScreen.ToggleEntry> copy = new ArrayList<>(admBuffer);
        String wn = admWorldBuf;
        String wl = admWeatherBuf;
        String tl = admTimeBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeAdminScreen != null) {
                activeAdminScreen.syncState(copy, wn, wl, tl, toast, isErr);
            } else {
                playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.75f, 1.2f);
                AdminConfigScreen sc = new AdminConfigScreen(copy, wn, wl, tl);
                activeAdminScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 5단계-A: 통합 레벨 패킷 =================
    private void handleLvBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        lvTopBuffer.clear();
        if (p.length >= 12) {
            lvBufLv = (int) parseLong(p[1], 1);
            lvBufMax = (int) parseLong(p[2], 100);
            lvBufXp = parseLong(p[3], 0);
            lvBufReq = parseLong(p[4], 100);
            lvBufRew = parseLong(p[5], 1000);
            lvBufMon = parseLong(p[6], 0);
            lvBufBank = parseLong(p[7], 0);
            lvBufCash = parseLong(p[8], 0);
            lvBufGuild = p[9];
            lvBufPass = (int) parseLong(p[10], 0);
            lvBufRank = (int) parseLong(p[11], 0);
        }
    }

    private void handleLvTop(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 6) {
            lvTopBuffer.add(new LevelScreen.LevelRankEntry(
                    (int) parseLong(p[1], 1), p[2], (int) parseLong(p[3], 1),
                    parseLong(p[4], 0), "1".equals(p[5])));
        }
    }

    private void handleLvEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        List<LevelScreen.LevelRankEntry> copy = new ArrayList<>(lvTopBuffer);
        int lv = lvBufLv, mx = lvBufMax, pt = lvBufPass, rk = lvBufRank;
        long xp = lvBufXp, rq = lvBufReq, rw = lvBufRew, mn = lvBufMon, bk = lvBufBank, cs = lvBufCash;
        String gn = lvBufGuild;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeLevelScreen != null) {
                activeLevelScreen.updateData(lv, mx, xp, rq, rw, mn, bk, cs, gn, pt, rk, copy);
            } else {
                playSound(SoundEvents.PLAYER_LEVELUP, 0.65f, 1.35f);
                LevelScreen sc = new LevelScreen(lv, mx, xp, rq, rw, mn, bk, cs, gn, pt, rk, copy);
                activeLevelScreen = sc;
                mc.gui.setScreen(sc);
            }
        });
    }

    // ================= 5단계-A: 귤빛 뮤직 플레이어 패킷 =================
    private void handleBgmBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        bgmBuffer.clear();
        bgmPlayingBuf = (p.length >= 2) ? (int) parseLong(p[1], 0) : 0;
        bgmModeBuf = (p.length >= 3 && !p[2].isEmpty()) ? p[2] : "repeat_all";
        bgmVolBuf = (p.length >= 4) ? (int) parseLong(p[3], 70) : 70;
    }

    private void handleBgmTrack(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 5) {
            bgmBuffer.add(new MusicPlayerScreen.TrackEntry(
                    (int) parseLong(p[1], 1), p[2], p[3], (int) parseLong(p[4], 210)));
        }
    }

    private void handleBgmEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        List<MusicPlayerScreen.TrackEntry> copy = new ArrayList<>(bgmBuffer);
        int pid = bgmPlayingBuf, vol = bgmVolBuf;
        String mode = bgmModeBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeMusicScreen != null) {
                activeMusicScreen.syncState(pid, mode, vol, copy, toast);
            } else {
                playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.7f, 1.25f);
                MusicPlayerScreen sc = new MusicPlayerScreen(pid, mode, vol, copy);
                activeMusicScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.syncState(pid, mode, vol, copy, toast);
            }
        });
    }

    // ================= 5단계-A: 모험가 파티 패킷 =================
    private void handlePtyBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        ptyBuffer.clear();
        ptyInBuf = (p.length >= 2) && "1".equals(p[1]);
        ptyLeaderBuf = (p.length >= 3) && "1".equals(p[2]);
        ptyMaxBuf = (p.length >= 4) ? (int) parseLong(p[3], 6) : 6;
        ptyPendingBuf = (p.length >= 5) ? p[4] : "";
    }

    private void handlePtyMem(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 6) {
            ptyBuffer.add(new PartyScreen.PartyMember(
                    p[1], "1".equals(p[2]), "1".equals(p[3]), p[4], (int) parseLong(p[5], 20)));
        }
    }

    private void handlePtyEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<PartyScreen.PartyMember> copy = new ArrayList<>(ptyBuffer);
        boolean inP = ptyInBuf, amL = ptyLeaderBuf;
        int mx = ptyMaxBuf;
        String pend = ptyPendingBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activePartyScreen != null) {
                activePartyScreen.syncState(inP, amL, mx, pend, copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.2f);
                PartyScreen sc = new PartyScreen(inP, amL, mx, pend, copy);
                activePartyScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 5단계-A: 길드 통합 관리 패킷 =================
    private void handleGldBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        gldBuffer.clear();
        if (p.length >= 11) {
            gldInBuf = "1".equals(p[1]);
            gldLeaderBuf = "1".equals(p[2]);
            gldOfficerBuf = "1".equals(p[3]);
            gldNameBuf = p[4];
            gldLvBuf = (int) parseLong(p[5], 1);
            gldMaxBuf = (int) parseLong(p[6], 10);
            gldBankBuf = parseLong(p[7], 0);
            gldNextCostBuf = parseLong(p[8], 0);
            gldBuffBuf = p[9];
            gldPendingBuf = p[10];
        }
    }

    private void handleGldMem(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 4) {
            gldBuffer.add(new GuildScreen.GuildMember(p[1], p[2], "1".equals(p[3])));
        }
    }

    private void handleGldEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<GuildScreen.GuildMember> copy = new ArrayList<>(gldBuffer);
        boolean inG = gldInBuf, isL = gldLeaderBuf, isO = gldOfficerBuf;
        String gn = gldNameBuf, bd = gldBuffBuf, pg = gldPendingBuf;
        int lv = gldLvBuf, mx = gldMaxBuf;
        long bk = gldBankBuf, nc = gldNextCostBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeGuildScreen != null) {
                activeGuildScreen.syncState(inG, isL, isO, gn, lv, mx, bk, nc, bd, pg, copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.UI_TOAST_IN, 0.7f, 1.2f);
                GuildScreen sc = new GuildScreen(inG, isL, isO, gn, lv, mx, bk, nc, bd, pg, copy);
                activeGuildScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 5단계-B: 시즌 배틀패스 패킷 =================
    private void handleBpBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        bpTierBuffer.clear();
        bpMisBuffer.clear();
        if (p.length >= 5) {
            bpSeasonBuf = (int) parseLong(p[1], 1);
            bpTierBuf = (int) parseLong(p[2], 0);
            bpXpBuf = (int) parseLong(p[3], 0);
            bpMaxXpBuf = (int) parseLong(p[4], 1000);
        }
    }

    private void handleBpTier(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 6) {
            bpTierBuffer.add(new BattlePassScreen.TierEntry(
                    (int) parseLong(p[1], 1), parseLong(p[2], 0), p[3],
                    "1".equals(p[4]), "1".equals(p[5])));
        }
    }

    private void handleBpMis(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 6) {
            bpMisBuffer.add(new BattlePassScreen.MissionEntry(
                    p[1], p[2], (int) parseLong(p[3], 0), (int) parseLong(p[4], 1), "1".equals(p[5])));
        }
    }

    private void handleBpEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<BattlePassScreen.TierEntry> tCopy = new ArrayList<>(bpTierBuffer);
        List<BattlePassScreen.MissionEntry> mCopy = new ArrayList<>(bpMisBuffer);
        int s = bpSeasonBuf, tr = bpTierBuf, xp = bpXpBuf, mx = bpMaxXpBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeBattlePassScreen != null) {
                activeBattlePassScreen.syncState(s, tr, xp, mx, tCopy, mCopy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.65f, 1.2f);
                BattlePassScreen sc = new BattlePassScreen(s, tr, xp, mx, tCopy, mCopy);
                activeBattlePassScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 5단계-B: 전 아이템 도감 패킷 =================
    private void handleDexBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        dexBuffer.clear();
        if (p.length >= 6) {
            dexOwnBuf = (int) parseLong(p[1], 0);
            dexTotBuf = (int) parseLong(p[2], 1);
            dexPgBuf = (int) parseLong(p[3], 1);
            dexMaxPgBuf = (int) parseLong(p[4], 1);
            dexFilterBuf = p[5];
        }
    }

    private void handleDexItem(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 3) {
            dexBuffer.add(new CodexScreen.DexEntry(p[1], "1".equals(p[2])));
        }
    }

    private void handleDexEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<CodexScreen.DexEntry> copy = new ArrayList<>(dexBuffer);
        int ow = dexOwnBuf, tot = dexTotBuf, pg = dexPgBuf, mpg = dexMaxPgBuf;
        String fl = dexFilterBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (activeCodexScreen != null) {
                activeCodexScreen.syncState(ow, tot, pg, mpg, fl, copy, toast, isErr, celeb);
            } else if (open) {
                playSound(SoundEvents.BOOK_PAGE_TURN, 0.8f, 1.15f);
                CodexScreen sc = new CodexScreen(ow, tot, pg, mpg, fl, copy);
                activeCodexScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 5단계-B: 명예의 칭호 패킷 =================
    private void handleTitBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        titBuffer.clear();
        titEqIdBuf = (p.length >= 2) ? p[1] : "";
        titEqTagBuf = (p.length >= 3) ? p[2] : "없음";
    }

    private void handleTitItem(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 7) {
            titBuffer.add(new GyulTitleScreen.TitleEntry(
                    p[1], p[2], p[3], p[4], "1".equals(p[5]), "1".equals(p[6])));
        }
    }

    private void handleTitEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<GyulTitleScreen.TitleEntry> copy = new ArrayList<>(titBuffer);
        String eqId = titEqIdBuf, eqTag = titEqTagBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activeTitleScreen != null) {
                activeTitleScreen.syncState(eqId, eqTag, copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, 1.3f);
                GyulTitleScreen sc = new GyulTitleScreen(eqId, eqTag, copy);
                activeTitleScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    // ================= 5단계-B: 미니 펫 성소 패킷 =================
    private void handlePetBegin(String raw) {
        String[] p = raw.split("\\|", -1);
        petBuffer.clear();
        petMonBuf = (p.length >= 2) ? parseLong(p[1], 0) : 0;
        petNameBuf = (p.length >= 3) ? p[2] : "";
    }

    private void handlePetItem(String raw) {
        String[] p = raw.split("\\|", -1);
        if (p.length >= 7) {
            petBuffer.add(new PetScreen.PetEntry(
                    p[1], p[2], p[3], parseLong(p[4], 0), "1".equals(p[5]), "1".equals(p[6])));
        }
    }

    private void handlePetEnd(String raw) {
        String[] p = raw.split("\\|", -1);
        boolean open = (p.length >= 2) && "1".equals(p[1]);
        String toast = (p.length >= 3) ? p[2] : "";
        boolean isErr = (p.length >= 4) && "1".equals(p[3]);
        boolean celeb = (p.length >= 5) && "1".equals(p[4]);
        List<PetScreen.PetEntry> copy = new ArrayList<>(petBuffer);
        long mon = petMonBuf;
        String cnm = petNameBuf;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!open && activePetScreen != null) {
                activePetScreen.syncState(mon, cnm, copy, toast, isErr, celeb);
            } else {
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, 1.4f);
                PetScreen sc = new PetScreen(mon, cnm, copy);
                activePetScreen = sc;
                mc.gui.setScreen(sc);
                if (!toast.isEmpty()) sc.showToast(toast, isErr);
            }
        });
    }

    private static long parseLong(String s, long fallback) {
        try {
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    public static void sendServerCommand(String cmdNoSlash) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand(cmdNoSlash);
        }
    }

    public static void playSound(SoundEvent sound, float vol, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, vol));
        }
    }

    public static void playSound(Holder<SoundEvent> sound, float vol, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getSoundManager() != null && sound != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), pitch, vol));
        }
    }
}
