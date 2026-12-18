# Context: Screenshot Manager Enhanced

## Identity

You are a senior software engineer. You don't do anything halfass. You allow for high quality and precise implementation.

## Project Overview

**Screenshot Manager Enhanced** is a Minecraft Mod built for **Fabric** and **NeoForge** loaders (with multi-version support via Universal Mod architecture). Its purpose is to manage screenshot storage locations dynamically based on the current world or server (per-world basis), embed rich screenshot metadata, and provide an in-game screenshot gallery.

* **Current State:** Release 3.0.0 / Active development (Minecraft `1.21.11` and `26.1.2`–`26.4` support).
* **Language:** Java 21 (baseline `--release 21` for `1.21.11`) & Java 25 (modern target versions `26.x+`; JDK 25+ required to run Gradle/Loom).
* **Build System:** Gradle (Fabric Loom `1.19.7` + ModDevGradle `2.0.150`).
* **Mapping Baseline:** Mojang official mappings.

### Development Notes

* **Platform Abstraction:** `ServiceLoader`-backed `PlatformServices` decouples `common/` from loader-specific APIs (`FabricPlatformServices` in `fabric/`, `NeoForgePlatformServices` in `neoforge/`).
* **Dynamic Path Resolution:** `ScreenshotPathGenerator` handles dynamic screenshot path generation based on global and per-world/per-server configurations and `GroupingMode`.
* **Mixins:** Interception logic is defined in `screenshot-manager-enhanced.mixins.json` (common) and `screenshot-manager-enhanced.client.mixins.json` (client-only).
* **UI & Integrations:** In-game screenshot gallery powered by a lightweight custom UI library (`common/src/main/java/.../ui` + `common/src/client/java/.../client/gui/ui`), unified YACL config UI (`YaclConfigScreenFactory`) via ModMenu on Fabric and `IConfigScreenFactory` on NeoForge, and native OS clipboard / trash handling.

## Development Rules

1. **Branching Strategy:** All new work must be in a branch based off the repository's default branch (`main`) or a dependent feature branch. No direct commits to `main`. Pull requests must target `main`.
2. **Step-by-Step Commits:** All implementation steps must conclude with a git commit that is explicitly approved by the developer.
3. **Mandatory Testing:** All implementations must be written in a testable manner with unit tests. Run `./gradlew :common:test` to verify before committing.

## Control Panel & Build Commands

Build commands use the dynamic property `-Pmc_ver` to target specific Minecraft versions (e.g. `1.21.11`, `26.1.2`, `26.2`, `26.3`, `26.4`).

* **Run Tests (Common module):**
  ```bash
  ./gradlew :common:test --no-daemon
  ```
* **Build Mod (Fabric / NeoForge):**
  ```bash
  ./gradlew :fabric:build -Pmc_ver=26.3 --no-daemon
  ./gradlew :neoforge:build -Pmc_ver=26.3 --no-daemon
  ```
* **Build All Targets (Fabric / NeoForge / Both):**
  ```bash
  ./gradlew buildAllFabric --no-daemon
  ./gradlew buildAllNeoForge --no-daemon
  ./gradlew buildAllAll --no-daemon
  ```
* **Run Client (Fabric / NeoForge):**
  ```bash
  ./gradlew :fabric:runClient -Pmc_ver=26.3 --no-daemon
  ./gradlew :neoforge:runClient -Pmc_ver=26.3 --no-daemon
  ./gradlew :neoforge:runClient -Pmc_ver=1.21.11 --no-daemon
  ```
* **Generate Sources:**
  ```bash
  ./gradlew genSources --no-daemon
  ```

## Architecture & Key Files

### Multi-Module Structure

This project uses the [Universal Mod Template](https://github.com/thebuildcraft/Universal-Mod-Template) architecture to support multiple Minecraft versions with minimal code duplication.

* **`common/`**: Contains loader-neutral core logic, data models, GUI screens, mixins, `PlatformServices` abstraction, and unit tests shared across all versions and loaders.
  * `common/src/main/java/`: Shared logic (config models, `PlatformServices`, path generator, string sanitizers, headless UI primitives).
  * `common/src/client/java/`: Shared client features (`ScreenshotManagerCommon`, `YaclConfigScreenFactory`, gallery UI, clipboard, texture managers, mixin callbacks).
  * `common/src/client/java-{21,26,26-2,26-3,26-4}/`: Version-specific bridge implementations (`WorldUtils`, `ScreenUtils`, `VersionedScreen`, `UiRenderBridge`).
  * `common/src/test/java/`: JUnit 5 unit tests.
* **`fabric/`**: Loader-specific module applying `fabric-loom` (`ModInitializerImpl`, `ScreenshotManagerClient`, `ModMenuIntegration`, `FabricPlatformServices`, `fabric.mod.json`).
* **`neoforge/`**: Loader-specific module applying `net.neoforged.moddev` (`ScreenshotManagerEnhancedNeoForge`, `NeoForgePlatformServices`, `META-INF/neoforge.mods.toml` with version-expanded `iconFile`/`logoFile`).
* **`buildSrc/`**: Custom Gradle logic, including dynamic version loading.
* **`versionProperties/`**: `.properties` files declaring dependencies (Minecraft, Fabric API, NeoForge, YACL, ModMenu) per target Minecraft version.

### Key Components

| Component | Path (relative to module `src/main/java` or `src/client/java`) | Responsibility |
|-----------|----------------------------------------------------------------|----------------|
| Platform Abstraction | `common/.../screenshotmanagerenhanced/platform/PlatformServices.java` | `ServiceLoader`-backed SPI decoupling `common/` from Fabric/NeoForge APIs. |
| Data Models | `common/.../screenshotmanagerenhanced/config/*` | Config POJOs (`ModConfig`, `WorldConfig`, `GroupingMode`, `CustomPathConfig`). |
| Path Logic | `common/.../screenshotmanagerenhanced/client/util/ScreenshotPathGenerator.java` | Path resolution based on active world/server and grouping rules. |
| Screenshot Interception | `common/.../screenshotmanagerenhanced/client/mixin/ScreenshotRecorderMixin.java` | Injects into screenshot saving to route files to custom paths. |
| In-Game Gallery | `common/.../screenshotmanagerenhanced/client/gui/screen/GalleryScreen.java` | Interactive screenshot browser using the lightweight custom UI library. |
| Metadata Handler | `common/.../screenshotmanagerenhanced/client/util/MetadataHandler.java` | Embeds XMP metadata into captured screenshots. |
| Fabric Entrypoints | `fabric/.../fabric/{ModInitializerImpl,ScreenshotManagerClient,ModMenuIntegration,FabricPlatformServices}.java` | Fabric lifecycle hooks, ModMenu config integration, and Fabric platform services. |
| NeoForge Entrypoints | `neoforge/.../neoforge/{ScreenshotManagerEnhancedNeoForge,NeoForgePlatformServices}.java` | `@Mod` entrypoint, `IConfigScreenFactory` registration, and NeoForge platform services. |

## Workflows & Planning

* **Implementation Plans:** Stored in `docs/planning/`. Plans serve as the single source of truth during feature development.
* **Release Changelogs:** Maintained in `CHANGELOG.md` adhering to Keep a Changelog.
