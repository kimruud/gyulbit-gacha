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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 귤빛마을 통합 상점 (캐시 상점급 부드러운 라운드 UI · 24종 개별 투명 일러스트 · 시세/등급제/일괄판매 · 한글 금액 병기)
 */
public class UnifiedShopScreen extends Screen {
    public record ShopItemEntry(
            String id,
            String cat,
            String subCat,
            String name,
            long buyPrice,
            long sellPrice,
            String shopKey,
            String slotKey,
            String desc
    ) {}

    private record MainCat(String id, String label, int accentRgb) {}

    private static final List<MainCat> MAIN_CATS = List.of(
            new MainCat("farm", "🌾 농사", 0xFF22C55E),
            new MainCat("mine", "⛏ 광물·채굴", 0xFF38BDF8),
            new MainCat("build", "🧱 건축·블록", 0xFFF59E0B),
            new MainCat("cook", "🍳 요리·재료", 0xFFFB923C),
            new MainCat("util", "✨ 편의·기타", 0xFFA855F7)
    );

    private static final Identifier TEX_BG = GyulUiKit.tex("bg_unified_shop.png");

    // 8종 공용 카테고리 아이콘
    private static final Identifier ICON_CROP = GyulUiKit.tex("shop_icon_crop.png");
    private static final Identifier ICON_CUSTOM = GyulUiKit.tex("shop_icon_custom.png");
    private static final Identifier ICON_POT = GyulUiKit.tex("shop_icon_pot.png");
    private static final Identifier ICON_MACHINE = GyulUiKit.tex("shop_icon_machine.png");
    private static final Identifier ICON_ORE = GyulUiKit.tex("shop_icon_ore.png");
    private static final Identifier ICON_BLOCK = GyulUiKit.tex("shop_icon_block.png");
    private static final Identifier ICON_FOOD = GyulUiKit.tex("shop_icon_food.png");
    private static final Identifier ICON_UTIL = GyulUiKit.tex("shop_icon_util.png");

    // 24종 개별 전용 투명 일러스트
    private static final Map<String, Identifier> SPECIFIC_ICONS = new HashMap<>();
    static {
        String[] crops = {
                "tangerine", "strawberry", "grape", "tomato",
                "corn", "chili", "watermelon", "cabbage",
                "eggplant", "pineapple", "blueberry", "peach"
        };
        for (String c : crops) {
            Identifier ic = GyulUiKit.tex("icon_crop_" + c + ".png");
            SPECIFIC_ICONS.put("cseed_" + c, ic);
            SPECIFIC_ICONS.put("charv_" + c, ic);
        }
        SPECIFIC_ICONS.put("cpot_basic", GyulUiKit.tex("icon_pot_basic.png"));
        SPECIFIC_ICONS.put("cpot_gold", GyulUiKit.tex("icon_pot_gold.png"));
        SPECIFIC_ICONS.put("cwater", GyulUiKit.tex("icon_pot_water.png"));
        SPECIFIC_ICONS.put("csprink_iron", GyulUiKit.tex("icon_sprink_iron.png"));
        SPECIFIC_ICONS.put("csprink_gold", GyulUiKit.tex("icon_sprink_gold.png"));
        SPECIFIC_ICONS.put("csprink_diamond", GyulUiKit.tex("icon_sprink_diamond.png"));

        Identifier icVComb = GyulUiKit.tex("icon_fm_vcomb.png");
        Identifier icCComb = GyulUiKit.tex("icon_fm_ccomb.png");
        Identifier icVSeed = GyulUiKit.tex("icon_fm_vseed.png");
        Identifier icCSeed = GyulUiKit.tex("icon_fm_cseed.png");
        Identifier icFuel = GyulUiKit.tex("icon_fm_fuel.png");
        Identifier icRep = GyulUiKit.tex("icon_fm_repair.png");

        SPECIFIC_ICONS.put("fm_vcomb_s", icVComb);
        SPECIFIC_ICONS.put("fm_vcomb_m", icVComb);
        SPECIFIC_ICONS.put("fm_vcomb_l", icVComb);
        SPECIFIC_ICONS.put("fm_ccomb_s", icCComb);
        SPECIFIC_ICONS.put("fm_ccomb_m", icCComb);
        SPECIFIC_ICONS.put("fm_ccomb_l", icCComb);
        SPECIFIC_ICONS.put("fm_vseed_s", icVSeed);
        SPECIFIC_ICONS.put("fm_vseed_m", icVSeed);
        SPECIFIC_ICONS.put("fm_vseed_l", icVSeed);
        SPECIFIC_ICONS.put("fm_cseed_s", icCSeed);
        SPECIFIC_ICONS.put("fm_cseed_m", icCSeed);
        SPECIFIC_ICONS.put("fm_cseed_l", icCSeed);
        SPECIFIC_ICONS.put("fm_fuel", icFuel);
        SPECIFIC_ICONS.put("fm_rep_bolt", icRep);
        SPECIFIC_ICONS.put("fm_rep_oil", icRep);
        SPECIFIC_ICONS.put("fm_rep_tire", icRep);
        SPECIFIC_ICONS.put("fm_rep_engine", icRep);
        SPECIFIC_ICONS.put("fm_rep_all", icRep);
        String[] furns = {"chair", "sofa", "table", "streetlamp", "mailbox", "plant_stand", "bookshelf", "bench", "cafesign", "moodlamp"};
        for (String f : furns) {
            SPECIFIC_ICONS.put("furn_" + f, GyulUiKit.tex("icon_furn_" + f + ".png"));
        }
    }

