package com.milezerosoftware.mc.screenshotmanagerenhanced.neoforge;

import com.milezerosoftware.mc.screenshotmanagerenhanced.platform.PlatformServices;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.util.Optional;

/**
 * NeoForge implementation of {@link PlatformServices} backed by FML APIs.
 */
public class NeoForgePlatformServices implements PlatformServices {

    @Override
    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public Path getGameDir() {
        return FMLPaths.GAMEDIR.get();
    }

    @Override
    public boolean isModLoaded(String modId) {
        ModList modList = ModList.get();
        if (modList.isLoaded(modId)) {
            return true;
        }
        String normalized = modId.replace('-', '_');
        return !normalized.equals(modId) && modList.isLoaded(normalized);
    }

    @Override
    public String getModVersion(String modId) {
        ModList modList = ModList.get();
        Optional<? extends ModContainer> container = modList.getModContainerById(modId);
        if (container.isEmpty()) {
            String normalized = modId.replace('-', '_');
            if (!normalized.equals(modId)) {
                container = modList.getModContainerById(normalized);
            }
        }
        return container
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLEnvironment.isProduction();
    }
}
