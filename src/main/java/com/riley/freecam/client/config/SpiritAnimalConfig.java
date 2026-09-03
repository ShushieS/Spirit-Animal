package com.riley.freecam.client.config;

import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

public final class SpiritAnimalConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue TRACER_ENABLED = BUILDER
        .comment("Draw a tracer line and box around your real body while Freecam is active.")
        .define("tracerEnabled", false);

    public static final ModConfigSpec.EnumValue<SmoothMode> SMOOTH_MODE = BUILDER
        .comment("How Freecam movement eases in/out. Off = instant start/stop, no coasting. "
            + "Ramped = accelerate then decay on release (Spirit Animal's original feel). "
            + "Vanilla = ease smoothly like vanilla creative flight.")
        .defineEnum("smoothMode", SmoothMode.RAMPED);

    public static final ModConfigSpec.DoubleValue DEFAULT_SPEED = BUILDER
        .comment("Default Freecam flight speed. Adjust on the fly with Alt+Scroll.")
        .defineInRange("defaultSpeed", 1.0, 0.1, 10.0);

    public static final ModConfigSpec.IntValue SCROLL_STEP_TENTHS = BUILDER
        .comment("How much Alt+Scroll changes speed per notch, x10 (2 = 0.2, 10 = 1.0).")
        .defineInRange("scrollStepTenths", 1, 1, 20);

    public static final ModConfigSpec.BooleanValue DOUBLE_SPEED_TOGGLE = BUILDER
        .comment("If enabled, pressing the Double Speed key toggles the 2x speed boost on/off "
            + "instead of requiring you to hold it.")
        .define("doubleSpeedToggle", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private SpiritAnimalConfig() {}

    public static double scrollStep() {
        return SCROLL_STEP_TENTHS.get() / 10.0;
    }

    public enum SmoothMode implements TranslatableEnum {
        OFF,
        RAMPED,
        VANILLA;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("spiritanimal.smoothmode." + name().toLowerCase(Locale.ROOT));
        }
    }
}
