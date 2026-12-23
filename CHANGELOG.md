# Changelog

## [1.4.7] - 2026-12-23

### Fixed

- **Cierre al fallar la carga de otro mod**: si otro mod fallaba durante la carga, NeoForge no llegaba a cargar las configs y Teleport Animation cerraba el juego con `Cannot get config value before config is loaded`, sin dejar ver la pantalla de error de NeoForge. La config ya solo se lee con una transición en marcha.

## [1.4.6] - 2026-12-19

### Changed

- **Logs**: las trazas internas `TA ...` pasan de nivel INFO a DEBUG para no saturar `latest.log` ni los logs de servidor.

## [1.4.5] - 2026-10-30

### Changed

- **Variables de CurseForge**: `docs/curseforge/project_vars.md` pasa a `docs/curseforge/project.env` (formato env: `PROJECT_ID`, `GAME_VERSIONS`, `RELEASE_TYPE`, `RELATIONS`). La documentación genérica se centraliza en `codex-docs/reference/CURSEFORGE.md` y los scripts de subida y consulta leen el nuevo fichero.
- **Sin cambios en el mod**: solo documentación y tooling. Versión **exenta de subida a CurseForge** (no hay JAR nuevo que publicar); se versiona por ser un cambio de proceso importante.

## [1.4.4] - 2026-10-29

### Changed

- **Tokens de CurseForge**: el token de subida y la clave Core ya no se guardan en `docs/curseforge/project_vars.md`; se leen de las variables de entorno de usuario `API_MOD_UPLOAD_CURSEFORGE` y `API_MOD_GET_CURSEFORGE`. Los scripts de subida y consulta se han adaptado y la documentación se ha actualizado.
- **Sin cambios en el mod**: solo documentación y tooling. Versión **exenta de subida a CurseForge** (no hay JAR nuevo que publicar); se versiona por ser un cambio de proceso importante.

## [1.4.3]

### Changed

- NeoForge bumped 21.1.235 -> 21.1.259. New branch `minecraft/1.21.1/neoforge-21.1.259/production`.
  No content changes.

## [1.4.2] - 2026-10-15

### Changed

- **Compat Kinetic Waypoints independiente de su firma interna**: `KineticWaypointsTeleportMixin` pasa a `@Mixin(ServerPlayer.class)` sobre el `teleportTo(ServerLevel,double,double,double,float,float)` vanilla, y solo actúa si en la pila hay un frame de `com.victorio.createkineticwaypoints.`. Evita que un cambio de firma de su `PlayerTeleportHandler.teleport` (como el de 0.1.1 → 0.1.2) vuelva a romperlo en silencio. Verificado: `clean build` OK y el mixin se aplica a `ServerPlayer` con Create + Kinetic Waypoints 0.1.2 en servidor dedicado; el usuario probó antes 1.4.1 en cliente.
- Log de arranque `Create: Kinetic Waypoints detected` y línea `Kinetic Waypoints teleport intercepted` en cada viaje.

## [1.4.1] - 2026-10-15

### Fixed

- **Kinetic Waypoints 0.1.2 no animaba**: esa versión cambió la firma de `PlayerTeleportHandler.teleport` (ahora `Vec3, float, Vec3`) y el mixin solo cubría la de 0.1.1 (`BlockPos, float`); con `require = 0` fallaba en silencio. `KineticWaypointsTeleportMixin` lleva ahora un injector por firma y deja un log `Kinetic Waypoints teleport intercepted` al interceptar. Detectado probando en la instancia `adsddadsa`.

## [1.4.0] - 2026-10-14

### Added

- Compatibilidad opcional con Create: Kinetic Waypoints (0.1.0+): sus viajes pasan por la animación (`KineticWaypointsTeleportMixin`, solo se aplica si el mod está cargado).

### Changed

- Waystones pasa de dependencia obligatoria a opcional (`neoforge.mods.toml` y `relations` de CurseForge); Waystones y Kinetic Waypoints son opcionales por igual.
- Descripción de CurseForge, README y `mod_description` corregidos: la animación solo se dispara con teletransportes de Waystones/Kinetic Waypoints, no con `/tp`.

## [1.3.1]

### Fixed

- Dependencias obligatorias (Waystones) declaradas como `relations` en `docs/curseforge/project_vars.md`,
  para que el launcher de CurseForge las instale automáticamente. Sin cambios de juego.

## [1.3.0] - 2026-09-28

### Fixed

- **Destello entre etapas de la animación**: `requestTerrainVisibilityUpdate()` llamaba a `levelRenderer.allChanged()` en cada cambio de sección Y de la cámara (cada etapa del zoom) y reconstruía todo el terreno. Ahora solo hace la actualización ligera, como en 26.x.
- **Overlay pintado dos veces por frame**: `GuiMixin` y `GameRendererMixin` llamaban ambos a `TeleportStepEffectRenderer.render()`, doblando la opacidad del destello. `GuiMixin` queda vacío.
- **Temblor de cámara antes del viaje**: la espera cenital previa al viaje ya no aplica el shake del zoom, como en 26.x.
- **Spam de logs**: eliminados los `LOGGER.warn` de depuración (`TA tick`/`TA arrived`).
- **Sodium 0.6+ / Embeddium**: `SodiumCompat` buscaba el paquete antiguo `me.jellysquid`, así que la actualización ligera de terreno nunca se ejecutaba con Sodium actual. Ahora prueba `net.caffeinemc`, `me.jellysquid` y Embeddium, con la reflexión cacheada.

