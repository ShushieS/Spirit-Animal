package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.riley.freecam.client.feature.FeatureManager;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.player.Player;

@Mixin(Gui.class)
public abstract class FreecamHudMixin {
    // Hotbar/health HUD reads Minecraft.getCameraEntity() - point it back at the real player.
    @Inject(method = "getCameraPlayer", at = @At("HEAD"), cancellable = true)
    private void shf$useRealPlayerForHud(CallbackInfoReturnable<Player> cir) {
        if (FeatureManager.getInstance().getViewRotationOverride().isPresent()) {
            cir.setReturnValue(Minecraft.getInstance().player);
        }
    }

    // Crosshair only renders in first person; forcing third person for the body-render fix hid it.
    @Redirect(method = "renderCrosshair",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean shf$forceCrosshairVisible(CameraType cameraType) {
        return cameraType.isFirstPerson() || FeatureManager.getInstance().getViewRotationOverride().isPresent();
    }
}
