# Implementation Plan & Locked Technical Contract: Lightweight Custom UI Library

- **Status:** Locked Contract (Final — incorporates verified bytecode audits across `1.21.11`, `26.1.2`, `26.2`, `26.3`, and `26.4`)
- **ADR:** [adr-replace-owo-lib.md](adr-replace-owo-lib.md)
- **Active Targets:** `1.21.11` (Java 21, Mojang mappings), `26.1.2` (Java 25, unobfuscated), `26.2` (Java 25, unobfuscated)
- **Catch-Up & Horizon:** `26.3` (Java 25, RenderPearl), `26.4` (Java 25, Vulkan default renderer, `GuiPipeline.TEXTURED`, `TextureResources`), and `27.x` readiness

---

## 1. Strict Ownership Matrix (Zero File Overlap)

| Role | Branch | Owned Files / Directories | Must NOT Touch |
|---|---|---|---|
| **Architect** | `feat/custom-ui-plan` | `docs/planning/adr-replace-owo-lib.md`, `docs/planning/lightweight-custom-ui-plan.md` | Java source, Gradle, `versionProperties/` |
| **UI Core (`ui-core`)** | `feat/custom-ui-core` | `common/src/main/java/.../ui/**`, `common/src/client/java/.../client/gui/ui/**` (shared classes + `UiRenderContext.java`), `common/src/test/java/.../ui/**` | `GalleryScreen.java`, `SingleImageScreen.java`, `ScreenshotTextureManager.java`, `java-{21,26,26-2,26-3,26-4}/`, Gradle, `versionProperties/`, `docs/planning/` |
| **Build & Platform (`build-platform`)** | `feat/custom-ui-build` | `settings.gradle`, `build.gradle`, `common/build.gradle`, `fabric/build.gradle`, `gradle/wrapper/*`, `versionProperties/*.properties`, `common/src/client/resources/screenshot-manager-enhanced.client.mixins.json`, `.github/workflows/build.yml`, `RELEASE.md`, `AGENTS.md`, `common/src/client/java-{21,26,26-2,26-3,26-4}/**` | `GalleryScreen.java`, `SingleImageScreen.java`, `ScreenshotTextureManager.java`, `common/src/main/java/.../ui/**`, `common/src/client/java/.../client/gui/ui/**`, `docs/planning/` |
| **Screen Migrator (`screen-migrator`)** | `feat/custom-ui-screens` | `common/src/client/java/.../client/gui/screen/GalleryScreen.java`, `SingleImageScreen.java`, `common/src/client/java/.../client/render/ScreenshotTextureManager.java`, deletion of `common/src/client/java-legacy/`, screen-level tests in `common/src/test/java/.../client/gui/**` | `common/src/main/java/.../ui/**`, `common/src/client/java/.../client/gui/ui/**`, `java-{21,26,26-2,26-3,26-4}/`, Gradle, `versionProperties/`, `docs/planning/` |

---

## 2. Hard Cross-Version & Graphics Invariants

All authors MUST obey these non-negotiable rules verified from `1.21.11`, `26.1.2`, `26.2`, `26.3`, and `26.4` bytecode:

1. **Java 21 Source Compatibility:** Every file under `common/src/main/java/` and `common/src/client/java/` MUST compile under `--release 21` (`1.21.11`). Do not use Java 22–25-only syntax.
2. **Zero `owo-lib` References:** No `io.wispforest.*`, `owo-lib`, or Wispforest Maven references anywhere in active source, Gradle files, or active `versionProperties/*.properties`.
3. **Zero Raw OpenGL / Vulkan Safety (`26.4+` & `27.x`):** No `GL11`, `GlStateManager`, or `RenderSystem` scissor/blend/state calls. Clipping uses ONLY vanilla `enableScissor`/`disableScissor` via `UiRenderContext`. Textures render ONLY through vanilla `RenderPipelines.GUI_TEXTURED` (`1.21.11`–`26.3`) / `GuiPipeline.TEXTURED` (`26.4`) via `UiRenderContext.drawTexture`.
4. **Explicit Opaque ARGB Colors (`0xFF______`):** Every text, border, and solid-fill color MUST include explicit alpha (e.g., `0xFFFFFFFF`, `0xFFA0A0A0`, `0xFFFFD700`, `0xFF404040`, `0xFF3A3A3A`). `UiRenderBridge` also guards text drawing (`(color & 0xFF000000) == 0 ? (color | 0xFF000000) : color`) so legacy 24-bit RGB values never render transparent on `26.x+`.
5. **No `GuiGraphics`, `GuiGraphicsExtractor`, `RenderPipeline`, `GuiPipeline`, or `DynamicTexture` in Shared Code:**
   - `1.21.11`: `Screen.render(GuiGraphics, int, int, float)` + `GuiGraphics.drawString` + `RenderPipelines.GUI_TEXTURED` (`blaze3d`).
   - `26.1.2` / `26.2`: `Screen.extractRenderState(GuiGraphicsExtractor, int, int, float)` + `GuiGraphicsExtractor.text` + `RenderPipelines.GUI_TEXTURED` (`blaze3d`).
   - `26.3`: `Screen.extractRenderState(GuiGraphicsExtractor, int, int, float)` + `RenderPipelines.GUI_TEXTURED` (`com.mojang.renderpearl.api.pipeline.RenderPipeline`).
   - `26.4`: **`Screen.extractRenderState(GuiGraphicsExtractor)` (1-arg!)** where mouse/dt come from `graphics.mouseX()`, `graphics.mouseY()`, `graphics.partialTicks()`; `RenderPipelines` removed -> **`net.minecraft.client.gui.GuiPipeline.TEXTURED`**; `DynamicTexture` & `TextureManager.register` removed -> **`TextureResources.from2dImage` + `ExternalTextureProvider`**.
   - Therefore, shared client code uses ONLY `UiRenderContext`, extends `VersionedScreen`, opens OS paths via `ScreenUtils.openPath(Path)`, and registers/releases dynamic textures via `ScreenUtils.registerDynamicTexture(Identifier, NativeImage)` / `ScreenUtils.releaseDynamicTexture(Identifier)`.
