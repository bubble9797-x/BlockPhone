![BlockPhone banner](docs/banner.png)

# BlockPhone

A Fabric smartphone for Minecraft Java Edition. Send a private message from your world, keep a shared team bulletin, photograph a build, or mark a place to revisit.

**Development alpha.** Local builds and CI artifacts are for testing on backed-up worlds. Single-player and headless startup passed on Windows for every target. The 26.4 client passed dedicated and unmodified server connection tests. Full multi-user and cross-platform gameplay validation is still pending. There is no public Modrinth release.

[Version matrix](docs/compatibility.md) · [Server setup](docs/server.md) · [Developer API](docs/API.md) · [Testing](docs/testing.md) · [Issues](https://github.com/bubble9797-x/BlockPhone/issues)

## Install

1. Select exactly one supported game release from **1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 or 26.4**. Use Java 21 for 1.21.11 and Java 25 for 26.x.
2. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 and the [matching Fabric API](https://modrinth.com/mod/fabric-api). Copy Fabric API and the matching `BlockPhone-…+<game>.jar` into the instance's `mods` directory. Exclude source and example JARs.
3. For shared services, install the same pair on the server and on participating clients. Servers that register the custom items should require the matching client mod. On a server without BlockPhone, press **P** to use local utilities. Check server rules about maps and client mods.
4. Set a different key in Options → Controls → Key Binds if P is already assigned. Right-click a handset to open it in the case colour you crafted.

Each release targets the standard Java desktop game on Windows, macOS and Linux. See [test coverage](docs/testing.md) before deploying.

## Craft a phone

Use this pattern at a crafting table. Both dyes must be the same. Black, white, purple, blue and light grey dyes produce black, white, purple, blue and silver phones respectively.

| | | |
|---|---|---|
| Iron ingot | Glass pane | Iron ingot |
| Dye | Copper ingot | Dye |
| Iron ingot | Redstone dust | Iron ingot |

Operators can use `/blockphone give <player> purple`. The handset is an ordinary droppable item. The player's data belongs to their UUID and survives losing it.

![Home screen in Minecraft](docs/gallery/0001_home.png)

## Navigate

Tap the lock screen or swipe up. Click icons to open apps. Right-click or press Escape to go back. Tap the white bar to go home, swipe up from the bottom for recents, or pull down from the top left or right for notifications or controls. Use the wheel or swipe vertically to scroll. Enter saves an input, Shift+Enter adds a line, Ctrl/Cmd+V pastes, and Ctrl/Cmd+A clears the field. The lock screen is a gesture screen without a passcode.

| App | What it does |
|---|---|
| Messages | Private mail, offline delivery, groups of contacts, team threads, timestamps, history and per-chat unread indicators |
| Contacts | Username lookup, online skin heads, private or offline status, requests, favourites, nicknames, mute, block and report |
| Strength | Kills, deaths, ratio, optional level progression, change history, opt-in ranking and externally provided stats |
| Teams | Invitations, membership and officer controls, team chat, totals, bulletin and opt-in live positions |
| Maps | A close-up trail of terrain underfoot, coordinates, personal pins and a team chat action for your current position |
| Camera | Delayed in-game capture, optional framing grid, device gallery, favourites and confirmed deletion |
| Notes | Automatically saved notes, checklists, folders and coordinates |
| Server | Player count, optional directory count, announcement, events, rules, links shown as text, staff and integration fields |
| Calculator | Decimal arithmetic, sign, percentage and recent calculations |
| Clock | Local and world clocks, stopwatch, countdown and local alerts |
| Settings | Colour, wallpaper, accent, light/dark appearance, tint, size, reduced motion, permissions, privacy, volume and alert sound |
| App Store | Show or hide optional built-ins and locally installed extensions. No remote downloads or execution |

![Phone held in game](docs/gallery/0000_handset.png)

## Build and maintain

Use a JDK 25 Gradle JVM for every target. The wrapper pins Gradle 9.8.0 with a checksum. The oldest target compiles with Java's release 21 option. Run one version at a time per checkout.

```sh
./gradlew -Pmc=26.4 build
python3 tools/verify.py 26.4
./gradlew -Pmc=26.4 runClient
```

On Windows use `.\gradlew.bat "-Pmc=26.4" build` and `py tools/verify.py 26.4`. The installable JAR is in `build/<game>/libs/`. The [CI build runs](https://github.com/bubble9797-x/BlockPhone/actions/workflows/build.yml) also contain per-version testing artifacts. Select a successful run, then download the artifact matching your game. See [Contributing](CONTRIBUTING.md) for the complete matrix, the example mod and steps for adding a release.

MIT for original code and assets. Minecraft and Fabric are required separately. The Gradle wrapper retains its upstream Apache 2.0 licence. This independent project is unaffiliated with Mojang, Microsoft, Apple, Strength SMP and PhoneLink.
