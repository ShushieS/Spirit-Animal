package com.riley.freecam.client.feature;

import net.minecraft.util.Mth;

public class SliderSetting implements Setting {
    private final String name;
    private final double min;
    private final double max;
    private final double step;
    private double value;

    public SliderSetting(String name, double min, double max, double step, double defaultValue) {
        this.name = name;
        this.min = min;
        this.max = max;
        this.step = step;
        this.value = defaultValue;
    }

    @Override
    public String getName() {
        return name;
    }

    public double get() {
        return value;
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public void set(double newValue) {
        double clamped = Mth.clamp(newValue, min, max);
        value = step > 0 ? min + Math.round((clamped - min) / step) * step : clamped;
    }

    public double getFraction() {
        return (value - min) / (max - min);
    }

    public void setFromFraction(double fraction) {
        set(min + Mth.clamp(fraction, 0.0, 1.0) * (max - min));
    }
}
