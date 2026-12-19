package com.skd.teleport_animation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Client-side configuration for the teleport transition, backed by a Gson JSON file at
 * {@code config/teleport_animation.json}. The file is auto-created on first launch. Missing or
 * invalid files fall back to (and rewrite) the defaults.
 */
public final class TeleportConfig {
    private static final double MIN_STAGE_HEIGHT = 8.0;
    private static final double MAX_STAGE_HEIGHT = 512.0;
    private static final double MIN_STAGE_GAP = 1.0;
    private static final double[] DEFAULT_STAGE_HEIGHTS = new double[]{20.0, 40.0, 60.0};
    private static final int MIN_STAGE_TICKS = 1;
    private static final int MAX_STAGE_TICKS = 200;
    private static final int[] DEFAULT_STAGE_TICKS = new int[]{13, 13, 13};
    private static final double DEFAULT_ZOOM_STAGE_GLIDE_HEIGHT = 0.5;
    private static final double MIN_ZOOM_STAGE_GLIDE_HEIGHT = 0.1;
    private static final double MAX_ZOOM_STAGE_GLIDE_HEIGHT = 5.0;
    private static final int DEFAULT_ZOOM_STAGE_GLIDE_TICKS = 13;
    private static final double DEFAULT_BODY_CAMERA_HEIGHT = 6.0;
    private static final double MIN_BODY_CAMERA_HEIGHT = 0.1;
    private static final double MAX_BODY_CAMERA_HEIGHT = 10.0;
    private static final double DEFAULT_BODY_GLIDE_HEIGHT = 0.5;
    private static final double MIN_BODY_GLIDE_HEIGHT = 0.1;
    private static final double MAX_BODY_GLIDE_HEIGHT = 5.0;
    private static final int DEFAULT_BODY_GLIDE_TICKS = 10;
    private static final int MIN_LOCAL_PLAYER_HIDE_TICKS = 0;
    private static final int MAX_LOCAL_PLAYER_HIDE_TICKS = 20;
    private static final int DEFAULT_LOCAL_PLAYER_HIDE_TICKS = 2;
    private static final double DEFAULT_MINECRAFT_SOUND_VOLUME = 1.0;
    private static final double DEFAULT_CUSTOM_SOUND_VOLUME = 0.3;
    private static final double MIN_SOUND_VOLUME = 0.1;
    private static final double MAX_SOUND_VOLUME = 1.0;
    private static final double DEFAULT_STEP_FLASH_INTENSITY = 1.0;
    private static final double MIN_STEP_FLASH_INTENSITY = 0.0;
    private static final double MAX_STEP_FLASH_INTENSITY = 1.0;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
        FabricLoader.getInstance().getConfigDir().resolve("teleport_animation.json");

    private static ConfigData data = new ConfigData();

    private TeleportConfig() {
    }

