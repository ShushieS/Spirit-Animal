package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.riley.freecam.client.feature.FreecamFeature;

import net.minecraft.client.Camera;

@Mixin(Camera.class)
public abstract class FreecamCameraOffsetMixin {
    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void sa$zeroThirdPersonOffset(float distance, CallbackInfoReturnable<Float> cir) {
        if (FreecamFeature.getInstance().isEnabled()) {
            cir.setReturnValue(0.0F);
        }
    }
}
