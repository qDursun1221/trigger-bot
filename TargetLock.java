package com.example.triggerbot.core;

import net.minecraft.entity.player.PlayerEntity;

import java.util.UUID;

/**
 * AimAssist'in takip ettigi tek oyuncunun durumu. Yalnizca oturum boyunca bellekte tutulur, diske yazilmaz.
 * Kilit sadece kullanici tarafindan (kisayol veya GUI) kurulur; hedef kaybolursa AimAssist kilidi birakir.
 */
public final class TargetLock {
    private static UUID id = null;
    private static String name = "";
    private static int lostTicks = 0;

    private TargetLock() {}

    public static boolean isLocked() { return id != null; }
    public static UUID id() { return id; }
    public static String name() { return name; }

    public static void lock(PlayerEntity p) {
        id = p.getUuid();
        name = p.getName().getString();
        lostTicks = 0;
    }

    public static void release() {
        id = null;
        name = "";
        lostTicks = 0;
    }

    static int addLostTick() { return ++lostTicks; }
    static void clearLost() { lostTicks = 0; }
}
