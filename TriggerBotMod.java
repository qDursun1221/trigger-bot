package com.example.triggerbot;

import com.example.triggerbot.config.TriggerBotConfig;
import com.example.triggerbot.core.AimAssistModule;
import com.example.triggerbot.core.ServerGuard;
import com.example.triggerbot.core.TargetLock;
import com.example.triggerbot.core.TriggerBotModule;
import com.example.triggerbot.core.WTapController;
import com.example.triggerbot.gui.ConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BooleanSupplier;

/**
 * Giris noktasi. Modun calisma seklinin tamami budur:
 *  - Yalnizca Fabric'in client tick ve baglanti-kopma olaylarina baglanir (thread, zamanlayici, ag yok).
 *  - Her tick'te once ServerGuard kontrolu yapilir.
 *  - Bir modul hata firlatirsa kaydedilir, o modul kapatilir ve oyun calismaya devam eder.
 *  - AimAssist (hedef takibi, tick basi) ve Trigger (saldiri zamanlamasi, tick sonu) birbirinden bagimsiz, birlikte calisir.
 */
public final class TriggerBotMod implements ClientModInitializer {
    public static final String MOD_ID = "triggerbot";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private final WTapController wTap = new WTapController();
    private final TriggerBotModule netopModule = new TriggerBotModule(() -> TriggerBotConfig.get().netop, wTap);
    private final TriggerBotModule swordModule = new TriggerBotModule(() -> TriggerBotConfig.get().sword, wTap);
    private final AimAssistModule aimModule = new AimAssistModule();

    private KeyBinding netopKey;
    private KeyBinding swordKey;
    private KeyBinding aimKey;
    private KeyBinding lockKey;
    private KeyBinding guiKey;

    @Override
    public void onInitializeClient() {
        TriggerBotConfig.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        netopKey = register("key.triggerbot.netop", GLFW.GLFW_KEY_R, category);
        swordKey = register("key.triggerbot.sword", GLFW.GLFW_KEY_G, category);
        aimKey = register("key.triggerbot.aim", GLFW.GLFW_KEY_H, category);
        lockKey = register("key.triggerbot.lock", GLFW.GLFW_KEY_V, category);
        guiKey = register("key.triggerbot.gui", GLFW.GLFW_KEY_RIGHT_SHIFT, category);

        // AimAssist tick basinda (kamera, o tick'in hareket paketinden once guncellenir),
        // Trigger'lar tick sonunda (hizalanmis kameraya gore saldiri karari) calisir.
        ClientTickEvents.START_CLIENT_TICK.register(this::onStartTick);
        ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
        // Baglanti kapaninca eski hedef/kilit/zamanlayici durumu kalmasin.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> resetAll());

        LOGGER.info("TriggerBot yuklendi. Cok oyunculu sunucularda varsayilan olarak devre disidir (allowedServers).");
    }

