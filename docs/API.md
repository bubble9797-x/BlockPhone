# Integration API

Compile against a matching BlockPhone development build. For 1.21.11 use Loom's modImplementation configuration with intermediary artifacts. On 26.x use implementation. Declare a Fabric dependency on `blockphone`. Use a common entry point for server providers and a client entry point for screens. No reflective class loading is needed.

The [Sunrise example](../example/src/main/java/dev/blockphone/example) is a complete second Fabric mod. Run `./gradlew -Pmc=26.4 exampleJar` and put the resulting Sunrise JAR beside BlockPhone. Its app, wallpaper, accent, day-of-year statistic and server information demonstrate both sides.

## Server

Use [BlockPhoneApi](../src/main/java/dev/blockphone/api/BlockPhoneApi.java) from mod initialization. Providers are called on the Minecraft server thread. Supply fast, bounded, side-effect-free results. Never use blocking network calls.

```java
BlockPhoneApi.serverInfo("Season", () -> "Spring");
BlockPhoneApi.statistic("Points", uuid -> Integer.toString(points.getOrDefault(uuid, 0)));
BlockPhoneApi.provideStrength(uuid -> {
    var row = ranks.get(uuid);
    if (row == null) return null;
    return new BlockPhoneApi.Strength(row.level(), row.max(), row.history());
});
```

The strength provider is exclusive. Return null for players handled by the internal rules. History is a list of human-readable strings, newest first. Register only one provider per server. Call `BlockPhoneApi.notify(uuid, "Team event begins soon")` for a connected player. Notifications do not queue offline. Keep private data out of server info. Individual statistics are sent only to the subject.

## Client

[PhoneApps](../src/client/java/dev/blockphone/client/PhoneApps.java) builds interactive custom screens using the phone's scroll, hit testing, theme, input and navigation. Call it only from a ClientModInitializer.

```java
PhoneApps.register(new PhoneApps.App("Journal", 0x6850ed, page -> {
    page.title("Journal");
    page.text("Write a local reminder.");
    page.button("New reminder", () -> page.ask("Text", "", page::notifyUser));
}));
PhoneApps.theme("Pine", 0x147356);
PhoneApps.wallpaper("Pine sky", graphics -> {
    graphics.setColor(new java.awt.Color(0x102e32));
    graphics.fillRect(0, 0, 360, 740);
});
```

Use unique names different from all built-ins. App drawing functions may run repeatedly. Mutate state from callbacks only. Use a private storage file if an extension needs persistence. Wallpapers receive Java2D graphics in logical coordinates. The client caches the result, so use static artwork. The App Store changes visibility only. Installed Java mods already run with game privileges.

This API is preliminary. See [the compatibility notes](compatibility.md) before targeting a new game branch.
