<a href="https://modrinth.com/mod/fabric-api" target="_blank">
  <img src="https://i.imgur.com/OBp7tUT.png" alt="Requires Fabric API" width="150"/>
</a>

&nbsp;

<p align="center">
  <img src="src/main/resources/assets/bed-destroyed/icon.png" alt="BED DESTROYED icon" width="140"/>
</p>

&nbsp;

# BED DESTROYED

your bed got popped. everyone hears about it.

Fabric mod that tracks bed destruction and turns it into a full drama moment.

### Release Versioning

Builds use `<mod_version>-<minecraft_version>` for release files.

- `1.0.0-1.21.11`
- `1.0.0-1.20.1`

### Features

When your active spawn bed gets broken, it:

- slams a `BED DESTROYED!` title on screen
- tells you that you will no longer respawn
- plays a dragon growl for extra pain
- posts a server-wide bed destruction message
- colors breaker names with the breaker's own respawn-bed color when available
- uses direct breaker tracking when available
- falls back to nearest-player logic if direct attribution is missing
- prevents repeat spam until spawn is set again

&nbsp;

### Requirements

- Minecraft `1.21.11`
- Fabric Loader `0.18.4+`
- Fabric API `0.141.2+1.21.11` (or compatible newer for 1.21.11)
- Java `21`

### Side Support

- Server: Full authoritative mode (recommended)
- Client: Optional fallback mode when server does not have the mod

When installed server-side, alerts are authoritative and accurate for breaker bed-color attribution.  
When installed client-only, fallback detection works locally while you are near tracked beds (no server conflicts).

Client-only limitation: exact breaker bed-color for other players is not available from vanilla sync data, so breaker names stay red in fallback mode.

&nbsp;

### Installation

1. Install Fabric Loader for `1.21.11`.
2. For full server mode: put this mod jar + Fabric API in the server `mods` folder.
3. For client-only fallback mode: put this mod jar + Fabric API in your client `mods` folder.
4. Start game/server.

### "Who Broke It?" Logic

- First choice: direct player break tracking.
- Fallback: nearest player around the destroyed bed position.

### Build From Source

```powershell
./gradlew build
```

Artifacts are generated in `build/libs/`.

### License

`CC0-1.0` (see `LICENSE`).
