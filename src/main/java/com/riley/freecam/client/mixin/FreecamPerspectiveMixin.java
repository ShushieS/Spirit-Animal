package com.riley.freecam.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.riley.freecam.client.feature.FreecamFeature;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public abstract class FreecamPerspectiveMixin {
    @Redirect(method = "handleKeybinds",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z", ordinal = 0))
    private boolean sa$suppressPerspectiveToggle(KeyMapping keyMapping) {
        boolean clicked = keyMapping.consumeClick();
        return clicked && !FreecamFeature.getInstance().isEnabled();
    }
}
