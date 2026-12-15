package com.milezerosoftware.mc.screenshotmanagerenhanced.client.util;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ScreenUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger("screenshot-manager-enhanced");
    private static final Map<Identifier, TextureResources> DYNAMIC_TEXTURES = new ConcurrentHashMap<>();

    public static void setScreen(Screen screen) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.gui != null) {
            client.gui.setScreen(screen);
        }
    }

    public static void setScreen(Minecraft client, Screen screen) {
        if (client != null && client.gui != null) {
            client.gui.setScreen(screen);
        } else {
            setScreen(screen);
        }
    }

    public static Screen getCurrentScreen() {
        Minecraft client = Minecraft.getInstance();
        return client != null && client.gui != null ? client.gui.screen() : null;
    }

    public static ToastManager getToastManager() {
        Minecraft client = Minecraft.getInstance();
        return client != null && client.gui != null ? client.gui.toastManager() : null;
    }

    public static void setClipboard(String text) {
        if (text == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.keyboardHandler != null) {
            client.keyboardHandler.setClipboard(text);
        }
    }

    public static void openPath(Path path) {
        if (path == null) {
            return;
        }
        Blaze3D.openPath(path);
    }

    public static boolean registerDynamicTexture(Identifier id, NativeImage image) {
        if (id == null || image == null) {
            return false;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.getTextureManager() == null) {
            return false;
        }
        TextureResources resources = null;
        try {
            resources = TextureResources.from2dImage(() -> "dynamic_" + id.getPath(), image);
            client.getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
            TextureResources previous = DYNAMIC_TEXTURES.put(id, resources);
            if (previous != null) {
                try {
                    previous.close();
                } catch (Exception e) {
                    LOGGER.debug("Failed to close replaced dynamic texture {}", id, e);
                }
            }
            try {
                image.close();
            } catch (Exception e) {
                LOGGER.debug("Failed to close uploaded NativeImage for {}", id, e);
            }
            return true;
        } catch (Exception e) {
            if (resources != null) {
                try {
                    resources.close();
                } catch (Exception closeEx) {
                    LOGGER.debug("Failed to close TextureResources after upload failure for {}", id, closeEx);
                }
            }
            LOGGER.error("Failed to register dynamic texture {}", id, e);
            return false;
        }
    }

    public static void releaseDynamicTexture(Identifier id) {
        if (id == null) {
            return;
        }
        TextureResources resources = DYNAMIC_TEXTURES.remove(id);
        try {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.getTextureManager() != null) {
                client.getTextureManager().release(id);
            }
        } catch (Exception e) {
            LOGGER.debug("Failed to release dynamic texture {}", id, e);
        }
        if (resources != null) {
            try {
                resources.close();
            } catch (Exception e) {
                LOGGER.debug("Failed to close TextureResources for {}", id, e);
            }
        }
    }
}