    // 바닐라 영문 아이템명 -> 한글 번역 사전
    private static final Map<String, String> KO_MAP = new HashMap<>();
    static {
        KO_MAP.put("wheat seeds", "밀 씨앗");
        KO_MAP.put("wheat", "밀");
        KO_MAP.put("pumpkin seeds", "호박 씨앗");
        KO_MAP.put("pumpkin", "호박");
        KO_MAP.put("carved pumpkin", "조각된 호박");
        KO_MAP.put("jack o lantern", "잭오랜턴");
        KO_MAP.put("melon seeds", "수박 씨앗");
        KO_MAP.put("melon slice", "수박 조각");
        KO_MAP.put("melon", "수박 블록");
        KO_MAP.put("beetroot seeds", "비트 씨앗");
        KO_MAP.put("beetroot", "비트");
        KO_MAP.put("carrot", "당근");
        KO_MAP.put("golden carrot", "황금 당근");
        KO_MAP.put("potato", "감자");
        KO_MAP.put("baked potato", "구운 감자");
        KO_MAP.put("poisonous potato", "독이 있는 감자");
        KO_MAP.put("sugar cane", "사탕수수");
        KO_MAP.put("sugar", "설탕");
        KO_MAP.put("cocoa beans", "코코아 콩");
        KO_MAP.put("nether wart", "네더 사마귀");
        KO_MAP.put("sweet berries", "달콤한 열매");
        KO_MAP.put("glow berries", "발광 열매");
        KO_MAP.put("bamboo", "대나무");
        KO_MAP.put("cactus", "선인장");
        KO_MAP.put("kelp", "켈프");
        KO_MAP.put("dried kelp", "말린 켈프");
        KO_MAP.put("apple", "사과");
        KO_MAP.put("golden apple", "황금 사과");
        KO_MAP.put("enchanted golden apple", "마법이 부여된 황금 사과");
        KO_MAP.put("chorus fruit", "후렴과");
        KO_MAP.put("red mushroom", "빨간 버섯");
        KO_MAP.put("brown mushroom", "갈색 버섯");
        KO_MAP.put("crimson fungus", "진홍빛 균");
        KO_MAP.put("warped fungus", "뒤틀린 균");
        KO_MAP.put("bone meal", "뼛가루");
        KO_MAP.put("bone", "뼈");
        KO_MAP.put("hay block", "건초 더미");
        KO_MAP.put("hay bale", "건초 더미");
        KO_MAP.put("torchflower seeds", "횃불꽃 씨앗");
        KO_MAP.put("pitcher pod", "벌레잡이풀 꼬투리");
        KO_MAP.put("honeycomb", "벌집 조각");
        KO_MAP.put("honey bottle", "꿀이 든 병");
        KO_MAP.put("honey block", "꿀 블록");
        KO_MAP.put("egg", "달걀");
        KO_MAP.put("milk bucket", "우유 양동이");
        KO_MAP.put("water bucket", "물 양동이");
        KO_MAP.put("lava bucket", "용암 양동이");
        KO_MAP.put("bucket", "양동이");
        KO_MAP.put("composter", "퇴비통");
        KO_MAP.put("farmland", "경작지");

        KO_MAP.put("oak sapling", "참나무 묘목");
        KO_MAP.put("spruce sapling", "가문비나무 묘목");
        KO_MAP.put("birch sapling", "자작나무 묘목");
        KO_MAP.put("jungle sapling", "정글나무 묘목");
        KO_MAP.put("acacia sapling", "아카시아나무 묘목");
        KO_MAP.put("dark oak sapling", "짙은 참나무 묘목");
        KO_MAP.put("cherry sapling", "벚나무 묘목");
        KO_MAP.put("mangrove propagule", "맹그로브 주아");
        KO_MAP.put("oak log", "참나무 원목");
        KO_MAP.put("spruce log", "가문비나무 원목");
        KO_MAP.put("birch log", "자작나무 원목");
        KO_MAP.put("jungle log", "정글나무 원목");
        KO_MAP.put("acacia log", "아카시아나무 원목");
        KO_MAP.put("dark oak log", "짙은 참나무 원목");
        KO_MAP.put("cherry log", "벚나무 원목");
        KO_MAP.put("mangrove log", "맹그로브 원목");
        KO_MAP.put("oak planks", "참나무 판자");
        KO_MAP.put("spruce planks", "가문비나무 판자");
        KO_MAP.put("birch planks", "자작나무 판자");
        KO_MAP.put("jungle planks", "정글나무 판자");
        KO_MAP.put("acacia planks", "아카시아나무 판자");
        KO_MAP.put("dark oak planks", "짙은 참나무 판자");
        KO_MAP.put("cherry planks", "벚나무 판자");
        KO_MAP.put("stick", "막대기");

        KO_MAP.put("coal", "석탄");
        KO_MAP.put("charcoal", "숯");
        KO_MAP.put("coal block", "석탄 블록");
        KO_MAP.put("raw copper", "구리 원석");
        KO_MAP.put("copper ingot", "구리 주괴");
        KO_MAP.put("copper block", "구리 블록");
        KO_MAP.put("raw iron", "철 원석");
        KO_MAP.put("iron ingot", "철 주괴");
        KO_MAP.put("iron nugget", "철 조각");
        KO_MAP.put("iron block", "철 블록");
        KO_MAP.put("raw gold", "금 원석");
        KO_MAP.put("gold ingot", "금 주괴");
        KO_MAP.put("gold nugget", "금 조각");
        KO_MAP.put("gold block", "금 블록");
        KO_MAP.put("redstone", "레드스톤 가루");
        KO_MAP.put("redstone dust", "레드스톤 가루");
        KO_MAP.put("redstone block", "레드스톤 블록");
        KO_MAP.put("lapis lazuli", "청금석");
        KO_MAP.put("lapis block", "청금석 블록");
        KO_MAP.put("diamond", "다이아몬드");
        KO_MAP.put("diamond block", "다이아몬드 블록");
        KO_MAP.put("emerald", "에메랄드");
        KO_MAP.put("emerald block", "에메랄드 블록");
        KO_MAP.put("quartz", "네더 석영");
        KO_MAP.put("nether quartz", "네더 석영");
        KO_MAP.put("quartz block", "석영 블록");
        KO_MAP.put("amethyst shard", "자수정 조각");
        KO_MAP.put("amethyst block", "자수정 블록");
        KO_MAP.put("ancient debris", "고대 잔해");
        KO_MAP.put("netherite scrap", "네더라이트 파편");
        KO_MAP.put("netherite ingot", "네더라이트 주괴");
        KO_MAP.put("netherite block", "네더라이트 블록");
        KO_MAP.put("flint", "부싯돌");
        KO_MAP.put("obsidian", "흑요석");
        KO_MAP.put("crying obsidian", "우는 흑요석");
        KO_MAP.put("glowstone dust", "발광석 가루");
        KO_MAP.put("glowstone", "발광석");

        KO_MAP.put("stone", "돌");
        KO_MAP.put("cobblestone", "조약돌");
        KO_MAP.put("smooth stone", "매끄러운 돌");
        KO_MAP.put("stone bricks", "석재 벽돌");
        KO_MAP.put("mossy cobblestone", "이끼 낀 조약돌");
        KO_MAP.put("granite", "화강암");
        KO_MAP.put("diorite", "섬록암");
        KO_MAP.put("andesite", "안산암");
        KO_MAP.put("deepslate", "심층암");
        KO_MAP.put("cobbled deepslate", "심층암 조약돌");
        KO_MAP.put("calcite", "방해석");
        KO_MAP.put("tuff", "응회암");
        KO_MAP.put("dirt", "흙");
        KO_MAP.put("grass block", "잔디 블록");
        KO_MAP.put("coarse dirt", "거친 흙");
        KO_MAP.put("podzol", "회백토");
        KO_MAP.put("mycelium", "균사체");
        KO_MAP.put("sand", "모래");
        KO_MAP.put("red sand", "붉은 모래");
        KO_MAP.put("sandstone", "사암");
        KO_MAP.put("gravel", "자갈");
        KO_MAP.put("clay", "점토 블록");
        KO_MAP.put("clay ball", "점토 덩이");
        KO_MAP.put("brick", "벽돌");
        KO_MAP.put("bricks", "벽돌 블록");
        KO_MAP.put("terracotta", "테라코타");
        KO_MAP.put("glass", "유리");
        KO_MAP.put("glass pane", "유리판");
        KO_MAP.put("tinted glass", "차광 유리");
        KO_MAP.put("white wool", "하얀색 양털");
        KO_MAP.put("white concrete", "하얀색 콘크리트");
        KO_MAP.put("sea lantern", "바다 랜턴");
        KO_MAP.put("lantern", "랜턴");
        KO_MAP.put("soul lantern", "영혼 랜턴");
        KO_MAP.put("torch", "횃불");
        KO_MAP.put("shroomlight", "버섯불");
        KO_MAP.put("end rod", "엔드 막대기");
        KO_MAP.put("ice", "얼음");
        KO_MAP.put("packed ice", "꽁꽁 언 얼음");
        KO_MAP.put("blue ice", "푸른 얼음");
        KO_MAP.put("snow block", "눈 블록");
        KO_MAP.put("moss block", "이끼 블록");
        KO_MAP.put("netherrack", "네더랙");
        KO_MAP.put("soul sand", "영혼 모래");
        KO_MAP.put("soul soil", "영혼 흙");
        KO_MAP.put("blackstone", "흑암");
        KO_MAP.put("basalt", "현무암");
        KO_MAP.put("end stone", "엔드 돌");
        KO_MAP.put("purpur block", "퍼퍼 블록");
        KO_MAP.put("prismarine", "프리즈머린");
        KO_MAP.put("bookshelf", "책장");
        KO_MAP.put("chest", "상자");
        KO_MAP.put("barrel", "통");
        KO_MAP.put("crafting table", "제작대");
        KO_MAP.put("furnace", "화로");
        KO_MAP.put("blast furnace", "용광로");
        KO_MAP.put("smoker", "훈연기");
        KO_MAP.put("anvil", "모루");
        KO_MAP.put("enchanting table", "마법 부여대");
        KO_MAP.put("beacon", "신호기");
        KO_MAP.put("hopper", "호퍼");
        KO_MAP.put("piston", "피스톤");
        KO_MAP.put("sticky piston", "끈끈이 피스톤");
        KO_MAP.put("observer", "관측기");
        KO_MAP.put("dispenser", "발사기");
        KO_MAP.put("dropper", "공급기");
        KO_MAP.put("redstone lamp", "레드스톤 조명");
        KO_MAP.put("repeater", "레드스톤 중계기");
        KO_MAP.put("comparator", "레드스톤 비교기");

        KO_MAP.put("bread", "빵");
        KO_MAP.put("cookie", "쿠키");
        KO_MAP.put("cake", "케이크");
        KO_MAP.put("pumpkin pie", "호박 파이");
        KO_MAP.put("mushroom stew", "버섯 스튜");
        KO_MAP.put("beetroot soup", "비트 수프");
        KO_MAP.put("rabbit stew", "토끼 스튜");
        KO_MAP.put("beef", "익히지 않은 소고기");
        KO_MAP.put("raw beef", "익히지 않은 소고기");
        KO_MAP.put("cooked beef", "스테이크");
        KO_MAP.put("steak", "스테이크");
        KO_MAP.put("porkchop", "익히지 않은 돼지고기");
        KO_MAP.put("raw porkchop", "익히지 않은 돼지고기");
        KO_MAP.put("cooked porkchop", "구운 돼지고기");
        KO_MAP.put("chicken", "익히지 않은 닭고기");
        KO_MAP.put("raw chicken", "익히지 않은 닭고기");
        KO_MAP.put("cooked chicken", "구운 닭고기");
        KO_MAP.put("mutton", "익히지 않은 양고기");
        KO_MAP.put("cooked mutton", "구운 양고기");
        KO_MAP.put("rabbit", "익히지 않은 토끼고기");
        KO_MAP.put("cooked rabbit", "구운 토끼고기");
        KO_MAP.put("cod", "생 대구");
        KO_MAP.put("raw cod", "생 대구");
        KO_MAP.put("cooked cod", "구운 대구");
        KO_MAP.put("salmon", "생 연어");
        KO_MAP.put("raw salmon", "생 연어");
        KO_MAP.put("cooked salmon", "구운 연어");
        KO_MAP.put("tropical fish", "열대어");
        KO_MAP.put("pufferfish", "복어");

        KO_MAP.put("ender pearl", "엔더 진주");
        KO_MAP.put("ender eye", "엔더의 눈");
        KO_MAP.put("blaze rod", "블레이즈 막대");
        KO_MAP.put("blaze powder", "블레이즈 가루");
        KO_MAP.put("ghast tear", "가스트의 눈물");
        KO_MAP.put("magma cream", "마그마 크림");
        KO_MAP.put("slime ball", "슬라임볼");
        KO_MAP.put("slimeball", "슬라임볼");
        KO_MAP.put("slime block", "슬라임 블록");
        KO_MAP.put("string", "실");
        KO_MAP.put("leather", "가죽");
        KO_MAP.put("feather", "깃털");
        KO_MAP.put("gunpowder", "화약");
        KO_MAP.put("spider eye", "거미 눈");
        KO_MAP.put("rotten flesh", "썩은 살점");
        KO_MAP.put("ink sac", "먹물 주머니");
        KO_MAP.put("glow ink sac", "발광 먹물 주머니");
        KO_MAP.put("paper", "종이");
        KO_MAP.put("book", "책");
        KO_MAP.put("experience bottle", "경험치 병");
        KO_MAP.put("name tag", "이름표");
        KO_MAP.put("saddle", "안장");
        KO_MAP.put("lead", "끈");
        KO_MAP.put("sponge", "스펀지");
        KO_MAP.put("shulker box", "셜커 상자");
        KO_MAP.put("shulker shell", "셜커 껍데기");
        KO_MAP.put("elytra", "겉날개");
        KO_MAP.put("firework rocket", "폭죽 로켓");
        KO_MAP.put("totem of undying", "불사의 토템");
        KO_MAP.put("nether star", "네더의 별");
        KO_MAP.put("heart of the sea", "바다의 심장");
        KO_MAP.put("nautilus shell", "앵무조개 껍데기");
        KO_MAP.put("phantom membrane", "팬텀 막");
        KO_MAP.put("scaffolding", "비계");
        KO_MAP.put("ladder", "사다리");
        KO_MAP.put("rail", "레일");
        KO_MAP.put("powered rail", "파워 레일");
        KO_MAP.put("minecart", "광산 수레");
        KO_MAP.put("boat", "보트");
        KO_MAP.put("oak boat", "참나무 보트");
        KO_MAP.put("fishing rod", "낚싯대");
        KO_MAP.put("shears", "가위");
        KO_MAP.put("flint and steel", "부싯돌과 부시");
        KO_MAP.put("compass", "나침반");
        KO_MAP.put("clock", "시계");
        KO_MAP.put("spyglass", "망원경");
        KO_MAP.put("map", "지도");
        KO_MAP.put("filled map", "지도");
        KO_MAP.put("empty map", "빈 지도");
        KO_MAP.put("glass bottle", "유리병");
        KO_MAP.put("bowl", "그릇");
        KO_MAP.put("flower pot", "화분");
        KO_MAP.put("item frame", "아이템 액자");
        KO_MAP.put("glow item frame", "발광 아이템 액자");
        KO_MAP.put("armor stand", "갑옷 거치대");
        KO_MAP.put("painting", "그림");
        KO_MAP.put("oak sign", "참나무 표지판");
        KO_MAP.put("bed", "침대");
        KO_MAP.put("white bed", "하얀색 침대");
    }

