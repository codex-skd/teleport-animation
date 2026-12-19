package com.skd.teleport_animation;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class TeleportAnimation implements ModInitializer {
    public static final String MOD_ID = "teleport_animation";

    @Override
    public void onInitialize() {
        TeleportConfig.load();
        TeleportServer.initialize();
        ServerTickEvents.END_SERVER_TICK.register(TeleportAnimation::onServerTick);

        PayloadTypeRegistry.playS2C().register(
            TeleportNetworkPayloads.StartServerTeleportPayload.TYPE,
            TeleportNetworkPayloads.StartServerTeleportPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.playC2S().register(
            TeleportNetworkPayloads.ServerTeleportAckPayload.TYPE,
            TeleportNetworkPayloads.ServerTeleportAckPayload.STREAM_CODEC
        );
        PayloadTypeRegistry.playC2S().register(
            TeleportNetworkPayloads.BypassNextServerTeleportPayload.TYPE,
            TeleportNetworkPayloads.BypassNextServerTeleportPayload.STREAM_CODEC
        );

        ServerPlayNetworking.registerGlobalReceiver(TeleportNetworkPayloads.ServerTeleportAckPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (player != null) {
                context.server().execute(() -> TeleportServer.handleTeleportAck(player, payload.requestId()));
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(TeleportNetworkPayloads.BypassNextServerTeleportPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (player != null) {
                context.server().execute(() -> TeleportServer.markNextServerTeleportBypassed(player));
            }
        });
    }

    private static void onServerTick(MinecraftServer server) {
        TeleportServer.tick(server);
    }
}
