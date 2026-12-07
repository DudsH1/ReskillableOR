
package com.reskillableor;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import com.reskillableor.network.NetworkHandler;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(ReskillableOr.MODID)
public class ReskillableOr {

    public static final String MODID = "reskillableor";

    public static final Logger LOGGER = LogUtils.getLogger();

    public ReskillableOr(IEventBus modEventBus, ModContainer modContainer) {

        LOGGER.info("Reskillable 'OR' Condition initialized!");

        modEventBus.addListener(NetworkHandler::register);

        NeoForge.EVENT_BUS.addListener(NetworkHandler::onPlayerLoggedIn);

    }
}
