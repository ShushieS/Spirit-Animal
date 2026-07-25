package com.riley.freecam.client.feature;

import java.util.Locale;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import com.riley.freecam.client.config.SpiritAnimalConfig;
import com.riley.freecam.client.render.EspRenderer;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FreecamFeature {
    private static final FreecamFeature INSTANCE = new FreecamFeature();

    private static final float[] TRACER_COLOR = {1.0F, 1.0F, 1.0F};
    private static final float TURN_SENSITIVITY = 0.15F;

    private static final double RAMP_STEP = 0.15;
    private static final double DECEL_FACTOR = 0.4;
    private static final double DIAGONAL_FACTOR = 1.2;

    private static final double MIN_SPEED = 0.1;
    private static final double MAX_SPEED = 10.0;
    private static final double DOUBLE_SPEED_MULTIPLIER = 2.0;
    private static final double VANILLA_LERP_FACTOR = 0.2;

    private boolean enabled;
    private FreecamCameraEntity cameraEntity;
    private Entity previousCameraEntity;
    private CameraType previousCameraType;

    private double sessionSpeed;
    private Vec3 motion = Vec3.ZERO;

    private boolean playerControlEnabled;

    private boolean doubleSpeedActive;
    private boolean doubleSpeedKeyWasDown;

    private FreecamFeature() {}

    public static FreecamFeature getInstance() {
        return INSTANCE;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    private void setEnabled(boolean enabled) {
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

    private void onEnable() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            return;
        }

        Vec3 eyePos = player.getEyePosition(1.0F);

        cameraEntity = new FreecamCameraEntity(level, player.getGameProfile());
        cameraEntity.moveTo(eyePos.x, eyePos.y, eyePos.z, player.getYRot(), player.getXRot());
        motion = Vec3.ZERO;
        sessionSpeed = SpiritAnimalConfig.DEFAULT_SPEED.get();
        playerControlEnabled = false;
        doubleSpeedActive = false;
        doubleSpeedKeyWasDown = false;

        previousCameraEntity = mc.getCameraEntity();
        mc.setCameraEntity(cameraEntity);

        previousCameraType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    private void onDisable() {
        if (cameraEntity == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        mc.setCameraEntity(previousCameraEntity != null ? previousCameraEntity : mc.player);
        cameraEntity = null;
        previousCameraEntity = null;
        motion = Vec3.ZERO;

        if (previousCameraType != null) {
            mc.options.setCameraType(previousCameraType);
            previousCameraType = null;
        }
    }

    public boolean shouldSuppressPlayerInput() {
        return cameraEntity != null && !playerControlEnabled;
    }

    public void togglePlayerControl() {
        if (cameraEntity == null) {
            return;
        }

        playerControlEnabled = !playerControlEnabled;
    }

    public boolean shouldHideHand() {
        return cameraEntity != null;
    }

    public float getViewYRot(float partialTick) {
        return cameraEntity != null ? cameraEntity.getYRot() : 0.0F;
    }

    public float getViewXRot(float partialTick) {
        return cameraEntity != null ? cameraEntity.getXRot() : 0.0F;
    }

    public void onPlayerRespawn(LocalPlayer oldPlayer, LocalPlayer newPlayer) {
        if (cameraEntity == null) {
            return;
        }

        if (previousCameraEntity == oldPlayer) {
            previousCameraEntity = newPlayer;
        }

        Level newLevel = newPlayer.level();
        if (cameraEntity.level() != newLevel) {
            setEnabled(false);
            return;
        }

        Minecraft.getInstance().setCameraEntity(cameraEntity);
    }

    public void onClientLevelReset() {
        if (cameraEntity == null) {
            return;
        }

        previousCameraEntity = null;
        setEnabled(false);
    }

    public boolean handleScroll(double scrollDelta) {
        if (cameraEntity == null || playerControlEnabled || Minecraft.getInstance().screen != null
            || !Screen.hasAltDown()) {
            return false;
        }

        sessionSpeed = Mth.clamp(sessionSpeed + scrollDelta * SpiritAnimalConfig.scrollStep(), MIN_SPEED, MAX_SPEED);

        String formattedSpeed = String.format(Locale.ROOT, "%.1f", sessionSpeed);
        Minecraft.getInstance().gui.setOverlayMessage(
            Component.translatable("spiritanimal.actionbar.speed", formattedSpeed), false);

        return true;
    }

    public boolean handleTurn(double deltaYaw, double deltaPitch) {
        if (cameraEntity == null || playerControlEnabled) {
            return false;
        }

        float yaw = cameraEntity.getYRot() + (float) deltaYaw * TURN_SENSITIVITY;
        float pitch = Mth.clamp(cameraEntity.getXRot() + (float) deltaPitch * TURN_SENSITIVITY, -90.0F, 90.0F);

        cameraEntity.setYRot(yaw);
        cameraEntity.setXRot(pitch);
        return true;
    }

    public void onTick(boolean doubleSpeedKeyDown) {
        if (cameraEntity == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        boolean noCameraInput = mc.screen != null || playerControlEnabled;
        Options options = mc.options;
        int forwardInput = 0;
        int strafeInput = 0;
        int verticalInput = 0;
        if (!noCameraInput) {
            if (options.keyUp.isDown()) {
                forwardInput += 1;
            }
            if (options.keyDown.isDown()) {
                forwardInput -= 1;
            }
            if (options.keyRight.isDown()) {
                strafeInput -= 1;
            }
            if (options.keyLeft.isDown()) {
                strafeInput += 1;
            }
            if (options.keyJump.isDown()) {
                verticalInput += 1;
            }
            if (options.keyShift.isDown()) {
                verticalInput -= 1;
            }

            if (SpiritAnimalConfig.DOUBLE_SPEED_TOGGLE.get()) {
                if (doubleSpeedKeyDown && !doubleSpeedKeyWasDown) {
                    doubleSpeedActive = !doubleSpeedActive;
                }
            } else {
                doubleSpeedActive = doubleSpeedKeyDown;
            }
            doubleSpeedKeyWasDown = doubleSpeedKeyDown;
        }

        SpiritAnimalConfig.SmoothMode smoothMode = SpiritAnimalConfig.SMOOTH_MODE.get();
        double diagonal = (forwardInput != 0 && strafeInput != 0) ? DIAGONAL_FACTOR : 1.0;
        double forward = ramp(motion.x, forwardInput, smoothMode) / diagonal;
        double strafe = ramp(motion.z, strafeInput, smoothMode) / diagonal;
        double vertical = ramp(motion.y, verticalInput, smoothMode);
        motion = new Vec3(forward, vertical, strafe);

        double moveSpeed = doubleSpeedActive ? sessionSpeed * DOUBLE_SPEED_MULTIPLIER : sessionSpeed;
        double yawRad = Math.toRadians(cameraEntity.getYRot());
        double sinYaw = Math.sin(yawRad);
        double cosYaw = Math.cos(yawRad);

        double dx = (strafe * cosYaw - forward * sinYaw) * moveSpeed;
        double dy = vertical * moveSpeed;
        double dz = (forward * cosYaw + strafe * sinYaw) * moveSpeed;

        cameraEntity.setOldPosAndRot();
        Vec3 pos = cameraEntity.position();
        cameraEntity.setPos(pos.x + dx, pos.y + dy, pos.z + dz);
    }

    private static double ramp(double current, int input, SpiritAnimalConfig.SmoothMode mode) {
        if (mode == SpiritAnimalConfig.SmoothMode.OFF) {
            return input;
        }

        if (mode == SpiritAnimalConfig.SmoothMode.VANILLA) {
            return current + (input - current) * VANILLA_LERP_FACTOR;
        }

        if (input != 0) {
            double step = input < 0 ? -RAMP_STEP : RAMP_STEP;
            if ((input < 0) != (current < 0.0)) {
                current = 0.0;
            }
            return Mth.clamp(current + step, -1.0, 1.0);
        }

        return current * DECEL_FACTOR;
    }

    public void onRenderWorld(PoseStack poseStack) {
        if (!SpiritAnimalConfig.TRACER_ENABLED.get() || cameraEntity == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }

        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = EspRenderer.beginLines(bufferSource);
        float partialTick = EspRenderer.partialTick();

        Vec3 renderCamPos = cameraEntity.getEyePosition(partialTick);
        Vec3 lookVec = cameraEntity.getViewVector(partialTick);
        Vec3 tracerStart = EspRenderer.tracerStart(renderCamPos, lookVec);

        AABB box = player.getBoundingBox();
        EspRenderer.drawBox(poseStack, buffer, box, renderCamPos, TRACER_COLOR);
        EspRenderer.drawTracer(poseStack, buffer, renderCamPos, tracerStart, box.getCenter(),
            TRACER_COLOR);

        EspRenderer.endLines(bufferSource);
    }

    private static final class FreecamCameraEntity extends RemotePlayer {
        FreecamCameraEntity(ClientLevel level, GameProfile profile) {
            super(level, profile);
            this.noPhysics = true;
        }

        @Override
        public boolean isSpectator() {
            return true;
        }

        @Override
        public float getViewXRot(float partialTick) {
            return getXRot();
        }

        @Override
        public float getViewYRot(float partialTick) {
            return getYRot();
        }
    }
}
