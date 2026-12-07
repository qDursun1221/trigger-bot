package com.example.triggerbot.config;

/** Aim Assist ayarlari. Trigger profillerinden tamamen bagimsizdir. */
public final class AimSettings {
    public static final float RANGE_MIN = 2f, RANGE_MAX = 4.5f;
    public static final float FOV_MIN = 10f, FOV_MAX = 60f;
    public static final float STRENGTH_MIN = 0.05f, STRENGTH_MAX = 0.5f;
    public static final float MAXSTEP_MIN = 0.5f, MAXSTEP_MAX = 4f;
    public static final float LOSS_MIN = 0.5f, LOSS_MAX = 5f, LOSS_DEFAULT = 1.5f;

    public boolean enabled = false;

    // Hedef secimi
    public boolean ignoreInvisible = false;
    public boolean ignoreTeammates = true;
    public boolean visibilityCheck = true;

    // Hedef kilidi: acikken yalnizca kullanicinin sectigi TEK oyuncu takip edilir, otomatik hedef degistirme yoktur.
    public boolean targetLock = false;
    public float lockLossSeconds = LOSS_DEFAULT; // hedef bu sure boyunca gecersiz kalirsa kilit sonlanir

    // Calisma kosullari
    public boolean requireAttackKey = true;   // yalnizca sol tik basiliyken
    public boolean onlyMelee = true;          // yalnizca kilic/balta elde iken
    public boolean adjustPitch = true;        // dikey duzeltme (yatay duzeltmenin yarisi kadar)

    // Hazir, olculu varsayilan degerler
    public float range = 3.5f;       // blok
    public float fov = 30f;          // derece (nisangahtan yaricap)
    public float strength = 0.15f;   // tick basina kalan aciya orani (yumusaklik)
    public float maxStep = 2.0f;     // tick basina azami donus (derece)

    public static AimSettings defaults() {
        return new AimSettings();
    }

    void sanitize() {
        range = clamp(range, RANGE_MIN, RANGE_MAX);
        fov = clamp(fov, FOV_MIN, FOV_MAX);
        strength = clamp(strength, STRENGTH_MIN, STRENGTH_MAX);
        maxStep = clamp(maxStep, MAXSTEP_MIN, MAXSTEP_MAX);
        lockLossSeconds = clamp(lockLossSeconds, LOSS_MIN, LOSS_MAX);
    }

    private static float clamp(float v, float min, float max) {
        if (Float.isNaN(v)) return min;
        return Math.max(min, Math.min(max, v));
    }
}
