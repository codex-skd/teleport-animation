package com.skd.teleport_animation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Client-side configuration for the teleport transition, backed by a Gson JSON file at
 * {@code config/teleport_animation.json}. The file is auto-created with the defaults on first
 * launch and rewritten whenever a setter is used. Every value is clamped to the same range and
 * precision the previous NeoForge {@code ModConfigSpec} applied.
 */
public final class TeleportConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("teleport_animation");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
        FabricLoader.getInstance().getConfigDir().resolve("teleport_animation.json");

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

    private static ConfigData data = new ConfigData();

    private TeleportConfig() {
    }

    /**
     * Loads the configuration from disk. A missing or invalid file is replaced with the defaults,
     * which are written back to disk.
     */
    static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            data = new ConfigData();
            save();
            return;
        }
        try {
            ConfigData loaded = GSON.fromJson(Files.readString(CONFIG_PATH), ConfigData.class);
            if (loaded == null) {
                data = new ConfigData();
                save();
                return;
            }
            data = sanitize(loaded);
        } catch (Exception e) {
            LOGGER.error("Failed to load config, using defaults: {}", e.getMessage());
            data = new ConfigData();
            save();
        }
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

    /**
     * Opacity multiplier for the white flash shown each time the teleport animation switches zoom
     * stage. 0 disables the flash, 1 keeps the original intensity.
     */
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
        ZoomStage cfg = heightsFor(dimension);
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
        ZoomStage cfg = heightsFor(dimension);
        return sanitizeStageHeights(new double[]{cfg.zoomInStage1, cfg.zoomInStage2, cfg.zoomInStage3});
    }

    static boolean setZoomStageHeights(boolean linked, double[] zoomOutHeights, double[] zoomInHeights) {
        return setZoomStageHeights(ZoomDimension.OVERWORLD, linked, zoomOutHeights, zoomInHeights);
    }

    static boolean setZoomStageHeights(ZoomDimension dimension, boolean linked, double[] zoomOutHeights, double[] zoomInHeights) {
        double[] sanitizedOut = sanitizeStageHeights(zoomOutHeights);
        double[] sanitizedIn = sanitizeStageHeights(linked ? sanitizedOut : zoomInHeights);
        ZoomStage cfg = heightsFor(dimension);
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
        ZoomTicks cfg = data.zoomStageTicks;
        return sanitizeStageTicks(new int[]{cfg.zoomOutStage1, cfg.zoomOutStage2, cfg.zoomOutStage3});
    }

    static int[] getZoomInStageTicks() {
        ZoomTicks cfg = data.zoomStageTicks;
        return sanitizeStageTicks(new int[]{cfg.zoomInStage1, cfg.zoomInStage2, cfg.zoomInStage3});
    }

    static boolean setZoomStageTicks(int[] zoomOutTicks, int[] zoomInTicks) {
        int[] sanitizedOut = sanitizeStageTicks(zoomOutTicks);
        int[] sanitizedIn = sanitizeStageTicks(zoomInTicks);
        return commit(() -> {
            data.zoomStageTicks.zoomOutStage1 = sanitizedOut[0];
            data.zoomStageTicks.zoomOutStage2 = sanitizedOut[1];
            data.zoomStageTicks.zoomOutStage3 = sanitizedOut[2];
            data.zoomStageTicks.zoomInStage1 = sanitizedIn[0];
            data.zoomStageTicks.zoomInStage2 = sanitizedIn[1];
            data.zoomStageTicks.zoomInStage3 = sanitizedIn[2];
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
        return clamp(value, MIN_STEP_FLASH_INTENSITY, MAX_STEP_FLASH_INTENSITY);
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
    static int getDefaultBodyGlideTicks() { return 10; }
    static int getDefaultLocalPlayerHideTicks() { return 2; }
    static int getMinLocalPlayerHideTicks() { return 0; }
    static int getMaxLocalPlayerHideTicks() { return 20; }
    static double getDefaultMinecraftSoundVolume() { return 1.0; }
    static double getDefaultCustomSoundVolume() { return 0.3; }
    static double getMinSoundVolume() { return 0.1; }
    static double getMaxSoundVolume() { return 1.0; }

    private static ZoomStage heightsFor(ZoomDimension dimension) {
        return switch (sanitizeZoomDimension(dimension)) {
            case NETHER -> data.netherZoomStage;
            case END -> data.endZoomStage;
            default -> data.overworldZoomStage;
        };
    }

    private static boolean commit(Runnable action) {
        try {
            action.run();
            return save();
        }
        catch (RuntimeException ignored) {
            return false;
        }
    }

    private static boolean save() {
        try {
            Path parent = CONFIG_PATH.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(CONFIG_PATH, GSON.toJson(data));
            return true;
        }
        catch (IOException e) {
            LOGGER.error("Failed to save config: {}", e.getMessage());
            return false;
        }
    }

    private static ConfigData sanitize(ConfigData loaded) {
        ConfigData sanitized = new ConfigData();
        sanitized.effectEnabled = loaded.effectEnabled;
        sanitized.playerFreezeEnabled = loaded.playerFreezeEnabled;
        sanitized.crossDimensionTravelEnabled = loaded.crossDimensionTravelEnabled;
        sanitized.stepFlashIntensity = sanitizeStepFlashIntensity(loaded.stepFlashIntensity);

        sanitized.overworldZoomStage = sanitizeZoomStage(loaded.overworldZoomStage);
        sanitized.netherZoomStage = sanitizeZoomStage(loaded.netherZoomStage);
        sanitized.endZoomStage = sanitizeZoomStage(loaded.endZoomStage);

        ZoomTicks ticks = loaded.zoomStageTicks == null ? new ZoomTicks() : loaded.zoomStageTicks;
        sanitized.zoomStageTicks.zoomOutStage1 = sanitizeStageTicksValue(ticks.zoomOutStage1);
        sanitized.zoomStageTicks.zoomOutStage2 = sanitizeStageTicksValue(ticks.zoomOutStage2);
        sanitized.zoomStageTicks.zoomOutStage3 = sanitizeStageTicksValue(ticks.zoomOutStage3);
        sanitized.zoomStageTicks.zoomInStage1 = sanitizeStageTicksValue(ticks.zoomInStage1);
        sanitized.zoomStageTicks.zoomInStage2 = sanitizeStageTicksValue(ticks.zoomInStage2);
        sanitized.zoomStageTicks.zoomInStage3 = sanitizeStageTicksValue(ticks.zoomInStage3);

        Glide glide = loaded.glide == null ? new Glide() : loaded.glide;
        sanitized.glide.zoomStageGlideHeight = sanitizeZoomStageGlideHeight(glide.zoomStageGlideHeight);
        sanitized.glide.zoomStageGlideTicks = sanitizeStageTicksValue(glide.zoomStageGlideTicks);

        Body body = loaded.body == null ? new Body() : loaded.body;
        sanitized.body.bodyCameraHeight = sanitizeBodyCameraHeight(body.bodyCameraHeight);
        sanitized.body.bodyGlideHeight = sanitizeBodyGlideHeight(body.bodyGlideHeight);
        sanitized.body.bodyGlideTicks = sanitizeStageTicksValue(body.bodyGlideTicks);
        sanitized.body.localPlayerHideTicks = sanitizeLocalPlayerHideTicks(body.localPlayerHideTicks);

        Sounds sounds = loaded.sounds == null ? new Sounds() : loaded.sounds;
        sanitized.sounds.customSoundsEnabled = sounds.customSoundsEnabled;
        sanitized.sounds.minecraftSoundVolume = sanitizeSoundVolume(sounds.minecraftSoundVolume);
        sanitized.sounds.customSoundVolume = sanitizeSoundVolume(sounds.customSoundVolume);

        Transitions transitions = loaded.transitions == null ? new Transitions() : loaded.transitions;
        sanitized.transitions.warpPlateTransitionsEnabled = transitions.warpPlateTransitionsEnabled;
        sanitized.transitions.externalTeleportTransitionsEnabled = transitions.externalTeleportTransitionsEnabled;
        sanitized.transitions.fallbackChunkFadeEnabled = transitions.fallbackChunkFadeEnabled;

        return sanitized;
    }

    private static ZoomStage sanitizeZoomStage(ZoomStage stage) {
        ZoomStage source = stage == null ? new ZoomStage() : stage;
        double[] zoomOut = sanitizeStageHeights(new double[]{source.zoomOutStage1, source.zoomOutStage2, source.zoomOutStage3});
        double[] zoomIn = sanitizeStageHeights(new double[]{source.zoomInStage1, source.zoomInStage2, source.zoomInStage3});
        ZoomStage sanitized = new ZoomStage();
        sanitized.linked = source.linked;
        sanitized.zoomOutStage1 = zoomOut[0];
        sanitized.zoomOutStage2 = zoomOut[1];
        sanitized.zoomOutStage3 = zoomOut[2];
        sanitized.zoomInStage1 = zoomIn[0];
        sanitized.zoomInStage2 = zoomIn[1];
        sanitized.zoomInStage3 = zoomIn[2];
        return sanitized;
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

    /**
     * Root JSON document. Every field maps 1:1 to a key of the old TOML configuration.
     */
    private static final class ConfigData {
        /** Master switch for the teleport transition effect. */
        public boolean effectEnabled = true;
        /** Freezes the player in place while the transition plays. */
        public boolean playerFreezeEnabled = true;
        /** Allows the transition to play when the destination is in a different dimension. */
        public boolean crossDimensionTravelEnabled = false;
        /**
         * Opacity multiplier for the white flash shown each time the teleport animation switches zoom
         * stage. 0 disables the flash, 1 keeps the original intensity.
         */
        public double stepFlashIntensity = DEFAULT_STEP_FLASH_INTENSITY;

        public ZoomStage overworldZoomStage = new ZoomStage();
        public ZoomStage netherZoomStage = new ZoomStage();
        public ZoomStage endZoomStage = new ZoomStage();

        public ZoomTicks zoomStageTicks = new ZoomTicks();
        public Glide glide = new Glide();
        public Body body = new Body();
        public Sounds sounds = new Sounds();
        public Transitions transitions = new Transitions();
    }

    /**
     * Camera height above the player's feet at each zoom stage (1st / 2nd / 3rd).
     * Values are clamped to 8-512 and kept at least 1 block apart.
     */
    private static final class ZoomStage {
        public boolean linked = true;
        public double zoomOutStage1 = DEFAULT_STAGE_HEIGHTS[0];
        public double zoomOutStage2 = DEFAULT_STAGE_HEIGHTS[1];
        public double zoomOutStage3 = DEFAULT_STAGE_HEIGHTS[2];
        public double zoomInStage1 = DEFAULT_STAGE_HEIGHTS[0];
        public double zoomInStage2 = DEFAULT_STAGE_HEIGHTS[1];
        public double zoomInStage3 = DEFAULT_STAGE_HEIGHTS[2];
    }

    /** Tick length of each zoom stage (1st / 2nd / 3rd). */
    private static final class ZoomTicks {
        public int zoomOutStage1 = DEFAULT_STAGE_TICKS[0];
        public int zoomOutStage2 = DEFAULT_STAGE_TICKS[1];
        public int zoomOutStage3 = DEFAULT_STAGE_TICKS[2];
        public int zoomInStage1 = DEFAULT_STAGE_TICKS[0];
        public int zoomInStage2 = DEFAULT_STAGE_TICKS[1];
        public int zoomInStage3 = DEFAULT_STAGE_TICKS[2];
    }

    /** Extra upward glide applied between zoom stages. */
    private static final class Glide {
        public double zoomStageGlideHeight = DEFAULT_ZOOM_STAGE_GLIDE_HEIGHT;
        public int zoomStageGlideTicks = DEFAULT_ZOOM_STAGE_GLIDE_TICKS;
    }

    private static final class Body {
        /** Camera height above the player's feet during the body transition. */
        public double bodyCameraHeight = DEFAULT_BODY_CAMERA_HEIGHT;
        /** Upward glide at the end of the body transition. */
        public double bodyGlideHeight = DEFAULT_BODY_GLIDE_HEIGHT;
        public int bodyGlideTicks = DEFAULT_BODY_GLIDE_TICKS;
        public int localPlayerHideTicks = DEFAULT_LOCAL_PLAYER_HIDE_TICKS;
    }

    private static final class Sounds {
        /** Use the mod's custom camera and step sounds during the transition. */
        public boolean customSoundsEnabled = false;
        /** Volume multiplier applied to Minecraft's default teleport sounds. */
        public double minecraftSoundVolume = DEFAULT_MINECRAFT_SOUND_VOLUME;
        /** Volume multiplier applied to the mod's custom sounds. */
        public double customSoundVolume = DEFAULT_CUSTOM_SOUND_VOLUME;
    }

    private static final class Transitions {
        /** Play the transition when teleporting through a Warp Plate. */
        public boolean warpPlateTransitionsEnabled = true;
        /** Play the transition for teleports triggered by other mods. */
        public boolean externalTeleportTransitionsEnabled = true;
        /** Use a vanilla/Sodium chunk-mask fade as a fallback for chunk rendering. */
        public boolean fallbackChunkFadeEnabled = false;
    }
}
