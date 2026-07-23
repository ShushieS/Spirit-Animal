package com.riley.freecam.client.feature.impl;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import com.riley.freecam.client.feature.BooleanSetting;
import com.riley.freecam.client.feature.Category;
import com.riley.freecam.client.feature.Feature;
import com.riley.freecam.client.feature.HandRenderSuppressor;
import com.riley.freecam.client.feature.PlayerInputSuppressor;
import com.riley.freecam.client.feature.ScrollInputProvider;
import com.riley.freecam.client.feature.SliderSetting;
import com.riley.freecam.client.feature.TurnInputProvider;
import com.riley.freecam.client.feature.ViewBobCancelProvider;
import com.riley.freecam.client.feature.ViewRotationProvider;
import com.riley.freecam.client.render.EspRenderer;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FreecamFeature extends Feature
    implements ViewBobCancelProvider, TurnInputProvider, ViewRotationProvider, PlayerInputSuppressor,
    HandRenderSuppressor, ScrollInputProvider {
    private static final float[] TRACER_COLOR = {1.0F, 1.0F, 1.0F};
    private static final float TURN_SENSITIVITY = 0.15F;

    // Ramped motion (accel/decel feel), ported from Tweakeroo.
    private static final double RAMP_STEP = 0.15;
    private static final double DECEL_FACTOR = 0.4;
    private static final double DIAGONAL_FACTOR = 1.2;

    private static final double SCROLL_STEP = 0.1;
    private static final double CTRL_BOOST_MULTIPLIER = 2.0;

    private final BooleanSetting tracer = addSetting(new BooleanSetting("Lines", true));
    private final SliderSetting speed = addSetting(new SliderSetting("Zoomies", 0.1, 10.0, 0.1, 1.0));

    private FreecamCameraEntity cameraEntity;
    private Entity previousCameraEntity;
    private CameraType previousCameraType;

    // Alt+Scroll adjustment on top of "speed"; reset from it on enable, never written back.
    private double sessionSpeed;

    // Ramped throttle per axis, each in [-1, 1]: x = forward/back, y = up/down, z = strafe.
    private Vec3 motion = Vec3.ZERO;

    public FreecamFeature() {
        super("Spirit Animal",
            "Detaches your camera to fly freely; interactions still follow the camera, "
                + "through walls and at angles your body couldn't reach.",
            Category.RENDER);
    }

    @Override
    protected void onEnable() {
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
        sessionSpeed = speed.get();

        previousCameraEntity = mc.getCameraEntity();
        mc.setCameraEntity(cameraEntity);

        // Third person renders the body correctly; pull-back is zeroed in FreecamCameraOffsetMixin.
        previousCameraType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    @Override
    protected void onDisable() {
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

    @Override
    public boolean shouldCancelViewBob() {
        return true;
    }

    // Suppresses sprint particles/crouch pose leaking from the real player's raw key state.
    @Override
    public boolean shouldSuppressPlayerInput() {
        return cameraEntity != null;
    }

    @Override
    public boolean shouldHideHand() {
        return cameraEntity != null;
    }

    @Override
    public float getViewYRot(float partialTick) {
        return cameraEntity != null ? cameraEntity.getYRot() : 0.0F;
    }

    @Override
    public float getViewXRot(float partialTick) {
        return cameraEntity != null ? cameraEntity.getXRot() : 0.0F;
    }

    @Override
    public boolean handleScroll(double scrollDelta) {
        if (cameraEntity == null || !Screen.hasAltDown()) {
            return false;
        }

        sessionSpeed = Mth.clamp(sessionSpeed + scrollDelta * SCROLL_STEP, speed.getMin(), speed.getMax());
        return true;
    }

    @Override
    public boolean handleTurn(double deltaYaw, double deltaPitch) {
        if (cameraEntity == null) {
            return false;
        }

        float yaw = cameraEntity.getYRot() + (float) deltaYaw * TURN_SENSITIVITY;
        float pitch = Mth.clamp(cameraEntity.getXRot() + (float) deltaPitch * TURN_SENSITIVITY, -90.0F, 90.0F);

        cameraEntity.setYRot(yaw);
        cameraEntity.setXRot(pitch);
        return true;
    }

    @Override
    public void onTick() {
        if (cameraEntity == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        // Treat an open screen as no key held so ramp() decays to a smooth stop.
        boolean guiOpen = mc.screen != null;
        Options options = mc.options;
        int forwardInput = 0;
        int strafeInput = 0;
        int verticalInput = 0;
        if (!guiOpen) {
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
        }

        double diagonal = (forwardInput != 0 && strafeInput != 0) ? DIAGONAL_FACTOR : 1.0;
        double forward = ramp(motion.x, forwardInput) / diagonal;
        double strafe = ramp(motion.z, strafeInput) / diagonal;
        double vertical = ramp(motion.y, verticalInput);
        motion = new Vec3(forward, vertical, strafe);

        double moveSpeed = Screen.hasControlDown() ? sessionSpeed * CTRL_BOOST_MULTIPLIER : sessionSpeed;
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

    private static double ramp(double current, int input) {
        if (input != 0) {
            double step = input < 0 ? -RAMP_STEP : RAMP_STEP;
            if ((input < 0) != (current < 0.0)) {
                // Kill existing motion immediately when the input direction reverses.
                current = 0.0;
            }
            return Mth.clamp(current + step, -1.0, 1.0);
        }

        return current * DECEL_FACTOR;
    }

    @Override
    public void onRenderWorld(PoseStack poseStack) {
        if (!tracer.get() || cameraEntity == null) {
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
