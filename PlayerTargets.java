package com.example.triggerbot.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

/**
 * Tum modullerin kullandigi TEK hedef filtresi.
 * Hayvanlar, yaratiklar, armor stand'ler ve oyuncu listesinde (tab) bulunmayan
 * NPC/sahte oyuncu varliklari hedef sayilmaz.
 */
public final class PlayerTargets {
    private PlayerTargets() {}

    public static boolean isValid(ClientPlayerEntity self, Entity e, boolean ignoreInvisible, boolean ignoreTeammates) {
        if (!(e instanceof PlayerEntity p) || p == self) return false;
        if (!p.isAlive() || p.isSpectator()) return false;
        if (!isListed(p)) return false;
        if (ignoreInvisible && p.isInvisible()) return false;
        if (ignoreTeammates && self.isTeammate(p)) return false;
        return true;
    }

    /** Gercek oyuncu: sunucunun oyuncu listesinde kayitli olmali. */
    public static boolean isListed(PlayerEntity p) {
        ClientPlayNetworkHandler handler = MinecraftClient.getInstance().getNetworkHandler();
        return handler != null && handler.getPlayerListEntry(p.getUuid()) != null;
    }
}
