# Validation record

## Windows test run · 29 December 2026

These results describe the development alpha. All seven versions were exercised during development. Fixed bugs and packaging changes were followed by rebuilds. The game runs are not a certification of the final production JARs.

| Minecraft | Single-player | Window | Dedicated JVM startup and five recipes | Dedicated connection |
| --- | --- | --- | --- | --- |
| 1.21.11 | Pass | 960 × 540 | Pass | Pending |
| 26.1 | Pass | 1280 × 800 | Pass | Pending |
| 26.1.1 | Pass | 1280 × 800 | Pass | Pending |
| 26.1.2 | Pass | 1536 × 864 | Pass | Pending |
| 26.2 | Pass | 1280 × 800 | Pass | Pending |
| 26.3 | Pass | 1440 × 900 | Pass | Pending |
| 26.4 | Pass | 1280 × 800 | Pass | Pass |

The [Linux CI run](https://github.com/bubble9797-x/BlockPhone/actions/runs/52536101826) built all seven targets, ran 13 automated tests per target, verified JAR contents and uploaded the seven testing artifacts. The local clean builds also passed 91 test executions. We additionally ran all 13 service and UI tests against the remapped 1.21.11 JAR with Temurin 21.0.13.1. Minecraft gameplay itself used JDK 25 on Windows. The 26.4 dedicated connection used one development client and a disposable, loopback-only Fabric test server. It exercised the P shortcut, server synchronization, team creation, camera capture and reconnecting the screen. An additional 26.4 client connected to Mojang's unmodified server on loopback. The P shortcut opened local mode, Messages showed the service was unavailable and the calculator accepted a tap on 7. A temporary vanilla chat warning covered part of the screen during login. Multiple UUIDs were exercised in the service tests. No real-world user data was used. Windows performance counters, development account lookups and a migrated graphics option produced warnings during game startup. A transient Mojang asset download failed for 26.3 and the retry succeeded.

Development found and corrected two 26.4 command registration failures and an oversized first-person model. Test and distribution build paths were separated after the package inspector detected a test fixture in a build during local testing. The custom item and UI were visually inspected in-game. Repeated screen redraws are checked for surface reuse and bounded control lists. A long-duration GPU or heap leak benchmark remains outstanding.

## Running the checks

The automated suite covers offline mail, sender isolation, group membership, role checks, location consent, moderation and budgets, schema version handling, strength caps, local navigation, rendering both themes, note autosave, timer completion and calculator history. It renders previews under build/previews. Run the tests using the [matrix instructions](../CONTRIBUTING.md).

The graphical smoke suite starts Minecraft through Fabric, adds a handset to the local player, uses the main-hand game interaction, unlocks the phone, visits the applications, creates a team, captures a photo and reopens the phone. It uses temporary game data under run-smoke. Set -PtestWidth and -PtestHeight for the window size.

```sh
./gradlew -Pmc=26.4 -Psmoke -PtestWidth=1280 -PtestHeight=800 runClient
```

The optional additional dedicated connection test uses -Pdedicated in the same command. It needs the local administrator's acceptance of the [Minecraft EULA](https://aka.ms/MinecraftEULA) in run-smoke. The project does not set that flag. Keep the isolated server bound to loopback by setting server-ip=127.0.0.1 in run-smoke/server.properties. Use a fresh test directory.

For the separate server-only JVM run `./gradlew -Pmc=26.4 -PheadlessTest runServer`. It uses the same isolated working directory and an ephemeral port. It starts, checks every phone recipe, logs the result and shuts down. Neither test entry point belongs in an installable JAR.

## Release checklist

- Test with separate authenticated players on a dedicated server. Repeat the 26.4 offline and multiplayer checks on older targets.
- Check invites, moderation, offline mail, reconnects, restarts and hard disconnects. Confirm that blocked players cannot receive private location updates.
- Exercise several GUI scales, controller and keyboard conflicts, camera storage, long messages, busy directories and resource reloads.
- Profile native texture usage and heap across many world joins and screen closures. Check disk latency with representative world sizes.
- Test on Windows, macOS and Linux. An automated compilation is insufficient to establish runtime compatibility on a platform.

## Scope and limitations

Maps record the exact terrain colour under grounded footsteps, up to 16,384 cells per dimension. They do not scan nearby chunks. Sharing a pin sends the present position as a team message. The team app shows positions only for visible, tracked, opted-in teammates. A server with third-party vanish or proxy logic needs separate compatibility testing.

Chat history has a per-player cap. Opening a conversation marks that thread read. The directory lists up to 512 public identities plus contacts and related profiles. Offline or hidden skin data falls back to initials. Strength is a scoreboard and optional provider API. Camera framing uses a brief delayed capture with the game's HUD. Text entry is append-oriented with backspace and paste. Timers operate in the active world session. Server storage is an atomic JSON snapshot suitable for small communities. It has no external SQL dependency or background database service.
