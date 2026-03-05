# Publishing Guide (Modrinth + CurseForge)

## 1. Pre-Release Checklist

- Update `gradle.properties`:
  - `mod_version` (base mod release number, e.g. `1.0.0`)
  - `minecraft_version` (target game version, e.g. `1.21.11` or `1.20.1`)
  - `java_version`
  - `loader_version`
  - `fabric_api_version`
- Update `CHANGELOG.md` with release notes.
- Verify `src/main/resources/fabric.mod.json` metadata:
  - description
  - contact URLs
  - dependency ranges
- Confirm full release version is correct:
  - generated version format is `<mod_version>-<minecraft_version>`
  - example: `1.0.0-1.21.11`
- Build and validate:

```powershell
./gradlew clean build
```

## 2. Artifacts To Upload

From `build/libs/`:

- `bed-destroyed-<version>.jar` (primary)
- `bed-destroyed-<version>-sources.jar` (optional; usually not uploaded to Modrinth/CurseForge release files)

## 3. Modrinth Release Settings

- Project title: `BED DESTROYED`
- Version number: match the built jar version (`<mod_version>-<minecraft_version>`)
- Game versions: match `minecraft_version` in `gradle.properties`
- Loaders: `Fabric`
- Environment:
  - Client: optional
  - Server: optional
- Recommended install target for full attribution accuracy: server side
- Dependencies:
  - `fabric-api` (required)
- Version changelog: copy from `CHANGELOG.md`.

## 4. CurseForge Release Settings

- Display Name / File Name Version: use built jar version (`<mod_version>-<minecraft_version>`)
- Game Version: match `minecraft_version` in `gradle.properties`
- Mod Loader: `Fabric`
- Java Version: match `java_version` in `gradle.properties`
- Relations:
  - Fabric API: Required Dependency
- Release type:
  - `Release` for stable builds
  - `Beta` / `Alpha` as needed
- Changelog: copy from `CHANGELOG.md`.

## 5. Suggested Listing Description

Use `README.md` as the base description for both platforms.

Add this compatibility note in both listings:

- Server install: full authoritative behavior (recommended).
- Client-only install: local fallback detection near tracked beds.
- No-conflict behavior: client fallback auto-disables when server has the mod.
- Limitation: exact other-player bed-color attribution requires server-side install.

## 6. Post-Release

- Tag release in git:

```powershell
git tag v<version>
git push origin v<version>
```

- Confirm project page dependency metadata is correct on both platforms.

## 7. Multi-Minecraft Release Workflow (Recommended)

For parallel support lines (for example `1.21.11` and `1.20.1`):

1. Keep the same base `mod_version` when behavior is equivalent (example: `1.0.0`).
2. Set `minecraft_version` to target each release line before building.
3. Update `java_version`, `loader_version`, and `fabric_api_version` to compatible values for that game version.
4. Build and upload each jar as a separate file/version on Modrinth and CurseForge.

Examples:

- `mod_version=1.0.0` + `minecraft_version=1.21.11` -> `1.0.0-1.21.11`
- `mod_version=1.0.0` + `minecraft_version=1.20.1` -> `1.0.0-1.20.1`
