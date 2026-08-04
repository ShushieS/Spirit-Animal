package com.riley.freecam.client.mixin;

import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.riley.freecam.client.feature.FreecamFeature;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;

@Mixin(KeyboardHandler.class)
public abstract class FreecamAltKeyMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void sa$blockAltWhileFreecam(long windowPointer, int key, int scanCode, int action, int modifiers,
        CallbackInfo ci) {
        boolean isAlt = key == GLFW.GLFW_KEY_LEFT_ALT || key == GLFW.GLFW_KEY_RIGHT_ALT;
        if (isAlt && FreecamFeature.getInstance().isEnabled() && Minecraft.getInstance().screen == null) {
            ci.cancel();
        }
    }
}
