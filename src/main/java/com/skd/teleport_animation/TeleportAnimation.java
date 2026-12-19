package com.skd.teleport_animation;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("teleport_animation")
public final class TeleportAnimation {
    public static final String MOD_ID = "teleport_animation";

    public TeleportAnimation(FMLJavaModLoadingContext context) {
        TeleportConfig.registerConfigs(context);
        TeleportServer.initialize();
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(event -> ClientModEvents.setupClient());
        TickEvent.ServerTickEvent.Post.BUS.addListener(TeleportAnimation::onServerTick);
        TeleportNetworkPayloads.setupPayloads();
    }

    private static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        TeleportServer.tick(event.server());
    }
}
