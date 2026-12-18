package com.milezerosoftware.mc.screenshotmanagerenhanced;

import net.fabricmc.api.ModInitializer;

public class ModInitializerImpl implements ModInitializer {
    public static final String MOD_ID = ScreenshotManagerCommon.MOD_ID;

    @Override
    public void onInitialize() {
        ScreenshotManagerCommon.init();
    }
}
