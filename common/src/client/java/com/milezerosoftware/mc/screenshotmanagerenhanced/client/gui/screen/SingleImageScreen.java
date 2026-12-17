package com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.screen;

import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.BaseUiScreen;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.FlowContainer;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.ScrollContainer;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.StackContainer;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.UiButton;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.UiLabel;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.UiNode;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.UiSurface;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.ui.UiTexture;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.render.ScreenshotTextureManager;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ClipboardUtil;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.GalleryDirectoryScanner;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.GalleryNavigation;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ScreenUtils;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ScreenshotMetadataFormatter;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ScreenshotMetadataFormatter.InspectorLayout;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ScreenshotMetadataFormatter.MetadataRow;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ScreenshotMetadataReader;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.util.ScreenshotMetadataReader.MetadataReadResult;
import com.milezerosoftware.mc.screenshotmanagerenhanced.config.ConfigManager;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.FocusController;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.HorizontalAlignment;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Insets;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Positioning;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.Sizing;
import com.milezerosoftware.mc.screenshotmanagerenhanced.ui.VerticalAlignment;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class SingleImageScreen extends BaseUiScreen {
    private static final int MAX_UPLOADS_PER_FRAME = 2;
    private static final int FULL_VIEW_TARGET_WIDTH = 1920;
    private static final int MAX_METADATA_CACHE_ENTRIES = 64;
    private static final long COPIED_FEEDBACK_MS = 1500L;
    private static final int INSPECTOR_OVERLAY_BG = 0xDD121212;
    private static final int INSPECTOR_SIDE_BG = 0xCC121212;
    private static final int INSPECTOR_BORDER_COLOR = 0xFF404040;
    private static final int INSPECTOR_DIVIDER_COLOR = 0xFF3A3A3A;

    private static boolean showMetadataPanel = false; // Session-persistent like GalleryScreen.columns

    private record MetadataCacheKey(Path path, long lastModifiedMillis) {
        MetadataCacheKey {
            path = path.normalize();
        }
    }

    private static final Map<MetadataCacheKey, MetadataReadResult> METADATA_CACHE =
            new LinkedHashMap<>(MAX_METADATA_CACHE_ENTRIES, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<MetadataCacheKey, MetadataReadResult> eldest) {
                    return size() > MAX_METADATA_CACHE_ENTRIES;
                }
            };

    private static final ExecutorService METADATA_EXECUTOR = Executors.newFixedThreadPool(
            2,
            new ThreadFactory() {
                private final AtomicInteger counter = new AtomicInteger(0);

                @Override
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "ScreenshotMetadataLoader-" + counter.incrementAndGet());
                    t.setDaemon(true);
                    t.setPriority(Thread.MIN_PRIORITY);
                    return t;
                }
            });

    private final Screen parent;
    private final Path galleryDir;
    private final List<Path> images;
    private int currentIndex;
    private long viewGeneration = 0;
    private boolean navigatingToGallery = false;
    private boolean deleting = false;

    public SingleImageScreen(Screen parent, List<Path> images, int index, Path galleryDir) {
        super(Component.literal("Screenshot Viewer"));
        this.parent = parent;
        this.images = new ArrayList<>(images); // Copy list
        this.currentIndex = index;
        this.galleryDir = galleryDir;
    }

    @Override
    protected void buildUi(FlowContainer root) {
        // Drain up to MAX_UPLOADS_PER_FRAME decoded textures on the render thread each frame.
        addPreRenderHook(() -> ScreenshotTextureManager.drainPendingUploads(MAX_UPLOADS_PER_FRAME));

        root.surface(UiSurface.VANILLA_TRANSLUCENT);
        root.horizontalAlignment(HorizontalAlignment.CENTER);
        root.verticalAlignment(VerticalAlignment.CENTER);

        if (images.isEmpty() || currentIndex < 0 || currentIndex >= images.size()) {
            this.onClose();
            return;
        }

        Path currentImage = images.get(currentIndex);
        long generation = ++this.viewGeneration;

        // Header
        FlowContainer header = FlowContainer.vertical(Sizing.fill(100), Sizing.content());
        header.horizontalAlignment(HorizontalAlignment.CENTER);
        header.margins(Insets.top(10));

        header.child(UiLabel.of(Component.literal(currentImage.getFileName().toString())));
        header.child(UiLabel.of(Component.literal((currentIndex + 1) + " / " + images.size())));

        root.child(header);

        // Main Image (+ optional Metadata Inspector Panel)
        InspectorLayout layout = ScreenshotMetadataFormatter.computeLayout(this.width, this.height, showMetadataPanel);
        int maxImgWidth = layout.maxImageWidth();
        int maxImgHeight = layout.maxImageHeight();

        int[] placeholderFit = GalleryDirectoryScanner.fitWithinBounds(16, 9, maxImgWidth, maxImgHeight);
        Identifier placeholderId = ScreenshotTextureManager.getPlaceholderId();
        UiTexture placeholder = UiTexture.of(placeholderId, 0, 0, 1, 1, 1, 1);
        placeholder.sizing(Sizing.fixed(placeholderFit[0]), Sizing.fixed(placeholderFit[1]));

        FlowContainer imageContainer;
        if (!showMetadataPanel) {
            imageContainer = FlowContainer.vertical(Sizing.fill(100), Sizing.fill(75));
            imageContainer.horizontalAlignment(HorizontalAlignment.CENTER);
            imageContainer.verticalAlignment(VerticalAlignment.CENTER);
            imageContainer.child(placeholder);
            root.child(imageContainer);
        } else {
            int panelBgColor = layout.overlayMode() ? INSPECTOR_OVERLAY_BG : INSPECTOR_SIDE_BG;
            UiSurface inspectorSurface = UiSurface.flat(panelBgColor).and(UiSurface.outline(INSPECTOR_BORDER_COLOR));

            FlowContainer panelBody = FlowContainer.vertical(Sizing.fill(100), Sizing.content());
            panelBody.padding(Insets.of(8));
            panelBody.gap(4);

            ScrollContainer inspectorScroll = ScrollContainer.vertical(Sizing.fill(100), Sizing.fill(100), panelBody);

            FlowContainer inspectorCard = FlowContainer.vertical(Sizing.fixed(layout.panelWidth()), Sizing.fill(100));
            inspectorCard.surface(inspectorSurface);
            inspectorCard.blocksPointer(true);
            inspectorCard.child(inspectorScroll);

            if (layout.overlayMode()) {
                StackContainer middleStack = StackContainer.of(Sizing.fill(100), Sizing.fill(75));
                imageContainer = FlowContainer.vertical(Sizing.fill(100), Sizing.fill(100));
                imageContainer.horizontalAlignment(HorizontalAlignment.CENTER);
                imageContainer.verticalAlignment(VerticalAlignment.CENTER);
                imageContainer.child(placeholder);

                inspectorCard.positioning(Positioning.relative(100, 50));
                inspectorCard.margins(Insets.right(6));

                middleStack.child(imageContainer);
                middleStack.child(inspectorCard);
                root.child(middleStack);
            } else {
                FlowContainer middleFlow = FlowContainer.horizontal(Sizing.fill(100), Sizing.fill(75));
                middleFlow.padding(Insets.horizontal(ScreenshotMetadataFormatter.HORIZONTAL_MARGIN));
                middleFlow.gap(ScreenshotMetadataFormatter.PANEL_GAP);
                middleFlow.horizontalAlignment(HorizontalAlignment.CENTER);
                middleFlow.verticalAlignment(VerticalAlignment.CENTER);

                imageContainer = FlowContainer.vertical(Sizing.fixed(layout.leftPaneWidth()), Sizing.fill(100));
                imageContainer.horizontalAlignment(HorizontalAlignment.CENTER);
                imageContainer.verticalAlignment(VerticalAlignment.CENTER);
                imageContainer.child(placeholder);

                middleFlow.child(imageContainer);
                middleFlow.child(inspectorCard);
                root.child(middleFlow);
            }

            int textMaxWidth = Math.max(60, layout.panelWidth() - 28);
            loadMetadataIntoPanel(currentImage, generation, panelBody, textMaxWidth);
        }

        ScreenshotTextureManager.requestThumbnail(currentImage, FULL_VIEW_TARGET_WIDTH, result -> {
            if (generation != this.viewGeneration
                    || !isUiMounted()
                    || ScreenUtils.getCurrentScreen() != this) {
                return;
            }
            int[] fitted = GalleryDirectoryScanner.fitWithinBounds(
                    result.width(), result.height(), maxImgWidth, maxImgHeight);
            UiTexture loadedTexture = UiTexture.full(result.id(), result.width(), result.height());
            loadedTexture.sizing(Sizing.fixed(fitted[0]), Sizing.fixed(fitted[1]));
            imageContainer.clearChildren();
            imageContainer.child(loadedTexture);
        });

        // Prefetch adjacent images so Prev/Next navigation hits the warm LRU cache
        if (currentIndex > 0) {
            ScreenshotTextureManager.prefetch(images.get(currentIndex - 1), FULL_VIEW_TARGET_WIDTH);
        }
        if (currentIndex < images.size() - 1) {
            ScreenshotTextureManager.prefetch(images.get(currentIndex + 1), FULL_VIEW_TARGET_WIDTH);
        }

        // Footer / Controls (stable width regardless of whether Info panel is open)
        int[] fullPlaceholderFit = GalleryDirectoryScanner.fitWithinBounds(
                16, 9, Math.max(1, (int) (this.width * 0.80)), maxImgHeight);
        int minButtonWidth = 315; // Minimal width to fit [Back][Copy][Delete][Info] + [Prev][Next]
        int controlWidth = ScreenshotMetadataFormatter.computeFooterWidth(
                this.width, fullPlaceholderFit[0], minButtonWidth);

        // Use Stack for precise edge pinning (matches GalleryScreen)
        StackContainer footer = StackContainer.of(Sizing.fixed(controlWidth), Sizing.fixed(30));
        footer.verticalAlignment(VerticalAlignment.CENTER);

        /*
         * Left Group: [Back] [Copy] [Delete] [Info]
         */
        FlowContainer leftGroup = FlowContainer.horizontal(Sizing.content(), Sizing.content());
        leftGroup.gap(5);

        int btnHeight = 20;
        int actionBtnWidth = 50;
        int infoBtnWidth = 45;

        // Back
        leftGroup.child(UiButton.of(Component.literal("Back"), b -> {
            this.navigatingToGallery = true;
            int returnIndex = images.isEmpty() ? -1 : this.currentIndex;
            ScreenUtils.setScreen(new GalleryScreen(this.parent, this.galleryDir, returnIndex));
        }).sizing(Sizing.fixed(actionBtnWidth), Sizing.fixed(btnHeight)));

        // Copy
        leftGroup.child(UiButton.of(Component.literal("Copy"), b -> {
            if (currentIndex < 0 || currentIndex >= images.size()) {
                return;
            }
            Path pathToCopy = images.get(currentIndex);
            CompletableFuture.supplyAsync(() -> ClipboardUtil.copyImageToClipboard(pathToCopy))
                    .thenAccept(success -> Minecraft.getInstance().execute(() -> {
                        if (Boolean.TRUE.equals(success)) {
                            SystemToast.add(
                                    ScreenUtils.getToastManager(),
                                    SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                                    Component.literal("Copied!"),
                                    Component.literal("Image copied to clipboard"));
                        }
                    }));
        }).sizing(Sizing.fixed(actionBtnWidth), Sizing.fixed(btnHeight)));

        // Delete
        leftGroup.child(UiButton.of(Component.literal("Delete"), b -> deleteCurrentImage())
                .sizing(Sizing.fixed(actionBtnWidth), Sizing.fixed(btnHeight)));

        // Info (always visible regardless of embedMetadata setting)
        Component infoLabel = showMetadataPanel
                ? Component.literal("Info").withStyle(ChatFormatting.GOLD)
                : Component.literal("Info");
        UiButton infoBtn = UiButton.of(infoLabel, b -> toggleMetadataPanel());
        infoBtn.sizing(Sizing.fixed(infoBtnWidth), Sizing.fixed(btnHeight));
        infoBtn.tooltip(Component.literal("Toggle Metadata (I)"));
        leftGroup.child(infoBtn);

        // Pin Left
        leftGroup.positioning(Positioning.relative(0, 50));
        footer.child(leftGroup);

        /*
         * Right Group: [Prev] [Next]
         */
        FlowContainer rightGroup = FlowContainer.horizontal(Sizing.content(), Sizing.content());
        rightGroup.gap(5);

        int navBtnWidth = 30;

        // Prev (Skip Backward)
        UiButton prevBtn = UiButton.of(Component.literal("⏮"), b -> navigateBy(-1));
        prevBtn.sizing(Sizing.fixed(navBtnWidth), Sizing.fixed(btnHeight));
        prevBtn.setActive(currentIndex > 0);
        rightGroup.child(prevBtn);

        // Next (Skip Forward)
        UiButton nextBtn = UiButton.of(Component.literal("⏭"), b -> navigateBy(1));
        nextBtn.sizing(Sizing.fixed(navBtnWidth), Sizing.fixed(btnHeight));
        nextBtn.setActive(currentIndex < images.size() - 1);
        rightGroup.child(nextBtn);

        // Pin Right
        rightGroup.positioning(Positioning.relative(100, 50));
        footer.child(rightGroup);

        root.child(footer);
    }

    private void toggleMetadataPanel() {
        if (deleting) {
            return;
        }
        showMetadataPanel = !showMetadataPanel;
        rebuild();
    }

    private void loadMetadataIntoPanel(Path imagePath, long generation, FlowContainer panelBody, int textMaxWidth) {
        MetadataReadResult warmCached = getCachedMetadataByPath(imagePath);
        if (warmCached != null) {
            populateMetadataPanel(panelBody, warmCached, textMaxWidth, generation);
        } else {
            panelBody.child(UiLabel.of(Component.literal("Loading metadata...").withStyle(ChatFormatting.GRAY))
                    .maxWidth(textMaxWidth));
        }

        CompletableFuture.supplyAsync(() -> getOrReadMetadata(imagePath), METADATA_EXECUTOR)
                .thenAccept(result -> Minecraft.getInstance().execute(() -> {
                    if (generation != this.viewGeneration
                            || !isUiMounted()
                            || ScreenUtils.getCurrentScreen() != this) {
                        return;
                    }
                    if (warmCached != null && warmCached.equals(result)) {
                        return;
                    }
                    populateMetadataPanel(panelBody, result, textMaxWidth, generation);
                }));
    }

    private void populateMetadataPanel(
            FlowContainer panelBody,
            MetadataReadResult result,
            int textMaxWidth,
            long generation) {
        panelBody.clearChildren();
        clearDismountedFocus();

        // Section 1: Minecraft Metadata
        panelBody.child(UiLabel.of(
                Component.literal("Minecraft Metadata").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .maxWidth(textMaxWidth));

        List<MetadataRow> mcRows = ScreenshotMetadataFormatter.buildMinecraftRows(
                result != null ? result.metadata() : null);

        if (mcRows.isEmpty()) {
            panelBody.child(UiLabel.of(
                    Component.literal("No embedded Minecraft metadata found.").withStyle(ChatFormatting.GRAY))
                    .maxWidth(textMaxWidth));

            if (!ConfigManager.getInstance().embedMetadata) {
                panelBody.child(UiLabel.of(
                        Component.literal("Tip: Enable \"Embed Screenshot Metadata\" in Settings to embed world info in new screenshots.")
                                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC))
                        .maxWidth(textMaxWidth)
                        .margins(Insets.top(2)));
            }
        } else {
            for (MetadataRow row : mcRows) {
                panelBody.child(createMetadataRowComponent(row, textMaxWidth, generation));
            }
        }

        // Divider
        FlowContainer divider = FlowContainer.vertical(Sizing.fill(100), Sizing.fixed(1));
        divider.surface(UiSurface.flat(INSPECTOR_DIVIDER_COLOR));
        divider.margins(Insets.vertical(4));
        panelBody.child(divider);

        // Section 2: File Info
        panelBody.child(UiLabel.of(
                Component.literal("File Info").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .maxWidth(textMaxWidth));

        List<MetadataRow> fileRows = ScreenshotMetadataFormatter.buildFileInfoRows(
                result != null ? result.fileInfo() : null);

        if (fileRows.isEmpty()) {
            panelBody.child(UiLabel.of(
                    Component.literal("File info unavailable.").withStyle(ChatFormatting.GRAY))
                    .maxWidth(textMaxWidth));
        } else {
            for (MetadataRow row : fileRows) {
                panelBody.child(createMetadataRowComponent(row, textMaxWidth, generation));
            }
        }
    }

    private UiNode createMetadataRowComponent(MetadataRow row, int textMaxWidth, long generation) {
        FlowContainer container = FlowContainer.vertical(Sizing.fill(100), Sizing.content());
        container.gap(1);
        container.margins(Insets.bottom(2));

        if (row.isCopyable()) {
            FlowContainer headerRow = FlowContainer.horizontal(Sizing.fill(100), Sizing.content());
            headerRow.verticalAlignment(VerticalAlignment.CENTER);
            headerRow.gap(6);

            headerRow.child(UiLabel.of(
                    Component.literal(row.label()).withStyle(ChatFormatting.GRAY)));

            final int[] copyClickGen = {0};
            UiButton copyBtn = UiButton.of(Component.literal("Copy"), btn -> {
                int token = ++copyClickGen[0];
                ScreenUtils.setClipboard(row.copyValue());
                clearComponentFocus();
                btn.setMessage(Component.literal("Copied!").withStyle(ChatFormatting.GREEN));
                CompletableFuture.delayedExecutor(COPIED_FEEDBACK_MS, TimeUnit.MILLISECONDS)
                        .execute(() -> Minecraft.getInstance().execute(() -> {
                            if (token == copyClickGen[0]
                                    && generation == this.viewGeneration
                                    && isUiMounted()
                                    && ScreenUtils.getCurrentScreen() == this
                                    && btn.root() == root()) {
                                btn.setMessage(Component.literal("Copy"));
                            }
                        }));
            });
            copyBtn.sizing(Sizing.fixed(46), Sizing.fixed(14));
            copyBtn.tooltip(Component.literal("Copy coordinates to clipboard"));
            headerRow.child(copyBtn);

            container.child(headerRow);
        } else {
            container.child(UiLabel.of(
                    Component.literal(row.label()).withStyle(ChatFormatting.GRAY))
                    .maxWidth(textMaxWidth));
        }

        container.child(UiLabel.of(
                Component.literal(row.value()).withStyle(ChatFormatting.WHITE))
                .maxWidth(textMaxWidth));

        return container;
    }

    private static MetadataReadResult getCachedMetadataByPath(Path path) {
        if (path == null) {
            return null;
        }
        Path normalized = path.normalize();
        synchronized (METADATA_CACHE) {
            for (Map.Entry<MetadataCacheKey, MetadataReadResult> entry : METADATA_CACHE.entrySet()) {
                if (entry.getKey().path().equals(normalized)) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }

    private static MetadataReadResult getOrReadMetadata(Path path) {
        if (path == null) {
            return MetadataReadResult.empty();
        }
        Path normalized = path.normalize();
        long lastModifiedMillis = -1L;
        try {
            BasicFileAttributes attrs = Files.readAttributes(normalized, BasicFileAttributes.class);
            if (!attrs.isRegularFile()) {
                evictMetadataCache(normalized);
                return MetadataReadResult.empty();
            }
            lastModifiedMillis = attrs.lastModifiedTime().toMillis();
        } catch (IOException ignored) {
            evictMetadataCache(normalized);
            return MetadataReadResult.empty();
        }

        MetadataCacheKey key = new MetadataCacheKey(normalized, lastModifiedMillis);
        synchronized (METADATA_CACHE) {
            MetadataReadResult cached = METADATA_CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }

        MetadataReadResult readResult = ScreenshotMetadataReader.read(normalized);
        long resultModified = readResult.fileInfo().lastModifiedMillis();
        MetadataCacheKey storeKey = new MetadataCacheKey(
                normalized,
                resultModified > 0 ? resultModified : lastModifiedMillis);

        synchronized (METADATA_CACHE) {
            // Remove any older entries for this same path before storing the latest version
            Iterator<MetadataCacheKey> it = METADATA_CACHE.keySet().iterator();
            while (it.hasNext()) {
                MetadataCacheKey existing = it.next();
                if (existing.path().equals(normalized) && !existing.equals(storeKey)) {
                    it.remove();
                }
            }
            METADATA_CACHE.put(storeKey, readResult);
        }
        return readResult;
    }

    private static void evictMetadataCache(Path path) {
        if (path == null) {
            return;
        }
        Path normalized = path.normalize();
        synchronized (METADATA_CACHE) {
            METADATA_CACHE.keySet().removeIf(k -> k.path().equals(normalized));
        }
    }

    static void clearMetadataCache() {
        synchronized (METADATA_CACHE) {
            METADATA_CACHE.clear();
        }
    }

    private void navigateBy(int delta) {
        if (deleting || images.isEmpty()) {
            return;
        }
        int nextIndex = GalleryNavigation.moveSingleImageIndex(currentIndex, delta, images.size());
        if (nextIndex >= 0 && nextIndex != currentIndex) {
            currentIndex = nextIndex;
            rebuild();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (!isUiMounted()) {
            return super.keyPressed(input);
        }

        FocusController<UiNode> fc = focusController();
        if ((fc != null && fc.isFocusedGreedy()) || input.hasControlDown() || input.hasAltDown()) {
            return super.keyPressed(input);
        }

        if (input.key() == InputConstants.KEY_I) {
            clearComponentFocus();
            if (!deleting) {
                toggleMetadataPanel();
            }
            return true;
        }

        if (input.isLeft()) {
            clearComponentFocus();
            if (!deleting) {
                navigateBy(-1);
            }
            return true;
        }
        if (input.isRight()) {
            clearComponentFocus();
            if (!deleting) {
                navigateBy(1);
            }
            return true;
        }

        return super.keyPressed(input);
    }

    private void clearComponentFocus() {
        FocusController<UiNode> fc = focusController();
        if (fc != null) {
            fc.clearFocus();
        }
    }

    private void clearDismountedFocus() {
        FocusController<UiNode> fc = focusController();
        if (fc != null) {
            fc.clearDismountedFocus();
        }
    }

    private void rebuild() {
        clearComponentFocus();
        ScreenshotTextureManager.cancelPending();
        if (isUiMounted()) {
            rebuildUi();
        }
    }

    private void deleteCurrentImage() {
        if (images.isEmpty() || deleting || currentIndex < 0 || currentIndex >= images.size()) {
            return;
        }
        deleting = true;
        Path path = images.get(currentIndex);

        CompletableFuture.supplyAsync(() -> {
            try {
                boolean trashed = false;
                // Try Native Trash first
                try {
                    if (java.awt.Desktop.isDesktopSupported()
                            && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.MOVE_TO_TRASH)) {
                        trashed = java.awt.Desktop.getDesktop().moveToTrash(path.toFile());
                    }
                } catch (Exception e) {
                    // Ignore AWT errors (headless etc)
                }

                if (!trashed) {
                    Files.deleteIfExists(path);
                }
                return true;
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }
        }).thenAccept(deleted -> Minecraft.getInstance().execute(() -> {
            deleting = false;
            if (Boolean.TRUE.equals(deleted)) {
                ScreenshotTextureManager.evict(path);
                evictMetadataCache(path);
                if (!isUiMounted() || ScreenUtils.getCurrentScreen() != this) {
                    return;
                }
                images.remove(path);
                if (images.isEmpty()) {
                    this.onClose(); // Return to gallery
                } else {
                    if (currentIndex >= images.size()) {
                        currentIndex = images.size() - 1;
                    }
                    rebuild(); // Refresh UI for next image
                }
            } else if (isUiMounted() && ScreenUtils.getCurrentScreen() == this) {
                SystemToast.add(
                        ScreenUtils.getToastManager(),
                        SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                        Component.literal("Error"),
                        Component.literal("Failed to delete file"));
            }
        }));
    }

    @Override
    public void onClose() {
        if (parent != null) {
            this.navigatingToGallery = true;
            int returnIndex = images.isEmpty() ? -1 : this.currentIndex;
            ScreenUtils.setScreen(this.minecraft, new GalleryScreen(this.parent, this.galleryDir, returnIndex));
        } else {
            super.onClose();
        }
    }

    @Override
    public void removed() {
        super.removed();
        this.viewGeneration++;
        if (this.navigatingToGallery) {
            this.navigatingToGallery = false;
            ScreenshotTextureManager.cancelPending();
        } else {
            ScreenshotTextureManager.clearCache();
            clearMetadataCache();
        }
    }
}
