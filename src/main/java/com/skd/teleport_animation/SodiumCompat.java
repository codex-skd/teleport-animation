package com.skd.teleport_animation;

import net.minecraft.client.Minecraft;
import java.lang.reflect.Method;

final class SodiumCompat {
    private static final String[] SODIUM_WORLD_RENDERER_CLASSES = new String[]{
        "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer",
        "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer",
        "org.embeddedt.embeddium.impl.render.EmbeddiumWorldRenderer"
    };
    private static boolean active;
    private static boolean terrainUpdateResolved;
    private static Method instanceNullableMethod;
    private static Method scheduleTerrainUpdateMethod;

    private SodiumCompat() {
    }

    static void beginTransition(Minecraft client, boolean fallbackTerrainMode) {
        if (active) return;
        active = true;
        scheduleTerrainUpdate();
    }

    static void endTransition() {
        if (!active) return;
        active = false;
        scheduleTerrainUpdate();
    }

    static void scheduleTerrainUpdate() {
        if (!terrainUpdateResolved) {
            resolveTerrainUpdate();
        }
        if (instanceNullableMethod == null || scheduleTerrainUpdateMethod == null) {
            return;
        }
        try {
            Object renderer = instanceNullableMethod.invoke(null);
            if (renderer == null) return;
            scheduleTerrainUpdateMethod.invoke(renderer);
        } catch (LinkageError | ReflectiveOperationException ignored) {
        }
    }

    /**
     * Resolves the first available Sodium/Embeddium world renderer once. The lookup is cached because
     * this runs on every camera section change during a transition; when no renderer is installed the
     * methods stay null and no further lookups are attempted.
     */
    private static void resolveTerrainUpdate() {
        terrainUpdateResolved = true;
        for (String className : SODIUM_WORLD_RENDERER_CLASSES) {
            try {
                Class<?> rendererClass = Class.forName(className);
                instanceNullableMethod = rendererClass.getMethod("instanceNullable");
                scheduleTerrainUpdateMethod = rendererClass.getMethod("scheduleTerrainUpdate");
                return;
            } catch (LinkageError | ReflectiveOperationException ignored) {
            }
        }
        instanceNullableMethod = null;
        scheduleTerrainUpdateMethod = null;
    }
}
