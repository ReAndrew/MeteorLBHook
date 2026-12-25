# MCL — a Meteor compatibility layer for LiquidBounce

MCL loads Fabric addons with the `meteor` entrypoint, registers their modules in LiquidBounce and passes game events to them through Orbit. In Fabric, the layer takes the identifier `meteor-client`, version `26.3.2`.

[Download MCL](https://github.com/ReAndrew/MeteorLBHook/releases/latest) · [English guide](src/main/resources/META-INF/MCL.md) · [GitHub Actions](https://github.com/ReAndrew/MeteorLBHook/actions/workflows/ci.yml) · [Compatibility](TODO.md#проверка-аддонов)

**Found a bug or an incompatible addon?** [Create an Issue](https://github.com/ReAndrew/MeteorLBHook/issues/new?template=bug.yml). Include the versions and steps to reproduce. Remove tokens, personal data and IP addresses from log excerpts. You may write in Russian.

## Installation

1. Prepare a Minecraft 26.3 profile with Java 25, Fabric Loader 0.19.5 or newer and LiquidBounce 0.43.1 or newer. The test profile used Loader 0.20.1, Fabric API 0.169.4+26.3 and Fabric Language Kotlin 1.14.1.
2. Remove the original Meteor Client and previous MCL versions from the profile. They share the same Fabric identifier. Copy **one** JAR from the [release](https://github.com/ReAndrew/MeteorLBHook/releases/latest) into `mods/` next to LiquidBounce. Once it is approved in the [LB catalog](https://liquidbounce.net/resources?type=Addon), you can install MCL with `.marketplace subscribe 964`. When subscribing, remove any manually installed MCL from `mods/`.
3. Add trusted addons for this game version, along with their dependencies. Addons run as ordinary mods with the client's permissions. The test JARs and the `refs` folder are not needed to install the layer.

### Connecting through Hotwire

After replacing MCL, restart the client once. Already installed addons will load at startup. If the profile has [Hotwire](https://github.com/dearIrene/hotwire-public/blob/main/API.md), you can use it to add new addons while the game is running. Hotwire is installed separately.

When Hotwire finishes installing and returns to the `READY` state, MCL registers the new `meteor` entrypoints and refreshes the ClickGUI. If Hotwire has postponed the installation until the next launch, restart the client. Removing an addon or changing its version also requires a restart. After an addon is disabled in Hotwire, modules it has already created may remain active until you exit.

Connecting Meteorist `26.3-2` from the main menu was tested in a separate client with Hotwire `0.9.8.2-beta`. 38 modules and three HUD elements from the addon appeared in MCL. Five Fabric profiles additionally check that repeated discovery does not create duplicate modules, settings or tabs.

## Controls

- Open the LiquidBounce ClickGUI. Addon categories appear next to the LB categories. LB displays and saves the settings, binds, tooltips and configuration.
- `Render` contains two MCL modules, both disabled by default. `better-tooltips` adds tooltips and container previews. Hold left Alt for a preview, or press the middle mouse button for the standard LB window. In creative mode, item copying is kept by default. `item-highlight` highlights slots containing selected items.
- `break-indicators` also appears in `Render` if an addon adds settings and a render handler to it. A [separate Meteor Plus mixin](playtest/06/reports/break-indicators.log) has been tested.
- Module binds are synchronized with LB. `Hold` mode corresponds to Meteor's `toggleOnBindRelease`. Coordinate fields have a `Locate` button. It fills in the position of the block under the crosshair or of the player.
- Addon tabs are found in `Settings → Meteor Tabs`, including `Quick Settings` for Numby Hack and [Hontun](playtest/06/reports/cef/clickgui-hontun.png). Module widgets appear in the `Meteor Widgets` group after you join a world.
- When an addon opens a separate window, its elements are available in `Settings → Meteor / <title>` until the ClickGUI is closed. For a window without a title, the group is called `Meteor Window`.
- The `OkPrompt` and `YesNoPrompt` confirmation windows use the standard Minecraft dialog. If a prompt has an ID, choosing "don't show again" applies until the end of the session.
- For an individual setting and for `ModuleScreen`, MCL creates a temporary panel. It changes the module's original settings. Values copied through the clipboard can be pasted into a module with the same name. The panel is deleted when closed.
- Addons can look up modules by LB aliases. For example, `AutoLogin` and `AutoRegister` give access to `AutoAccount`. When names collide, the addon's exact name takes priority, so `auto-login` from Meteorist remains a separate module.
- Accounts and proxies are opened in LB's AltManager and ProxyManager. Addons can access the name, UUID and type of an already loaded profile, as well as the address, port and state of SOCKS5. HTTP proxies are not shown, since the Meteor API has no such type. Proxy tokens and credentials stay with LB. New entries created by addons are stored separately in memory.
- If an addon extends BetterChat, its settings appear in `BetterChat → Meteor`. This group is disabled by default.
- `NoRender` reads the `AntiBlind` flags. Settings added to it by an addon appear in `AntiBlind → Meteor`. `AutoEat` controls only the `SmartEat → AutoEat` group. For it to work, SmartEat itself must be enabled.
- `InventoryTweaks.mouseDragItemMove()` reads the state of the standard ItemScroller. LB handles Shift-dragging.
- An addon button looks like a toggle. Each change triggers the action once. For buttons marked `toggle twice`, switch the value twice within five seconds. Actions are not saved to the configuration.
- For Discord, enable RichPresence in LB and the `Settings → RichPresence → Meteor` group. If Numby is installed, disable `numby-details` to use your own lines. Set the text in `line-1-messages` and `line-2-messages`. An empty list leaves the corresponding LB line in place. LB keeps control of the Discord connection, application, buttons, images and timestamp. Disabling the group restores the LB text.
- Commands use the LB prefix. On a conflict, `meteor-` is added, for example `.meteor-clear`.
- On an addon error, Notifier shows `MCL Addon Error`; on an LB integration error, `MCL LB Error`. An example message is `ERROR: NullPointerException. check logs`. Details are in `logs/latest.log`. An identical error is suppressed for one minute. Notifications are shown after you join a world.

### Meteor HUD

Enable the element you need in `Settings → Meteor HUD`. The settings are part of the LB theme, while the elements themselves stay on the game overlay. For `numby-text` and `meteorist`, choose a ready-made option in `Presets` or enter text with Starscript in `text`. An element with empty text is hidden. For manual placement, enable `Custom Position` and set the anchor and offsets in GUI pixels. Use negative offsets from the right and bottom. When manual positioning is disabled, MCL places the elements in a column on the left.

The `.meteorhud list`, `.meteorhud add <name>` and `.meteorhud remove <name>` commands control the same instances as the LB toggles. For example, `.meteorhud add lag-notifier` enables the lag indicator. It is hidden while the connection is normal.

LB saves the parameters of one element of each type. Copies that an addon creates itself through `Hud.add` with coordinates live separately. MCL calls `tick` once per game tick and draws active elements every frame. There is no dragging in the LB HUD editor.

After you select a preset, change the number of lines with a widget button or register a new HUD element, MCL refreshes the ClickGUI page. The scroll position may reset. Ordinary typing in a field does not cause a reload.

## What has been tested

test8 fixes the launch of Wayclef 0.9.0-beta.7. Both redirects from its mixins were applied. Importing settings by the old name `soprano-navigation`, the `wayclef-navigation` module and the `wayclef` command were tested. The camera is controlled by FreeCam from LB. The test did not cover in-world navigation.

### Test set

The command `python3 .github/ci/fetch.py --addons-only` downloads ten original JARs into `MODS_TO_CHECK/` and verifies their SHA-256. These are nine different addons. **The two Meteorist versions must be tested one at a time.** Dino Printer additionally requires [Litematica 0.29.2](https://modrinth.com/mod/litematica/version/wY6SgUwn) and [MaLiLib 0.30.3](https://modrinth.com/mod/malilib/version/231JjEDd). Dino Printer's dependencies are not included in the set.

After building, `bash tests/addons.sh folder` checks the bytecode of all JARs in this folder without running them. Results are in `build/folder/`. It checks API references, mixin selectors, direct calls to stubs and event sources. The check in Actions uses only the versions pinned in the repository. A full game launch and the Hotwire tests are run separately.

### LiquidBounce profiles

The test version of LiquidBounce is `0.43.1+26.3`, official build snapshot No. 68. The SHA-256 of `../refs/deps/LiquidBounce.jar` is `5d9182ddc91e29f0ce1f4b66f4e777fb562dbf63fb9367db9d99ded8489a95ba`. The LB sources used to cross-check the theme are in `../refs/LiquidBounce`, commit `43a2a7e8e`. The tests do not use files from the game profile.

| Fabric set | Modules | Module settings | ClickGUI elements |
| --- | ---: | ---: | ---: |
| No addons | 2 | 11 | 15 |
| Numby Hack 2.9.1 | 26 | 194 | 215 |
| Meteorist 26.3-1 | 39 | 510 | 617 |
| Meteorist 26.3-2 | 40 | 518 | 627 |
| Numby Hack and Meteorist 26.3-2 | 64 | 701 | 828 |

The numbers include the two MCL modules. The addons in the last row have 62 modules, 690 settings and seven HUD elements of their own. MCL also has `lag-notifier`. Eight [Meteor HUD](playtest/06/reports/cef/clickgui-hud.png) groups, 11 text presets and changes to the [Walkerist queue](playtest/06/reports/cef/clickgui-walker.png) are checked separately. The in-game test checks toggling `confetti`, a bind, the Quick Settings button, the RichPresence group, commands, notifications, text rendering and that a Meteorist setting persists across a restart.

The standard Svelte theme is tested in the [embedded Chromium](playtest/06/reports/cef/client.log) and in [Firefox](playtest/06/reports/verify-all.log). When both lines are entered in the ClickGUI, the LB client sends them through a Unix socket to a test Discord IPC receiver. The test checks that images, buttons and the timestamp are preserved, and that the original status is restored. Display in real Discord and the behavior of each individual game module have not been tested yet.

In seven tested JARs, all direct references found to Meteor and Discord IPC classes, fields and methods resolved. Meteor class names in `@Mixin` annotations are checked as well. Hontun, Meteor Plus and Meteor Rejects have gaps. The [per-addon table](TODO.md#проверка-аддонов) shows the results of both stages. The presence of a class does not guarantee that a mixin will apply successfully.

test6 fixes the [test5 crash on the first frame](playtest/06/reports/test5-frame-repro.log). Hontun 1.1.0 looked up the private method `MeteorRenderPipelines.add(RenderPipeline)` through `getDeclaredMethod`. This method has been added to MCL, and the reference check now also recognizes this kind of lookup by a constant name and a list of class literals. [Result before](playtest/06/reports/test5-lookup.log) · [Result after](playtest/06/reports/links.log).

For Hontun, 952 of 952 classes loaded without initialization. In a [separate profile](playtest/06/reports/hontun-gui.log) and [with Numby and Meteorist](playtest/06/reports/cef/client.log), the original `hontun-gui.mixins.json` was loaded. It contains 26 Meteor mixins and five client mixins, including `MinecraftRenderFrameMixin`. The [Hontun tab](playtest/06/reports/cef/clickgui-hontun.png) offers 17 controls. Toggling `light-mode` changes the addon setting. The LiquidBounce theme remains active. Minecraft compiled two `ROUNDED_UI` shaders and drew [two rectangles](playtest/06/reports/rounded-ui.png). Rounding, offset and clipping were checked in the screenshot. The full Hontun was not run. In test6 the `ServerCommand` target was missing. Since test9, a Hontun request to sign in through Microsoft opens a confirmation for the standard LB login. The addon receives a cancellation result.

For some classes of Meteorist, Meteor Plus and Meteor Rejects, the test environment lacks external dependencies, including Minescript, Xaero, the full version of Baritone, ExploitPreventer and SeedCrackerX. The extended check `bash tests/addons.sh all` exits with code 1.

## Limitations

API support is partial. In test9, 14 methods with a `StubLog` call remain out of the previous 97. These are 13 InfinityMiner methods and `MicrosoftLogin.login(String)`. The counter does not cover all limitations.

- `Modules.getAll()` lists only modules registered through the layer. As a result, `keybinds` from Meteorist does not show all LB binds. For a complete list, use the standard [Binds](playtest/06/reports/cef/notice-addon.png) widget. Both the Click GUI and a Numby module are visible in the upper left corner of the screenshot.
- Registered GUI pipelines support triangles with the `POS2`, `POS2_COLOR` and `POS2_TEXTURE_COLOR` formats, uniform buffers and a single texture. During GUI extraction, these commands are executed on top of the interface, in the main framebuffer. Minecraft's cache handles compilation and LB handles vertex upload.
- Custom drawing of Meteor themes, additional render targets and the Meteor HUD layout editor are not reproduced. LB handles color picking. For `WHueQuad` and `WBrightnessQuad`, only the classes are kept for compatibility.
- Enabling and binding `Notebot` are tied to LB. `Note` and `Song` are available for notes and songs. NBS selection and playback are tied to Notebot in LB. Local preview supports pause and resume. When playing on blocks, the song starts from the beginning after a pause. LB determines the render and block settings.
- Flight uses Fly, while NoFall and AntiHunger use the LB modules of the same names. AntiBounce handles bouncing. Rotations go through RotationManager.
- If Baritone is present, MCL uses its API. Without it, AutoWalk is available for movement. The build does not include Baritone.
- `FakePlayerEntity` uses LB's local IDs and the default skin. The addon controls the spawning and removal of copies. They are not added to the LB command's list.
- Waypoints keep their UUID, coordinates and dimension when written to and read from NBT. The list lives in memory; there is no automatic saving to disk or waypoint rendering yet.
- Accounts and proxies are connected through the standard LB managers. MCL does not expose tokens and does not check proxy connections.
- Exclusions from the food list in the `AutoEat` API apply only to `shouldEat()` queries. For the off hand, LB does not indicate who initiated the action. In this case the `eating` state is estimated from the item type and the hunger threshold.
- `FontUtils` supports Inter Regular and Bold from LB resources and reads an explicitly selected file. There is no automatic scanning of font folders.
- Loader failures and mixin application failures can occur before Notifier starts. In that case, look for the first cause of the failure in `logs/latest.log`.

## GitHub Actions

On every push, pull request and manual run from the Actions tab, the [MCL check](.github/workflows/ci.yml) builds the mod on Java 25, checks the API, widgets, notifications and compatibility of the ten JARs from the [version list](.github/ci/fixtures.lock), and runs five isolated Fabric profiles with Numby and two versions of Meteorist. The `MCL-26.3-<number>` artifact contains the tested JAR and its SHA-256.

To disable a stage, add an empty file with the exact name to the commit, in the repository root next to `build.sh`. To re-enable it, delete the file in the next commit.

| Files in root | Tests | Artifact |
| --- | --- | --- |
| No flags | Yes | Yes |
| `skipTests` | Skipped | Yes |
| `skipBuild` | Yes, on a temporary build | No |
| Both files | Skipped | No, dependencies are not downloaded |

In a fresh copy of the project, run `python3 .github/ci/fetch.py --tests` and then `bash tests/run.sh`. To build without tests, `python3 .github/ci/fetch.py` and `bash build.sh --skip-tests` are enough. The script verifies the SHA-256 of every input file. The sibling directory `../refs` must be empty or already contain exactly these versions. CI uses the official Minecraft client. In-game, Hontun and Chromium tests require additional local resources.

## Building and testing

Commands are run from `layer/`. Building requires Java 25, the libraries in `libs/` and `../refs/deps/`, and the API in `../refs/hotwire/hotwire-core.jar`. The API is used during compilation and is not included in the layer JAR. Fabric tests require the resources in `../refs/`, Linux and Bubblewrap. Xvfb and Mesa are used to run the client. Test profiles are created in `build/` with external networking disabled and are deleted on exit. Links to `playtest/` point to local reports and screenshots that are not part of the repository.

```bash
bash build.sh
GRADLE_USER_HOME="$PWD/../refs/gradle" gradle --offline --no-daemon build
bash tests/run.sh
bash tests/run.sh theme
bash tests/cef-assets.sh
bash tests/run.sh cef
bash tests/profiles.sh
bash tests/client.sh vanilla break-indicators
bash tests/hontun-pipeline.sh
bash tests/client.sh vanilla client hontun-gui
bash tests/client.sh both cef hontun-gui
```

The first command produces `build/meteor-compat.jar`, the second `build/libs/meteor-compat-26.3.2.jar`. For a byte-for-byte comparison, add `--rerun-tasks` to Gradle. With incremental compilation, the argument names of anonymous classes may differ in the debug information. The `run.sh` script builds the layer, checks the main addons and launches five Fabric profiles. The `theme` mode requires Firefox and geckodriver. For the `cef` mode on Linux x86_64, run `bash tests/cef-assets.sh` once. The script gets Chromium from the LB resource repository into `../refs/cef` and verifies the SHA-256.

Both modes add a singleplayer world with two addons and a restart with the same settings. ClickGUI screenshots and the `output.log`, `theme.log`, `discord.log` and `restart.log` logs are left in `build/client-both-theme/` or `build/client-both-cef/`. Errors labeled `MCL_EXPECTED` are triggered deliberately in the addon and LB hook tests. Several simultaneous exceptions of the same type from an addon produce one notification. A separate notification comes from LB.

The command `bash tests/client.sh vanilla break-indicators` extracts one original mixin from Meteor Plus and attaches it to a temporary profile. The addon's entrypoint and its other mixins are not loaded.

The `bash tests/hontun-pipeline.sh` script checks the creation of `ROUNDED_UI` without launching Minecraft. To reproduce the `NoSuchMethodException`, pass the old file as an argument: `bash tests/hontun-pipeline.sh playtest/05/meteor-compat-26.3.2-test5.jar`. If a local copy of Hontun is present, `tests/run.sh` also runs this test against the current build.

The `hontun-gui` parameter tests the [widgets](tests/hontun-gui/HontunGuiProbe.java) and [rectangles](tests/hontun-gui/HontunRoundedProbe.java) in Minecraft. The script verifies the SHA-256 of `../refs/hontun-1.1.0-26.3.jar` and copies the [graphics classes, shaders and fonts](playtest/06/reports/gui-inputs.log) into the profile. The test itself creates `HontunGuiTheme` and calls `HontunTab.register()`. In the test harness, the `Hontun` class has only the `THEME` field, and `HontunGeo.setEnabled` does nothing. The Hontun and DraggableLists entrypoints are not run. The test classes are not included in MCL.

The `profiles.sh` script requires a ready `build/meteor-compat.jar`. In a singleplayer world, it checks a clean profile, Numby and each of the two Meteorist versions separately. A single run can be repeated with `bash tests/rpc.sh both` or `bash tests/client.sh both theme`.

The command `bash tests/addons.sh all` runs extended diagnostics. It returns code 1 on API gaps, missing optional classes or direct calls to stubs. Reports are in `build/links.log`, `build/mixins.log`, `build/addons.log` and `build/addons/*.log`. The `core` mode tolerates only the known absence of the JobControl class in Meteorist's optional Minescript integration.

## What was found in the Donut Addon history

The `dev.donut.addon.mv.compat` package appeared in commit `92601bc`. In snapshot `a4c311f`, [DonutAddon](../refs/donut-addon/src/main/kotlin/dev/donut/addon/DonutAddon.kt) registers its own modules, listeners and HUD in LB. Its [MeteorClient](../refs/donut-addon/src/main/java/dev/donut/addon/mv/compat/MeteorClient.java) class gives the ported sources access to the game, a local event bus and a logger. This package has no loader for third-party JARs by the `meteor` entrypoint.

[AC2LB](../refs/AC2LB/README.md) was taken as the basis for JAR loading. In the current layer, [AddonManager](src/main/java/meteordevelopment/meteorclient/addons/AddonManager.java) obtains addons from Fabric, and [MeteorCompatAddon](src/main/java/meteordevelopment/meteorcompat/MeteorCompatAddon.java) links them to LB.

## License

The layer is based on AC2LB and [Meteor Client](https://github.com/MeteorDevelopment/meteor-client) under [GPL-3.0-or-later](LICENSE). Orbit 0.2.4 and Starscript 0.2.5 are distributed under [MIT](src/main/resources/META-INF/LICENSE-Orbit-Starscript.txt). OpenAI Codex (GPT-6) took part in development, testing and building.
