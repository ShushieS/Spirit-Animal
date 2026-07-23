package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.riley.freecam.client.feature.FeatureManager;

import net.minecraft.client.Camera;

@Mixin(Camera.class)
public abstract class FreecamCameraOffsetMixin {
    // Cancels the ~4-block third-person pull-back so the camera stays where FreecamFeature put it.
    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void shf$zeroThirdPersonOffset(float distance, CallbackInfoReturnable<Float> cir) {
        if (FeatureManager.getInstance().getViewRotationOverride().isPresent()) {
            cir.setReturnValue(0.0F);
        }
    }
}