6. **Safe Shared Input Accessors (`1.21.11`–`26.4`):**
   - `GuiEventListener` signatures (`mouseClicked(MouseButtonEvent, boolean)`, `mouseReleased(MouseButtonEvent)`, `mouseDragged(MouseButtonEvent, double, double)`, `mouseScrolled(double, double, double, double)`, `keyPressed(KeyEvent)`, `keyReleased(KeyEvent)`, `charTyped(CharacterEvent)`) are identical across all 5 targets.
   - Use ONLY `KeyEvent.key()`/`input()`/`modifiers()` (+ `InputWithModifiers` helpers `hasShiftDown()`, `hasControlDown()`, `hasAltDown()`, `isLeft()`, `isRight()`, `isUp()`, `isDown()`), `MouseButtonEvent.x()`/`y()`/`button()`/`modifiers()`, `CharacterEvent.codepoint()`/`codepointAsString()`. **NEVER** call `KeyEvent.scancode()`/`keycode()` or `CharacterEvent.modifiers()`.

---

## 3. Locked Contract: Pure-Java UI Core (`common/src/main/java`)

**Package:** `com.milezerosoftware.mc.screenshotmanagerenhanced.ui`  
**Owner:** `@ui-core`  
**Rule:** ZERO `net.minecraft.*`, ZERO `com.mojang.*`, ZERO `net.fabricmc.*` imports.

### 3.1 Value Types & Enums

```java
// Sizing.java
public record Sizing(Method method, int value) {
    public enum Method { FIXED, FILL, CONTENT }
    public static Sizing fixed(int pixels);        // clamped >= 0
    public static Sizing fill(int percent);        // clamped 0..100
    public static Sizing fill();                   // fill(100)
    public static Sizing content();                // content(0)
    public static Sizing content(int padding);     // clamped >= 0
    public boolean isFixed();
    public boolean isFill();
    public boolean isContent();
}

// Insets.java
public record Insets(int top, int bottom, int left, int right) {
    public static final Insets NONE = new Insets(0, 0, 0, 0);
    public static Insets of(int all);
    public static Insets of(int vertical, int horizontal);
    public static Insets of(int top, int bottom, int left, int right);
    public static Insets top(int px);
    public static Insets bottom(int px);
    public static Insets left(int px);
    public static Insets right(int px);
    public static Insets horizontal(int px);
    public static Insets vertical(int px);
    public Insets withTop(int px);
    public Insets withBottom(int px);
    public Insets withLeft(int px);
    public Insets withRight(int px);
    public int horizontal(); // left + right
    public int vertical();   // top + bottom
}

// HorizontalAlignment.java
public enum HorizontalAlignment { LEFT, CENTER, RIGHT }

// VerticalAlignment.java
public enum VerticalAlignment { TOP, CENTER, BOTTOM }

// Positioning.java
public record Positioning(Type type, int x, int y) {
    public enum Type { LAYOUT, RELATIVE, ABSOLUTE }
    public static Positioning layout();
    public static Positioning relative(int xPercent, int yPercent);
    public static Positioning absolute(int x, int y);
    public boolean isLayout();
    public boolean isRelative();
    public boolean isAbsolute();
}

// Rect.java
public record Rect(int x, int y, int width, int height) {
    public int right();  // x + width
    public int bottom(); // y + height
    public boolean isEmpty(); // width <= 0 || height <= 0
    public boolean contains(double px, double py); // px >= x && px < right() && py >= y && py < bottom()
    public Rect intersect(Rect other); // returns non-negative width/height clipped intersection
}

// FocusSource.java
public enum FocusSource { KEYBOARD_CYCLE, MOUSE_CLICK, PROGRAMMATIC }
```

### 3.2 `ScrollMath.java`

```java
public final class ScrollMath {
    public static final int SCROLLBAR_WIDTH = 6;
    public static final int MIN_THUMB_HEIGHT = 20;
    public static final double DEFAULT_SCROLL_STEP = 18.0;

    public record ThumbMetrics(
            int trackX, int trackY, int trackWidth, int trackHeight,
            int thumbY, int thumbHeight) {}

    public static int computeMaxScroll(int contentHeight, int viewportHeight);
    public static double clampOffset(double offset, int maxScroll);
    public static double progressToOffset(double progress, int maxScroll);
    public static double offsetToProgress(double offset, int maxScroll);
    public static double applyWheelDelta(double currentOffset, double wheelY, double stepPixels, int maxScroll);
    public static ThumbMetrics computeThumb(Rect viewport, int contentHeight, double scrollOffset);
    public static double dragDeltaToOffset(double startOffset, double deltaY, int trackHeight, int thumbHeight, int maxScroll);
}
```

### 3.3 `LayoutEngine.java`

