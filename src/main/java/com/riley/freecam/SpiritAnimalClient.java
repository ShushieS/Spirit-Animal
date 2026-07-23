package com.riley.freecam;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.riley.freecam.client.feature.FreecamFeature;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.lwjgl.glfw.GLFW;

@Mod(value = SpiritAnimal.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = SpiritAnimal.MODID, value = Dist.CLIENT)
public class SpiritAnimalClient {
    public static final KeyMapping TOGGLE_FREECAM_KEY = new KeyMapping(
            "key.spiritanimal.toggle_freecam",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT,
            "key.categories.spiritanimal");

    public static final KeyMapping TOGGLE_PLAYER_CONTROL_KEY = new KeyMapping(
            "key.spiritanimal.toggle_player_control",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            "key.categories.spiritanimal");

    public static final KeyMapping DOUBLE_SPEED_KEY = new KeyMapping(
            "key.spiritanimal.double_speed",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_CONTROL,
            "key.categories.spiritanimal");

    public static final KeyMapping OPEN_CONFIG_KEY = new KeyMapping(
            "key.spiritanimal.open_config",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            "key.categories.spiritanimal");

    private static ModContainer modContainer;

    public SpiritAnimalClient(ModContainer container, IEventBus modEventBus) {
        modContainer = container;
        modEventBus.addListener(this::onRegisterKeyMappings);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_FREECAM_KEY);
        event.register(TOGGLE_PLAYER_CONTROL_KEY);
        event.register(DOUBLE_SPEED_KEY);
        event.register(OPEN_CONFIG_KEY);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        SpiritAnimal.LOGGER.info("Spirit Animal Mod loaded");
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        FreecamFeature freecam = FreecamFeature.getInstance();

        while (TOGGLE_FREECAM_KEY.consumeClick()) {
            freecam.toggle();
        }

        while (TOGGLE_PLAYER_CONTROL_KEY.consumeClick()) {
            freecam.togglePlayerControl();
        }

        Minecraft mc = Minecraft.getInstance();
        while (OPEN_CONFIG_KEY.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new ConfigurationScreen(modContainer, null));
            }
        }

        freecam.onTick(DOUBLE_SPEED_KEY.isDown());
    }

    @SubscribeEvent
    static void onPlayerRespawn(ClientPlayerNetworkEvent.Clone event) {
        FreecamFeature.getInstance().onPlayerRespawn(event.getOldPlayer(), event.getNewPlayer());
    }

    @SubscribeEvent
    static void onPlayerLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        FreecamFeature.getInstance().onClientLevelReset();
    }

    @SubscribeEvent
    static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (FreecamFeature.getInstance().handleScroll(event.getScrollDeltaY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            return;
        }

        FreecamFeature.getInstance().onRenderWorld(new PoseStack());
    }
}
