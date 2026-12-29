# BlockPhone · Modrinth draft

**Short description**

A craftable Fabric phone for local photos, notes and maps, with server-hosted messages, teams and optional strength stats.

**Project description**

Carry a phone into your next survival world. Choose a black, white, purple, blue or silver case, then open it with a right-click or the configurable P key. Pick a wallpaper, reduce motion, set your preferred glass tint and arrange your home screen by enabling optional applications.

Save a waypoint at your base, capture a build, or write a checklist. Your gallery and notebook stay on your device. The map shows your own footsteps. On a BlockPhone server you can add friends, leave an offline message, invite teammates, share an announcement and check the leaderboard. Live position sharing requires both server permission and individual consent.

Servers can disable apps and recipes, change storage limits and cooldowns, and configure battery or strength progression. Both optional mechanics start off. Installed Fabric mods can supply additional app screens, palettes, wallpapers and statistics.

**Installation and compatibility**

Minecraft Java Edition 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 and 26.4 each use a separate build. Install Fabric Loader 0.20.1 and the [matching Fabric API](https://modrinth.com/mod/fabric-api) with BlockPhone in the instance mods folder. Use Java 21 on 1.21.11 or Java 25 on 26.x. Clients are required for the phone. The server component is optional for local apps and required for multiplayer features and custom items. Use matching mods on both ends of a BlockPhone server.

[Source](https://github.com/bubble9797-x/BlockPhone) · [Issues](https://github.com/bubble9797-x/BlockPhone/issues) · [Changelog](../CHANGELOG.md) · [MIT licence](../LICENSE)

**Maintainer assets and upload**

Use [the icon](../src/main/resources/assets/blockphone/icon.png), [illustrated banner](banner.png) and [in-game screenshots](gallery). The banner is promotional artwork. See [validation status](testing.md) before any upload.

The optional workflow uploads a version to an existing project using the [Modrinth version API](https://docs.modrinth.com/api/operations/createversion/). After release approval, set MODRINTH_PROJECT_ID as a GitHub environment variable and MODRINTH_TOKEN as a secret in the modrinth environment. Require a reviewer. Publish only a tested stable GitHub release with its SHA256SUMS file. Run the workflow on main, select the release tag and exact game version and confirm the review. It rejects prereleases and drafts. No project is created by this workflow.
