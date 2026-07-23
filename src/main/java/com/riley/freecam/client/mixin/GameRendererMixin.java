package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.riley.freecam.client.feature.FeatureManager;

import net.minecraft.client.renderer.GameRenderer;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void shf$cancelViewBobForTracers(PoseStack poseStack, float partialTicks,
        CallbackInfo ci) {
        if (FeatureManager.getInstance().shouldCancelViewBob()) {
            ci.cancel();
        }
    }
}