    private static KeyBinding register(String key, int code, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(key, InputUtil.Type.KEYSYM, code, category));
    }

    private void resetAll() {
        netopModule.reset();
        swordModule.reset();
        aimModule.reset();
        wTap.cancel();
        TargetLock.release();
        ServerGuard.invalidate();
    }

    private void onStartTick(MinecraftClient mc) {
        TriggerBotConfig cfg = TriggerBotConfig.get();
        handleKeys(mc, cfg);

        if (mc.player == null || mc.world == null) {
            wTap.cancel();
            return;
        }
        if (!ServerGuard.isAllowed(mc, cfg)) {
            aimModule.reset();
            wTap.cancel();
            return;
        }
        wTap.startTick(mc); // varsa 1 tick'lik W-Tap'in birakma/geri verme adimi, girdi okunmadan once
        if (cfg.aim.enabled) {
            guarded(mc, "AimAssist", () -> { aimModule.tick(mc); return false; }, () -> cfg.aim.enabled = false);
        }
    }

    private void onEndTick(MinecraftClient mc) {
        TriggerBotConfig cfg = TriggerBotConfig.get();
        if (mc.player == null || mc.world == null) return;
        if (!ServerGuard.isAllowed(mc, cfg)) return;

        // Her tick'te en fazla bir trigger profili karar verir: eldeki silahi kapsayan ilk profil (Netop, sonra Sword).
        if (netopModule.owns(mc)) {
            guarded(mc, "TriggerNetop", () -> netopModule.tick(mc), () -> cfg.netop.enabled = false);
        } else if (swordModule.owns(mc)) {
            guarded(mc, "TriggerSword", () -> swordModule.tick(mc), () -> cfg.sword.enabled = false);
        }
    }

    /** Modulu calistirir; beklenmeyen hata olursa loglar, modulu kapatir, oyunu cokertmez. */
    private boolean guarded(MinecraftClient mc, String name, BooleanSupplier action, Runnable disable) {
        try {
            return action.getAsBoolean();
        } catch (RuntimeException e) {
            LOGGER.error("{} beklenmeyen bir hata verdi ve devre disi birakildi.", name, e);
            disable.run();
            resetAll();
            TriggerBotConfig.save();
            if (mc.player != null) {
                mc.player.sendMessage(Text.literal(name + ": hata nedeniyle kapatildi (ayrintilar logda).")
                        .formatted(Formatting.RED), false);
            }
            return false;
        }
    }

    private void handleKeys(MinecraftClient mc, TriggerBotConfig cfg) {
        while (netopKey.wasPressed()) {
            cfg.netop.enabled = !cfg.netop.enabled;
            netopModule.reset();
            afterToggle(mc, cfg, "gui.triggerbot.module.netop", cfg.netop.enabled);
        }
        while (swordKey.wasPressed()) {
            cfg.sword.enabled = !cfg.sword.enabled;
            swordModule.reset();
            afterToggle(mc, cfg, "gui.triggerbot.module.sword", cfg.sword.enabled);
        }
        while (aimKey.wasPressed()) {
            cfg.aim.enabled = !cfg.aim.enabled;
            aimModule.reset();
            afterToggle(mc, cfg, "gui.triggerbot.module.aim", cfg.aim.enabled);
        }
        while (lockKey.wasPressed()) {
            toggleLock(mc, cfg);
        }
        while (guiKey.wasPressed()) {
            if (mc.currentScreen == null) {
                mc.setScreen(new ConfigScreen(null));
            }
        }
    }

    /** Kullanici kontrollu kilit: kilitliyse birakir, degilse nisangahtaki oyuncuyu kilitler. */
    private void toggleLock(MinecraftClient mc, TriggerBotConfig cfg) {
        if (mc.player == null) return;
        if (!cfg.aim.targetLock) {
            say(mc, Text.translatable("msg.triggerbot.lock_disabled").formatted(Formatting.YELLOW));
            return;
        }
        if (TargetLock.isLocked()) {
            String name = TargetLock.name();
            TargetLock.release();
            say(mc, Text.translatable("msg.triggerbot.lock_released", name));
            return;
        }
        if (!ServerGuard.isAllowed(mc, cfg)) {
            say(mc, Text.translatable("msg.triggerbot.blocked").formatted(Formatting.YELLOW));
            return;
        }
        PlayerEntity candidate = aimModule.pickForLock(mc);
        if (candidate == null) {
            say(mc, Text.translatable("msg.triggerbot.lock_notarget").formatted(Formatting.YELLOW));
            return;
        }
        TargetLock.lock(candidate);
        say(mc, Text.translatable("msg.triggerbot.lock_set", TargetLock.name()).formatted(Formatting.GREEN));
    }

    private void afterToggle(MinecraftClient mc, TriggerBotConfig cfg, String nameKey, boolean on) {
        TriggerBotConfig.save();
        if (mc.player == null) return;
        Text state = Text.translatable(on ? "gui.triggerbot.on" : "gui.triggerbot.off")
                .formatted(on ? Formatting.GREEN : Formatting.RED);
        var msg = Text.translatable(nameKey).append(Text.literal(": ")).append(state);
        if (on && !ServerGuard.isAllowed(mc, cfg)) {
            msg.append(Text.literal("  ")).append(Text.translatable("msg.triggerbot.blocked").formatted(Formatting.YELLOW));
        }
        say(mc, msg);
    }

    private static void say(MinecraftClient mc, Text text) {
        if (mc.player != null) mc.player.sendMessage(text, true);
    }
}
