package com.skd.teleport_animation;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;

/**
 * Client-only event subscribers. Only referenced from {@link TeleportAnimation}'s client setup
 * (FMLClientSetupEvent), so this class is never loaded on a dedicated server.
 */
final class ClientModEvents {
    private ClientModEvents() {
    }

    static void setupClient() {
        Minecraft client = Minecraft.getInstance();
        if (client.options != null) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.options.hideGui = false;
        }
        TeleportClient.initializeClient();
        TickEvent.ClientTickEvent.Post.BUS.addListener(ClientModEvents::onClientTick);
        RegisterClientCommandsEvent.BUS.addListener(ClientModEvents::onRegisterClientCommands);
    }

    private static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        TeleportClient.tick(Minecraft.getInstance());
    }

    private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        TeleportClient.registerClientCommands(event.getDispatcher());
    }
}
