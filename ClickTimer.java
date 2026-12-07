package com.example.triggerbot.core;

/** CPS'e gore bir sonraki tiklama zamanini hesaplar (sabit aralik, rastgelelik yok). */
public final class ClickTimer {
    private long nextClickAtNanos = 0L;

    public boolean isReady() {
        return System.nanoTime() >= nextClickAtNanos;
    }

    public void schedule(float cps) {
        double interval = 1_000_000_000.0 / Math.max(cps, 0.1f);
        nextClickAtNanos = System.nanoTime() + (long) interval;
    }

    public void reset() {
        nextClickAtNanos = 0L;
    }
}
