package com.example.triggerbot.config;

/** Tek bir profilin (TriggerNetop veya TriggerSword) bagimsiz ayarlari. */
public final class ProfileSettings {
    public static final float CPS_MIN = 1f, CPS_MAX = 12f;
    public static final float REACH_MIN = 1f, REACH_MAX = 3f;
    public static final float COOLDOWN_MIN = 0.5f, COOLDOWN_MAX = 1f;

    public boolean enabled = false;

    // Hedef secimi
    public boolean ignoreInvisible = false;
    public boolean ignoreTeammates = true;
    public boolean blockCheck = true;
    /** AimAssist bir oyuncuyu kilitlediyse yalnizca o oyuncuya vurulur (hedef takibi AimAssist'te, zamanlama burada). */
    public boolean followTargetLock = true;
    /** Yalnizca kritik vurus kosullari saglaninca vurur (havada, dusuyor, kosmuyor...). Ziplamayi OYUNCU yapar. */
    public boolean critOnly = false;
    /** Kosarken vurdugunda ileri tusunu 1 tick birakip geri verir (kosu sifirlama). */
    public boolean wTap = false;

    // Zamanlama
    public boolean respectCooldown = true;
    public boolean pauseWhileUsingItem = true;

    public float cps = 8f;
    public float reach = 3.0f;
    public float cooldownThreshold = 0.95f;

    public WeaponFilter weapon = WeaponFilter.ANY;

    /** Sword PvP: kilic kiti. Kilic bekleme suresi kisa, dengeli tempo. */
    public static ProfileSettings swordDefaults() {
        ProfileSettings p = new ProfileSettings();
        p.cps = 8f;
        p.reach = 3.0f;
        p.cooldownThreshold = 0.95f;
        p.weapon = WeaponFilter.SWORD;
        p.wTap = true;
        return p;
    }

    /** Netherite OP: netherite kilic/balta. Balta bekleme suresi uzun, bu yuzden tam dolum beklenir. */
    public static ProfileSettings netopDefaults() {
        ProfileSettings p = new ProfileSettings();
        p.cps = 6f;
        p.reach = 3.0f;
        p.cooldownThreshold = 1.0f;
        p.weapon = WeaponFilter.NETHERITE_SWORD_OR_AXE;
        return p;
    }

    void sanitize(ProfileSettings fallback) {
        cps = clamp(cps, CPS_MIN, CPS_MAX);
        reach = clamp(reach, REACH_MIN, REACH_MAX);
        cooldownThreshold = clamp(cooldownThreshold, COOLDOWN_MIN, COOLDOWN_MAX);
        if (weapon == null) weapon = fallback.weapon;
    }

    private static float clamp(float v, float min, float max) {
        if (Float.isNaN(v)) return min;
        return Math.max(min, Math.min(max, v));
    }
}
