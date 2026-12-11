# Contributing

Contributions to Nova Display are welcome, whether that's a bug fix, a new feature or a docs improvement.

## How to contribute

1. **Fork the repository** and make your changes on a separate branch.
2. **Follow the existing code style and structure.**
3. **Test your changes** and check they don't break existing features.
4. **Open a pull request** that describes the change and links any related issues.

### Version policy

Patch releases (the last number goes up) carry fixes only; minor releases (the middle number goes up) bring new
features. Tags have no leading `v`.

| Version example   | Display name      | GitHub               | Notes                                    |
|-------------------|-------------------|----------------------|------------------------------------------|
| `X.Y.Z-dev`       | `X.Y.Z Developer` | Build artifacts only | Work in progress; nothing published      |
| `X.Y.Z-preview.1` | `X.Y.Z Preview 1` | Pre-release          | Numbered previews are public test builds |
| `X.Y.Z`           | `X.Y.Z Release`   | Release              | Stable release                           |

### Tips

- Keep commits focused, and write messages roughly in the [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) style.
- Make sure your change builds and runs on **every client loader** (Fabric, NeoForge, Forge) and **every server
  platform** (Paper, Folia).
- Update the docs (`README.md`, `docs/wiki/`) when a change adds or alters a feature.
- Respect the project's [LGPL-3.0 license](../LICENSE) and the [code of conduct](CODE_OF_CONDUCT.md).

Thanks for helping make Nova Display better.

## Useful links

- Fabric: https://fabricmc.net/develop/
- Fabric Loom: https://maven.fabricmc.net/fabric-loom/fabric-loom.gradle.plugin/
- NeoForge Moddev: https://plugins.gradle.org/plugin/net.neoforged.moddev
- NeoForge Client: https://neoforged.net/
- Quilt: https://github.com/QuiltMC/quilt-loader/tags
- Paper: https://jd.papermc.io/paper/26.3/
