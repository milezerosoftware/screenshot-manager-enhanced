# ADR: Replace `owo-lib` with a Lightweight Custom UI Library

- **Status:** Accepted
- **Date:** 2026-12-15
- **Decision Drivers:** Unmaintained upstream `owo-lib`, Minecraft `26.3` / `26.4` catch-up, Vulkan default renderer (`26.4+`), imminent `27.x` (`27.1+`) readiness, multi-loader portability (Fabric, Quilt, NeoForge, Forge), and elimination of Jar-in-Jar bloat and mixin collision surface.
- **License Baseline:** `Apache-2.0` (`LICENSE`)
- **Related Plan:** [lightweight-custom-ui-plan.md](lightweight-custom-ui-plan.md)

---

## 1. Context & Problem Statement

Screenshot Manager Enhanced (SME) currently depends on `io.wispforest:owo-lib` at compile time (`common/build.gradle`, `fabric/build.gradle`) and bundles it at runtime via Jar-in-Jar (`include`). Only **two** active source files import `io.wispforest.owo.*`:

- `common/src/client/java/.../client/gui/screen/GalleryScreen.java` (782 lines)
- `common/src/client/java/.../client/gui/screen/SingleImageScreen.java` (686 lines)

Despite this narrow UI footprint, bundling `owo-lib` imposes severe operational and architectural costs:

1. **Upstream Abandonment & Release Blocking:** With `owo-lib` unmaintained upstream, SME is blocked from shipping **Minecraft `26.3` ("Wilderness Bound")** and **Minecraft `26.4` ("Deep Freeze")**, and cannot ship Day-0/Week-1 on **Minecraft `27.x` (`27.1+`)**.
2. **Vulkan / RenderPearl / 26.4 Rendering Breakage:** Mojang moved `RenderPipeline` to `com.mojang.renderpearl.api.pipeline` in `26.3`, replaced `RenderPipelines` with `GuiPipeline.TEXTURED` and removed `DynamicTexture` / `TextureManager.register` in `26.4`, changed `Screen.extractRenderState` to a 1-arg signature in `26.4`, and made **Vulkan the default graphics backend** in `26.4`—breaking mixin- and OpenGL-coupled UI frameworks.
3. **Jar-in-Jar & Transitive Bloat:** `owo-lib-0.13.1+26.2.jar` accounts for ~2.16 MB of the ~2.3 MB mod JAR and transitively embeds 6 nested libraries (`endec`, `gson`, `jankson` x2, `kdl4j`, `netty`), plus `owo.mixins.json`, `owo.accesswidener`, and 11 `loom:injected_interfaces` onto vanilla classes (`GuiGraphicsExtractor`, `AbstractWidget`, `EditBox`, etc.).
4. **Multi-Loader Lock-In:** `owo-lib`'s Fabric-coupled internals, mixins, and access wideners block clean expansion to **Quilt**, **NeoForge**, and **Forge**.

---

## 2. Decision

**Adopt Path 3: Build a Lightweight, Purpose-Built Custom UI Library owned directly inside `common/`.**

Alternative Path 1 (adopting another third-party UI library) and Path 2 (forking `owo-lib`) are explicitly rejected: Path 1 reintroduces third-party release-lag and abandonment risk across `26.4` Vulkan / `27.x` and multi-loader targets, while Path 2 forces SME to maintain a large, mixin-heavy framework for a small set of gallery/viewer screens.

### Architectural Pillars

1. **Pure-Java Layout, Scroll, & Focus Core (`common/src/main/java/.../ui/`):**
   - Zero `net.minecraft.*`, `com.mojang.*`, or loader imports.
   - Strictly **Java 21 compatible** so `1.21.11` (Java 21) and `26.1.2`–`26.4` / `27.x` (Java 25+) compile identically.
   - 100% unit-testable via `./gradlew :common:test` without launching a Minecraft runtime, extending SME's existing pure-Java pattern (`GalleryNavigation`, `GalleryDirectoryScanner`, `ScreenshotMetadataFormatter`, `ConfigScreenLogic`).
2. **Thin Vanilla Client UI Framework (`common/src/client/java/.../client/gui/ui/`):**
   - Minimal retained-mode container/widget layer (`BaseUiScreen`, `UiNode`, `UiContainer`, `FlowContainer`, `GridContainer`, `StackContainer`, `ScrollContainer`, `UiButton`, `UiLabel`, `UiTexture`, `UiSurface`, `UiRenderContext`).
   - **Zero `owo-lib` imports**, **zero custom UI mixins or access wideners**, and **zero raw OpenGL calls**.
   - **Vulkan-safe by construction:** All rendering delegates through `UiRenderContext` to vanilla `GuiGraphics` (`1.21.11`) / `GuiGraphicsExtractor` (`26.1.2`–`26.4+`), exclusively using vanilla `enableScissor`/`disableScissor`, `RenderPipelines.GUI_TEXTURED` (`1.21.11`–`26.3`) / `GuiPipeline.TEXTURED` (`26.4+`), and explicit **opaque ARGB colors (`0xFF______`)**.
