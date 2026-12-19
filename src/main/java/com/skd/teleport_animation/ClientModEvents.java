package com.skd.teleport_animation;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

public final class ClientModEvents implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Minecraft client = Minecraft.getInstance();
        if (client.options != null) {
            client.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (client.gui != null && client.gui.hud.isHidden()) {
            client.gui.hud.toggle();
        }
        TeleportClient.initializeClient();
        ClientTickEvents.END_CLIENT_TICK.register(ClientModEvents::onClientTick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            TeleportClient.registerClientCommands(dispatcher));
        ClientPlayNetworking.registerGlobalReceiver(
            TeleportNetworkPayloads.StartServerTeleportPayload.TYPE,
            (payload, context) -> TeleportClientNetworking.handleStart(payload)
        );
    }

    private static void onClientTick(Minecraft client) {
        TeleportClient.tick(client);
    }
}
