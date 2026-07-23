package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.riley.freecam.client.feature.FreecamFeature;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;

@Mixin(LocalPlayer.class)
public abstract class FreecamLocalPlayerMixin {
    @Unique
    private static Input sa$neutralInput;

    @Shadow
    public Input input;

    @Unique
    private Input sa$realInput;

    @Inject(method = "getViewXRot", at = @At("HEAD"), cancellable = true)
    private void sa$overrideViewXRot(float partialTick, CallbackInfoReturnable<Float> cir) {
        FreecamFeature freecam = FreecamFeature.getInstance();
        if (freecam.isEnabled()) {
            cir.setReturnValue(freecam.getViewXRot(partialTick));
        }
    }

    @Inject(method = "getViewYRot", at = @At("HEAD"), cancellable = true)
    private void sa$overrideViewYRot(float partialTick, CallbackInfoReturnable<Float> cir) {
        FreecamFeature freecam = FreecamFeature.getInstance();
        if (freecam.isEnabled()) {
            cir.setReturnValue(freecam.getViewYRot(partialTick));
        }
    }

    @Inject(method = "isControlledCamera", at = @At("HEAD"), cancellable = true)
    private void sa$reportControlledCamera(CallbackInfoReturnable<Boolean> cir) {
        if (FreecamFeature.getInstance().isEnabled()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void sa$suppressInputPre(CallbackInfo ci) {
        if (FreecamFeature.getInstance().shouldSuppressPlayerInput() && this.input.getClass() == KeyboardInput.class) {
            if (sa$neutralInput == null) {
                sa$neutralInput = new NeutralInput(Minecraft.getInstance().options);
            }

            this.sa$realInput = this.input;
            this.input = sa$neutralInput;
        }
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void sa$suppressInputPost(CallbackInfo ci) {
        if (this.sa$realInput != null) {
            this.input = this.sa$realInput;
            this.sa$realInput = null;
        }
    }

    private static final class NeutralInput extends KeyboardInput {
        NeutralInput(net.minecraft.client.Options options) {
            super(options);
        }

        @Override
        public void tick(boolean isMovingSlowly, float sneakingSpeed) {
            super.tick(isMovingSlowly, sneakingSpeed);
            this.up = false;
            this.down = false;
            this.left = false;
            this.right = false;
            this.jumping = false;
            this.shiftKeyDown = false;
            this.leftImpulse = 0.0F;
            this.forwardImpulse = 0.0F;
        }
    }
}
