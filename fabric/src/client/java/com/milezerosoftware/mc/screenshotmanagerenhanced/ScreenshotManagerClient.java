package com.milezerosoftware.mc.screenshotmanagerenhanced;

import net.fabricmc.api.ClientModInitializer;

public class ScreenshotManagerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenshotManagerCommon.initClient();
    }
}
