package com.milezerosoftware.mc.screenshotmanagerenhanced.platform;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PlatformServicesTest {

    @Test
    void serviceLoaderResolvesSingletonInstance() {
        PlatformServices first = PlatformServices.getInstance();
        PlatformServices second = PlatformServices.getInstance();

        assertNotNull(first);
        assertSame(first, second);
        assertInstanceOf(TestPlatformServices.class, first);
    }

    @Test
    void platformServicesContractMethodsReturnExpectedValues() {
        PlatformServices services = PlatformServices.getInstance();

        assertEquals(Path.of("build", "test-config"), services.getConfigDir());
        assertEquals(Path.of("build", "test-game"), services.getGameDir());
        assertTrue(services.isModLoaded("screenshot-manager-enhanced"));
        assertFalse(services.isModLoaded("non-existent-mod"));
        assertEquals("test-version", services.getModVersion("screenshot-manager-enhanced"));
        assertEquals("unknown", services.getModVersion("non-existent-mod"));
        assertTrue(services.isDevelopmentEnvironment());
    }
}