    /**
     * Loads the configuration from disk. Missing or invalid files are replaced with the defaults.
     */
    static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }
        try {
            ConfigData loaded = GSON.fromJson(Files.readString(CONFIG_PATH), ConfigData.class);
            if (loaded == null) {
                save();
                return;
            }
            apply(loaded);
        }
        catch (Exception e) {
            LOGGER.error("Failed to load Teleport Animation config, using defaults: {}", e.getMessage());
            save();
        }
    }

    private static void save() {
        try {
            Files.writeString(CONFIG_PATH, GSON.toJson(data));
        }
        catch (IOException e) {
            LOGGER.error("Failed to save Teleport Animation config: {}", e.getMessage());
        }
    }

    private static void apply(ConfigData loaded) {
        loaded.normalize();
        loaded.glide.zoomStageGlideHeight = sanitizeZoomStageGlideHeight(loaded.glide.zoomStageGlideHeight);
        loaded.glide.zoomStageGlideTicks = sanitizeStageTicksValue(loaded.glide.zoomStageGlideTicks);
        loaded.body.bodyCameraHeight = sanitizeBodyCameraHeight(loaded.body.bodyCameraHeight);
        loaded.body.bodyGlideHeight = sanitizeBodyGlideHeight(loaded.body.bodyGlideHeight);
        loaded.body.bodyGlideTicks = sanitizeStageTicksValue(loaded.body.bodyGlideTicks);
        loaded.body.localPlayerHideTicks = sanitizeLocalPlayerHideTicks(loaded.body.localPlayerHideTicks);
        loaded.sounds.minecraftSoundVolume = sanitizeSoundVolume(loaded.sounds.minecraftSoundVolume);
        loaded.sounds.customSoundVolume = sanitizeSoundVolume(loaded.sounds.customSoundVolume);
        loaded.stepFlashIntensity = sanitizeStepFlashIntensity(loaded.stepFlashIntensity);
        data = loaded;
    }

    static boolean isEffectEnabled() {
        return data.effectEnabled;
    }

    static boolean setEffectEnabled(boolean enabled) {
        return commit(() -> data.effectEnabled = enabled);
    }

    static boolean isPlayerFreezeEnabled() {
        return data.playerFreezeEnabled;
    }

    static boolean setPlayerFreezeEnabled(boolean enabled) {
        return commit(() -> data.playerFreezeEnabled = enabled);
    }

    static boolean isCrossDimensionTravelEnabled() {
        return data.crossDimensionTravelEnabled;
    }

    static boolean setCrossDimensionTravelEnabled(boolean enabled) {
        return commit(() -> data.crossDimensionTravelEnabled = enabled);
    }

    public static double getStepFlashIntensity() {
        return data.stepFlashIntensity;
    }

    public static boolean setStepFlashIntensity(double intensity) {
        return commit(() -> data.stepFlashIntensity = sanitizeStepFlashIntensity(intensity));
    }

    static boolean areZoomHeightsLinked() {
        return areZoomHeightsLinked(ZoomDimension.OVERWORLD);
    }

    static boolean areZoomHeightsLinked(ZoomDimension dimension) {
        return heightsFor(dimension).linked;
    }

    static double[] getZoomOutStageHeights() {
        return getZoomOutStageHeights(ZoomDimension.OVERWORLD);
    }

    static double[] getZoomOutStageHeights(ZoomDimension dimension) {
        DimensionHeights cfg = heightsFor(dimension);
        return sanitizeStageHeights(new double[]{cfg.zoomOutStage1, cfg.zoomOutStage2, cfg.zoomOutStage3});
    }

    static double[] getZoomInStageHeights() {
        return getZoomInStageHeights(ZoomDimension.OVERWORLD);
    }

    static double[] getZoomInStageHeights(ZoomDimension dimension) {
        ZoomDimension safeDimension = sanitizeZoomDimension(dimension);
        return areZoomHeightsLinked(safeDimension) ? getZoomOutStageHeights(safeDimension) : getRawZoomInStageHeights(safeDimension);
    }

    static double[] getRawZoomInStageHeights() {
        return getRawZoomInStageHeights(ZoomDimension.OVERWORLD);
    }

    static double[] getRawZoomInStageHeights(ZoomDimension dimension) {
        DimensionHeights cfg = heightsFor(dimension);
        return sanitizeStageHeights(new double[]{cfg.zoomInStage1, cfg.zoomInStage2, cfg.zoomInStage3});
    }

    static boolean setZoomStageHeights(boolean linked, double[] zoomOutHeights, double[] zoomInHeights) {
        return setZoomStageHeights(ZoomDimension.OVERWORLD, linked, zoomOutHeights, zoomInHeights);
    }

    static boolean setZoomStageHeights(ZoomDimension dimension, boolean linked, double[] zoomOutHeights, double[] zoomInHeights) {
        double[] sanitizedOut = sanitizeStageHeights(zoomOutHeights);
        double[] sanitizedIn = sanitizeStageHeights(linked ? sanitizedOut : zoomInHeights);
        DimensionHeights cfg = heightsFor(dimension);
        return commit(() -> {
            cfg.linked = linked;
            cfg.zoomOutStage1 = sanitizedOut[0];
            cfg.zoomOutStage2 = sanitizedOut[1];
            cfg.zoomOutStage3 = sanitizedOut[2];
            cfg.zoomInStage1 = sanitizedIn[0];
            cfg.zoomInStage2 = sanitizedIn[1];
            cfg.zoomInStage3 = sanitizedIn[2];
        });
    }

    static int[] getZoomOutStageTicks() {
        ZoomStageTicks cfg = data.zoomStageTicks;
        return sanitizeStageTicks(new int[]{cfg.zoomOutStage1, cfg.zoomOutStage2, cfg.zoomOutStage3});
    }

    static int[] getZoomInStageTicks() {
        ZoomStageTicks cfg = data.zoomStageTicks;
        return sanitizeStageTicks(new int[]{cfg.zoomInStage1, cfg.zoomInStage2, cfg.zoomInStage3});
    }

    static boolean setZoomStageTicks(int[] zoomOutTicks, int[] zoomInTicks) {
        int[] sanitizedOut = sanitizeStageTicks(zoomOutTicks);
        int[] sanitizedIn = sanitizeStageTicks(zoomInTicks);
        ZoomStageTicks cfg = data.zoomStageTicks;
        return commit(() -> {
            cfg.zoomOutStage1 = sanitizedOut[0];
            cfg.zoomOutStage2 = sanitizedOut[1];
            cfg.zoomOutStage3 = sanitizedOut[2];
            cfg.zoomInStage1 = sanitizedIn[0];
            cfg.zoomInStage2 = sanitizedIn[1];
            cfg.zoomInStage3 = sanitizedIn[2];
        });
    }

    static double getZoomStageGlideHeight() {
        return data.glide.zoomStageGlideHeight;
    }

    static boolean setZoomStageGlideHeight(double height) {
        return commit(() -> data.glide.zoomStageGlideHeight = sanitizeZoomStageGlideHeight(height));
    }

    static int getZoomStageGlideTicks() {
        return data.glide.zoomStageGlideTicks;
    }

    static boolean setZoomStageGlideTicks(int ticks) {
        return commit(() -> data.glide.zoomStageGlideTicks = sanitizeStageTicksValue(ticks));
    }

    static double getBodyCameraHeight() {
        return data.body.bodyCameraHeight;
    }

    static boolean setBodyCameraHeight(double height) {
        return commit(() -> data.body.bodyCameraHeight = sanitizeBodyCameraHeight(height));
    }

    static double getBodyGlideHeight() {
        return data.body.bodyGlideHeight;
    }

    static boolean setBodyGlideHeight(double height) {
        return commit(() -> data.body.bodyGlideHeight = sanitizeBodyGlideHeight(height));
    }

    static int getBodyGlideTicks() {
        return data.body.bodyGlideTicks;
    }

    static boolean setBodyGlideTicks(int ticks) {
        return commit(() -> data.body.bodyGlideTicks = sanitizeStageTicksValue(ticks));
    }

    static int getLocalPlayerHideTicks() {
        return data.body.localPlayerHideTicks;
    }

    static boolean setLocalPlayerHideTicks(int ticks) {
        return commit(() -> data.body.localPlayerHideTicks = sanitizeLocalPlayerHideTicks(ticks));
    }

    static boolean isCustomSoundsEnabled() {
        return data.sounds.customSoundsEnabled;
    }

    static boolean setCustomSoundsEnabled(boolean enabled) {
        return commit(() -> data.sounds.customSoundsEnabled = enabled);
    }

    static double getMinecraftSoundVolume() {
        return data.sounds.minecraftSoundVolume;
    }

    static boolean setMinecraftSoundVolume(double volume) {
        return commit(() -> data.sounds.minecraftSoundVolume = sanitizeSoundVolume(volume));
    }

    static double getCustomSoundVolume() {
        return data.sounds.customSoundVolume;
    }

    static boolean setCustomSoundVolume(double volume) {
        return commit(() -> data.sounds.customSoundVolume = sanitizeSoundVolume(volume));
    }

    static boolean isWarpPlateTransitionsEnabled() {
        return data.transitions.warpPlateTransitionsEnabled;
    }

    static boolean setWarpPlateTransitionsEnabled(boolean enabled) {
        return commit(() -> data.transitions.warpPlateTransitionsEnabled = enabled);
    }

    static boolean isExternalTeleportTransitionsEnabled() {
        return data.transitions.externalTeleportTransitionsEnabled;
    }

    static boolean setExternalTeleportTransitionsEnabled(boolean enabled) {
        return commit(() -> data.transitions.externalTeleportTransitionsEnabled = enabled);
    }

    static boolean isFallbackChunkFadeEnabled() {
        return data.transitions.fallbackChunkFadeEnabled;
    }

    static boolean setFallbackChunkFadeEnabled(boolean enabled) {
        return commit(() -> data.transitions.fallbackChunkFadeEnabled = enabled);
    }

    static double[] sanitizeStageHeights(double[] values) {
        double[] source = values == null || values.length < 3 ? DEFAULT_STAGE_HEIGHTS : values;
        double[] sanitized = new double[3];
        sanitized[0] = clamp(roundStageHeight(source[0]), 8.0, 510.0);
        sanitized[1] = clamp(roundStageHeight(source[1]), sanitized[0] + 1.0, 511.0);
        sanitized[2] = clamp(roundStageHeight(source[2]), sanitized[1] + 1.0, 512.0);
        return sanitized;
    }

    static int[] sanitizeStageTicks(int[] values) {
        int[] source = values == null || values.length < 3 ? DEFAULT_STAGE_TICKS : values;
        int[] sanitized = new int[3];
        for (int i = 0; i < 3; i++) {
            sanitized[i] = sanitizeStageTicksValue(source[i]);
        }
        return sanitized;
    }

    static double sanitizeZoomStageGlideHeight(double value) {
        return Math.round(clamp(value, 0.1, 5.0) * 10.0) / 10.0;
    }

    static double sanitizeBodyCameraHeight(double value) {
        return Math.round(clamp(value, 0.1, 10.0) * 10.0) / 10.0;
    }

    static double sanitizeBodyGlideHeight(double value) {
        return Math.round(clamp(value, 0.1, 5.0) * 10.0) / 10.0;
    }

    static int sanitizeStageTicksValue(int value) {
        return clamp(value, 1, 200);
    }

    static int sanitizeLocalPlayerHideTicks(int value) {
        return clamp(value, 0, 20);
    }

    static double sanitizeSoundVolume(double value) {
        return Math.round(clamp(value, 0.1, 1.0) * 10.0) / 10.0;
    }

    static double sanitizeStepFlashIntensity(double value) {
        return Math.round(clamp(value, MIN_STEP_FLASH_INTENSITY, MAX_STEP_FLASH_INTENSITY) * 100.0) / 100.0;
    }

    static double getMinStageHeight() { return 8.0; }
    static double getMaxStageHeight() { return 512.0; }
    static double getMinStageGap() { return 1.0; }
    static double[] getDefaultStageHeights() { return DEFAULT_STAGE_HEIGHTS.clone(); }
    static int[] getDefaultStageTicks() { return DEFAULT_STAGE_TICKS.clone(); }
    static int getMinStageTicks() { return 1; }
    static int getMaxStageTicks() { return 200; }
    static double getDefaultZoomStageGlideHeight() { return 0.5; }
    static double getMinZoomStageGlideHeight() { return 0.1; }
    static double getMaxZoomStageGlideHeight() { return 5.0; }
    static int getDefaultZoomStageGlideTicks() { return 13; }
    static double getDefaultBodyCameraHeight() { return 6.0; }
    static double getMinBodyCameraHeight() { return 0.1; }
    static double getMaxBodyCameraHeight() { return 10.0; }
    static double getDefaultBodyGlideHeight() { return 0.5; }
    static double getDefaultBodyGlideTicks() { return 10; }
    static int getDefaultLocalPlayerHideTicks() { return 2; }
    static int getMinLocalPlayerHideTicks() { return 0; }
    static int getMaxLocalPlayerHideTicks() { return 20; }
    static double getDefaultMinecraftSoundVolume() { return 1.0; }
    static double getDefaultCustomSoundVolume() { return 0.3; }
    static double getMinSoundVolume() { return 0.1; }
    static double getMaxSoundVolume() { return 1.0; }

    private static DimensionHeights heightsFor(ZoomDimension dimension) {
        return switch (sanitizeZoomDimension(dimension)) {
            case NETHER -> data.netherZoomStage;
            case END -> data.endZoomStage;
            default -> data.overworldZoomStage;
        };
    }

    private static boolean commit(Runnable action) {
        try {
            action.run();
            save();
            return true;
        }
        catch (RuntimeException ignored) {
            return false;
        }
    }

    private static double roundStageHeight(double value) {
        return Math.rint(value);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static ZoomDimension sanitizeZoomDimension(ZoomDimension dimension) {
        return dimension == null ? ZoomDimension.OVERWORLD : dimension;
    }

    enum ZoomDimension {
        OVERWORLD,
        NETHER,
        END;

        static ZoomDimension fromLevel(ResourceKey<Level> dimension) {
            if (Level.NETHER.equals(dimension)) {
                return NETHER;
            }
            if (Level.END.equals(dimension)) {
                return END;
            }
            return OVERWORLD;
        }
    }

    private static final class ConfigData {
        public String _comment = "Teleport Animation client configuration. Delete this file to restore the defaults. "
            + "stepFlashIntensity is the opacity multiplier for the white flash shown each time the teleport "
            + "animation switches zoom stage: 0 disables the flash, 1 keeps the original intensity.";
        public boolean effectEnabled = true;
        public boolean playerFreezeEnabled = true;
        public boolean crossDimensionTravelEnabled = false;
        public double stepFlashIntensity = DEFAULT_STEP_FLASH_INTENSITY;
        public DimensionHeights overworldZoomStage = new DimensionHeights();
        public DimensionHeights netherZoomStage = new DimensionHeights();
        public DimensionHeights endZoomStage = new DimensionHeights();
        public ZoomStageTicks zoomStageTicks = new ZoomStageTicks();
        public Glide glide = new Glide();
        public Body body = new Body();
        public Sounds sounds = new Sounds();
        public Transitions transitions = new Transitions();

        private void normalize() {
            if (this.overworldZoomStage == null) this.overworldZoomStage = new DimensionHeights();
            if (this.netherZoomStage == null) this.netherZoomStage = new DimensionHeights();
            if (this.endZoomStage == null) this.endZoomStage = new DimensionHeights();
            if (this.zoomStageTicks == null) this.zoomStageTicks = new ZoomStageTicks();
            if (this.glide == null) this.glide = new Glide();
            if (this.body == null) this.body = new Body();
            if (this.sounds == null) this.sounds = new Sounds();
            if (this.transitions == null) this.transitions = new Transitions();
        }
    }

    private static final class DimensionHeights {
        public String _comment = "Camera height above the player's feet at each zoom stage (1st / 2nd / 3rd). "
            + "Values are clamped to " + MIN_STAGE_HEIGHT + "-" + MAX_STAGE_HEIGHT
            + " and kept at least " + MIN_STAGE_GAP + " block apart.";
        public boolean linked = true;
        public double zoomOutStage1 = DEFAULT_STAGE_HEIGHTS[0];
        public double zoomOutStage2 = DEFAULT_STAGE_HEIGHTS[1];
        public double zoomOutStage3 = DEFAULT_STAGE_HEIGHTS[2];
        public double zoomInStage1 = DEFAULT_STAGE_HEIGHTS[0];
        public double zoomInStage2 = DEFAULT_STAGE_HEIGHTS[1];
        public double zoomInStage3 = DEFAULT_STAGE_HEIGHTS[2];
    }

    private static final class ZoomStageTicks {
        public String _comment = "Tick length of each zoom stage (1st / 2nd / 3rd). Range "
            + MIN_STAGE_TICKS + "-" + MAX_STAGE_TICKS + ".";
        public int zoomOutStage1 = DEFAULT_STAGE_TICKS[0];
        public int zoomOutStage2 = DEFAULT_STAGE_TICKS[1];
        public int zoomOutStage3 = DEFAULT_STAGE_TICKS[2];
        public int zoomInStage1 = DEFAULT_STAGE_TICKS[0];
        public int zoomInStage2 = DEFAULT_STAGE_TICKS[1];
        public int zoomInStage3 = DEFAULT_STAGE_TICKS[2];
    }

    private static final class Glide {
        public String _comment = "Extra upward glide applied between zoom stages.";
        public double zoomStageGlideHeight = DEFAULT_ZOOM_STAGE_GLIDE_HEIGHT;
        public int zoomStageGlideTicks = DEFAULT_ZOOM_STAGE_GLIDE_TICKS;
    }

    private static final class Body {
        public String _comment = "Camera height/glide above the player's feet during the body transition, "
            + "and how long the local player is hidden.";
        public double bodyCameraHeight = DEFAULT_BODY_CAMERA_HEIGHT;
        public double bodyGlideHeight = DEFAULT_BODY_GLIDE_HEIGHT;
        public int bodyGlideTicks = DEFAULT_BODY_GLIDE_TICKS;
        public int localPlayerHideTicks = DEFAULT_LOCAL_PLAYER_HIDE_TICKS;
    }

    private static final class Sounds {
        public String _comment = "Use the mod's custom camera and step sounds during the transition, "
            + "with volume multipliers in the range " + MIN_SOUND_VOLUME + "-" + MAX_SOUND_VOLUME + ".";
        public boolean customSoundsEnabled = false;
        public double minecraftSoundVolume = DEFAULT_MINECRAFT_SOUND_VOLUME;
        public double customSoundVolume = DEFAULT_CUSTOM_SOUND_VOLUME;
    }

    private static final class Transitions {
        public String _comment = "Which teleports play the transition, and the chunk fade fallback.";
        public boolean warpPlateTransitionsEnabled = true;
        public boolean externalTeleportTransitionsEnabled = true;
        public boolean fallbackChunkFadeEnabled = false;
    }
}
