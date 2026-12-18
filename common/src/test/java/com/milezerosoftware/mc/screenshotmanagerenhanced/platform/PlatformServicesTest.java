package com.milezerosoftware.mc.screenshotmanagerenhanced.platform;

import com.milezerosoftware.mc.screenshotmanagerenhanced.ScreenshotManagerCommon;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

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

    @Test
    void commonSourcesContainNoFabricOrModMenuDependencies() throws IOException {
        assertEquals("screenshot-manager-enhanced", ScreenshotManagerCommon.MOD_ID);

        Path srcRoot = Path.of("src");
        assertTrue(Files.isDirectory(srcRoot), "Expected common/src directory at " + srcRoot.toAbsolutePath());

        List<String> violations = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(srcRoot)) {
            for (Path p : paths.filter(Files::isRegularFile).toList()) {
                Path rel = srcRoot.relativize(p);
                String relStr = rel.toString().replace('\\', '/');
                if (relStr.startsWith("test/")) {
                    continue;
                }
                if (relStr.endsWith("fabric.mod.json")) {
                    violations.add(relStr + " (fabric.mod.json belongs in fabric/)");
                    continue;
                }
                if (relStr.endsWith(".java")) {
                    String content = Files.readString(p);
                    if (content.contains("net.fabricmc.")) {
                        violations.add(relStr + " imports net.fabricmc.*");
                    }
                    if (content.contains("com.terraformersmc.modmenu.")) {
                        violations.add(relStr + " imports com.terraformersmc.modmenu.*");
                    }
                }
            }
        }

        assertTrue(violations.isEmpty(),
                "common/ must remain loader-neutral, found violations: " + violations);
    }
}
