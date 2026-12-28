package kr.gyulbit.gacha;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class GyulbitGachaMod implements ClientModInitializer {
    public static KeyMapping OPEN_GACHA_KEY;
    public static GachaScreen activeScreen = null;

    public static long playerMoney = 0;
    public static long playerCash = 0;
    public static int playerTokens = 0;
    public static int playerPulls = 0;

    public record PullItem(String tier, String name, String quote, boolean isNew, String badge) {}

    @Override
    public void onInitializeClient() {
        OPEN_GACHA_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.gyulbitgacha.open",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_G,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                activeScreen = null;
                return;
            }
            while (OPEN_GACHA_KEY.consumeClick()) {
                sendServerCommand("뽑기모드열기");
            }
        });

        // 서버 <-> 클라이언트 숨김 동기화 프로토콜 (채팅창에는 표시 안 됨!)
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay) return true;
            String raw = message.getString();
            if (raw == null) return true;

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
            return true;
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
        // Format: [GYULGACHA_RES]|banner|money|cash|tokens|pulls|tier;name;quote;new;badge|...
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
