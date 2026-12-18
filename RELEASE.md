# Release Guide

## Prerequisites & Active Targets

* **Supported Minecraft Versions:** Active targets are configured in `versionProperties/` (`1.21.11`, `26.1.2`, `26.2`, `26.3`, `26.4`).
* **JDK Requirement:** JDK 25+ is required to run Gradle and Fabric Loom `1.19.7` (Minecraft `1.21.11` still compiles with `--release 21`, while `26.x+` compiles with `--release 25`).

## Multi-Loader Build Matrix & Current Publishing Scope

Local Gradle tasks support both **Fabric** and **NeoForge**:

```bash
# Build all active MC versions for both Fabric and NeoForge
./gradlew buildAllAll --no-daemon

# Build a single loader across all active MC versions
./gradlew buildAllFabric --no-daemon    # -> fabric/build/libs/screenshot-manager-enhanced-<version>-<mc_ver>.jar
./gradlew buildAllNeoForge --no-daemon  # -> neoforge/build/libs/screenshot-manager-enhanced-neoforge-<version>-<mc_ver>.jar
```

> [!NOTE]
> `publishRelease` in `gradle/release.gradle` runs `./gradlew buildAllAll -PskipSources=true --no-daemon` and publishes **both Fabric and NeoForge** JARs to GitHub Releases and Modrinth (`vX.Y.Z+<mc>-fabric` and `vX.Y.Z+<mc>-neoforge`). Automated CurseForge publishing is tracked in [#88](https://github.com/milezerosoftware/screenshot-manager-enhanced/issues/88).

## TL;DR Quick Reference

``` text
┌──────────────────────────────────────────────────────────────┐
│                    TWO-PHASE RELEASE WORKFLOW                │
├──────────────────────────────────────────────────────────────┤
│  PHASE 1: PREPARATION (on feature/main)                      │
│  1. ./gradlew prepareRelease                                 │
│     - Auto-detects version bump (SemVer)                     │
│     - Synthesizes changelog from git commits                 │
│     - Creates release/vX.Y.Z branch & commits version        │
│     - Pushes and opens GitHub Pull Request targeting main    │
│  2. Review and merge the Pull Request on GitHub              │
│                                                              │
│  PHASE 2: PUBLISHING (on main after merge)                   │
│  3. git checkout main && git pull                            │
│  4. ./gradlew publishRelease                                 │
│     - Builds release artifacts for all MC versions           │
│     - Tags git release and pushes tag                        │
│     - Creates GitHub Release in DRAFT with JARs attached     │
│     - Uploads all artifacts to Modrinth via API              │
│     - Promotes GitHub Release from Draft to Published        │
│                                                              │
│  SAFE TESTING:                                               │
│  Run any step with -PdryRun=true to simulate safely!         │
└──────────────────────────────────────────────────────────────┘
```

---

## Step-by-Step Release Instructions

### Phase 1: Prepare Release (`prepareRelease`)

Run the guided preparation task:

```bash
# Dry-run first if you want to inspect without creating branches or PRs:
./gradlew prepareRelease -PdryRun=true

# Real execution:
./gradlew prepareRelease
```

The task will interactively:
1. Detect unreleased commits since the last release tag.
2. Propose the next semantic version (`Major`, `Minor`, or `Patch`) with manual override option.
3. Automatically categorize commits into Keep a Changelog format (`### Added`, `### Changed`, `### Fixed`, `### Internal`).
4. Checkout a `release/vX.Y.Z` branch, update `gradle.properties` and `CHANGELOG.md`, commit, and push.
5. Open a GitHub Pull Request to `main`.

### Merging the PR

Review the Pull Request on GitHub and merge it into `main`. **No commits are made directly to `main`**, keeping branch protections completely intact.

### Phase 2: Publish Release (`publishRelease`)

Once the PR is merged:

```bash
# 1. Switch to main and pull the merged changes
git checkout main
git pull

# 2. (Optional) Run in dry-run mode to verify all gates without publishing
./gradlew publishRelease -PdryRun=true

# 3. Run the live release
./gradlew publishRelease
```

The task will:
1. Verify working tree is clean and on `main`.
2. Extract the approved changelog notes for this version.
3. Build release JARs for all configured Minecraft versions and loaders via `./gradlew buildAllAll -PskipSources=true --no-daemon`.
4. Create the git tag and push it to origin.
5. Create a **GitHub Release in DRAFT mode** and attach all generated Fabric and NeoForge JARs.
6. Publish all Fabric and NeoForge JARs directly to **Modrinth** (`vX.Y.Z+<mc>-fabric` and `vX.Y.Z+<mc>-neoforge`) using their v2 API.
7. Flip the GitHub Release from **Draft** to **Published**.

---

## Dependency Configuration

Dependencies and platform settings are defined on a per-Minecraft-version basis in `versionProperties/<mc_ver>.properties` (for example, `26.3.properties`):

```properties
java_version=25
minecraft_version=26.3
loader_version=0.20.1
loom_version=1.19.7
fabric_version=0.169.4+26.3
yacl_version=3.9.12+26.3-fabric
modmenu_version=21.0.3
neoforge_version=26.3.0.119
yacl_neoforge_version=3.9.12+26.3-neoforge
builds_for=fabric,neoforge
ui_version=26-3

modrinth_slug=screenshot-manager-enhanced
modrinth_id=xs5bRkXn
modrinth_game_versions=26.3
modrinth_mod_loaders=fabric
modrinth_required_dependencies=modmenu, yacl
```

---

## Configuration & Environment Variables (`.env`)

The release manager supports loading credentials and flags from a local `.env` file in the project root. The file is excluded from version control via `.gitignore`.

### Available `.env` Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `MODRINTH_TOKEN` | Production Modrinth Personal Access Token (with `VERSION_CREATE` scope) | *None* |
| `MODRINTH_STAGING_TOKEN` | Token for Modrinth Staging Sandbox (`https://staging-api.modrinth.com`) | Falls back to `MODRINTH_TOKEN` |
| `MODRINTH_STAGING` | Route Modrinth uploads to staging sandbox (`true` / `false`) | `false` |
| `MODRINTH_DRAFT` | Upload version with `status: "draft"` instead of `status: "listed"` | `false` |

### Setting Your Token
You can provide your token in one of three ways:
1. **Local `.env` file (recommended)**:
   ```properties
   MODRINTH_TOKEN=mrp_xxxxxxxxxxxxxxxxxxxx
   ```
2. **Environment variable**:
   ```bash
   export MODRINTH_TOKEN="mrp_xxxxxxxxxxxxxxxxxxxx"
   ```
3. **Gradle property**:
   ```bash
   ./gradlew publishRelease -PmodrinthToken="mrp_xxxxxxxxxxxxxxxxxxxx"
   ```

*Note: The task validates authentication against the Modrinth API (`GET /v2/user`) up front before compiling artifacts or creating tags.*

---

## Sandbox & Test Modes

The release workflow provides multiple levels of safe testing:

### 1. Dry-Run Mode (`-PdryRun=true`)
Simulates the entire workflow without making git commits, tags, pushes, GitHub releases, or Modrinth uploads:
```bash
./gradlew publishRelease -PdryRun=true
```

### 2. Modrinth Staging Sandbox (`-PmodrinthStaging=true`)
Directs API uploads to the Modrinth Staging API (`https://staging-api.modrinth.com`):
```bash
./gradlew publishRelease -PmodrinthStaging=true
```

### 3. Modrinth Draft Testing Mode (`-PmodrinthDraft=true`)
Uploads version artifacts with `status: "draft"` instead of `status: "listed"`. The version appears in your Modrinth project dashboard for verification and manual inspection without being publicly listed to players:
```bash
./gradlew publishRelease -PmodrinthDraft=true
```

---

## Troubleshooting & Resumability

### Resumable Workflow
If a release fails midway (for instance, network timeout or API error during Modrinth upload after creating the Git tag and GitHub draft release):
1. Fix the underlying issue (e.g. update token in `.env`).
2. Re-run `./gradlew publishRelease`.
3. The release manager detects the existing Git tag and GitHub draft release, skips duplicate creation, and smoothly resumes uploading to Modrinth and publishing the release!

### Common Errors

| Error | Solution |
|-------|----------|
| `Modrinth token authentication failed` | Check `MODRINTH_TOKEN` in `.env`. Ensure token has `VERSION_CREATE` scope. |
| `Invalid character '-' in base62 encoding` | Ensure `modrinth_id` in `versionProperties/` uses the Base62 project ID (`xs5bRkXn`), not the hyphenated slug. |
| `Tag already exists locally` | If the release is already published on GitHub, bump the version via `prepareRelease`. If it is a draft release, `publishRelease` will automatically resume. |
| `Working tree is dirty` | Commit or stash any uncommitted changes before releasing. |

---

## Adding a New Minecraft Version

Before creating a release that includes a new Minecraft version (e.g., `26.4`):

1. **Create Properties File**: Add `versionProperties/<mc_ver>.properties` defining dependencies for both Fabric (`fabric_version`, `loader_version`, `loom_version`, `yacl_version`, `modmenu_version`) and NeoForge (`neoforge_version`, `yacl_neoforge_version`, `builds_for=fabric,neoforge`), along with `java_version` and `ui_version`. (`neoforge/build.gradle` automatically maps `logo_property` to `iconFile` for MC `26+` and `logoFile` for `< 26`.)
2. **Version Bridges**: If the new MC version has API changes, provide the appropriate version-specific implementations (under `common/src/client/java-<ui_version>/`).
3. **Verify Locally**:
   ```bash
   # Run tests for the version
   ./gradlew :common:test -Pmc_ver=<mc_ver> --no-daemon

   # Build Fabric and NeoForge artifacts for the version
   ./gradlew :fabric:build -Pmc_ver=<mc_ver> --no-daemon
   ./gradlew :neoforge:build -Pmc_ver=<mc_ver> --no-daemon

   # Verify all configured versions and loaders build together
   ./gradlew buildAllAll --no-daemon

   # Optional client smoke tests
   ./gradlew :fabric:runClient -Pmc_ver=<mc_ver> --no-daemon
   ./gradlew :neoforge:runClient -Pmc_ver=<mc_ver> --no-daemon
   ```

---

## FAQ

**Q: Do I need to manually update release workflows when adding a Minecraft version?**  
No. The release and build workflows automatically scan `versionProperties/*.properties` dynamically to discover all supported versions (versions `>= 26.0` and `>= 1.21.11` without `build_disabled=true`).

**Q: Can I test without publishing?**  
Create a pre-release tag like `v1.0.0-rc1`. It will still publish, but marked as pre-release.

**Q: What if I forget to update the changelog?**  
The upload works but shows "No changelog provided" on platforms.

**Q: How do I disable a version from automated builds or releases?**  
Add `build_disabled=true` to the respective `versionProperties/<mc_ver>.properties` file.