    private static boolean hasHangul(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0xAC00 && c <= 0xD7A3) return true;
        }
        return false;
    }

    public static String translateKo(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        if (hasHangul(raw)) return raw;
        String key = raw.trim().toLowerCase(Locale.ROOT).replace('_', ' ').replaceAll("\\s+", " ");
        if (key.startsWith("minecraft:")) key = key.substring(10);
        int orIdx = key.indexOf(" or ");
        if (orIdx > 0) key = key.substring(0, orIdx).trim();
        if (key.startsWith("a ")) key = key.substring(2);
        else if (key.startsWith("an ")) key = key.substring(3);
        String direct = KO_MAP.get(key);
        if (direct != null) return direct;

        String[][] colors = {
                {"white ", "하얀색 "}, {"orange ", "주황색 "}, {"magenta ", "자홍색 "}, {"light blue ", "하늘색 "},
                {"yellow ", "노란색 "}, {"lime ", "연두색 "}, {"pink ", "분홍색 "}, {"gray ", "회색 "},
                {"light gray ", "회백색 "}, {"cyan ", "청록색 "}, {"purple ", "보라색 "}, {"blue ", "파란색 "},
                {"brown ", "갈색 "}, {"green ", "초록색 "}, {"red ", "빨간색 "}, {"black ", "검은색 "}
        };
        String prefixKo = "";
        String rest = key;
        for (String[] c : colors) {
            if (rest.startsWith(c[0])) {
                prefixKo += c[1];
                rest = rest.substring(c[0].length());
                break;
            }
        }
        String[][] woods = {
                {"stripped ", "껍질 벗긴 "}, {"polished ", "윤나는 "}, {"deepslate ", "심층암 "},
                {"smooth ", "매끄러운 "}, {"chiseled ", "조각된 "}, {"cracked ", "금 간 "},
                {"mossy ", "이끼 낀 "}, {"cut ", "깎인 "}, {"waxed ", "밀랍 칠한 "},
                {"oak ", "참나무 "}, {"spruce ", "가문비나무 "}, {"birch ", "자작나무 "},
                {"jungle ", "정글나무 "}, {"acacia ", "아카시아나무 "}, {"dark oak ", "짙은 참나무 "},
                {"cherry ", "벚나무 "}, {"mangrove ", "맹그로브 "}, {"bamboo ", "대나무 "},
                {"crimson ", "진홍빛 "}, {"warped ", "뒤틀린 "}
        };
        for (int pass = 0; pass < 2; pass++) {
            for (String[] w : woods) {
                if (rest.startsWith(w[0])) {
                    prefixKo += w[1];
                    rest = rest.substring(w[0].length());
                    break;
                }
            }
        }
        String mappedRest = KO_MAP.get(rest);
        if (mappedRest != null) return prefixKo + mappedRest;

        String[][] suffixes = {
                {" stained glass pane", " 색유리판"}, {" stained glass", " 색유리"},
                {" concrete powder", " 콘크리트 가루"}, {" glazed terracotta", " 유광 테라코타"},
                {" concrete", " 콘크리트"}, {" terracotta", " 테라코타"},
                {" shulker box", " 셜커 상자"}, {" wool", " 양털"}, {" carpet", " 양탄자"},
                {" banner", " 현수막"}, {" dye", " 염료"}, {" candle", " 초"}, {" bed", " 침대"},
                {" planks", " 판자"}, {" log", " 원목"}, {" wood", " 나무"}, {" leaves", " 잎"},
                {" sapling", " 묘목"}, {" stairs", " 계단"}, {" slab", " 반 블록"},
                {" fence gate", " 울타리 문"}, {" fence", " 울타리"}, {" door", " 문"},
                {" trapdoor", " 다락문"}, {" button", " 버튼"}, {" pressure plate", " 압력판"},
                {" sign", " 표지판"}, {" wall", " 담장"}, {" ore", " 광석"},
                {" block", " 블록"}, {" ingot", " 주괴"}, {" seeds", " 씨앗"}, {" glass", " 유리"}
        };
        for (String[] sf : suffixes) {
            if (rest.endsWith(sf[0])) {
                String stem = rest.substring(0, rest.length() - sf[0].length()).trim();
                String stemKo = stem.isEmpty() ? "" : KO_MAP.getOrDefault(stem, stem);
                String combined = (prefixKo + stemKo + sf[1]).trim();
                if (hasHangul(combined)) return combined;
            }
        }
        return raw;
    }

    private static Identifier resolveIcon(ShopItemEntry it) {
        if (it == null) return ICON_UTIL;
        Identifier specific = SPECIFIC_ICONS.get(it.id());
        if (specific != null) return specific;
        String nm = it.name() == null ? "" : it.name();
        String sub = it.subCat() == null ? "" : it.subCat();
        if (nm.contains("감귤")) return SPECIFIC_ICONS.get("cseed_tangerine");
        if (nm.contains("딸기")) return SPECIFIC_ICONS.get("cseed_strawberry");
        if (nm.contains("포도")) return SPECIFIC_ICONS.get("cseed_grape");
        if (nm.contains("토마토")) return SPECIFIC_ICONS.get("cseed_tomato");
        if (nm.contains("옥수수")) return SPECIFIC_ICONS.get("cseed_corn");
        if (nm.contains("고추")) return SPECIFIC_ICONS.get("cseed_chili");
        if (nm.contains("수박")) return SPECIFIC_ICONS.get("cseed_watermelon");
        if (nm.contains("양배추")) return SPECIFIC_ICONS.get("cseed_cabbage");
        if (nm.contains("가지")) return SPECIFIC_ICONS.get("cseed_eggplant");
        if (nm.contains("파인애플")) return SPECIFIC_ICONS.get("cseed_pineapple");
        if (nm.contains("블루베리")) return SPECIFIC_ICONS.get("cseed_blueberry");
        if (nm.contains("복숭아")) return SPECIFIC_ICONS.get("cseed_peach");
        if (sub.contains("농기계")) return ICON_MACHINE;
        if (sub.contains("화분") || sub.contains("스프링클러")) return ICON_POT;
        if (sub.contains("커스텀") || sub.contains("시세")) return ICON_CUSTOM;
        return switch (it.cat()) {
            case "farm" -> ICON_CROP;
            case "mine" -> ICON_ORE;
            case "build" -> ICON_BLOCK;
            case "cook" -> ICON_FOOD;
            default -> ICON_UTIL;
        };
    }

    private static int resolveAccent(String cat) {
        for (MainCat mc : MAIN_CATS) {
            if (mc.id().equals(cat)) return mc.accentRgb();
        }
        return 0xFFF59E0B;
    }

    private final List<ShopItemEntry> allItems = new ArrayList<>();
    private final List<GyulUiKit.HitRect> hits = new ArrayList<>();
    private final List<GyulUiKit.BurstParticle> burstParticles = new ArrayList<>();

    private String activeMainCat = "farm";
    private String activeSubCat = "전체";
    private String selectedId = "";
    private int page = 0;

    private EditBox searchBox;
    private EditBox qtyBox;
    private String lastSearch = "";

    private final long openMs = Util.getMillis();
    private long lastFrameMs = openMs;
    private double displayedMoney = GyulbitGachaMod.playerMoney;

    private String toastMsg = "";
    private boolean toastErr = false;
    private long toastUntilMs = 0;

    public UnifiedShopScreen(List<ShopItemEntry> items, String initCat) {
        super(Component.literal("귤빛마을 통합 상점"));
        if (items != null) {
            for (ShopItemEntry it : items) {
                if (!"weapon".equals(it.cat())) this.allItems.add(it);
            }
        }
        if (initCat != null && !initCat.isEmpty() && !"weapon".equals(initCat)) {
            this.activeMainCat = initCat;
        }
        ensureSelection();
    }

    public void updateItems(List<ShopItemEntry> items) {
        this.allItems.clear();
        if (items != null) {
            for (ShopItemEntry it : items) {
                if (!"weapon".equals(it.cat())) this.allItems.add(it);
            }
        }
        ensureSelection();
    }

    public void showToast(String msg, boolean isErr) {
        this.toastMsg = msg;
        this.toastErr = isErr;
        this.toastUntilMs = Util.getMillis() + 2800;
    }

    public void triggerTradeBurst() {
        int[] pal = {0xFDE047, 0x34D399, 0xFBBF24, 0xFFFFFF};
        GyulUiKit.spawnBurst(burstParticles, this.width * 0.68f, this.height * 0.56f, 46, pal);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int frameW = Math.min(this.width - 20, 536);
        int frameH = Math.min(this.height - 16, 318);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2;

        int searchW = Math.min(132, Math.max(88, frameW / 4));
        this.searchBox = new EditBox(this.font, fx + frameW - searchW - 34, fy + 10, searchW, 18, Component.literal("검색"));
        this.searchBox.setMaxLength(32);
        this.searchBox.setValue(lastSearch);
        this.addRenderableWidget(this.searchBox);

        int leftW = (int) (frameW * 0.55);
        int rightX = fx + 12 + leftW + 8;
        int rightW = frameW - 24 - leftW - 8;
        int qtyY = fy + frameH - 76;
        this.qtyBox = new EditBox(this.font, rightX + 12, qtyY, Math.max(54, rightW - 24), 16, Component.literal("수량"));
        this.qtyBox.setMaxLength(5);
        this.qtyBox.setValue("1");
        this.addRenderableWidget(this.qtyBox);
    }

    @Override
    public void removed() {
        super.removed();
        if (GyulbitGachaMod.activeShopScreen == this) {
            GyulbitGachaMod.activeShopScreen = null;
        }
    }

    private List<String> getSubCategories(String mainCat) {
        Set<String> set = new LinkedHashSet<>();
        set.add("전체");
        if ("farm".equals(mainCat)) {
            set.add("일반 농작물");
            set.add("커스텀 씨앗");
            set.add("작물 판매(시세)");
            set.add("화분·스프링클러");
            set.add("농기계·연료");
        }
        if ("build".equals(mainCat)) {
            set.add("가구·인테리어");
        }
        for (ShopItemEntry it : allItems) {
            if (mainCat.equals(it.cat()) && it.subCat() != null && !it.subCat().isEmpty()) {
                set.add(it.subCat());
            }
        }
        return new ArrayList<>(set);
    }

    private List<ShopItemEntry> getFilteredItems() {
        String q = (searchBox != null) ? searchBox.getValue().trim().toLowerCase(Locale.ROOT) : "";
        List<ShopItemEntry> out = new ArrayList<>();
        for (ShopItemEntry it : allItems) {
            if (!q.isEmpty()) {
                String ko = translateKo(it.name()).toLowerCase(Locale.ROOT);
                if (ko.contains(q)
                        || it.name().toLowerCase(Locale.ROOT).contains(q)
                        || it.subCat().toLowerCase(Locale.ROOT).contains(q)
                        || it.desc().toLowerCase(Locale.ROOT).contains(q)) {
                    out.add(it);
                }
            } else {
                if (!activeMainCat.equals(it.cat())) continue;
                if (!"전체".equals(activeSubCat) && !activeSubCat.equals(it.subCat())) continue;
                out.add(it);
            }
        }
        return out;
    }

    private void ensureSelection() {
        List<ShopItemEntry> list = getFilteredItems();
        if (list.isEmpty()) {
            selectedId = "";
            return;
        }
        for (ShopItemEntry it : list) {
            if (it.id().equals(selectedId)) return;
        }
        selectedId = list.get(0).id();
    }

    private ShopItemEntry getSelectedItem(List<ShopItemEntry> list) {
        for (ShopItemEntry it : list) {
            if (it.id().equals(selectedId)) return it;
        }
        return list.isEmpty() ? null : list.get(0);
    }

    private int getQty() {
        if (qtyBox == null) return 1;
        try {
            int q = Integer.parseInt(qtyBox.getValue().trim());
            return Math.max(1, Math.min(2304, q));
        } catch (Exception e) {
            return 1;
        }
    }

    private void setQty(int q) {
        if (qtyBox != null) qtyBox.setValue(String.valueOf(Math.max(1, q)));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        GyulUiKit.drawFullTex(g, TEX_BG, 0, 0, this.width, this.height);
        g.fillGradient(0, 0, this.width, this.height, 0x66120D08, 0xAA0C0A07);
        GyulUiKit.drawAmbientParticles(g, this.width, this.height, openMs, 0xFDE047, 0xFB923C, 0x86EFAC, 38);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        hits.clear();
        long now = Util.getMillis();
        float dt = Math.min(0.05f, Math.max(0.001f, (now - lastFrameMs) / 1000f));
        lastFrameMs = now;

        float openProg = GyulUiKit.easeOutCubic((now - openMs) / 240f);
        int yOff = (int) ((1f - openProg) * 12f);

        double targetMoney = GyulbitGachaMod.playerMoney;
        displayedMoney += (targetMoney - displayedMoney) * Math.min(1.0, dt * 11.0);
        if (Math.abs(targetMoney - displayedMoney) < 1.0) displayedMoney = targetMoney;

        if (searchBox != null && !searchBox.getValue().equals(lastSearch)) {
            lastSearch = searchBox.getValue();
            page = 0;
            ensureSelection();
        }

        int frameW = Math.min(this.width - 20, 536);
        int frameH = Math.min(this.height - 16, 318);
        int fx = (this.width - frameW) / 2;
        int fy = (this.height - frameH) / 2 + yOff;

        // 부드러운 라운드 글래스 프레임
        GyulUiKit.drawGlassPanel(g, fx, fy, frameW, frameH, 0xE8201812, 0xF0130F0B, 0xDDE5B869, 0xFFF59E0B);

        // 상단 헤더 (한글 금액 단위 병기)
        g.text(this.font, "§6§l🍊 §f§l귤빛마을 통합 상점", fx + 14, fy + 9, 0xFFFFFFFF, true);
        g.text(this.font, "§e보유 소지금: §f§l" + GyulUiKit.fmtWon((long) displayedMoney), fx + 14, fy + 21, 0xFFFDE68A, false);

        // 농사 탭일 때 상단 우측 옆에 [커스텀 작물 일괄판매] 빠른 버튼 제공
        int searchW = Math.min(132, Math.max(88, frameW / 4));
        int sx = fx + frameW - searchW - 34;
        if ("farm".equals(activeMainCat)) {
            int bulkW = 104;
            int bulkX = sx - bulkW - 20;
            int bulkY = fy + 10;
            boolean bulkH = mouseX >= bulkX && mouseX <= bulkX + bulkW && mouseY >= bulkY && mouseY <= bulkY + 18;
            GyulUiKit.drawPillButton(g, this.font, bulkX, bulkY, bulkW, 18, "🌾 커스텀작물 일괄판매", 0xEE15803D, 0xEE14532D, 0xFF86EFAC, bulkH, true);
            hits.add(new GyulUiKit.HitRect(bulkX, bulkY, bulkW, 18, () ->
                    GyulbitGachaMod.sendServerCommand("gyul_shop_act sellall_ccrop 0 1")));
        }

        g.text(this.font, "§7🔍", sx - 13, fy + 15, 0xFFCBD5E1, false);
        int closeX = fx + frameW - 26;
        int closeY = fy + 9;
        boolean closeHov = mouseX >= closeX && mouseX <= closeX + 18 && mouseY >= closeY && mouseY <= closeY + 18;
        GyulUiKit.drawPillButton(g, this.font, closeX, closeY, 18, 18, "✕", 0xDD991B1B, 0xDD5B1010, 0xFFFCA5A5, closeHov, true);
        hits.add(new GyulUiKit.HitRect(closeX, closeY, 18, 18, this::onClose));

        // 1단 대분류 캡슐 탭 (5개)
        int tabY = fy + 35;
        int tabGap = 6;
        int tabW = (frameW - 24 - tabGap * (MAIN_CATS.size() - 1)) / MAIN_CATS.size();
        for (int i = 0; i < MAIN_CATS.size(); i++) {
            MainCat mc = MAIN_CATS.get(i);
            int tx = fx + 12 + i * (tabW + tabGap);
            boolean sel = mc.id().equals(activeMainCat);
            boolean hov = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + 20;
            GyulUiKit.drawTabPill(g, this.font, tx, tabY, tabW, 20, mc.label(), mc.accentRgb(), sel, hov);
            hits.add(new GyulUiKit.HitRect(tx, tabY, tabW, 20, () -> {
                if (!activeMainCat.equals(mc.id())) {
                    activeMainCat = mc.id();
                    activeSubCat = "전체";
                    page = 0;
                    ensureSelection();
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.55f, 1.25f);
                }
            }));
        }

        // 2단 소분류 부드러운 캡슐 서브탭
        List<String> subs = getSubCategories(activeMainCat);
        int subY = tabY + 24;
        int subX = fx + 12;
        int maxSubRight = fx + frameW - 12;
        for (String sc : subs) {
            int sw = Math.min(90, Math.max(40, this.font.width(sc) + 14));
            if (subX + sw > maxSubRight) break;
            boolean sel = sc.equals(activeSubCat);
            boolean hov = mouseX >= subX && mouseX <= subX + sw && mouseY >= subY && mouseY <= subY + 17;
            GyulUiKit.drawTabPill(g, this.font, subX, subY, sw, 17, sc, 0xFFF59E0B, sel, hov);
            int cx = subX;
            hits.add(new GyulUiKit.HitRect(cx, subY, sw, 17, () -> {
                activeSubCat = sc;
                page = 0;
                ensureSelection();
                GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.45f, 1.35f);
            }));
            subX += sw + 4;
        }

        // 좌측 아이템 목록 + 우측 쇼케이스 상세 패널
        int bodyY = subY + 22;
        int bodyH = frameH - (bodyY - fy) - 10;
        int leftW = (int) (frameW * 0.55);
        int leftX = fx + 12;
        int rightX = leftX + leftW + 8;
        int rightW = frameW - 24 - leftW - 8;

        GyulUiKit.drawGlassPanel(g, leftX, bodyY, leftW, bodyH, 0xAA17120E, 0xCC110D0A, 0x66E5B869, 0);
        GyulUiKit.drawGlassPanel(g, rightX, bodyY, rightW, bodyH, 0xBB1C1510, 0xDD120E0A, 0x99F59E0B, 0xFFFBBF24);

        List<ShopItemEntry> filtered = getFilteredItems();
        int cardH = 34;
        int cardGap = 4;
        int perPage = Math.max(1, (bodyH - 30) / (cardH + cardGap));
        int maxPage = Math.max(0, (filtered.size() - 1) / perPage);
        if (page > maxPage) page = maxPage;

        if (filtered.isEmpty()) {
            g.centeredText(this.font, "§7해당 카테고리에 등록된 상품이 없습니다.", leftX + leftW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
        } else {
            int start = page * perPage;
            int end = Math.min(filtered.size(), start + perPage);
            for (int i = start; i < end; i++) {
                ShopItemEntry it = filtered.get(i);
                int idx = i - start;
                int cy = bodyY + 6 + idx * (cardH + cardGap);
                int cx = leftX + 6;
                int cw = leftW - 12;
                boolean sel = it.id().equals(selectedId);
                boolean hov = mouseX >= cx && mouseX <= cx + cw && mouseY >= cy && mouseY <= cy + cardH;

                int cTop = sel ? 0xDD4B2E14 : (hov ? 0xCC332316 : 0xAA211811);
                int cBot = sel ? 0xEE2D1B0C : (hov ? 0xCC241810 : 0xBB17110C);
                int cBdr = sel ? 0xFFFDE047 : (hov ? 0xAAF59E0B : 0x5578716C);

                GyulUiKit.fillRoundedR(g, cx, cy, cw, cardH, 7, cTop, cBot);
                GyulUiKit.drawRoundedBorderR(g, cx, cy, cw, cardH, 7, cBdr);

                // 부드러운 원형 오라 + 투명 개별 일러스트 (각진 네모 테두리 없음!)
                int iconCx = cx + 18;
                int iconCy = cy + cardH / 2;
                GyulUiKit.fillEllipseHalo(g, iconCx, iconCy, 13, 13, sel ? 0x55FBBF24 : 0x3378716C);
                GyulUiKit.drawFullTex(g, resolveIcon(it), iconCx - 12, iconCy - 12, 24, 24);

                // 한글 상품명 + 서브카테고리 배지
                String koName = translateKo(it.name());
                int textX = cx + 36;
                String badge = "§7[" + it.subCat() + "]";
                int badgeW = this.font.width(badge);
                g.text(this.font, GyulUiKit.trimFit(this.font, "§f§l" + koName, cw - 44 - badgeW), textX, cy + 6, 0xFFFFFFFF, true);
                g.text(this.font, badge, cx + cw - badgeW - 8, cy + 6, 0xFFCBD5E1, false);

                // 가격줄 (한글 단위 병기 + 판매 불가 시 빨간 판매금지)
                String priceLine = "";
                if (it.buyPrice() > 0) {
                    priceLine += "§a구매 " + GyulUiKit.fmtCardWon(it.buyPrice());
                }
                if (it.sellPrice() > 0) {
                    if (!priceLine.isEmpty()) priceLine += " §8| ";
                    if (it.id().startsWith("charv_")) {
                        priceLine += "§e★시세 " + GyulUiKit.fmt(it.sellPrice()) + "원~";
                    } else {
                        priceLine += "§e판매 " + GyulUiKit.fmtCardWon(it.sellPrice());
                    }
                } else {
                    if (!priceLine.isEmpty()) priceLine += " §8| ";
                    priceLine += "§c§l판매금지";
                }
                g.text(this.font, GyulUiKit.trimFit(this.font, priceLine, cw - 44), textX, cy + 19, 0xFFFFFFFF, false);

                hits.add(new GyulUiKit.HitRect(cx, cy, cw, cardH, () -> {
                    selectedId = it.id();
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.5f, 1.3f);
                }));
            }
        }

        // 하단 페이지 컨트롤
        int pgY = bodyY + bodyH - 22;
        boolean prevEn = page > 0;
        boolean nextEn = page < maxPage;
        boolean prevH = mouseX >= leftX + 8 && mouseX <= leftX + 58 && mouseY >= pgY && mouseY <= pgY + 16;
        boolean nextH = mouseX >= leftX + leftW - 58 && mouseX <= leftX + leftW - 8 && mouseY >= pgY && mouseY <= pgY + 16;
        GyulUiKit.drawPillButton(g, this.font, leftX + 8, pgY, 50, 16, "◀ 이전", 0xCC3B2A1A, 0xCC241910, 0xAAFB923C, prevH, prevEn);
        GyulUiKit.drawPillButton(g, this.font, leftX + leftW - 58, pgY, 50, 16, "다음 ▶", 0xCC3B2A1A, 0xCC241910, 0xAAFB923C, nextH, nextEn);
        g.centeredText(this.font, "§e" + (page + 1) + " §7/ §f" + (maxPage + 1) + " §8(" + filtered.size() + "종)", leftX + leftW / 2, pgY + 4, 0xFFFFFFFF);
        if (prevEn) hits.add(new GyulUiKit.HitRect(leftX + 8, pgY, 50, 16, () -> { page--; GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.2f); }));
        if (nextEn) hits.add(new GyulUiKit.HitRect(leftX + leftW - 58, pgY, 50, 16, () -> { page++; GyulbitGachaMod.playSound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.2f); }));

        // 우측 쇼케이스 & 거래 패널 (캐시 상점 스타일 원형 받침 · 흔들림 없이 안정적!)
        ShopItemEntry selItem = getSelectedItem(filtered);
        if (qtyBox != null) qtyBox.setVisible(selItem != null);

        if (selItem != null) {
            int qty = getQty();
            String koName = translateKo(selItem.name());
            int accent = resolveAccent(selItem.cat());
            int centerX = rightX + rightW / 2;

            // 부드러운 원형 쇼케이스 후광 + 하단 타원형 받침 (흔들림 없음!)
            int showCenterY = bodyY + 32;
            GyulUiKit.fillEllipseHalo(g, centerX, showCenterY, 32, 26, (accent & 0x00FFFFFF) | 0x30000000);
            GyulUiKit.fillEllipseHalo(g, centerX, showCenterY, 22, 18, 0x33FDE68A);
            GyulUiKit.fillEllipseHalo(g, centerX, showCenterY + 18, 28, 6, 0x66F59E0B);
            GyulUiKit.drawFullTex(g, resolveIcon(selItem), centerX - 24, showCenterY - 24, 48, 48);

            // 한글 상품명
            g.centeredText(this.font, GyulUiKit.trimFit(this.font, "§6§l✦ " + koName, rightW - 14), centerX, bodyY + 61, 0xFFFFFFFF);

            // 실시간 시세 / 별 등급 안내 (desc에 '::' 구분이 있으면 2줄로 깔끔 표시)
            String desc = selItem.desc() == null ? "" : selItem.desc();
            int infoY;
            if (desc.contains("::")) {
                String[] parts = desc.split("::", 2);
                g.centeredText(this.font, GyulUiKit.trimFit(this.font, parts[0], rightW - 14), centerX, bodyY + 72, 0xFFFDE68A);
                g.centeredText(this.font, GyulUiKit.trimFit(this.font, parts[1], rightW - 14), centerX, bodyY + 83, 0xFFCBD5E1);
                infoY = bodyY + 95;
            } else {
                String subInfo = !desc.isEmpty() ? "§e" + desc : "§7카테고리: §f" + selItem.subCat();
                g.centeredText(this.font, GyulUiKit.trimFit(this.font, subInfo, rightW - 14), centerX, bodyY + 74, 0xFFFDE68A);
                infoY = bodyY + 88;
            }

            // 단가/총액 라운드 카드 (한글 단위 병기 + 판매금지 뚜렷하게)
            int infoH = 30;
            GyulUiKit.fillRoundedR(g, rightX + 10, infoY, rightW - 20, infoH, 7, 0xBB251B12, 0xCC18120C);
            GyulUiKit.drawRoundedBorderR(g, rightX + 10, infoY, rightW - 20, infoH, 7, selItem.sellPrice() <= 0 ? 0x88EF4444 : 0x66FBBF24);
            String buyTxt = selItem.buyPrice() > 0 ? "§a구매: §f" + GyulUiKit.fmtWon(selItem.buyPrice() * qty) : "§7수확 작물 판매 전용";
            String sellTxt;
            if (selItem.sellPrice() > 0) {
                if (selItem.id().startsWith("charv_")) {
                    sellTxt = "§e시세 판매: §f★" + GyulUiKit.fmt(selItem.sellPrice()) + "원~ (등급별 정산)";
                } else {
                    sellTxt = "§e판매: §f" + GyulUiKit.fmtWon(selItem.sellPrice() * qty);
                }
            } else {
                sellTxt = "§c§l🚫 판매금지";
            }
            g.text(this.font, GyulUiKit.trimFit(this.font, buyTxt, rightW - 30), rightX + 16, infoY + 4, 0xFFFFFFFF, false);
            g.text(this.font, GyulUiKit.trimFit(this.font, sellTxt, rightW - 30), rightX + 16, infoY + 17, 0xFFFFFFFF, false);

            // 수량 빠른 프리셋 버튼 (1 / 16 / 64)
            int preY = fy + frameH - 96;
            int preW = (rightW - 28) / 3;
            int[] presets = {1, 16, 64};
            for (int i = 0; i < 3; i++) {
                int pv = presets[i];
                int px = rightX + 10 + i * (preW + 4);
                boolean ph = mouseX >= px && mouseX <= px + preW && mouseY >= preY && mouseY <= preY + 15;
                GyulUiKit.drawPillButton(g, this.font, px, preY, preW, 15, pv + "개", 0xCC3A2A1A, 0xCC24190F, 0xAAF59E0B, ph, true);
                hits.add(new GyulUiKit.HitRect(px, preY, preW, 15, () -> {
                    setQty(pv);
                    GyulbitGachaMod.playSound(SoundEvents.UI_BUTTON_CLICK, 0.45f, 1.35f);
                }));
            }

            // 구매 / 판매 버튼
            int btnY = fy + frameH - 55;
            int halfW = (rightW - 24) / 2;
            boolean canBuy = selItem.buyPrice() > 0;
            boolean canSell = selItem.sellPrice() > 0;
            boolean buyH = mouseX >= rightX + 10 && mouseX <= rightX + 10 + halfW && mouseY >= btnY && mouseY <= btnY + 21;
            boolean sellH = mouseX >= rightX + 14 + halfW && mouseX <= rightX + 14 + halfW * 2 && mouseY >= btnY && mouseY <= btnY + 21;

            GyulUiKit.drawPillButton(g, this.font, rightX + 10, btnY, halfW, 21, canBuy ? "🛒 구매하기" : "판매 전용", 0xEE15803D, 0xEE14532D, 0xFF86EFAC, buyH, canBuy);
            if (canSell) {
                GyulUiKit.drawPillButton(g, this.font, rightX + 14 + halfW, btnY, halfW, 21, "💰 판매하기", 0xEEB45309, 0xEE78350F, 0xFFFDE047, sellH, true);
            } else {
                GyulUiKit.drawPillButton(g, this.font, rightX + 14 + halfW, btnY, halfW, 21, "🚫 판매금지", 0x887F1D1D, 0x88450A0A, 0xAAEF4444, false, false);
            }

            if (canBuy) {
                hits.add(new GyulUiKit.HitRect(rightX + 10, btnY, halfW, 21, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_shop_act buy " + selItem.id() + " " + getQty())));
            }
            if (canSell) {
                hits.add(new GyulUiKit.HitRect(rightX + 14 + halfW, btnY, halfW, 21, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_shop_act sell " + selItem.id() + " " + getQty())));
            }

            // 보유분 전체 판매 버튼
            int allY = fy + frameH - 30;
            boolean allH = mouseX >= rightX + 10 && mouseX <= rightX + rightW - 10 && mouseY >= allY && mouseY <= allY + 19;
            if (canSell) {
                GyulUiKit.drawPillButton(g, this.font, rightX + 10, allY, rightW - 20, 19, "⚡ 보유분 전체 판매", 0xEE7C2D12, 0xEE431407, 0xFFFDBA74, allH, true);
                hits.add(new GyulUiKit.HitRect(rightX + 10, allY, rightW - 20, 19, () ->
                        GyulbitGachaMod.sendServerCommand("gyul_shop_act sellall " + selItem.id() + " 1")));
            } else {
                GyulUiKit.drawPillButton(g, this.font, rightX + 10, allY, rightW - 20, 19, "🚫 판매금지 상품", 0x775B1515, 0x77360A0A, 0x88EF4444, false, false);
            }
        } else {
            g.centeredText(this.font, "§7왼쪽에서 상품을 선택하세요", rightX + rightW / 2, bodyY + bodyH / 2 - 4, 0xFF94A3B8);
        }

        // EditBox 렌더링 (super)
        super.extractRenderState(g, mouseX, mouseY, delta);

        // 축하 파티클 & 토스트
        GyulUiKit.updateAndDrawBurst(g, burstParticles, dt);
        GyulUiKit.drawToast(g, this.font, this.width, toastMsg, toastErr, toastUntilMs);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY > 0 && page > 0) {
            page--;
            return true;
        } else if (scrollY < 0) {
            page++;
            return true;
        }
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
