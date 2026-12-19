package com.skd.teleport_animation;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public final class TeleportNetworkPayloads {
    public static final int SOURCE_EXTERNAL = 1;
    public static final int SOURCE_WARP_PLATE = 2;

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(id("main").toString())
            .networkProtocolVersion(1)
            .simpleChannel();

    private TeleportNetworkPayloads() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("teleport_animation", path);
    }

    static void register() {
    }

    static boolean canSendToServer() {
        return true;
    }

    /**
     * The clientbound payload is only wired up on the client, so the client-only receiver class
     * is never loaded (and therefore never needs {@code net.minecraft.client.*}) on a dedicated
     * server.
     */
    static void setupPayloads() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CHANNEL.play().clientbound(clientbound -> clientbound.addMain(
                TeleportNetworkPayloads.StartServerTeleportPayload.class,
                TeleportNetworkPayloads.StartServerTeleportPayload.STREAM_CODEC,
                (payload, context) -> TeleportClientNetworking.handleStart(payload)
            ));
        }

        CHANNEL.play().serverbound(serverbound -> {
            serverbound.addMain(TeleportNetworkPayloads.ServerTeleportAckPayload.class,
                TeleportNetworkPayloads.ServerTeleportAckPayload.STREAM_CODEC,
                (payload, context) -> {
                    ServerPlayer player = context.getSender();
                    if (player != null) {
                        TeleportServer.handleTeleportAck(player, payload.requestId());
                    }
                });

            serverbound.addMain(TeleportNetworkPayloads.BypassNextServerTeleportPayload.class,
                TeleportNetworkPayloads.BypassNextServerTeleportPayload.STREAM_CODEC,
                (payload, context) -> {
                    ServerPlayer player = context.getSender();
                    if (player != null) {
                        TeleportServer.markNextServerTeleportBypassed(player);
                    }
                });
        });
    }

    static void sendToServer(CustomPacketPayload payload) {
        CHANNEL.send(payload, PacketDistributor.SERVER.noArg());
    }

    static void sendStart(ServerPlayer player, long requestId, int source,
                          Vec3 targetFeet,
                          ResourceKey<Level> targetDimension) {
        String dim = DimensionIds.fromResourceKey(targetDimension);
        CHANNEL.send(new StartServerTeleportPayload(requestId, source, targetFeet.x(), targetFeet.y(), targetFeet.z(), dim == null ? "" : dim),
            PacketDistributor.PLAYER.with(player));
    }

    public record StartServerTeleportPayload(long requestId, int source, double x, double y, double z, String dimension)
        implements CustomPacketPayload {

        public static final CustomPacketPayload.Type<StartServerTeleportPayload> TYPE =
            new CustomPacketPayload.Type<>(id("start_server_teleport"));

        public static final StreamCodec<RegistryFriendlyByteBuf, StartServerTeleportPayload> STREAM_CODEC =
            StreamCodec.ofMember(StartServerTeleportPayload::write, StartServerTeleportPayload::new);

        public StartServerTeleportPayload(RegistryFriendlyByteBuf buffer) {
            this(buffer.readLong(), buffer.readInt(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readUtf());
        }

        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeLong(this.requestId);
            buffer.writeInt(this.source);
            buffer.writeDouble(this.x);
            buffer.writeDouble(this.y);
            buffer.writeDouble(this.z);
            buffer.writeUtf(this.dimension);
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
            StreamCodec.ofMember(ServerTeleportAckPayload::write, ServerTeleportAckPayload::new);

        public ServerTeleportAckPayload(RegistryFriendlyByteBuf buffer) {
            this(buffer.readLong());
        }

        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeLong(this.requestId);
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
            StreamCodec.ofMember(BypassNextServerTeleportPayload::write, BypassNextServerTeleportPayload::new);

        public BypassNextServerTeleportPayload(RegistryFriendlyByteBuf buffer) {
            this();
        }

        private void write(RegistryFriendlyByteBuf buffer) {
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
