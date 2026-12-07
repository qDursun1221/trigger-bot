package com.example.triggerbot.config;

import com.example.triggerbot.TriggerBotMod;
import com.example.triggerbot.core.ServerGuard;
import com.example.triggerbot.core.TargetLock;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Kalici ayarlar: .minecraft/config/triggerbot.json
 * Modun diske yazdigi TEK dosya budur (bozuk dosya bulunursa ek olarak triggerbot.json.bak).
 * Dosya yalnizca icerik gercekten degistiyse yazilir.
 */
public final class TriggerBotConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("triggerbot.json");
    private static TriggerBotConfig instance = new TriggerBotConfig();

    private static String lastSaved = null;
    private static boolean corruptOnLoad = false;

    public ProfileSettings netop = ProfileSettings.netopDefaults();
    public ProfileSettings sword = ProfileSettings.swordDefaults();
    public AimSettings aim = AimSettings.defaults();

    /** Otomasyonun cok oyunculu modda calismasina izin verilen sunucu adresleri. Varsayilan: bos. */
    public List<String> allowedServers = new ArrayList<>();

    /** GUI'de son secilen sekme: 0 = Netop, 1 = Sword, 2 = AimAssist, 3 = Hedefleme */
    public int selectedTab = 0;

    private transient Set<String> allowedNormalized = new HashSet<>();

    public static TriggerBotConfig get() {
        return instance;
    }

    public ProfileSettings selected() {
        return selectedTab == 1 ? sword : netop;
    }

    public void resetSelected() {
        if (selectedTab == 3) {
            aim.targetLock = false;
            aim.lockLossSeconds = AimSettings.LOSS_DEFAULT;
            TargetLock.release();
        } else if (selectedTab == 2) aim = AimSettings.defaults();
        else if (selectedTab == 1) sword = ProfileSettings.swordDefaults();
        else netop = ProfileSettings.netopDefaults();
    }

    public boolean isServerAllowed(String address) {
        return address != null && allowedNormalized.contains(normalize(address));
    }

    /** Kullanici acikca istediginde sunucuyu izin listesine ekler ve kaydeder. */
    public void addAllowedServer(String address) {
        if (address == null || address.isBlank() || isServerAllowed(address)) return;
        allowedServers.add(address.trim());
        rebuildAllowed();
        ServerGuard.invalidate();
        save();
    }

    public void removeAllowedServer(String address) {
        if (address == null) return;
        String n = normalize(address);
        allowedServers.removeIf(s -> s != null && normalize(s).equals(n));
        rebuildAllowed();
        ServerGuard.invalidate();
        save();
    }

    private static String normalize(String address) {
        String s = address.trim().toLowerCase(Locale.ROOT);
        return s.endsWith(":25565") ? s.substring(0, s.length() - 6) : s;
    }

    private void rebuildAllowed() {
        allowedNormalized = new HashSet<>();
        if (allowedServers == null) allowedServers = new ArrayList<>();
        for (String s : allowedServers) {
            if (s != null && !s.isBlank()) allowedNormalized.add(normalize(s));
        }
    }

    public static void load() {
        String fileText = null;
        corruptOnLoad = false;

        if (Files.exists(PATH)) {
            try {
                fileText = Files.readString(PATH);
                TriggerBotConfig loaded = GSON.fromJson(fileText, TriggerBotConfig.class);
                if (loaded != null) instance = loaded;
            } catch (IOException | RuntimeException e) {
                corruptOnLoad = true;
                instance = new TriggerBotConfig();
                TriggerBotMod.LOGGER.error("Config okunamadi; hazir profiller kullaniliyor. "
                        + "Dosya ilk kayitta triggerbot.json.bak olarak yedeklenecek.", e);
            }
        }

        TriggerBotConfig c = instance;
        if (c.netop == null) c.netop = ProfileSettings.netopDefaults();
        if (c.sword == null) c.sword = ProfileSettings.swordDefaults();
        if (c.aim == null) c.aim = AimSettings.defaults();
        c.netop.sanitize(ProfileSettings.netopDefaults());
        c.sword.sanitize(ProfileSettings.swordDefaults());
        c.aim.sanitize();
        if (c.selectedTab < 0 || c.selectedTab > 3) c.selectedTab = 0;
        c.rebuildAllowed();
        ServerGuard.invalidate();

        lastSaved = fileText;
        if (!corruptOnLoad) save(); // dosya yoksa veya sema degistiyse yazar; aksi halde atlar
    }

    public static void save() {
        String json = GSON.toJson(instance);
        if (json.equals(lastSaved)) return;
        try {
            Files.createDirectories(PATH.getParent());
            if (corruptOnLoad && Files.exists(PATH)) {
                Files.copy(PATH, PATH.resolveSibling("triggerbot.json.bak"), StandardCopyOption.REPLACE_EXISTING);
                corruptOnLoad = false;
            }
            Files.writeString(PATH, json);
            lastSaved = json;
        } catch (IOException e) {
            TriggerBotMod.LOGGER.error("Config kaydedilemedi.", e);
        }
    }
}
