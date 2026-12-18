# Meteor Compatibility Layer (MCL)

MCL connects compatible Meteor add-ons to LiquidBounce. Toggle modules, set keybinds and change their settings in ClickGUI. Add-on panels and HUD elements appear under **Settings → Meteor Tabs** and **Settings → Meteor HUD**. This client-side layer does not include add-ons.

## Install

1. Use Minecraft 26.3, Java 25, Fabric Loader 0.19.5+ and LiquidBounce 0.43.1+.
2. Remove any previous copy of MCL and the original Meteor Client. They use the same Fabric ID, `meteor-client`.
3. Subscribe to Meteor Compatibility Layer in the LiquidBounce Marketplace or place the single release JAR in the profile's `mods` directory. Choose one installation method.
4. Install trusted Meteor add-ons for the same game version and their dependencies separately. Restart the game. Check `.addon list` for Meteor Compat.

## Compatibility and troubleshooting

Some APIs are incomplete. Hotwire can add compatible add-ons while the game is open. Restart after removing or replacing one. Hontun and Catppuccin conflict when loaded together. If an add-on fails, check `logs/latest.log` for MCL entries and test the add-on separately. Use only trusted add-ons, which run with the same access as the game. Follow the rules of the server you play on.

[Report bugs and incompatible add-ons on GitHub](https://github.com/ReAndrew/MeteorLBHook/issues/new?template=bug.yml). Include versions and reproduction steps. Remove secrets and personal information from log excerpts.

To uninstall, unsubscribe in the Marketplace or remove the manually installed JAR. Remove any add-ons that depend on MCL and restart.

## Release 26.3.2 for Minecraft 26.3

This build adds module and settings integration, Meteor tabs, HUD controls, short LiquidBounce error notifications, command registration and optional Hotwire discovery.

## Credits

Based on AC2LB and [Meteor Client](https://github.com/MeteorDevelopment/meteor-client). Integrates with [LiquidBounce](https://github.com/CCBlueX/LiquidBounce) and [Fabric](https://fabricmc.net/). Includes [Orbit 0.2.4](https://github.com/MeteorDevelopment/orbit/tree/0.2.4) and [Starscript 0.2.5](https://github.com/MeteorDevelopment/starscript/tree/0.2.5) under MIT. The layer is licensed under GPL-3.0-or-later. OpenAI Codex (GPT-6) assisted with development, testing and packaging.

## Source and build

[Source and build scripts](https://github.com/ReAndrew/MeteorLBHook) are available under the release tag. To build on Linux with JDK 25, Python 3, Bash, curl and unzip, start in a clean checkout and run

```sh
python3 .github/ci/fetch.py
bash build.sh --skip-tests
```

The output is `build/meteor-compat.jar`. The download script verifies the pinned dependencies in `.github/ci/deps.lock` and stores them in `../refs`. The build compiles MCL's Java sources first, then fills missing classes from the AC2LB compatibility library in `libs/meteor-classes`. See [Meteor's Java sources for Minecraft 26.3](https://github.com/MeteorDevelopment/meteor-client/tree/46e18de44e9c1eb6ca892ce1b8897b3db3c58e97/src/main/java/meteordevelopment/meteorclient) for the upstream implementation. The JAR includes the GPL in `LICENSE` and the shared MIT notice for both libraries in `META-INF/LICENSE-Orbit-Starscript.txt`.
