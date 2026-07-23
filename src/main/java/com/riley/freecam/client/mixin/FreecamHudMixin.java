package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.riley.freecam.client.feature.FreecamFeature;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.player.Player;

@Mixin(Gui.class)
public abstract class FreecamHudMixin {
    @Inject(method = "getCameraPlayer", at = @At("HEAD"), cancellable = true)
    private void sa$useRealPlayerForHud(CallbackInfoReturnable<Player> cir) {
        if (FreecamFeature.getInstance().isEnabled()) {
            cir.setReturnValue(Minecraft.getInstance().player);
        }
    }

    @Redirect(method = "renderCrosshair",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean sa$forceCrosshairVisible(CameraType cameraType) {
        return cameraType.isFirstPerson() || FreecamFeature.getInstance().isEnabled();
    }
}
