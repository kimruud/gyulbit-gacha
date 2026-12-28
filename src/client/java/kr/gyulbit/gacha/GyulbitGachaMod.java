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

    public record PullItem(String tier, String name, String quote, boolean isNew, String badge) {}

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                activeScreen = null;
                activeCashScreen = null;
            }
        });

        // 서버 <-> 클라이언트 숨김 동기화 프로토콜 (채팅창에는 표시 안 됨!)
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay) return true;
            String raw = message.getString();
            if (raw == null) return true;

            // === 뽑기(가챠) 프로토콜 ===
            if (raw.startsWith("[GYULGACHA_OPEN]|")) {
                handleOpenPacket(raw);
                return false;
            }
            if (raw.startsWith("[GYULGACHA_SYNC]|")) {
                handleSyncPacket(raw);
                return false;
            }
            if (raw.startsWith("[GYULGACHA_RES]|")) {
                handleResultPacket(raw);
                return false;
            }
            if (raw.startsWith("[GYULGACHA_ERR]|")) {
                String err = raw.substring("[GYULGACHA_ERR]|".length());
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeScreen != null) {
                        activeScreen.showToast(err);
                    }
                });
                return false;
            }

            // === 프리미엄 캐시 부티크 상점 프로토콜 ===
            if (raw.startsWith("[GYULCASH_OPEN]|")) {
                handleCashOpenPacket(raw);
                return false;
            }
            if (raw.startsWith("[GYULCASH_SYNC]|")) {
                handleCashSyncPacket(raw);
                return false;
            }
            if (raw.startsWith("[GYULCASH_ERR]|")) {
                String err = raw.substring("[GYULCASH_ERR]|".length());
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    playSound(SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    if (activeCashScreen != null) {
                        activeCashScreen.showToast(err, true);
                    }
                });
                return false;
            }
            return true;
        });
    }

    private void applyCashFields(String[] p) {
        // [TAG]|bal|total|whaleGoal|nickOwned|nickColor|whaleUnlocked|whaleActive|auraOwned|auraOn|renameCnt|vault2|vault3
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
        // ...|vault3|toast|boughtItemName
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
                if (!toast.isEmpty()) {
                    activeCashScreen.showToast(toast, false);
                }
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
