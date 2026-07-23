package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.riley.freecam.client.feature.FeatureManager;
import com.riley.freecam.client.feature.ViewRotationProvider;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;

@Mixin(LocalPlayer.class)
public abstract class FreecamLocalPlayerMixin {
    @Unique
    private static Input shf$neutralInput;

    @Shadow
    public Input input;

    @Unique
    private Input shf$realInput;

    @Inject(method = "getViewXRot", at = @At("HEAD"), cancellable = true)
    private void shf$overrideViewXRot(float partialTick, CallbackInfoReturnable<Float> cir) {
        FeatureManager.getInstance().getViewRotationOverride()
            .ifPresent(provider -> cir.setReturnValue(provider.getViewXRot(partialTick)));
    }

    @Inject(method = "getViewYRot", at = @At("HEAD"), cancellable = true)
    private void shf$overrideViewYRot(float partialTick, CallbackInfoReturnable<Float> cir) {
        FeatureManager.getInstance().getViewRotationOverride()
            .ifPresent(provider -> cir.setReturnValue(provider.getViewYRot(partialTick)));
    }

    // Reports the player as still camera-controlled, for Baritone/scripts that check before acting.
    @Inject(method = "isControlledCamera", at = @At("HEAD"), cancellable = true)
    private void shf$reportControlledCamera(CallbackInfoReturnable<Boolean> cir) {
        if (FeatureManager.getInstance().shouldSuppressPlayerInput()) {
            cir.setReturnValue(true);
        }
    }

    // Only takes over plain KeyboardInput - leaves Baritone/script inputs alone.
    @Inject(method = "tick", at = @At("HEAD"))
    private void shf$suppressInputPre(CallbackInfo ci) {
        if (FeatureManager.getInstance().shouldSuppressPlayerInput() && this.input.getClass() == KeyboardInput.class) {
            if (shf$neutralInput == null) {
                shf$neutralInput = new NeutralInput(Minecraft.getInstance().options);
            }

            this.shf$realInput = this.input;
            this.input = shf$neutralInput;
        }
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void shf$suppressInputPost(CallbackInfo ci) {
        if (this.shf$realInput != null) {
            this.input = this.shf$realInput;
            this.shf$realInput = null;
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
