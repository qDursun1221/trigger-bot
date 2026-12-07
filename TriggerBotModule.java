package com.example.triggerbot.core;

import com.example.triggerbot.config.AimSettings;
import com.example.triggerbot.config.ProfileSettings;
import com.example.triggerbot.config.TriggerBotConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Hand;

import java.util.function.Supplier;

/** Tek bir profili calistiran modul. Her profilin kendi zamanlayicisi vardir. */
public final class TriggerBotModule {
    private final Supplier<ProfileSettings> settings;
    private final ClickTimer timer = new ClickTimer();
    private final WTapController wTap;

    public TriggerBotModule(Supplier<ProfileSettings> settings, WTapController wTap) {
        this.settings = settings;
        this.wTap = wTap;
    }

    /**
     * Bu profil su an eldeki silah icin gorevli mi? Netop ve Sword ayni silahi (ornegin netherite kilic)
     * kapsayabildiginden, her tick'te yalnizca ilk uygun profil saldiri karari verir; boylece zamanlama karismaz.
     */
    public boolean owns(MinecraftClient mc) {
        ProfileSettings cfg = settings.get();
        return cfg.enabled && mc.player != null && cfg.weapon.matches(mc.player.getMainHandStack());
    }

    /** @return bu tick'te saldiri yapildiysa true */
    public boolean tick(MinecraftClient mc) {
        ProfileSettings cfg = settings.get();
        if (!cfg.enabled) return false;

        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) return false;
        if (mc.currentScreen != null || mc.isPaused()) return false;
        if (!player.isAlive() || player.isSpectator()) return false;
        if (!cfg.weapon.matches(player.getMainHandStack())) return false;
        if (cfg.pauseWhileUsingItem && player.isUsingItem()) return false;
        if (cfg.critOnly && !canCrit(player)) return false;
        if (!timer.isReady()) return false;
        if (cfg.respectCooldown && player.getAttackCooldownProgress(0.0F) < cfg.cooldownThreshold) return false;

        Entity target = TargetFinder.find(player, mc.world, cfg);
        if (target == null) return false;

        // Hedef takibi AimAssist'te: kilit aktifse yalnizca kilitli oyuncuya vurulur.
        if (cfg.followTargetLock) {
            AimSettings aim = TriggerBotConfig.get().aim;
            if (aim.enabled && aim.targetLock && TargetLock.isLocked()
                    && !TargetLock.id().equals(target.getUuid())) {
                return false;
            }
        }

        mc.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        timer.schedule(cfg.cps);
        if (cfg.wTap && player.isSprinting()) {
            wTap.request(mc);
        }
        return true;
    }

    /** Kritik vurus kosullarinin yaklasigi: havada ve dusuyor; tirmanma/su/binek/kosma/korluk yok. */
    private static boolean canCrit(ClientPlayerEntity p) {
        return !p.isOnGround() && p.getVelocity().y < 0.0
                && !p.isClimbing() && !p.isTouchingWater() && !p.hasVehicle()
                && !p.isSprinting() && !p.hasStatusEffect(StatusEffects.BLINDNESS);
    }

    public void reset() {
        timer.reset();
    }
}
