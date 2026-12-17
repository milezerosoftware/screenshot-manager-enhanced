package com.milezerosoftware.mc.screenshotmanagerenhanced.neoforge;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ScreenshotManagerCommon;
import com.milezerosoftware.mc.screenshotmanagerenhanced.client.gui.screen.YaclConfigScreenFactory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(ScreenshotManagerEnhancedNeoForge.MOD_ID)
public class ScreenshotManagerEnhancedNeoForge {
    public static final String MOD_ID = "screenshot_manager_enhanced";

    public ScreenshotManagerEnhancedNeoForge(ModContainer modContainer) {
        ScreenshotManagerCommon.init();
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            ClientInit.init(modContainer);
        }
    }

    private static final class ClientInit {
        private static void init(ModContainer modContainer) {
            ScreenshotManagerCommon.initClient();
            modContainer.registerExtensionPoint(
                    IConfigScreenFactory.class,
                    (container, parent) -> YaclConfigScreenFactory.create(parent));
        }
    }
}
