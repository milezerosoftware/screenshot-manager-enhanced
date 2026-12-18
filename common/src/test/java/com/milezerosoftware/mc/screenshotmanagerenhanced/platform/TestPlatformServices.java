package com.milezerosoftware.mc.screenshotmanagerenhanced.platform;

import java.nio.file.Path;

/**
 * Test implementation of {@link PlatformServices} discovered via {@link java.util.ServiceLoader}
 * during {@code :common:test} execution.
 */
public class TestPlatformServices implements PlatformServices {

    @Override
    public Path getConfigDir() {
        return Path.of("build", "test-config");
    }

    @Override
    public Path getGameDir() {
        return Path.of("build", "test-game");
    }

    @Override
    public boolean isModLoaded(String modId) {
        return "screenshot-manager-enhanced".equals(modId);
    }

    @Override
    public String getModVersion(String modId) {
        return "screenshot-manager-enhanced".equals(modId) ? "test-version" : "unknown";
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return true;
    }
}
