package com.skd.teleport_animation;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public final class TeleportNetworkPayloads {
    public static final int SOURCE_EXTERNAL = 1;
    public static final int SOURCE_WARP_PLATE = 2;

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(TeleportNetworkPayloads.id("main").toString())
            .networkProtocolVersion(1)
            .simpleChannel();

    private TeleportNetworkPayloads() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("teleport_animation", path);
    }

    static void register() {
        CHANNEL.play().clientbound(clientbound -> {
            clientbound.addMain(StartServerTeleportPayload.class, StartServerTeleportPayload.STREAM_CODEC, (payload, context) -> {
                TeleportClientNetworking.handleStart(payload);
            });
        });

        CHANNEL.play().serverbound(serverbound -> {
            serverbound.addMain(ServerTeleportAckPayload.class, ServerTeleportAckPayload.STREAM_CODEC, (payload, context) -> {
                if (context.getSender() instanceof ServerPlayer serverPlayer) {
                    TeleportServer.handleTeleportAck(serverPlayer, payload.requestId());
                }
            });
            serverbound.addMain(BypassNextServerTeleportPayload.class, BypassNextServerTeleportPayload.STREAM_CODEC, (payload, context) -> {
                if (context.getSender() instanceof ServerPlayer serverPlayer) {
                    TeleportServer.markNextServerTeleportBypassed(serverPlayer);
                }
            });
        });
    }

    static boolean canSendToServer() {
        return true;
    }

    static void sendToServer(CustomPacketPayload payload) {
        CHANNEL.send(payload, PacketDistributor.SERVER.noArg());
    }

    static void sendStart(ServerPlayer player, long requestId, int source,
                          Vec3 targetFeet,
                          net.minecraft.resources.ResourceKey<Level> targetDimension) {
        String dim = DimensionIds.fromResourceKey(targetDimension);
        CHANNEL.send(new StartServerTeleportPayload(requestId, source, targetFeet.x(), targetFeet.y(), targetFeet.z(), dim == null ? "" : dim),
            PacketDistributor.PLAYER.with(player));
    }

    public record StartServerTeleportPayload(long requestId, int source, double x, double y, double z, String dimension)
        implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<StartServerTeleportPayload> TYPE =
            new CustomPacketPayload.Type<>(id("start_server_teleport"));

        public static final StreamCodec<RegistryFriendlyByteBuf, StartServerTeleportPayload> STREAM_CODEC =
            StreamCodec.ofMember(
                (payload, buffer) -> StartServerTeleportPayload.encode(buffer, payload),
                StartServerTeleportPayload::decode);

        private static StartServerTeleportPayload decode(RegistryFriendlyByteBuf buffer) {
            return new StartServerTeleportPayload(buffer.readLong(), buffer.readInt(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readUtf());
        }

        private static void encode(RegistryFriendlyByteBuf buffer, StartServerTeleportPayload payload) {
            buffer.writeLong(payload.requestId);
            buffer.writeInt(payload.source);
            buffer.writeDouble(payload.x);
            buffer.writeDouble(payload.y);
            buffer.writeDouble(payload.z);
            buffer.writeUtf(payload.dimension);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ServerTeleportAckPayload(long requestId)
        implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<ServerTeleportAckPayload> TYPE =
            new CustomPacketPayload.Type<>(id("server_teleport_ack"));

        public static final StreamCodec<RegistryFriendlyByteBuf, ServerTeleportAckPayload> STREAM_CODEC =
            StreamCodec.ofMember(
                (payload, buffer) -> ServerTeleportAckPayload.encode(buffer, payload),
                ServerTeleportAckPayload::decode);

        private static ServerTeleportAckPayload decode(RegistryFriendlyByteBuf buffer) {
            return new ServerTeleportAckPayload(buffer.readLong());
        }

        private static void encode(RegistryFriendlyByteBuf buffer, ServerTeleportAckPayload payload) {
            buffer.writeLong(payload.requestId);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BypassNextServerTeleportPayload()
        implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<BypassNextServerTeleportPayload> TYPE =
            new CustomPacketPayload.Type<>(id("bypass_next_server_teleport"));

        public static final StreamCodec<RegistryFriendlyByteBuf, BypassNextServerTeleportPayload> STREAM_CODEC =
            StreamCodec.ofMember(
                (payload, buffer) -> BypassNextServerTeleportPayload.encode(buffer, payload),
                BypassNextServerTeleportPayload::decode);

        private static BypassNextServerTeleportPayload decode(RegistryFriendlyByteBuf buffer) {
            return new BypassNextServerTeleportPayload();
        }

        private static void encode(RegistryFriendlyByteBuf buffer, BypassNextServerTeleportPayload payload) {
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