```java
public final class LayoutEngine {
    public record Size(int width, int height) {}

    public interface LayoutNode {
        Sizing horizontalSizing();
        Sizing verticalSizing();
        Insets margins();
        Insets padding();
        Positioning positioning();
        Size measureIntrinsic(int availableWidth, int availableHeight); // border-box excl. margins, incl. padding
        Rect bounds();
        void setBounds(Rect bounds);
        void layoutChildren(Rect contentBox);
    }

    /**
     * FIXED   -> sizing.value()
     * FILL    -> max(0, round(availableInner * (pct / 100.0)) - marginSpan)
     * CONTENT -> max(0, intrinsicSize + sizing.value() * 2)
     */
    public static int resolveAxisSize(Sizing sizing, int availableInner, int intrinsicSize, int marginSpan);

    public static int alignOffset(int availableSpan, int childFullSpan, HorizontalAlignment align);
    public static int alignOffset(int availableSpan, int childFullSpan, VerticalAlignment align);

    /**
     * Places a child via percentage relative positioning:
     * x = innerBox.x() + margins.left() + round((innerBox.width() - (childW + margins.horizontal())) * (xPct / 100.0))
     * y = innerBox.y() + margins.top()  + round((innerBox.height() - (childH + margins.vertical())) * (yPct / 100.0))
     */
    public static Rect placeRelative(Rect innerBox, int childW, int childH, Insets childMargins, int xPct, int yPct);

    // Flow: RELATIVE & ABSOLUTE children are EXCLUDED from linear accumulation and positioned independently against innerBox.
    public static Size measureVerticalFlow(List<? extends LayoutNode> children, int availableWidth, int availableHeight, int gap, Insets padding);
    public static void layoutVerticalFlow(Rect innerBox, List<? extends LayoutNode> children, int gap, HorizontalAlignment hAlign, VerticalAlignment vAlign);

    public static Size measureHorizontalFlow(List<? extends LayoutNode> children, int availableWidth, int availableHeight, int gap, Insets padding);
    public static void layoutHorizontalFlow(Rect innerBox, List<? extends LayoutNode> children, int gap, HorizontalAlignment hAlign, VerticalAlignment vAlign);

    // Grid: computes per-column max full width and per-row max full height; aligns whole grid in innerBox via hAlign/vAlign.
    public static Size measureGrid(LayoutNode[][] cells, int rows, int columns, int availableWidth, int availableHeight, Insets padding);
    public static void layoutGrid(Rect innerBox, LayoutNode[][] cells, int rows, int columns, HorizontalAlignment hAlign, VerticalAlignment vAlign);

    // Stack: each child laid out independently against innerBox (LAYOUT uses hAlign/vAlign, RELATIVE uses placeRelative, ABSOLUTE uses innerBox origin + offset).
    public static Size measureStack(List<? extends LayoutNode> children, int availableWidth, int availableHeight, Insets padding);
    public static void layoutStack(Rect innerBox, List<? extends LayoutNode> children, HorizontalAlignment hAlign, VerticalAlignment vAlign);
}
```

### 3.4 `FocusController.java`

```java
public final class FocusController<T extends FocusController.FocusableNode> {
    public interface FocusableNode {
        boolean isAttachedToRoot();
        boolean isActive();
        boolean canFocus(FocusSource source);
        default boolean isGreedyInput() { return false; }
    }

    public T focused();
    public FocusSource lastFocusSource();
    public void focus(T node, FocusSource source); // null clears both focused and lastFocusSource
    public void clearFocus();
    public boolean clearDismountedFocus(); // clears if focused != null && (!focused.isAttachedToRoot() || !focused.isActive())
    public T cycleFocus(List<T> orderedCandidates, boolean reverse); // filters by isAttachedToRoot && isActive && canFocus(KEYBOARD_CYCLE)
    public boolean isFocusedGreedy(); // focused != null && focused.isAttachedToRoot() && focused.isGreedyInput()
}
```

---

## 4. Locked Contract: Version-Specific Bridge (`common/src/client/java-<ui_version>/`)

**Owner:** `@build-platform`  
**Source Sets:** `java-21` (`1.21.11`), `java-26` (`26.1.2`), `java-26-2` (`26.2`), `java-26-3` (`26.3`), `java-26-4` (`26.4`).

### 4.1 Shared Bridge Interface (`common/src/client/java/.../client/gui/ui/UiRenderContext.java` — Owned by `@ui-core`)

```java
package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

public interface UiRenderContext {
    void fill(int x1, int y1, int x2, int y2, int argbColor);
    void fillGradient(int x1, int y1, int x2, int y2, int topArgbColor, int bottomArgbColor);

    default void drawOutline(int x, int y, int width, int height, int argbColor) {
        if (width <= 0 || height <= 0) return;
        fill(x, y, x + width, y + 1, argbColor);
        fill(x, y + height - 1, x + width, y + height, argbColor);
        fill(x, y, x + 1, y + height, argbColor);
        fill(x + width - 1, y, x + width, y + height, argbColor);
    }

    void enableScissor(int x1, int y1, int x2, int y2);
    void disableScissor();

    /**
     * Draws texture region (u, v, regionWidth, regionHeight) from a (textureWidth x textureHeight)
     * texture scaled into destination rect (x, y, width, height) using the vanilla GUI textured pipeline.
     * Zero raw OpenGL calls (Vulkan-safe on 26.4+).
     */
    void drawTexture(Identifier texture, int x, int y, int width, int height,
                     float u, float v, int regionWidth, int regionHeight,
                     int textureWidth, int textureHeight);

    /**
     * Draws vanilla nine-slice button sprite (widget/button, widget/button_disabled, widget/button_highlighted).
     */
    void drawButtonSprite(int x, int y, int width, int height, boolean active, boolean highlighted);

    void drawText(Font font, Component text, int x, int y, int argbColor, boolean shadow);
    void drawFormattedText(Font font, FormattedCharSequence line, int x, int y, int argbColor, boolean shadow);
    void setTooltip(Font font, Component tooltip, int mouseX, int mouseY);
    void requestHandCursor();
}
```

### 4.2 Per-Version `VersionedScreen.java` & `UiRenderBridge.java` (`java-<ui_version>/.../client/gui/ui/`)

