package com.skd.teleport_animation;

import net.minecraft.client.Minecraft;
import java.lang.reflect.Method;

final class SodiumCompat {
    /**
     * World renderer classes in priority order. Sodium 0.6+ moved the renderer to
     * {@code net.caffeinemc.mods.sodium}, while older builds used {@code me.jellysquid.mods.sodium} and
     * Embeddium ships a drop-in equivalent.
     */
    private static final String[] RENDERER_CLASS_NAMES = new String[]{
        "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer",
        "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer",
        "org.embeddedt.embeddium.impl.render.EmbeddiumWorldRenderer"
    };
    private static boolean resolved;
    private static boolean available;
    private static Method instanceNullableMethod;
    private static Method scheduleTerrainUpdateMethod;
    private static boolean active;

    private SodiumCompat() {
    }

    static void beginTransition(Minecraft client, boolean fallbackTerrainMode) {
        if (active) {
            return;
        }
        active = true;
        scheduleTerrainUpdate();
    }

    static void endTransition() {
        if (!active) {
            return;
        }
        active = false;
        scheduleTerrainUpdate();
    }

    static void scheduleTerrainUpdate() {
        if (!resolveRendererMethods()) {
            return;
        }
        try {
            Object renderer = instanceNullableMethod.invoke(null);
            if (renderer == null) {
                return;
            }
            scheduleTerrainUpdateMethod.invoke(renderer);
        }
        catch (LinkageError | ReflectiveOperationException ignored) {
        }
    }

    /**
     * Resolves the world renderer class and its two reflective handles once and caches the result, so the
     * per-frame calls during a transition never repeat the class lookups. Returns {@code false} when no
     * supported renderer is present, in which case no further lookups are attempted.
     */
    private static boolean resolveRendererMethods() {
        if (resolved) {
            return available;
        }
        resolved = true;
        available = false;
        for (String className : RENDERER_CLASS_NAMES) {
            try {
                Class<?> rendererClass = Class.forName(className);
                Method instanceNullable = rendererClass.getMethod("instanceNullable");
                Method scheduleTerrainUpdate = rendererClass.getMethod("scheduleTerrainUpdate");
                instanceNullableMethod = instanceNullable;
                scheduleTerrainUpdateMethod = scheduleTerrainUpdate;
                available = true;
                return true;
            }
            catch (LinkageError | ReflectiveOperationException ignored) {
            }
        }
        return false;
    }
}
