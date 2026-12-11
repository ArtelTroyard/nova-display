# Platform client: Forge

`Forge` adapter for the client mod (Minecraft 1.18.2 to 1.20.1).

## Contents

- `Forge` entrypoint
- `Forge` metadata / resources / access transformers
- Loader-specific registration and wiring

## Boundaries

- Shared client logic belongs in `platform:client:common`
- `Fabric`- and `NeoForge`-specific code does not belong here

## Purpose

Build and connect `platform:client:common` to the `Forge` runtime.
