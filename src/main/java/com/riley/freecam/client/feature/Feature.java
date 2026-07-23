package com.riley.freecam.client.feature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.GuiGraphics;

public abstract class Feature {
    public static final int NO_KEY = -1;

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting> settings = new ArrayList<>();

    private boolean enabled;
    private int keyCode = NO_KEY;

    protected Feature(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected final <T extends Setting> T addSetting(T setting) {
        settings.add(setting);
        return setting;
    }

    public final List<Setting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public final int getKeyCode() {
        return keyCode;
    }

    public final void setKeyCode(int keyCode) {
        this.keyCode = keyCode;
    }

    public final boolean hasKeyBound() {
        return keyCode != NO_KEY;
    }

    public final String getName() {
        return name;
    }

    public final String getDescription() {
        return description;
    }

    public final Category getCategory() {
        return category;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    public final void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }

        this.enabled = enabled;

        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    protected void onEnable() {}

    protected void onDisable() {}

    public void onTick() {}

    public void onRenderHud(GuiGraphics graphics) {}

    public void onRenderWorld(PoseStack poseStack) {}
}
