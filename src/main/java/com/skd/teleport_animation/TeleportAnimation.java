package com.skd.teleport_animation;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.api.distmarker.Dist;

@Mod("teleport_animation")
public final class TeleportAnimation {
    public static final String MOD_ID = "teleport_animation";

    public TeleportAnimation(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        context.registerConfig(ModConfig.Type.CLIENT, TeleportConfig.SPEC);
        TeleportServer.initialize();
        TeleportNetworkPayloads.setupPayloads();
        TickEvent.ServerTickEvent.Post.BUS.addListener(post -> TeleportServer.tick(post.server()));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientModEvents.initialize(modBusGroup);
        }
    }
}