3. **Version-Isolated Render, Screen, & Texture Bridge (`common/src/client/java-<ui_version>/`):**
   - Encapsulates every Mojang version break (`Screen.render(GuiGraphics, ...)` vs `Screen.extractRenderState(GuiGraphicsExtractor, ...)` vs `26.4`'s 1-arg `Screen.extractRenderState(GuiGraphicsExtractor)`, `drawString` vs `text`, `RenderPipeline` / `GuiPipeline`, `Util.getPlatform().openPath` vs `Blaze3D.openPath`, and `DynamicTexture` vs `26.4`'s `TextureResources` / `ExternalTextureProvider`) inside `VersionedScreen`, `UiRenderBridge`, and `ScreenUtils` across `java-{21,26,26-2,26-3,26-4}`.
   - Shared UI code never imports `GuiGraphics`, `GuiGraphicsExtractor`, `RenderPipeline`, `GuiPipeline`, or `DynamicTexture`, and never calls `KeyEvent.scancode()`/`keycode()`.

---

## 3. Boundaries & Dispositions

### 3.1 Minecraft Version Cadence (`1.21.11`–`26.4` & `27.x` Readiness)

- **Active & Catch-Up Targets (all 5 verified with live Maven/Modrinth artifacts):**
  - Toolchain baseline: **Gradle `9.8.2`**, **Fabric Loom `1.19.7`** (`net.fabricmc.fabric-loom-remap` for obfuscated `1.21.11`, `net.fabricmc.fabric-loom` for `major >= 26`), **Fabric Loader `0.20.1`**.
  - Targets: `1.21.11` (`java-21`), `26.1.2` (`java-26`), `26.2` (`java-26-2`), `26.3` (`java-26-3`), `26.4` (`java-26-4`).
- **`27.x` Build-Trap Remediation:** Replace all hardcoded `startsWith("26.")` / `^26\.` checks with semantic major-version checks (`major >= 26`) in `settings.gradle` (L17, L38, L51), `build.gradle` (L166), and `.github/workflows/build.yml` (L49). Replace hardcoded `"compatibilityLevel": "JAVA_21"` in `common/src/client/resources/screenshot-manager-enhanced.client.mixins.json` with `"JAVA_${java_version}"` and configure `tasks.withType(ProcessResources)` expansion in both `common/build.gradle` and `fabric/build.gradle` so `processClientResources` expands properly under split source sets.
- **Lag Separation:** External third-party UI-library lag drops to **0 days**. In-house Mojang UI porting effort remains non-zero on major rendering refactors, but is bounded to ~150 LOC of per-version bridge code (`VersionedScreen`, `UiRenderBridge`, `ScreenUtils`) rather than an external framework.

### 3.2 Multi-Loader Portability (Fabric, Quilt, NeoForge, Forge)

- Removing `owo-lib` eliminates **all** UI-layer loader lock-in. The new pure-Java core and client UI widgets depend solely on Mojang official mappings and compile identically across **Fabric**, **Quilt**, **NeoForge**, and **Forge**.
- Remaining loader-specific boundaries are explicitly outside the gallery UI layer and remain isolated to:
  - Entrypoints & config path discovery (`ModInitializerImpl`, `ScreenshotManagerClient`, `ConfigManager` use of `FabricLoader`),
  - Mixin declarations (`GameMenuScreenMixin`, `ScreenshotRecorderMixin`),
  - Config screen registration (`ModMenuIntegration` on Fabric/Quilt; future `IConfigScreenFactory` on NeoForge / `ConfigScreenHandler.ConfigScreenFactory` on Forge).

### 3.3 YACL & ModMenu Co-Dependency Boundary

- `ModMenuIntegration.java` (267 lines) has **zero `owo-lib` imports** and remains on **YACL** (`dev.isxander.yacl3.*`, verified available through `3.9.12+26.4-fabric`) + **ModMenu** (`ModMenuApi`, verified through `22.0.0-rc.1`) + vanilla `ConfirmScreen`/`SystemToast`.
- YACL/ModMenu replacement is **out of scope** for this migration; decoupling gallery UI from `owo-lib` removes the primary release blocker and leaves YACL cleanly separated from gallery/viewer screens.

### 3.4 `common/src/client/java-legacy/` Disposition (`UI-6.2`)

- **Decision: Delete `common/src/client/java-legacy/`.**
- **Rationale:** `java-legacy/` contains pre-1.21.11 Yarn-mapped `GalleryScreen.java` and `SingleImageScreen.java` using legacy `owo-lib` (`Components`, `Containers`, `Component`). `settings.gradle` unconditionally throws a `GradleException` for any target below `1.21.11`, making `java-legacy/` dead, uncompiled code that pollutes `owo`/`wispforest` repository audits. Git history preserves these files permanently if ever needed.

---

## 4. Consequences

### Positive
- **Zero third-party UI release lag** across `26.3`, `26.4` (Vulkan), and `27.x`.
- **~90% mod JAR size reduction** (eliminating ~2.16 MB `owo-lib` JiJ + 6 transitive JARs).
- **Zero external UI mixins/access-wideners**, reducing cross-mod incompatibility risk.
- **High unit-test coverage** of layout, grid, stack, scroll, scissor-rect, and focus rules in `:common:test`.
- **Loader-neutral gallery UI** ready for Quilt, NeoForge, and Forge.

### Negative / Trade-Offs
- SME now owns maintenance of ~1,200–1,600 LOC of custom UI code (pure-Java core + thin client widgets + tiny per-version render bridges).
- Must maintain careful regression testing for scissor clipping, HiDPI scaling (`1x`–`4x`/Auto), scroll-wheel vs drag capture, tooltip z-ordering, `26.4` `TextureResources` lifecycle cleanup, and keyboard focus cycling across Minecraft updates.
