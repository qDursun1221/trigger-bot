package com.example.triggerbot.gui;

import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/** Adimli (step) deger kaydirici. */
public final class ValueSlider extends SliderWidget {
    private final String key;
    private final double min, max, step;
    private final DoubleFunction<String> formatter;
    private final DoubleConsumer onChange;

    public ValueSlider(int x, int y, int width, int height, String langKey,
                       double min, double max, double step, double initial,
                       DoubleFunction<String> formatter, DoubleConsumer onChange) {
        super(x, y, width, height, Text.empty(), (snap(initial, min, max, step) - min) / (max - min));
        this.key = langKey;
        this.min = min;
        this.max = max;
        this.step = step;
        this.formatter = formatter;
        this.onChange = onChange;
        updateMessage();
    }

    private static double snap(double v, double min, double max, double step) {
        double snapped = Math.round((v - min) / step) * step + min;
        return Math.max(min, Math.min(max, snapped));
    }

    private double actual() {
        return snap(min + this.value * (max - min), min, max, step);
    }

    @Override
    protected void updateMessage() {
        if (key == null) return; // super() sirasinda cagrilirsa
        setMessage(Text.translatable(key).append(Text.literal(": " + formatter.apply(actual()))));
    }

    @Override
    protected void applyValue() {
        double v = actual();
        this.value = (v - min) / (max - min);
        onChange.accept(v);
    }
}
