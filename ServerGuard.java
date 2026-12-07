package com.example.triggerbot.core;

import com.example.triggerbot.config.TriggerBotConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

/**
 * Uyumluluk koruması: otomasyon modulleri yalnizca
 *  - tek oyunculu dunyada, veya
 *  - kullanicinin config'te acikca izin verdigi (allowedServers) sunucuda
 * calisir. Diger tum cok oyunculu sunucularda moduller hicbir sey yapmaz.
 * Bu sinif sunucu kurallarini denetlemez; izin verme sorumlulugu kullanicidadir.
 */
public final class ServerGuard {
    private static String cachedAddress = null;
    private static boolean cachedResult = false;

    private ServerGuard() {}

    public static boolean isAllowed(MinecraftClient mc, TriggerBotConfig cfg) {
        if (mc == null) return false;
        if (mc.isInSingleplayer()) return true;

        ServerInfo info = mc.getCurrentServerEntry();
        if (info == null || info.address == null) {
            cachedAddress = null;
            return false;
        }
        if (!info.address.equals(cachedAddress)) {
            cachedAddress = info.address;
            cachedResult = cfg.isServerAllowed(info.address);
        }
        return cachedResult;
    }

    /** Baglanti veya config degisince onbellegi temizler. */
    public static void invalidate() {
        cachedAddress = null;
        cachedResult = false;
    }
}
