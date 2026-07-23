package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.riley.freecam.client.feature.FeatureManager;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;

// Only redirects the mouse-driven turn() call - Entity.turn() itself stays untouched for scripts.
@Mixin(MouseHandler.class)
public abstract class FreecamMouseMixin {
    @Redirect(method = "turnPlayer",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void shf$redirectMouseTurn(LocalPlayer player, double deltaYaw, double deltaPitch) {
        if (!FeatureManager.getInstance().handleTurn(deltaYaw, deltaPitch)) {
            player.turn(deltaYaw, deltaPitch);
        }
    }
}