### Added

- **Opción `stepFlashIntensity`** (issue GitHub #2): intensidad del destello blanco en cada cambio de etapa del zoom, de 0.0 a 1.0 (por defecto 1.0; 0 lo desactiva). No afecta al fundido a negro del viaje ni al fundido del HUD.


## [1.2.2] - 2026-09-08

### Added

- **Spanish (`es_es`) locale**: full translation of all 30 keys (config screen, zoom-height stage
  labels, layout-editor controls). Taken from the Mystical Realms Translation & Fixes resource-pack
  QA pass so it ships with the mod. No code change.

## [1.2.1] - 2026-09-04
### Fixed

- **Server-side mixin log spam**: 13 client-only mixins (`CameraMixin`, `GameRendererMixin`, `GuiMixin`, `LevelRendererMixin`, `MinecraftMixin`, `MouseHandlerMixin`, `ClientPacketListenerMixin`, `EntityRendererMixin`, `FogRendererMixin`, `FrustumMixin`, `ScreenEffectRendererMixin`, `KeyboardInputMixin`, `CameraAccessor`) were registered in the common `"mixins"` array of `teleport_animation.mixins.json` instead of `"client"`. On a dedicated server, NeoForge's `RuntimeDistCleaner` blocked every attempt to load those vanilla client classes — harmless (`TeleportMixinPlugin` already prevented real application), but it logged 13 `ERROR` + 13 `WARN` lines on *every* server boot. Moved to the `"client"` array; no behaviour change on either side. Found via log analysis of the Mystical Realms Develop instance.

## [1.2.0] - 2026-09-03
### Changed

- **Native config system**: Replaced the hand-rolled `config/teleport_animation.properties` reader/writer with a native NeoForge `ModConfigSpec`, registered as `ModConfig.Type.CLIENT` in `TeleportAnimation`. `config/teleport_animation-client.toml` is now auto-generated on first launch and the mod is editable in Configured. Ported from the 26.2 branch's config backend. The public `TeleportConfig` API is unchanged, so all teleport/zoom/waystone behaviour is identical to 1.1.0.
- Sound settings (`customSoundsEnabled`, `minecraftSoundVolume`, `customSoundVolume`) now live in the `[sounds]` section of the generated TOML.

### Removed

- Orphaned config-GUI-layout persistence layer (`configLayout*` / `configWidget*` / `configText*`, ~490 lines) carried over from Grand Teleport — it had no callers on this branch.
- Legacy `.properties` migration (`grand_teleport.properties` / `gtalike_teleport.properties`). Old `.properties` values are not migrated to the new TOML.

### Internal

- `TeleportConfig.java` rebuilt against `ModConfigSpec` (940 → 452 lines). `TeleportAnimation` constructor now takes `(IEventBus, ModContainer)`. Config rewrite delegated to OpenCode (`mimo-v2.5`), verified by `./gradlew build` + caller grep.

## [1.1.0] - 2026-09-02
### Bug Fixes (ported from 26.2 fix line)

- **Server crash on external teleport**: Removed client-only config checks (`isEffectEnabled()`, `isWarpPlateTransitionsEnabled()`) from the server-side `shouldStartServerTransition()` path. The server now only validates player state and networking, preventing `IllegalStateException: Cannot get config value before config is loaded` when Waystones triggers teleport on external events.

- **Floor flicker during top-down travel**: Replaced full `invalidateLevelGeometry()` terrain rebuilds mid-flight with lightweight `SodiumCompat.scheduleTerrainUpdate()` calls. Added fade-to-black overlay during the travel phase (`getTravelBlackoutIntensity()`), arrival chunk hold (`updateArrivalChunkHold()`) to wait for destination chunks before descent, and refactored `travelFrame()` to use short camera drags at entry/exit instead of interpolating the full path.

- **Nearby-waystone slide + flicker elimination**: Added `travelToNearbyWaystone` detection for waystones within render distance. Nearby waystones now use a smooth horizontal `slideFrame()` at constant altitude instead of the full travel animation. Faster travel ticks (12-20) for nearby destinations. Suppressed HUD fade overlay during travel phase. Disabled zoom shake in the pre-travel hold phase to prevent Sodium terrain update conflicts.

- **Player falls through floor at destination**: Fixed arrival position to target the walk surface (`pos.getY() + 1.0`) instead of the raw block Y in `WaystonesTeleportHandler`, `WaystonesWarpPlateHandler`, and `TeleportClient`. Fixed `getFeetPos()` to return true feet position (`player.getY() - player.getEyeHeight()`) instead of eye Y, correcting a ~1.62-block bias in all distance/arrival/camera-sync calculations. Added `invokeWaystonesTeleport()` helper with error logging when all 4 Waystones API signatures fail.

- **Player spawns underground on long trips**: Added `readWaystonePos()` and `forceLoadDestinationChunks()` to `WaystonesTeleportHandler`. The destination waystone's chunk and 4 cardinal neighbours are now force-loaded at `ChunkStatus.FULL` before any reflection-based teleport call, ensuring real block data is available for Waystones' free-space check.

### Internal

- Version bumped to 1.1.0 to align with the 26.2 fix line.
