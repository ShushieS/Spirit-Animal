package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.riley.freecam.client.feature.FreecamFeature;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;

@Mixin(ClientPacketListener.class)
public abstract class FreecamDeathMixin {
    @Inject(method = "handlePlayerCombatKill", at = @At("HEAD"))
    private void sa$disableFreecamOnDeath(ClientboundPlayerCombatKillPacket packet, CallbackInfo ci) {
        FreecamFeature.getInstance().disable();
    }
}
