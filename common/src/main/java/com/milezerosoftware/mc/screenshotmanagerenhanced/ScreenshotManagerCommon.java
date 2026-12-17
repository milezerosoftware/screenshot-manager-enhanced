package com.milezerosoftware.mc.screenshotmanagerenhanced;

import com.milezerosoftware.mc.screenshotmanagerenhanced.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loader-neutral mod initialization shared across Fabric, Quilt, NeoForge, and Forge.
 */
public final class ScreenshotManagerCommon {
    public static final String MOD_ID = "screenshot-manager-enhanced";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private ScreenshotManagerCommon() {
    }

    public static void init() {
        LOGGER.info("Hello from, " + MOD_ID + "!");
    }

    public static void initClient() {
        ConfigManager.load();
    }
}
