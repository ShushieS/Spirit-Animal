package com.riley.freecam;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(SushiFreecam.MODID)
public class SushiFreecam {
    public static final String MODID = "sushifreecam";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SushiFreecam(IEventBus modEventBus, ModContainer modContainer) {}
}
