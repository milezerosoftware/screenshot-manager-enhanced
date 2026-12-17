package com.milezerosoftware.mc.screenshotmanagerenhanced.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public class ScreenUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger("screenshot-manager-enhanced");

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
        Util.getPlatform().openPath(path);
    }

    public static boolean registerDynamicTexture(Identifier id, NativeImage image) {
        if (id == null || image == null) {
            return false;
        }
        try {
            Minecraft client = Minecraft.getInstance();
            if (client == null || client.getTextureManager() == null) {
                return false;
            }
            DynamicTexture texture = new DynamicTexture(() -> "dynamic_" + id.getPath(), image);
            client.getTextureManager().register(id, texture);
            return true;
        } catch (Exception e) {
            LOGGER.error("Failed to register dynamic texture {}", id, e);
            return false;
        }
    }

    public static void releaseDynamicTexture(Identifier id) {
        if (id == null) {
            return;
        }
        try {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.getTextureManager() != null) {
                client.getTextureManager().release(id);
            }
        } catch (Exception e) {
            LOGGER.debug("Failed to release dynamic texture {}", id, e);
        }
    }
}
