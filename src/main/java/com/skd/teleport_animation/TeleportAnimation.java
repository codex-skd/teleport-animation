package com.skd.teleport_animation;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(TeleportAnimation.MOD_ID)
public final class TeleportAnimation {
    public static final String MOD_ID = "teleport_animation";

    public TeleportAnimation(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        TeleportConfig.registerConfig(context);
        TeleportServer.initialize();
        TeleportNetworkPayloads.setupPayloads();
        MinecraftForge.EVENT_BUS.addListener(TeleportAnimation::onServerTick);
        if (FMLEnvironment.dist.isClient()) {
            modBus.addListener(ClientModEvents::onClientSetup);
        }
    }

    private static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        TeleportServer.tick(event.getServer());
    }
}
