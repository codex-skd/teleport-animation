package com.skd.teleport_animation;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(TeleportAnimation.MOD_ID)
public final class TeleportAnimation {
    public static final String MOD_ID = "teleport_animation";

    public TeleportAnimation(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, TeleportConfig.SPEC);
        TeleportServer.initialize();
        FMLCommonSetupEvent.getBus(modBusGroup).addListener(this::setup);
        FMLClientSetupEvent.getBus(modBusGroup).addListener(this::setupClient);
    }

    private void setup(FMLCommonSetupEvent event) {
        TeleportNetworkPayloads.register();
        TickEvent.ServerTickEvent.Post.BUS.addListener(TeleportAnimation::onServerTick);
    }

    private void setupClient(FMLClientSetupEvent event) {
        ClientModEvents.onClientSetup();
    }

    private static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        TeleportServer.tick(event.server());
    }
}
