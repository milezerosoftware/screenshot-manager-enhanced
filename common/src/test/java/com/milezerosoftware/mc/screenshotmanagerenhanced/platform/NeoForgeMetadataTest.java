package com.milezerosoftware.mc.screenshotmanagerenhanced.platform;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class NeoForgeMetadataTest {

    private static final List<String> SUPPORTED_MC_VERSIONS = List.of(
            "1.21.11", "26.1.2", "26.2", "26.3", "26.4"
    );

    private static Path resolveRepoRoot() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (Files.isDirectory(cwd.resolve("versionProperties"))) {
            return cwd;
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.isDirectory(parent.resolve("versionProperties"))) {
            return parent;
        }
        fail("Could not locate repository root containing versionProperties/ from " + cwd);
        return cwd;
    }

    @Test
    void neoforgeModsTomlContainsRequiredMetadataAndDependencies() throws IOException {
        Path repoRoot = resolveRepoRoot();
        Path modsToml = repoRoot.resolve("neoforge/src/main/resources/META-INF/neoforge.mods.toml");
        assertTrue(Files.isRegularFile(modsToml), "Missing neoforge.mods.toml at " + modsToml);

        String content = Files.readString(modsToml);
        assertTrue(content.contains("modLoader=\"javafml\""), "Expected javafml modLoader");
        assertTrue(content.contains("modId=\"screenshot_manager_enhanced\""), "Expected NeoForge modId");
        assertTrue(content.contains("license=\"Apache-2.0\""), "Expected Apache-2.0 license");
        assertTrue(content.contains("${logo_property}=\"assets/screenshot-manager-enhanced/icon.png\""),
                "Expected parameterized logo/icon property pointing to shared icon asset");
        assertFalse(content.contains("logoFile="),
                "neoforge.mods.toml must not hardcode deprecated logoFile");
        assertTrue(content.contains("config=\"screenshot-manager-enhanced.client.mixins.json\""),
                "Expected client mixins config reference");
        assertTrue(content.contains("modId=\"neoforge\""), "Expected neoforge dependency");
        assertTrue(content.contains("modId=\"minecraft\""), "Expected minecraft dependency");
        assertTrue(content.contains("modId=\"yet_another_config_lib_v3\""), "Expected YACL dependency");

        Path iconPath = repoRoot.resolve("common/src/main/resources/assets/screenshot-manager-enhanced/icon.png");
        assertTrue(Files.isRegularFile(iconPath), "Referenced icon.png must exist at " + iconPath);
    }

    @Test
    void neoforgeBuildScriptSelectsIconFileForMc26PlusAndLogoFileForLegacy() throws IOException {
        Path repoRoot = resolveRepoRoot();
        Path buildGradle = repoRoot.resolve("neoforge/build.gradle");
        assertTrue(Files.isRegularFile(buildGradle), "Missing neoforge/build.gradle at " + buildGradle);

        String content = Files.readString(buildGradle);
        assertTrue(content.contains("\"logo_property\""),
                "Expected ProcessResources to configure logo_property input and expansion");
        assertTrue(content.contains(">= 26 ? \"iconFile\" : \"logoFile\""),
                "Expected MC major >= 26 to use iconFile and legacy versions to fall back to logoFile");
        assertFalse(content.contains("neoforge.warnings.logofile.hide"),
                "neoforge/build.gradle must not suppress logoFile dev warnings");
    }

    @Test
    void clientMixinsConfigAvoidsDuplicateMixinsEntries() throws IOException {
        Path repoRoot = resolveRepoRoot();
        Path mixinsJson = repoRoot.resolve("common/src/client/resources/screenshot-manager-enhanced.client.mixins.json");
        assertTrue(Files.isRegularFile(mixinsJson), "Missing client mixins config");

        String content = Files.readString(mixinsJson);
        assertTrue(content.contains("\"client\""), "Expected client mixin list");
        assertTrue(content.contains("\"ScreenshotRecorderMixin\""), "Expected ScreenshotRecorderMixin");
        assertTrue(content.contains("\"GameMenuScreenMixin\""), "Expected GameMenuScreenMixin");
        assertFalse(content.contains("\"mixins\""),
                "Client-only mixins must not be duplicated in the common \"mixins\" array");
    }

    @Test
    void neoforgeServiceLoaderRegistrationPointsToExistingImplementation() throws IOException {
        Path repoRoot = resolveRepoRoot();
        Path serviceFile = repoRoot.resolve(
                "neoforge/src/main/resources/META-INF/services/"
                        + "com.milezerosoftware.mc.screenshotmanagerenhanced.platform.PlatformServices");
        assertTrue(Files.isRegularFile(serviceFile), "Missing NeoForge PlatformServices META-INF/services file");

        List<String> providers = Files.readAllLines(serviceFile).stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();

        assertEquals(
                List.of("com.milezerosoftware.mc.screenshotmanagerenhanced.neoforge.NeoForgePlatformServices"),
                providers);

        Path implJava = repoRoot.resolve(
                "neoforge/src/main/java/com/milezerosoftware/mc/screenshotmanagerenhanced/neoforge/"
                        + "NeoForgePlatformServices.java");
        assertTrue(Files.isRegularFile(implJava), "Missing NeoForgePlatformServices.java at " + implJava);
    }

    @Test
    void allSupportedVersionPropertiesDeclareValidNeoForgeAndYaclVersions() throws IOException {
        Path repoRoot = resolveRepoRoot();

        for (String mcVersion : SUPPORTED_MC_VERSIONS) {
            Path propFile = repoRoot.resolve("versionProperties/" + mcVersion + ".properties");
            assertTrue(Files.isRegularFile(propFile), "Missing properties file for MC " + mcVersion);

            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(propFile)) {
                props.load(in);
            }

            String neoforgeVer = props.getProperty("neoforge_version");
            assertNotNull(neoforgeVer, "Missing neoforge_version in " + mcVersion);
            assertFalse(neoforgeVer.isBlank(), "Blank neoforge_version in " + mcVersion);

            String yaclNeoforgeVer = props.getProperty("yacl_neoforge_version");
            assertNotNull(yaclNeoforgeVer, "Missing yacl_neoforge_version in " + mcVersion);
            assertTrue(yaclNeoforgeVer.endsWith("-neoforge"),
                    "Expected yacl_neoforge_version to end with -neoforge in " + mcVersion + ": " + yaclNeoforgeVer);

            String buildsFor = props.getProperty("builds_for", "");
            List<String> loaders = Stream.of(buildsFor.split(","))
                    .map(String::trim)
                    .toList();
            assertTrue(loaders.contains("fabric"), "builds_for must include fabric in " + mcVersion);
            assertTrue(loaders.contains("neoforge"), "builds_for must include neoforge in " + mcVersion);
            assertEquals("fabric", props.getProperty("modrinth_mod_loaders"),
                    "modrinth_mod_loaders should remain intact for Fabric in " + mcVersion);
        }
    }

    @Test
    void commonSourcesContainNoNeoForgeDependencies() throws IOException {
        Path repoRoot = resolveRepoRoot();
        Path commonSrc = repoRoot.resolve("common/src");
        assertTrue(Files.isDirectory(commonSrc), "Missing common/src");

        List<String> violations = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(commonSrc)) {
            for (Path p : paths.filter(Files::isRegularFile).toList()) {
                Path rel = commonSrc.relativize(p);
                String relStr = rel.toString().replace('\\', '/');
                if (relStr.startsWith("test/")) {
                    continue;
                }
                if (relStr.endsWith("neoforge.mods.toml")) {
                    violations.add(relStr + " (neoforge.mods.toml belongs in neoforge/)");
                    continue;
                }
                if (relStr.endsWith(".java")) {
                    String content = Files.readString(p);
                    if (content.contains("net.neoforged.")) {
                        violations.add(relStr + " imports net.neoforged.*");
                    }
                }
            }
        }

        assertTrue(violations.isEmpty(), "common/ must remain loader-neutral, found violations: " + violations);
    }
}
