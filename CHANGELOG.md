# Changelog

## 1.0.0-1.21.11

- Initial public release for Minecraft `1.21.11` (Fabric).
- Added server-side bed destruction monitoring tied to active respawn beds.
- Added title/subtitle and sound alerts for affected players.
- Added server-wide broadcast message with bed name/color formatting.
- Added breaker attribution via `PlayerBlockBreakEvents.AFTER`.
- Added nearest-player fallback when direct breaker data is unavailable.
- Added safeguards to avoid repeated alerts until spawn is explicitly reset.
- Improved breaker-name coloring to use the breaker's actual respawn-bed color on server-authoritative paths when available.
- Added a server-presence handshake so client fallback mode does not conflict with server-side installs.
- Added client-only fallback detection for nearby tracked beds, including local title/sound/chat alerts.
- Added `Unknown` attribution fallback when no breaker can be identified.