```java
// VersionedScreen.java (exact same public/protected signature in ALL 5 java-<ui_version> folders)
package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class VersionedScreen extends Screen {
    protected VersionedScreen(Component title) {
        super(title);
    }

    protected abstract void renderUi(UiRenderContext ctx, int mouseX, int mouseY, float partialTick);
}
```

| Bridge Folder | MC Version | `VersionedScreen` Overrides | `UiRenderBridge.wrap(...)` Specifics |
|---|---|---|---|
| `java-21` | `1.21.11` | `render(GuiGraphics, int, int, float)` -> `renderUi(UiRenderBridge.wrap(g), mouseX, mouseY, dt)`; `renderBackground(GuiGraphics, int, int, float)` no-op | `g.drawString(...)`, `RenderPipelines.GUI_TEXTURED` (`blit` / `blitSprite`), `g.setTooltipForNextFrame(font, tooltip, x, y)`, `g.requestCursor(CursorTypes.POINTING_HAND)` |
| `java-26` | `26.1.2` | `extractRenderState(GuiGraphicsExtractor, int, int, float)` -> `renderUi(...)`; `extractBackground(GuiGraphicsExtractor, int, int, float)` no-op | `g.text(...)`, `RenderPipelines.GUI_TEXTURED` (inline, no `RenderPipeline` import), `g.setTooltipForNextFrame(...)`, `g.requestCursor(CursorTypes.POINTING_HAND)` |
| `java-26-2` | `26.2` | Same 4-arg `extractRenderState` / `extractBackground` no-op | Same as `java-26` |
| `java-26-3` | `26.3` | Same 4-arg `extractRenderState` / `extractBackground` no-op | Same as `java-26` (resolves `RenderPipelines.GUI_TEXTURED` against RenderPearl at compile time) |
| `java-26-4` | `26.4` | **1-arg** `extractRenderState(GuiGraphicsExtractor g)` -> `renderUi(UiRenderBridge.wrap(g), g.mouseX(), g.mouseY(), g.partialTicks())`; **1-arg** `extractBackground(GuiGraphicsExtractor)` no-op | `g.text(...)`, **`GuiPipeline.TEXTURED`** (`blit` / `blitSprite`), `g.setTooltipForNextFrame(...)`, `g.requestCursor(CursorTypes.POINTING_HAND)` |

- All 5 `UiRenderBridge` implementations MUST guard text color with `ensureOpaqueArgb(int color)`: `return (color & 0xFF000000) == 0 ? (color | 0xFF000000) : color;`.
- All 5 `UiRenderBridge` implementations use vanilla `WidgetSprites(Identifier.withDefaultNamespace("widget/button"), Identifier.withDefaultNamespace("widget/button_disabled"), Identifier.withDefaultNamespace("widget/button_highlighted"))`.

### 4.3 Extended `ScreenUtils.java` (`java-<ui_version>/.../client/util/ScreenUtils.java`)

Keep all 5 existing static methods AND add 3 cross-version bridge methods across all 5 `java-<ui_version>` folders:

```java
public class ScreenUtils {
    // Existing (unchanged):
    public static void setScreen(Screen screen);
    public static void setScreen(Minecraft client, Screen screen);
    public static Screen getCurrentScreen();
    public static ToastManager getToastManager();
    public static void setClipboard(String text);

    // NEW — required for 26.3+ & 26.4 Vulkan compatibility:
    public static void openPath(Path path);
    public static boolean registerDynamicTexture(Identifier id, NativeImage image);
    public static void releaseDynamicTexture(Identifier id);
}
```

- **`openPath(Path path)`:**
  - `java-21`, `java-26`, `java-26-2`: `Util.getPlatform().openPath(path);`
  - `java-26-3`, `java-26-4`: `Blaze3D.openPath(path);`
- **`registerDynamicTexture(Identifier id, NativeImage image)` & `releaseDynamicTexture(Identifier id)`:**
  - **Ownership / Lifecycle Contract:** On return `true`, `ScreenUtils` takes ownership of `image` (either owned by `DynamicTexture` on `1.21.11`–`26.3`, or uploaded to `TextureResources` and closed immediately on `26.4`). On return `false`, the caller (`ScreenshotTextureManager`) closes `image` quietly.
  - `java-21`, `java-26`, `java-26-2`, `java-26-3`: creates `new DynamicTexture(() -> "dynamic_" + id.getPath(), image)` and calls `mc.getTextureManager().register(id, texture)`. `releaseDynamicTexture(id)` calls `mc.getTextureManager().release(id)`.
  - `java-26-4`: creates `TextureResources resources = TextureResources.from2dImage(() -> "dynamic_" + id.getPath(), image)`, registers via `mc.getTextureManager().registerProvider(id, new ExternalTextureProvider(resources))`, stores `resources` in a synchronized map keyed by `id` (closing any replaced previous `TextureResources` for `id`), and closes `image` after upload. `releaseDynamicTexture(id)` removes and closes the stored `TextureResources` and calls `mc.getTextureManager().release(id)`.

---

## 5. Locked Contract: Thin Vanilla Client UI Framework (`common/src/client/java`)

**Package:** `com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui`  
**Owner:** `@ui-core`

### 5.1 `UiSurface.java`

```java
@FunctionalInterface
public interface UiSurface {
    void draw(UiRenderContext ctx, UiNode node);

    UiSurface NONE = (ctx, node) -> {};
    UiSurface VANILLA_TRANSLUCENT = (ctx, node) -> ctx.fillGradient(
            node.x(), node.y(), node.x() + node.width(), node.y() + node.height(),
            0xC0101010, 0xD0101010);

    static UiSurface flat(int argbColor);
    static UiSurface outline(int argbColor);

    default UiSurface and(UiSurface next) {
        return (ctx, node) -> {
            this.draw(ctx, node);
            next.draw(ctx, node);
        };
    }
}
```

