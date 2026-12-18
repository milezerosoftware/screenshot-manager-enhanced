package com.milezerosoftware.mc.screenshotmanagerenhanced.ci;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies CI workflow guardrails that prevent concurrent Maven Central 429 bursts,
 * JVM version mismatches, and deprecated Node 20 GitHub Actions usage.
 */
class CiWorkflowConfigTest {

    @Test
    void buildWorkflowEnforcesCacheWarmupThrottlingRetryAndModernActions() throws IOException {
        Path workflowPath = Path.of("../.github/workflows/build.yml").normalize();
        assertTrue(Files.isRegularFile(workflowPath), "Expected workflow at " + workflowPath.toAbsolutePath());

        String yml = Files.readString(workflowPath);

        assertTrue(yml.contains("prepare-and-test:"), "Workflow must include prepare-and-test cache warm-up job");
        assertTrue(yml.contains("needs: [get-versions, prepare-and-test]"),
                "Matrix build job must wait for prepare-and-test cache warm-up");

        Matcher maxParallelMatcher = Pattern.compile("max-parallel:\\s*(\\d+)").matcher(yml);
        assertTrue(maxParallelMatcher.find(), "Matrix build job must declare max-parallel throttling");
        int maxParallel = Integer.parseInt(maxParallelMatcher.group(1));
        assertTrue(maxParallel >= 1 && maxParallel <= 2,
                "max-parallel must be <= 2 to avoid Maven Central 429 rate-limits, got " + maxParallel);

        assertTrue(yml.contains("min_gradle_java=25"), "Workflow must enforce minimum JDK 25 for Loom 1.19.7");
        assertTrue(yml.contains("--refresh-dependencies"), "Workflow must retry transient Maven errors with --refresh-dependencies");
        assertFalse(yml.contains("@v4"), "Workflow must not use deprecated @v4 Node 20 actions");
    }
}
