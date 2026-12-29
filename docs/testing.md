# Validation record

This is development software. No production or Modrinth release is approved.

The automated suite covers offline mail, sender isolation, group membership, role checks, location consent, moderation and budgets, schema version handling, strength caps, local navigation, rendering both themes, note autosave, timer completion and calculator history. It renders previews under build/previews. Run the tests using the [matrix instructions](../CONTRIBUTING.md).

The graphical smoke suite starts Minecraft through Fabric, adds a handset to the local player, uses the main-hand game interaction, unlocks the phone, visits the applications, creates a team, captures a photo and reopens the phone. It uses temporary game data under run-smoke. Set -PtestWidth and -PtestHeight for the window size.

```sh
./gradlew -Pmc=26.4 -Psmoke -PtestWidth=1280 -PtestHeight=800 runClient
```

The optional additional dedicated connection test uses -Pdedicated in the same command. It needs the local administrator's acceptance of the [Minecraft EULA](https://aka.ms/MinecraftEULA) in run-smoke. The project does not set that flag.

## Release checklist

- Test with separate authenticated players on a dedicated server and on a server without the mod.
- Check invites, moderation, offline mail, reconnects, restarts and hard disconnects. Confirm that blocked players cannot receive private location updates.
- Exercise several GUI scales, controller and keyboard conflicts, camera storage, long messages, busy directories and resource reloads.
- Profile native texture usage and heap across many world joins and screen closures. Check disk latency with representative world sizes.
- Test on Windows, macOS and Linux. An automated compilation is insufficient to establish runtime compatibility on a platform.

## Scope and limitations

Maps record the exact terrain colour under grounded footsteps, up to 16,384 cells per dimension. They do not scan nearby chunks. Sharing a pin sends the present position as a team message. The team app shows positions only for visible, tracked, opted-in teammates. A server with third-party vanish or proxy logic needs separate compatibility testing.

Chat history has a per-player cap. Opening a conversation marks the inbox read globally. The directory lists up to 512 public identities plus contacts and related profiles. Offline or hidden skin data falls back to initials. Strength is a scoreboard and optional provider API. Camera framing uses a brief delayed capture with the game's HUD. Text entry is append-oriented with backspace and paste. Timers operate in the active world session. Server storage is an atomic JSON snapshot suitable for small communities. It has no external SQL dependency or background database service.
