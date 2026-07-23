package com.riley.freecam.client.render;

import java.util.OptionalDouble;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EspRenderer {
    public static final double TRACER_START_DISTANCE = 10.0;

    private static final float BOX_ALPHA = 0.9F;
    private static final float TRACER_ALPHA = 0.6F;

    private static final RenderType LINES = RenderType.create(
        "sushifreecam_esp_lines", DefaultVertexFormat.POSITION_COLOR_NORMAL,
        VertexFormat.Mode.LINES, 1536,
        RenderType.CompositeState.builder()
            .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
            .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(2.0)))
            .setLayeringState(RenderStateShard.NO_LAYERING)
            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
            .setOutputState(RenderStateShard.ITEM_ENTITY_TARGET)
            .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
            .setCullState(RenderStateShard.NO_CULL)
            .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
            .createCompositeState(false));

    private EspRenderer() {}

    public static VertexConsumer beginLines(MultiBufferSource.BufferSource bufferSource) {
        return bufferSource.getBuffer(LINES);
    }

    public static void endLines(MultiBufferSource.BufferSource bufferSource) {
        RenderSystem.disableDepthTest();
        bufferSource.endBatch(LINES);
        RenderSystem.enableDepthTest();
    }

    public static void drawBox(PoseStack poseStack, VertexConsumer buffer, AABB box,
        Vec3 camPos, float[] color) {
        AABB relative = box.move(-camPos.x, -camPos.y, -camPos.z);
        LevelRenderer.renderLineBox(poseStack, buffer, relative, color[0], color[1],
            color[2], BOX_ALPHA);
    }

    public static void drawTracer(PoseStack poseStack, VertexConsumer buffer,
        Vec3 camPos, Vec3 start, Vec3 end, float[] color) {
        PoseStack.Pose pose = poseStack.last();

        Vec3 relStart = start.subtract(camPos);
        Vec3 relEnd = end.subtract(camPos);
        Vec3 diff = relEnd.subtract(relStart);
        double length = diff.length();
        if (length < 1.0E-4) {
            return;
        }

        Vec3 dir = diff.scale(1.0 / length);

        emitVertex(buffer, pose, relStart, dir, color);

        double t = relStart.scale(-1).dot(dir);
        if (t > 0 && t < length) {
            Vec3 split = relStart.add(dir.scale(t));
            emitVertex(buffer, pose, split, dir, color);
            emitVertex(buffer, pose, split, dir, color);
        }

        emitVertex(buffer, pose, relEnd, dir, color);
    }

    public static Vec3 tracerStart(Vec3 camPos, Vec3 viewVector) {
        return camPos.add(viewVector.scale(TRACER_START_DISTANCE));
    }

    public static float partialTick() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    // Reading position from the camera entity (not the Camera object) keeps ESP anchored correctly
    // during freecam/spectator and avoids a Sodium-specific offset.
    public static Entity cameraEntity(Minecraft mc, LocalPlayer self) {
        Entity cameraEntity = mc.getCameraEntity();
        return cameraEntity != null ? cameraEntity : self;
    }

    private static void emitVertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 pos,
        Vec3 normal, float[] color) {
        buffer.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
            .setColor(color[0], color[1], color[2], TRACER_ALPHA)
            .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
