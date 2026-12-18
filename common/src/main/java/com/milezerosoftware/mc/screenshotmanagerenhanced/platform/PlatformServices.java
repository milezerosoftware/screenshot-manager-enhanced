package com.milezerosoftware.mc.screenshotmanagerenhanced.platform;

import java.nio.file.Path;
import java.util.ServiceLoader;

/**
 * Platform abstraction for loader-specific services (config/game directories,
 * mod metadata, and environment queries).
 * <p>
 * Implementations are discovered via {@link ServiceLoader}.
 */
public interface PlatformServices {

    /**
     * Returns the resolved {@link PlatformServices} instance loaded via {@link ServiceLoader}.
     *
     * @return the active {@link PlatformServices} implementation
     * @throws IllegalStateException if no implementation is registered on the classpath
     */
    static PlatformServices getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * @return the directory where mod configuration files should be stored
     */
    Path getConfigDir();

    /**
     * @return the root game directory (e.g. {@code .minecraft})
     */
    Path getGameDir();

    /**
     * Checks whether a mod with the given ID is currently loaded.
     *
     * @param modId the mod identifier
     * @return {@code true} if the mod is loaded
     */
    boolean isModLoaded(String modId);

    /**
     * Returns the friendly version string for the given mod ID, or {@code "unknown"} if unavailable.
     *
     * @param modId the mod identifier
     * @return the mod version string
     */
    String getModVersion(String modId);

    /**
     * @return {@code true} if running in a development environment
     */
    boolean isDevelopmentEnvironment();

    final class Holder {
        private static final PlatformServices INSTANCE = ServiceLoader.load(PlatformServices.class)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No PlatformServices implementation found via ServiceLoader"));

        private Holder() {
        }
    }
}
