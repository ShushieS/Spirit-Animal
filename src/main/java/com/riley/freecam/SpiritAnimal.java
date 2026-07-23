package com.riley.freecam;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

import com.riley.freecam.client.config.SpiritAnimalConfig;

@Mod(SpiritAnimal.MODID)
public class SpiritAnimal {
    public static final String MODID = "spiritanimal";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SpiritAnimal(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, SpiritAnimalConfig.SPEC);
    }
}
