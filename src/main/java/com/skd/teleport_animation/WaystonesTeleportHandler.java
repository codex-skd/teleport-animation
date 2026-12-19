package com.skd.teleport_animation;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;

public final class WaystonesTeleportHandler {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String WAYSTONE_TELEPORT_MANAGER_CLASS = "net.blay09.mods.waystones.core.WaystoneTeleportManager";
    private static final String WAYSTONE_TELEPORT_CONTEXT_CLASS = "net.blay09.mods.waystones.api.WaystoneTeleportContext";
    private static final String WAYSTONE_TELEPORT_RESULT_CLASS = "net.blay09.mods.waystones.api.WaystoneTeleportResult";

    private WaystonesTeleportHandler() {
    }

    public static Object delayTeleportContext(Object context) {
        LOGGER.debug("TA delayTeleportContext called, context class: {}", context.getClass().getName());
        Entity entity = readEntity(context);
        if (entity == null) {
            LOGGER.debug("TA readEntity returned null");
            return null;
        }
        if (!(entity instanceof ServerPlayer player)) {
            LOGGER.debug("TA entity not ServerPlayer: {}", entity.getClass().getName());
            return null;
        }
        LOGGER.debug("TA player: {}", player.getScoreboardName());
        Object waystone = invokeNoArg(context, "getTargetWaystone");
        if (waystone == null) {
            LOGGER.debug("TA getTargetWaystone returned null");
            return null;
        }
        LOGGER.debug("TA waystone type: {}", waystone.getClass().getName());
        Vec3 targetFeet = readWaystoneFeet(waystone);
        if (targetFeet == null) {
            LOGGER.debug("TA readWaystoneFeet returned null");
            return null;
        }
        ResourceKey<Level> targetDimension = readWaystoneDimension(waystone);
        if (targetDimension == null) {
            LOGGER.debug("TA readWaystoneDimension returned null, using player dim");
            targetDimension = ((ServerLevel)player.level()).dimension();
        }
        BlockPos targetWaystonePos = readWaystonePos(waystone);
        if (targetWaystonePos == null) {
            LOGGER.debug("TA readWaystonePos returned null");
            return null;
        }
        LOGGER.debug("TA scheduling transition: player={} dim={} pos={},{},{}", player.getScoreboardName(), DimensionIds.fromResourceKey(targetDimension), targetFeet.x, targetFeet.y, targetFeet.z);
        ResourceKey<Level> finalTargetDimension = targetDimension;
        boolean scheduled = TeleportServer.scheduleServerTransition(player, 3, targetFeet, targetDimension, () -> runWaystonesTeleport(context, targetWaystonePos, finalTargetDimension, player));
        LOGGER.debug("TA scheduleServerTransition result: {}", scheduled);
        if (!scheduled) {
            return null;
        }
        return createEmptyTeleportResult();
    }

    private static Object createEmptyTeleportResult() {
        try {
            Class<?> resultClass = Class.forName(WAYSTONE_TELEPORT_RESULT_CLASS);
            LOGGER.debug("TA WaystoneTeleportResult class found");
            Constructor<?> constructor = resultClass.getConstructor(List.class);
            Object instance = constructor.newInstance(new java.util.ArrayList<>());
            LOGGER.debug("TA empty result created: {}", instance);
            return instance;
        } catch (ReflectiveOperationException e) {
            LOGGER.error("TA createEmptyTeleportResult failed", e);
            return null;
        }
    }

    private static Entity readEntity(Object context) {
        Object result = invokeNoArg(context, "getEntity");
        return result instanceof Entity entity ? entity : null;
    }

    private static Vec3 readWaystoneFeet(Object waystone) {
        Object result = invokeNoArg(waystone, "getPos");
        if (result instanceof BlockPos pos) {
            return new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        }
        return null;
    }

    private static BlockPos readWaystonePos(Object waystone) {
        Object result = invokeNoArg(waystone, "getPos");
        return result instanceof BlockPos pos ? pos : null;
    }

    private static void forceLoadDestinationChunks(ServerLevel level, BlockPos waystonePos) {
        int chunkX = waystonePos.getX() >> 4;
        int chunkZ = waystonePos.getZ() >> 4;
        
        // Load the waystone's chunk and 4 cardinal neighbors
        int[][] neighborOffsets = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        
        for (int[] offset : neighborOffsets) {
            int cx = chunkX + offset[0];
            int cz = chunkZ + offset[1];
            try {
                level.getChunk(cx, cz); // This blocks until chunk is loaded
                LOGGER.debug("TA force-loaded chunk [{}, {}]", cx, cz);
            } catch (Exception e) {
                LOGGER.warn("TA failed to force-load chunk [{}, {}]: {}", cx, cz, e.getMessage());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static ResourceKey<Level> readWaystoneDimension(Object waystone) {
        Object result = invokeNoArg(waystone, "getDimension");
        if (result instanceof ResourceKey<?> key) {
            return (ResourceKey<Level>) key;
        }
        return null;
    }

    private static Object invokeNoArg(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static void runWaystonesTeleport(Object context, BlockPos targetWaystonePos, ResourceKey<Level> targetDimension, ServerPlayer player) {
        // Force-load destination chunks before attempting any teleport
        ServerLevel targetLevel = ((ServerLevel)player.level()).getServer().getLevel(targetDimension);
        if (targetLevel != null) {
            forceLoadDestinationChunks(targetLevel, targetWaystonePos);
        } else {
            LOGGER.warn("TA Could not find ServerLevel for dimension {}, skipping chunk loading", targetDimension);
        }
        
        Throwable tryTeleportFailure = invokeWaystonesTeleport(context, "tryTeleport", false);
        if (tryTeleportFailure == null) {
            return;
        }
        Throwable teleportFailure = invokeWaystonesTeleport(context, "teleport", false);
        if (teleportFailure == null) {
            return;
        }
        Throwable tryAsyncFailure = invokeWaystonesTeleport(context, "tryTeleportAsync", true);
        if (tryAsyncFailure == null) {
            return;
        }
        Throwable forceAsyncFailure = invokeWaystonesTeleport(context, "forceTeleportAsync", true);
        if (forceAsyncFailure == null) {
            return;
        }
        LOGGER.error("TA runWaystonesTeleport: all 4 reflection attempts failed, the player was NOT teleported by Waystones despite the animation playing as if it succeeded. tryTeleport={} teleport={} tryTeleportAsync={} forceTeleportAsync={}", tryTeleportFailure.toString(), teleportFailure.toString(), tryAsyncFailure.toString(), forceAsyncFailure.toString());
    }

    private static Throwable invokeWaystonesTeleport(Object context, String methodName, boolean async) {
        try {
            Class<?> managerClass = Class.forName(WAYSTONE_TELEPORT_MANAGER_CLASS);
            Class<?> contextClass = Class.forName(WAYSTONE_TELEPORT_CONTEXT_CLASS);
            Method method = managerClass.getMethod(methodName, contextClass);
            Object result = method.invoke(null, context);
            if (async && result instanceof java.util.concurrent.CompletableFuture) {
                ((java.util.concurrent.CompletableFuture<?>) result).join();
            }
            return null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return e;
        }
    }
}
