package com.example.triggerbot.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

/**
 * W-Tap: kosarken vurduktan sonra ileri tusunu TEK tick birakip geri verir; boylece kosu sifirlanir
 * ve sonraki vurus yeniden kosu geri tepmesi alir.
 *
 * Sadece bu sinif tuslara dokunur ve yalnizca:
 *  - Trigger bir saldiri yaptiktan sonra,
 *  - oyuncu kosuyor ve ileri tusuna fiziksel olarak basiyorken,
 *  - tam 1 tick boyunca.
 * Geri verme, tusun gercek (fiziksel) durumuna gore yapilir; tus basili degilse basili hale getirilmez.
 */
public final class WTapController {
    private static final int IDLE = 0, RELEASE_NEXT_TICK = 1, RESTORE_NEXT_TICK = 2;
    private int phase = IDLE;

    /** Saldiridan sonra cagrilir. Zaten bir W-Tap surerken yenisi baslatilmaz. */
    public void request(MinecraftClient mc) {
        if (phase == IDLE && mc.currentScreen == null && mc.options.forwardKey.isPressed()) {
            phase = RELEASE_NEXT_TICK;
        }
    }

    /** Her tick'in basinda cagrilir (oyuncu girdisi okunmadan once). */
    public void startTick(MinecraftClient mc) {
        if (phase == RELEASE_NEXT_TICK) {
            mc.options.forwardKey.setPressed(false);
            phase = RESTORE_NEXT_TICK;
        } else if (phase == RESTORE_NEXT_TICK) {
            KeyBinding.updatePressedStates(); // tuslari fiziksel durumdan yeniden esitler
            phase = IDLE;
        }
    }

    /** Devre disi / baglanti kopmasi / hata durumunda tus durumunu guvenle geri verir. */
    public void cancel() {
        if (phase == RESTORE_NEXT_TICK) {
            KeyBinding.updatePressedStates();
        }
        phase = IDLE;
    }
}