### 5.2 `UiNode.java`

Implements `LayoutEngine.LayoutNode` and `FocusController.FocusableNode`.

- **Identity & Hierarchy:** `id(String)`, `String id()`, `UiContainer parent()`, `boolean hasParent()`, `UiNode root()`, `boolean isAttachedToRoot()`, `FocusController<UiNode> focusController()`, `protected void markLayoutDirty()`.
- **Sizing & Box Model:** `sizing(Sizing both)`, `sizing(Sizing horizontal, Sizing vertical)`, `margins(Insets)`, `padding(Insets)`, `positioning(Positioning)`, `surface(UiSurface)`, `tooltip(Component)`, `Component tooltip()`, `handCursor(boolean)`, `boolean isHandCursor()`, `blocksPointer(boolean)`, `boolean blocksPointer()`.
- **Geometry:** `Rect bounds()`, `int x()`, `int y()`, `int width()`, `int height()`, `Rect innerBox()`, `boolean containsPoint(double x, double y)`.
- **State & Events:** `boolean isActive()`, `setActive(boolean)`, `boolean isHovered()`, `boolean isFocused()`, `onMouseEnter(Runnable)`, `onMouseLeave(Runnable)`, `boolean canFocus(FocusSource)`, `boolean isGreedyInput()`.
- **Dispatch:** `render(UiRenderContext ctx, int mouseX, int mouseY, float partialTick, Rect clipRect)`, `updateHover(double mouseX, double mouseY, Rect clipRect)`, `onMouseDown(double mouseX, double mouseY, int button, Rect clipRect)`, `onMouseUp(double mouseX, double mouseY, int button)`, `onMouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY)`, `onMouseScroll(double mouseX, double mouseY, double scrollX, double scrollY, Rect clipRect)`, `onKeyPressed(int keyCode, int modifiers)`, `UiNode findHoveredTooltipNode(double mouseX, double mouseY, Rect clipRect)`, `boolean wantsHandCursor(double mouseX, double mouseY, Rect clipRect)`, `void collectFocusable(List<UiNode> out)`.
- **Mutation Invariant:** Every sizing/margin/padding/positioning/child/text/message mutation MUST invoke `markLayoutDirty()` so bounds re-resolve before the next draw and before deferred scroll-into-view runs.

### 5.3 Containers (`UiContainer`, `FlowContainer`, `GridContainer`, `StackContainer`, `ScrollContainer`)

- **`UiContainer`** (abstract subclass of `UiNode`):
  - `@FunctionalInterface public interface MouseScrollListener { boolean onScroll(double mouseX, double mouseY, double scrollY); }`
  - `@FunctionalInterface public interface MouseDownListener { boolean onMouseDown(double mouseX, double mouseY, int button); }`
  - `List<UiNode> children()`, `void clearChildren()` (detaches all `child.parent = null` & calls `markLayoutDirty()`), `<T extends UiNode> T childById(Class<T> type, String id)`, `onMouseScrollListener(MouseScrollListener)`, `onMouseDownListener(MouseDownListener)`.
- **`FlowContainer`** (extends `UiContainer`):
  - `FlowContainer.vertical(Sizing h, Sizing v)`, `FlowContainer.horizontal(Sizing h, Sizing v)`
  - Fluent covariant overrides: `child(UiNode)`, `gap(int)`, `horizontalAlignment(HorizontalAlignment)`, `verticalAlignment(VerticalAlignment)`, `id(String)`, `sizing(...)`, `margins(Insets)`, `padding(Insets)`, `positioning(Positioning)`, `surface(UiSurface)`, `blocksPointer(boolean)`, `onMouseScrollListener(...)`, `onMouseDownListener(...)`.
- **`GridContainer`** (extends `UiContainer`):
  - `GridContainer.of(Sizing h, Sizing v, int rows, int columns)`
  - `GridContainer child(UiNode cell, int row, int col)`, `horizontalAlignment(HorizontalAlignment)`, `verticalAlignment(VerticalAlignment)`, `id(String)`, `sizing(...)`, `margins(Insets)`, `padding(Insets)`.
