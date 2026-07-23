package com.riley.freecam.client.feature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import com.riley.freecam.SushiFreecam;

public final class FeatureManager {
    private static final List<String> FEATURE_CLASS_NAMES = List.of(
        "com.riley.freecam.client.feature.impl.FreecamFeature");

    private static final FeatureManager INSTANCE = new FeatureManager();

    private final List<Feature> features = new ArrayList<>();
    private final Map<Feature, Boolean> keyWasDown = new IdentityHashMap<>();

    private FeatureManager() {
        for (String className : FEATURE_CLASS_NAMES) {
            tryRegister(className);
        }

        KeybindStorage.load(features);
    }

    public void saveKeybinds() {
        KeybindStorage.save(features);
    }

    private void tryRegister(String className) {
        try {
            Class<?> clazz = Class.forName(className, true, getClass().getClassLoader());
            Feature feature = (Feature) clazz.getDeclaredConstructor().newInstance();
            features.add(feature);
        } catch (ClassNotFoundException e) {
            SushiFreecam.LOGGER.info(
                "Skipping feature '{}' - class not found (file deleted/renamed?)",
                className);
        } catch (ReflectiveOperationException | ClassCastException e) {
            SushiFreecam.LOGGER.error("Failed to load feature '{}'", className, e);
        }
    }

    public static FeatureManager getInstance() {
        return INSTANCE;
    }

    public List<Feature> getFeatures() {
        return Collections.unmodifiableList(features);
    }

    public boolean shouldCancelViewBob() {
        for (Feature feature : features) {
            if (feature.isEnabled() && feature instanceof ViewBobCancelProvider provider
                && provider.shouldCancelViewBob()) {
                return true;
            }
        }

        return false;
    }

    public Optional<ViewRotationProvider> getViewRotationOverride() {
        for (Feature feature : features) {
            if (feature.isEnabled() && feature instanceof ViewRotationProvider provider) {
                return Optional.of(provider);
            }
        }

        return Optional.empty();
    }

    public boolean shouldHideHand() {
        for (Feature feature : features) {
            if (feature.isEnabled() && feature instanceof HandRenderSuppressor provider
                && provider.shouldHideHand()) {
                return true;
            }
        }

        return false;
    }

    public boolean shouldSuppressPlayerInput() {
        for (Feature feature : features) {
            if (feature.isEnabled() && feature instanceof PlayerInputSuppressor provider
                && provider.shouldSuppressPlayerInput()) {
                return true;
            }
        }

        return false;
    }

    public boolean handleTurn(double deltaYaw, double deltaPitch) {
        for (Feature feature : features) {
            if (feature.isEnabled() && feature instanceof TurnInputProvider provider
                && provider.handleTurn(deltaYaw, deltaPitch)) {
                return true;
            }
        }

        return false;
    }

    public boolean handleScroll(double scrollDelta) {
        for (Feature feature : features) {
            if (feature.isEnabled() && feature instanceof ScrollInputProvider provider
                && provider.handleScroll(scrollDelta)) {
                return true;
            }
        }

        return false;
    }

    public void onClientTick() {
        checkKeybinds();

        for (Feature feature : features) {
            if (feature.isEnabled()) {
                feature.onTick();
            }
        }
    }

    private void checkKeybinds() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) {
            return;
        }

        long window = mc.getWindow().getWindow();
        // Don't fire on F3 combos (F3+G, F3+N, ...) sharing a key with a feature bind.
        boolean debugComboActive = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F3);

        for (Feature feature : features) {
            if (!feature.hasKeyBound()) {
                continue;
            }

            boolean down = InputConstants.isKeyDown(window, feature.getKeyCode());
            boolean wasDown = keyWasDown.getOrDefault(feature, false);

            if (down && !wasDown && !debugComboActive) {
                feature.toggle();
            }

            keyWasDown.put(feature, down);
        }
    }

    public void onRenderHud(GuiGraphics graphics) {
        for (Feature feature : features) {
            if (feature.isEnabled()) {
                feature.onRenderHud(graphics);
            }
        }
    }

    public void onRenderWorld(PoseStack poseStack) {
        for (Feature feature : features) {
            if (feature.isEnabled()) {
                feature.onRenderWorld(poseStack);
            }
        }
    }
}