- **`StackContainer`** (extends `UiContainer`):
  - `StackContainer.of(Sizing h, Sizing v)`
  - `StackContainer child(UiNode)`, `horizontalAlignment(HorizontalAlignment)`, `verticalAlignment(VerticalAlignment)`, `id(String)`, `sizing(...)`, `margins(Insets)`, `padding(Insets)`, `positioning(Positioning)`, `surface(UiSurface)`.
  - **Z-Order Dispatch:** Renders bottom-to-top (`0..n-1`); dispatches mouse/scroll/hover/tooltip **top-to-bottom (`n-1..0`)**. If a higher child handles the event OR has `blocksPointer() == true` and contains `(mouseX, mouseY)` within `clipRect`, lower siblings are blocked (required for `SingleImageScreen`'s narrow overlay `inspectorCard`).
- **`ScrollContainer`** (extends `UiContainer`):
  - `ScrollContainer.vertical(Sizing h, Sizing v, UiNode content)`
  - `UiNode content()`, `double scrollOffset()`, `int viewportHeight()`, `int maxScroll()`, `void scrollTo(double progress)`, `void scrollToOffset(double offset)`, `id(String)`, `sizing(...)`, `margins(Insets)`, `padding(Insets)`, `onMouseDownListener(...)`, `onMouseScrollListener(...)`.
  - **Layout Contract:** Places `content` at `y = innerBox().y() + content.margins().top() - (int) Math.round(scrollOffset)` so `cell.y() - content.y()` is always content-relative and `(scroll.y() + scrollPadding.top() + contentMargins.top()) - content.y()` equals current scroll offset.
  - **Clipping Contract:** Computes `Rect childClip = clipRect.intersect(innerBox())`. Wraps `content.render(...)` in `ctx.enableScissor(childClip.x(), childClip.y(), childClip.right(), childClip.bottom())` / `ctx.disableScissor()`, and passes `childClip` to all child hover, hit-test, scroll, and tooltip queries so scrolled-out items never intercept clicks or tooltips.
  - **Scrollbar & Input:** Draws 6px track (`0x44000000`) + thumb (`0xAAFFFFFF` / `0xDDFFFFFF` on hover/drag) on the right edge when `maxScroll() > 0`. Mouse wheel and scrollbar drag update `scrollOffset` via `ScrollMath` and fire container `onMouseScrollListener` / `onMouseDownListener` so `GalleryScreen` clears `keyboardScrollTarget`.

### 5.4 Leaf Widgets (`UiLabel`, `UiButton`, `UiTexture`)

- **`UiLabel`** (extends `UiNode`):
  - `UiLabel.of(Component text)`
  - Fluent methods: `text(Component)` (marks dirty), `Component text()`, `maxWidth(int)` (marks dirty; uses `Font.split`), `horizontalTextAlignment(HorizontalAlignment)`, `color(int argbColor)` (default `0xFFFFFFFF`), `shadow(boolean)` (default `true`), plus covariant `id`, `sizing`, `margins`, `padding`, `tooltip`.
- **`UiButton`** (extends `UiNode`):
  - `@FunctionalInterface public interface PressAction { void onPress(UiButton button); }`
  - `@FunctionalInterface public interface ButtonRenderer { void render(UiRenderContext ctx, UiButton button, float partialTick); }`
  - Constructors/Factory: `public UiButton(Component message, PressAction onPress)`, `UiButton.of(Component message, PressAction onPress)`
  - Default sizing: `(Sizing.content(), Sizing.fixed(20))` with intrinsic width `font.width(message) + 12` (so `grid-toggle` auto-sizes cleanly without explicit `.sizing(...)`).
  - Fluent methods: `setMessage(Component)` (marks dirty), `Component message()`, `active(boolean)` / `setActive(boolean)`, `renderer(ButtonRenderer)`, `focusFilter(Predicate<FocusSource>)` (default `source -> isActive()`), `press()` (plays `SoundEvents.UI_BUTTON_CLICK` & runs `onPress`), plus covariant `id`, `sizing`, `margins`, `padding`, `positioning`, `tooltip`, `handCursor`, `onMouseEnter`, `onMouseLeave`.
  - Default `canFocus(FocusSource)` delegates to `focusFilter` (also overridable in subclasses).
  - Default renderer draws vanilla sprite via `ctx.drawButtonSprite(...)` and centered text with `0xFFFFFFFF` (active) / `0xFFA0A0A0` (disabled).
- **`UiTexture`** (extends `UiNode`):
  - `UiTexture.of(Identifier textureId, int u, int v, int regionWidth, int regionHeight, int textureWidth, int textureHeight)`
  - `UiTexture.full(Identifier textureId, int textureWidth, int textureHeight)`
  - Default sizing: `Sizing.fixed(regionWidth), Sizing.fixed(regionHeight)`. Covariant `sizing`, `margins`, `id`.

### 5.5 `BaseUiScreen.java` (extends `VersionedScreen`)

```java
public abstract class BaseUiScreen extends VersionedScreen {
    protected FlowContainer uiRoot; // null before init() and after removed()
    protected FocusController<UiNode> focusController;

    protected BaseUiScreen();
    protected BaseUiScreen(Component title);

    protected abstract void buildUi(FlowContainer root);
    protected void onPostLayoutFrame() {} // Optional hook invoked after ensureLayout() and before draw

    protected final boolean isUiMounted(); // uiRoot != null
    protected final FlowContainer root();
    protected final FocusController<UiNode> focusController();
    protected final void addPreRenderHook(Runnable hook);
    protected final void markLayoutDirty();
    protected final void ensureLayout();
    protected final void rebuildUi(); // clears focus, clears preRenderHooks, resets uiRoot children, calls buildUi(uiRoot), ensureLayout()
}
```

- **Frame Order inside `renderUi(UiRenderContext ctx, int mouseX, int mouseY, float partialTick)`:**
  1. Guard `if (uiRoot == null) return;`
  2. Run `preRenderHooks` (e.g., `ScreenshotTextureManager.drainPendingUploads(...)`)
  3. Call `ensureLayout()` (recomputes bounds if dirty or screen resized)
  4. Call `onPostLayoutFrame()` (e.g., `GalleryScreen.tryScrollSelectedIntoView()`), followed by `ensureLayout()` if layout was dirtied
  5. `uiRoot.updateHover(mouseX, mouseY, screenClip)`
  6. `uiRoot.render(ctx, mouseX, mouseY, partialTick, screenClip)`
  7. Resolve topmost hovered tooltip (`uiRoot.findHoveredTooltipNode(...)`) -> `ctx.setTooltip(this.font, tooltip, mouseX, mouseY)`
  8. If `uiRoot.wantsHandCursor(...)` -> `ctx.requestHandCursor()`
- **Keyboard Focus & Shortcuts:**
  - `BaseUiScreen.keyPressed(KeyEvent)` clears dismounted focus, handles `Tab` / `Shift+Tab` via `focusController.cycleFocus(...)`, forwards `Enter`/`Space` to focused `UiNode.onKeyPressed(event.key(), event.modifiers())`, and delegates `ESC` to `super.keyPressed(event)`.
  - `GalleryScreen` and `SingleImageScreen` check `!isUiMounted()` and `focusController().isFocusedGreedy() || event.hasControlDown() || event.hasAltDown()` before intercepting Arrow/`PageUp`/`PageDown`/`Enter`/`I` shortcuts.

---

## 6. Capability Mapping (`UI-1.1` through `UI-6.2`)

| ID | Capability | Custom UI Realization |
|---|---|---|
| **UI-1.1** | Frame Render Hook | `BaseUiScreen.addPreRenderHook(...)` for `ScreenshotTextureManager.drainPendingUploads(4/2)` + `onPostLayoutFrame()` for deferred `pendingScrollToSelected`. |
| **UI-1.2** | Screen Lifecycle & Async Guard | `BaseUiScreen.removed()` clears `uiRoot = null` + `mountedRoot = false` + `focusController.clearFocus()`; async callbacks guard `isUiMounted() && ScreenUtils.getCurrentScreen() == this`; `SingleImageScreen` uses `rebuildUi()`. |
| **UI-2.1** | Flow Containers | `FlowContainer.vertical(...)` / `horizontal(...)` + `.gap()` + `.horizontalAlignment()` + `.verticalAlignment()` backed by `LayoutEngine`. |
| **UI-2.2** | Multi-Column Grid | `GridContainer.of(Sizing.fill(100), Sizing.content(), rows, columns)` supporting 3/6/8 columns + `FlowContainer.vertical(Sizing.fixed(...), Sizing.fixed(...))` filler cells. |
| **UI-2.3** | Stack / Overlay Layout | `StackContainer.of(...)` with top-down event dispatch and `inspectorCard.blocksPointer(true)` for narrow overlay + `Positioning.relative(...)` for footer edge pinning & tile overlay. |
| **UI-2.4** | Vertical Scroll Container | `ScrollContainer.vertical(...)` + `ScrollMath` + vanilla `UiRenderContext.enableScissor`/`disableScissor` + clipped hit-testing/hover/tooltips + `scrollTo(progress)` + `onMouseScrollListener`/`onMouseDownListener`. |
| **UI-3.1** | Sizing Primitives | `Sizing.fill(int)`, `Sizing.content()`, `Sizing.fixed(int)` resolved by `LayoutEngine.resolveAxisSize`. |
| **UI-3.2** | Spacing & Edge Pinning | `Insets.of/top/bottom/left/right/horizontal/vertical` + `Positioning.relative(xPct, yPct)` handled in both `FlowContainer` and `StackContainer`. |
| **UI-4.1** | Texture Rendering & Letterboxing | `UiTexture.of(...)` / `UiTexture.full(...)` centered in `FlowContainer` `thumbBox`/`imageContainer`, swapped async via `clearChildren()` + `child(loadedTexture)` (marks dirty), rendered via `UiRenderContext.drawTexture` (`RenderPipelines.GUI_TEXTURED` / `26.4` `GuiPipeline.TEXTURED`), backed by `ScreenUtils.registerDynamicTexture`/`releaseDynamicTexture` (Vulkan-safe). |
| **UI-4.2** | Custom-Rendered Clickable Tiles | `UiButton` with `.renderer((ctx, btn, dt) -> ...)` drawing 2px gold (`0xFFFFD700`) + `0x24FFFFFF` fill when selected, 1px white (`0xFFFFFFFF`) when hovered, `.handCursor(true)`, `.focusFilter(s -> s != FocusSource.KEYBOARD_CYCLE)`. |
| **UI-4.3** | Buttons, Labels, Tooltips & Dynamic Updates | `UiButton.setMessage(...)` + `.setActive(...)` + stale-token guard checking `btn.root() == root()`; `UiLabel.maxWidth(int)` + `.horizontalTextAlignment(...)` + opaque ARGB `0xFF______`; `.tooltip(Component)` via `UiRenderContext.setTooltip`. |
| **UI-4.4** | Panel Surfaces & Dividers | `UiSurface.VANILLA_TRANSLUCENT`, `UiSurface.flat(0xCC121212 / 0xDD121212).and(UiSurface.outline(0xFF404040))`, 1px divider `FlowContainer.vertical(Sizing.fill(100), Sizing.fixed(1)).surface(UiSurface.flat(0xFF3A3A3A))`. |
| **UI-5.1** | Keyboard Navigation & Shortcuts | `GalleryScreen.keyPressed(KeyEvent)` (Arrows, `PageUp`/`PageDown`, `Enter`/`NumpadEnter` checking `isNonImageButtonKeyboardFocused`); `SingleImageScreen.keyPressed(KeyEvent)` (`I`, `Left`/`Right`). |
| **UI-5.2** | Focus Management & Isolation | `FocusController<UiNode>` with `FocusSource.KEYBOARD_CYCLE`, `canFocus(FocusSource)`, `clearDismountedFocus()`, `isFocusedGreedy()`, `btn.root() == root()`. |
| **UI-6.1** | Cross-Version, Vulkan & HiDPI | `VersionedScreen` + `UiRenderBridge` + `ScreenUtils` across `java-{21,26,26-2,26-3,26-4}`, vanilla scissor & `RenderPipelines`/`GuiPipeline` only, integer logical pixel layout independent of GUI scale (`1x`–`4x`/Auto). |
| **UI-6.2** | `java-legacy/` Disposition | Delete `common/src/client/java-legacy/` (`@screen-migrator`). |

---

## 7. Build, Toolchain, & `27.x` Remediation Checklist (`@build-platform`)

1. **Remove `owo-lib`:** Delete `https://maven.wispforest.io/releases/` and `io.wispforest:owo-lib` (`implementation`/`modImplementation` + `include` + commented `owo-sentinel`/`kdl4j`) from `build.gradle`, `common/build.gradle`, `fabric/build.gradle`, active `versionProperties/*.properties`, and update `RELEASE.md` / `AGENTS.md`.
2. **Fix `27.x` Hardcoded `26.` Traps (use semantic `major >= 26`):**
   - `settings.gradle` L17 (`isBelowBaseline`), L38 (updated supported-targets message), L51 (`isUnobfuscated = major >= 26`).
   - `build.gradle` L166 (`isBelowBaseline`).
   - `.github/workflows/build.yml` L49 (`if [ "$major" -ge 26 ]; then`).
3. **Fix Client Mixin Java Level & ProcessResources:**
   - Change `common/src/client/resources/screenshot-manager-enhanced.client.mixins.json` L4 from `"JAVA_21"` to `"JAVA_${java_version}"`.
   - Expand `*.mixins.json` (and `fabric.mod.json`) via `tasks.withType(ProcessResources).configureEach` in BOTH `common/build.gradle` and `fabric/build.gradle` so `processClientResources` expands properly under `splitEnvironmentSourceSets`.
4. **Upgrade Toolchain & Add `26.3` / `26.4`:**
   - Upgrade Gradle wrapper (`9.5.1` -> **`9.8.2`**) and Loom to **`1.19.7`** (`net.fabricmc.fabric-loom-remap` for obfuscated `1.21.11`, `net.fabricmc.fabric-loom` for `major >= 26`), Loader **`0.20.1`**.
   - Add **`versionProperties/26.3.properties`** (`java_version=25`, `ui_version=26-3`, `loader_version=0.20.1`, `loom_version=1.19.7`, `fabric_version=0.169.4+26.3`, `yacl_version=3.9.12+26.3-fabric`, `modmenu_version=21.0.3`).
   - Add **`versionProperties/26.4.properties`** (`java_version=25`, `ui_version=26-4`, `loader_version=0.20.1`, `loom_version=1.19.7`, `fabric_version=0.169.4+26.4`, `yacl_version=3.9.12+26.4-fabric`, `modmenu_version=22.0.0-rc.1`).
   - Verify `1.21.11`, `26.1.2`, `26.2`, `26.3`, and `26.4` all compile cleanly (including checking `ModMenuIntegration.java` for any `26.3`/`26.4` API diff).
5. **Implement Bridges:** Add `VersionedScreen.java`, `UiRenderBridge.java`, and extended `ScreenUtils.java` (`openPath`, `registerDynamicTexture`, `releaseDynamicTexture`) + `WorldUtils.java` across `java-21`, `java-26`, `java-26-2`, `java-26-3`, and `java-26-4`.

---

## 8. Unit-Test & Multi-Version Verification Plan

### 8.1 New JUnit 5 Unit Tests (`common/src/test/java/com/milezerosoftware/mc/screenshotmanagerenhanced/ui/`)

1. **`SizingAndInsetsTest`:** Fixed/fill/content clamping, `Insets` factory/modifier/span math, `Rect.contains` & `Rect.intersect` (overlapping, partial, disjoint, zero-size).
2. **`LayoutEngineTest`:**
   - Vertical & horizontal flow with gaps, margins, padding, `LEFT`/`CENTER`/`RIGHT`, `TOP`/`CENTER`/`BOTTOM`.
   - Flow with mixed `LAYOUT` + `Positioning.relative(0, 50)` / `(50, 50)` / `(100, 20)` children (verifying relative children do not shift linear siblings).
   - Multi-column `Grid` (`3`, `6`, `8` columns) with partial final rows + filler cells + horizontal centering.
   - `Stack` layout with `LAYOUT` and `Positioning.relative(100, 50)` overlay + margin offset (matching `SingleImageScreen` narrow `inspectorCard` & footer pinning).
   - `Sizing.fill(80)` / `fill(75)` / `fill(100)` with margins.
3. **`ScrollMathTest`:** `computeMaxScroll`, `clampOffset`, `progressToOffset`/`offsetToProgress` round-trip, `applyWheelDelta` clamping, `computeThumb` minimum thumb height & proportional bounds, `dragDeltaToOffset` accuracy, and `GalleryNavigation.computeTargetScrollOffset` integration.
4. **`FocusControllerTest`:** Mouse vs `KEYBOARD_CYCLE` focus tracking, `canFocus(KEYBOARD_CYCLE) == false` exclusion (image tiles), forward & reverse `Tab` wrap-around, `clearDismountedFocus()` when node detaches or becomes inactive, and `isFocusedGreedy()` passthrough.

### 8.2 Verification Gate Commands

```bash
# 1. All pure-Java unit tests (179 existing + all new UI core tests, 0 failures)
./gradlew :common:test --no-daemon

# 2. Verify zero owo / wispforest / raw OpenGL references in active code
grep -rn --exclude-dir=build --exclude-dir=.gradle "wispforest\|io\.wispforest\|owo_version" \
  common/ fabric/ build.gradle settings.gradle versionProperties/1.21.11.properties versionProperties/26.*.properties

# 3. Multi-version Fabric builds across ALL 5 targets (1.21.11, 26.1.2, 26.2, 26.3, 26.4)
./gradlew buildAllFabric -PskipSources=true --no-daemon

# 4. Verify built JARs contain ZERO owo-lib nested JARs and dramatically smaller footprint
ls -lh fabric/build/libs/screenshot-manager-enhanced-*.jar
unzip -l fabric/build/libs/screenshot-manager-enhanced-*.jar | grep -i "owo\|wispforest" || echo "CLEAN: no owo-lib bundled"
```
